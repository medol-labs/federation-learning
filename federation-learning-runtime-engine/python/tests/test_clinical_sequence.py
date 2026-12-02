import json
import tempfile
import unittest
from pathlib import Path

import pandas as pd
import torch

from gemifl.runtime.plugins.clinical_sequence import ELECTROLYTES, TRAJECTORY, AkiSequence, MedicalLSTM
from gemifl.runtime.steps import run_platform_step


class ClinicalRoundTest(unittest.TestCase):
    def test_federated_rounds(self):
        torch.set_num_threads(1)
        for code in ("PYTORCH_ELECTROLYTE_BILSTM", "PYTORCH_AKI_LSTM", "PYTORCH_AKI_GRU"):
            with self.subTest(code=code), tempfile.TemporaryDirectory() as tmp:
                root = Path(tmp)
                csv = root / "windows.csv"
                schema = {"modelPlugin": code}
                if "AKI" in code:
                    kind = code.split("_")[-1]
                    schema.update(staticFeatures=["s"], stats=[[0]*4, [1]*4, [0], [1]])
                    names = [f"{f}_{i}" for i in range(6) for f in TRAJECTORY]
                    frame = pd.DataFrame([[None]*12 + [.1]*12, [.2]*24], columns=names)
                    frame["s"] = [3, 4]
                    base = {kind: dict(weights=AkiSequence(kind, 1).state_dict(), stats=schema["stats"])}
                else:
                    schema.update(target="Na", windowHours=12)
                    names = [f"{f}_{i}" for i in range(12) for f in ELECTROLYTES]
                    frame = pd.DataFrame([[.1]*120, [.2]*120], columns=names)
                    base = MedicalLSTM().state_dict()
                frame["y"] = [0, 1]
                frame.to_csv(csv, index=False)
                Path(str(csv) + ".schema.json").write_text(json.dumps(schema))
                weight = root / "initial.pt"
                torch.save(base, weight)
                params = dict(modelPlugin=code, aggregationAlgorithm="FED_AVG_PYTORCH_STATE_DICT", device="cpu")
                for turn in ("one", "two"):
                    refs = []
                    for owner in ("a", "b"):
                        job = dict(operation="train", jobId=turn, nodeName=owner, runtimeRoot=tmp,
                                   input=dict(dataset=dict(path=str(csv)), globalModel=str(weight)), modelParameter=params)
                        run_platform_step(job)
                        refs.append(str(root/turn/owner/"local_update.json"))
                    run_platform_step(dict(operation="aggregate", jobId=turn, nodeName="server", runtimeRoot=tmp,
                                           input=dict(updates=refs), modelParameter=params))
                    manifest = json.loads((root/turn/"server"/"global_model.json").read_text())
                    self.assertEqual(manifest["train_size"], 4)
                    weight = Path(manifest["weightArtifact"])
                    self.assertTrue(weight.is_file())
