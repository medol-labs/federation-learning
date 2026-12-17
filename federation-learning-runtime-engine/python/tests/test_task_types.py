import unittest
from unittest.mock import patch

from jsonschema import Draft7Validator
from gemifl.runtime.evaluation import evaluate
from gemifl.runtime.plugins.registry import MODEL_PLUGIN_REGISTRY
from gemifl.runtime.steps import train


class TaskTypesTest(unittest.TestCase):
    def test_registry(self):
        for plugin in MODEL_PLUGIN_REGISTRY:
            with self.subTest(plugin=plugin.code):
                contract = plugin.input_contract
                validator = Draft7Validator(contract["schema"])
                validator.validate(contract["example"])
                self.assertEqual(set(plugin.supported_tasks), set(plugin.task_losses))
                self.assertFalse(validator.is_valid(dict(contract["example"], taskType="REGRESSION")))

    @patch("gemifl.runtime.steps.get_model_plugin")
    def test_reject_before_training(self, resolve):
        resolve.return_value.code = "PYTORCH_TABNET_CLASSIFIER"
        params = {"modelPlugin": resolve.return_value.code, "lossFunction": "BINARY_CROSS_ENTROPY",
                  "modelInputConfig": {"features": ["a"], "label": "y", "classCount": 2,
                                       "taskType": "MULTICLASS_CLASSIFICATION"}}
        with self.assertRaisesRegex(ValueError, "classCount"):
            train({"modelParameter": params})
        params["modelInputConfig"]["classCount"] = 3
        with self.assertRaisesRegex(ValueError, "CROSS_ENTROPY"):
            train({"modelParameter": params})
        resolve.return_value.train.assert_not_called()
        with self.assertRaisesRegex(ValueError, "Evaluation task"):
            evaluate(dict(params, modelPlugin="SKLEARN_LOGISTIC_REGRESSION"))
