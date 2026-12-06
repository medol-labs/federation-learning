# Training-job Paillier key custody

The platform owns the SecureAggregationSession lifecycle, not its private key.
Use the platform aggregation engine deployment in Compose and Kubernetes.
Its private job API remains on 8080. Only the credential-checked key and update
API on TLS port 18110 should be reachable by participants. Do not expose the job
API to participants. Ordinary jobs run under a separate unprivileged UID.
There is no local key database or plaintext-key fallback.

## Provision

1. Create a dedicated PostgreSQL database and roles. Apply
   `docker/custody/schema.sql` once as schema owner. The service identity needs
   SELECT/INSERT/UPDATE on jobs and sessions, SELECT/INSERT on submissions, and INSERT
   only on audit. The business services have **no** access. Use TLS with
   server verification in the database DSN, encrypted disks and backups.
2. Select exactly one wrapping provider. For file mode, provision a Fernet key
   (32 random bytes, URL-safe base64 encoded with padding) as a private read-only
   file named by `PAILLIER_WRAPPING_KEY_FILE`. Keep its backup separate from the
   database. Never generate it on restart. Alternatively provision a Vault Transit wrapping key. Give the aggregation engine
   workload permission only to encrypt/decrypt with that key. Mount a renewable
   Vault Agent token file. Do not give either role to the platform or runtimes.
3. Independently enroll each runtime UUID with a unique high-entropy bearer
   credential (at least 32 random bytes); provision a separate platform credential.
   The aggregation engine's read-only JSON enrollment file maps UUIDs and the literal
   `platform` to lowercase SHA-256 digests of the ASCII tokens. Each runtime
   receives only its own token. Rotate enrollment through the deployment secret
   manager. Deny direct access to engine job APIs outside the participant domain.
4. Install `docker/aggregation/requirements-aggregation.txt` and serve the module with gunicorn
   behind TLS. Configure connection/body limits, disk quotas, certificate trust,
   and worker/proxy/client timeouts for the largest supported model. Rate-limit
   key creation and uploads at ingress. Do not expose gunicorn's plaintext port.

```sh
PYTHONPATH=python python -m gemifl.runtime.secure_aggregator
```

Custody configuration: `PAILLIER_DATABASE_URL`, `PAILLIER_IDENTITIES_FILE`,
`PAILLIER_FINALIZED_DIR`, optional `PAILLIER_MAX_BODY_BYTES` (default 128 MiB).
Provision the final-output volume with setgid and a reader group. Only the
aggregation key process may write; the platform mounts it read-only. Never mount custody
secrets/DB credentials on participant workloads or expose them to ordinary engine jobs.

Platform Spring properties: `secure-aggregation.key-service-url` (HTTPS),
`secure-aggregation.key-service-token`, `secure-aggregation.finalized-model-directory`.
Only after provisioning both participants and testing the deployed profile, set
`secure-aggregation.paillier-enabled=true`. The default is disabled.
For each **engine** workload, configure `PAILLIER_AGGREGATION_URL`,
`PAILLIER_RUNTIME_ID`, `PAILLIER_RUNTIME_TOKEN_FILE` and the CA trust bundle.
Prestarted engines require their own settings; agent environment variables do
not implicitly cross a container boundary.

Build the secure-enabled aggregation engine image from this repository root using
`docker build -f docker/aggregation/Dockerfile --build-arg ENGINE_IMAGE=<pinned-torch-image> -t <secure-aggregation-engine-image> .`.
Deploy it in place of the platform aggregation engine, not alongside it.
Set RUNTIME_ENGINE_ROOT to its writable work volume; mount tls.crt and tls.key
under /custody, inaccessible to UID 65534. Update the platform URL and participant
enrollments to https://aggregation-engine:18110 (match DNS and certificate SAN).
A dedicated database on the existing PostgreSQL instance suffices. On existing
volumes provision role/database/schema explicitly; initdb scripts run only on
empty volumes. Never discard active jobs: drain first, or migrate their custody
database and keep their original wrapping provider. Switching a Vault-wrapped
job to a new file key cannot decrypt it. File-mode key replacement requires
draining all active jobs first; the maintenance rewrap command is Vault-only.
For Compose add `-f docker-compose.paillier-participant.yml` to the participant
engine deployment and set `PAILLIER_RUNTIME_ENROLLMENT_DIR` to its private
directory containing `runtime-id`, `aggregation-url`, `token` and optionally
`ca.crt`. In managed Kubernetes engine deployments set the agent property
`secure-aggregation.runtime-credential-secret` to a namespace-local Secret
with those keys. Grant no other participants access to this enrollment.

## Operations and trust boundaries

- Platform PUT on `/sessions/{id}/public-key` identifies the training job by
  `trainingJobId`. Its first round creates a 3072-bit key; subsequent rounds reuse
  that key. Each round independently freezes its selected runtimes and quorum
  (minimum two). Only one session may be enrolled per job and round.
  PostgreSQL stores the public modulus and encrypted private factors. Only the
  aggregation engine handles unwrapped factors in memory; Vault is not a native Paillier engine.
- Participants GET the public modulus, check the plan fingerprint and submit
  only to their own `/sessions/{id}/updates/{runtimeId}`. Each receipt binds one
  immutable ciphertext envelope; conflicting retries are rejected. The agent
  sends a custody reference and digest to the platform instead of uploading a
  second copy to Support. Platform intake checks that receipt with the aggregation engine.
- POST `/sessions/{id}/complete` has **no input ciphertext or participant list**.
  The service locks the session, requires every selected runtime, verifies layouts,
  recomputes the encrypted sum and decrypts the aggregate, never a single update.
  V1 accepts binary floating-point Torch tensors, scale 1,000,000 and positive
  integer sample counts, not arbitrary models or aggregation algorithms. This
  assumes honest training clients; envelope validation is not a proof of honest
  sample counts or benign model parameters.
- The platform registers only the published, decrypted `model.pt` after checking
  the session, round, aggregation receipt and stored-file SHA-256. Meaningful
  protection of a released small-cohort average also requires a release policy.
- Round completion closes the session without deleting the job key. Unfinished
  sessions expire after 24 hours; `docker/custody/retire-expired.sql` closes
  those rounds only. Job completion and cancellation trigger authenticated
  POST `/jobs/{trainingJobId}/retire`, clearing the wrapped key and keeping a
  tombstone to prevent re-issuance. Pausing a job preserves the key. Set explicit backup retention and
  Vault key rotation/retirement policies; row updates do not erase backup copies.
  Completed artifact verification stays available for retries.

To retire an abandoned job manually or rewrap a live job key
after rotating the Vault wrapping key, use
`python -m gemifl.phe_utils.custody_maintenance retire JOB_UUID` or
`python -m gemifl.phe_utils.custody_maintenance rewrap JOB_UUID`. Use
named operator credentials, not platform credentials. Rewrap requires Transit
rewrap permission and changes neither the Paillier modulus nor its fingerprint.

Upgrade from session-key custody: drain active jobs on the old deployment first.
Use a new database/schema for new jobs and keep the old receipts and artifacts
under their existing retention policy. Existing round keys cannot be merged.

If an old finalization already blocks event processing, first try recovery using
the original custody database, Vault key and receipts. Only after confirming
that a legacy session cannot be recovered, explicitly list its UUID in the
platform property `secure-aggregation.confirmed-lost-legacy-sessions`. On replay,
only a custody 404 for that session with exclusively old Support file URLs
is recorded as `SecureAggregationFailed`. This does not fabricate a global
model, delete the files or move an Axon token. Other sessions, custody-format
references, authentication errors and outages remain retryable.

Validation: set `PAILLIER_TEST_DATABASE_URL` to an isolated PostgreSQL database
where the test role can create a temporary schema. Run
`PYTHONPATH=python python -m unittest discover -s python/tests -p test_key_custody.py`.
The default test replaces only Transit. To exercise a real Vault endpoint,
also configure the Vault settings above and set `PAILLIER_TEST_REAL_TRANSIT=1`.
