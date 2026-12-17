import json
import math
import tempfile
import unittest
from pathlib import Path

from gemifl.runtime.steps import train


class TrainingOptionsTest(unittest.TestCase):
    def run_training(self, **overrides):
        with tempfile.TemporaryDirectory() as tmp:
            data = Path(tmp) / "train.csv"
            data.write_text("x,y\n10,1\n-10,0\n")
            update = Path(tmp) / "update.json"
            params = dict(modelPlugin="SKLEARN_LOGISTIC_REGRESSION", optimizer="SGD",
                          lossFunction="BINARY_CROSS_ENTROPY", batchSize=2, epochs=1,
                          learningRate=.1, modelInputConfig=dict(features=["x"], label="y"))
            train({"input": {"dataset": {"path": str(data)}}, "modelParameter": {**params, **overrides},
                   "output": {"localUpdate": str(update), "metrics": str(Path(tmp) / "metrics.json")}})
            return json.loads(update.read_text())["weights"][0]

    def test_gradient_steps(self):
        self.assertAlmostEqual(self.run_training(), .5)
        self.assertAlmostEqual(self.run_training(gradientClippingNorm=.1), .01)
        self.assertAlmostEqual(self.run_training(learningRate=.02), .1)
        self.assertGreater(self.run_training(batchSize=1), .5)
        self.assertGreater(self.run_training(epochs=2), .5)

    def test_invalid_options_are_rejected(self):
        for key, value in dict(optimizer="ADAM", lossFunction="HUBER", batchSize=0, epochs=-1,
                               learningRate=math.nan, gradientClippingNorm=0).items():
            with self.subTest(key=key), self.assertRaisesRegex(ValueError, key):
                self.run_training(**{key: value})
