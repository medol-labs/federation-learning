import io
from pathlib import Path

import torch

from ..io import default_artifact_path, read_artifact_bytes


def load_checkpoint(ref):
    return torch.load(io.BytesIO(read_artifact_bytes(ref)), map_location="cpu", weights_only=True)


def output_path(config, key, filename):
    path = Path(config.get("output", {}).get(key) or default_artifact_path(config, filename))
    path.parent.mkdir(parents=True, exist_ok=True)
    return path
