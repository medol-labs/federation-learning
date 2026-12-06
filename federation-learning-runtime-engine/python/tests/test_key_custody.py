import hashlib
from contextlib import nullcontext
import json
import os
from pathlib import Path
import secrets
import tempfile
import unittest
from unittest.mock import patch
from uuid import uuid4

import torch
from phe import paillier
from gemifl.phe_utils.state_dict_sum import encrypt_state


@unittest.skipUnless(os.getenv("PAILLIER_TEST_DATABASE_URL"), "requires a dedicated PostgreSQL test database")
class CustodyIntegrationTest(unittest.TestCase):
    def test_round_lifecycle(self):
        import psycopg
        from gemifl.phe_utils import key_service as service
        with tempfile.TemporaryDirectory() as tmp, psycopg.connect(os.environ["PAILLIER_TEST_DATABASE_URL"], autocommit=True) as db:
            schema = "test_" + uuid4().hex
            db.execute("CREATE SCHEMA " + schema)
            self.addCleanup(self.drop_schema, schema)
            db.execute("SET search_path TO " + schema)
            db.execute((Path(__file__).resolve().parents[2] / "docker/custody/schema.sql").read_text())
            sid, rid, a, b = [str(uuid4()) for _ in range(4)]
            tokens = {k: secrets.token_hex(32) for k in ("platform",a,b)}
            credentials = Path(tmp)/"identities"
            credentials.write_text(json.dumps({k:service.fingerprint(v) for k,v in tokens.items()}))
            values = {}
            def mock_transit(operation, **body):
                if operation == "encrypt":
                    token = secrets.token_hex(32)
                    values[token] = body["plaintext"]
                    return {"ciphertext":token}
                return {"plaintext":values[body["ciphertext"]]}
            def call(actor, action, method, data=None):
                with db.transaction():
                    return service.execute(db,sid,action,method,{"HTTP_AUTHORIZATION":"Bearer "+tokens[actor]},lambda:data)
            transit = nullcontext() if os.getenv("PAILLIER_TEST_REAL_TRANSIT") == "1" else patch.object(service,"transit",mock_transit)
            with patch.dict(os.environ, PAILLIER_IDENTITIES_FILE=str(credentials), PAILLIER_FINALIZED_DIR=tmp), transit:
                job = str(uuid4())
                policy = dict(trainingJobId=job,roundId=rid,runtimeIds=[a,b],minimumParticipants=2)
                key = call("platform","public-key","PUT",policy)
                self.assertEqual(key,call("platform","public-key","PUT",policy))
                with self.assertRaises(ValueError):
                    call("platform","public-key","PUT",dict(policy,roundId=str(uuid4())))
                with self.assertRaises(PermissionError):
                    call("platform","updates/"+a,"PUT",{})
                pub = paillier.PaillierPublicKey(int(key["modulus"]))
                for runtime,weight,count in [(a,-0.25,1),(b,0.75,3)]:
                    tensors = encrypt_state(pub, {"w":torch.tensor([weight])}, scale=1000000)
                    body = dict(sessionId=sid,roundId=rid,runtimeId=runtime,keyFingerprint=key["fingerprint"],
                                sampleCount=count,scale=1000000,tensors=tensors,layout={"w":{"shape":[1],"dtype":"float32"}})
                    receipt = call(runtime,"updates/"+runtime,"PUT",body)
                    self.assertEqual(receipt,call(runtime,"updates/"+runtime,"PUT",body))
                    with self.assertRaises(ValueError):
                        call(runtime,"updates/"+runtime,"PUT",dict(body,sampleCount=count+1))
                    if runtime == a:
                        with self.assertRaises(ValueError):
                            call("platform","complete","POST")
                receipt = call("platform","complete","POST")
                self.assertEqual(receipt,call("platform","complete","POST"))
                path = Path(tmp)/sid/"model.pt"
                self.assertEqual(hashlib.sha256(path.read_bytes()).hexdigest(), receipt["sha256"])
                self.assertEqual(torch.load(path,weights_only=True)["w"].item(),0.5)
                with self.assertRaises(ValueError):
                    call("platform","public-key","PUT",policy)
                sid = str(uuid4())
                with self.assertRaises(ValueError):
                    call("platform","public-key","PUT",policy)
                next_round = dict(policy,roundId=str(uuid4()))
                self.assertEqual(key["modulus"],call("platform","public-key","PUT",next_round)["modulus"])
                with self.assertRaises(ValueError):
                    call(b,"updates/"+b,"PUT",body)
                with self.assertRaises(ValueError):
                    call("platform","complete","POST")
                with db.transaction():
                    service.retire_job(db,job,"platform")
                    service.retire_job(db,job,"platform")
                self.assertIsNone(db.execute("SELECT wrapped_key FROM custody_job WHERE id=%s",(job,)).fetchone()[0])
                sid = str(uuid4())
                with self.assertRaises(ValueError):
                    call("platform","public-key","PUT",dict(policy,roundId=str(uuid4())))
                self.assertNotEqual(key["modulus"],call("platform","public-key","PUT",dict(policy,trainingJobId=str(uuid4())))["modulus"])

    @staticmethod
    def drop_schema(name):
        import psycopg
        with psycopg.connect(os.environ["PAILLIER_TEST_DATABASE_URL"]) as conn:
            conn.execute("DROP SCHEMA "+name+" CASCADE")
