"""Adapters from ordinary image classifier state dictionaries to probe representations."""
import json
from dataclasses import dataclass
from typing import Callable

import torch
from .parameter_groups import head_name


def densenet121(classes, state):
    from torchvision.models import densenet121
    return densenet121(weights=None, num_classes=classes)


def resnet(classes, state):
    from gemifl.algorithms.models_python.algos.HomoResNet import ResNet, BasicBlock
    depths = [sum(key.startswith(f"layer{i}.") and key.endswith(".conv1.weight") for key in state)
              for i in range(1, 5)]
    if not all(1 <= depth <= 8 for depth in depths):
        raise ValueError("Invalid ResNet stage depth")
    return ResNet(BasicBlock, depths, num_classes=classes)


@dataclass(frozen=True)
class ClassifierArtifact:
    build: Callable
    head: str

    def prepare(self, state, model_code, classes):
        weight = state.get(self.head + ".weight")
        if not torch.is_tensor(weight) or weight.ndim != 2 or weight.shape[0] < 2:
            raise ValueError(f"Missing compatible {self.head} classification head")
        if not isinstance(classes, list) or len(classes) != weight.shape[0] or not all(
            isinstance(label, str) for label in classes
        ) or len(set(classes)) != len(classes):
            raise ValueError("Expected ordered, distinct class labels matching the classifier")
        model = self.build(len(classes), state).eval()
        model.load_state_dict(state, strict=True)
        # Synthetic public probes: never read a participant's dataset on the server.
        probes = torch.randn((8, 3, 64, 64), generator=torch.Generator().manual_seed(2026))
        with torch.inference_mode():
            representation = model(probes).flatten()
        return dict(probeId=json.dumps(["public-rgb-logits-v1", model_code, classes]),
                    embedding=representation, personalKeys=[self.head + ".weight", self.head + ".bias"],
                    coefficientKeys=[])


IMAGE_ARTIFACTS = {
    code: ClassifierArtifact(factory, head_name(code))
    for code, factory in (("PYTORCH_TORCHVISION_DENSENET121_CLASSIFIER", densenet121),
                          ("PYTORCH_RESNET_CLASSIFIER", resnet))
}
