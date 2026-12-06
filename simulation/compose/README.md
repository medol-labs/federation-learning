# Local AKI two-center scenario

From the system root, with the local test images, compiled consoles and
`simulation/compose/.env` available:

Before the first deployment, generate synthetic fixtures from the system root:

```sh
node simulation/extensions/fixtures/prepare-aki-fixtures.mjs simulation/reports/aki-local-fixtures
```

The generator requires a new directory and will not overwrite existing data.
It writes a separate CSV for each participant and the matching LSTM input
configuration used by the simulation seed step.

```sh
docker compose --env-file simulation/compose/.env -p fl-aki-local \
  -f operations/extensions/compose-training/docker-compose.yml \
  -f simulation/compose/aki-two-centers.yml \
  up -d --pull never --wait
```

Keep the base deployment template first: Compose resolves bind mounts relative
to that file. The second file selects the scenario's local engine image and
dataset label. It does not submit a training job or verify aggregation.

For the Paillier overlay, build the two engine roles separately from the
runtime-engine repository root:

```sh
docker build -f ../simulation/compose/Dockerfile.local-training-engine -t fl-local/aki-training:task-key .
docker build -f docker/aggregation/Dockerfile --build-arg ENGINE_IMAGE=fl-local/aki-training:task-key -t fl-local/aki-aggregation:task-key .
```

`engine1` and `engine2` run the training image. They receive only their own
enrollment and encrypt their own updates. Only `aggregation-engine` serves
the TLS key API and mounts the wrapping key. For previously prepared
participant enrollment directories rename `custodian-url` to `aggregation-url`;
its value is the same aggregation-engine HTTPS endpoint.
