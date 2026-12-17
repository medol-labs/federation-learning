import base64
import hashlib
import json
import os
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest
from unittest.mock import patch

import torch

from gemifl.runtime.evaluation import evaluate
from gemifl.runtime.initialization import initialize
from gemifl.runtime.task_evaluation import Statistics, dataset_digest


class TaskEvaluationTest(unittest.TestCase):
    def test_pooled_counts_match_single_pass_for_each_tensor_task(self):
        from gemifl.runtime.federated_evaluation import contract, merge
        for plugin, task, classes, labels in [
            ("HARMOFGL_MLP", "MULTICLASS_CLASSIFICATION", 3, [0, 1, 2]),
            ("GCN", "MULTILABEL_CLASSIFICATION", 2, [[1, 1], [0, 1], [1, 0]]),
            ("UNET", "SEGMENTATION", 1, [[1], [0], [1]]),
        ]:
            with self.subTest(task=task):
                request = dict(modelPlugin=plugin, modelInputConfig=dict(taskType=task, classCount=classes),
                               roundId="r1", trainingRunConfigurationId="train", featureSchemaId="schema",
                               modelArtifactDigest="0"*64, validationDatasetVersion="v1")
                scores = torch.eye(3)[:, :classes].roll(1, 0) * 2 - 1
                truth = torch.tensor(labels)
                central = Statistics(task, classes)
                central.add(scores, truth)
                reports, datasets = [], {}
                for runtime, part in [("a", slice(0, 1)), ("b", slice(1, 3))]:
                    local = Statistics(task, classes)
                    local.add(scores[part], truth[part])
                    datasets[runtime] = dict(version="v1", sha256=runtime*64)
                    reports.append(dict(runtimeId=runtime, contractDigest=contract(request),
                                        validationDatasetDigest=runtime*64, validationDatasetVersion="v1",
                                        statistics=local.result()["statistics"]))
                pooled = merge(dict(request, reports=reports, validationDatasets=datasets))
                self.assertEqual(pooled["metrics"], central.result()["metrics"])
                self.assertEqual(pooled["statistics"], central.result()["statistics"])

    def test_real_four_class_checkpoint_and_shards(self):
        with TemporaryDirectory() as tmp:
            root = Path(tmp)
            shards = []
            for name, labels in (("a", [0]), ("b", [1, 2, 3])):
                path = root / (name + ".csv")
                path.write_text("a,b,y\n" + "".join(f"1,2,{label}\n" for label in labels))
                shards.append(dict(file=path.name, sha256=dataset_digest(path)))
            manifest = root / "manifest.json"
            manifest.write_text(json.dumps(dict(shards=shards, version="v1")))
            spec = dict(features=["a", "b"], label="y", classCount=4, taskType="MULTICLASS_CLASSIFICATION")
            params = dict(modelPlugin="HARMOFGL_MLP", modelInputConfig=spec, modelFormat="PYTORCH_STATE_DICT", initialSeed=5)
            raw = initialize(params)
            request = dict(params, modelContent=base64.b64encode(raw), modelArtifactDigest=hashlib.sha256(raw).hexdigest())
            with patch.dict(os.environ, RUNTIME_ENGINE_EVALUATION_CONFIG=str(manifest)):
                result = evaluate(request)
                self.assertEqual(result["correctSampleCount"], 1)
                self.assertEqual(result["globalAccuracy"], .25)
                self.assertAlmostEqual(result["metrics"]["MACRO_F1"], .1)
                self.assertNotIn("truePositiveCount", result)
                path.write_text("changed")
                with self.assertRaisesRegex(ValueError, "SHA-256"):
                    evaluate(request)

    def test_multilabel_exact_match(self):
        stats = Statistics("MULTILABEL_CLASSIFICATION", 2)
        stats.add(torch.tensor([[1., -1.], [1., 1.]]), torch.tensor([[1, 0], [0, 1]]))
        result = stats.result()
        self.assertEqual(result["globalAccuracy"], .5)
        self.assertAlmostEqual(result["metrics"]["MICRO_F1"], .8)
        self.assertNotIn("trueNegativeCount", result)

    def test_mask_counts_and_empty_masks(self):
        stats = Statistics("SEGMENTATION", 1)
        stats.add(torch.tensor([[[-1., -1.]]]), torch.zeros(1, 1, 2))
        self.assertEqual(stats.result()["metrics"]["DICE"], 1.)
        stats.add(torch.tensor([[[1., 1.]]]), torch.tensor([[[1, 0]]]))
        result = stats.result()
        self.assertEqual(result["evaluatedSampleCount"], 2)
        self.assertEqual(result["evaluatedPixelCount"], 4)
        self.assertEqual(result["globalAccuracy"], .75)
        self.assertAlmostEqual(result["metrics"]["DICE"], 2/3)
        self.assertEqual(result["metrics"]["IOU"], .5)
        with self.assertRaisesRegex(ValueError, "dimensions"):
            stats.add(torch.zeros(1, 2, 2), torch.zeros(1, 1, 2))
