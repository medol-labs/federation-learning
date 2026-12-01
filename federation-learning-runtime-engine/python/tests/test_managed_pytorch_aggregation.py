import io
import json
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

try:
    import torch
except ImportError:
    torch = None

from gemifl.runtime.steps import aggregate


@unittest.skipIf(torch is None, "PyTorch profile required")
class ManagedAggregationTest(unittest.TestCase):
    def test_weighted_updates_and_next_round_model(self):
        urls = ["https://support/api/files/a/content", "https://support/api/files/b/content"]
        files = {}
        for url, sample_count, value in zip(urls, (1, 3), (2.0, 6.0)):
            weights_url = url.replace("/content", "-weights/content")
            checkpoint = io.BytesIO()
            torch.save({"weight": torch.tensor([[value]])}, checkpoint)
            files[weights_url] = checkpoint.getvalue()
            files[url] = json.dumps({"weightArtifact": weights_url, "train_size": sample_count}).encode()

        def download(request, timeout):
            return io.BytesIO(files[request.full_url])

        with tempfile.TemporaryDirectory() as root, patch("gemifl.runtime.plugins.io.urlopen", download):
            aggregate({
                "jobId": "round-1", "nodeName": "aggregator", "runtimeRoot": root,
                "modelParameter": {"aggregationPlugin": "FED_AVG_PYTORCH_STATE_DICT"},
                "input": {"updates": urls},
            })
            directory = Path(root, "round-1", "aggregator")
            result = json.loads((directory / "global_model.json").read_text())
            self.assertEqual(4, result["train_size"])
            model = torch.nn.Linear(1, 1, bias=False)
            model.load_state_dict(torch.load(result["weightArtifact"], weights_only=True))
            self.assertEqual(5.0, model(torch.ones(1, 1)).item())

    def test_plain_plugin_rejects_encrypted_job_before_reading_updates(self):
        with self.assertRaisesRegex(ValueError, "HOMOMORPHIC_ENCRYPTED"):
            aggregate({"modelParameter": {
                "aggregationPlugin": "FED_AVG_PYTORCH_STATE_DICT",
                "updateProtectionType": "HOMOMORPHIC_ENCRYPTED",
            }})
