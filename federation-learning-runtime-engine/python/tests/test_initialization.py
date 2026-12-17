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
    def setUp(self):
        self.params = dict(modelPlugin="SKLEARN_LOGISTIC_REGRESSION", modelFormat="JSON",
                           modelInputConfig=dict(features=["a", "b"], label="y"), initialSeed=42)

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
