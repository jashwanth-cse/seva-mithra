"""Fail fast if supported form guidance and spoken tokens disagree."""

from __future__ import annotations

import hashlib
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "offline-demo/src/main/assets"


def load(name: str) -> dict:
    return json.loads((ASSETS / name).read_text(encoding="utf-8"))


def main() -> None:
    forms = load("form_catalog.json")["forms"]
    english = load("official_field_text.json")["fields"]
    translations = load("active_guidance_multilingual.json")["fields"]
    tokens = load("tts/guide_tokens.json")["languages"]
    fixed_ids = {field["id"]: field["ta"] for form in load("fixed_form_reference.json")["forms"] for field in form["fields"] if not field["skip"]}
    fixed_translations = load("fixed_guidance_multilingual.json")
    assert fixed_translations["sourceSha256"] == hashlib.sha256((ASSETS / "fixed_form_reference.json").read_bytes()).hexdigest(), "Fixed guidance source has changed"
    assert set(fixed_translations["fields"]) == set(fixed_ids), "Missing fixed-form guidance"
    active_ids = {field["id"] for form in forms for field in form["fields"]}
    assert active_ids == set(english) == set(translations), "Active guide coverage differs from the form catalog"
    vague_phrases = (
        "follow the printed instruction and enter",
        "फ़ॉर्म का निर्देश पढ़कर सही जानकारी भरें",
        "படிவத்தில் உள்ள குறிப்பைப் பார்த்து சரியான தகவலை",
        "ഫോമിലെ നിർദ്ദേശം വായിച്ച് ശരിയായ വിവരം",
        "ಫಾರ್ಮಿನ ಸೂಚನೆ ಓದಿ ಸರಿಯಾದ ಮಾಹಿತಿ",
        "ఫారమ్ సూచన చదివి సరైన సమాచారం",
    )
    for language in ("en", "hi", "ta", "ml", "te", "kn"):
        expected = active_ids | set(fixed_ids)
        assert set(tokens[language]) == expected, f"Missing voice token entries for {language}"
        for field_id in active_ids:
            text = english[field_id]["en"] if language == "en" else translations[field_id][language]
            assert text.strip(), (language, field_id, "empty guidance")
            assert not any(vague in text.lower() for vague in vague_phrases), (language, field_id, "generic fallback")
            entry = tokens[language][field_id]
            assert hashlib.sha256(text.encode("utf-8")).hexdigest() == entry["sha256"], (language, field_id, "stale spoken text")
            assert entry["chunks"] and all(chunk for chunk in entry["chunks"]), (language, field_id, "empty speech chunk")
            assert all(len(chunk) <= 2048 for chunk in entry["chunks"]), (language, field_id, "model token limit")
    for field_id, tamil in fixed_ids.items():
        assert set(fixed_translations["fields"][field_id]) == {"en", "hi", "ml", "kn", "te"}, field_id
        for language in ("en", "hi", "ta", "ml", "te", "kn"):
            value = tamil if language == "ta" else fixed_translations["fields"][field_id][language]
            assert value.strip(), (field_id, language, "empty fixed guidance")
            entry = tokens[language][field_id]
            assert hashlib.sha256(value.encode("utf-8")).hexdigest() == entry["sha256"], (field_id, language, "stale fixed-form speech")
            assert entry["chunks"] and all(entry["chunks"]), (field_id, language)
    print(f"PASS: {len(active_ids) + len(fixed_ids)} guide groups x 6 languages; text matches spoken tokens")


if __name__ == "__main__":
    main()
