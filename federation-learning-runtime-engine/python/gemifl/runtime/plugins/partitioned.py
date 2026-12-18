from pathlib import Path
from uuid import UUID

import torch

from .fed_avg_pytorch_state_dict import FedAvgPytorchStateDictAggregationPlugin
from .io import default_artifact_path, read_json, write_json
from .parameter_groups import head_name


class FedPerPlugin(FedAvgPytorchStateDictAggregationPlugin):
    code = "FEDPER"
    aliases = ()

    def aggregate(self, config):
        model = config["modelParameter"]["modelPlugin"]
        head = head_name(model)
        heads, total = {}, 0
        for ref in config["input"]["updates"]:
            update = read_json(ref)
            owner, count = str(UUID(update["runtimeId"])), update["train_size"]
            if owner in heads or type(count) is not int or count <= 0:
                raise ValueError("Duplicate participant or invalid training sample count")
            if self.code == "FEDREP" and update.get("trainingPolicy") != "FEDREP":
                raise ValueError("FEDREP requires phased training on every participant")
            state = self._read_update_state(ref, update)
            labels = update.get("classes")
            if not isinstance(labels, list) or not all(isinstance(v, str) for v in labels) or len(set(labels)) != len(labels) or len(labels) < 2:
                raise ValueError("Expected distinct ordered class labels")
            if head + ".weight" not in state or state[head + ".weight"].shape[0] != len(labels):
                raise ValueError("Classifier head does not match label count")
            if not total:
                reference, classes = state, labels
                sums = self._empty_weighted_state(reference)
            if labels != classes or state.keys() != reference.keys() or any(
                v.shape != reference[k].shape or v.dtype != reference[k].dtype
                or v.is_complex() or not torch.isfinite(v).all() for k, v in state.items()
            ):
                raise ValueError("Incompatible participant labels or parameter schema")
            self._accumulate(sums, reference, state, count, str(ref))
            heads[owner] = {k: v for k, v in state.items() if k.startswith(head + ".") or not v.is_floating_point()}
            total += count
        if not total:
            raise ValueError("Expected at least one participant")
        global_state = self._finalize(sums, reference, total)
        output = config.get("output", {})
        path = Path(output.get("weightArtifact") or default_artifact_path(config, "global_model_state_dict.pt"))
        path.parent.mkdir(parents=True, exist_ok=True)
        torch.save(global_state, path)
        for owner, personal in heads.items():
            torch.save(dict(runtimeId=owner, state_dict={**global_state, **personal}), path.parent / f"participant-{owner}.pt")
        write_json(output.get("globalModel") or default_artifact_path(config, "global_model.json"),
                   dict(aggregationPlugin=self.code, format="PYTORCH_STATE_DICT", weightArtifact=str(path),
                        train_size=total, participantRuntimeIds=sorted(heads)))


class FedRepPlugin(FedPerPlugin):
    code = "FEDREP"
