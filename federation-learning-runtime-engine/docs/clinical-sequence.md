# Clinical sequence plugins

Use a rebuilt `pytorch-tabular` or `full` engine image. Refresh the model-plugin
dictionary on existing deployments. Register the initial artifact as
`PYTORCH_STATE_DICT`, select the corresponding model plugin, and use
`FED_AVG_PYTORCH_STATE_DICT`, plaintext updates and `GLOBAL_ONLY`.
These are round trainers, not replacements for cohort extraction or clinical validation.

Bind a participant-local **training-only CSV** (one prediction window per row)
and, for legacy sequence mappings or electrolyte BiLSTM, mount its adjacent
`<filename>.schema.json` in the training container. With [fixed preprocessing](../README.md#fixed-numeric-preprocessing)
LSTM and GRU use the training configuration instead of the sidecar.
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
{"target":"Na","windowHours":12}
```

## Recurrent binary classification

New models use `PYTORCH_LSTM_CLASSIFIER` or `PYTORCH_GRU_CLASSIFIER`. In the
run configuration, supply ordered numeric channels (one or more equally long
lists of columns), an ordered list of static columns (possibly empty), and
a binary label. The encoder input width is twice the channel count (values
and masks); the window length comes from the mapping. The first channel marks
valid observations. Without fixed preprocessing the adjacent schema file specifies static column order
and matching normalization statistics for all centers. The training plan
selects the plugin. LSTM and GRU can share a CSV, sidecar and validation
manifest when their mappings agree, but need distinct compatible weights.
Legacy modelPlugin values in the sidecar and sequenceContract are ignored.
For example, a one-channel, three-step classifier with no static features can
use `{"channels":[["v0","v1","v2"]],"staticFields":[],"label":"target"}` and
sidecar stats `[[0],[1],[],[]]` for already standardized data.

### Reusing the AKI study weights

Select `PYTORCH_LSTM_CLASSIFIER` or `PYTORCH_GRU_CLASSIFIER`. Use a single architecture's
state dictionary, or the study's `sequence_models.pt` bundle containing
`LSTM` and `GRU` entries with `weights` and `stats`. Bootstrapping without
a file uses a common deterministic initialization. Evaluation cohorts are
not training inputs.

Each row contains binary `y`, ordered static predictors, and six chronological
steps (indices 0..5, left padded with blanks). At each step supply
`scr_i`, `scr_to_index_h_i`, `scr_interval_h_i`, `scr_delta_from_latest_i`
(value minus latest). The plugin standardizes, clips to [-8,8] and appends
observed-value masks. The sidecar contains:

- `staticFeatures`: ordered list of static column names; for study weights
  use the exact `FULL` order from the study's cohort feature contract.
- `stats`: four numeric arrays: sequence means, sequence standard deviations
  (one value per channel each), static means and static standard deviations. Use the
  selected model's saved stats from round one onward, or training-only stats
  fixed across sites for a fresh model. Do not fit on held-out cases.

## Verification

### Platform field mapping

For LSTM and GRU classifier codes including aliases, Define/Update Training Run Configuration requires
Model Input Config JSON. Use the example in the console, then replace its column
names with numeric features and a binary label from the selected schema.
For the AKI study weights only, the four `channels` arrays are in TRAJECTORY order; each contains six column
names, oldest first. Missing first-channel observations mark left padding.
`staticFields` must match the ordered static names for the participant's
normalization statistics. `label` names the binary target. Mapping changes
column names, not units, normalization, clinical meaning or model architecture.
Historical configurations without a mapping must supply it before training.
Channel count and steps are inferred from the mapping, not the plugin name.
All channels must be nonempty and equally long. When reusing weights, match
the original channel order and time window; tensor shapes alone cannot verify them.

The platform snapshots the JSON into participant execution plans. Both local
Compose and Kubernetes forward it as an object in `modelParameter.modelInputConfig`.

### Input contract maintenance

Set `input_layout` in `python/gemifl/runtime/plugins/registry.py` to reuse a
versioned contract from `input_layouts.py`. The plugin must implement the
corresponding input transformation. Leave it unset for plugins without a mapping.
For a new layout define a Draft 7 JSON Schema, one example and semantic rules.
The platform applies the schema first, then checks feature types, label cardinality,
distinct names, equal lengths, dictionary keys and grid limits when specified.
New rule kinds require platform support. Version incompatible layouts separately.

From the engine directory, regenerate both artifacts before building the platform
and console. Append `--check` to verify them without writing files:

```sh
python scripts/export-plugin-contracts.py \
  ../federation-learning-platform/federation-learning-platform/src/main/resources/runtime-plugin-contracts.json \
  --agent ../federation-learning-platform/federation-learning-runtime-agent/src/main/resources/runtime-plugin-contracts.json \
  --input-examples ../federation-learning-console/src/domain/model-input-examples.json
```

### Engine tests

```sh
PYTHONPATH=python:python/tests python -m unittest test_clinical_sequence
```

The engine emits the standard local update descriptor, sample count, weights
and training loss. Second and subsequent rounds load the aggregated state.
The tests exercise training and aggregation; they do not validate clinical
accuracy, cohort eligibility or threshold selection.
## Irregular observations: EventGRU and GRU-D

Use the pytorch-tabular or full profile, PYTORCH_STATE_DICT, BINARY_CLASSIFICATION,
ADAM, BINARY_CROSS_ENTROPY and FED_AVG_PYTORCH_STATE_DICT. If the image uses
an explicit model allowlist, enable the selected code there too. Bootstrap
the MODEL_PLUGIN dictionary and select the plugin on the initial model.

Bind a UTF-8 CSV with one row per sample. Declare events as a STRING feature,
age as a numeric feature and y as a binary label. Example synthetic rows:

```csv
events,age,y
"[[-12,""a"",1],[-6,""b"",2,""<""],[0,""a"",""positive""]]",40,1
[],60,0
```

Each event is [hours relative to prediction, variable, value, optional comparator].
Keep numeric measurements as JSON numbers, qualitative tokens as strings.
Use <, >, ≤ or ≥ only with numbers. Prepare labels, units, timestamps and
sample splits locally. Events outside [-lookbackHours, 0] are rejected.
Variables not selected in the shared list are ignored; [] represents no readings.

PYTORCH_EVENT_GRU_CLASSIFIER modelInputConfig:

```json
{
  "eventsField": "events", "staticFields": ["age"], "label": "y",
  "variables": ["a", "b"], "lookbackHours": 72,
  "stats": {"a": [0, 1], "b": [0, 1], "age": [50, 15]},
  "categories": {"a": ["positive"]}, "positiveWeight": 1
}
```

For PYTORCH_GRUD_CLASSIFIER replace categories with "binHours": 6.
Bins are right-closed and include the oldest boundary in the first bin.
EventGRU pools simultaneous measurements and uses a shared category vocabulary
(unknown text maps to index zero). GRU-D tracks means, masks, bounds, text
presence and log counts. Missing static values use the configured mean.

Freeze variable order, category order and [mean, standard deviation] per model
version. The example statistics are illustrative, not fitted values. Use shared
training-only statistics; never derive these independently per site or round.
No automatic feature selection is performed. Raw research checkpoints and
joblib preprocessors are not an import format. Start with builtin initialization
or a matching state dict. Verify preprocessing parity before reusing any weights.

For engine evaluation use a separate holdout CSV. In its validation manifest
set features to ["events","age"], label to "y", and sequenceContract to the
same input configuration without a plugin identifier. Set file, sha256 and version as
for other binary sequence holdouts.

### Two-center synthetic smoke test

Set both agent settings `RUNTIME_AGENT_CSV_DATASET_LABEL_COLUMNS` and
`RUNTIME_AGENT_LOCAL_RUNTIME_ENGINE_LABEL_COLUMN` to `y` for the events,y CSV.
Wait for both sites' compatible metadata and training approvals before submitting.
For 24 training rows per site, use this run configuration as a smoke-test example:

```json
{"maxRounds":2,"minimumNodesPerRound":2,"localEpochs":5,"batchSize":8,"learningRate":0.003,"optimizer":"ADAM","lossFunction":"BINARY_CROSS_ENTROPY","aggregationAlgorithm":"FED_AVG_PYTORCH_STATE_DICT"}
```

This gives 15 optimizer steps per site per round versus one with a batch of 32
and one local epoch. Check the confusion matrix for single-class predictions.
These settings exercise the pipeline, not a recommended clinical operating point.
