"""Synthetic Form 6 answer placement probe. Never uses real personal data."""
from pathlib import Path
import pymupdf

root = Path(__file__).resolve().parents[1]
source = root / "test forms/Form_6_Voter ID.pdf"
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
    result = page.insert_textbox(rect, value, fontsize=8, fontname="helv", color=(0, 0, 0))
    assert result >= 0, (name, result)
output = out / "form6-synthetic-filled.pdf"
doc.save(output)
doc.close()
reopened = pymupdf.open(output)
assert all(value in reopened[0].get_text() for _, _, value in placements)
reopened[0].get_pixmap(matrix=pymupdf.Matrix(1.5, 1.5)).save(out / "form6-synthetic-filled.png")
print(output)
