import unittest
from unittest.mock import Mock, call, patch

import requests

from gemifl.phe_utils.training_update import _exchange


class EncryptedUpdateRecoveryTest(unittest.TestCase):
    @patch("gemifl.phe_utils.training_update.time.sleep")
    def test_lost_receipt_resends_identical_bytes(self, sleep):
        unavailable = Mock(status_code=503)
        ok = Mock(status_code=200)
        put = Mock(side_effect=[requests.ReadTimeout(), unavailable, ok])
        self.assertIs(_exchange(put, "https://engine/update", data=b"encrypted"), ok)
        self.assertEqual(put.call_args_list, [call("https://engine/update", data=b"encrypted")] * 3)
        self.assertEqual(sleep.call_args_list, [call(1), call(2)])
        unavailable.close.assert_called_once()

    @patch("gemifl.phe_utils.training_update.time.sleep")
    def test_outage_is_bounded(self, sleep):
        get = Mock(side_effect=requests.ConnectionError())
        with self.assertRaises(requests.ConnectionError):
            _exchange(get, "https://engine/public-key")
        self.assertEqual(get.call_count, 3)
        self.assertEqual(sleep.call_count, 2)

    def test_permanent_errors_are_not_retried(self):
        for code in (400, 401, 403, 409, 422):
            put = Mock(return_value=Mock(status_code=code))
            self.assertEqual(_exchange(put, "https://engine/update").status_code, code)
            put.assert_called_once()
        get = Mock(side_effect=requests.exceptions.SSLError())
        with self.assertRaises(requests.exceptions.SSLError):
            _exchange(get, "https://engine/public-key")
        get.assert_called_once()
