# Two-center model acceptance

Run from the Federation Learning root. Use a new fixture directory per plugin:

```sh
node simulation/extensions/fixtures/prepare-aki-fixtures.mjs simulation/reports/lstm LSTM
node simulation/extensions/fixtures/prepare-aki-fixtures.mjs simulation/reports/gru GRU
```

The two sets have identical synthetic CSVs (24 and 40 rows) and a separate 17-row
holdout. The CSV sidecars and holdout manifest are identical too. Mount
center-1 and center-2 from one set on the corresponding agents and trainers,
and its holdout on the evaluator. Keep these mounts unchanged between jobs.
Use the matching seed-inputs.json for each architecture's model and profile.

After a real job reaches a terminal state and the projections have settled, supply a
trusted local Compose deployment manifest and expected results, for example:

```sh
node simulation/extensions/scenarios/verify-training-lineage.mjs "$DEPLOYMENT" "$LSTM_JOB" PYTORCH_LSTM_CLASSIFIER 2 MAX_ROUNDS
node simulation/extensions/scenarios/verify-training-lineage.mjs "$DEPLOYMENT" "$GRU_JOB" PYTORCH_GRU_CLASSIFIER 1 TARGET_REACHED
```

These success examples require at least one eligible checkpoint. The second
requires an explicit target reached in round one. For binary classification,
both the validation labels and the predictions must cover both classes, and
at least one true positive and one true negative are required.
The selection metric must be defined. An ineligible checkpoint can seed the
next round but cannot reach a target or replace a previous winner.

For a negative test, if all rounds predict only negatives (e.g. TP=0, TN=11,
FP=0, FN=6), the accuracy of 11/17 must not trigger success even at a 0.1
target. Check the actual configured round limit, not the old early-stop round:

```sh
node simulation/extensions/scenarios/verify-training-lineage.mjs "$DEPLOYMENT" "$LSTM_JOB" PYTORCH_LSTM_CLASSIFIER 2 NO_ELIGIBLE_CHECKPOINT
```

This verifies a **failed** job and final round with no selected artifact.
Do not substitute this expectation for a successful training acceptance run.
The checker does not submit jobs or grant case approval. It reads the internal
token from the deployment's envFile, queries each participant and the platform,
and downloads global checkpoints only from the configured support origin.
It fails on missing or reused updates, broken checkpoint ancestry, mismatched
configuration or evaluation metadata, a bad SHA-256, or a final model other
than the first highest-scoring eligible checkpoint. Retain stdout with the run report.
These synthetic runs test integration, not clinical performance.

## Checkpoint acceptance

The selection metric ranks eligible checkpoints. The target score and patience
control early stopping. Set independent limits in the training configuration's
evaluationConfig, for example:

```json
{
  "mode": "CENTRAL_VALIDATION",
  "qualityGate": {"minimumMetrics": {"RECALL": 0.75, "SPECIFICITY": 0.65, "F1": 0.7}}
}
```

The same optional gate applies to FEDERATED_VALIDATION. Set modelInputConfig.taskType
explicitly for task-specific limits. ACCURACY applies to every task. Binary tasks
also accept PRECISION, RECALL, SPECIFICITY, F1 and BALANCED_ACCURACY; multiclass and
multilabel accept MACRO_F1 and MICRO_F1; segmentation accepts DICE and IOU.
Missing required scores fail the gate. Upgrade evaluators and mergers together
with the platform: nonbinary jobs require the NON_DEGENERATE observation.
Earlier completed jobs are not reclassified. Drain pending completion commands
before upgrade: a new completion requires the job's selection receipt.

An evaluator error is distinct from an ineligible model. Use the round monitor
to retry the same checkpoint (permission retry_global_model_evaluation:execute).
Two manual retries are allowed after the first failure. A third failure ends the
job with EVALUATION_FAILED. The operation does not retrain the participants.

## Engine-only regression

Use a new output directory each time. The first command retains the historical
synthetic row-index labels; the second is a positive control with a known signal
and a longer local training schedule. They are not a model comparison.

```sh
export PYTHONPATH=federation-learning-runtime-engine/python
python3 simulation/extensions/scenarios/verify-sequence-quality.py tmp/sequence-negative
python3 simulation/extensions/scenarios/verify-sequence-quality.py tmp/sequence-positive --signal-control
```

Each run trains LSTM and GRU on two separate CSVs (24 and 40 rows), aggregates
two rounds, checks unlabeled predictions against the 17-row holdout and saves
each architecture's evidence.json. The example gate requires recall and
specificity of at least 0.5. These checks use local engine calls, not platform
commands, network deployments or catalog publication.
