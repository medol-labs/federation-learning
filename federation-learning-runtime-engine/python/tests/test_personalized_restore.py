import tempfile
import unittest
from pathlib import Path
from types import SimpleNamespace

import torch

from gemifl.runtime.plugins.legacy_model import LegacyModelPlugin


class PersonalizedRestoreTest(unittest.TestCase):
    def test_non_densenet_model_loads_only_owned_parameters(self):
        target = torch.nn.Linear(3, 2)
        state = {k: torch.ones_like(v) for k, v in target.state_dict().items()}
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "participant.pt"
            torch.save({"runtimeId": "alice", "state_dict": state}, path)
            config = {"input": {"personalizedBaseModel": str(path)}, "modelParameter": {"runtimeId": "alice"}}
            trainer = LegacyModelPlugin()
            trainer._load_initial_model(SimpleNamespace(model=target), config)
            torch.testing.assert_close(target.weight, state["weight"])
            config["modelParameter"]["runtimeId"] = "bob"
            with self.assertRaisesRegex(ValueError, "does not belong"):
                trainer._load_initial_model(SimpleNamespace(model=target), config)
