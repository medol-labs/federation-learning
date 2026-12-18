from __future__ import annotations

import io
import logging
from urllib.parse import urlsplit
from pathlib import Path

import torch

from gemifl.runtime.plugins.io import default_artifact_path, read_artifact_bytes, read_json, write_json


log = logging.getLogger("gemifl.runtime.plugins.fed_avg_pytorch_state_dict")


class FedAvgPytorchStateDictAggregationPlugin:
    code = "FED_AVG_PYTORCH_STATE_DICT"
    aliases = (
        "PYTORCH_STATE_DICT_FED_AVG",
        "FED_AVG_TORCH_STATE_DICT",
        "WEIGHTED_FED_AVG_PYTORCH_STATE_DICT",
    )
    supported_update_formats = ("PYTORCH_STATE_DICT",)

    def aggregate(self, config: dict) -> None:
        updates = config.get("input", {}).get("updates", [])
        if not updates:
            raise ValueError("aggregate operation requires input.updates")

        log.info(
            "Aggregating PyTorch state_dict updates jobId=%s plugin=%s updateCount=%s",
            config.get("jobId"),
            self.code,
            len(updates),
        )

        weighted_state = None
        reference_state = None
        total_size = 0
        for update_path in updates:
            update = read_json(update_path)
            train_size = update.get("train_size", update.get("trainSize"))
            if type(train_size) is not int or train_size <= 0:
                raise ValueError("PyTorch update requires a positive integer train_size")
            state_dict = self._read_update_state(update_path, update)
            if weighted_state is None:
                weighted_state = self._empty_weighted_state(state_dict)
                reference_state = state_dict
            self._accumulate(weighted_state, reference_state, state_dict, train_size, update_path)
            total_size += train_size

        if total_size == 0:
            raise ValueError("aggregate operation received zero total train_size")

        aggregated_state = self._finalize(weighted_state, reference_state, total_size)
        output = config.get("output", {})
        weight_artifact = output.get("weightArtifact") or default_artifact_path(
            config,
            "global_model_state_dict.pt",
        )
        global_model = output.get("globalModel") or default_artifact_path(config, "global_model.json")

        output_path = Path(weight_artifact)
        output_path.parent.mkdir(parents=True, exist_ok=True)
        torch.save(aggregated_state, output_path)

        write_json(
            global_model,
            {
                "weightArtifact": weight_artifact,
                "format": "PYTORCH_STATE_DICT",
                "train_size": total_size,
                "aggregationPlugin": self.code,
            },
        )
        log.info(
            "PyTorch state_dict aggregation completed jobId=%s plugin=%s globalModel=%s weightArtifact=%s totalTrainSize=%s",
            config.get("jobId"),
            self.code,
            global_model,
            weight_artifact,
            total_size,
        )

    def _read_update_state(self, update_path, update):
        artifact_path = self._artifact_path(update.get("weightArtifact") or update.get("modelUpdateArtifact"))
        if not artifact_path:
            raise ValueError(f"PyTorch update descriptor must include weightArtifact: {update_path}")
        source = urlsplit(str(update_path))
        if source.scheme in {"http", "https"}:
            weight = urlsplit(artifact_path)
            if (weight.scheme, weight.netloc) != (source.scheme, source.netloc):
                raise ValueError("Managed weights must use the update descriptor file service")
            if not weight.path.startswith(source.path.rsplit("/", 2)[0] + "/") or not weight.path.endswith("/content"):
                raise ValueError("Expected a managed weight content URL")
        return self._load_state_dict(artifact_path)

    def _artifact_path(self, artifact) -> str | None:
        if isinstance(artifact, dict):
            return self._artifact_path(artifact.get("weightArtifact") or artifact.get("modelArtifact"))
        if not isinstance(artifact, str) or not artifact:
            return None
        if artifact.startswith("file://"):
            return artifact.removeprefix("file://")
        return artifact

    def _load_state_dict(self, artifact_path: str) -> dict:
        source = io.BytesIO(read_artifact_bytes(artifact_path)) if artifact_path.startswith(("https://", "http://")) else artifact_path
        payload = torch.load(source, map_location="cpu", weights_only=True)
        if isinstance(payload, dict) and "state_dict" in payload:
            payload = payload["state_dict"]
        if not isinstance(payload, dict):
            raise ValueError(f"PyTorch state_dict artifact must contain a dict: {artifact_path}")
        return payload

    def _empty_weighted_state(self, state_dict: dict) -> dict:
        return {
            key: torch.zeros_like(value, dtype=torch.complex128 if value.is_complex() else torch.float64)
            for key, value in state_dict.items()
            if torch.is_tensor(value) and (value.is_floating_point() or value.is_complex())
        }

    def _accumulate(self, weighted_state, reference, state_dict, train_size, artifact_path):
        if not weighted_state or reference.keys() != state_dict.keys():
            raise ValueError(f"Empty or mismatched PyTorch state_dict keys: {artifact_path}")
        for key, expected in reference.items():
            value = state_dict[key]
            if not torch.is_tensor(value) or value.shape != expected.shape or value.dtype != expected.dtype:
                raise ValueError(f"Incompatible PyTorch parameter {key}: {artifact_path}")
            if key in weighted_state:
                if not torch.isfinite(value).all():
                    raise ValueError(f"Non-finite PyTorch parameter {key}: {artifact_path}")
                weighted_state[key] += value.to(dtype=weighted_state[key].dtype) * train_size

    def _finalize(self, weighted_state: dict, reference_state: dict, total_size: int) -> dict:
        aggregated_state = {}
        for key, value in reference_state.items():
            if key in weighted_state:
                averaged = weighted_state[key] / total_size
                aggregated_state[key] = averaged.to(dtype=value.dtype)
            else:
                aggregated_state[key] = value
        return aggregated_state
