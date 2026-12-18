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

For secure training, first deploy the appropriate [Operations package](../../operations/extensions/secure-aggregation/README.md).
Select `simulation/pipelines/case-selection-aki-secure.json` and use the same
prepare-case and test tasks as for ordinary training. No cluster changes or
key generation are part of this case.
