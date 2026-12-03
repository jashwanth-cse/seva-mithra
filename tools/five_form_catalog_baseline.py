"""Compare the app's current catalog with the five supplied test PDFs.

This measures catalog coverage only. PDF-extracted text is not ML Kit OCR and
this result must never be described as on-device detection accuracy.
"""

from __future__ import annotations

import json
import hashlib
import re
from pathlib import Path

import pdfplumber


ROOT = Path(__file__).resolve().parents[1]
FORMS = ROOT / "test forms"
CATALOG = ROOT / "offline-demo/src/main/assets/form_catalog.json"
MANIFEST = ROOT / "docs/testing/five_form_reference_manifest.json"
MAPPING = {
    "Form_6_Voter ID.pdf": "eci-form-6-en",
    "Voter ID Correction.pdf": "eci-form-8-en",
    "Form-93 New PAN.pdf": None,
    "Indira Gandhi National Old Age Pension.pdf": None,
    "Agricultural Labour Pension form.pdf": None,
}


def normalize(value: str) -> str:
    return re.sub(r" +", " ", re.sub(r"[^a-z0-9]+", " ", value.lower())).strip()


def main() -> None:
    manifest = json.loads(MANIFEST.read_text(encoding="utf-8"))
    for entry in manifest["forms"]:
        actual = hashlib.sha256((ROOT / entry["file"]).read_bytes()).hexdigest()
        if actual != entry["sha256"]:
            raise SystemExit(f"Supplied PDF changed: {entry['file']}")
    print("PASS: all five supplied PDF hashes match the audited versions")
    forms = {
        form["id"]: form
        for form in json.loads(CATALOG.read_text(encoding="utf-8"))["forms"]
    }
    for filename, catalog_id in MAPPING.items():
        with pdfplumber.open(FORMS / filename) as pdf:
            pages = [normalize(page.extract_text() or "") for page in pdf.pages]
        form = forms.get(catalog_id) if catalog_id else None
        print(f"\n{filename}: {len(pages)} PDF pages")
        if form is None:
            print("  CATALOG: UNSUPPORTED; no field guidance or highlighting possible")
            continue
        found = []
        missing = []
        for field in form["fields"]:
            page = field["page"] - 1
            candidates = [normalize(alias) for alias in field["aliases"]]
            (found if 0 <= page < len(pages) and any(alias in pages[page] for alias in candidates) else missing).append(field["id"])
        print(f"  CATALOG: {len(form['fields'])} broad entries; {len(found)} exact alias hits in PDF text")
        print(f"  ALIAS MISSES: {', '.join(missing) or 'none'}")
        print("  NOTE: unlisted form fields are absent regardless of OCR quality")


if __name__ == "__main__":
    main()
