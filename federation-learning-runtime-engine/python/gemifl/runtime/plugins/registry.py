from __future__ import annotations

import os
from dataclasses import dataclass
from importlib import import_module
from typing import Callable

from ..binary_scorers import logistic_scores, mlp_scores, sequence_scores

from .input_layouts import INPUT_LAYOUTS


@dataclass(frozen=True)
class PluginRegistration:
    code: str
    aliases: tuple[str, ...]
    module: str
    class_name: str
    supported_formats: tuple[str, ...] = ()
    supported_update_formats: tuple[str, ...] = ()
    profiles: tuple[str, ...] = ("full",)
    provides: tuple[str, ...] = ()
    requires: tuple[str, ...] = ()
    participant_checkpoints: bool = False
    optimizer: str | None = None
    loss_function: str | None = None
    input_layout: str | None = None
    local_adaptation: bool = False
    task_loss: str | tuple[str, ...] | None = None
    binary_scorer: Callable | None = None

    @property
    def task_losses(self):
        loss = self.task_loss or self.loss_function
        if not loss:
            return {}
        if isinstance(loss, str):
            return dict.fromkeys(self.supported_tasks, loss)
        return dict(zip(self.supported_tasks, loss, strict=True))

    @property
    def input_contract(self):
        return INPUT_LAYOUTS[self.input_layout] if self.input_layout else None

    @property
    def supported_tasks(self):
        if not self.input_contract:
            return ()
        return tuple(self.input_contract["schema"]["properties"]["taskType"]["enum"])


PROFILE_ALIASES = {
    "all": "full",
    "base": "core",
    "pytorch": "full",
    "torchvision": "pytorch-vision",
    "vision": "pytorch-vision",
    "tabular": "pytorch-tabular",
    "nlp": "pytorch-nlp",
    "graph": "pytorch-graph",
}


MODEL_PLUGIN_REGISTRY = (
    *(PluginRegistration(code=code, aliases=(), module="gemifl.runtime.plugins.event_sequence",
                         binary_scorer=sequence_scores,
                         class_name=cls, supported_formats=("PYTORCH_STATE_DICT",),
                         profiles=("pytorch-tabular", "full"),
                         optimizer="ADAM", loss_function="BINARY_CROSS_ENTROPY", input_layout=layout)
      for code, cls, layout in (
          ("PYTORCH_EVENT_GRU_CLASSIFIER", "EventPlugin", "event-sequence-v1"),
          ("PYTORCH_GRUD_CLASSIFIER", "GridPlugin", "time-grid-v1"),
      )),
    *(PluginRegistration(code=code, aliases=aliases,
                         module="gemifl.runtime.plugins.clinical_sequence",
                         binary_scorer=sequence_scores if task == "BINARY_CLASSIFICATION" else None,
                         class_name=cls, supported_formats=("PYTORCH_STATE_DICT",),
                         optimizer=optimizer, loss_function=loss,
                         input_layout="sequence-classifier-v1" if task == "BINARY_CLASSIFICATION" else "bilstm-v1",
                         profiles=("pytorch-tabular", "full")) for code, cls, task, optimizer, loss, aliases in (
        ("PYTORCH_ELECTROLYTE_BILSTM", "ElectrolytePlugin", "MULTICLASS_CLASSIFICATION", "ADAM", "CROSS_ENTROPY", ()),
        ("PYTORCH_LSTM_CLASSIFIER", "LstmClassifierPlugin", "BINARY_CLASSIFICATION", "ADAMW", "BINARY_CROSS_ENTROPY", ("PYTORCH_AKI_LSTM",)),
        ("PYTORCH_GRU_CLASSIFIER", "GruClassifierPlugin", "BINARY_CLASSIFICATION", "ADAMW", "BINARY_CROSS_ENTROPY", ("PYTORCH_AKI_GRU",)),
    )),
    PluginRegistration(code="HARMOFGL_MLP", aliases=(), module="gemifl.runtime.plugins.harmofgl.runtime",
                       binary_scorer=mlp_scores,
                       provides=("probeRepresentation",),
                       class_name="HarmoFGLTrainingPlugin",
                       input_layout="mlp-v1", supported_formats=("PYTORCH_STATE_DICT",),
                       task_loss=("BINARY_CROSS_ENTROPY", "CROSS_ENTROPY"),
                       optimizer="ADAM",
                       profiles=("pytorch-tabular", "full")),
    PluginRegistration(
        code="SKLEARN_LOGISTIC_REGRESSION",
        binary_scorer=logistic_scores,
        aliases=("linear.LogisticRegression", "SKLEARN_LOGISTIC_REGRESSION"),
        module="gemifl.runtime.plugins.sklearn_logistic_regression",
        class_name="SklearnLogisticRegressionPlugin",
        input_layout="tabular-v1",
        optimizer="SGD",
        task_loss="BINARY_CROSS_ENTROPY",
        supported_formats=("JSON",),
        profiles=("sklearn", "full"),
    ),
    PluginRegistration(
        code="PYTORCH_DENSENET_CLASSIFIER",
        aliases=("DENSENET", "HOMO_DENSENET", "HomoDenseNet"),
        module="gemifl.runtime.plugins.densenet",
        class_name="DenseNetPlugin",
        input_layout="densenet-image-v1",
        optimizer="ADAM",
        task_loss="CROSS_ENTROPY",
        supported_formats=("PYTORCH_STATE_DICT", "PICKLE"),
        profiles=("pytorch-vision", "full"),
    ),
    PluginRegistration(
        code="PYTORCH_TORCHVISION_DENSENET121_CLASSIFIER",
        local_adaptation=True,
        provides=("parameterGroups", "probeRepresentation", "phasedTraining"),
        aliases=("TORCHVISION_DENSENET121", "DENSENET121", "PYTORCH_DENSENET121_CLASSIFIER"),
        module="gemifl.runtime.plugins.torchvision_densenet",
        class_name="TorchvisionDenseNet121ClassifierPlugin",
        input_layout="image-v1",
        optimizer="ADAM",
        task_loss="CROSS_ENTROPY",
        supported_formats=("PYTORCH_STATE_DICT",),
        profiles=("pytorch-vision", "full"),
    ),
    PluginRegistration(
        code="PYTORCH_RESNET_CLASSIFIER",
        provides=("parameterGroups", "probeRepresentation"),
        aliases=("RESNET", "HOMO_RESNET", "HomoResNet"),
        module="gemifl.runtime.plugins.resnet",
        class_name="ResNetPlugin",
        input_layout="resnet-image-v1",
        optimizer="ADAM",
        task_loss="CROSS_ENTROPY",
        supported_formats=("PYTORCH_STATE_DICT", "PICKLE"),
        profiles=("pytorch-vision", "full"),
    ),
    PluginRegistration(
        code="PYTORCH_TABNET_CLASSIFIER",
        aliases=("TABNET", "HOMO_TABNET", "HomoTabNetClassifer"),
        module="gemifl.runtime.plugins.tabnet",
        class_name="TabNetPlugin",
        input_layout="tabnet-v1",
        optimizer="ADAM",
        task_loss="CROSS_ENTROPY",
        supported_formats=("PYTORCH_STATE_DICT", "PICKLE"),
        profiles=("pytorch-tabular", "full"),
    ),
    PluginRegistration(
        code="PYTORCH_UNET_2D_SEGMENTER",
        aliases=("UNET", "UNET_2D", "HOMO_UNET_2D", "HomoUNet2d"),
        module="gemifl.runtime.plugins.unet",
        class_name="UNet2DPlugin",
        input_layout="segmentation-2d-v1",
        optimizer="ADAM",
        task_loss="BCE_DICE",
        supported_formats=("PYTORCH_STATE_DICT", "PICKLE"),
        profiles=("pytorch-vision", "full"),
    ),
    PluginRegistration(
        code="PYTORCH_UNET_3D_SEGMENTER",
        aliases=("UNET_3D", "HOMO_UNET_3D", "HomoUNet3d"),
        module="gemifl.runtime.plugins.unet",
        class_name="UNet3DPlugin",
        input_layout="segmentation-3d-v1",
        optimizer="ADAM",
        task_loss="BCE_DICE",
        supported_formats=("PYTORCH_STATE_DICT", "PICKLE"),
        profiles=("pytorch-vision", "full"),
    ),
    PluginRegistration(
        code="PYTORCH_BERT_CLASSIFIER",
        aliases=("BERT", "HOMO_BERT", "HomoBertClassifier"),
        module="gemifl.runtime.plugins.bert",
        class_name="BertPlugin",
        input_layout="text-v1",
        optimizer="ADAMW",
        task_loss="BINARY_CROSS_ENTROPY",
        supported_formats=("PYTORCH_STATE_DICT", "PICKLE"),
        profiles=("pytorch-nlp", "full"),
    ),
    PluginRegistration(
        code="PYTORCH_CLINICAL_BERT_CLASSIFIER",
        aliases=("CLINICAL_BERT", "CLINICALBERT", "HOMO_CLINICAL_BERT", "HomoClinicalBert"),
        module="gemifl.runtime.plugins.clinical_bert",
        class_name="ClinicalBertPlugin",
        input_layout="text-v1",
        optimizer="ADAMW",
        task_loss="CROSS_ENTROPY",
        supported_formats=("PYTORCH_STATE_DICT", "PICKLE"),
        profiles=("pytorch-nlp", "full"),
    ),
    PluginRegistration(
        code="PYTORCH_GCN_CLASSIFIER",
        aliases=("GCN", "HOMO_GCN", "HomoGcn"),
        module="gemifl.runtime.plugins.gcn",
        class_name="GCNPlugin",
        input_layout="graph-v1",
        optimizer="ADAM",
        task_loss="BINARY_CROSS_ENTROPY",
        supported_formats=("PYTORCH_STATE_DICT", "PICKLE"),
        profiles=("pytorch-graph", "full"),
    ),
)

AGGREGATION_PLUGIN_REGISTRY = (
    *(PluginRegistration(code=code, aliases=(), module="gemifl.runtime.plugins.partitioned",
                         participant_checkpoints=True, requires=needs,
                         class_name=cls, supported_update_formats=("PYTORCH_STATE_DICT",),
                         profiles=("pytorch-vision", "full"))
      for code, cls, needs in (("FEDPER", "FedPerPlugin", ("parameterGroups",)),
                               ("FEDREP", "FedRepPlugin", ("parameterGroups", "phasedTraining")))),
    PluginRegistration(code="FEDAMP", aliases=(), module="gemifl.runtime.plugins.fedamp",
                       participant_checkpoints=True,
                       class_name="FedAmpPlugin", supported_update_formats=("PYTORCH_STATE_DICT",),
                       profiles=("pytorch-vision", "pytorch-tabular", "pytorch-graph", "pytorch-nlp", "full")),
    PluginRegistration(code="HARMOFGL_V2", aliases=(), module="gemifl.runtime.plugins.harmofgl.aggregate_plugin",
                       participant_checkpoints=True, requires=("probeRepresentation",),
                       class_name="HarmoFGLAggregationPlugin", supported_update_formats=("PYTORCH_STATE_DICT",),
                       profiles=("pytorch-vision", "pytorch-tabular", "pytorch-graph", "pytorch-nlp", "full")),
    PluginRegistration(
        code="FED_AVG_JSON",
        aliases=("FED_AVG", "FEDERATED_AVERAGING", "WEIGHTED_FED_AVG"),
        module="gemifl.runtime.plugins.fed_avg",
        class_name="FedAvgJsonAggregationPlugin",
        supported_update_formats=("JSON",),
        profiles=("sklearn", "full"),
    ),
    PluginRegistration(
        code="FED_AVG_PYTORCH_STATE_DICT",
        aliases=(
            "PYTORCH_STATE_DICT_FED_AVG",
            "FED_AVG_TORCH_STATE_DICT",
            "WEIGHTED_FED_AVG_PYTORCH_STATE_DICT",
        ),
        module="gemifl.runtime.plugins.fed_avg_pytorch_state_dict",
        class_name="FedAvgPytorchStateDictAggregationPlugin",
        supported_update_formats=("PYTORCH_STATE_DICT",),
        profiles=("pytorch-vision", "pytorch-tabular", "pytorch-nlp", "pytorch-graph", "full"),
    ),
)


def supports_input_config(code: str) -> bool:
    registration = _find_registration(code, MODEL_PLUGIN_REGISTRY)
    return bool(registration and registration.input_layout)


def get_model_plugin(code: str | None):
    enabled_registry = _enabled_model_registrations()
    registration = _find_registration(code or "SKLEARN_LOGISTIC_REGRESSION", enabled_registry)
    if registration:
        return _instantiate(registration)
    supported = ", ".join(plugin.code for plugin in enabled_registry)
    normalized_code = code or "SKLEARN_LOGISTIC_REGRESSION"
    raise ValueError(
        f"Unsupported or disabled model plugin: {normalized_code}. "
        f"Enabled plugins for profile {plugin_profile()}: {supported}"
    )


def get_aggregation_plugin(code: str | None):
    enabled_registry = _enabled_aggregation_registrations()
    requested_code = code or _default_aggregation_plugin_code()
    registration = _find_registration(requested_code, enabled_registry)
    if registration is None and _is_generic_fed_avg_code(requested_code):
        registration = _find_registration(_default_aggregation_plugin_code(), enabled_registry)
    if registration:
        return _instantiate(registration)
    supported = ", ".join(plugin.code for plugin in enabled_registry)
    raise ValueError(
        f"Unsupported or disabled aggregation plugin: {requested_code}. "
        f"Enabled plugins for profile {plugin_profile()}: {supported}"
    )


def model_plugin_capabilities() -> list[dict]:
    return [
        {
            "code": registration.code,
            "aliases": list(registration.aliases),
            "supportedFormats": list(registration.supported_formats),
            "supportedTasks": list(registration.supported_tasks),
            **({"inputLayout": registration.input_layout} if registration.input_layout else {}),
            "provides": list(registration.provides),
            "profiles": list(registration.profiles),
        }
        for registration in _enabled_model_registrations()
    ]


def aggregation_plugin_capabilities() -> list[dict]:
    return [
        {
            "code": registration.code,
            "aliases": list(registration.aliases),
            "supportedUpdateFormats": list(registration.supported_update_formats),
            "requires": list(registration.requires),
            "participantCheckpoints": registration.participant_checkpoints,
            "profiles": list(registration.profiles),
        }
        for registration in _enabled_aggregation_registrations()
    ]


def _find_registration(code: str, registry: tuple[PluginRegistration, ...]) -> PluginRegistration | None:
    for registration in registry:
        if code == registration.code or code in registration.aliases:
            return registration
    return None


def compatible_pair(model_code, algorithm):
    """Resolve declarations without importing a trainer into an aggregation image."""
    model = _find_registration(model_code, MODEL_PLUGIN_REGISTRY)
    aggregation = _find_registration(algorithm, AGGREGATION_PLUGIN_REGISTRY)
    if model is None or aggregation is None:
        raise ValueError(f"Unknown model or aggregation plugin: {model_code}, {algorithm}")
    if not set(model.supported_formats).intersection(aggregation.supported_update_formats):
        raise ValueError(f"{model.code} does not produce a supported update format for {aggregation.code}")
    missing = set(aggregation.requires).difference(model.provides)
    if missing:
        raise ValueError(f"{aggregation.code} requires {model.code} to provide: {', '.join(sorted(missing))}")
    return model, aggregation


def plugin_profile() -> str:
    profile = os.getenv("RUNTIME_ENGINE_PLUGIN_PROFILE", "full").strip().lower()
    return PROFILE_ALIASES.get(profile, profile) if profile else "full"


def _enabled_model_registrations() -> tuple[PluginRegistration, ...]:
    explicit_plugins = _explicit_enabled_model_plugins()
    if explicit_plugins is not None:
        return tuple(
            registration
            for registration in MODEL_PLUGIN_REGISTRY
            if registration.code in explicit_plugins or any(alias in explicit_plugins for alias in registration.aliases)
        )

    profile = plugin_profile()
    if profile == "full":
        return MODEL_PLUGIN_REGISTRY
    if profile == "core":
        return ()
    return tuple(registration for registration in MODEL_PLUGIN_REGISTRY if profile in registration.profiles)


def _enabled_aggregation_registrations() -> tuple[PluginRegistration, ...]:
    profile = plugin_profile()
    if profile == "full":
        return AGGREGATION_PLUGIN_REGISTRY
    if profile == "core":
        return ()
    return tuple(registration for registration in AGGREGATION_PLUGIN_REGISTRY if profile in registration.profiles)


def _default_aggregation_plugin_code() -> str:
    profile = plugin_profile()
    if profile.startswith("pytorch-"):
        return "FED_AVG_PYTORCH_STATE_DICT"
    return "FED_AVG_JSON"


def _is_generic_fed_avg_code(code: str) -> bool:
    return code in {"FED_AVG", "FEDERATED_AVERAGING", "WEIGHTED_FED_AVG"}


def _explicit_enabled_model_plugins() -> set[str] | None:
    raw_value = os.getenv("RUNTIME_ENGINE_ENABLED_MODEL_PLUGINS")
    if raw_value is None or not raw_value.strip():
        return None
    return {part.strip() for part in raw_value.split(",") if part.strip()}


def _instantiate(registration: PluginRegistration):
    module = import_module(registration.module)
    plugin_class = getattr(module, registration.class_name)
    return plugin_class()
