import hashlib
import unittest

from gemifl.runtime.federated_evaluation import summarize
from gemifl.runtime.predict import predict
from gemifl.runtime.evaluation import logit_threshold


class QualityInferenceTest(unittest.TestCase):
    def test_rejects_high_accuracy_collapse(self):
        cases = [
            ("MULTICLASS_CLASSIFICATION", 100, 90, 0, [90, 0, 0], [10, 0, 0], [0, 5, 5]),
            ("MULTILABEL_CLASSIFICATION", 100, 90, 0, [0, 0], [0, 0], [5, 5]),
            ("SEGMENTATION", 10, 990, 1000, [0], [0], [10]),
        ]
        for case in cases:
            metrics = summarize(*case)["metrics"]
            self.assertGreaterEqual(metrics["ACCURACY"], .9)
            self.assertEqual(metrics["NON_DEGENERATE"], 0)

    def test_predict_without_labels_rejects_nonwinner_and_tampering(self):
        raw = b'{"weights":[1,0],"bias":0}'
        model = dict(modelPlugin="SKLEARN_LOGISTIC_REGRESSION", selectedForJob=True, modelScope="GLOBAL",
                     modelInputConfig=dict(features=["a", "b"], label="y", taskType="BINARY_CLASSIFICATION",
                         preprocessing=dict(method="STANDARDIZE_V1", missing="REJECT", mean=[2,0], std=[1,1])),
                     modelArtifactDigest="sha256:" + hashlib.sha256(raw).hexdigest())
        rows = b"b,a\n4,1\n5,3\n"
        self.assertEqual([r["prediction"] for r in predict(model, raw, rows)], [0, 1])
        with self.assertRaisesRegex(ValueError, "selected"):
            predict(dict(model, selectedForJob=False), raw, rows)
        with self.assertRaisesRegex(ValueError, "SHA-256"):
            predict(model, raw+b" ", rows)
        self.assertGreater(logit_threshold({"binaryOptions": {"decisionThreshold": .8}}), 0)
        with self.assertRaises(ValueError):
            logit_threshold({"binaryOptions": {"decisionThreshold": 1}})
