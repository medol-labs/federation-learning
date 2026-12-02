import json
import math
import tempfile
import unittest
from pathlib import Path
from uuid import UUID

import torch

from gemifl.runtime.plugins.fedamp import FedAmpPlugin


class FedAmpTest(unittest.TestCase):
    def test_two_rounds_by_owner(self):
        owners = [str(UUID(int=i)) for i in (1, 2)]
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            expected = [0., 2.]
            for turn in (1, 2):
                refs = []
                for i, owner in enumerate(owners):
                    path = root / f"local-{owner}.pt"
                    if turn == 1:
                        weight = torch.tensor([expected[i]])
                    else:
                        checkpoint = torch.load(root / f"participant-{owner}.pt", weights_only=True)
                        self.assertEqual(checkpoint["runtimeId"], owner)
                        weight = checkpoint["state_dict"]["weight"] + i
                    torch.save({"weight": weight}, path)
                    ref = root / f"{owner}.json"
                    ref.write_text(json.dumps(dict(runtimeId=owner, train_size=i+1, weightArtifact=str(path))))
                    refs.append(str(ref))
                config = dict(input=dict(updates=refs if turn == 1 else refs[::-1]),
                              output=dict(weightArtifact=str(root/"baseline.pt"), globalModel=str(root/"model.json")))
                FedAmpPlugin().aggregate(config)
                a, b = expected
                if turn == 2:
                    b += 1
                factor = 0.1 * math.exp(-(a-b)**2/10)
                expected = [a + factor*(b-a), b + factor*(a-b)]
                manifest = json.loads((root/"model.json").read_text())
                self.assertEqual(manifest["participantRuntimeIds"], owners)
                self.assertAlmostEqual(torch.load(root/"baseline.pt", weights_only=True)["weight"].item(), (a+2*b)/3, places=5)
                for owner, value in zip(owners, expected):
                    checkpoint = torch.load(root/f"participant-{owner}.pt", weights_only=True)
                    self.assertAlmostEqual(checkpoint["state_dict"]["weight"].item(), value, places=5)
                config["input"]["updates"] = [refs[0], refs[0]]
                with self.assertRaisesRegex(ValueError, "Duplicate"):
                    FedAmpPlugin().aggregate(config)
