import base64
import hashlib
import json
import os
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from gemifl.runtime.evaluation import evaluate
from gemifl.runtime.plugins.mapped_inputs import labeled_table
from gemifl.runtime.preprocessing import sequence_contract
from gemifl.runtime.steps import run_platform_step


class FixedPreprocessingTest(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.root = Path(tmp.name)
        self.csv = self.root / "train.csv"
        self.csv.write_text("b,a,y\n,8,0\n26,12,1\n")
        self.params = dict(method="STANDARDIZE_V1", missing="MEAN", mean=[10, 20], std=[2, 3])
        self.spec = dict(features=["a", "b"], label="y", preprocessing=self.params)

    def train(self, code, spec):
        run_platform_step(dict(operation="train", jobId="job", nodeName="site", runtimeRoot=str(self.root),
                               input=dict(dataset=dict(path=str(self.csv))),
                               modelParameter=dict(modelPlugin=code, device="cpu", modelInputConfig=spec)))
        return self.root / "job" / "site"

    def score(self, code, spec, raw, features, data, pinned=None):
        (self.root / "holdout.csv").write_bytes(data)
        manifest = self.root / "manifest.json"
        manifest.write_text(json.dumps(dict(version="v1", file="holdout.csv", features=features, label="y", modelInputConfig=pinned,
                                            sha256=hashlib.sha256(data).hexdigest())))
        with patch.dict(os.environ, RUNTIME_ENGINE_EVALUATION_CONFIG=str(manifest)):
            return evaluate(dict(modelPlugin=code, modelInputConfig=spec,
                                 modelContent=base64.b64encode(raw).decode(),
                                 modelArtifactDigest=hashlib.sha256(raw).hexdigest()))

    def test_train_and_score_in_feature_order_with_fixed_imputation(self):
        table, labels = labeled_table(self.csv, self.spec)
        self.assertEqual(table.values.tolist(), [[-1, 0], [1, 2]])
        self.assertEqual(labels.tolist(), [0, 1])
        code = "SKLEARN_LOGISTIC_REGRESSION"
        raw = (self.train(code, self.spec) / "local_update.json").read_bytes()
        self.assertEqual(json.loads(raw)["inputMapping"], self.spec)
        data = b"a,b,y\n8,,0\n12,23,1\n"
        report = self.score(code, self.spec, raw, ["a", "b"], data)
        self.assertEqual(report["globalAccuracy"], 1)
        with self.assertRaisesRegex(ValueError, "Validation mapping differs"):
            self.score(code, self.spec, raw, ["a", "b"], data, pinned=dict(features=["a", "b"], label="y"))
        self.params["mean"][0] = 0
        with self.assertRaisesRegex(ValueError, "differs from training"):
            self.score(code, self.spec, raw, ["a", "b"], data)

    def test_reject_invalid_parameters_and_missing_values(self):
        for change in (dict(missing="REJECT"), dict(mean=[1]), dict(std=[0, 1]), dict(std=[1, float("inf")])):
            with self.subTest(change=change), self.assertRaises(ValueError):
                labeled_table(self.csv, dict(self.spec, preprocessing={**self.params, **change}))

    def test_sequence_without_local_statistics(self):
        self.csv.write_text("t0,t1,age,y\n,12,23,0\n8,10,17,1\n")
        spec = dict(channels=[["t0", "t1"]], staticFields=["age"], label="y",
                    preprocessing=dict(self.params, missing="MASK"))
        self.assertEqual(sequence_contract(spec)["stats"], [[10], [2], [20], [3]])
        for code in ("PYTORCH_LSTM_CLASSIFIER", "PYTORCH_GRU_CLASSIFIER"):
            raw = (self.train(code, spec) / "model_state_dict.pt").read_bytes()
            report = self.score(code, spec, raw, ["t0", "t1", "age"], b"t0,t1,age,y\n,11,21,1\n7,9,18,0\n")
            self.assertEqual(report["evaluatedSampleCount"], 2)
