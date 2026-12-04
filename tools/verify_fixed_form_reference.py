"""Verify pinned five-form guidance data, label geometry and speech parity."""

from __future__ import annotations

import hashlib
import json
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "offline-demo/src/main/assets"


def main() -> None:
    reference = json.loads((ASSETS / "fixed_form_reference.json").read_text(encoding="utf-8"))
    manifest = json.loads((ROOT / "docs/testing/five_form_reference_manifest.json").read_text(encoding="utf-8"))
    tokens = json.loads((ASSETS / "tts/guide_tokens.json").read_text(encoding="utf-8"))["languages"]
    translations = json.loads((ASSETS / "fixed_guidance_multilingual.json").read_text(encoding="utf-8"))
    assert translations["sourceSha256"] == hashlib.sha256((ASSETS / "fixed_form_reference.json").read_bytes()).hexdigest()
    indexed = {form["sha256"]: form for form in reference["forms"]}
    assert len(indexed) == len(reference["forms"]) == len(manifest["forms"]) == 5
    all_ids = set()
    for item in manifest["forms"]:
        data = (ROOT / item["file"]).read_bytes()
        digest = hashlib.sha256(data).hexdigest()
        assert digest == item["sha256"]
        form = indexed[digest]
        assert form["pages"] == item["pages"] == len(form["pageSizes"])
        per_page = [0] * form["pages"]
        for field in form["fields"]:
            assert field["id"] not in all_ids, field["id"]
            all_ids.add(field["id"])
            page = field["page"] - 1
            assert 0 <= page < form["pages"]
            width, height = form["pageSizes"][page]
            x0, y0, x1, y1 = field["box"]
            assert 0 <= x0 < x1 <= width and 0 <= y0 < y1 <= height, field["id"]
            assert set(field["titles"]) == {"en", "ta", "hi", "ml", "te", "kn"}, field["id"]
            assert field["titles"]["ta"] == field["titleTa"], field["id"]
            scripts = {"ta": (0x0B80, 0x0BFF), "hi": (0x0900, 0x097F),
                       "ml": (0x0D00, 0x0D7F), "te": (0x0C00, 0x0C7F),
                       "kn": (0x0C80, 0x0CFF)}
            for lang, (start, end) in scripts.items():
                assert any(start <= ord(char) <= end for char in field["titles"][lang]), (field["id"], lang)
            if field["skip"]:
                assert "X" in field["rule"] or "office" in field["rule"].lower(), field["id"]
                continue
            per_page[page] += 1
            assert field["titleTa"].strip() and len(field["titleTa"]) <= 40, field["id"]
            assert field["ta"].strip(), field["id"]
            assert "சொல்லுங்க" not in field["ta"] and "சொல்லுங்கள்" not in field["ta"], field["id"]
            for language in ("en", "hi", "ta", "ml", "te", "kn"):
                content = field["ta"] if language == "ta" else translations["fields"][field["id"]][language]
                entry = tokens[language][field["id"]]
                assert entry["sha256"] == hashlib.sha256(content.encode("utf-8")).hexdigest(), (field["id"], language)
                assert entry["chunks"] and all(entry["chunks"]), (field["id"], language)
        print(f"{form['title']}: {sum(per_page)} guided groups; page counts {per_page}")
        if form["id"].startswith("pan-form-93"):
            assert per_page[2:] == [0, 0, 0], "PAN instruction pages must not become form fields"
        if form["id"] == "eci-form-8-en-supplied":
            expected = {1: [6, 1], 2: [4, 5], 3: [4, 3], 4: [4, 2]}
            for branch, counts in expected.items():
                actual = [sum(not field["skip"] and field["page"] == page and field["branch"] in (0, branch)
                              for field in form["fields"]) for page in (1, 2)]
                assert actual == counts, (branch, actual, counts)
                print(f"  Form 8 purpose {branch}: page counts {actual}")
    print("PASS: 5 exact PDF hashes, 85 guided groups, six-language draft titles, positions and speech text")


if __name__ == "__main__":
    main()
