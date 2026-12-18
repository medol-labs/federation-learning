from __future__ import annotations

from gemifl.algorithms.models_python.algos.HomoTabNetClassifer import HomoTabNetClassifer
from gemifl.runtime.plugins.legacy_model import LegacyModelPlugin


class TabNetPlugin(LegacyModelPlugin):
    def initial_state(self, spec):
        return self.build_network(spec).state_dict()

    def build_network(self, spec):
        import torch
        from pytorch_tabnet.tab_network import TabNet
        network = self.initial_network_config(spec, "tabnet-v1")
        network.pop("seed")
        return TabNet(**network, group_attention_matrix=torch.eye(network["input_dim"]))

    code = "PYTORCH_TABNET_CLASSIFIER"
    aliases = ("TABNET", "HOMO_TABNET", "HomoTabNetClassifer")
    supported_formats = ("PYTORCH_STATE_DICT", "PICKLE")
    supported_tasks = ("TABULAR_CLASSIFICATION", "BINARY_CLASSIFICATION", "MULTICLASS_CLASSIFICATION")
    legacy_model_class = HomoTabNetClassifer
    default_data_type = "CsvParser"

    def _apply_default_net_config(self, model_parameter: dict) -> None:
        model_parameter.setdefault("net_config", {"input_dim": 1, "output_dim": 2})
