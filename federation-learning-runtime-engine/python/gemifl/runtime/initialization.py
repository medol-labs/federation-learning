"""Build a shared first-round checkpoint without participant data."""
import base64
import hashlib
import io
import json
import math
import os
import threading
from pathlib import Path

from jsonschema import Draft7Validator
from .plugins.registry import MODEL_PLUGIN_REGISTRY, get_model_plugin


_lock = threading.Lock()


def validate_checkpoint(request):
    raw = base64.b64decode(request["modelContent"], validate=True)
    plugin = get_model_plugin(request["modelPlugin"])
    entry = next(item for item in MODEL_PLUGIN_REGISTRY if item.code == plugin.code)
    if entry.input_layout == "text-v1":
        spec = request["modelInputConfig"]
        Draft7Validator(entry.input_contract["schema"]).validate(spec)
        if request["modelFormat"] != "PYTORCH_STATE_DICT":
            raise ValueError("Text checkpoints must be PyTorch state dictionaries")
        path = Path(os.environ["RUNTIME_ENGINE_EVALUATION_CONFIG"])
        manifest = json.loads(path.read_text())
        if "configurations" in manifest:
            path = path.parent / manifest["configurations"][request["trainingRunConfigurationId"]]
            manifest = json.loads(path.read_text())
        directory = path.parent / manifest["pretrainedDirectory"]
        if not directory.is_dir():
            raise ValueError("Text preflight requires a local pretrainedDirectory")
        reference = plugin.evaluation_network(directory, spec["classCount"]).state_dict()
    else:
        reference = _initial_state(dict(request, initialSeed=0), plugin, entry)
    if request["modelFormat"] == "JSON":
        model = json.loads(raw)
        if (model.get("inputMapping", reference["inputMapping"]) != reference["inputMapping"]
                or len(model["weights"]) != len(reference["weights"])
                or not all(type(v) in (float, int) and math.isfinite(v) for v in [*model["weights"], model["bias"]])):
            raise ValueError("Invalid logistic checkpoint dimensions, input mapping or values")
    else:
        import torch
        model = torch.load(io.BytesIO(raw), weights_only=True, map_location="cpu")
        if model.get("runtimeId") is not None:
            raise ValueError("A participant checkpoint cannot initialize a shared model")
        if "schema" in reference:
            if reference["schema"] != model.get("schema"):
                raise ValueError("Initial checkpoint feature schema mismatch")
            reference = reference["state_dict"]
        kind = getattr(plugin, "kind", None)
        if kind in ("LSTM", "GRU") and kind in model:
            from .preprocessing import sequence_contract
            if model[kind]["stats"] != sequence_contract(request["modelInputConfig"])["stats"]:
                raise ValueError("Sequence normalization differs from checkpoint")
            model = model[kind]["weights"]
        state = model.get("state_dict", model)
        if set(state) != set(reference):
            raise ValueError("Checkpoint parameter names differ from requested architecture")
        for key, param in reference.items():
            value = state[key]
            if (not torch.is_tensor(value) or value.shape != param.shape or value.dtype != param.dtype
                    or not torch.isfinite(value).all()):
                raise ValueError(f"Invalid checkpoint shape, dtype or values: {key}")
    return {"sha256": hashlib.sha256(raw).hexdigest()}


def initialize(request):
    code = request.get("modelPlugin")
    if not code:
        raise ValueError("modelPlugin is required")
    plugin = get_model_plugin(code)
    entry = next(item for item in MODEL_PLUGIN_REGISTRY if item.code == plugin.code)
    state = _initial_state(request, plugin, entry)
    if request["modelFormat"] == "JSON":
        return json.dumps(state, allow_nan=False).encode()
    import torch
    output = io.BytesIO()
    torch.save(state, output)
    return output.getvalue()


def _initial_state(request, plugin, entry):
    code = entry.code
    factory = getattr(plugin, "initial_state", None)
    if not factory:
        raise ValueError(f"{code} requires an uploaded checkpoint")
    spec = request.get("modelInputConfig")
    if not spec:
        raise ValueError(f"{code} requires modelInputConfig to initialize without local data")
    Draft7Validator(entry.input_contract["schema"]).validate(spec)
    from .preprocessing import validate_preprocessing
    validate_preprocessing(spec)
    fmt = request["modelFormat"]
    if fmt not in entry.supported_formats or fmt not in ("JSON", "PYTORCH_STATE_DICT"):
        raise ValueError(f"Unsupported initialization format {fmt} for {code}")
    if fmt == "JSON":
        return factory(spec)
    import torch
    seed = request["initialSeed"]
    if type(seed) is not int or not 0 <= seed <= 2147483647:
        raise ValueError("Invalid initialization seed")
    # HTTP worker threads share the CPU RNG. Never alter a training job's RNG.
    with _lock, torch.random.fork_rng(devices=[]):
        torch.random.default_generator.manual_seed(seed)
        return factory(spec)
