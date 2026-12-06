# Dynamic offline guidance: English and Tamil MVP

## Scope and boundaries

- Preserve exact-hash PDF references and reviewed catalog matches as higher-priority paths.
- For an unknown English-printed form, use bundled Latin ML Kit OCR to locate likely printed field labels on every image/PDF page. Compose English or Tamil guidance at runtime from the field type and observable cues such as `optional` or `if applicable`.
- Do not claim to understand arbitrary fields, prescribe accepted documents, fill a form, translate arbitrary OCR text, or read Tamil-printed forms. An uncertain label gets no guessed instructions. The printed OCR label is retained for the user's own review.
- Both guidance and speech work offline after the selected voice is installed. English voice is bundled; Tamil voice is a one-time private download under the existing design.

## Implementation gates

1. Baseline and regression: pin examples and check the existing reference/catalog paths remain first.
2. Pure Java field classifier: accept OCR text/coordinates, reject headings, office-use text, personal values and ambiguous labels; output typed field candidates and confidence.
3. Guidance composer: produce short conditional English/Tamil instructions from observed cues. Keep document lists and legal eligibility out of generic guidance.
4. Android adapter: call classifier only after the known-form path fails; preserve page navigation and highlight original OCR coordinates.
5. Runtime voice: use the pinned character vocabularies to tokenize composed guidance. Verify model-supported characters; keep existing precomputed tokens for known fields.
6. Scripted evaluation: unit fixtures for English/Tamil composition, unknown fields, optionality, office-only exclusion, PDFs, and known-form non-regression. Build both APK variants, verify release signing and APK contents. No phone interaction in this iteration.

## Release criteria

- No known-form regression in static and build tests.
- No invented accepted-document or eligibility lists in the unknown-form path.
- No personal OCR text in app logs. Field candidates remain in memory and are discarded when a new form is opened.
- Script tests cover high-confidence and abstention cases; supported guidance is readable and offline speech tokenization succeeds.
- Remaining limits, including absence of Tamil OCR and unmeasured real-device field recall, are documented before release.
