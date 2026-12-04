"""Prepare pinned Indic Tiny TTS assets and reviewed-guide tokens for Android."""

from __future__ import annotations

import hashlib
import json
import shutil
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "offline-demo/src/main/assets/tts"
SOURCE = ROOT / ".model-cache"
LANGS = {"en": "english", "hi": "hindi", "ta": "tamil", "ml": "malayalam", "te": "telugu", "kn": "kannada"}
BUNDLED = {"en"}
REVISIONS = {
    "en": "bc79a9779ec01a1679e9245cf59296a4630dfcdd",
    "hi": "ccd6b151e33eddc3a2d0afc6bdf582d63a83b0b7",
    "ta": "39997481d9297ea3fb0ae2d417fe6b91f17cf1d7",
    "ml": "9069008871542a03f7a737da99f4bc91af5f76bb",
    "te": "fa3137cc55e4be4bb318a59c1528696bc17db045",
    "kn": "c9081b69626e8803236e55bae2012563684944f5",
}
GUIDE = json.loads((ROOT / "offline-demo/src/main/assets/active_guidance_multilingual.json").read_text(encoding="utf-8"))["fields"]
OFFICIAL = json.loads((ROOT / "offline-demo/src/main/assets/official_field_text.json").read_text(encoding="utf-8"))
FIXED = json.loads((ROOT / "offline-demo/src/main/assets/fixed_form_reference.json").read_text(encoding="utf-8"))["forms"]


def digest(path: Path) -> dict:
    return {"bytes": path.stat().st_size, "sha256": hashlib.sha256(path.read_bytes()).hexdigest()}


def main() -> None:
    ASSETS.mkdir(parents=True, exist_ok=True)
    (ASSETS / "shared").mkdir(exist_ok=True)
    shared = SOURCE / "indic-tiny-english/onnx/vocoder.onnx"
    shutil.copy2(shared, ASSETS / "shared/vocoder.onnx")
    catalog = {"version": 1, "vocoder": digest(shared), "languages": {}}
    tokens = {"version": 1, "languages": {}}
    for code, language in LANGS.items():
        folder = SOURCE / f"indic-tiny-{language}"
        if code not in BUNDLED:
            stale = ASSETS / code
            for graph in ("text_encoder", "flow_decoder"):
                (stale / f"{graph}.onnx").unlink(missing_ok=True)
            if stale.is_dir() and not any(stale.iterdir()):
                stale.rmdir()
        sys.path.insert(0, str(folder))
        from indic_tiny_tts import TinyTTSOnnx

        tts = TinyTTSOnnx.from_pretrained(str(folder), threads=2)
        cfg = tts.config
        speaker = cfg["voices"]["female"]
        files = {}
        for graph in ("text_encoder", "flow_decoder"):
            path = folder / "onnx" / f"{graph}.onnx"
            files[graph] = digest(path)
            if code in BUNDLED:
                target = ASSETS / code
                target.mkdir(exist_ok=True)
                shutil.copy2(path, target / f"{graph}.onnx")
        catalog["languages"][code] = {
            "bundled": code in BUNDLED,
            "revision": REVISIONS[code],
            "repo": f"sulabhkatiyar/indic-tiny-tts-{language}",
            "language_id": cfg["ids"]["language"],
            "speaker_id": cfg["ids"]["speakers"][speaker],
            "style_id": cfg["ids"]["styles"][cfg["synthesis"]["style"]],
            "length_scale": cfg["synthesis"]["length_scale"][speaker],
            "temperature": cfg["synthesis"]["temperature"],
            "timesteps": cfg["synthesis"]["n_timesteps"],
            "mel_mean": cfg["mel_stats"][0],
            "mel_std": cfg["mel_stats"][1],
            "pause_s": cfg["synthesis"]["sentence_pause_s"],
            "files": files,
        }
        entries = {}
        for field_id in OFFICIAL["fields"]:
            text = OFFICIAL["fields"][field_id]["en"] if code == "en" else GUIDE[field_id][code]
            chunks = [tts._ids(chunk) for chunk in tts._chunks(tts.normalize(text))]
            if not chunks:
                raise ValueError(f"No speech tokens for {code}/{field_id}")
            entries[field_id] = {"sha256": hashlib.sha256(text.encode("utf-8")).hexdigest(), "chunks": chunks}
        fixed_translations = json.loads((ROOT / "offline-demo/src/main/assets/fixed_guidance_multilingual.json").read_text(encoding="utf-8"))["fields"]
        for form in FIXED:
            for field in form["fields"]:
                if field["skip"]:
                    continue
                text = field["ta"] if code == "ta" else fixed_translations[field["id"]][code]
                chunks = [tts._ids(chunk) for chunk in tts._chunks(tts.normalize(text))]
                if not chunks:
                    raise ValueError(f"No speech tokens for {code}/{field['id']}")
                entries[field["id"]] = {"sha256": hashlib.sha256(text.encode("utf-8")).hexdigest(), "chunks": chunks}
        tokens["languages"][code] = entries
        sys.path.pop(0)
        for key in tuple(sys.modules):
            if key == "indic_tiny_tts" or key.startswith("indic_tiny_tts."):
                del sys.modules[key]
        print(f"{code}: {len(entries)} field token sets", flush=True)
    (ASSETS / "catalog.json").write_text(json.dumps(catalog, indent=2) + "\n", encoding="utf-8")
    (ASSETS / "guide_tokens.json").write_text(json.dumps(tokens, ensure_ascii=False, separators=(",", ":")) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
