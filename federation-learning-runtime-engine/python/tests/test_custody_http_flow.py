"""TLS enrollment through publication. Never points at a business database."""
from contextlib import nullcontext
import hashlib
import json
import os
from pathlib import Path
import secrets
import ssl
import subprocess
import tempfile
from threading import Thread
import unittest
from unittest.mock import patch
from uuid import uuid4
from wsgiref.simple_server import make_server

import requests
import torch


@unittest.skipUnless(os.getenv("PAILLIER_TEST_DATABASE_URL"), "requires isolated PostgreSQL")
class CustodyHttpFlow(unittest.TestCase):
    def test_two_enrolled_engines(self):
        import psycopg
        from psycopg.conninfo import make_conninfo
        from gemifl.phe_utils import key_service as service
        from gemifl.phe_utils.training_update import protect
        with tempfile.TemporaryDirectory() as tmp, psycopg.connect(os.environ["PAILLIER_TEST_DATABASE_URL"], autocommit=True) as db:
            root = Path(tmp)
            schema = "http_" + uuid4().hex
            db.execute("CREATE SCHEMA " + schema)
            try:
                db.execute("SET search_path TO " + schema)
                db.execute((Path(__file__).resolve().parents[2]/"docker/custody/schema.sql").read_text())
                subprocess.run(["openssl","req","-x509","-newkey","rsa:2048","-nodes","-days","1",
                                "-subj","/CN=localhost","-addext","subjectAltName=IP:127.0.0.1",
                                "-keyout",str(root/"server.key"),"-out",str(root/"ca.pem")],
                               check=True,stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
                with make_server("127.0.0.1",0,service.application) as http:
                    tls = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
                    tls.load_cert_chain(root/"ca.pem",root/"server.key")
                    http.socket = tls.wrap_socket(http.socket,server_side=True)
                    base = f"https://127.0.0.1:{http.server_port}"
                    rid,sid,a,b = [str(uuid4()) for _ in range(4)]
                    tokens = {k:secrets.token_hex(32) for k in ("platform",a,b)}
                    identities = root/"identities"
                    identities.write_text(json.dumps({k:service.fingerprint(v) for k,v in tokens.items()}))
                    sealed = {}
                    def fake_transit(op, **payload):
                        if op == "encrypt":
                            ref = secrets.token_hex(32)
                            sealed[ref] = payload["plaintext"]
                            return {"ciphertext":ref}
                        return {"plaintext":sealed[payload["ciphertext"]]}
                    transit = nullcontext() if os.getenv("PAILLIER_TEST_REAL_TRANSIT") == "1" else patch.object(service,"transit",fake_transit)
                    with transit, patch.dict(os.environ, PAILLIER_DATABASE_URL=make_conninfo(os.environ["PAILLIER_TEST_DATABASE_URL"],options="-csearch_path="+schema),
                                             PAILLIER_IDENTITIES_FILE=str(identities), PAILLIER_FINALIZED_DIR=tmp,
                                             PAILLIER_AGGREGATION_URL=base, REQUESTS_CA_BUNDLE=str(root/"ca.pem")):
                        thread = Thread(target=http.serve_forever,daemon=True)
                        thread.start()
                        try:
                            url = f"{base}/sessions/{sid}"
                            headers = {"Authorization":"Bearer "+tokens["platform"]}
                            key = requests.put(url+"/public-key",json=dict(trainingJobId=str(uuid4()),roundId=rid,runtimeIds=[a,b],minimumParticipants=2),
                                               headers=headers,timeout=90)
                            key.raise_for_status()
                            for owner, weight, count in [(a,1.,1),(b,-1.,3)]:
                                directory = root/owner
                                directory.mkdir()
                                token_path = directory/"token"
                                token_path.write_text(tokens[owner])
                                output = {k:str(directory/k) for k in ("localUpdate","weightArtifact","encryptedUpdate")}
                                Path(output["localUpdate"]).write_text(json.dumps(dict(train_size=count)))
                                torch.save({"weight":torch.tensor([weight])},output["weightArtifact"])
                                plan = dict(runtimeId=owner,roundId=rid,sessionId=sid,scale=1000000,fingerprint=key.json()["fingerprint"])
                                with patch.dict(os.environ,PAILLIER_RUNTIME_ID=owner,PAILLIER_RUNTIME_TOKEN_FILE=str(token_path)):
                                    protect(dict(output=output,jobParameter=plan))
                                receipt = requests.get(f"{url}/updates/{owner}",headers=headers,timeout=10)
                                receipt.raise_for_status()
                                self.assertEqual(hashlib.sha256(Path(output["encryptedUpdate"]).read_bytes()).hexdigest(),receipt.json()["sha256"])
                            result = requests.post(url+"/complete",headers=headers,timeout=60)
                            result.raise_for_status()
                            self.assertEqual(result.json()["artifactType"],"DECRYPTED_GLOBAL_MODEL")
                            self.assertEqual(torch.load(root/sid/"model.pt",weights_only=True)["weight"].item(),-.5)
                        finally:
                            http.shutdown()
                            thread.join()
            finally:
                db.execute("DROP SCHEMA "+schema+" CASCADE")
