import json
import http.client
import pathlib
import socket
import subprocess
import sys
import tempfile
import time
import unittest
import urllib.error
import urllib.request
from receptor_notificaciones import serve


class ReceiverTests(unittest.TestCase):
    def test_empty_token_is_rejected_before_starting_server(self):
        with tempfile.TemporaryDirectory() as directory:
            config = pathlib.Path(directory) / 'config.json'
            config.write_text(json.dumps({'demo_notification_token': ''}), encoding='utf-8')
            with self.assertRaises(ValueError):
                serve(config, port=0)

    def test_authentication_receipt_and_duplicate_delivery(self):
        with tempfile.TemporaryDirectory() as directory:
            config = pathlib.Path(directory) / 'config.json'
            config.write_text(json.dumps({'demo_notification_token': 'public-test-fixture-only-credential'}), encoding='utf-8')
            with socket.socket() as sock:
                sock.bind(('127.0.0.1', 0))
                port = sock.getsockname()[1]
            process = subprocess.Popen([sys.executable, str(pathlib.Path(__file__).with_name('receptor_notificaciones.py')), '--config', str(config), '--port', str(port)], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
            base = f'http://127.0.0.1:{port}'
            try:
                for _ in range(50):
                    try:
                        urllib.request.urlopen(base + '/health', timeout=1).close()
                        break
                    except OSError:
                        time.sleep(0.1)
                body = {'alertId': 321, 'anomalyId': 123, 'priority': 'HIGH', 'generatedAt': '2026-11-28T12:00:00Z'}
                invalid = urllib.request.Request(base + '/alerts', data=json.dumps(body).encode(), headers={'Content-Type': 'application/json'}, method='POST')
                with self.assertRaises(urllib.error.HTTPError) as caught:
                    urllib.request.urlopen(invalid, timeout=2)
                self.assertEqual(caught.exception.code, 401)
                caught.exception.close()
                self.assertFalse(config.with_name('notification-receipts.jsonl').exists())
                headers = {'Authorization': 'Bearer public-test-fixture-only-credential', 'Content-Type': 'application/json'}
                for _ in range(2):
                    with urllib.request.urlopen(urllib.request.Request(base + '/alerts', data=json.dumps(body).encode(), headers=headers, method='POST'), timeout=2) as result:
                        self.assertTrue(json.load(result)['received'])
                streamed = dict(body, alertId=322, anomalyId=124)
                connection = http.client.HTTPConnection('127.0.0.1', port, timeout=3)
                connection.request('POST', '/alerts', body=iter([json.dumps(streamed).encode()]), headers=headers, encode_chunked=True)
                response = connection.getresponse()
                self.assertEqual(response.status, 200)
                self.assertTrue(json.loads(response.read())['received'])
                connection.close()
                with urllib.request.urlopen(urllib.request.Request(base + '/receipts', headers=headers), timeout=2) as result:
                    self.assertEqual(json.load(result), [body, streamed])
            finally:
                process.terminate()
                process.wait(timeout=5)


if __name__ == '__main__':
    unittest.main()
