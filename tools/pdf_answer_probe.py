"""Synthetic Form 6 answer placement probe. Never uses real personal data."""
from pathlib import Path
import hashlib
import json
import pymupdf

root = Path(__file__).resolve().parents[1]
source = root / "test forms/Form_6_Voter ID.pdf"
reference = json.loads((root / "offline-demo/src/main/assets/fixed_form_reference.json").read_text(encoding="utf-8"))
expected_hash = next(form["sha256"] for form in reference["forms"] if form["id"] == "eci-form-6-en-supplied")
assert hashlib.sha256(source.read_bytes()).hexdigest() == expected_hash
out = root / "tmp/pdfs"
out.mkdir(parents=True, exist_ok=True)
doc = pymupdf.open(source)
page = doc[0]
# Exact PDF points, visually checked on the pinned Form 6 PDF only.
placements = [
    ("aadhaar_number", pymupdf.Rect(205, 558, 438, 575), "0000 0000 0000"),
]
for name, rect, value in placements:
    assert page.rect.contains(rect), name
    assert not any(rect.intersects(word[:4]) for word in page.get_text("words") if word[4].strip()), name
    digits = value.replace(" ", "")
    assert name == "aadhaar_number" and len(digits) == 12
    for index, digit in enumerate(digits):
        cell_left = 205.75 + index * 19.29
        cell_right = 205.75 + (index + 1) * 19.29
        width = pymupdf.get_text_length(digit, fontname="helv", fontsize=8)
        page.insert_text(((cell_left + cell_right - width) / 2, 569.5), digit, fontsize=8, fontname="helv", color=(0, 0, 0))
output = out / "form6-synthetic-filled.pdf"
doc.save(output)
doc.close()
reopened = pymupdf.open(output)
assert sum(reopened[0].get_text().count(digit) for digit in "0") >= 12
reopened[0].get_pixmap(matrix=pymupdf.Matrix(1.5, 1.5)).save(out / "form6-synthetic-filled.png")
print(output)
