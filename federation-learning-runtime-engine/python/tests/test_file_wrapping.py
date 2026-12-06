import base64
import os
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from cryptography.fernet import Fernet, InvalidToken
from gemifl.phe_utils.key_service import transit


class FileWrappingTest(unittest.TestCase):
    def test_authenticated_persistent_key_without_vault(self):
        with tempfile.TemporaryDirectory() as root:
            key = Path(root) / "wrapping-key"
            key.write_bytes(Fernet.generate_key())
            with patch.dict(os.environ, {"PAILLIER_WRAPPING_KEY_FILE": str(key)}, clear=True):
                plain = base64.b64encode(b"private factors").decode()
                wrapped = transit("encrypt", plaintext=plain)["ciphertext"]
                self.assertNotIn(plain, wrapped)
                self.assertEqual(plain, transit("decrypt", ciphertext=wrapped)["plaintext"])
                key.write_bytes(Fernet.generate_key())
                with self.assertRaises(InvalidToken):
                    transit("decrypt", ciphertext=wrapped)
                with patch.dict(os.environ, VAULT_ADDR="https://vault"):
                    with self.assertRaises(RuntimeError):
                        transit("encrypt", plaintext=plain)
