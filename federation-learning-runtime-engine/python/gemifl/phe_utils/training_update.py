"""Encrypt a local model; only the authenticated runtime submits to custody."""
import hashlib
import json
import os
import time
from pathlib import Path
from uuid import UUID

import requests
import torch
from phe import paillier

from .state_dict_sum import encrypt_state


def _exchange(send, url, **options):
    # PUT is idempotent only for the same session, runtime and ciphertext bytes.
    for attempt in range(3):
        try:
            response = send(url, **options)
            if response.status_code not in (408, 429, 502, 503, 504) or attempt == 2:
                return response
            response.close()
        except requests.exceptions.SSLError:
            raise
        except (requests.ConnectionError, requests.Timeout, requests.exceptions.ChunkedEncodingError):
            if attempt == 2:
                raise
        time.sleep(2 ** attempt)


def protect(config):
    plan = config["jobParameter"]
    sid, owner, rid = (str(UUID(plan[k])) for k in ("sessionId", "runtimeId", "roundId"))
    enrollment = Path("/run/secrets/custody-runtime")
    base = (os.getenv("PAILLIER_AGGREGATION_URL") or (enrollment/"aggregation-url").read_text().strip()).rstrip("/")
    enrolled = os.getenv("PAILLIER_RUNTIME_ID") or (enrollment/"runtime-id").read_text().strip()
    ca = str(enrollment/"ca.crt") if (enrollment/"ca.crt").exists() else True
    if not base.startswith("https://") or owner != enrolled:
        raise ValueError("Trusted custody endpoint and enrolled runtime identity required")
    url = f"{base}/sessions/{sid}"
    response = _exchange(requests.get, url + "/public-key", timeout=20, allow_redirects=False, verify=ca)
    response.raise_for_status()
    key = response.json()
    n = int(key["modulus"])
    fingerprint = hashlib.sha256(str(n).encode()).hexdigest()
    if key["sessionId"] != sid or fingerprint != plan["fingerprint"] or n.bit_length() < 3072 or plan["scale"] != 1000000:
        raise ValueError("Session public key does not match the execution plan")
    output = config["output"]
    target = Path(output["encryptedUpdate"])
    if not target.exists():
        state = torch.load(output["weightArtifact"], map_location="cpu", weights_only=True)
        descriptor = json.loads(Path(output["localUpdate"]).read_bytes())
        body = dict(sessionId=sid, runtimeId=owner, roundId=rid, keyFingerprint=fingerprint,
                    scale=plan["scale"], sampleCount=descriptor["train_size"],
                    layout={k:dict(shape=list(t.shape), dtype=str(t.dtype).removeprefix("torch.")) for k,t in state.items()},
                    tensors=encrypt_state(paillier.PaillierPublicKey(n), state, scale=plan["scale"]))
        tmp = target.with_suffix(".tmp")
        tmp.write_bytes(json.dumps(body, sort_keys=True, separators=(",", ":")).encode())
        tmp.replace(target)
    raw = target.read_bytes()
    token = Path(os.getenv("PAILLIER_RUNTIME_TOKEN_FILE") or enrollment/"token").read_text().strip()
    response = _exchange(requests.put, f"{url}/updates/{owner}", data=raw, timeout=180, allow_redirects=False, verify=ca,
                            headers={"Content-Type":"application/json", "Authorization":"Bearer "+token})
    if response.status_code != 200 or response.json()["sha256"] != hashlib.sha256(raw).hexdigest():
        raise ValueError("Aggregation engine did not accept this encrypted update")
