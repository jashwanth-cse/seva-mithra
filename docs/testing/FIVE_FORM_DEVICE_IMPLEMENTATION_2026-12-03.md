# Five-form PDF path: implementation and test record

**Date:** 3 December 2026. **Status:** developer test build; field guidance is draft and not approved for real government submissions.

## Architecture now implemented

- The existing Android document picker accepts a complete PDF. `PdfRenderer` keeps the PDF open and renders one page at a time in the zoomable viewer. The user never selects page images separately. Rendering pixels is still necessary for display and for ML Kit OCR on unknown/scanned PDFs; it does not upload data.
- For the **exact five blank PDFs** in `test forms/`, the app computes SHA-256 from the selected PDF bytes and selects a pinned on-device label map. The map is built offline from the audited PDF text positions and ships in the APK. This avoids missing printed labels when English-only OCR cannot read Malayalam. It is a deterministic form-template path, **not a trained model or a measured 100% OCR result**.
- The fixed map contains 85 user guidance groups and four office-only groups across 13 pages. Office-only groups are skipped. PAN Form 93 pages 3–5 remain viewable as instructions, with no entry guidance.
- Tamil guidance text from the audit is paired with precomputed Indic Tiny TTS tokens. The app checks that spoken tokens correspond to the exact text shown. Other selected app languages do not yet have this new fixed-form guidance; speech is disabled for them on this path rather than silently using the wrong language.
- Form 8 asks the person to choose one purpose and hides unrelated branch guidance. A model cannot know whether a user wants relocation, correction, replacement or disability marking without asking.
- Other PDF versions and photos continue through the prior ML Kit + catalog path. The exact-version map never applies to changed PDF bytes or camera photos.

## Desktop verification

Run `python tools/build_fixed_form_reference.py`, `.venv/Scripts/python.exe tools/voice_eval/build_android_voice_assets.py`, `python tools/verify_fixed_form_reference.py`, and `python tools/voice_eval/verify_voice_guidance.py` from the repository root. The builder fails if a pinned PDF hash or searched label changes. `verify_fixed_form_reference.py` checks every label coordinate lies on its assigned page and that every Tamil guide has matching speech tokens.

Results: five PDF hashes matched; **85/85 audited user guidance groups** have positions; no out-of-page boxes; PAN instruction pages have zero input groups; all 85 Tamil guide texts matched their speech-token hashes. A separate desktop synthesis of the Form 6 residence-proof guidance produced two chunks, 15.85 seconds of finite audio, in 1.31 seconds on this desktop. These are reference-data and desktop voice results, **not Android OCR accuracy, individual-box coverage, or phone latency**.

Visual overlay inspection found the group anchors on the correct printed sections of Form 6, Form 8, PAN Form 93 and the two Malayalam pension PDFs. Many groups span several individual boxes, such as address parts, and these have not yet been split into individually highlighted steps.

## Remaining accuracy work

1. Split every multi-box group into individual field IDs and coordinates, with spoken guidance for each component. The 85-group result cannot be advertised as 100% of fields.
2. Have a Malayalam reader correct the PDF font extraction and a Tamil speaker/form expert approve the draft guidance. Confirm accepted-document and pension eligibility rules with issuing authorities.
3. For photographs or modified PDFs, evaluate an on-device Malayalam-capable OCR path and template alignment. Report per-field recall and abstain on uncertain matches. Do not claim 100% OCR for arbitrary quality.
4. Add branch questions for other conditional sections (for example representative assessee and pension bank transfer) rather than treating every branch as mandatory.
5. Measure RAM, latency, five-PDF page navigation, speech, and crashes on the target 4 GB phone. The first device measurements below cover exact blank PDFs; photographed forms still need separate evaluation.

## Vivo T3 5G phone test, 3–4 December 2026

The arm64 debug APK installed with `adb install -r` and preserved existing app data. The five **blank** test PDFs were copied to a test folder in Downloads and imported through the app's normal PDF picker. All documents stayed on the phone; the only persistent app log is a private JSON file containing form ID, counts, timings and sampled PSS, not page text or personal values.

| Supplied PDF | Viewed pages | Guided groups shown by exact-version reference |
|---|---:|---|
| Form 6 voter | 2/2 | 16 on page 1; 9 on page 2 |
| Form 8 voter | 2/2 | Depends on selected purpose; see below |
| PAN Form 93 | 5/5 | 13 on page 1; 7 on page 2; 0 on each instruction page 3–5 |
| Old-age pension, Malayalam | 2/2 | 9 on page 1; 4 on page 2 |
| Agricultural-labour pension, Malayalam | 2/2 | 6 on page 1; 7 on page 2 |

Form 8 purpose choices were exercised on the phone. Counts were **shifting 6/1**, **correction 4/5**, **replacement 4/3**, and, after a slower rerun to avoid reading a stale test log, **disability marking 4/2** (page 1/page 2). The final branch is also checked in `tools/verify_fixed_form_reference.py` for every purpose. No related-app crash appeared in these navigation runs.

One long Tamil Form 6 residence-proof utterance completed with no playback error. Its on-phone log recorded voice load **516 ms**, first audio **2,085 ms**, synthesis **4,400 ms**, total playback **20,611 ms**, and submitted audio duration **16,551 ms**. This verifies the pipeline completed; a person still needs to judge pronunciation and whether any audible segment is missing.

On the revised Form 8 disability page, the phone recorded PDF import/render/fingerprint **422.9 ms**, local reference match **42.3 ms** on page 1 and **36.4 ms** on page 2, and point-in-time PSS **232,442 KB** then **245,426 KB**. These are single-run samples, not peak-memory or latency distributions; the PDF load timing does not include the time spent in Android's document picker.

A screenshot of that run revealed a usability defect: an English field-title sentence and a large yellow badge obscured the page. The final rebuilt APK uses short Tamil field headings and a compact numeric marker; the compile and data checks passed. A new phone screenshot after that final UI patch is still pending because the phone was showing its notification shade during the last attempt.

**Accuracy interpretation:** 85/85 is the number of audited **guidance groups present for the exact PDF hashes**. It is neither a measured OCR score nor 100% of individual boxes. The exact-version path bypasses OCR for these five PDFs, and no near-100% claim has been established for photos, modified PDFs, or forms outside this set.
