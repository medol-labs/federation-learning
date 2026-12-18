import base64
import hashlib
import json
import tempfile
import unittest
from http.server import ThreadingHTTPServer
from pathlib import Path
from threading import Thread
from urllib.request import Request, urlopen

from gemifl.runtime.initialization import initialize
from gemifl.runtime.node import RuntimeHandler
from gemifl.runtime.steps import train


class InitialWeightsTest(unittest.TestCase):
    def test_training_preflight(self):
        from unittest.mock import patch
        from gemifl.runtime.preflight import check
        request = dict(self.params, role="initialization", featureSchemaId="schema")
        self.assertTrue(check(request)["ready"])
        self.assertTrue(check(dict(role="aggregation", aggregationAlgorithm="FED_AVG_JSON"))["ready"])
        with patch.dict("os.environ", RUNTIME_ENGINE_ENABLED_MODEL_PLUGINS="PYTORCH_LSTM_CLASSIFIER"):
            with self.assertRaisesRegex(ValueError, "disabled"):
                check(request)
        with self.assertRaises(ValueError):
            check(dict(role="aggregation", aggregationAlgorithm="NOT_INSTALLED"))
        with self.assertRaisesRegex(ValueError, "checkpoint"):
            check(dict(request, modelContent=base64.b64encode(initialize(request)).decode(),
                       modelInputConfig=dict(features=["b", "a"], label="y")))
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            plan = {"mode": "CENTRAL_VALIDATION"}
            index = {}
            for role in ("validation", "test"):
                data = root / (role + ".csv")
                data.write_text("a,b,y\n1,2," + str(len(index)))
                digest = hashlib.sha256(data.read_bytes()).hexdigest()
                pin = dict(id=role, version="v1", sha256=digest)
                plan[role + "Dataset"] = pin
                index[role] = dict(role=role, manifest=role + ".json")
                (root / (role + ".json")).write_text(json.dumps(dict(pin, file=data.name, featureSchemaId="schema")))
            (root / "index.json").write_text(json.dumps(dict(datasets=index)))
            from gemifl.runtime.holdout_catalog import build_catalog
            schema_id = "0188f132-dc3c-4c20-a500-63c806a0683f"
            entries = []
            for key, item in index.items():
                manifest = root / item["manifest"]
                manifest.write_text(json.dumps(dict(json.loads(manifest.read_text()), featureSchemaId=schema_id)))
                entries.append((key, key, item["manifest"]))
            request["featureSchemaId"] = schema_id
            self.assertEqual(build_catalog(root, schema_id, entries), ({"datasets": index}, plan))
            with self.assertRaisesRegex(ValueError, "Duplicate data"):
                build_catalog(root, schema_id, entries, [root / "test.csv"])
            with patch.dict("os.environ", RUNTIME_ENGINE_EVALUATION_CONFIG=str(root / "index.json")):
                self.assertTrue(check(dict(request, evaluationConfig=plan))["ready"])
                (root / "test.csv").write_text("changed")
                with self.assertRaisesRegex(ValueError, "digest mismatch"):
                    check(dict(request, evaluationConfig=plan))

    def test_checkpoint_preflight(self):
        from gemifl.runtime.initialization import validate_checkpoint
        for params in (self.params, dict(modelPlugin="PYTORCH_LSTM_CLASSIFIER",
                modelInputConfig=dict(channels=[["a", "b"]], staticFields=["c"], label="y",
                                      modelArchitectureConfig=dict(hiddenSize=8, bidirectional=True)),
                modelFormat="PYTORCH_STATE_DICT", initialSeed=0)):
            raw = initialize(params)
            request = dict(params, modelContent=base64.b64encode(raw).decode())
            self.assertEqual(validate_checkpoint(request)["sha256"], hashlib.sha256(raw).hexdigest())
            wrong = dict(params["modelInputConfig"])
            if "features" in wrong:
                wrong["features"] = ["b", "a"]
            else:
                wrong["modelArchitectureConfig"] = dict(hiddenSize=16, bidirectional=True)
            with self.assertRaisesRegex(ValueError, "checkpoint"):
                validate_checkpoint(dict(request, modelInputConfig=wrong))

    def setUp(self):
        self.params = dict(modelPlugin="SKLEARN_LOGISTIC_REGRESSION", modelFormat="JSON",
                           modelInputConfig=dict(features=["a", "b"], label="y"), initialSeed=42)

    def test_wrapped_checkpoint_schema(self):
        from gemifl.runtime.initialization import validate_checkpoint
        params = dict(modelPlugin="HARMOFGL_MLP", modelFormat="PYTORCH_STATE_DICT", initialSeed=0,
                      modelInputConfig=dict(features=["x", "z"], label="y", classCount=2))
        raw = initialize(params)
        request = dict(params, modelContent=base64.b64encode(raw).decode())
        self.assertEqual(validate_checkpoint(request)["sha256"], hashlib.sha256(raw).hexdigest())
        request["modelInputConfig"]["features"].reverse()
        with self.assertRaisesRegex(ValueError, "schema mismatch"):
            validate_checkpoint(request)

    def test_download_and_reject_corruption(self):
        with ThreadingHTTPServer(("127.0.0.1", 0), RuntimeHandler) as server:
            thread = Thread(target=server.handle_request)
            thread.start()
            request = Request(f"http://127.0.0.1:{server.server_port}/initial-models",
                              data=json.dumps(self.params).encode(), headers={"Content-Type": "application/json"})
            with urlopen(request, timeout=10) as response:
                raw = response.read()
            thread.join(timeout=5)
        self.assertEqual(json.loads(raw)["weights"], [0., 0.])
        with tempfile.TemporaryDirectory() as tmp:
            model = Path(tmp) / "initial.json"
            model.write_bytes(raw)
            data = Path(tmp) / "data.csv"
            data.write_text("a,b,y\n0,1,0\n1,2,1\n")
            self.params["baseModelArtifactDigest"] = hashlib.sha256(raw).hexdigest()
            job = dict(jobId="one", nodeName="trainer", runtimeRoot=tmp,
                       modelParameter=self.params, input=dict(globalModel=str(model), dataset=str(data)))
            train(job)
            model.write_bytes(raw + b" ")
            with self.assertRaisesRegex(ValueError, "SHA-256"):
                train(job)

    def test_reject_incomplete_request(self):
        with self.assertRaisesRegex(ValueError, "modelInputConfig"):
            initialize(dict(self.params, modelInputConfig=None))
        with self.assertRaisesRegex(ValueError, "format"):
            initialize(dict(self.params, modelFormat="PYTORCH_STATE_DICT"))
