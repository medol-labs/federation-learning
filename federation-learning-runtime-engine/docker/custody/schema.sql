CREATE TABLE custody_job (
  id uuid PRIMARY KEY, modulus text, wrapped_key text, retired_at timestamptz,
  CHECK ((retired_at IS NULL AND wrapped_key IS NOT NULL AND modulus IS NOT NULL)
      OR (retired_at IS NOT NULL AND wrapped_key IS NULL))
);
CREATE TABLE custody_session (
  id uuid PRIMARY KEY, job_id uuid NOT NULL REFERENCES custody_job(id), policy jsonb NOT NULL,
  final_receipt jsonb, retired_at timestamptz,
  expires_at timestamptz NOT NULL DEFAULT (now() + interval '24 hours')
);
CREATE UNIQUE INDEX custody_job_round ON custody_session(job_id,(policy->>'roundId'));
CREATE TABLE custody_update (
  session_id uuid REFERENCES custody_session(id), runtime_id uuid NOT NULL, digest text NOT NULL,
  body jsonb NOT NULL, PRIMARY KEY(session_id,runtime_id)
);
CREATE TABLE custody_audit (
  job_id uuid NOT NULL, session_id uuid, actor text NOT NULL, operation text NOT NULL, recorded_at timestamptz NOT NULL DEFAULT now()
);
