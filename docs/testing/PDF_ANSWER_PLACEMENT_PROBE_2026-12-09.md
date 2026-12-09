# PDF answer placement probe — 9 December 2026

All seven supplied PDFs have zero AcroForm fields. Their printed-label highlight boxes cannot be reused as answer positions. Form 6 has 1,579 vector drawings on page 1, including character boxes; the passport PDF has no vector drawings and needs image-based layout review.

I rendered ECI Form 6 page 1 and tested one synthetic Aadhaar-number placement on the exact pinned PDF. The probe writes into PDF coordinates `(205, 558, 438, 575)` and reopens the output successfully. The answer lands in the intended Aadhaar row, but a normal text string does **not** align one digit per character box. It is therefore a **failed production placement check**, despite passing the simple page/blank-area check. The date-of-birth row also contains printed `d d / m m / y y y y` placeholders, so an empty-area test rejects it; that row needs per-cell placement or a reviewed overlay strategy.

**Follow-up:** Replacing the single text string with 12 separately centered glyphs at the detected 19.29-point cell pitch produced a visually aligned synthetic Aadhaar row on the pinned PDF. The script now verifies the input SHA-256 before drawing. This is one field on one exact PDF, not a general answer-placement system; the synthetic all-zero value is deliberately not a real identity number.

Reproduce locally with `PYTHONPATH=<PyMuPDF installation> python tools/pdf_answer_probe.py`. The generated synthetic PDF and PNG are under `tmp/pdfs/` and are not personal data.

## Decision

Do not enable automatic PDF filling yet. For each exact form revision, map **answer regions** separately from label regions. Character-box fields need one glyph per cell, while lines, checkboxes, and multiline addresses need different placement rules. Render every page after filling and compare it against a human-approved expected image. Unknown form revisions should remain manual guidance only.

The user does not need to provide more PDFs for this first pass. To approve final placement, a human must review filled previews and provide synthetic expected values for every field or approve the prepared fixtures. Real personal documents are unnecessary.
