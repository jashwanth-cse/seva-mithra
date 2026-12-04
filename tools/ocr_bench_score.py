"""Score on-device OCR against selectable text in the pinned blank PDFs.

This is a word-bag comparison, not CER/WER: page reading order and PDF glyph
encoding differ from OCR output. Malayalam PDFs with corrupt embedded glyph
maps are excluded from word accuracy rather than reported as false precision.
"""
from __future__ import annotations

import collections
import json
import re
import sys
from pathlib import Path

import pdfplumber
from build_fixed_form_reference import ANCHORS

ROOT = Path(__file__).resolve().parents[1]
PATTERN = re.compile(r"[a-z0-9]+", re.I)


def words(text: str) -> collections.Counter[str]:
    return collections.Counter(PATTERN.findall(text.casefold()))


def score(results: list[dict]) -> dict:
    pages = []
    for result in results:
        source = ROOT / result["pdf"]
        with pdfplumber.open(source) as pdf:
            reference = pdf.pages[result["page"] - 1].extract_text() or ""
        recognized = " ".join(result["regions"]["labels"])
        counts = words(reference)
        found = words(recognized)
        overlap = sum((counts & found).values())
        # These Malayalam PDFs have broken text-to-Unicode maps. This check
        # prevents an English-only token score from masquerading as coverage.
        supported = "-en-" in result["formId"]
        anchors = []
        if supported:
            for raw_anchor in ANCHORS[result["formId"]]:
                raw_anchor = raw_anchor.lstrip("!")
                page_number, needle, *_ = raw_anchor.split("|")
                if int(page_number) == result["page"]:
                    anchors.append(needle)
        normalized_ocr = " ".join(PATTERN.findall(recognized.casefold()))
        anchor_hits = sum(" ".join(PATTERN.findall(anchor.casefold())) in normalized_ocr for anchor in anchors)
        pages.append({
            "formId": result["formId"], "page": result["page"],
            "variant": result["variant"], "inferenceMs": result["inferenceMs"],
            "sampledPssKb": result["sampledPssKb"],
            "referenceWords": sum(counts.values()) if supported else None,
            "matchedWords": overlap if supported else None,
            "wordBagRecall": round(overlap / sum(counts.values()), 4) if supported and counts else None,
            "wordBagPrecision": round(overlap / sum(found.values()), 4) if supported and found else None,
            "exactAnchorHits": anchor_hits if supported else None,
            "exactAnchorCount": len(anchors) if supported else None,
            "missingTop": (counts - found).most_common(15) if supported else None,
        })
    eligible = [p for p in pages if p["referenceWords"]]
    summary = {
        "evaluatedEnglishPages": len(eligible), "allPages": len(pages),
        "wordBagRecall": round(sum(p["matchedWords"] for p in eligible) / sum(p["referenceWords"] for p in eligible), 4),
        "exactAnchorRecall": round(sum(p["exactAnchorHits"] for p in eligible) / sum(p["exactAnchorCount"] for p in eligible), 4),
        "medianInferenceMs": sorted(p["inferenceMs"] for p in pages)[len(pages) // 2],
        "peakSampledPssMb": round(max(p["sampledPssKb"] for p in pages) / 1024, 1),
        "method": "case-insensitive Latin alphanumeric multiset overlap against PDF extracted text and exact audited label-anchor substring recall; neither is CER/WER or field correctness",
        "pages": pages,
    }
    return summary


if __name__ == "__main__":
    path = Path(sys.argv[1])
    result = score(json.loads(path.read_text(encoding="utf-8")))
    print(json.dumps(result, ensure_ascii=False, indent=2))
