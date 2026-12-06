# Two-center AKI LSTM acceptance test

Case ID: `aki-lstm-two-centers`. Select the same snapshot for Compose or K3d.
The deployment supplies the image reference, architecture, endpoints and credentials.
Its engines must support `PYTORCH_LSTM_CLASSIFIER` and `FED_AVG_PYTORCH_STATE_DICT`.

From the federation-learning root:

```sh
node simulation/extensions/fixtures/prepare-aki-fixtures.mjs /tmp/aki-fixtures
node simulation/src/cases.mjs select simulation/cases/catalog.json \
  /tmp/aki-plan.json simulation/pipelines/case-selection-aki.json
```

Use a ready two-agent deployment. Mount the corresponding CSV and its adjacent
`.schema.json` per participant. Prepare the CSV dataset bindings with numeric
feature columns (header except `y`), binary label `y`, and the same feature schema
and federation. Register the model plugin, a compatible initial model or a
built-in initialization, and the image profile. Prepare a **fresh Draft** run
configuration using the generated `model-input-config.json` as the value of
`modelInputConfig` (2 rounds, minimum nodes 2, plaintext PyTorch FedAvg). The default
CSV initialization config is for a different model and is not an AKI fixture.

Once case-specific data preparation has produced a manifest bound to the selected
plan, run the standard HTTP executor:

```sh
node simulation/src/execute-cases.mjs /tmp/aki-plan.json "$DEPLOYMENT_MANIFEST" \
  "$AKI_DATA_MANIFEST" "$HTTP_EXECUTOR_CONFIG" "$NEW_REPORT"
```

Use `simulation/pipelines/compose-http-executor.json` for Compose or
`simulation/pipelines/http-executor.json` for the K3d gateway.
The assertions precede job creation and verify the selected configuration, both
participants, two linked rounds and downloaded artifact digests. Preserve the
report and platform records. A blocked preflight, mocked HTTP tests or a stale
report from a different job is not an end-to-end pass.
