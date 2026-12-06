import logging

from gemifl.runtime.plugins import get_aggregation_plugin, get_model_plugin
from gemifl.runtime.plugins.registry import compatible_pair, supports_input_config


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
    if config.get("modelParameter", {}).get("modelInputConfig") is not None and not supports_input_config(plugin.code):
        raise ValueError(f"Model plugin {plugin.code} does not support modelInputConfig")
    mode = config.get("modelParameter", {}).get("personalizationMode") or "GLOBAL_ONLY"
    if mode != "GLOBAL_ONLY" and mode not in getattr(plugin, "personalization_modes", ()):
        raise ValueError(f"Model plugin {plugin.code} does not support personalization mode {mode}")
    log.info("Resolved model plugin jobId=%s plugin=%s", config.get("jobId"), plugin.code)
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
