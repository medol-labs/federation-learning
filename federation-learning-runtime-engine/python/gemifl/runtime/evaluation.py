"""Evaluate an immutable checkpoint against pinned validation manifests."""

import base64
import csv
import hashlib
import io
import json
import logging
import math
import os
from pathlib import Path
from uuid import UUID


def evaluate(request):
    result = _evaluate(request, participant=False)
    _check_pin(request.get("validationDataset"), result)
    return result


def _check_pin(pin, result):
    if pin is not None and (result["validationDatasetVersion"] != pin["version"]
                            or result["validationDatasetDigest"] != pin["sha256"]):
        raise ValueError("Evaluation dataset version or digest mismatch")


def evaluate_holdout(request, plan):
    """Evaluate the selected artifact, never used in round selection."""
    if request.get("selectedForJob") is not True or request.get("modelScope") != "GLOBAL":
        raise ValueError("A selected global checkpoint is required")
    validation, test = plan["validationDataset"], plan["testDataset"]
    if validation["id"] == test["id"] or validation["sha256"] == test["sha256"]:
        raise ValueError("Test dataset must differ from validation")
    result = _evaluate(dict(request, validationDataset=test), participant=False, validation_pin=validation)
    _check_pin(test, result)
    result["testDatasetDigest"] = result.pop("validationDatasetDigest")
    result["testDatasetVersion"] = result.pop("validationDatasetVersion")
    return result


def participant_report(request):
    from .federated_evaluation import contract
    digest = contract(request)
    result = _evaluate(request, participant=True)
    return dict(runtimeId=request["runtimeId"], contractDigest=digest,
                validationDatasetDigest=result["validationDatasetDigest"],
                validationDatasetVersion=result["validationDatasetVersion"],
                statistics=result["statistics"])


def _pinned_manifest(index, root, pin, role, request, binary):
    item = index.get("datasets", {}).get(pin["id"])
    if not item or item["role"] != role:
        raise ValueError(f"Unknown {role} dataset")
    path = root / item["manifest"]
    config = json.loads(path.read_text())
    if not config.get("featureSchemaId") or config["featureSchemaId"] != request.get("featureSchemaId"):
        raise ValueError("Expected a holdout matching the feature schema")
    if config.get("trainingRunConfigurationId") and config["trainingRunConfigurationId"] != request.get("trainingRunConfigurationId"):
        raise ValueError("Holdout belongs to another training configuration")
    digests = [part["sha256"] for part in config.get("shards", [config])]
    if not digests or len(set(digests)) != len(digests):
        raise ValueError("Expected distinct holdout shards")
    # Binary CSV aggregation hashes the ordered shard list even for one explicit shard.
    digest = digests[0]
    if len(digests) > 1 or (binary and "shards" in config):
        digest = hashlib.sha256(b"".join(bytes.fromhex(d) for d in digests)).hexdigest()
    if config.get("version") != pin["version"] or digest != pin["sha256"]:
        raise ValueError(f"{role} manifest version or digest mismatch")
    return path, config, set(digests)


def _evaluate(request, participant, validation_pin=None):
    spec = request.get("modelInputConfig") or {}
    plugin = request.get("modelPlugin")
    from .plugins.registry import MODEL_PLUGIN_REGISTRY
    entry = next((p for p in MODEL_PLUGIN_REGISTRY if plugin == p.code or plugin in p.aliases), None)
    if not entry:
        raise ValueError("Unknown evaluation plugin")
    task = spec.get("taskType") or entry.supported_tasks[0]
    if "taskType" not in spec and (spec.get("classCount") or len(spec.get("classes", []))) > 2 and "MULTICLASS_CLASSIFICATION" in entry.supported_tasks:
        task = "MULTICLASS_CLASSIFICATION"
    if task not in entry.supported_tasks:
        raise ValueError("Evaluation task not supported by this plugin")
    request = dict(request, modelPlugin=entry.code, scorer=entry.binary_scorer)
    if "preprocessing" in spec:
        from jsonschema import Draft7Validator
        from .preprocessing import validate_preprocessing
        Draft7Validator(entry.input_contract["schema"]).validate(spec)
        validate_preprocessing(spec)
    raw = base64.b64decode(request["modelContent"], validate=True)
    digest = hashlib.sha256(raw).hexdigest()
    if digest != request["modelArtifactDigest"].lower().removeprefix("sha256:"):
        raise ValueError("Aggregated model SHA-256 mismatch")
    # A custom holdout must declare the ordered features used by training.
    configured = os.environ.get("RUNTIME_ENGINE_EVALUATION_CONFIG")
    if not configured:
        raise ValueError("RUNTIME_ENGINE_EVALUATION_CONFIG must identify a fixed validation manifest")
    config_path = Path(configured)
    config = json.loads(config_path.read_text())
    if not participant and request.get("validationDataset") is not None:
        pin = request["validationDataset"]
        index, root = config, config_path.parent
        binary = task == "BINARY_CLASSIFICATION" and bool(entry.binary_scorer)
        role = "test" if validation_pin is not None else "validation"
        config_path, config, shards = _pinned_manifest(index, root, pin, role, request, binary)
        if validation_pin is not None:
            _, _, previous = _pinned_manifest(index, root, validation_pin, "validation", request, binary)
            if shards & previous:
                raise ValueError("Test and validation datasets share a shard")
    elif "configurations" in config:
        key = str(UUID(str(request.get("trainingRunConfigurationId"))))
        if key not in config["configurations"]:
            raise ValueError("No validation manifest for training configuration")
        config_path = config_path.parent / config["configurations"][key]
        config = json.loads(config_path.read_text())
    if config.get("trainingRunConfigurationId") and config["trainingRunConfigurationId"] != request.get("trainingRunConfigurationId"):
        raise ValueError("Validation manifest belongs to another training configuration")
    if config.get("featureSchemaId") and request.get("featureSchemaId") != config["featureSchemaId"]:
        raise ValueError("Validation dataset belongs to a different feature schema")
    pinned = config.get("modelInputConfig")
    if pinned is not None and ("preprocessing" in pinned or "preprocessing" in spec) and pinned != spec:
        raise ValueError("Validation mapping differs from training")
    if participant:
        if not request.get("runtimeId") or request["runtimeId"] != config.get("runtimeId"):
            raise ValueError("Validation manifest belongs to another runtime")
        if not config.get("featureSchemaId") or spec.get("taskType") != task:
            raise ValueError("Participant evaluation requires a pinned schema and explicit task")
        if config.get("modelInputConfig") != spec:
            raise ValueError("Validation mapping differs from training")
    if task != "BINARY_CLASSIFICATION" or not entry.binary_scorer:
        from jsonschema import Draft7Validator
        from .task_evaluation import evaluate_network
        Draft7Validator(entry.input_contract["schema"]).validate(spec)
        return dict(evaluate_network(entry, task, spec, raw, config, config_path.parent), modelArtifactDigest=digest)
    if "preprocessing" in spec and entry.input_layout == "sequence-classifier-v1":
        from .preprocessing import sequence_contract
        fixed = sequence_contract(spec)
        for key in ("mappedChannels", "staticFeatures"):
            if config.get("sequenceContract", {}).get(key, fixed[key]) != fixed[key]:
                raise ValueError("Validation sequence order differs from training")
        config["sequenceContract"] = fixed
    if entry.input_layout in ("event-sequence-v1", "time-grid-v1", "sequence-classifier-v1"):
        from jsonschema import Draft7Validator
        contract = dict(config["sequenceContract"])
        contract.pop("modelPlugin", None)  # Legacy dataset metadata, not a model selector.
        if entry.input_layout == "sequence-classifier-v1":
            if not {"mappedChannels", "staticFeatures", "stats"} <= contract.keys() or "eventsField" in contract:
                raise ValueError("Expected a mapped sequence holdout with normalization statistics")
            inputs = dict(channels=contract["mappedChannels"], staticFields=contract["staticFeatures"], label=config["label"])
        else:
            inputs = contract
        if not Draft7Validator(entry.input_contract["schema"]).is_valid(inputs):
            raise ValueError("Incompatible sequence holdout input layout")
        if spec and any(inputs.get(key) != value for key, value in spec.items()
                        if key not in ("taskType", "preprocessing", "binaryOptions", "modelArchitectureConfig", "trainingOptions")):
            raise ValueError("Validation sequence order differs from training")
    if "shards" not in config:
        result = _evaluate_shard(request, raw, digest, config_path, config)
    else:
        shards = config["shards"]
        if not shards or len({item["sha256"] for item in shards}) != len(shards):
            raise ValueError("Expected distinct validation shards")
        results = [_evaluate_shard(request, raw, digest, config_path,
                                   dict(config, file=item["file"], sha256=item["sha256"])) for item in shards]
        result = dict(results[0])
        for key in ("evaluatedSampleCount", "truePositiveCount", "trueNegativeCount", "falsePositiveCount", "falseNegativeCount"):
            result[key] = sum(part[key] for part in results)
        result["validationDatasetDigest"] = hashlib.sha256(
            b"".join(bytes.fromhex(item["sha256"]) for item in shards)).hexdigest()
    tp, tn = result["truePositiveCount"], result["trueNegativeCount"]
    fp, fn = result["falsePositiveCount"], result["falseNegativeCount"]
    from .federated_evaluation import summarize
    result.update(summarize(task, result["evaluatedSampleCount"], tp + tn, 0, [tp], [fp], [fn]))
    return result


def _evaluate_shard(request, raw, digest, config_path, config):
    plugin = request["modelPlugin"]
    data = (config_path.parent / config["file"]).read_bytes()
    data_digest = hashlib.sha256(data).hexdigest()
    if data_digest != config["sha256"] or not config["version"].strip():
        raise ValueError("Invalid validation dataset version or SHA-256")
    features, label = config["features"], config["label"]
    mapping = request.get("modelInputConfig") or {}
    if mapping.get("label", label) != label or mapping.get("features", features) != features:
        raise ValueError("Validation mapping differs from training")
    rows = csv.DictReader(io.StringIO(data.decode("utf-8-sig")))
    if len(set(features + [label])) != len(features) + 1 or not set(features + [label]).issubset(rows.fieldnames or []):
        raise ValueError("Validation schema does not match model")
    scorer = request["scorer"]
    scores = scorer(plugin, raw, dict(config, modelInputConfig=mapping), data,
                    csv.DictReader(io.StringIO(data.decode("utf-8-sig"))))
    cutoff = logit_threshold(mapping)
    counts = [[0, 0], [0, 0]]
    for row, score in zip(rows, scores, strict=True):
        if row[label] not in ("0", "1") or not math.isfinite(score):
            raise ValueError("Invalid validation row")
        counts[int(row[label])][int(score >= cutoff)] += 1
    (tn, fp), (fn, tp) = counts
    n = tn + fp + fn + tp
    if not n:
        raise ValueError("Empty validation dataset")
    if tn + fp and fn + tp and (tp + fp == 0 or tn + fn == 0):
        logging.getLogger(__name__).warning(
            "Single-class predictions on mixed-label holdout: plugin=%s digest=%s "
            "predictedClass=%d samples=%d tp=%d tn=%d fp=%d fn=%d",
            plugin, digest, int(tp + fp > 0), n, tp, tn, fp, fn,
        )
    return dict(modelArtifactDigest=digest, validationDatasetVersion=config["version"],
                validationDatasetDigest=data_digest, evaluatedSampleCount=n,
                truePositiveCount=tp, trueNegativeCount=tn, falsePositiveCount=fp,
                falseNegativeCount=fn, globalAccuracy=(tp + tn) / n)


def logit_threshold(mapping):
    value = mapping.get("binaryOptions", {}).get("decisionThreshold", .5)
    if type(value) not in (int, float) or not 0 < value < 1:
        raise ValueError("decisionThreshold must be strictly between 0 and 1")
    return math.log(value) - math.log1p(-value)
