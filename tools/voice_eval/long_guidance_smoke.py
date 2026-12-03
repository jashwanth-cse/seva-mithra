"""Generate one long, form-specific instruction per language outside the app."""

from __future__ import annotations

import json
import sys
import time
from pathlib import Path

import numpy as np

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "offline-demo/src/main/assets"
MODEL = {"en": "english", "hi": "hindi", "ta": "tamil", "ml": "malayalam", "te": "telugu", "kn": "kannada"}
FIELD = "eci6_age_proof"


def main() -> None:
    translations = json.loads((ASSETS / "active_guidance_multilingual.json").read_text(encoding="utf-8"))["fields"]
    english = json.loads((ASSETS / "official_field_text.json").read_text(encoding="utf-8"))["fields"]
    out = ROOT / ".model-cache/long-guidance-smoke"
    out.mkdir(parents=True, exist_ok=True)
    results = []
    for code, name in MODEL.items():
        folder = ROOT / ".model-cache" / f"indic-tiny-{name}"
        sys.path.insert(0, str(folder))
        from indic_tiny_tts import TinyTTSOnnx

        engine = TinyTTSOnnx.from_pretrained(str(folder), threads=4)
        text = english[FIELD]["en"] if code == "en" else translations[FIELD][code]
        chunks = engine._chunks(engine.normalize(text))
        started = time.perf_counter()
        audio = engine.synthesize(text, voice="female", seed=0)
        seconds = round(time.perf_counter() - started, 2)
        duration = round(len(audio) / engine.sample_rate, 2)
        if not chunks or not np.isfinite(audio).all() or duration < 2:
            raise RuntimeError(f"Invalid complete guidance audio: {code}")
        engine.save_wav(audio, out / f"{code}-{FIELD}.wav")
        results.append({"language": code, "chunks": len(chunks), "synthesis_s": seconds, "audio_duration_s": duration})
        print(results[-1], flush=True)
        sys.path.pop(0)
        for module in tuple(sys.modules):
            if module == "indic_tiny_tts" or module.startswith("indic_tiny_tts."):
                del sys.modules[module]
    (out / "results.json").write_text(json.dumps(results, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
