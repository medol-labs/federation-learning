from io import BytesIO
import os
import unittest
from unittest.mock import patch

from gemifl.phe_utils.key_service import read_json


class CustodyBodyTest(unittest.TestCase):
    @patch.dict(os.environ, PAILLIER_MAX_BODY_BYTES="2")
    def test_content_length_and_chunked(self):
        for framing in [{"CONTENT_LENGTH": "2"}, {"wsgi.input_terminated": True}]:
            self.assertEqual(read_json({"wsgi.input": BytesIO(b"{}"), **framing}), {})
        for framing, body in [({}, b"{}"), ({"CONTENT_LENGTH": "2"}, b"1"),
                              ({"wsgi.input_terminated": True}, b"[0]")]:
            with self.assertRaises(ValueError):
                read_json({"wsgi.input": BytesIO(body), **framing})
