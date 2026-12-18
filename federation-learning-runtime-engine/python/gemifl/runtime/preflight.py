"""Validate a specific job against this engine, without submitting or storing a job."""
import json
import os
from pathlib import Path

from .evaluation import _pinned_manifest
from .initialization import _initial_state, validate_checkpoint
from .plugins.registry import MODEL_PLUGIN_REGISTRY, get_aggregation_plugin, get_model_plugin
from .task_evaluation import dataset_digest


def check(request):
    role = request["role"]
    if role == "aggregation":
        if not request.get("aggregationAlgorithm"):
            raise ValueError("Missing aggregation algorithm")
        get_aggregation_plugin(request["aggregationAlgorithm"])
        return {"ready": True}
    if role != "initialization" or not request.get("modelPlugin"):
        raise ValueError("Expected initialization role and a model plugin")
    plugin = get_model_plugin(request["modelPlugin"])
    entry = next(item for item in MODEL_PLUGIN_REGISTRY if item.code == plugin.code)
    plan = request.get("evaluationConfig") or {}
    if plan.get("mode") == "CENTRAL_VALIDATION" and "validationDataset" in plan:
        check_holdouts(request, plan, entry)
    if "modelContent" in request:
        return {"ready": True, **validate_checkpoint(request)}
    _initial_state(request, plugin, entry)
    return {"ready": True}


def check_holdouts(request, plan, entry):
    path = Path(os.environ["RUNTIME_ENGINE_EVALUATION_CONFIG"])
    index = json.loads(path.read_text())
    spec = request.get("modelInputConfig") or {}
    binary = spec.get("taskType", entry.supported_tasks[0]) == "BINARY_CLASSIFICATION" and bool(entry.binary_scorer)
    seen = set()
    for role in ("validation", "test"):
        pin = plan.get(role + "Dataset")
        if pin is None:
            continue
        manifest, config, digests = _pinned_manifest(index, path.parent, pin, role, request, binary)
        if seen.intersection(digests):
            raise ValueError("Test and validation datasets share a shard")
        seen.update(digests)
        for part in config.get("shards", [config]):
            source = manifest.parent / part["file"]
            if not source.exists() or dataset_digest(source) != part["sha256"]:
                raise ValueError(f"{role} data missing or digest mismatch")
