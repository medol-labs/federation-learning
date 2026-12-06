import unittest
import tempfile
from pathlib import Path
from uuid import uuid4
import torch
from phe import paillier
from gemifl.phe_utils.state_dict_sum import encrypt_state, weighted_sum
from gemifl.phe_utils.final_model import publish_final_model


class EncryptedStateTest(unittest.TestCase):
    def test_sample_weighted_ciphertext_sum(self):
        pub, private = paillier.generate_paillier_keypair(n_length=512)  # Fast unit test only.
        models = {"a": torch.tensor([1.25, -3.]), "b": torch.tensor([-.75, 1.])}
        updates = {site: encrypt_state(pub, {"weight": v}, scale=1000) for site, v in models.items()}
        sums = weighted_sum(pub, updates, shapes={"weight": (2,)}, sample_counts={"a": 1, "b": 3})
        self.assertEqual([private.decrypt(n) / 4000 for n in sums["weight"]], [-.25, 0.])
        with tempfile.TemporaryDirectory() as directory:
            args = dict(session_id=str(uuid4()), round_id=str(uuid4()), private_key=private,
                        contributions=updates, sample_counts={"a": 1, "b": 3},
                        template={"weight": models["a"]}, scale=1000)
            receipt = publish_final_model(directory, **args)
            self.assertEqual(receipt, publish_final_model(directory, **args))
            saved = torch.load(Path(directory) / args["session_id"] / "model.pt", weights_only=True)
            torch.testing.assert_close(saved["weight"], torch.tensor([-.25, 0.]))
        with self.assertRaises(ValueError):
            weighted_sum(pub, {"a": updates["a"]}, shapes={"weight": (2,)}, sample_counts={"a": 1, "b": 3})
