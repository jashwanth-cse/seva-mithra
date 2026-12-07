"""Count runtime field candidates on the user's two sample PDFs.

This is a coverage probe, not field accuracy: no complete human annotation exists.
Run with PyMuPDF available and Tesseract installed. Images use Tesseract only
for this desktop proxy; the Android app uses bundled ML Kit instead.
"""
import json
import os
from pathlib import Path
import subprocess
import tempfile

import pymupdf

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "offline-demo/src/main/java/org/sevamithra/offlinedemo/DynamicFormGuide.java"
PROBE = ROOT / "tools/tests/DynamicFixtureProbe.java"
TESSERACT = Path(r"C:\Program Files\Tesseract-OCR\tesseract.exe")

def page_lines(page):
    text = page.get_text("text")
    if text.strip():
        return [line.strip() for line in text.splitlines() if line.strip()], "pdf-text"
    with tempfile.TemporaryDirectory() as tmp:
        image = Path(tmp) / "page.png"
        page.get_pixmap(matrix=pymupdf.Matrix(2, 2), alpha=False).save(image)
        result = subprocess.run([str(TESSERACT), str(image), "stdout", "-l", "eng"],
                                capture_output=True, text=True, encoding="utf-8", errors="replace", check=True)
        return [line.strip() for line in result.stdout.splitlines() if line.strip()], "desktop-ocr"

def main():
    if not TESSERACT.is_file():
        raise SystemExit("Tesseract unavailable; desktop image-only PDF test cannot run")
    documents = sorted((ROOT / "sample_docs").glob("*.pdf"))
    if not documents:
        raise SystemExit("No sample PDFs found")
    results = []
    with tempfile.TemporaryDirectory() as tmp:
        subprocess.run(["javac", "-encoding", "UTF-8", "-d", tmp, str(JAVA), str(PROBE)], check=True)
        for path in documents:
            with pymupdf.open(path) as document:
                for page_number, page in enumerate(document, 1):
                    lines, source = page_lines(page)
                    run = subprocess.run(["java", "-cp", tmp,
                                          "org.sevamithra.offlinedemo.DynamicFixtureProbe"],
                                         input="\n".join(lines), capture_output=True,
                                         text=True, encoding="utf-8", check=True)
                    types = run.stdout.splitlines()
                    results.append({"document": path.name, "page": page_number,
                                    "text_source": source, "lines": len(lines),
                                    "candidate_count": len(types), "types": types})
    print(json.dumps(results, ensure_ascii=False, indent=2))

if __name__ == "__main__":
    main()
