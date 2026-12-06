"""Local MobileNetV3-Small image encoder for the Spring backend."""

import argparse
import io
import json
from http.server import BaseHTTPRequestHandler, HTTPServer

import torch
from PIL import Image, ImageOps
from torch.nn import functional as F
from torchvision.models import MobileNet_V3_Small_Weights, mobilenet_v3_small

MAX_BYTES = 2 * 1024 * 1024
MAX_PIXELS = 25_000_000
Image.MAX_IMAGE_PIXELS = MAX_PIXELS


class ImageEncoder:
    def __init__(self):
        weights = MobileNet_V3_Small_Weights.IMAGENET1K_V1
        self.preprocess = weights.transforms()
        self.model = mobilenet_v3_small(weights=weights).eval()

    @torch.inference_mode()
    def encode(self, data):
        with Image.open(io.BytesIO(data), formats=["JPEG", "PNG", "GIF", "WEBP"]) as image:
            if image.width * image.height > MAX_PIXELS:
                raise ValueError("Image dimensions are too large")
            rgb = ImageOps.exif_transpose(image).convert("RGB")
            batch = self.preprocess(rgb).unsqueeze(0)
        features = self.model.avgpool(self.model.features(batch)).flatten(1)
        return F.normalize(features, p=2, dim=1)[0].tolist()


class Handler(BaseHTTPRequestHandler):
    def setup(self):
        super().setup()
        self.connection.settimeout(8)

    def do_POST(self):
        if self.path != "/embed":
            self.send_error(404)
            return
        try:
            length = int(self.headers.get("Content-Length", "0"))
        except ValueError:
            length = 0
        if not 0 < length <= MAX_BYTES:
            self.send_error(400, "Invalid image size")
            return
        try:
            embedding = self.server.encoder.encode(self.rfile.read(length))
        except (Image.DecompressionBombError, OSError, ValueError):
            self.send_error(400, "Invalid image")
            return
        except RuntimeError:
            self.send_error(503, "Image model unavailable")
            return

        body = json.dumps(embedding, allow_nan=False).encode("utf-8")
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--port", type=int, default=8091)
    args = parser.parse_args()
    torch.set_num_threads(2)
    encoder = ImageEncoder()
    with HTTPServer(("127.0.0.1", args.port), Handler) as server:
        server.encoder = encoder
        print(f"Image encoder ready on 127.0.0.1:{args.port}", flush=True)
        server.serve_forever()


if __name__ == "__main__":
    main()
