import unittest

import torch

from gemifl.runtime.plugins.image_artifacts import IMAGE_ARTIFACTS


class ImageArtifactsTest(unittest.TestCase):
    def test_project_resnet_uses_the_same_probe_contract(self):
        code = "PYTORCH_RESNET_CLASSIFIER"
        adapter = IMAGE_ARTIFACTS[code]
        torch.set_num_threads(1)
        state = adapter.build(2).state_dict()
        a = adapter.prepare(state, code, ["left", "right"])
        b = adapter.prepare(state, code, ["left", "right"])
        self.assertEqual(a["personalKeys"], ["fc.weight", "fc.bias"])
        self.assertEqual(a["embedding"].numel(), 16)
        torch.testing.assert_close(a["embedding"], b["embedding"])
        with self.assertRaisesRegex(ValueError, "class labels"):
            adapter.prepare(state, code, ["wrong"])
