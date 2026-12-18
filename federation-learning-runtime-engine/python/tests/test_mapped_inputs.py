import json
import math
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

    def test_fedavg_rejects_broadcast_and_extra_parameters(self):
        from gemifl.runtime.plugins.fed_avg_pytorch_state_dict import FedAvgPytorchStateDictAggregationPlugin
        plugin = FedAvgPytorchStateDictAggregationPlugin()
        reference = dict(head=torch.ones(2, 3))
        for update in [dict(head=torch.ones(1, 3)), dict(head=torch.ones(2, 3).double()),
                       dict(head=torch.full((2, 3), float("nan"))), dict(reference, extra=torch.ones(1))]:
            with self.assertRaises(ValueError):
                plugin._accumulate(plugin._empty_weighted_state(reference), reference, update, 2, "test")

    @unittest.skipUnless(find_spec("pytorch_tabnet"), "requires TabNet")
    def test_tabnet_two_centers_and_independent_test(self):
        import base64
        import hashlib
        from unittest.mock import patch
        from gemifl.runtime.initialization import initialize, validate_checkpoint
        from gemifl.runtime.evaluation import evaluate, evaluate_holdout
        spec = dict(features=["c", "a", "b"], label="target", classCount=2,
                    taskType="BINARY_CLASSIFICATION", modelArchitectureConfig=dict(decisionWidth=12, decisionSteps=2))
        params = dict(modelPlugin="TABNET", modelInputConfig=spec, modelFormat="PYTORCH_STATE_DICT",
                      initialSeed=42, device="cpu", aggregationAlgorithm="FED_AVG_PYTORCH_STATE_DICT")
        initial = self.root / "base.pt"
        initial.write_bytes(initialize(params))
        common = dict(jobId="two", runtimeRoot=str(self.root), modelParameter=params)
        datasets, plan, refs = {}, {}, []
        for i, name in enumerate(("first", "second", "validation", "test")):
            data = self.root / (name + ".csv")
            data.write_text("a,b,c,target\n" + "".join(f"{i*20+j},{j},{j%3},{j%2}\n" for j in range(16)))
            if i < 2:
                run_platform_step(dict(common, operation="train", nodeName=name,
                                       input=dict(dataset=dict(path=str(data)), globalModel=str(initial))))
                refs.append(str(self.root / "two" / name / "local_update.json"))
                metrics = json.loads((self.root / "two" / name / "metrics.json").read_text())
                self.assertTrue(math.isfinite(metrics["loss"]))
                self.assertGreaterEqual(metrics["loss"], 0)
            else:
                pin = dict(id=name, version="v1", sha256=hashlib.sha256(data.read_bytes()).hexdigest())
                plan[name + "Dataset"] = pin
                datasets[name] = dict(role=name, manifest=name + ".json")
                (self.root / (name + ".json")).write_text(json.dumps(dict(pin, file=data.name, featureSchemaId="s")))
        run_platform_step(dict(common, operation="aggregate", nodeName="server", input=dict(updates=refs)))
        artifact = json.loads((self.root / "two/server/global_model.json").read_text())
        self.assertEqual(artifact["train_size"], 32)
        raw = Path(artifact["weightArtifact"]).read_bytes()
        request = dict(params, featureSchemaId="s", modelContent=base64.b64encode(raw).decode(),
                       modelArtifactDigest=hashlib.sha256(raw).hexdigest())
        self.assertEqual(validate_checkpoint(request)["sha256"], request["modelArtifactDigest"])
        index = self.root / "index.json"
        index.write_text(json.dumps(dict(datasets=datasets)))
        with patch.dict("os.environ", RUNTIME_ENGINE_EVALUATION_CONFIG=str(index)):
            result = evaluate(dict(request, validationDataset=plan["validationDataset"]))
            self.assertEqual(result["evaluatedSampleCount"], 16)
            final = evaluate_holdout(dict(request, modelScope="GLOBAL", selectedForJob=True), plan)
            self.assertEqual(final["testDatasetDigest"], plan["testDataset"]["sha256"])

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
        self.tabnet_round_trip({})
        self.tabnet_round_trip(dict(modelArchitectureConfig=dict(decisionWidth=12, attentionWidth=10,
                                    decisionSteps=4, relaxationFactor=1.5),
                                    trainingOptions=dict(weightDecay=.001, lrStepSize=1, lrGamma=.8)))

    def tabnet_round_trip(self, options):
        from gemifl.runtime.initialization import initialize
        spec = dict(features=["c", "a", "b"], label="target", classCount=2, **options)
        initial = self.root / "initial.pt"
        initial.write_bytes(initialize(dict(modelPlugin="TABNET", modelInputConfig=spec,
                                            initialSeed=42, modelFormat="PYTORCH_STATE_DICT")))
        if options:
            state = torch.load(initial, weights_only=True)
            self.assertEqual(state["tabnet.final_mapping.weight"].shape, (2, 12))
        update = self.train("TABNET", spec, globalModel=str(initial))
        self.assertTrue(Path(update["weightArtifact"]).is_file())
        self.assertTrue(Path(update["modelArtifact"]).is_file())
        self.assertEqual(self.train("TABNET", spec, globalModel=update["weightArtifact"])["train_size"], 16)

    @unittest.skipUnless(find_spec("torchvision"), "requires torchvision")
    def test_custom_image_architectures_round_trip(self):
        import base64
        import hashlib
        from unittest.mock import patch
        from PIL import Image
        from gemifl.runtime.initialization import initialize, validate_checkpoint
        from gemifl.runtime.evaluation import evaluate
        from gemifl.runtime.task_evaluation import dataset_digest
        from gemifl.runtime.plugins.image_artifacts import IMAGE_ARTIFACTS
        from gemifl.runtime.plugins.registry import get_model_plugin
        self.csv = self.root / "photos"
        for name, color in [("a", "red"), ("b", "blue")]:
            (self.csv / name).mkdir(parents=True)
            Image.new("RGB", (64, 64), color).save(self.csv / name / "1.png")
        manifest = self.root / "manifest.json"
        manifest.write_text(json.dumps(dict(file="photos", version="v1", sha256=dataset_digest(self.csv))))
        for code, architecture in [
            ("DENSENET", dict(growthRate=8, block1Layers=2, block2Layers=3, block3Layers=2,
                              initialFeatures=16, compression=.75, smallInputs=True, dropout=.1)),
            ("RESNET", dict(stage1Blocks=1, stage2Blocks=2, stage3Blocks=1, stage4Blocks=1)),
            ("DENSENET121", dict(dropout=.15)),
        ]:
            with self.subTest(code=code), patch.dict("os.environ", RUNTIME_ENGINE_EVALUATION_CONFIG=str(manifest)):
                spec = dict(classes=["a","b"], imageSize=64, mean=[0]*3, std=[1]*3,
                            taskType="BINARY_CLASSIFICATION", modelArchitectureConfig=architecture)
                params = dict(modelPlugin=code, modelInputConfig=spec, modelFormat="PYTORCH_STATE_DICT", initialSeed=5)
                initial = self.root / "initial.pt"
                initial.write_bytes(initialize(params))
                if code == "DENSENET121":
                    self.assertEqual(get_model_plugin(code).build_network(spec).features.denseblock1.denselayer1.drop_rate, .15)
                update = self.train(code, spec, globalModel=str(initial))
                raw = Path(update["weightArtifact"]).read_bytes()
                state = torch.load(update["weightArtifact"], weights_only=True, map_location="cpu")
                if code == "RESNET":
                    self.assertNotIn("layer1.1.conv1.weight", state)
                    plugin = get_model_plugin(code).code
                    IMAGE_ARTIFACTS[plugin].prepare(state, plugin, spec["classes"])
                if code == "DENSENET":
                    self.assertEqual(state["features.conv0.weight"].shape[0], 16)
                request = dict(params, modelContent=base64.b64encode(raw), modelArtifactDigest=hashlib.sha256(raw).hexdigest())
                validate_checkpoint(request)
                self.assertEqual(evaluate(request)["evaluatedSampleCount"], 2)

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
