"""Probe INT8 file size and inference compatibility without changing the app."""

from __future__ import annotations

import json
import shutil
import sys
import time
from pathlib import Path

import numpy as np
from onnxruntime.quantization import QuantType, quantize_dynamic

ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / ".model-cache/indic-tiny-tamil"
TARGET = ROOT / ".model-cache/indic-tiny-tamil-int8"
TARGET.mkdir(parents=True, exist_ok=True)
(TARGET / "onnx").mkdir(exist_ok=True)
for item in ("config.json",):
    shutil.copy2(SOURCE / item, TARGET / item)
shutil.copy2(SOURCE / "onnx/onnx_manifest.json", TARGET / "onnx/onnx_manifest.json")

graphs = {}
for name in ("text_encoder", "flow_decoder", "vocoder"):
    original = SOURCE / "onnx" / f"{name}.onnx"
    quantized = TARGET / "onnx" / f"{name}.onnx"
    started = time.perf_counter()
    try:
        quantize_dynamic(str(original), str(quantized), weight_type=QuantType.QInt8)
        status = "quantized"
    except Exception as exc:
        shutil.copy2(original, quantized)
        status = f"failed: {type(exc).__name__}: {exc}"
    graphs[name] = {
        "original_mib": round(original.stat().st_size / 2**20, 2),
        "probe_mib": round(quantized.stat().st_size / 2**20, 2),
        "status": status,
        "quantization_ms": round((time.perf_counter() - started) * 1000),
    }

sys.path.insert(0, str(SOURCE))
from indic_tiny_tts import TinyTTSOnnx

text = "உங்கள் முழுப் பெயரை அடையாள ஆவணத்தில் இருப்பது போல இங்கே எழுதுங்கள்."
outputs = {}
for kind, folder in (("original", SOURCE), ("int8_probe", TARGET)):
    try:
        tts = TinyTTSOnnx.from_pretrained(str(folder), threads=4)
        started = time.perf_counter()
        audio = tts.synthesize(text, voice="female", seed=0)
        outputs[kind] = {
            "status": "ok",
            "synthesis_ms": round((time.perf_counter() - started) * 1000),
            "duration_s": round(len(audio) / tts.sample_rate, 2),
            "rms": round(float(np.sqrt(np.mean(np.square(audio, dtype=np.float64)))), 4),
        }
        tts.save_wav(audio, str(TARGET / f"{kind}.wav"))
    except Exception as exc:
        outputs[kind] = {"status": f"failed: {type(exc).__name__}: {exc}"}

result = {"graphs": graphs, "outputs": outputs}
(ROOT / "docs/voice-evaluation/quantization-probe.json").write_text(
    json.dumps(result, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
)
print(json.dumps(result, ensure_ascii=False, indent=2))
