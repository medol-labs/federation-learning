import base64
import hashlib
import json
import unittest
from tempfile import TemporaryDirectory
from pathlib import Path
from unittest.mock import patch
from http.server import ThreadingHTTPServer
from threading import Thread
from urllib.request import Request, urlopen

from gemifl.runtime.evaluation import evaluate
from gemifl.runtime.node import RuntimeHandler


class RoundEvaluationTest(unittest.TestCase):
    def test_pinned_holdouts(self):
        from gemifl.runtime.evaluation import evaluate_holdout
        with TemporaryDirectory() as tmp:
            root = Path(tmp)
            datasets, plan = {}, {}
            for role, value in (("test", 60), ("validation", 10)):
                raw = f"a,b,c,y\n{value},0,0,1\n".encode()
                pin = dict(id=role, version="v1", sha256=hashlib.sha256(raw).hexdigest())
                plan[role + "Dataset"] = pin
                (root / role).write_bytes(raw)
                manifest = role + ".json"
                datasets[role] = dict(role=role, manifest=manifest)
                (root / manifest).write_text(json.dumps(dict(pin, featureSchemaId="s", file=role,
                                                             features=["a","b","c"], label="y")))
            (root / "index").write_text(json.dumps(dict(datasets=datasets)))
            with patch.dict("os.environ", RUNTIME_ENGINE_EVALUATION_CONFIG=str(root / "index")):
                request = dict(self.request(), featureSchemaId="s", modelScope="GLOBAL", selectedForJob=True)
                self.assertEqual(evaluate(dict(request, validationDataset=plan["validationDataset"]))["truePositiveCount"], 0)
                self.assertEqual(evaluate_holdout(request, plan)["truePositiveCount"], 1)
                with ThreadingHTTPServer(("127.0.0.1", 0), RuntimeHandler) as server:
                    thread = Thread(target=server.handle_request, daemon=True)
                    thread.start()
                    payload = dict(request, evaluationConfig=dict(plan, mode="CENTRAL_VALIDATION"))
                    post = Request(f"http://127.0.0.1:{server.server_port}/evaluations/test",
                                   data=json.dumps(payload).encode(), headers={"Content-Type":"application/json"})
                    with urlopen(post, timeout=5) as response:
                        report = json.load(response)
                    thread.join(timeout=5)
                    self.assertEqual(report["testDatasetDigest"], plan["testDataset"]["sha256"])
                    self.assertNotIn("validationDatasetDigest", report)
                with self.assertRaisesRegex(ValueError, "Unknown validation"):
                    evaluate(dict(request, validationDataset=plan["testDataset"]))
                with self.assertRaisesRegex(ValueError, "must differ"):
                    evaluate_holdout(request, dict(plan, testDataset=plan["validationDataset"]))
                with self.assertRaisesRegex(ValueError, "selected global"):
                    evaluate_holdout(dict(request, selectedForJob=False), plan)
                parts = [dict(file=name, sha256=plan[name + "Dataset"]["sha256"]) for name in ("validation", "test")]
                (root / "test.json").write_text(json.dumps(dict(shards=parts, featureSchemaId="s", version="v1")))
                plan["testDataset"]["sha256"] = hashlib.sha256(
                    b"".join(bytes.fromhex(part["sha256"]) for part in parts)).hexdigest()
                with self.assertRaisesRegex(ValueError, "share a shard"):
                    evaluate_holdout(request, plan)

    def test_participant_reports_and_merge_over_http(self):
        from gemifl.runtime.federated_evaluation import merge
        spec = dict(taskType="BINARY_CLASSIFICATION", features=["a", "b", "c"], label="y")
        common = dict(self.request(), modelInputConfig=spec, roundId="r1",
                      featureSchemaId="schema", trainingRunConfigurationId="train")
        reports, datasets = [], {}
        with TemporaryDirectory() as tmp, ThreadingHTTPServer(("127.0.0.1", 0), RuntimeHandler) as server:
            def post(action, payload):
                thread = Thread(target=server.handle_request, daemon=True)
                thread.start()
                request = Request(f"http://127.0.0.1:{server.server_port}/evaluations/{action}",
                                  data=json.dumps(payload).encode(), headers={"Content-Type": "application/json"})
                with urlopen(request, timeout=5) as response:
                    result = json.load(response)
                thread.join(timeout=5)
                return result

            for runtime, values in [("a", [60]), ("b", [20, 10, 30])]:
                root = Path(tmp) / runtime
                root.mkdir()
                data = ("a,b,c,y\n" + "".join(f"{v},0,0,1\n" for v in values)).encode()
                (root / "test.csv").write_bytes(data)
                datasets[runtime] = dict(version="v1", sha256=hashlib.sha256(data).hexdigest())
                manifest = root / "manifest.json"
                manifest.write_text(json.dumps(dict(**datasets[runtime], runtimeId=runtime,
                    featureSchemaId="schema", modelInputConfig=spec, file="test.csv",
                    features=spec["features"], label="y")))
                with patch.dict("os.environ", RUNTIME_ENGINE_EVALUATION_CONFIG=str(manifest)):
                    report = post("participant", dict(common, runtimeId=runtime))
                self.assertEqual(set(report), {"runtimeId", "contractDigest", "statistics",
                                               "validationDatasetVersion", "validationDatasetDigest"})
                reports.append(report)
            del common["modelContent"]
            payload = dict(common, validationDatasets=datasets, reports=reports, validationDatasetVersion="test")
            result = post("merge", payload)
            self.assertEqual(result["metrics"], dict(ACCURACY=.25, PRECISION=1., RECALL=.25, F1=.4,
                                                     SPECIFICITY=None, BALANCED_ACCURACY=None))
            self.assertEqual(result, merge(dict(payload, reports=reports[::-1])))
            for change in [dict(roundId="r2"), dict(reports=reports[:1]), dict(reports=reports[:1]*2),
                           dict(modelArtifactDigest="a"*64),
                           dict(validationDatasets=dict(datasets, a=dict(datasets["a"], version="v2")))]:
                with self.assertRaises(ValueError):
                    merge(dict(payload, **change))
            reports[1]["statistics"]["samples"] = -1
            with self.assertRaises(ValueError):
                merge(payload)

    def setUp(self):
        manifest = Path(__file__).resolve().parents[1] / "gemifl/runtime/holdout.json"
        env = patch.dict("os.environ", RUNTIME_ENGINE_EVALUATION_CONFIG=str(manifest))
        env.start()
        self.addCleanup(env.stop)

    def request(self, bias=-55):
        raw = json.dumps({"weights": [1, 0, 0], "bias": bias}).encode()
        return {"modelContent": base64.b64encode(raw).decode(),
                "modelPlugin": "SKLEARN_LOGISTIC_REGRESSION",
                "modelArtifactDigest": hashlib.sha256(raw).hexdigest()}

    def test_per_configuration_shards_merge_counts_not_rates(self):
        key = "11111111-1111-4111-8111-111111111111"
        with TemporaryDirectory() as tmp:
            root = Path(tmp)
            index = root / "index.json"
            index.write_text(json.dumps({"configurations": {key: "validation.json"}}))
            shards = []
            for filename, values in [("a.csv", [60]), ("b.csv", [20, 10, 30])]:
                data = ("a,b,c,y\n" + "".join(f"{v},0,0,1\n" for v in values)).encode()
                (root / filename).write_bytes(data)
                shards.append({"file": filename, "sha256": hashlib.sha256(data).hexdigest()})
            (root / "validation.json").write_text(json.dumps(dict(
                version="1", features=["a", "b", "c"], label="y", shards=shards)))
            with patch.dict("os.environ", RUNTIME_ENGINE_EVALUATION_CONFIG=str(index)):
                result = evaluate(dict(self.request(), trainingRunConfigurationId=key))
                self.assertEqual(result["metrics"], dict(ACCURACY=.25, PRECISION=1., RECALL=.25, F1=.4,
                                                         SPECIFICITY=None, BALANCED_ACCURACY=None))
                with self.assertRaisesRegex(ValueError, "No validation manifest"):
                    evaluate(dict(self.request(), trainingRunConfigurationId=key.replace("1", "2")))

    def test_rounds_use_same_holdout_but_different_predictions(self):
        first = evaluate(self.request())
        second = evaluate(self.request(-58))
        self.assertEqual((first["truePositiveCount"], first["trueNegativeCount"],
                          first["falsePositiveCount"], first["falseNegativeCount"]), (4, 3, 1, 0))
        self.assertEqual(first["globalAccuracy"], 7 / 8)
        self.assertEqual(second["globalAccuracy"], 1)
        self.assertEqual(first["validationDatasetDigest"], second["validationDatasetDigest"])
        self.assertNotEqual(first["modelArtifactDigest"], second["modelArtifactDigest"])

    def test_single_class_predictions_warn_without_altering_metrics(self):
        for bias, predicted in [(-1000, 0), (1000, 1)]:
            with self.subTest(predicted=predicted), self.assertLogs("gemifl.runtime.evaluation", "WARNING") as logs:
                result = evaluate(self.request(bias))
                self.assertIn(f"predictedClass={predicted}", logs.output[0])
                self.assertEqual(result["globalAccuracy"], 0.5)
                self.assertEqual(result["truePositiveCount"], 4 * predicted)

    def test_digest_mismatch_fails_closed(self):
        with self.assertRaisesRegex(ValueError, "SHA-256"):
            evaluate(dict(self.request(), modelArtifactDigest="0" * 64))

    def test_http_evaluation_returns_verified_metrics(self):
        with ThreadingHTTPServer(("127.0.0.1", 0), RuntimeHandler) as server:
            thread = Thread(target=server.handle_request)
            thread.start()
            request = Request(f"http://127.0.0.1:{server.server_port}/evaluations",
                              data=json.dumps(self.request()).encode(),
                              headers={"Content-Type": "application/json"})
            with urlopen(request, timeout=5) as response:
                result = json.load(response)
            thread.join(timeout=5)
            self.assertEqual(result["evaluatedSampleCount"], 8)
            self.assertEqual(result["globalAccuracy"], 7 / 8)
