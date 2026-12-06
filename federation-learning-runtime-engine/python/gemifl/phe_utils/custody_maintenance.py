"""Operator-only training-job key retirement or Vault wrapping-key rotation."""
import argparse
import os
from uuid import UUID

import psycopg
from .key_service import retire_job, transit


def maintain(conn, job, operation):
    if operation == "retire":
        retire_job(conn, job, conn.info.user)
        return
    row = conn.execute("SELECT wrapped_key FROM custody_job WHERE id=%s FOR UPDATE", (job,)).fetchone()
    if not row:
        raise ValueError("Unknown job")
    if row[0] is None:
        return
    if operation == "rewrap":
        ciphertext = transit("rewrap", ciphertext=row[0])["ciphertext"]
        conn.execute("UPDATE custody_job SET wrapped_key=%s WHERE id=%s", (ciphertext, job))
    else:
        raise ValueError("Unknown maintenance operation")
    conn.execute("INSERT INTO custody_audit(job_id,actor,operation) VALUES(%s,%s,%s)", (job,conn.info.user,operation))


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("operation", choices=["retire","rewrap"])
    parser.add_argument("job_id", type=UUID)
    args = parser.parse_args()
    with psycopg.connect(os.environ["PAILLIER_DATABASE_URL"]) as conn:
        maintain(conn, str(args.job_id), args.operation)
