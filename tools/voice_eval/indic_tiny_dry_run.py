"""Independent desktop ONNX evaluation. This script does not modify the Android app.

Download the pinned publisher repos into .model-cache/indic-tiny-<language> first.
Run with the Python environment listed in docs/voice-evaluation/README.md.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import math
import re
import sys
import threading
import time
from pathlib import Path

import numpy as np
import psutil


ROOT = Path(__file__).resolve().parents[2]
REVISIONS = {
    "english": ("en", "bc79a9779ec01a1679e9245cf59296a4630dfcdd"),
    "hindi": ("hi", "ccd6b151e33eddc3a2d0afc6bdf582d63a83b0b7"),
    "tamil": ("ta", "39997481d9297ea3fb0ae2d417fe6b91f17cf1d7"),
    "malayalam": ("ml", "9069008871542a03f7a737da99f4bc91af5f76bb"),
    "telugu": ("te", "fa3137cc55e4be4bb318a59c1528696bc17db045"),
    "kannada": ("kn", "c9081b69626e8803236e55bae2012563684944f5"),
}


def preview(text: str) -> str:
    sentences = re.split(r"(?<=[.!?।])\s+", text.strip())
    return " ".join(sentences[:2]).strip()


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("language", choices=REVISIONS)
    args = parser.parse_args()
    language = args.language
    code, revision = REVISIONS[language]
    model_dir = ROOT / ".model-cache" / f"indic-tiny-{language}"
    for name in ("config.json", "onnx/text_encoder.onnx", "onnx/flow_decoder.onnx", "onnx/vocoder.onnx"):
        if not (model_dir / name).is_file():
            raise FileNotFoundError(model_dir / name)

    # Use the publisher's own code from this pinned model snapshot.
    sys.path.insert(0, str(model_dir))
    from indic_tiny_tts import TinyTTSOnnx

    guidance = json.loads((ROOT / "offline-demo/src/main/assets/guidance_multilingual.json").read_text(encoding="utf-8"))["fields"]
    cases = [
        ("female-name", preview(guidance["full_name"][code]), "female"),
        ("male-name", preview(guidance["full_name"][code]), "male"),
        ("female-aadhaar", preview(guidance["aadhaar_number"][code]), "female"),
    ]
    output = ROOT / "docs/voice-evaluation/samples"
    output.mkdir(parents=True, exist_ok=True)

    process = psutil.Process()
    baseline = process.memory_info().rss
    peak = baseline
    running = True

    def watch() -> None:
        nonlocal peak
        while running:
            peak = max(peak, process.memory_info().rss)
            time.sleep(0.01)

    sampler = threading.Thread(target=watch, daemon=True)
    sampler.start()
    try:
        started = time.perf_counter()
        tts = TinyTTSOnnx.from_pretrained(str(model_dir), threads=4)
        load_ms = round((time.perf_counter() - started) * 1000)
        samples = []
        for kind, text, voice in cases:
            started = time.perf_counter()
            wav = tts.synthesize(text, voice=voice, seed=0)
            synth_ms = round((time.perf_counter() - started) * 1000)
            if wav.size == 0 or not np.isfinite(wav).all():
                raise RuntimeError(f"Invalid audio for {language} {kind}")
            duration = wav.size / tts.sample_rate
            rms = float(np.sqrt(np.mean(np.square(wav, dtype=np.float64))))
            if rms < 0.001:
                raise RuntimeError(f"Near-silent audio for {language} {kind}")
            target = output / f"{code}-{kind}.wav"
            tts.save_wav(wav, str(target))
            samples.append({
                "kind": kind,
                "text": text,
                "file": str(target.relative_to(ROOT)).replace("\\", "/"),
                "duration_s": round(duration, 2),
                "synthesis_ms": synth_ms,
                "real_time_factor": round(synth_ms / (duration * 1000), 3),
                "rms": round(rms, 4),
                "peak_amplitude": round(float(np.max(np.abs(wav))), 4),
                "bytes": target.stat().st_size,
                "sha256": hashlib.sha256(target.read_bytes()).hexdigest(),
            })
        result = {
            "language": language,
            "code": code,
            "model_revision": revision,
            "runtime": "onnxruntime-cpu",
            "threads": 4,
            "sample_rate": tts.sample_rate,
            "load_ms": load_ms,
            "baseline_rss_mib": round(baseline / (1024**2), 1),
            "sampled_peak_rss_mib": round(peak / (1024**2), 1),
            "samples": samples,
        }
        report = ROOT / "docs/voice-evaluation" / f"{code}-results.json"
        report.write_text(json.dumps(result, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        print(json.dumps({"language": language, "load_ms": load_ms, "peak_rss_mib": result["sampled_peak_rss_mib"], "samples": [(x["kind"], x["synthesis_ms"], x["duration_s"]) for x in samples]}), flush=True)
    finally:
        running = False
        sampler.join(timeout=1)


if __name__ == "__main__":
    main()
