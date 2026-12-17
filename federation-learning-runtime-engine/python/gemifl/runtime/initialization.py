"""Build a shared first-round checkpoint without participant data."""
import io
import json
import threading

from jsonschema import Draft7Validator
from .plugins.registry import MODEL_PLUGIN_REGISTRY, get_model_plugin


_lock = threading.Lock()


def initialize(request):
    code = request.get("modelPlugin")
    if not code:
        raise ValueError("modelPlugin is required")
    plugin = get_model_plugin(code)
    entry = next(item for item in MODEL_PLUGIN_REGISTRY if item.code == plugin.code)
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
        return json.dumps(factory(spec), allow_nan=False).encode()
    import torch
    seed = request["initialSeed"]
    if type(seed) is not int or not 0 <= seed <= 2147483647:
        raise ValueError("Invalid initialization seed")
    # HTTP worker threads share the CPU RNG. Never alter a training job's RNG.
    with _lock, torch.random.fork_rng(devices=[]):
        torch.random.default_generator.manual_seed(seed)
        state = factory(spec)
        output = io.BytesIO()
        torch.save(state, output)
        return output.getvalue()
