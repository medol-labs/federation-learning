from __future__ import annotations

from gemifl.algorithms.models_python.algos.HomoResNet import HomoResNet
from gemifl.runtime.plugins.legacy_model import LegacyModelPlugin


class ResNetPlugin(LegacyModelPlugin):
    def initial_state(self, spec):
        return self.build_network(spec).state_dict()

    def build_network(self, spec):
        from gemifl.algorithms.models_python.algos.HomoResNet import ResNet, BasicBlock
        return ResNet(BasicBlock, **self.initial_network_config(spec, "resnet-image-v1"))

    code = "PYTORCH_RESNET_CLASSIFIER"
    aliases = ("RESNET", "HOMO_RESNET", "HomoResNet")
    legacy_model_class = HomoResNet

    def _apply_default_net_config(self, model_parameter: dict) -> None:
        model_parameter.setdefault("block", "BasicBlock")
        model_parameter.setdefault("net_config", {"blocks_num": [2, 2, 2, 2], "num_classes": 2})
