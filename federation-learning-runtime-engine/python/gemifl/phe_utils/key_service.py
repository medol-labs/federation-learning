"""Authenticated Paillier API of the aggregation runtime engine."""
import base64
import hashlib
import hmac
import json
import os
import re
from pathlib import Path
from uuid import UUID

import psycopg
import requests
from phe import paillier
from psycopg.types.json import Jsonb


def fingerprint(n):
    return hashlib.sha256(str(n).encode("ascii")).hexdigest()


def canonical(value):
    return json.dumps(value, sort_keys=True, separators=(",", ":"), allow_nan=False).encode()


def transit(operation, **body):
    secret_file = os.environ.get("PAILLIER_WRAPPING_KEY_FILE")
    if secret_file:
        from cryptography.fernet import Fernet
        if os.environ.get("VAULT_ADDR"):
            raise RuntimeError("Select exactly one key wrapping provider")
        cipher = Fernet(Path(secret_file).read_bytes().strip())
        if operation == "encrypt":
            return {"ciphertext": "fernet:" + cipher.encrypt(base64.b64decode(body["plaintext"])).decode()}
        if operation == "decrypt" and body["ciphertext"].startswith("fernet:"):
            return {"plaintext": base64.b64encode(cipher.decrypt(body["ciphertext"][7:].encode())).decode()}
        raise ValueError("Unsupported wrapping operation or ciphertext")
    base = os.environ["VAULT_ADDR"].rstrip("/")
    if not base.startswith("https://"):
        raise RuntimeError("Vault requires TLS")
    key = os.environ["PAILLIER_TRANSIT_KEY"]
    if not re.fullmatch(r"[\w-]+", key):
        raise ValueError("Invalid transit key")
    response = requests.post(f"{base}/v1/transit/{operation}/{key}",
                             headers={"X-Vault-Token": Path(os.environ["VAULT_TOKEN_FILE"]).read_text().strip()},
                             json=body, timeout=20, allow_redirects=False)
    if response.status_code != 200:
        raise RuntimeError("Vault Transit unavailable")
    return response.json()["data"]


def policy(value):
    members = sorted(str(UUID(v)) for v in value["runtimeIds"])
    minimum = value["minimumParticipants"]
    if type(minimum) is not int or not 2 <= minimum <= len(set(members)) or len(set(members)) != len(members):
        raise ValueError("Invalid participant policy")
    return dict(roundId=str(UUID(value["roundId"])), runtimeIds=members, minimumParticipants=minimum)


def authorize(environ, identity):
    # Only hashes are provisioned here. Participant credentials are not shared with the platform.
    identities = json.loads(Path(os.environ["PAILLIER_IDENTITIES_FILE"]).read_text())
    if len(set(identities.values())) != len(identities) or any(not re.fullmatch(r"[a-f0-9]{64}", v) for v in identities.values()):
        raise RuntimeError("Invalid credential enrollment")
    header = environ.get("HTTP_AUTHORIZATION", "")
    if not header.startswith("Bearer ") or len(header) < 39:
        raise PermissionError()
    actual = fingerprint(header[7:])
    if not hmac.compare_digest(identities.get(identity, ""), actual):
        raise PermissionError()


def provision(conn, sid, value):
    bound = policy(value)
    job = str(UUID(value["trainingJobId"]))
    lock_job(conn, job)
    key = conn.execute("SELECT modulus,retired_at FROM custody_job WHERE id=%s", (job,)).fetchone()
    if key and key[1]:
        raise ValueError("Retired training job")
    if not key:
        pub, private = paillier.generate_paillier_keypair(n_length=3072)
        n = str(pub.n)
        envelope = dict(trainingJobId=job, publicFingerprint=fingerprint(n), factors=[str(private.p), str(private.q)])
        wrapped = transit("encrypt", plaintext=base64.b64encode(canonical(envelope)).decode())["ciphertext"]
        conn.execute("INSERT INTO custody_job(id,modulus,wrapped_key) VALUES(%s,%s,%s)", (job,n,wrapped))
    else:
        n = key[0]
    created = conn.execute("INSERT INTO custody_session(id,job_id,policy) VALUES(%s,%s,%s) ON CONFLICT DO NOTHING RETURNING id",
                           (sid,job,Jsonb(bound))).fetchone()
    if not created:
        row = conn.execute("SELECT policy FROM custody_session WHERE id=%s AND job_id=%s AND retired_at IS NULL AND expires_at>now()", (sid,job)).fetchone()
        if not row or row[0] != bound:
            raise ValueError("Conflicting or closed round session")
    else:
        audit(conn, sid, "platform", "provision")
    return n


def lock_job(conn, job):
    conn.execute("SELECT pg_advisory_xact_lock(hashtextextended(%s,0))", (job,))


def retire_job(conn, job, actor):
    lock_job(conn, job)
    changed = conn.execute("""INSERT INTO custody_job(id,retired_at) VALUES(%s,now())
        ON CONFLICT(id) DO UPDATE SET wrapped_key=NULL,retired_at=now()
        WHERE custody_job.retired_at IS NULL RETURNING id""", (job,)).fetchone()
    if changed:
        conn.execute("INSERT INTO custody_audit(job_id,actor,operation) VALUES(%s,%s,'retire-job')", (job,actor))


def audit(conn, sid, actor, operation):
    conn.execute("INSERT INTO custody_audit(job_id,session_id,actor,operation) SELECT job_id,id,%s,%s FROM custody_session WHERE id=%s", (actor,operation,sid))


def execute(conn, sid, action, method, env, read):
    owner = action.removeprefix("updates/")
    if action == "public-key" and method == "PUT":
        authorize(env, "platform")
        n = provision(conn, sid, read())
        return dict(sessionId=sid, modulus=n, fingerprint=fingerprint(n))
    if action.startswith("updates/") and method == "PUT":
        authorize(env, owner)
    elif not (action == "public-key" and method == "GET"):
        authorize(env, "platform")
    row = conn.execute("""SELECT s.policy,j.modulus,j.wrapped_key,s.final_receipt,s.retired_at IS NULL AND s.expires_at>now(),j.id::text
        FROM custody_session s JOIN custody_job j ON j.id=s.job_id WHERE s.id=%s FOR UPDATE OF s FOR SHARE OF j""",
                       (sid,)).fetchone()
    if not row:
        raise LookupError()
    bound, n, wrapped, final, live, job = row
    if action == "complete" and method == "POST" and final:
        return final
    receipt_lookup = method == "GET" and action.startswith("updates/")
    if (not live or not wrapped) and not receipt_lookup:
        raise ValueError("Expired or retired session")
    if action == "public-key" and method == "GET":
        return dict(sessionId=sid, modulus=n, fingerprint=fingerprint(n))
    if action.startswith("updates/") and owner in bound["runtimeIds"]:
        if method == "PUT":
            value = read()
            if final or (value["sessionId"], value["roundId"], value["runtimeId"], value["keyFingerprint"]) != (
                    sid, bound["roundId"], owner, fingerprint(n)):
                raise ValueError("Invalid update binding")
            validate_update(value, int(n))
            digest = hashlib.sha256(canonical(value)).hexdigest()
            conn.execute("INSERT INTO custody_update VALUES(%s,%s,%s,%s) ON CONFLICT DO NOTHING",
                         (sid, owner, digest, Jsonb(value)))
            audit(conn, sid, owner, "submit")
        existing = conn.execute("SELECT digest FROM custody_update WHERE session_id=%s AND runtime_id=%s",
                                (sid, owner)).fetchone()
        if not existing:
            raise LookupError()
        if method == "PUT" and existing[0] != digest:
            raise ValueError("Conflicting participant update")
        return dict(sessionId=sid, runtimeId=owner, roundId=bound["roundId"], sha256=existing[0])
    if action == "complete" and method == "POST":
        rows = conn.execute("SELECT runtime_id::text,body FROM custody_update WHERE session_id=%s ORDER BY runtime_id",
                            (sid,)).fetchall()
        if {r[0] for r in rows} != set(bound["runtimeIds"]):
            raise ValueError("Cannot seal before every selected participant has submitted")
        import torch
        from .final_model import publish_final_model
        updates = dict(rows)
        first = rows[0][1]
        for value in updates.values():
            if value["layout"] != first["layout"]:
                raise ValueError("Inconsistent model layout")
        template = {k: torch.empty(v["shape"], dtype=getattr(torch, v["dtype"]), device="meta")
                    for k, v in first["layout"].items()}
        envelope = json.loads(base64.b64decode(transit("decrypt", ciphertext=wrapped)["plaintext"]))
        if (envelope["trainingJobId"], envelope["publicFingerprint"]) != (job, fingerprint(n)):
            raise ValueError("Wrapped key policy mismatch")
        private = paillier.PaillierPrivateKey(paillier.PaillierPublicKey(int(n)), *map(int, envelope["factors"]))
        receipt = publish_final_model(os.environ["PAILLIER_FINALIZED_DIR"], session_id=sid, round_id=bound["roundId"],
                                      private_key=private, contributions={k:v["tensors"] for k,v in rows},
                                      sample_counts={k:v["sampleCount"] for k,v in rows}, template=template, scale=1000000)
        conn.execute("UPDATE custody_session SET final_receipt=%s,retired_at=now() WHERE id=%s",
                     (Jsonb(receipt), sid))
        audit(conn, sid, "platform", "finalize-round")
        return receipt
    raise LookupError()


def validate_update(value, modulus):
    import math
    if set(value) != {"scale","sampleCount","sessionId","roundId","runtimeId","keyFingerprint","layout","tensors"}:
        raise ValueError("Unexpected envelope fields")
    if value.get("scale") != 1000000 or type(value["sampleCount"]) is not int or not 0 < value["sampleCount"] < 2**31:
        raise ValueError("Invalid update encoding")
    if not value["layout"] or set(value["layout"]) != set(value["tensors"]):
        raise ValueError("Invalid model layout")
    for name, layout in value["layout"].items():
        tensor = value["tensors"][name]
        if set(layout) != {"shape","dtype"} or set(tensor) != {"shape","ciphertexts"}:
            raise ValueError("Unexpected tensor fields")
        if layout["dtype"] not in ("float16","float32","float64","bfloat16") or tensor["shape"] != layout["shape"]:
            raise ValueError("Invalid tensor layout")
        if any(type(d) is not int or d < 0 for d in layout["shape"]) or len(tensor["ciphertexts"]) != math.prod(layout["shape"]):
            raise ValueError("Invalid tensor size")
        for text in tensor["ciphertexts"]:
            c = int(text)
            if not 0 < c < modulus**2 or math.gcd(c, modulus) != 1:
                raise ValueError("Invalid Paillier ciphertext")


def read_json(env):
    limit = int(os.getenv("PAILLIER_MAX_BODY_BYTES", "134217728"))
    length = env.get("CONTENT_LENGTH")
    if length:
        size = int(length)
        if not 0 < size <= limit:
            raise ValueError("Invalid body size")
    elif env.get("wsgi.input_terminated"):
        # Gunicorn supplies a bounded stream for chunked Spring RestClient requests.
        size = limit + 1
    else:
        raise ValueError("Unknown body framing")
    data = env["wsgi.input"].read(size)
    if not 0 < len(data) <= limit or (length and len(data) != size):
        raise ValueError("Invalid body size")
    return json.loads(data)


def application(env, start):
    try:
        m = re.fullmatch(r"/sessions/([0-9a-f-]{36})/(public-key|complete|updates/[0-9a-f-]{36})", env["PATH_INFO"])
        retirement = re.fullmatch(r"/jobs/([0-9a-f-]{36})/retire", env["PATH_INFO"])
        with psycopg.connect(os.environ["PAILLIER_DATABASE_URL"]) as conn:
            if retirement and env["REQUEST_METHOD"] == "POST":
                authorize(env, "platform")
                retire_job(conn, str(UUID(retirement[1])), "platform")
                result = {}
            elif m:
                result = execute(conn, str(UUID(m[1])), m[2], env["REQUEST_METHOD"], env, lambda: read_json(env))
            else:
                raise LookupError()
        status = "200 OK"
    except PermissionError:
        status, result = "403 Forbidden", {}
    except KeyError:
        status, result = "400 Bad Request", {}
    except LookupError:
        status, result = "404 Not Found", {}
    except (TypeError, ValueError, AttributeError):
        status, result = "409 Conflict", {}
    except Exception:
        status, result = "503 Service Unavailable", {}
    body = canonical(result)
    start(status, [("Content-Type","application/json"),("Content-Length",str(len(body)))])
    return [body]
