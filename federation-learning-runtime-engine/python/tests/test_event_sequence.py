import base64
import hashlib
import json
import os
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch

import pandas as pd

from gemifl.runtime.evaluation import evaluate
from gemifl.runtime.plugins.event_sequence import grid, observations
from gemifl.runtime.steps import run_platform_step


class EventSequenceTest(unittest.TestCase):
    def test_window_and_bins(self):
        spec = dict(variables=["a"], stats={"a": [1, 2]}, lookbackHours=12, binHours=6)
        with self.assertRaises(ValueError):
            observations('[[1,"a",2]]', spec)
        values = observations('[[-12,"a",1],[-6,"a",5],[0,"a",3,"<"],[0,"a","high"]]', spec)
        cells = grid(values, spec)
        self.assertEqual(cells[:, 0, :5].tolist(), [[1, 1, 0, 0, 0], [0, 0, 1, 1, 1]])

    def test_two_center_training(self):
        for code in ("PYTORCH_EVENT_GRU_CLASSIFIER", "PYTORCH_GRUD_CLASSIFIER"):
            with self.subTest(code=code), tempfile.TemporaryDirectory() as tmp:
                root = Path(tmp)
                spec = dict(eventsField="events", variables=["a", "b"], staticFields=["age"],
                            label="y", stats={"a": [0, 1], "b": [0, 1], "age": [50, 10]}, lookbackHours=12)
                if "GRUD" in code:
                    spec["binHours"] = 6
                else:
                    spec["categories"] = {"b": ["high"]}
                params = dict(modelPlugin=code, modelInputConfig=spec,
                              aggregationAlgorithm="FED_AVG_PYTORCH_STATE_DICT", device="cpu")
                weight = "builtin://initial"
                for turn in ("one", "two"):
                    refs = []
                    for site in ("a", "b"):
                        csv = root / (site + ".csv")
                        events = [[-8, site, 2], [-8, "a", 1], [-1, "b", "high"]]
                        pd.DataFrame({"events": [json.dumps(events), "[]"], "age": [50, 70],
                                      "y": [1, 0]}).to_csv(csv, index=False)
                        run_platform_step(dict(operation="train", jobId=turn, nodeName=site, runtimeRoot=tmp,
                                               input=dict(dataset=dict(path=str(csv)), globalModel=weight),
                                               modelParameter=params))
                        refs.append(str(root/turn/site/"local_update.json"))
                    run_platform_step(dict(operation="aggregate", jobId=turn, nodeName="server", runtimeRoot=tmp,
                                           input=dict(updates=refs), modelParameter=params))
                    result = json.loads((root/turn/"server"/"global_model.json").read_text())
                    self.assertEqual(result["train_size"], 4)
                    weight = result["weightArtifact"]
                raw = Path(weight).read_bytes()
                manifest = root/"eval.json"
                manifest.write_text(json.dumps(dict(file=csv.name, sha256=hashlib.sha256(csv.read_bytes()).hexdigest(),
                    version="test", features=["events", "age"], label="y", sequenceContract=dict(spec, modelPlugin=code))))
                with patch.dict(os.environ, RUNTIME_ENGINE_EVALUATION_CONFIG=str(manifest)):
                    metrics = evaluate(dict(modelPlugin=code, modelContent=base64.b64encode(raw).decode(),
                                            modelArtifactDigest=hashlib.sha256(raw).hexdigest()))
                self.assertEqual(metrics["evaluatedSampleCount"], 2)
