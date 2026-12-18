# Runtime Engine

Runtime Engine is the training executor used by the Federation Learning platform.
The platform owns business logic, scheduling intent, approvals, audit, lifecycle
state, model versioning, and model-parameter transport. This project only runs a
single platform-dispatched training or aggregation step inside one runtime
container.

## Training preflight and pinned holdouts

Deploy the engine before upgrading the platform. The platform calls
`POST /training/preflight` for initialization and aggregation before submission;
an older engine without this route cannot accept new training submissions.
The initializer checks built-in initialization or an uploaded checkpoint and
reads the pinned central evaluation manifests. Agent jobs check the enabled
model plugin on their actual engine at submission.

Prepare a new directory per evaluation release. Each manifest must specify
`featureSchemaId`, `version`, and `file` plus `sha256` (or multiple `shards`).
Include the feature/label and model-specific fields required by the scorer.
Run where the evaluation files are stored:

```sh
PYTHONPATH=python python -m gemifl.runtime.holdout_catalog /evaluation/release-1 \
  --schema-id "$FEATURE_SCHEMA_ID" --validation val1 validation.json --test test1 test.json
```

Mount the directory read-only, set `RUNTIME_ENGINE_EVALUATION_CONFIG` to its
`index.json` and use the printed JSON as `evaluationConfig`. For Kubernetes
evaluation jobs use the configured per-schema manifest path for the index.
Optional repeated `--training PATH` arguments compare file digests locally;
never transfer participant data for this check. Separate subjects before
export: digest checks cannot detect overlapping subjects in different files.

## Training configuration and checkpoint validation

The plugin contract declares optional settings inside `modelInputConfig`.
For example, extend a mapped LSTM/GRU classifier input with:

```json
{
  "modelArchitectureConfig": {
    "hiddenSize": 24, "numLayers": 2, "headSize": 16,
    "dropout": 0.1, "bidirectional": true
  },
  "trainingOptions": {"weightDecay": 0.001, "lrStepSize": 4, "lrGamma": 0.8}
}
```

The head dropout and dimensions apply to sequence classifiers only. Training
options also apply to the BiLSTM, event GRU, GRU-D and TabNet layouts. The scheduler
steps after local epochs and restarts each round; supply both schedule fields
or neither. Omitted settings preserve previous defaults.

For TabNet, use the following optional fields inside the existing input mapping.
Feature count and output dimensions still come from `features` and `classCount`.
The relaxation factor is independent of the learning-rate multiplier.

```json
{
  "modelArchitectureConfig": {
    "decisionWidth": 12, "attentionWidth": 10,
    "decisionSteps": 4, "relaxationFactor": 1.5
  },
  "trainingOptions": {"weightDecay": 0.001, "lrStepSize": 10, "lrGamma": 0.8}
}
```

For Support uploads the platform verifies the catalog SHA-256 and calls
`POST /initial-models/validate` before dispatching the first round. Register
older uploads again if their catalog digest was calculated from the URI
instead of the file contents, then select the new version in the run config.
Validation accepts logistic JSON or PyTorch state dictionaries, not arbitrary
pickle objects. Text models need a local `pretrainedDirectory` in the engine
evaluation manifest (or the per-configuration manifest). Raw tensors cannot
prove feature semantics; preserve the original column order and normalization.

### Image classifiers

Choose one architecture mapping inside `modelInputConfig.modelArchitectureConfig`.
Class order, input size and RGB normalization remain in the image mapping.

| Plugin | Example architecture settings |
| --- | --- |
| RESNET (BasicBlock) | `{"stage1Blocks":3,"stage2Blocks":4,"stage3Blocks":6,"stage4Blocks":3}` |
| DENSENET | `{"growthRate":12,"initialFeatures":24,"block1Layers":8,"block2Layers":12,"block3Layers":16,"compression":0.5,"smallInputs":false,"dropout":0.1}` |
| DENSENET121 (torchvision) | `{"dropout":0.1}` |

The torchvision topology is fixed. The other two plugins derive their network
dimensions from the same mapping for initialization, training and evaluation.
Changing stage depth requires compatible initial weights or a new built-in initialization.

## Independent holdouts

For central evaluation, set `RUNTIME_ENGINE_EVALUATION_CONFIG` to a trusted
engine-side JSON index. Paths are relative to this index, not supplied by users:

```json
{"datasets":{
  "val01":{"role":"validation","manifest":"validation/manifest.json"},
  "test01":{"role":"test","manifest":"test/manifest.json"}
}}
```

Each manifest uses the existing evaluation format with a matching
`featureSchemaId`, `version`, file or shards, SHA-256 and input mapping.
Pin the two datasets in the training configuration's `evaluationConfig`:

```json
{
  "mode":"CENTRAL_VALIDATION",
  "validationDataset":{"id":"val01","version":"v1","sha256":"<validation digest>"},
  "testDataset":{"id":"test01","version":"v1","sha256":"<test digest>"}
}
```

Replace the placeholders with lowercase 64-character evaluation digests.
Only validation is used for round selection. Keep independent subjects in
each split. The offline evaluator rejects shared shard hashes, but distinct
file hashes do not establish subject independence.
For new training jobs the platform snapshots the evaluation plan during model
registration. After job completion, the selected global model is automatically
queued once its validation metrics arrive. The worker uses the evaluation
runtime and calls `POST /evaluations/test` with the checkpoint, model metadata
and pinned plan. The model catalog records `evaluationSummary.independentTest`
separately from validation and selection. Failed calls retry after 30 and 60
seconds. Interrupted workers release their claim after 20 minutes.
No test is scheduled for validation-only configurations or older snapshots
without an independent test pin. Deploy the updated engine image before enabling
this feature, with both datasets available under the evaluation mount.

For manual verification on the engine with the same index:

```bash
PYTHONPATH=python python3 scripts/evaluate-holdout.py selected.pt selected.json
```

The JSON must include `selectedForJob: true`, `modelScope: "GLOBAL"`,
`modelPlugin`, `modelArtifactDigest`, `featureSchemaId`, `modelInputConfig`,
the pinned `evaluationConfig` and, if required, `trainingRunConfigurationId`.
The command prints metrics to stdout; it does not update platform model selection.

## Runtime Boundary

The Federation Learning platform handles:

- training job creation and cancellation
- participant and node selection
- job, round, and model lifecycle state
- audit records and operational dashboards
- k3s orchestration inputs for dynamic runtime containers
- model parameter transport between nodes and rounds
- training and aggregation artifact collection
- admission of compatible secure rounds and binding each round to its aggregation-engine-issued public key

Runtime Engine handles:

- starting one platform-dispatched job step
- local dataset training
- local aggregation over platform-provided update artifacts
- local metrics, progress, and artifact files

TaskManager, gemicli, and the old node registration server have been removed.
k3s is only the container orchestration layer. It starts runtime containers and
provides service discovery, while the Federation Learning platform remains the
business control plane.

## Install

```bash
cd python
pip install -r requirements.txt
pip install -e .
```

## Container Plugin Profiles

Runtime Engine can be built as profile-specific images so offline deployments do
not have to carry every model dependency in one image. The source code is the
same; `RUNTIME_ENGINE_PLUGIN_PROFILE` controls which model and aggregation
plugin implementations are installed and reported by
`runtime-engine-capabilities`.

```text
profile           model plugins                         aggregation plugins
core              none                                  none
sklearn           SKLEARN_LOGISTIC_REGRESSION           FED_AVG_JSON
pytorch-vision    DenseNet, DenseNet121, ResNet, UNet   FED_AVG_PYTORCH_STATE_DICT
pytorch-tabular   TabNet                                FED_AVG_PYTORCH_STATE_DICT
pytorch-nlp       BERT and Clinical BERT                FED_AVG_PYTORCH_STATE_DICT
pytorch-graph     GCN                                   FED_AVG_PYTORCH_STATE_DICT
full              all built-in plugins                  all built-in plugins
```

Build a profile image:

```bash
node scripts/image-bundle.mjs build \
  --plugin-profile pytorch-vision \
  --version 0.0.1-SNAPSHOT
node scripts/image-bundle.mjs push --plugin-profile pytorch-vision --version 0.0.1-SNAPSHOT
```

Inside the federation-learning workspace, the helper reads the shared generated
`../operations/images/dev/image-config.mjs` configuration. No explicit `--prefix` is
needed: build and push use the configured registry push address and namespace.
The deployment address may differ, but must reach the same registry. See the
[repository build and training workflow](../README.md#build-and-run).

Without workspace registry configuration, the standalone default builds:

```text
fl/federation-learning-runtime-engine:pytorch-vision-0.0.1-SNAPSHOT
```

Or use Docker directly:

```bash
docker build \
  -f docker/pytorch/Dockerfile \
  --build-arg PLUGIN_PROFILE=pytorch-vision \
  -t fl/federation-learning-runtime-engine:pytorch-vision-0.0.1-SNAPSHOT .
```

`RUNTIME_ENGINE_ENABLED_MODEL_PLUGINS` can further restrict a built image to a
comma-separated allowlist of plugin codes or aliases. This only narrows the
reported runtime capabilities; it does not install missing dependencies.

## Entrypoints

Start a platform-controlled runtime node:

```bash
runtime-engine-node --host 0.0.0.0 --port 8080 --node-name Alice --runtime-root ./tmp/runtime-engine
```

The runtime node exposes a small HTTP control API:

```text
GET  /healthz
POST /jobs
GET  /jobs/{jobId}
GET  /jobs/{jobId}/artifacts/{artifactName}
POST /jobs/{jobId}/cancel
```

The request body for `POST /jobs` is one runtime step JSON. The platform should
send a node-local payload containing only the inputs and outputs visible to that
runtime container. Runtime payloads do not include other node addresses.

Run one job from a config file is only a local debugging path:

```bash
runtime-engine-run-job --config python/gemifl/model_config/linear/HorizontalLogisticRegression.json --node-name Alice
```

In platform mode, the Federation Learning platform should not exec
`runtime-engine-run-job` directly. It should create or reuse a runtime container through
k3s, then call `POST /jobs` on that runtime node. The runtime persists the
payload under `runtimeRoot` and invokes the executor internally.

## Platform Dispatch

The platform dispatch flow is:

1. Build one node-local step payload from business state, participant selection,
   model parameters, dataset bindings, artifact paths, and
   KeyAndAttestationManagement outputs.
2. Start or select one runtime container for that step through k3s.
3. Mount platform-managed resources, such as datasets, model input artifacts,
   output paths, and the participant's custody enrollment (never its session's private key).
4. POST the node-local payload to that runtime node.
5. Collect the output artifacts and decide the next train or aggregate step.
6. Poll `GET /jobs/{jobId}` or cancel through `POST /jobs/{jobId}/cancel`.

The runtime accepts platform-owned parameters in the job payload. It does not
derive business decisions locally, discover peer nodes, or transfer parameters
to other runtime containers.

## Job Config Shape

```json
{
  "jobId": "training-job-001-round-3-alice",
  "roundId": 3,
  "nodeName": "Alice",
  "role": "trainer",
  "operation": "train",
  "input": {
    "globalModel": "/workspace/inputs/global_model_round_2.json",
    "dataset": {
      "path": "/workspace/datasets/alice.csv",
      "labelColumn": "y",
      "id": "id"
    }
  },
  "output": {
    "localUpdate": "/workspace/outputs/alice_round_3_update.json",
    "metrics": "/workspace/outputs/alice_round_3_metrics.json"
  },
  "modelParameter": {
    "modelPlugin": "SKLEARN_LOGISTIC_REGRESSION",
    "engine": "python",
    "process": "train",
    "epoch": "10",
    "learningRate": 0.1
  },
  "jobParameter": {
    "encryptMethod": "plain",
    "tryLimit": 100000,
    "tryTimeSleep": 5,
    "loggerLevel": "INFO",
    "paillierPublicKey": "/workspace/secrets/paillier/public_key.pkl",
    "paillierPrivateKey": "/workspace/secrets/paillier/private_key.pkl"
  }
}
```

Aggregation is also a node-local step. The platform supplies all update artifact
references collected from training nodes. A reference may be a local path or an
HTTP(S) URL returned by Support FileUpload storage:

```json
{
  "jobId": "training-job-001-round-3-aggregate",
  "roundId": 3,
  "nodeName": "Aggregator",
  "role": "aggregator",
  "operation": "aggregate",
  "input": {
    "updates": [
      "http://support:8080/api/files/11111111-1111-4111-8111-111111111111/content",
      "http://support:8080/api/files/22222222-2222-4222-8222-222222222222/content"
    ]
  },
  "output": {
    "globalModel": "/workspace/outputs/global_model_round_3.json"
  },
  "modelParameter": {
    "modelPlugin": "SKLEARN_LOGISTIC_REGRESSION",
    "aggregationAlgorithm": "FED_AVG",
    "engine": "python"
  }
}
```

When an update reference is HTTP(S), Runtime Engine sends
`X-MEDOL-INTERNAL-TOKEN` using `MEDOL_SECURITY_INTERNAL_TOKEN`. After an
aggregation job completes, the platform reads the `globalModel` JSON. For
`format: PYTORCH_STATE_DICT` it downloads and registers the binary
`weightArtifact`. For JSON models it registers the JSON itself.

For plaintext PyTorch updates the agent uploads the weights to Support and
submits a JSON descriptor with `format`, a positive `train_size`, and a managed
`weightArtifact` URL. The aggregator can read both files without access to the
participant volume. A legacy raw weight upload lacks the sample count needed
for weighted aggregation. Regenerate such updates for multi-participant jobs.

Embedded mode supports a single plaintext FedAvg participant. Multi-participant
rounds require runtime-engine mode. Encrypted updates require an aggregation
plugin that explicitly supports `HOMOMORPHIC_ENCRYPTED`; both built-in FedAvg
plugins accept plaintext.

`RUNTIME_ENGINE_FILE_ACCESS_BASE_URL` can replace the origin of HTTP(S) file
references while preserving their path and query string. The local Docker
Compose configuration defaults it to `http://host.docker.internal:8080`, because
`localhost:8080` inside the runtime-engine container does not address a Support
service running on the host. Set it to the routable Support endpoint in other
deployments, or leave it empty when stored file URIs are already directly
reachable from Runtime Engine.

## Runtime Plugins

Platform-orchestrated jobs use code-level runtime plugins. The platform stores
and dispatches plugin codes such as `SKLEARN_LOGISTIC_REGRESSION`,
`PYTORCH_DENSENET_CLASSIFIER`, `PYTORCH_TABNET_CLASSIFIER`,
`FED_AVG_JSON`, or `FED_AVG_PYTORCH_STATE_DICT`;
the runtime engine resolves those codes through local registries under
`python/gemifl/runtime/plugins`.

The current built-in plugins are:

```text
Model plugins:
  SKLEARN_LOGISTIC_REGRESSION
  PYTORCH_DENSENET_CLASSIFIER
  PYTORCH_TORCHVISION_DENSENET121_CLASSIFIER
  PYTORCH_RESNET_CLASSIFIER
  PYTORCH_TABNET_CLASSIFIER
  PYTORCH_UNET_2D_SEGMENTER
  PYTORCH_UNET_3D_SEGMENTER
  PYTORCH_BERT_CLASSIFIER
  PYTORCH_CLINICAL_BERT_CLASSIFIER
  PYTORCH_GCN_CLASSIFIER

Aggregation plugins:
  FED_AVG_JSON
  FED_AVG_PYTORCH_STATE_DICT
```

The shorter names `DENSENET`, `RESNET`, `TABNET`, `UNET`, `UNET_3D`, `BERT`,
`CLINICAL_BERT`, and `GCN` are aliases for compatibility. The canonical codes
include the runtime and task shape so the platform can safely present a single
`modelPlugin` selector without separately asking users for architecture,
runtime, and task fields.

`PYTORCH_TORCHVISION_DENSENET121_CLASSIFIER` uses torchvision's DenseNet121
implementation. It accepts ImageFolder-compatible inputs through
`input.dataset.train` and `input.dataset.val`, supports `input.globalModel` as a
local/`file://` state-dict artifact or JSON descriptor, and can optionally load
torchvision's ImageNet weights when `modelParameter.pretrainedWeights` is
`DEFAULT` or `IMAGENET1K_V1`. Leave `pretrainedWeights` empty for offline
deployments unless the weight cache is already present in the image or mounted
runtime environment.

The PyTorch plugins are adapters around the existing legacy model classes. They
expect their training and validation inputs through `input.dataset.train` and
`input.dataset.val` or the equivalent node parameter data source, plus the
model-specific `modelParameter` values required by the underlying class, such as
image folders, CSV column settings, pretrained BERT paths, or graph data files.
They emit a local update descriptor that points at the saved model pickle and
PyTorch state-dict artifacts. Use `FED_AVG_PYTORCH_STATE_DICT` for those
updates; `FED_AVG_JSON` is for JSON weight updates such as the sklearn logistic
regression plugin output.

For legacy PyTorch plugins, `input.globalModel` may be either a parameter JSON
payload or a local/`file://` JSON descriptor containing `weightArtifact` or
`modelArtifact`. The wrapper maps that value to the legacy config
`load_model_path` and calls `set_weights(parameters)` when the artifact contains
named parameters.

Use `runtime-engine-capabilities` to print the registered model and aggregation
plugins for the selected runtime-engine profile:

```bash
RUNTIME_ENGINE_PLUGIN_PROFILE=pytorch-vision runtime-engine-capabilities --pretty
```

The Federation Learning platform does not call this runtime-engine command
directly. Use the output as an operator/developer reference and manually update
the platform dictionary entries that describe available model and aggregation
plugins. New plugins are added by implementing a plugin class and registering it
in `gemifl.runtime.plugins.registry`.

### Participant dataset bindings

Refresh the support dictionary from the repository root with
`node dictionary-init/init-dictionaries.mjs --insert-only` (configure the
support URL and token first). Bind the actual dataset path visible to the
participant, not a schema file. Mount adjacent files in the same directory.
Binding validation happens before a model is selected, so it describes the
dataset, not the subset of channels or feature indices selected for training.

- **TSV**: UTF-8 file with a tab-separated header. Declare feature and label
  columns in Feature Schema. For text training use `"delimiter":"\t"`.
- **GRAPH_JSON**: one JSON object, for example
  `{"x":[[[1,2],[3,4]]],"adj":[[[0,1],[1,0]]],"y":[[1,0]]}`.
  Declare features `x` and `adj`, and one label `y` whose cardinality is the
  binary vector width. Each graph must have a nonempty node matrix, consistent
  feature width and square adjacency matching the node count. For custom keys
  add `<path>.schema.json` with `nodesKey`, `adjacencyKey` and `labelsKey`
  matching the model input configuration. The profile counts graphs and
  node features, not nodes or JSON properties.
- **TENSOR_DATASET**: declare the image key as a feature and the mask key as
  a binary label. For a trusted local PyTorch tensor dictionary run this
  command from the Engine directory on the participant's data preparation
  host (requires PyTorch):

  ```sh
  python scripts/inspect-tensor-dataset.py /data/batch.pt --image-key images --mask-key masks
  ```

  Keep `batch.pt.schema.json` next to `batch.pt`. The script checks shape,
  finite pixels and binary masks. The JVM agent checks the declared dimensions
  and streams the file to verify SHA-256 without deserializing PyTorch objects.
  The digest detects stale summaries, not a forged file and summary pair.
  Regenerate the summary after replacing the data. The profile counts images
  and channels. Neither pixels nor mask contents are included in the summary.

### Model inputs

Set `modelParameter.modelInputConfig` to an object in an Engine job, or edit
the JSON in Training Run Configuration. The plugin selects its layout; do not
send the layout name or a dataset path inside this object. Each participant
supplies its own files through `input.dataset`. Use the same mapping across
participants and rounds. Missing configuration keeps the old loader for the
optional layouts below; pass no mapping rather than an empty object.

| Plugins | Configured input |
| --- | --- |
| Logistic regression | CSV: `{"features":["b","a"],"label":"y"}`. Only these numeric columns, in order. |
| TabNet, HarmoFGL MLP | Same CSV plus `classCount`. TabNet needs every class in training. MLP needs at least two inputs and 2 or 4 classes. |
| DenseNet, torchvision DenseNet121, ResNet | RGB ImageFolder: `{"imageSize":224,"mean":[0.485,0.456,0.406],"std":[0.229,0.224,0.225],"classes":["negative","positive"]}`. Each split must contain the same folders; array order assigns indices. |
| BERT, ClinicalBERT | `{"textFields":["title","body"],"label":"y","classCount":2,"delimiter":",","maxLength":128}`. Join columns in order with spaces. Use comma or tab. Tokenizer comes from the model, not the mapping. |
| U-Net 2D/3D | Local tensor dictionary saved with torch.save: `{"imageKey":"images","maskKey":"masks","channels":[0,1,2]}`. Images [N,C,...], binary masks [N,...]. Select exactly 3 channels for 2D. |
| GCN | Local JSON: `{"nodesKey":"x","adjacencyKey":"adj","labelsKey":"y","featureIndices":[0,1],"classCount":2}`. Each key points to an array of graphs: node matrices, square dense adjacency matrices and binary category vectors respectively. |
| Electrolyte BiLSTM | Ordered `channels` and `label`; ten channels of 12 or 24 steps matching the dataset sidecar. |

CSV and text class labels are zero-based integer indices. Separate validation
files can be supplied via `input.dataset.val` to the legacy loaders; absent a
validation split their local metrics are **not** independent holdout results.
Engine file support does not imply the deployment's agent can bind every format.
See [sequence inputs and contract export](docs/clinical-sequence.md#input-contract-maintenance)
for required LSTM, GRU, Event GRU and GRU-D mappings and export instructions.

### Fixed numeric preprocessing

Training Run Configuration stores the transform in `modelInputConfig.preprocessing`.
Choose Standardize in the model input editor after mapping the columns. The
initial means (0) and standard deviations (1) are identity values, not fitted
estimates. Supply frozen training-only values in the displayed order. Never
fit them separately on validation data or use label or identifier statistics.

```json
{
  "features": ["a", "b"], "label": "y",
  "preprocessing": {
    "method": "STANDARDIZE_V1", "missing": "MEAN",
    "mean": [10, 20], "std": [2, 3]
  }
}
```

Logistic regression, MLP and TabNet apply `(x - mean) / std` in feature order.
`REJECT` fails on missing values; `MEAN` fills them with the supplied mean
(zero after transformation). Infinities are rejected. For LSTM and GRU use
`MASK` and one pair per channel followed by one per static field:

```json
{
  "channels": [["t0", "t1"]], "staticFields": ["age"], "label": "y",
  "preprocessing": {
    "method": "STANDARDIZE_V1", "missing": "MASK",
    "mean": [10, 50], "std": [2, 15]
  }
}
```

Sequence values retain the existing clipping and observation masks. All
standard deviations must be positive. Fixed statistics replace local sidecar
statistics and holdout statistics. The holdout still declares ordered features
and label. An explicitly pinned modelInputConfig must match the job.
Without preprocessing, legacy loaders and sidecars are unchanged.

For replay or inference, pair the checkpoint with the model artifact catalog's
modelInputConfig snapshot, not a later training configuration. A standalone
PyTorch state dictionary does not contain these parameters. This is fixed
preprocessing, not automatic federated estimation of population statistics.

### Shared initial weights

For a first-round `builtin://` model, Platform asks one Engine to materialize
the weights before dispatching the participant plans. An explicit input mapping
is required, even for layouts that can infer dimensions from a local dataset.
The initializer never receives participant data. A pre-existing artifact
bypasses initialization. Subsequent rounds require the previous round's aggregate.

The internal HTTP endpoint returns binary checkpoint bytes (JSON bytes for
logistic regression). For example:

```sh
curl --fail --output initial.pt http://localhost:18080/initial-models \
  -H 'Content-Type: application/json' \
  -d '{"modelPlugin":"PYTORCH_LSTM_CLASSIFIER","modelFormat":"PYTORCH_STATE_DICT","initialSeed":711,"modelInputConfig":{"channels":[["x0","x1"]],"staticFields":[],"label":"y"}}'
```

The configured Engine profile must include the selected plugin. For a remote
Engine set `FL_AGGREGATION_RUNTIME_ENGINE_ENDPOINT` on Platform. Kubernetes uses
the configured training image and a temporary Job without a validation volume.
Expose the Engine API only to trusted callers. The Engine must be able to
download Support files via the URL configured on Agent (`RUNTIME_AGENT_ENGINE_SUPPORT_URL`)
and have the matching internal token.

Platform stores the checkpoint in Support under a deterministic job/configuration
file ID and verifies its digest before dispatch. Plans carry the `file://<uuid>`
reference and SHA-256. Engines verify the downloaded bytes before passing a
local file to the trainer. Plugins without `initial_state(spec)`, including
the BERT variants, require existing model resources instead of scratch initialization.

### Registering Plugins

Runtime plugins are registered in code. There is no dynamic plugin installation
or plugin management API yet.

To add a model plugin:

1. Create a plugin implementation under `python/gemifl/runtime/plugins`.
   The class should expose metadata and implement `train(config)`.

   ```python
   class SklearnLogisticRegressionPlugin:
       code = "SKLEARN_LOGISTIC_REGRESSION"
       aliases = ("linear.LogisticRegression", "SKLEARN_LOGISTIC_REGRESSION")
       supported_formats = ("JSON",)
       supported_tasks = ("BINARY_CLASSIFICATION",)

       def train(self, config: dict) -> None:
           ...
   ```

2. Register it in `MODEL_PLUGIN_REGISTRY` in
   `python/gemifl/runtime/plugins/registry.py`.

   ```python
   PluginRegistration(
       code="SKLEARN_LOGISTIC_REGRESSION",
       aliases=("linear.LogisticRegression", "SKLEARN_LOGISTIC_REGRESSION"),
       module="gemifl.runtime.plugins.sklearn_logistic_regression",
       class_name="SklearnLogisticRegressionPlugin",
       supported_formats=("JSON",),
       supported_tasks=("BINARY_CLASSIFICATION",),
   )
   ```

3. Dispatch training jobs with `modelParameter.modelPlugin`.

   ```json
   {
     "operation": "train",
     "modelParameter": {
       "modelPlugin": "SKLEARN_LOGISTIC_REGRESSION"
     }
   }
   ```

To add an aggregation plugin, follow the same pattern with
`AGGREGATION_PLUGIN_REGISTRY` and implement `aggregate(config)`. Dispatch
aggregation jobs with `aggregation.algorithm` or
`modelParameter.aggregationAlgorithm`.

```json
{
  "operation": "aggregate",
  "aggregation": {
    "plugin": "FED_AVG_JSON"
  }
}
```

`FED_AVG` remains a generic compatibility alias. If a job uses that generic
code, the runtime resolves it to the profile default: `FED_AVG_JSON` for the
sklearn profile and `FED_AVG_PYTORCH_STATE_DICT` for PyTorch profiles. Prefer
dispatching the explicit aggregation plugin code once the platform knows the
model update format.

The registry is intentionally explicit: runtime requests can select a registered
plugin by code, but they cannot import arbitrary Python modules.

## Demo: Tiny ImageNet With DenseNet121

This demo validates the torchvision DenseNet121 plugin with a small
ImageFolder-compatible subset of Tiny ImageNet. It is meant for runtime-engine
smoke testing, not model quality evaluation.

Download Tiny ImageNet on a machine with network access:

```bash
mkdir -p /tmp/fl-demo-data
cd /tmp/fl-demo-data
curl -L -o tiny-imagenet-200.zip http://cs231n.stanford.edu/tiny-imagenet-200.zip
unzip tiny-imagenet-200.zip
```

Create a tiny two-class ImageFolder subset:

```bash
python - <<'PY'
from pathlib import Path
import shutil

source = Path("/Users/bryce/codes/medo/event-modeling/federation-learning/volumes/datasets/tiny-imagenet-200")
target = Path("/Users/bryce/codes/medo/event-modeling/federation-learning/volumes/datasets/tiny-imagenet-densenet-dev")
classes = ["n01443537", "n01629819"]

for split in ["train", "val"]:
    for class_id in classes:
        (target / split / class_id).mkdir(parents=True, exist_ok=True)

for class_id in classes:
    images = sorted((source / "train" / class_id / "images").glob("*.JPEG"))[:20]
    for image in images[:16]:
        shutil.copy2(image, target / "train" / class_id / image.name)
    for image in images[16:20]:
        shutil.copy2(image, target / "val" / class_id / image.name)

print(target)
PY
```

Run the runtime engine container and mount the demo dataset:

```bash
docker run --rm \
  -p 18080:8080 \
  -e RUNTIME_ENGINE_NODE_NAME=local-runtime \
  -e RUNTIME_ENGINE_PLUGIN_PROFILE=pytorch-vision \
  -e RUNTIME_ENGINE_ROOT=/workspace/tmp/runtime-engine \
  -v /tmp/fl-demo-data/tiny-imagenet-densenet-demo:/workspace/datasets/tiny-imagenet-demo:ro \
  -v /tmp/fl-demo-data/runtime-engine-output:/workspace/tmp/runtime-engine \
  fl/federation-learning-runtime-engine:pytorch-vision
```

Submit a DenseNet121 training job from another shell:

```bash
curl -s -X POST http://localhost:18080/jobs \
  -H 'Content-Type: application/json' \
  -d '{
    "jobId": "tiny-imagenet-densenet121-demo",
    "roundId": 1,
    "nodeName": "local-runtime",
    "role": "trainer",
    "operation": "train",
    "input": {
      "dataset": {
        "train": "/workspace/datasets/tiny-imagenet-demo/train",
        "val": "/workspace/datasets/tiny-imagenet-demo/val"
      }
    },
    "output": {
      "localUpdate": "/workspace/tmp/runtime-engine/tiny-imagenet-densenet121-demo/local_update.json",
      "metrics": "/workspace/tmp/runtime-engine/tiny-imagenet-densenet121-demo/metrics.json",
      "weightArtifact": "/workspace/tmp/runtime-engine/tiny-imagenet-densenet121-demo/model_state_dict.pt",
      "modelArtifact": "/workspace/tmp/runtime-engine/tiny-imagenet-densenet121-demo/model.pt"
    },
    "modelParameter": {
      "modelPlugin": "PYTORCH_TORCHVISION_DENSENET121_CLASSIFIER",
      "epochs": 1,
      "learningRate": 0.001,
      "trainBatchSize": 4,
      "validBatchSize": 4,
      "imageSize": 224
    },
    "runtimeRoot": "/workspace/tmp/runtime-engine"
  }'
```

Check job status and output artifacts:

```bash
curl -s http://localhost:18080/jobs/tiny-imagenet-densenet121-demo
cat /tmp/fl-demo-data/runtime-engine-output/tiny-imagenet-densenet121-demo/local_update.json
cat /tmp/fl-demo-data/runtime-engine-output/tiny-imagenet-densenet121-demo/metrics.json
```

For offline deployments, leave `modelParameter.pretrainedWeights` unset. If the
runtime image or mounted cache already contains torchvision's ImageNet weights,
you may set:

```json
{
  "modelParameter": {
    "pretrainedWeights": "IMAGENET1K_V1"
  }
}
```

The demo uses only the runtime-engine API. In the full Federation Learning flow,
the platform should register a model artifact with
`modelPlugin=PYTORCH_TORCHVISION_DENSENET121_CLASSIFIER`, dispatch the execution
plan to the runtime agent, and let the runtime agent call this runtime-engine
job endpoint.

For Paillier FedAvg, see [training-job key custody](docs/paillier-custody.md).
Do not mount a private key, wrapping key, or Vault token into a trainer. The
participant fetches its round's public key and verifies the dispatched fingerprint.

The payload can also include platform correlation identifiers such as
`federationId`, `experimentId`, or `roundId`; the runtime preserves unknown
fields in its persisted config but only acts on the fields needed by the
algorithm.

## Container

The default image is CPU-only. GPU support can be added later with a separate
base image and scheduling policy.

Build the runtime image:

```bash
node scripts/build-images.mjs
```

The image script enables Docker BuildKit, seeds the build from the existing local
image when available, and the Dockerfile uses a persistent pip download cache so
unchanged Python and PyTorch dependencies are not downloaded again.

The default `docker-compose.yml` is intentionally runtime-only and does not
contain a `build` section. This keeps `docker compose up` usable in offline or
unstable-network environments when the image already exists locally.

If you want to build through Docker Compose instead of the image script, use the
build override explicitly:

```bash
docker compose -f docker-compose.yml -f docker-compose.build.yml build federation-learning-runtime-engine
```

Images default to the current host architecture (`linux/arm64` on Apple Silicon,
`linux/amd64` on x86_64). Override the target CPU architecture when needed:

```bash
node scripts/build-images.mjs --platform linux/arm64
```

Do not set `DOCKER_DEFAULT_PLATFORM=linux/amd64` in the runtime `.env` on an ARM
machine unless you intentionally want amd64 emulation. If Docker reports that a
local `linux/arm64` image does not match the specified `linux/amd64` platform,
remove that variable or run `unset DOCKER_DEFAULT_PLATFORM` before `docker compose up`.

Export and import the image for an offline environment:

```bash
node scripts/export-images.mjs --output federation-learning-runtime-engine-images.tar
node scripts/import-images.mjs --output federation-learning-runtime-engine-images.tar
```

Push the image to a registry:

```bash
DOCKER_IMAGE_PREFIX=<registry-host>:5000/fl node scripts/push-images.mjs
```

Build and export in one command:

```bash
node scripts/image-bundle.mjs all
```

The generated image tag includes the plugin profile, for example
`fl/federation-learning-runtime-engine:pytorch-vision-0.0.1-SNAPSHOT`.
Override the image name with `--prefix`, `--image`, and `--version`, or set
`RUNTIME_ENGINE_IMAGE` before running Docker Compose.

Start the local runtime engine:

```bash
docker image inspect fl/federation-learning-runtime-engine:pytorch-vision-0.0.1-SNAPSHOT
docker compose up -d federation-learning-runtime-engine
curl http://localhost:18080/healthz
```

Copy `.env.example` to `.env` to override image name, node name, host port, or
mounted host directories. Runtime artifacts are written under
`../volumes/tmp/runtime-engine` and `../volumes/models/runtime-engine`; datasets
are read from `../volumes/datasets`.

For k3s, run one runtime container per step and expose the HTTP control port
`8080`. k3s dynamically starts and places containers; it does not own FL
business decisions. Parameter transfer happens in the Federation Learning
platform by moving input and output artifacts between train and aggregate steps.
# GB10 / DGX Spark Docker Compose Training

The GB10 deployment uses Linux ARM64 and a CUDA-enabled NVIDIA PyTorch base
image. The default CPU deployment remains unchanged. Install/configure the
host NVIDIA driver and NVIDIA Container Toolkit before starting the container.
Check the pinned base image's driver requirements against the host.

Run from the runtime-engine directory on GB10:

```bash
docker compose -f docker-compose.yml -f docker-compose.gb10.yml build federation-learning-runtime-engine
docker compose -f docker-compose.yml -f docker-compose.gb10.yml up -d federation-learning-runtime-engine
```

Do not add docker-compose.build.yml to these commands: the GB10 override
already contains its build configuration. It defaults to
`nvcr.io/nvidia/pytorch:25.11-py3`, preserves its CUDA torch/torchvision packages,
and installs the pytorch-vision plugin dependencies. Override
`RUNTIME_ENGINE_GB10_BASE_IMAGE` and `RUNTIME_ENGINE_GB10_IMAGE` to use your
validated version or private registry. CPU images cannot be reused for CUDA
training. For offline deployment, build and transfer this ARM64 image first.

Verify a real CUDA operation, not only device discovery:

```bash
docker compose -f docker-compose.yml -f docker-compose.gb10.yml exec federation-learning-runtime-engine python -c 'import torch; print(torch.__version__, torch.version.cuda); assert torch.cuda.is_available(); print(torch.cuda.get_device_name(0)); x=torch.randn(128,128,device="cuda"); print((x@x).sum().item()); torch.cuda.synchronize()'
```

### Generic NVIDIA GPU Compose deployment

The default Compose remains CPU-compatible. For other NVIDIA hosts, use a
validated CUDA-enabled Runtime Engine image, not the default CPU-wheel image:

```bash
export RUNTIME_ENGINE_GPU_IMAGE='<registry>/<namespace>/federation-learning-runtime-engine:<cuda-tag>'
export RUNTIME_ENGINE_GPU_ID=0
docker compose -f docker-compose.yml -f docker-compose.gpu.yml config --quiet
docker compose -f docker-compose.yml -f docker-compose.gpu.yml up -d
docker compose -f docker-compose.yml -f docker-compose.gpu.yml exec federation-learning-runtime-engine python -c 'import torch; assert torch.cuda.is_available(); print(torch.version.cuda, torch.cuda.get_device_name(0)); x=torch.ones(2,device="cuda"); print(x.sum().item()); torch.cuda.synchronize()'
```

The Docker host needs the NVIDIA driver and NVIDIA Container Toolkit configured
for Docker. The image CPU architecture and CUDA support must match the host and
GPU. A GPU reservation alone cannot enable CUDA in a CPU-only PyTorch image.
`device_ids` selects a host GPU; inside this single-GPU container it is `cuda:0`.

For the participant site, use the project-owned
`operations/docker-compose/runtime/participant-gpu.yml` after its regular Compose
files. It sets both the Engine image and the Agent prestarted-image setting.
Set `PARTICIPANT_ENGINE_GPU_IMAGE` and `PARTICIPANT_ENGINE_GPU_ID` in that site's
`.env`. With the merged test deployment, copy that file next to docker-compose.yml
and run `docker compose -f docker-compose.yml -f participant-gpu.yml up -d`.
Two participants may use GPU IDs 0 and 1 when two GPUs exist; using the same GPU
shares VRAM and compute, not GPU isolation. The execution plan must reference
the same GPU image. These overrides are optional and are not automatically
included by the existing delivery packager or test-stack.sh.

The torchvision DenseNet plugin resolves the device in this order:
`modelParameter.device`, `RUNTIME_ENGINE_DEVICE`, then `cpu`. The GB10
override defaults the environment to `cuda`, so Agent requests without a
device also use the GPU. Supported values are `cpu`, `cuda`, `cuda:0` and
`auto`. An explicit CUDA request fails if CUDA is unavailable; only `auto`
falls back to CPU. Remove any existing `RUNTIME_ENGINE_DEVICE=cpu` assignment
from your deployment environment when switching to GB10.

Unified physical memory does not remove PyTorch device semantics. CPU and GPU
allocations share system capacity, so reserve memory for the OS and other
services. Start with one training job and a small batch size, then measure.
The service does not yet enforce a global job concurrency limit. Mixed
precision is not enabled by this change. Other model plugins retain their
existing device behavior.

If an Agent creates the engine container itself, configure it to use this
GB10 Compose configuration and image as well; changing a manually launched
engine does not change the Agent's deployment configuration.
### Per-round model evaluation

Platform sends the Support checkpoint bytes, digest, model plugin and training
input mapping to `POST /evaluations`. In remote mode set
`FL_AGGREGATION_RUNTIME_ENGINE_ENDPOINT` even for embedded aggregation. A valid JSON
logistic model must contain learned weights and bias, not a list of updates.
Unsupported plugins, invalid artifacts and failed evaluations do not complete a round.

Use the same Engine profile and input mapping as training. A validation manifest
contains a nonempty version, the feature schema ID, the validation file (or
ImageFolder directory) relative to the manifest, and its SHA-256, for example:

```json
{"version":"v1","featureSchemaId":"11111111-1111-4111-8111-111111111111","file":"holdout.csv","sha256":"<hex digest>"}
```

For directories use `gemifl.runtime.task_evaluation.dataset_digest` to hash the
ordered relative paths and contents. Text models need a local
`pretrainedDirectory` with the model and tokenizer. The BiLSTM needs a
`sequenceContract` with the training window and target. Binary CSV scorers
also use the manifest's ordered `features` and `label` and, for sequence
models, their preprocessing contract. Never mix training and validation data.

| Task | Accuracy denominator | Additional metrics |
| --- | --- | --- |
| Binary classification | samples | precision, recall, F1 and four confusion counts |
| Multiclass classification | samples | macro and micro F1 |
| Multilabel classification | samples, exact label-set match | macro and micro F1 |
| Binary segmentation | pixels or voxels | pooled foreground Dice and IoU |

Macro F1 averages over all configured classes, counting absent classes as zero.
An entirely empty ground truth and predicted mask gives Dice and IoU of one.
Platform stores the task and observations in Training Round Progress. Only
binary classification populates the four legacy confusion counts.

The bundled synthetic holdout is for the readmission simulation only, not a
clinical benchmark. For another task, mount a separate, immutable validation CSV
and manifest on the engine and set `RUNTIME_ENGINE_EVALUATION_CONFIG` to the
manifest path. Use `python/gemifl/runtime/holdout.json` as the format; set
`featureSchemaId` to the platform schema ID, keep features in training order,
and pin the CSV SHA-256. Do not include validation records in participant
training data or change the manifest between rounds. Predictions use a 0.5
threshold. Fairness is not evaluated.

### HarmoFGL v2

For the reference CSV scenario select the built-in `HARMOFGL_MLP` model, `HARMOFGL` strategy and
`HARMOFGL_V2` aggregation algorithm. Run both engines with the `pytorch-tabular`
or `full` plugin profile and matching images. The platform requires
`FL_AGGREGATION_MODE=runtime-engine`. Use plaintext updates and leave local
adaptation disabled (`GLOBAL_ONLY`). The server computes the personalized models.

The aggregation plugin itself does not require that trainer. An external producer
can submit a PyTorch checkpoint with `state_dict` and a `harmofgl` mapping:
`probeId`, a 1-D floating tensor `embedding`, and string lists `personalKeys`
and `coefficientKeys` (a subset of personalKeys). Use the same model semantics,
parameter groups and ordered public probe definition across participants; regenerate
the embedding from each newly trained state. Arbitrary state dictionaries without
these inputs are not compatible. The reference MLP checkpoint remains supported.
Both aggregation plugins run on the PyTorch profiles independently of the trainer.

For the CSV development scenario, pass
`--scenario csv --aggregation-algorithm HARMOFGL_V2` to
`scripts/init-training-prerequisites.mjs`. The default CSV scenario continues
to select logistic regression and FedAvg. Existing installations can import
the added dictionary entries with the additive import in the dictionary-init README.

Each participant supplies a preprocessed numeric CSV with the same ordered
feature columns, units and preprocessing, a configured label column, and an
optional ID column excluded from training. Select binary labels 0/1 or
set `modelInputConfig.classCount=4` and `taskType=MULTICLASS_CLASSIFICATION`
for the four-class head with labels 0 through 3. Supply a fixed evaluation
manifest with matching feature order and preprocessing to the aggregation engine.
Raw hospital CSV preprocessing and patient-level splitting belong upstream.

The algorithm core in `plugins/harmofgl/model.py` and `aggregation.py` comes
from the supplied HarmoFGL v2 20261028 r1 release. Each round uses sample-weighted
shared parameters, similarity mixing of IFC factors (64 reproducible probes,
FedPub softmax temperature 10), and each participant's own layer coefficients.
Server coefficient optimization and HSIC are disabled as in the delivery
configuration. Feature rank is capped below the input dimension for small tables.
Training uses Adam, sparsity regularization and uniform class weights by default;
the standalone engine accepts shared `classWeights` and `binaryFeatures`
in modelParameter. The distributed engine never pools participant labels to
calculate class weights.

The platform records one checkpoint per contributing runtime. A returning
runtime receives its checkpoint from the immediately preceding round. The agent sends
its runtime ID and the trainer verifies the owner stored in the checkpoint before
loading the weights. A plan for a later round requires the preceding aggregate to
be visible to the platform. A new runtime uses
the sample-weighted public reference model, which is also the artifact scored
by the platform. That accuracy describes the reference model; evaluating a
participant's personalized checkpoint requires its own validation set.

For image classifiers, the engine also offers an adaptation of HarmoFGL's
aggregation rule, not a reproduction of the reference IFC training method.
Select DenseNet121 or the project's default ResNet18 and use plaintext updates.
The aggregation engine needs the selected model implementation installed.
Each update descriptor must carry the same ordered class labels. The server
reconstructs each classifier and compares its logits on the same eight
deterministic synthetic RGB inputs; no participant images are uploaded.
The classifier head is personalized, the floating backbone is sample-weighted,
and each participant retains its own BatchNorm counters. Synthetic-probe
similarity is a heuristic; evaluate personalized accuracy locally.

To seed a two-round DenseNet integration scenario, pass
`--scenario densenet --aggregation-algorithm HARMOFGL_V2 --max-rounds 2`
to `scripts/init-training-prerequisites.mjs`. Both the training and aggregation
engines need torchvision. To add a compatible classifier, register its factory
and head in `plugins/image_artifacts.py`; the aggregation formula is shared.

### FedPer and FedRep

See [Clinical sequence plugins](docs/clinical-sequence.md) for the electrolyte
BiLSTM and AKI sequence-plus-tabular LSTM/GRU training contracts.

Declare model capabilities (`provides`) and aggregation prerequisites
(`requires`) in the runtime plugin registry. The engine validates explicitly
selected pairs before training or aggregation. After changing a registration,
refresh the platform and agent offline contract snapshots from the engine directory:

```sh
python3 scripts/export-plugin-contracts.py \
  ../federation-learning-platform/federation-learning-platform/src/main/resources/runtime-plugin-contracts.json \
  --agent ../federation-learning-platform/federation-learning-runtime-agent/src/main/resources/runtime-plugin-contracts.json \
  --input-examples ../federation-learning-console/src/domain/model-input-examples.json
```

Training jobs pass `epochs`, `learningRate`, `batchSize`, `optimizer`,
`lossFunction` and optional positive `gradientClippingNorm` in `modelParameter`.
Optimizers and losses are fixed by the plugin/task; conflicting values are rejected.
Agents derive `initialSeed` from the base model ID. A seed helps reproducibility
within one runtime version; use a shared checkpoint for exact initialization.

For central validation, `RUNTIME_ENGINE_EVALUATION_CONFIG` may point to
a single manifest or a JSON index keyed by training configuration:
`{"configurations":{"11111111-1111-4111-8111-111111111111":"run/manifest.json"}}`.
Index paths are relative to the index. Unknown configurations are rejected.
For disjoint validation shards, replace the manifest's top-level file and sha256
with `"shards":[{"file":"a.csv","sha256":"..."},{"file":"b.csv","sha256":"..."}]`.
All shards use the same features, labels and version. Counts are added before
calculating accuracy, precision, recall and F1; undefined ratios return null.
These are centrally mounted files, not participant-side evaluation.

For participant-side evaluation the internal Engine API has two separate steps:

1. Send the same checkpoint and evaluation request to each local Engine via
   `POST /evaluations/participant`. Include `runtimeId`, `roundId`,
   `trainingRunConfigurationId`, `featureSchemaId`, `modelPlugin`,
   `modelArtifactDigest`, `modelContent` and an explicit `modelInputConfig.taskType`.
   The local manifest must additionally pin `runtimeId`, `featureSchemaId` and
   the full `modelInputConfig`. Each response contains only the runtime ID,
   contract digest, dataset version and digest, and sufficient statistics.
2. Send the common request without `runtimeId` or `modelContent` to
   `POST /evaluations/merge`. Add `reports` (the list of responses),
   `validationDatasetVersion` (the cohort version) and a separately pinned
   `validationDatasets` map, e.g. `{"node-a":{"version":"v1","sha256":"<digest>"}}`.
   Each runtime must report exactly once. Counts are pooled before computing
   metrics, including exact-match accuracy for multilabel tasks and pixel
   accuracy for segmentation. Digests identify inputs, not caller identity.

The platform defaults to central validation. For federated validation set
`evaluationConfig` in the training run configuration, for example:

```json
{
  "mode": "FEDERATED_VALIDATION",
  "validationDatasetVersion": "holdout-2026-01",
  "validationDatasets": {
    "11111111-1111-4111-8111-111111111111": {
      "version": "v1",
      "sha256": "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
    }
  }
}
```

Replace the example runtime ID and digest with the registered runtime ID
and local validation data digest. Pin all evaluators, independently of the
training sample for each round. Each Agent needs a reachable, trusted
evaluation Engine with its own read-only validation manifest and matching
plugin. Set `RUNTIME_AGENT_EVALUATION_ENDPOINT` on the Agent (e.g.
`http://evaluation-engine:8080`) and `RUNTIME_ENGINE_EVALUATION_CONFIG`
on that Engine. The participant Compose overlay reuses the prestarted
training Engine and reads `evaluation/manifest.json` under
`PARTICIPANT_DATASETS_DIR` by default. For on-demand deployments the
training container may already be gone at this
point. The Agent does not provision the evaluation Engine automatically.
The platform resolves the connected Agent endpoints and calls
`POST /internal/evaluations/participant` with the internal service token.
Missing reports fail the round evaluation without falling back to central data.

These endpoints require trusted orchestration. Counts are plaintext and may disclose information
about small cohorts; this protocol does not provide secure aggregation.

The training form stores Task Type in `modelInputConfig.taskType`. Existing
mappings may omit it to retain the plugin's default behavior. For explicit
tasks the registry defines the allowed losses per plugin, not per modality.
Two-class image models use cross-entropy, whereas sequence binary classifiers
use binary cross-entropy. Multiclass mappings require at least three classes.
GCN uses multilabel targets (one binary value per category); UNet uses
segmentation masks. No regression plugin is registered.

The console export includes both JSON examples and `model-input-contracts.json`
for validation in the create and edit forms. Use the same command with
`--check` to detect registry drift. This snapshot
describes built-in compatibility, not which plugins are installed on a node.
Platform configuration currently rejects phased training because the execution
plan does not yet convey that policy to the agent.

Before accepting a participant plan, Runtime Agent checks its local binding,
the dataset schema and file, the declared engine profile, and the model/aggregation
combination from the platform training configuration. It rejects a plan if the
configuration cannot be retrieved or the input mapping differs. Inspect
`ExecutionPlanRejectedEvent.rejectionReasons` on failure. No Engine needs to
be running at this stage. This is not a check of live CPU/GPU capacity.

Uploaded `file://<UUID>` model references resolve through
`RUNTIME_AGENT_ENGINE_SUPPORT_URL` (defaults to `FEDERATION_LEARNING_SUPPORT_URL`).
Use a Support URL reachable **from the Engine**, not a host-only localhost URL.
Other HTTP(S) artifacts keep their URL. Remote weight availability and tensor
shape compatibility are checked by the trainer when loading the actual model,
before optimization, not by downloading weights into the agent.

The vision engine also registers `FEDPER` and `FEDREP` for plaintext
PyTorch classifier updates. Set `modelParameter.modelPlugin` on the aggregation
job and `modelParameter.aggregationAlgorithm` on both training and aggregation
jobs. FedPer averages the shared backbone by sample count and restores each
participant's own classifier head. FedRep uses the same merge, with one
head-only epoch followed by the configured number of shared-only epochs
(implemented in the torchvision DenseNet121 trainer). The aggregator refuses
ordinary unphased updates for FedRep. Both use the existing full-checkpoint
transport: classifier weights are personalized but are visible to the aggregator.
For round two, supply the matching participant checkpoint as `personalizedBaseModel`.

### FedAMP mixing

Select `FEDAMP` with compatible PyTorch state dictionaries, plaintext updates
and `GLOBAL_ONLY` training. DenseNet121 is the tested example, not an algorithm
requirement. The aggregator sees individual weights (and with the explicit HarmoFGL
contract, embeddings); keeping raw samples local does not hide these from it.
Neither algorithm supports Paillier updates. FedAMP implements the
FedStudy server mixing rule, not its client-side optimizer. Use the same
initial checkpoint and class-to-index mapping on every participant.

For each pair of participants the mixing coefficient is
`0.1 * exp(-squared_distance / (10 * floating_parameter_count))`; the
diagonal is one minus the other coefficients. Floating state entries are
mixed, while integer buffers stay with their owner. The additional
sample-weighted global checkpoint is a reference for evaluation and
initialization of newcomers; it is not a participant's FedAMP result.

The training prerequisite script accepts
`--scenario densenet --aggregation-algorithm FEDAMP --max-rounds 2`.
Both the training and aggregation engines must include this version; select
runtime-engine aggregation rather than embedded aggregation on the platform.
The managed update descriptor must include runtimeId, weightArtifact and
positive train_size. The platform verifies the set of output owners before
recording their files and routes them by aggregate model ID and runtime ID.
## Offline binary inference

Use a trusted export of the selected GLOBAL model artifact catalog row (one
JSON object, including modelInputConfig, modelPlugin, selectedForJob and
modelArtifactDigest), the downloaded weight file and an unlabeled CSV.
The command runs at the participant, checks the SHA-256 against the export
and will not overwrite an existing output file. The metadata itself must
come from a trusted source; the digest does not authenticate the export.

```sh
PYTHONPATH=python python3 -m gemifl.runtime.predict --catalog selected.json \
  --weights model.pt --input features.csv --output predictions.csv
```

Supported binary adapters: logistic regression, HarmoFGL MLP, LSTM and GRU.
Recurrent models require fixed preprocessing in modelInputConfig, not only
local training sidecars. Columns are ordered using that mapping. Predictions
contain the one-based input row number, positive probability and binary class.
For LSTM/GRU, optional modelInputConfig.binaryOptions accepts positiveWeight
(default 1), samplingStrategy (SHUFFLE or BALANCED), decisionThreshold (default
0.5, strictly between 0 and 1) and randomSeed for local training. BALANCED
requires both classes locally. The initial model seed remains independent.
Evaluation and inference use the same threshold. Pin matching input mappings
in validation manifests.
