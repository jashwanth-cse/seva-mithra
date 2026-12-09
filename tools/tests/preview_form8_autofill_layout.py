"""Draw only synthetic values to inspect the pinned Form 8 autofill geometry."""
import hashlib
import json
from pathlib import Path

import pdfplumber
from PIL import ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[2]
PDF = ROOT / "test forms/Voter ID Correction.pdf"
LAYOUT = json.loads((ROOT / "offline-demo/src/main/assets/form8_replacement_layout.json").read_text(encoding="utf-8"))
assert hashlib.sha256(PDF.read_bytes()).hexdigest() == LAYOUT["sha256"]
OUT = ROOT / "tmp/form8-autofill-preview"
OUT.mkdir(parents=True, exist_ok=True)
SCALE = 130 / 72
FONT_PATH = "C:/Windows/Fonts/arial.ttf"
answers = {
    "applicant_name": "RAVI KUMAR", "aadhaar_number": "000000000000",
    "mobile_self": "9000000000", "assembly_number": "100",
    "assembly_name": "SAMPLE CONSTITUENCY", "epic_number": "ABC1234567",
    "email_self": "sample@example.test", "declaration_date": "09/12/2026",
    "declaration_place": "SAMPLE TOWN",
}

with pdfplumber.open(PDF) as doc:
    for page_number, page in enumerate(doc.pages, 1):
        image = page.to_image(resolution=130).original.copy()
        pen = ImageDraw.Draw(image)
        for key, spec in LAYOUT["cells"].items():
            if spec["page"] != page_number:
                continue
            chars = answers[key]
            assert len(chars) <= len(spec["edges"]) - 1, key
            font = ImageFont.truetype(FONT_PATH, round(8 * SCALE))
            for i, char in enumerate(chars):
                center = (spec["edges"][i] + spec["edges"][i+1]) / 2
                pen.text((center * SCALE, (spec["top"] + spec["bottom"]) * SCALE / 2),
                         char, fill="black", font=font, anchor="mm")
        for key, spec in LAYOUT["lines"].items():
            if spec["page"] != page_number:
                continue
            font = ImageFont.truetype(FONT_PATH, round(spec["fontSize"] * SCALE))
            assert pen.textlength(answers[key], font=font) <= spec["maxWidth"] * SCALE, key
            pen.text((spec["x"] * SCALE, spec["baseline"] * SCALE), answers[key],
                     fill="black", font=font, anchor="ls")
        for key in ("aadhaar_provided", "replacement_purpose", "reason_lost"):
            spec = LAYOUT["checks"][key]
            if spec["page"] == page_number:
                pen.text((spec["x"] * SCALE, spec["y"] * SCALE), "X", fill="black",
                         font=ImageFont.truetype(FONT_PATH, round(11 * SCALE)), anchor="mm")
        image.save(OUT / f"page-{page_number}.png")
print(f"Synthetic preview rendered: {OUT}")
