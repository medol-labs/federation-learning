import hashlib
import runpy
import tempfile
import unittest
from pathlib import Path

import torch

summarize = runpy.run_path(str(Path(__file__).resolve().parents[2] / "scripts/inspect-tensor-dataset.py"))["summarize"]


class TensorSummaryTest(unittest.TestCase):
    def test_summary_and_invalid_masks(self):
        with tempfile.TemporaryDirectory() as root:
            path = Path(root) / "images.pt"
            for shape in [(3, 3, 32, 32), (2, 1, 16, 16, 16)]:
                images = torch.rand(shape)
                masks = torch.zeros_like(images[:, 0])
                torch.save({"scan": images, "target": masks}, path)
                meta = summarize(path, "scan", "target")
                self.assertEqual(meta["sha256"], hashlib.sha256(path.read_bytes()).hexdigest())
                self.assertEqual(meta["imageShape"], list(shape))
                self.assertEqual(meta["maskShape"], list(masks.shape))
                self.assertNotIn("scan", meta)
                for invalid in [masks + 2, masks[:1]]:
                    torch.save({"scan": images, "target": invalid}, path)
                    with self.assertRaises(ValueError):
                        summarize(path, "scan", "target")
                torch.save({"scan": images * float("nan"), "target": masks}, path)
                with self.assertRaises(ValueError):
                    summarize(path, "scan", "target")
