from __future__ import annotations

from gemifl.algorithms.models_python.algos.HomoDenseNet import HomoDenseNet
from gemifl.runtime.plugins.legacy_model import LegacyModelPlugin


class DenseNetPlugin(LegacyModelPlugin):
    def initial_state(self, spec):
        return self.build_network(spec).state_dict()

    def build_network(self, spec):
        from gemifl.algorithms.models_python.algos.HomoDenseNet import DenseNet
        return DenseNet(**self.initial_network_config(spec, "densenet-image-v1"))

    code = "PYTORCH_DENSENET_CLASSIFIER"
    aliases = ("DENSENET", "HOMO_DENSENET", "HomoDenseNet")
    legacy_model_class = HomoDenseNet
