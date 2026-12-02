import unittest

from gemifl.runtime.plugins.registry import compatible_pair
from gemifl.runtime.steps import run_platform_step


class PluginContractsTest(unittest.TestCase):
    def test_alias_and_capabilities(self):
        self.assertEqual(compatible_pair("DENSENET121", "FEDREP")[0].code,
                         "PYTORCH_TORCHVISION_DENSENET121_CLASSIFIER")
        compatible_pair("RESNET", "FEDPER")
        with self.assertRaisesRegex(ValueError, "phasedTraining"):
            compatible_pair("RESNET", "FEDREP")
        with self.assertRaisesRegex(ValueError, "probeRepresentation"):
            compatible_pair("TABNET", "HARMOFGL_V2")

    def test_reject_before_running_either_step(self):
        for op in ("train", "aggregate"):
            with self.assertRaisesRegex(ValueError, "supported update format"):
                run_platform_step(dict(operation=op, modelParameter=dict(
                    modelPlugin="linear.LogisticRegression", aggregationAlgorithm="FEDPER")))
