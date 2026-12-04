"""Render the five pinned blank PDFs into disposable on-device OCR fixtures.

Outputs are ignored by Git. The PDF bytes and their SHA-256 values are the
reference; generated raster images are benchmark inputs, not ground truth.
"""

from __future__ import annotations

import hashlib
import json
import subprocess
import sys
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
MANIFEST = ROOT / "docs/testing/five_form_reference_manifest.json"
OUTPUT = ROOT / "florence-eval/mlkit-pan-eval/src/main/assets/generated"


def main() -> None:
    OUTPUT.mkdir(parents=True, exist_ok=True)
    records = []
    for index, form in enumerate(json.loads(MANIFEST.read_text(encoding="utf-8"))["forms"]):
        source = ROOT / form["file"]
        assert hashlib.sha256(source.read_bytes()).hexdigest() == form["sha256"], source
        for page in range(1, form["pages"] + 1):
            stem = f"f{index + 1}_p{page}"
            subprocess.run(
                ["pdftoppm", "-f", str(page), "-l", str(page), "-singlefile",
                 "-scale-to", "2400", "-png", str(source), str(OUTPUT / stem)],
                check=True, stdout=subprocess.DEVNULL,
            )
            records.append({"input": f"generated/{stem}.png", "formId": form["id"],
                            "pdf": form["file"], "page": page, "variant": "clean"})
            if "--compare-scaling" in sys.argv and form["id"] == "pan-form-93-individual-en-supplied" and page in (1, 4):
                for size in (1800, 3000):
                    variant_stem = f"{stem}_{size}"
                    subprocess.run(
                        ["pdftoppm", "-f", str(page), "-l", str(page), "-singlefile",
                         "-scale-to", str(size), "-png", str(source), str(OUTPUT / variant_stem)],
                        check=True, stdout=subprocess.DEVNULL,
                    )
                    records.append({"input": f"generated/{variant_stem}.png", "formId": form["id"],
                                    "pdf": form["file"], "page": page, "variant": f"scale-{size}"})
    if "--compare-scaling" in sys.argv:
        records = [r for r in records if r["formId"] == "pan-form-93-individual-en-supplied" and r["page"] in (1, 4)]
    (OUTPUT / "manifest.json").write_text(json.dumps(records, indent=2) + "\n", encoding="utf-8")
    print(f"Prepared {len(records)} PDF page variants for ML Kit on-device OCR")


if __name__ == "__main__":
    main()
