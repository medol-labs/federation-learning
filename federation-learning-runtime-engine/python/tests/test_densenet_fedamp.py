"""Two-round CPU smoke test with real DenseNet checkpoints and synthetic images."""
import json
import tempfile
import unittest
from pathlib import Path
from uuid import UUID

import torch
from PIL import Image
from gemifl.runtime.steps import run_platform_step


class DenseNetFedAmpTest(unittest.TestCase):
    def test_train_from_own_checkpoint(self):
        self.run_rounds("FEDAMP")

    def test_harmofgl_with_standard_image_updates(self):
        self.run_rounds("HARMOFGL_V2")

    def test_fedper_keeps_local_heads(self):
        self.run_rounds("FEDPER")

    def test_fedrep_phased_training_keeps_local_heads(self):
        self.run_rounds("FEDREP")

    def run_rounds(self, algorithm):
        torch.set_num_threads(1)
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            owners = [str(UUID(int=i)) for i in (1, 2)]
            for i, owner in enumerate(owners):
                for label in (0, 1):
                    folder = root / owner / str(label)
                    folder.mkdir(parents=True)
                    Image.new("RGB", (64, 64), (50 + 60*i, 20 + 120*label, 40)).save(folder/"sample.png")
            for turn in (1, 2):
                refs = []
                for cid in owners if turn == 1 else reversed(owners):
                    inputs = {"dataset": {"path": str(root/cid)}}
                    params = dict(modelPlugin="PYTORCH_TORCHVISION_DENSENET121_CLASSIFIER",
                                  aggregationAlgorithm=algorithm,
                                  runtimeId=cid, trainBatchSize=2, imageSize=64, device="cpu")
                    if turn == 2:
                        inputs["personalizedBaseModel"] = str(root/"agg1"/"server"/f"participant-{cid}.pt")
                    torch.manual_seed(42)
                    job = dict(operation="train", jobId=f"train{turn}", nodeName=cid, input=inputs,
                               runtimeRoot=tmp, modelParameter=params)
                    if turn == 2:
                        with self.assertRaisesRegex(ValueError, "does not belong"):
                            run_platform_step(dict(job, modelParameter={**params, "runtimeId": "wrong-owner"}))
                    run_platform_step(job)
                    ref = root/job["jobId"]/cid/"local_update.json"
                    ref.write_text(json.dumps({**json.loads(ref.read_text()), "runtimeId": cid}))
                    refs.append(str(ref))
                run_platform_step(dict(operation="aggregate", jobId=f"agg{turn}", nodeName="server",
                                       input={"updates": refs}, runtimeRoot=tmp,
                                       modelParameter={"aggregationAlgorithm": algorithm, "modelPlugin": params["modelPlugin"]}))
                manifest = json.loads((root/f"agg{turn}"/"server"/"global_model.json").read_text())
                self.assertEqual(manifest["participantRuntimeIds"], owners)
                if algorithm in {"FEDPER", "FEDREP"}:
                    shared = "features.conv0.weight"
                    local, personal = {}, {}
                    for cid in owners:
                        local[cid] = torch.load(root/f"train{turn}"/cid/"model_state_dict.pt", weights_only=True)
                        personal[cid] = torch.load(root/f"agg{turn}"/"server"/f"participant-{cid}.pt", weights_only=True)["state_dict"]
                        torch.testing.assert_close(local[cid]["classifier.weight"], personal[cid]["classifier.weight"])
                    average = (local[owners[0]][shared] + local[owners[1]][shared]) / 2
                    for state in personal.values():
                        torch.testing.assert_close(average, state[shared])
