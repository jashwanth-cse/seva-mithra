"""Annotate the exact supplied Form 8 PDF's replacement-EPIC answer regions.

The app verifies the source PDF hash before using this geometry. No personal data
or model-generated coordinates enter this file.
"""
import hashlib
import json
from pathlib import Path

import pdfplumber

ROOT = Path(__file__).resolve().parents[2]
PDF = ROOT / "test forms/Voter ID Correction.pdf"
OUTPUT = ROOT / "offline-demo/src/main/assets/form8_replacement_layout.json"
REFERENCE = ROOT / "offline-demo/src/main/assets/fixed_form_reference.json"


def edges(page, top, lo, hi, expected):
    values = sorted({round(r["x0"], 2) for r in page.rects
                     if r["width"] < 1 and 10 < r["height"] < 18
                     and abs(r["top"] - top) < 0.3 and lo <= r["x0"] <= hi})
    assert len(values) == expected + 1, (top, values)
    return values


with pdfplumber.open(PDF) as doc:
    assert len(doc.pages) == 2
    assert all(abs(p.width - 612) < 0.1 and abs(p.height - 841.68) < 0.1 for p in doc.pages)
    known = json.loads(REFERENCE.read_text(encoding="utf-8"))
    pinned = next(form for form in known["forms"] if form["id"] == "eci-form-8-en-supplied")
    assert hashlib.sha256(PDF.read_bytes()).hexdigest() == pinned["sha256"]
    page = doc.pages[0]
    layout = {
        "schemaVersion": 1,
        "formId": "eci-form-8-en-supplied",
        "purpose": "replacement_epic_without_correction",
        "sha256": hashlib.sha256(PDF.read_bytes()).hexdigest(),
        "pageSize": [612, 841.68],
        "cells": {
            "applicant_name": {"page": 1, "top": 219.41, "bottom": 232.87,
                               "edges": edges(page, 219.41, 145, 573, 22)},
            "aadhaar_number": {"page": 1, "top": 271.0, "bottom": 284.44,
                               "edges": edges(page, 271.0, 204, 438, 12)},
            "mobile_self": {"page": 1, "top": 318.3, "bottom": 331.75,
                            "edges": edges(page, 318.3, 336, 523, 10)},
        },
        "lines": {
            "assembly_number": {"page": 1, "x": 303, "baseline": 181, "maxWidth": 22, "fontSize": 9},
            "assembly_name": {"page": 1, "x": 385, "baseline": 181, "maxWidth": 217, "fontSize": 9},
            "epic_number": {"page": 1, "x": 102, "baseline": 250, "maxWidth": 155, "fontSize": 10},
            "email_self": {"page": 1, "x": 136, "baseline": 368, "maxWidth": 384, "fontSize": 9},
            "declaration_date": {"page": 2, "x": 46, "baseline": 638, "maxWidth": 72, "fontSize": 9},
            "declaration_place": {"page": 2, "x": 47, "baseline": 652, "maxWidth": 155, "fontSize": 9},
        },
        "checks": {
            "aadhaar_provided": {"page": 1, "x": 60, "y": 279},
            "aadhaar_unavailable": {"page": 1, "x": 60, "y": 297},
            "replacement_purpose": {"page": 1, "x": 51, "y": 460},
            "reason_lost": {"page": 2, "x": 33, "y": 408},
            "reason_destroyed": {"page": 2, "x": 162, "y": 408},
            "reason_mutilated": {"page": 2, "x": 33, "y": 437},
        },
        "manualOnly": ["applicant_signature_or_thumb_impression", "required_attachment_or_old_epic"],
    }

OUTPUT.write_text(json.dumps(layout, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
print(f"Form 8 replacement layout: {sum(len(x['edges'])-1 for x in layout['cells'].values())} cells, "
      f"{len(layout['lines'])} text lines, {len(layout['checks'])} checkboxes PASS")
