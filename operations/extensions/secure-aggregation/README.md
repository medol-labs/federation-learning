# Secure aggregation

This optional deployment profile adds the HTTPS listener to the existing
aggregation engine. Use an aggregation image built from the runtime engine
with `docker/aggregation/Dockerfile` and a compatible PyTorch base. Use a
training image with phe and gmpy2 for participants. Do not use an aggregation
image as the participant job image.

## Kubernetes

For standalone K3s add this to the platform's private site configuration:

```json
{
  "secureAggregation": {"enabled":true,"image":"registry.example.org/fl/aggregation:1.0"},
  "javaTrustStoreSecret": "aggregation-platform"
}
```

On each participant site set `"secureAggregation":{"enabled":true}`. Use the
existing `node scripts/prepare-k3s-site.mjs --config <site.private.json>`
and apply the rendered overlays as usual. The platform and aggregation
Deployment share the finalized PVC on the configured node.

For the multi-namespace deployment package (including K3d) set
`secureAggregation.enabled=true` in the deployment JSON and provide the
aggregation image under `images.federation-learning-aggregation-runtime-engine`.
Use a runtime worker and a default storage class supporting the shared 2Gi
ReadWriteOnce claim. Both workloads must be schedulable on that worker.
Apply the profile via the normal deployment stage, not a training case.

Before enabling the profile:

1. Create a dedicated PostgreSQL database and login. As its owner, run
   `psql -v ON_ERROR_STOP=1 -1 -f federation-learning-runtime-engine/docker/custody/schema.sql`
   against the empty database using your database connection settings.
   Retain the database and original wrapping key together across upgrades.
2. In the platform namespace provision Secret `aggregation-custody` with
   `tls.crt`, `tls.key`, `identities.json`, `wrapping-key` and `url` (PostgreSQL DSN).
   The wrapping key is 32 random bytes encoded as URL-safe base64. Identities
   map `platform` and each runtime UUID to the SHA-256 hex digest of its own token.
   Only the aggregation engine receives this Secret.
3. Provision `aggregation-platform` with `endpoint` (HTTPS URL on port 18110),
   `token` and `truststore.p12` (CA certificates, password `changeit`).
   Include existing Java trust roots when combining site and aggregation TLS.
4. In each participant namespace provision only its own `aggregation-enrollment`
   with `runtime-id`, `token`, `ca.crt` and `aggregation-url`. File values must
   not have trailing newlines. The Agent passes the Secret name to dynamic
   training pods. For separate clusters provide a routable TLS endpoint with
   a matching certificate; the default Service is cluster internal.

For local development only, create a private JSON file with
`{"participants":[{"runtimeId":"<uuid1>"},{"runtimeId":"<uuid2>"}]}`.
Use the actual enrolled runtime IDs. Generate files once outside the repository:

```sh
keys="$HOME/.fl-aggregation"
export FL_AGGREGATION_HOST="federation-learning-aggregation-runtime-engine.$namespace.svc"
bash operations/extensions/secure-aggregation/prepare-custody-instance.sh "$keys" participants.private.json
# Supply the database URL in a private file, using the credential for the database from step 1.
kubectl -n "$namespace" create secret generic aggregation-custody \
  --from-file="$keys/custody/tls.crt" --from-file="$keys/custody/tls.key" \
  --from-file="$keys/custody/identities.json" --from-file="$keys/custody/wrapping-key" \
  --from-file=url="$keys/database-url"
kubectl -n "$namespace" create secret generic aggregation-platform --from-file="$keys/platform"
kubectl -n "$participantNamespace" create secret generic aggregation-enrollment --from-file="$keys/participant1"
```

Repeat the last command with the corresponding namespace and directory for
each remaining participant. Do not regenerate credentials on restart. For
production use managed certificate and Secret provisioning, not this local CA.

## Two-site Compose

Generate the local credentials with `FL_AGGREGATION_HOST=aggregation-engine`.
Pass the resulting `--env-file "$keys/compose.env"` after the base env file,
set `FL_AGGREGATION_ENGINE_IMAGE` and `FL_TRAINING_ENGINE_IMAGE`, and append
`-f operations/extensions/compose-training/secure.yml` to the Compose command
with `operations/extensions/compose-training/docker-compose.yml` first.
The database entrypoint initializes custody only on a new volume. For existing
databases provision the matching fl_custody role, database and schema manually.
Never delete existing data to apply this profile.
