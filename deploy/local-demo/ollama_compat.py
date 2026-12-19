"""Loopback developer adapter: actual local model calls, no synthesized answers."""
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import json, math, sys, urllib.error, urllib.request

MODEL_BASE = 'http://127.0.0.1:11435'


def ollama(path, data):
    req = urllib.request.Request(MODEL_BASE + path, data=json.dumps(data).encode(),
                                 headers={'Content-Type': 'application/json'})
    with urllib.request.urlopen(req, timeout=100) as result:
        return json.load(result)


class Handler(BaseHTTPRequestHandler):
    def log_message(self, fmt, *args):
        pass

    def reply(self, status, value):
        body = json.dumps(value, ensure_ascii=False).encode()
        self.send_response(status)
        self.send_header('Content-Type', 'application/json; charset=utf-8')
        self.send_header('Content-Length', str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def do_GET(self):
        self.reply(200, {'status': 'up'}) if self.path == '/health' else self.reply(404, {'error': 'Unknown endpoint'})

    def _read_json(self):
        max_len = 2_000_000
        encodings = self.headers.get_all('Transfer-Encoding', [])
        lengths = self.headers.get_all('Content-Length', [])
        self.connection.settimeout(15)
        if encodings:
            if len(encodings) != 1 or encodings[0].strip().lower() != 'chunked' or lengths:
                raise ValueError('Unsupported request framing')
            chunks = bytearray()
            for _ in range(4096):
                line = self.rfile.readline(64)
                if not line.endswith(b'\r\n'):
                    raise ValueError('Invalid chunk length')
                token = line[:-2].split(b';', 1)[0]
                if not 1 <= len(token) <= 8 or any(c not in b'0123456789abcdefABCDEF' for c in token):
                    raise ValueError('Invalid chunk length')
                length = int(token, 16)
                if length == 0:
                    if self.rfile.readline(64) != b'\r\n' or not chunks:
                        raise ValueError('Empty body or unsupported trailers')
                    return json.loads(chunks)
                if len(chunks) + length > max_len:
                    raise ValueError('Request exceeds size cap')
                data = self.rfile.read(length)
                if len(data) != length or self.rfile.read(2) != b'\r\n':
                    raise ValueError('Invalid chunk termination')
                chunks.extend(data)
            raise ValueError('Too many request chunks')
        if len(lengths) != 1 or not lengths[0].isascii() or not lengths[0].isdigit() or len(lengths[0]) > 8:
            raise ValueError('Invalid request length')
        length = int(lengths[0])
        if not 0 < length <= max_len:
            raise ValueError('Invalid request length')
        raw = self.rfile.read(length)
        if len(raw) != length:
            raise ValueError('Incomplete request body')
        return json.loads(raw)

    def do_POST(self):
        try:
            body = self._read_json()
            if not isinstance(body, dict):
                raise ValueError('JSON object required')
            if self.path == '/v1/embeddings':
                model, inputs = body.get('model'), body.get('input')
                if model != 'mxbai-embed-large' or body.get('encoding_format', 'float') != 'float' or body.get('dimensions', 1024) != 1024:
                    raise ValueError('This profile supports only 1024-dimensional mxbai-embed-large float embeddings')
                if isinstance(inputs, str):
                    inputs = [inputs]
                if not isinstance(inputs, list) or not 1 <= len(inputs) <= 32 or not all(isinstance(s, str) and 0 < len(s) <= 25000 for s in inputs):
                    raise ValueError('Expected 1–32 text inputs')
                out = []
                counts = []
                for i, text in enumerate(inputs):
                    native = ollama('/api/embeddings', {'model': model, 'prompt': text})
                    vector = native.get('embedding')
                    counts.append(native.get('prompt_eval_count'))
                    if not isinstance(vector, list) or len(vector) != 1024 or not all(isinstance(x, (float, int)) and math.isfinite(x) for x in vector):
                        raise RuntimeError('Invalid response from local model')
                    out.append({'object': 'embedding', 'index': i, 'embedding': vector})
                # Older native Ollama sends no counts. Spring requires the usage object,
                # but an empty object preserves that counters are unreported.
                usage = {}
                if all(isinstance(n, int) and n >= 0 for n in counts):
                    total = sum(counts)
                    usage = {'prompt_tokens': total, 'completion_tokens': 0, 'total_tokens': total}
                self.reply(200, {'object': 'list', 'data': out, 'model': model, 'usage': usage})
            elif self.path == '/v1/chat/completions':
                if body.get('model') != 'qwen2:0.5b' or body.get('stream', False):
                    raise ValueError('This profile supports only qwen2:0.5b nonstreaming chat')
                self.reply(200, ollama(self.path, {'max_tokens': 100, 'temperature': 0.1, **body, 'stream': False}))
            else:
                self.reply(404, {'error': 'Unknown endpoint'})
        except (ValueError, json.JSONDecodeError) as err:
            self.reply(400, {'error': str(err)})
        except (OSError, RuntimeError) as err:
            print('Local model error:', type(err).__name__, file=sys.stderr, flush=True)
            self.reply(502, {'error': 'The local model did not return a valid response'})


if __name__ == '__main__':
    ThreadingHTTPServer(('127.0.0.1', 11438), Handler).serve_forever()
