# Clinical sequence plugins

Use a rebuilt `pytorch-tabular` or `full` engine image. Refresh the model-plugin
dictionary on existing deployments. Register the initial artifact as
`PYTORCH_STATE_DICT`, select the corresponding model plugin, and use
`FED_AVG_PYTORCH_STATE_DICT`, plaintext updates and `GLOBAL_ONLY`.
These are round trainers, not replacements for cohort extraction or clinical validation.

Bind a participant-local **training-only CSV** (one prediction window per row)
and mount its adjacent `<filename>.schema.json` at the same path in the training
container. Use the agent's configured label column (default example: `y`).
Define matching numeric features in the platform dataset schema. Do not include
patient identifiers as features. Split by patient before preparing files.
Keep the same label mapping, schema, units, preprocessing and initial artifact
at all sites. A raw PyTorch weight dictionary alone cannot attest these.

## Electrolyte classification

Select `PYTORCH_ELECTROLYTE_BILSTM`. The original four `best_{Na,K}_{12,24}h.pth`
files can be used directly as initial weights; match the target and window.
The observed values must already have the original transformations and scaling.
Blank CSV cells denote unobserved features; numeric zero denotes an observed zero.
Columns are `<feature>_<hour>` (oldest first); the fixed feature list is
`ELECTROLYTES` in the plugin. Labels 0/1/2 denote low/normal/high.
Convert a participant's existing preprocessed tensors without refitting a scaler:

```sh
python scripts/prepare-electrolyte-csv.py /local/processed_data /local/train.csv --target Na --hours 12
```

This also writes `/local/train.csv.schema.json`:

```json
{"modelPlugin":"PYTORCH_ELECTROLYTE_BILSTM","target":"Na","windowHours":12}
```

## AKI binary classification

Select `PYTORCH_AKI_LSTM` or `PYTORCH_AKI_GRU`. Use a single architecture's
state dictionary, or the study's `sequence_models.pt` bundle containing
`LSTM` and `GRU` entries with `weights` and `stats`. Bootstrapping without
a file uses a common deterministic initialization. Evaluation cohorts are
not training inputs.

Each row contains binary `y`, ordered static predictors, and six chronological
steps (indices 0..5, left padded with blanks). At each step supply
`scr_i`, `scr_to_index_h_i`, `scr_interval_h_i`, `scr_delta_from_latest_i`
(value minus latest). The plugin standardizes, clips to [-8,8] and appends
observed-value masks. The sidecar contains:

- `modelPlugin`: the chosen AKI plugin code.
- `staticFeatures`: ordered list of static column names; for study weights
  use the exact `FULL` order from the study's cohort feature contract.
- `stats`: four numeric arrays: sequence means, sequence standard deviations
  (four values each), static means and static standard deviations. Use the
  selected model's saved stats from round one onward, or training-only stats
  fixed across sites for a fresh model. Do not fit on held-out cases.

## Verification

```sh
PYTHONPATH=python:python/tests python -m unittest test_clinical_sequence
```

The engine emits the standard local update descriptor, sample count, weights
and training loss. Second and subsequent rounds load the aggregated state.
The tests exercise training and aggregation; they do not validate clinical
accuracy, cohort eligibility or threshold selection.
