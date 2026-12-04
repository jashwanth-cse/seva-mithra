"""Fetch the pinned English voice and shared vocoder for building the APK.

Only model weights are downloaded. They are gitignored; catalog.json pins every hash.
"""

from __future__ import annotations

import hashlib
import json
import os
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "offline-demo/src/main/assets/tts"
CATALOG = json.loads((ASSETS / "catalog.json").read_text(encoding="utf-8"))


def valid(path: Path, record: dict) -> bool:
    if not path.is_file() or path.stat().st_size != record["bytes"]:
        return False
    digest = hashlib.sha256()
    with path.open("rb") as source:
        for block in iter(lambda: source.read(1024 * 1024), b""):
            digest.update(block)
    return digest.hexdigest() == record["sha256"]


def fetch(url: str, path: Path, record: dict) -> None:
    if valid(path, record):
        print(f"verified {path.relative_to(ROOT)}")
        return
    path.parent.mkdir(parents=True, exist_ok=True)
    partial = path.with_suffix(".part")
    try:
        with urllib.request.urlopen(url, timeout=120) as response, partial.open("wb") as output:
            for block in iter(lambda: response.read(1024 * 1024), b""):
                output.write(block)
        if not valid(partial, record):
            raise ValueError(f"SHA-256 or length mismatch: {url}")
        os.replace(partial, path)
        print(f"downloaded {path.relative_to(ROOT)}")
    finally:
        partial.unlink(missing_ok=True)


def main() -> None:
    en = CATALOG["languages"]["en"]
    fetch(
        f"https://huggingface.co/{en['repo']}/resolve/{en['revision']}/onnx/vocoder.onnx?download=true",
        ASSETS / "shared/vocoder.onnx",
        CATALOG["vocoder"],
    )
    for language, info in CATALOG["languages"].items():
        if not info["bundled"]:
            continue
        for graph, record in info["files"].items():
            fetch(
                f"https://huggingface.co/{info['repo']}/resolve/{info['revision']}/onnx/{graph}.onnx?download=true",
                ASSETS / language / f"{graph}.onnx",
                record,
            )


if __name__ == "__main__":
    main()
