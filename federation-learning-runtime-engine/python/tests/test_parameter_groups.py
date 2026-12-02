import unittest

import torch
from torch import nn

from gemifl.runtime.plugins.parameter_groups import set_training_phase


class ParameterGroupsTest(unittest.TestCase):
    def test_phase_changes_only_active_parameters_and_statistics(self):
        model = nn.Sequential(nn.BatchNorm1d(3), nn.Linear(3, 2))
        optimizer = torch.optim.Adam(model.parameters(), lr=0.01)
        x = torch.randn(8, 3) + 2
        for phase, frozen, active in (("personal", "0", "1"), ("shared", "1", "0")):
            before = {k: v.clone() for k, v in model.state_dict().items()}
            set_training_phase(model, "1", phase)
            optimizer.zero_grad()
            model(x).square().mean().backward()
            optimizer.step()
            after = model.state_dict()
            for key in before:
                if key.startswith(frozen + "."):
                    self.assertTrue(torch.equal(before[key], after[key]), key)
            self.assertFalse(torch.equal(before[active + ".weight"], after[active + ".weight"]))
