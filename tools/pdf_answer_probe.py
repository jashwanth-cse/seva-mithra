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
    ("applicant_name_en", pymupdf.Rect(30, 321.2, 473, 335), "RAVI KUMAR", 321.2, 331.9, False),
    ("aadhaar_number", pymupdf.Rect(205, 558, 438, 575), "0000 0000 0000", 559.1, 569.5, False),
    ("date_of_birth", pymupdf.Rect(167, 623, 361, 639), "01/01/1990", 624.4, 635.0, True),
]
for name, rect, value, top, baseline, replace_placeholders in placements:
    assert page.rect.contains(rect), name
    if not replace_placeholders:
        assert not any(rect.intersects(word[:4]) for word in page.get_text("words") if word[4].strip()), name
    chars = value.replace(" ", "") if name == "aadhaar_number" else value
    boundaries = sorted(set(round(item[1].x0, 1) for drawing in page.get_drawings()
                            for item in drawing["items"] if item[0] == "re"
                            and abs(item[1].y0 - top) < 0.8 and 10 < item[1].height < 15
                            and item[1].width < 1 and rect.x0 - 1 < item[1].x0 < rect.x1 + 1))
    assert len(boundaries) > len(chars), (name, len(boundaries), len(chars))
    for index, char in enumerate(chars):
        cell_left, cell_right = boundaries[index:index+2]
        if replace_placeholders:
            page.draw_rect(pymupdf.Rect(cell_left + 1, 624.6, cell_right - 1, 637.4), color=None, fill=(1, 1, 1), overlay=True)
        width = pymupdf.get_text_length(char, fontname="helv", fontsize=8)
        page.insert_text(((cell_left + cell_right - width) / 2, baseline), char, fontsize=8, fontname="helv", color=(0, 0, 0))
output = out / "form6-synthetic-filled.pdf"
doc.save(output)
doc.close()
reopened = pymupdf.open(output)
assert sum(reopened[0].get_text().count(digit) for digit in "0") >= 12
reopened[0].get_pixmap(matrix=pymupdf.Matrix(1.5, 1.5)).save(out / "form6-synthetic-filled.png")
print(output)

# Separate pinned Form 8 revision: one synthetic Aadhaar row only.
form8 = root / "test forms/Voter ID Correction.pdf"
form8_hash = next(form["sha256"] for form in reference["forms"] if form["id"] == "eci-form-8-en-supplied")
assert hashlib.sha256(form8.read_bytes()).hexdigest() == form8_hash
doc8 = pymupdf.open(form8)
page8 = doc8[0]
row = pymupdf.Rect(205, 270.8, 438, 284.6)
assert not any(row.intersects(word[:4]) for word in page8.get_text("words") if word[4].strip())
boundaries = sorted(set(round(item[1].x0, 1) for drawing in page8.get_drawings()
                        for item in drawing["items"] if item[0] == "re"
                        and abs(item[1].y0 - 271.0) < 0.8 and 10 < item[1].height < 15
                        and item[1].width < 1 and row.x0 - 1 < item[1].x0 < row.x1 + 1))
assert len(boundaries) == 13
for index, char in enumerate("000000000000"):
    left, right = boundaries[index:index+2]
    width = pymupdf.get_text_length(char, fontname="helv", fontsize=8)
    page8.insert_text(((left + right - width) / 2, 281.6), char, fontsize=8, fontname="helv", color=(0, 0, 0))
output8 = out / "form8-synthetic-filled.pdf"
doc8.save(output8)
doc8.close()
check8 = pymupdf.open(output8)
assert check8.page_count == 2
check8[0].get_pixmap(matrix=pymupdf.Matrix(1.5, 1.5)).save(out / "form8-synthetic-filled.png")
print(output8)
