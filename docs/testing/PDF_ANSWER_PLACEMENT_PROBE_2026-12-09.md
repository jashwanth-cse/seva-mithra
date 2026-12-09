# PDF answer placement probe — 9 December 2026

All seven supplied PDFs have zero AcroForm fields. Their printed-label highlight boxes cannot be reused as answer positions. Form 6 has 1,579 vector drawings on page 1, including character boxes; the passport PDF has no vector drawings and needs image-based layout review.

I rendered ECI Form 6 page 1 and tested one synthetic Aadhaar-number placement on the exact pinned PDF. The probe writes into PDF coordinates `(205, 558, 438, 575)` and reopens the output successfully. The answer lands in the intended Aadhaar row, but a normal text string does **not** align one digit per character box. It is therefore a **failed production placement check**, despite passing the simple page/blank-area check. The date-of-birth row also contains printed `d d / m m / y y y y` placeholders, so an empty-area test rejects it; that row needs per-cell placement or a reviewed overlay strategy.

**Follow-up:** Replacing the single text string with 12 separately centered glyphs at the detected 19.29-point cell pitch produced a visually aligned synthetic Aadhaar row on the pinned PDF. The script now verifies the input SHA-256 before drawing. This is one field on one exact PDF, not a general answer-placement system; the synthetic all-zero value is deliberately not a real identity number.

**Second probe:** The same vector-cell method places synthetic `RAVI KUMAR` into the applicant-name boxes and `01/01/1990` into the date-of-birth boxes. The DOB row needs a small white overlay inside each cell to hide printed placeholders while preserving the borders. I reopened and visually checked the generated two-page PDF. These are three inspected placements on one pinned revision; they are not a complete form or an Android export implementation. Text extraction from the output separates one-character cells, so visual inspection remains essential.

**Form 8 probe:** On the separately SHA-256-pinned supplied Form 8, I placed a synthetic all-zero Aadhaar number into its 12 vector cells. The reopened two-page PDF renders with each digit centered in its own cell. The applicable Aadhaar/no-Aadhaar checkbox and other fields remain untouched; this tests only the answer row.

Reproduce locally with `PYTHONPATH=<PyMuPDF installation> python tools/pdf_answer_probe.py`. The generated synthetic PDF and PNG are under `tmp/pdfs/` and are not personal data.

## Decision

Do not enable automatic PDF filling yet. For each exact form revision, map **answer regions** separately from label regions. Character-box fields need one glyph per cell, while lines, checkboxes, and multiline addresses need different placement rules. Render every page after filling and compare it against a human-approved expected image. Unknown form revisions should remain manual guidance only.

The user does not need to provide more PDFs for this first pass. To approve final placement, a human must review filled previews and provide synthetic expected values for every field or approve the prepared fixtures. Real personal documents are unnecessary.
