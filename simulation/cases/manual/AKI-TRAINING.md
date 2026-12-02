# Two-center AKI LSTM acceptance test

Image: `192.168.50.2:5000/fl/federation-learning-runtime-engine:pytorch-tabular-aki-sim-20261202`
(linux/arm64, manifest `sha256:78146a74d24ca3dcdb9d9a39559f0ff4923f1c6b6236e99bf8257e28eecade23`).
This is a versioned test image, not a production model.

From the federation-learning root:

```sh
node simulation/extensions/fixtures/prepare-aki-fixtures.mjs /tmp/aki-fixtures
node simulation/src/cases.mjs select simulation/cases/approved/aki-training-v1.json \
  /tmp/aki-plan.json simulation/pipelines/case-selection-aki.json
```

Use a ready two-agent deployment. Mount the corresponding CSV and its adjacent
`.schema.json` per participant. Prepare the CSV dataset bindings with numeric
feature columns (header except `y`), binary label `y`, and the same feature schema
and federation. Register the model plugin, a compatible initial model or a
built-in initialization, and the image profile. Prepare a **fresh Draft** run
configuration (2 rounds, minimum nodes 2, plaintext PyTorch FedAvg). The default
CSV initialization config is for a different model and is not an AKI fixture.

Once case-specific data preparation has produced a manifest bound to the selected
plan, run the standard HTTP executor:

```sh
node simulation/src/execute-cases.mjs /tmp/aki-plan.json "$DEPLOYMENT_MANIFEST" \
  "$AKI_DATA_MANIFEST" simulation/pipelines/http-executor.json "$NEW_REPORT"
```

The assertions precede job creation and verify the selected configuration, both
participants, two linked rounds and downloaded artifact digests. Preserve the
report and platform records. A blocked preflight, mocked HTTP tests or a stale
report from a different job is not an end-to-end pass.
