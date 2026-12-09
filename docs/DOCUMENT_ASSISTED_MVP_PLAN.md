# Document-assisted filling: implementation plan

Status: in progress, 9 December 2026. Scope is the seven PDFs currently in `sample_docs/` and `test forms/`; the request's count of six does not match the workspace.

Implementation update: Phase B's ECI checklist is integrated. A limited Phase C–E path for Aadhaar/PAN image capture, conservative number extraction, and editable review is compiled and rule-tested, but has **not** been exercised on a phone. It does not satisfy the full document catalog or any autofill gate.

## Existing app integration

The Android app is `offline-demo/`, a single Activity with local ML Kit OCR, an exact-PDF SHA-256 reference for five PDFs, a small OCR form catalog, field highlighting, PDF page rendering, and offline voice. The five fixed references locate **printed labels**, not the empty answer regions. All seven test PDFs have zero AcroForm widgets. A limited supporting-document OCR and editable review flow exists for Aadhaar and PAN. Confirmed values can be matched to a few reviewed Form 6/Form 8 field IDs, with cross-document conflicts flagged. PDF filling, a persistent session vault, and phone validation of this flow do not exist yet. The current build allows screenshots for demonstrations. Sensitive document screens require a separate secure policy.

## Dependencies and phases

1. **A — Verify rules and coordinates.** Compare every bundled revision with its issuing authority. Publish a field matrix with explicit statuses: submission requirement, useful extraction source, alternative group, conditional rule, input destination, and human review. Block unsupported revisions and unverified requirements. The ECI Form 6 and Form 8 source checks are recorded in `DOCUMENT_REQUIREMENTS_AUDIT.md`. The remaining forms need form-expert review before assisted filling.
2. **B — Requirement engine and checklist.** Parse versioned local packages. Evaluate conditional and alternative groups without demanding redundant documents. Render six-language checklist and manual/assisted choice. Manual guidance must remain usable without supporting-document capture.
3. **C — Document catalog and visual capture.** Add synthetic vector examples and localized instructions. Capture with a private in-app camera or import through SAF. Handle front/back and multiple layouts.
4. **D — Extraction.** Bound image decode, classify type, run local OCR, find label-value pairs using layout and formats, and mark ambiguous output. Never infer an identity number from a checksum or guess. Benchmark on held-out synthetic layouts.
5. **E — Review and session.** Editable values with source image/box, masked identifiers, explicit confirmation, conflict handling, and secure in-memory session. Remove sources and all derived values together. Enforce secure flags while sensitive data is visible.
6. **F — Mapping.** Map only confirmed semantic values to verified application fields. Keep source provenance and conditions. Leave declarations, signatures, eligibility, and uncertain fields blank.
7. **G — PDF output.** For these seven non-fillable PDFs, create reviewed answer-coordinate maps per exact SHA-256, overlay into the original PDF object structure without rasterizing it, inspect each output page, and export only via user action. A label box is never an answer box. Block export if any placement is unreviewed or mandatory input is unresolved.
8. **H — Gate.** Regression tests across all supported revisions, all six UI/voice languages, low memory, flight mode, interrupted processing, removal/cleanup, and visual PDF comparisons. Measure memory, installed size, latency, field extraction, mapping, and PDF alignment on a 4 GB Android device.

## Release blockers

- Official rules for the supplied PAN Form 93, two Kerala pension forms, passport form, and learner's-licence form need revision-specific sign-off; generic online requirements are not enough for every condition.
- Three synthetic Form 6 placements were visually probed on the exact supplied PDF, but no complete reviewed answer-coordinate map or Android PDF writer exists. Rasterizing the source PDF would violate the original-layout requirement.
- OCR accuracy for real supporting-document photos and secure in-app camera capture are untested.
- The target Vivo phone previously reported about 7.25 GiB physical RAM, so it cannot establish behavior on a 4 GB device.
- Current demonstration screenshot setting must be disabled on screens with real identity or bank information.

These are gates, not reasons to invent requirements or emit an apparently completed application.
