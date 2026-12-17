import base64
import json
import os
from unittest.mock import patch
import hashlib
import tempfile
import unittest
from pathlib import Path

import pandas as pd
import torch

from gemifl.runtime.plugins.clinical_sequence import ELECTROLYTES, SequenceClassifier, MedicalLSTM
from gemifl.runtime.steps import run_platform_step
from gemifl.runtime.initialization import initialize
from gemifl.runtime.evaluation import evaluate


class ClinicalRoundTest(unittest.TestCase):
    def test_lstm_and_gru_share_training_and_holdout_contracts(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            csv = root / "train.csv"
            csv.write_text("a,b,y\n1,2,0\n3,4,1\n")
            contract = dict(staticFeatures=[], stats=[[0], [1], [], []])
            sidecar = root / "train.csv.schema.json"
            sidecar.write_text(json.dumps(contract))
            spec = dict(channels=[["a", "b"]], staticFields=[], label="y")
            validation = root / "validation.csv"
            validation.write_text("a,b,y\n2,3,0\n4,5,1\n")
            manifest = root / "manifest.json"
            manifest.write_text(json.dumps(dict(
                file=validation.name, sha256=hashlib.sha256(validation.read_bytes()).hexdigest(),
                version="shared", features=["a", "b"], label="y",
                sequenceContract=dict(contract, mappedChannels=spec["channels"]))))
            with patch.dict(os.environ, RUNTIME_ENGINE_EVALUATION_CONFIG=str(manifest)):
                for code in ("PYTORCH_LSTM_CLASSIFIER", "PYTORCH_GRU_CLASSIFIER"):
                    params = dict(modelPlugin=code, modelInputConfig=spec, device="cpu",
                                  aggregationAlgorithm="FED_AVG_PYTORCH_STATE_DICT")
                    run_platform_step(dict(operation="train", jobId=code, nodeName="a", runtimeRoot=tmp,
                                           input=dict(dataset=dict(path=str(csv))), modelParameter=params))
                    raw = (root / code / "a" / "model_state_dict.pt").read_bytes()
                    request = dict(modelPlugin=code, modelInputConfig=spec,
                                   modelContent=base64.b64encode(raw).decode(),
                                   modelArtifactDigest=hashlib.sha256(raw).hexdigest())
                    self.assertEqual(evaluate(request)["evaluatedSampleCount"], 2)
                    with self.assertRaisesRegex(ValueError, "sequence order"):
                        evaluate(dict(request, modelInputConfig=dict(spec, channels=[["b", "a"]])))
                legacy = dict(contract, modelPlugin="PYTORCH_LSTM_CLASSIFIER")
                sidecar.write_text(json.dumps(legacy))
                run_platform_step(dict(operation="train", jobId="legacy-gru", nodeName="a", runtimeRoot=tmp,
                                       input=dict(dataset=dict(path=str(csv))), modelParameter=params))

    def test_federated_rounds(self):
        torch.set_num_threads(1)
        for code in ("PYTORCH_ELECTROLYTE_BILSTM", "PYTORCH_AKI_LSTM", "PYTORCH_AKI_GRU",
                     "PYTORCH_LSTM_CLASSIFIER", "PYTORCH_GRU_CLASSIFIER"):
            with self.subTest(code=code), tempfile.TemporaryDirectory() as tmp:
                root = Path(tmp)
                csv = root / "windows.csv"
                schema = {}
                mapping = None
                if code.startswith("PYTORCH_AKI_"):
                    kind = "GRU" if "GRU" in code else "LSTM"
                    schema.update(staticFeatures=["s"], stats=[[0]*2, [1]*2, [0], [1]])
                    mapping = dict(channels=[["a0", "a1"], ["b0", "b1"]], staticFields=["s"], label="y")
                    frame = pd.DataFrame([[None, .1, None, .2], [.2]*4], columns=["a0", "a1", "b0", "b1"])
                    frame["s"] = [3, 4]
                    base = {kind: dict(weights=SequenceClassifier(kind, 1, 2).state_dict(), stats=schema["stats"])}
                elif code.endswith("_CLASSIFIER"):
                    kind = "GRU" if "GRU" in code else "LSTM"
                    mapping = dict(channels=[["signal_0", "signal_1", "signal_2"]], staticFields=[], label="local_y")
                    frame = pd.DataFrame([[None, 1., 2.], [1., 2., 3.]], columns=mapping["channels"][0])
                    schema.update(staticFeatures=[], stats=[[0], [1], [], []])
                    base = SequenceClassifier(kind, 0, 1).state_dict()
                else:
                    schema.update(target="Na", windowHours=12)
                    names = [f"{f}_{i}" for i in range(12) for f in ELECTROLYTES]
                    frame = pd.DataFrame([[.1]*120, [.2]*120], columns=names)
                    base = MedicalLSTM().state_dict()
                frame[mapping["label"] if mapping else "y"] = [0, 1]
                frame.to_csv(csv, index=False)
                Path(str(csv) + ".schema.json").write_text(json.dumps(schema))
                weight = root / "initial.pt"
                if code.endswith("_CLASSIFIER"):
                    weight.write_bytes(initialize(dict(modelPlugin=code, modelInputConfig=mapping,
                                                       initialSeed=42, modelFormat="PYTORCH_STATE_DICT")))
                else:
                    torch.save(base, weight)
                params = dict(modelPlugin=code, aggregationAlgorithm="FED_AVG_PYTORCH_STATE_DICT", device="cpu")
                if mapping:
                    with self.assertRaisesRegex(ValueError, "require modelInputConfig"):
                        run_platform_step(dict(operation="train", jobId="missing", nodeName="a", runtimeRoot=tmp,
                                               input=dict(dataset=dict(path=str(csv))), modelParameter=params))
                    params["modelInputConfig"] = mapping
                for turn in ("one", "two"):
                    params["baseModelArtifactDigest"] = "sha256:" + hashlib.sha256(weight.read_bytes()).hexdigest()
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
