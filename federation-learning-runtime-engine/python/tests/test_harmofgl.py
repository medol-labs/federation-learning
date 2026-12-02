import base64
import hashlib
import json
import os
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch
from uuid import UUID

try:
    import torch
except ImportError:
    torch = None

from gemifl.runtime.capabilities import runtime_capabilities
from gemifl.runtime.evaluation import evaluate
from gemifl.runtime.steps import run_platform_step


@unittest.skipUnless(torch is not None, "requires PyTorch")
class HarmoFGLRoundTest(unittest.TestCase):
    def test_two_rounds_keep_each_participants_coefficients(self):
        with tempfile.TemporaryDirectory() as directory, patch.dict(os.environ, {"RUNTIME_ENGINE_PLUGIN_PROFILE": "pytorch-tabular"}):
            root = Path(directory)
            participants = [str(UUID(int=n)) for n in (1, 2)]
            global_weights = None
            for number in (1, 2):
                updates, states = [], []
                for i, cid in enumerate(participants):
                    folder = root / f"train-{number}-{cid}" / cid
                    data = root / f"{cid}.csv"
                    data.write_text("a,b,y\n" + ("1,0,1\n-2,1,0\n" if i else "-1,3,1\n2,0,0\n") * (i+1))
                    inputs = {"dataset": {"path": str(data)}}
                    if global_weights:
                        inputs.update(globalModel=str(global_weights),
                                      personalizedBaseModel=str(global_weights.parent / f"participant-{cid}.pt"))
                    job = dict(operation="train", jobId=folder.parent.name, nodeName=cid,
                                           roundId=number, runtimeRoot=directory, input=inputs,
                                           modelParameter={"modelPlugin": "HARMOFGL_MLP", "runtimeId": cid, "batchSize": 2})
                    if number == 2:
                        with self.assertRaisesRegex(ValueError, "does not belong"):
                            run_platform_step(dict(job, modelParameter={**job["modelParameter"], "runtimeId": participants[1-i]}))
                    run_platform_step(job)
                    update = folder / "local_update.json"
                    descriptor = json.loads(update.read_text())
                    descriptor["runtimeId"] = cid
                    update.write_text(json.dumps(descriptor))
                    updates.append(str(update))
                    states.append(torch.load(descriptor["weightArtifact"], weights_only=True)["state_dict"])
                config = dict(operation="aggregate", jobId=f"aggregate-{number}", nodeName="server",
                              runtimeRoot=directory, input={"updates": updates[::-1]},
                              modelParameter={"aggregationPlugin": "HARMOFGL_V2"})
                run_platform_step(config)
                output = root / config["jobId"] / "server"
                manifest = json.loads((output / "global_model.json").read_text())
                self.assertEqual(manifest["participantRuntimeIds"], participants)
                global_weights = Path(manifest["weightArtifact"])
                restored = [torch.load(output / f"participant-{cid}.pt", weights_only=True)["state_dict"]
                            for cid in participants]
                for i, state in enumerate(restored):
                    torch.testing.assert_close(state["head.weight"], (states[0]["head.weight"] + 2 * states[1]["head.weight"]) / 3)
                    torch.testing.assert_close(state["layers.0.coefficients"], states[i]["layers.0.coefficients"])
                self.assertFalse(torch.equal(restored[0]["layers.0.coefficients"], restored[1]["layers.0.coefficients"]))
            cfg = root / "holdout.json"
            cfg.write_text(json.dumps(dict(file=data.name, sha256=hashlib.sha256(data.read_bytes()).hexdigest(),
                                           version="v1", features=["a", "b"], label="y")))
            raw = global_weights.read_bytes()
            with patch.dict(os.environ, {"RUNTIME_ENGINE_EVALUATION_CONFIG": str(cfg)}):
                metrics = evaluate(dict(modelPlugin="HARMOFGL_MLP", modelContent=base64.b64encode(raw),
                                        modelArtifactDigest=hashlib.sha256(raw).hexdigest()))
            self.assertEqual(metrics["evaluatedSampleCount"], 4)
            with self.assertRaisesRegex(ValueError, "Duplicate runtime"):
                run_platform_step(dict(config, input={"updates": [updates[0]] * 2}))

    def test_external_checkpoint_contract(self):
        with tempfile.TemporaryDirectory() as directory, patch.dict(os.environ, {"RUNTIME_ENGINE_PLUGIN_PROFILE": "pytorch-vision"}):
            root = Path(directory)
            refs = []
            for i in (1, 2):
                owner = str(UUID(int=i))
                weights = root / f"{owner}.pt"
                metadata = dict(probeId="fixture-v1", embedding=torch.tensor([1.]), personalKeys=["private"],
                                coefficientKeys=["private"])
                checkpoint = dict(state_dict={"shared": torch.tensor(float(i)), "private": torch.tensor(float(i))},
                                  harmofgl=metadata)
                torch.save(checkpoint, weights)
                ref = root / f"{owner}.json"
                ref.write_text(json.dumps(dict(runtimeId=owner, train_size=1, weightArtifact=str(weights))))
                refs.append(str(ref))
            cfg = dict(operation="aggregate", jobId="job", nodeName="server", runtimeRoot=directory,
                       input={"updates": refs}, modelParameter={"aggregationAlgorithm": "HARMOFGL_V2"})
            run_platform_step(cfg)
            result = torch.load(root/"job"/"server"/f"participant-{owner}.pt", weights_only=True)
            self.assertEqual(result["state_dict"]["shared"].item(), 1.5)
            self.assertEqual(result["state_dict"]["private"].item(), 2.)
            metadata["probeId"] = "other-probe"
            torch.save(checkpoint, weights)
            with self.assertRaisesRegex(ValueError, "Incompatible"):
                run_platform_step(cfg)

    def test_profile_gate(self):
        for profile in ("full", "pytorch-tabular", "pytorch-vision", "pytorch-graph", "pytorch-nlp", "sklearn"):
            with patch.dict(os.environ, {"RUNTIME_ENGINE_PLUGIN_PROFILE": profile}):
                caps = runtime_capabilities()
                for category, code in (("modelPlugins", "HARMOFGL_MLP"), ("aggregationPlugins", "HARMOFGL_V2")):
                    enabled = profile in ("full", "pytorch-tabular") if category == "modelPlugins" else profile != "sklearn"
                    self.assertEqual(enabled, code in {p["code"] for p in caps[category]})
