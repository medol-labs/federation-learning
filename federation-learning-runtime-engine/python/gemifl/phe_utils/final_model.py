"""Aggregation-engine finalization. Inputs must come from independently sealed intake,
not a client-supplied decrypt request. Only the final model directory is shared.
"""
import hashlib
import json
import os
from pathlib import Path
import shutil
import tempfile
from uuid import UUID

import torch

from .state_dict_sum import weighted_sum


def publish_final_model(root, *, session_id, round_id, private_key, contributions,
                        sample_counts, template, scale):
    session, round_id = str(UUID(session_id)), str(UUID(round_id))
    if type(scale) is not int or scale < 1:
        raise ValueError("Invalid fixed-point scale")
    if not template or not all(t.is_floating_point() for t in template.values()):
        raise ValueError("Expected a trusted floating-point state dictionary template")
    totals = weighted_sum(private_key.public_key, contributions,
                          shapes={k: v.shape for k, v in template.items()}, sample_counts=sample_counts)
    divisor = scale * sum(sample_counts.values())
    state = {k: torch.tensor([private_key.decrypt(v) / divisor for v in values],
                             dtype=template[k].dtype).reshape(template[k].shape)
             for k, values in totals.items()}
    if not all(torch.isfinite(t).all() for t in state.values()):
        raise ValueError("Non-finite finalized weights")
    root = Path(root)
    target = root / session
    staging = Path(tempfile.mkdtemp(dir=root))
    try:
        path = staging / "model.pt"
        torch.save(state, path)
        receipt = dict(sessionId=session, roundId=round_id, format="PYTORCH_STATE_DICT",
                       artifactType="DECRYPTED_GLOBAL_MODEL", sha256=hashlib.sha256(path.read_bytes()).hexdigest())
        (staging / "receipt.json").write_text(json.dumps(receipt))
        # Setgid parent and a read-only mount grant the publisher group read access only.
        path.chmod(0o640)
        (staging / "receipt.json").chmod(0o640)
        staging.chmod(0o750)
        try:
            os.rename(staging, target)
        except OSError:
            if not target.is_dir() or json.loads((target / "receipt.json").read_text()) != receipt:
                raise
            if hashlib.sha256((target / "model.pt").read_bytes()).hexdigest() != receipt["sha256"]:
                raise ValueError("Previously published model checksum mismatch")
        return receipt
    finally:
        if staging.exists():
            shutil.rmtree(staging)
