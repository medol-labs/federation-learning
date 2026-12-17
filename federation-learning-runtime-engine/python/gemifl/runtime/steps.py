import logging

from gemifl.runtime.plugins import get_aggregation_plugin, get_model_plugin
from gemifl.runtime.plugins.registry import MODEL_PLUGIN_REGISTRY, compatible_pair


log = logging.getLogger("gemifl.runtime.steps")


def run_platform_step(config: dict) -> None:
    operation = config.get("operation")
    model, algorithm = _model_plugin_code(config), _aggregation_plugin_code(config)
    if model and algorithm:
        model, algorithm = compatible_pair(model, algorithm)
        params = config.get("modelParameter", {})
        if algorithm.participant_checkpoints and (
            (params.get("personalizationMode") or "GLOBAL_ONLY") != "GLOBAL_ONLY"
            or (params.get("updateProtectionType") or "PLAIN") != "PLAIN"
        ):
            raise ValueError(f"{algorithm.code} requires GLOBAL_ONLY and plaintext updates")
        config = {**config, "modelParameter": {**params, "modelPlugin": model.code, "aggregationAlgorithm": algorithm.code}}
    log.info("Running platform step jobId=%s operation=%s nodeName=%s", config.get("jobId"), operation, config.get("nodeName"))
    if operation == "train":
        train(config)
        return
    if operation == "aggregate":
        aggregate(config)
        return
    raise ValueError("operation must be 'train' or 'aggregate'")


def train(config: dict) -> None:
    plugin = get_model_plugin(_model_plugin_code(config))
    from .training_options import validate_options
    params = config.get("modelParameter", {})
    registration = next(p for p in MODEL_PLUGIN_REGISTRY if p.code == plugin.code)
    spec = params.get("modelInputConfig")
    if spec is not None:
        from jsonschema import Draft7Validator
        contract = registration.input_contract
        if not contract:
            raise ValueError(f"Model plugin {plugin.code} does not support modelInputConfig")
        error = next(Draft7Validator(contract["schema"]).iter_errors(spec), None)
        if error:
            raise ValueError(f"Invalid modelInputConfig at {error.json_path}: {error.message}")
    validate_options(registration, params)
    log.info("Training options plugin=%s optimizer=%s parameters=%s", plugin.code, registration.optimizer,
             {k: params[k] for k in ("epochs", "batchSize", "learningRate", "lossFunction", "gradientClippingNorm") if k in params})
    mode = config.get("modelParameter", {}).get("personalizationMode") or "GLOBAL_ONLY"
    if mode != "GLOBAL_ONLY" and mode not in getattr(plugin, "personalization_modes", ()):
        raise ValueError(f"Model plugin {plugin.code} does not support personalization mode {mode}")
    log.info("Resolved model plugin jobId=%s plugin=%s", config.get("jobId"), plugin.code)
    digest = params.get("baseModelArtifactDigest")
    if digest:
        import hashlib
        from pathlib import Path
        from tempfile import TemporaryDirectory
        from .plugins.io import read_artifact_bytes
        content = read_artifact_bytes(config["input"]["globalModel"])
        if hashlib.sha256(content).hexdigest() != digest.lower().removeprefix("sha256:"):
            raise ValueError("Base model SHA-256 mismatch")
        # Use the verified bytes, not a second download of the same URL.
        with TemporaryDirectory() as tmp:
            path = Path(tmp) / ("model.json" if registration.supported_formats == ("JSON",) else "model.pt")
            path.write_bytes(content)
            plugin.train({**config, "input": {**config["input"], "globalModel": str(path)}})
    else:
        plugin.train(config)
    if config.get("jobParameter", {}).get("encryptMethod") == "paillier":
        from gemifl.phe_utils.training_update import protect
        protect(config)


def aggregate(config: dict) -> None:
    plugin = get_aggregation_plugin(_aggregation_plugin_code(config))
    protection = config.get("modelParameter", {}).get("updateProtectionType", "PLAIN")
    if protection not in getattr(plugin, "supported_protection_types", ("PLAIN",)):
        raise ValueError(f"Aggregation plugin {plugin.code} does not support {protection} updates")
    log.info("Resolved aggregation plugin jobId=%s plugin=%s", config.get("jobId"), plugin.code)
    plugin.aggregate(config)


def _model_plugin_code(config: dict) -> str | None:
    model_parameter = config.get("modelParameter", {})
    return (
        model_parameter.get("modelPlugin")
        or model_parameter.get("plugin")
        or config.get("model", {}).get("plugin")
        or model_parameter.get("model")
    )


def _aggregation_plugin_code(config: dict) -> str | None:
    model_parameter = config.get("modelParameter", {})
    aggregation_parameter = config.get("aggregation", {})
    return (
        aggregation_parameter.get("plugin")
        or aggregation_parameter.get("algorithm")
        or model_parameter.get("aggregationPlugin")
        or model_parameter.get("aggregationAlgorithm")
    )
