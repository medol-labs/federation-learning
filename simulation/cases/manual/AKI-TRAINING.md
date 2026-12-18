# Two-center AKI LSTM acceptance test

Case ID: `aki-lstm-two-centers`. Select the same snapshot for Compose or K3d.
The deployment supplies the image reference, architecture, endpoints and credentials.
Its engines must support `PYTORCH_LSTM_CLASSIFIER` and `FED_AVG_PYTORCH_STATE_DICT`.

## Isolated K3d verification on fl-test

Use a separate worker directory with published ARM64 images and the standard
Simulation test environment credentials. The verification environment reserves
31680-31682 and API port 6557. Prepare a deployment JSON from
`simulation/pipelines/deployment.json-example` with clusterName `fl-simulation-verify`,
kubeconfigFile `simulation/reports/verify.kubeconfig`, gatewayUrl
`http://192.168.50.2:31680`, participantAccess.hostPortStart 31681 and capacity 2.
Set bindings.artifactPublicBaseUrl to the gateway URL plus
`/api/federation-learning-support`, imageVersion to the published version and
images.federation-learning-aggregation-runtime-engine to the LSTM-capable engine.
Set FL_RUNTIME_ENGINE_IMAGE to the corresponding participant engine reference
when not using the default pytorch-tabular tag convention.

Run from the worker project root, with a fresh run ID. Skip completed stages on resume.

```sh
export MEDOL_PIPELINE_RUN_ID=sim-verify1
export MEDOL_DEPLOYMENT_CONFIG=simulation/reports/deployment-verification.json
export MEDOL_CASE_SELECTION=simulation/pipelines/case-selection-aki.json
node simulation/src/prepare-environment.mjs simulation/pipelines/environment-verification.json
node simulation/src/task.mjs simulation/pipelines/tasks.json deploy
node simulation/src/task.mjs simulation/pipelines/tasks.json select-cases
node simulation/src/task.mjs simulation/pipelines/tasks.json prepare-baseline
node simulation/src/task.mjs simulation/pipelines/tasks.json prepare-case
node simulation/src/task.mjs simulation/pipelines/tasks.json test
```

The K3d case preparation enrolls the participants, provisions per-worker synthetic
CSVs and schemas and mounts validation/test fixtures on the isolated aggregation
engine. The approved case checks training and artifacts; separately confirm
`evaluationSummary.independentTest.status` on the selected model after completion.

### Regression variants

Run one case per isolated deployment, with a fresh run ID. Set the selection
before select-cases and retain it through test. The profile must include
the listed model and aggregation plugins in the actual deployed images.

| MEDOL_CASE_SELECTION under simulation/pipelines | FL_SIMULATION_CSV_MODEL | Expected |
| --- | --- | --- |
| case-selection-aki.json | unset | LSTM, two FedAvg rounds |
| case-selection-aki-secure.json | unset | LSTM, Paillier enabled |
| case-selection-aki-fedamp.json | unset | LSTM, participant checkpoints |
| case-selection.json | GRU | GRU, one round |
| case-selection.json | TABNET | TabNet, one round |
| case-selection.json | LOGISTIC | Logistic regression, one round |

The last three use the generic approved two-participant CSV case. Check the
selected plugin in the configuration; generic assertions do not verify its name.
Image models require an ImageFolder workflow, not this CSV case.

## Standalone fixture generation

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
