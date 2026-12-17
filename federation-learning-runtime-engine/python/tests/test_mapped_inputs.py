import json
from importlib.util import find_spec
import tempfile
import unittest
from pathlib import Path
from unittest.mock import Mock

import torch

from gemifl.runtime.plugins.mapped_inputs import graph_data, mask_dataset, text_dataset
from gemifl.runtime.plugins.registry import MODEL_PLUGIN_REGISTRY
from gemifl.runtime.steps import run_platform_step


class InputMappingTest(unittest.TestCase):
    def setUp(self):
        torch.set_num_threads(1)
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.root = Path(tmp.name)
        self.csv = self.root / "data.csv"
        self.csv.write_text("id,a,b,c,target\n" + "101,1,2,3,0\n102,3,5,7,1\n" * 8)

    def train(self, plugin, mapping, **inputs):
        run_platform_step(dict(jobId="job", nodeName="local", runtimeRoot=str(self.root), operation="train",
                               modelParameter=dict(modelPlugin=plugin, modelInputConfig=mapping, device="cpu"),
                               input=dict(dataset=dict(path=str(self.csv)), **inputs)))
        return json.loads((self.root / "job/local/local_update.json").read_text())

    def test_registered_examples(self):
        from jsonschema import Draft7Validator
        for plugin in MODEL_PLUGIN_REGISTRY:
            with self.subTest(plugin=plugin.code):
                contract = plugin.input_contract
                Draft7Validator.check_schema(contract["schema"])
                Draft7Validator(contract["schema"]).validate(contract["example"])

    def test_order_and_label(self):
        spec = dict(features=["c", "a"], label="target")
        update = self.train("SKLEARN_LOGISTIC_REGRESSION", spec)
        self.assertAlmostEqual(update["weights"][0], .1)
        self.assertAlmostEqual(update["weights"][1], .05)
        with self.assertRaises(ValueError):
            self.train("SKLEARN_LOGISTIC_REGRESSION", dict(features=["target"], label="target"))
        with self.assertRaises(ValueError):
            self.train("SKLEARN_LOGISTIC_REGRESSION", dict(features=["a", "a"], label="target"))

    @unittest.skipUnless(find_spec("pytorch_tabnet"), "requires TabNet")
    def test_tabnet_round_trip(self):
        from gemifl.runtime.initialization import initialize
        spec = dict(features=["c", "a", "b"], label="target", classCount=2)
        initial = self.root / "initial.pt"
        initial.write_bytes(initialize(dict(modelPlugin="TABNET", modelInputConfig=spec,
                                            initialSeed=42, modelFormat="PYTORCH_STATE_DICT")))
        update = self.train("TABNET", spec, globalModel=str(initial))
        self.assertTrue(Path(update["weightArtifact"]).is_file())
        self.assertTrue(Path(update["modelArtifact"]).is_file())
        self.assertEqual(self.train("TABNET", spec, globalModel=update["weightArtifact"])["train_size"], 16)

    @unittest.skipUnless(find_spec("torchvision"), "requires torchvision")
    def test_images(self):
        from PIL import Image
        from gemifl.runtime.plugins.mapped_inputs import image_dataset
        self.csv = self.root / "photos"
        spec = dict(classes=["z", "a"], imageSize=64, mean=[0, 0, 0], std=[1, 1, 1])
        for name in spec["classes"]:
            (self.csv / name).mkdir(parents=True)
            Image.new("RGB", (80, 90), "red").save(self.csv / name / "1.png")
        images = image_dataset(self.csv, spec, False)
        self.assertEqual(images[0][1], 1)
        self.assertEqual(images[0][0].shape, (3, 64, 64))
        with self.assertRaises(ValueError):
            image_dataset(self.csv, dict(spec, classes=["a", "b"]), True)
        self.assertEqual(self.train("RESNET", spec)["classes"], ["z", "a"])

    def test_mlp(self):
        spec = dict(features=["b", "a"], label="target", classCount=2)
        update = self.train("HARMOFGL_MLP", spec)
        weights = torch.load(update["weightArtifact"], weights_only=True)
        self.assertEqual(weights["schema"]["features"], ["b", "a"])

    def test_text(self):
        spec = dict(textFields=["c", "a"], delimiter=",", label="target", maxLength=16, classCount=2)
        tokenizer = Mock(return_value={"input_ids": torch.ones(16, 16), "attention_mask": torch.ones(16, 16)})
        for one_hot in (True, False):
            data = text_dataset(self.csv, spec, tokenizer, one_hot)
            self.assertEqual(tokenizer.call_args.args[0][0], "3 1")
            self.assertEqual(tokenizer.call_args.kwargs["max_length"], 16)
            self.assertEqual(data[1][2].tolist(), [0, 1] if one_hot else 1)

    def test_masks_and_graph(self):
        path = self.root / "input.pt"
        for dim in (2, 3):
            x = torch.randn(2, 3, *([16] * dim))
            torch.save({"x": x, "y": torch.zeros_like(x[:, 0])}, path)
            ds = mask_dataset(path, dict(imageKey="x", maskKey="y", channels=[2, 0, 1]), dim)
            torch.testing.assert_close(ds[0][0][0], x[0, 2])
        path.write_text(json.dumps({"n": [[[2, 3], [4, 5]]], "a": [[[0, 1], [1, 0]]], "l": [[0, 1]]}))
        result = graph_data(path, dict(nodesKey="n", adjacencyKey="a", labelsKey="l", featureIndices=[1], classCount=2))
        self.assertEqual(result["x"][0].tolist(), [[3], [5]])

    @unittest.skipUnless(find_spec("torchvision"), "requires torchvision")
    def test_binary_segmentation(self):
        self.csv = self.root / "masks.pt"
        for dim, plugin in [(2, "UNET"), (3, "UNET_3D")]:
            with self.subTest(dim=dim):
                shape = [64, 64] if dim == 2 else [16, 16, 16]
                torch.save({"x": torch.randn(2, 3, *shape), "y": torch.randint(2, (2, *shape))}, self.csv)
                update = self.train(plugin, dict(imageKey="x", maskKey="y", channels=[2, 0, 1]))
                self.assertEqual(update["train_size"], 2)
