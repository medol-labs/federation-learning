"""FedStudy FedAMP mixing; global FedAvg is a separate evaluation/bootstrap baseline."""
import math
from pathlib import Path
from uuid import UUID

import torch

from .fed_avg_pytorch_state_dict import FedAvgPytorchStateDictAggregationPlugin
from .io import default_artifact_path, read_json, write_json


class FedAmpPlugin(FedAvgPytorchStateDictAggregationPlugin):
    code = "FEDAMP"
    aliases = ()

    def aggregate(self, config):
        states, counts = {}, {}
        for ref in config["input"]["updates"]:
            update = read_json(ref)
            owner = str(UUID(update["runtimeId"]))
            count = update["train_size"]
            if owner in states or type(count) is not int or count <= 0:
                raise ValueError("Duplicate runtime or invalid training sample count")
            states[owner] = self._read_update_state(ref, update)
            counts[owner] = count
        if not states:
            raise ValueError("FedAMP requires participant updates")
        owners = sorted(states)
        reference = states[owners[0]]
        for state in states.values():
            if state.keys() != reference.keys() or any(
                not torch.is_tensor(v) or v.shape != reference[k].shape or v.dtype != reference[k].dtype
                or v.is_complex() or not torch.isfinite(v).all() for k, v in state.items()
            ):
                raise ValueError("FedAMP requires matching finite real state dictionaries")

        keys = [k for k, v in reference.items() if v.is_floating_point()]
        size = sum(reference[k].numel() for k in keys)
        if not size:
            raise ValueError("FedAMP requires floating-point parameters")
        n = len(owners)
        weights = torch.eye(n, dtype=torch.float64)
        for i in range(n):
            for j in range(i):
                distance = sum((states[owners[i]][k].double() - states[owners[j]][k]).square().sum().item() for k in keys)
                coefficient = 0.1 * math.exp(-distance / (10 * size))
                weights[i, j] = weights[j, i] = coefficient
                weights[i, i] -= coefficient
                weights[j, j] -= coefficient

        def mix(coefficients, owner):
            result = dict(states[owner])
            for k in keys:
                value = torch.zeros_like(reference[k], dtype=torch.float64)
                for cid, coefficient in zip(owners, coefficients):
                    value.add_(states[cid][k], alpha=float(coefficient))
                result[k] = value.to(reference[k].dtype)
            return result

        output = config.get("output", {})
        path = Path(output.get("weightArtifact") or default_artifact_path(config, "global_model_state_dict.pt"))
        path.parent.mkdir(parents=True, exist_ok=True)
        total = sum(counts.values())
        torch.save(mix([counts[c] / total for c in owners], owners[0]), path)
        for i, owner in enumerate(owners):
            torch.save(dict(runtimeId=owner, state_dict=mix(weights[i], owner)), path.parent / f"participant-{owner}.pt")
        write_json(output.get("globalModel") or default_artifact_path(config, "global_model.json"),
                   dict(format="PYTORCH_STATE_DICT", weightArtifact=str(path), train_size=total,
                        aggregationPlugin=self.code, participantRuntimeIds=owners))
