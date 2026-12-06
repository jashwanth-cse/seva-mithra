# Dynamic offline guidance MVP: scripted verification

Date: 2026-12-06. No direct mobile test was performed, as requested.

## What changed

- Existing exact PDF and reviewed-catalog guidance remains the first route.
- When an English-printed form is not in the catalog, bundled Latin ML Kit OCR supplies text and coordinates. A local classifier recognizes 13 common field types, ignores office-only and ambiguous text, and the app highlights the original printed label.
- English and Tamil instructions are assembled at runtime from field type plus observed optional/conditional wording. This is constrained composition, not open-ended AI generation or translation of every label. The original OCR label remains available in the UI.
- The existing offline voice engine now accepts runtime text via pinned English/Tamil character vocabularies. Reviewed known-form token sequences remain unchanged. English voice is bundled; Tamil requires its one-time model download before offline use.
- Unknown-form guidance does not list accepted proof documents or make eligibility decisions.

## Scripted results

| Check | Result |
| --- | --- |
| Pure Java classifier and guidance tests | PASS: all 13 supported field types, English/Tamil wording, optional and conditional cues, ordering, deduplication, office text and Indic-script abstention |
| Captured Form 6 OCR fixture, bypassing catalog | PASS: 90 OCR lines; 15 typed candidates across 8 distinct types. This is a smoke test, not recall/precision against full field ground truth. |
| Runtime voice text vocabulary and normalizer | PASS: 13 guide types in English and Tamil; all base text characters supported and stable through pinned normalization |
| Desktop offline speech inference | PASS: English and Tamil optional-email instructions produced finite, non-silent PCM. English load 497 ms, synthesis 5030 ms, audio 12.01 s; Tamil load 1225 ms, synthesis 5315 ms, audio 12.23 s. Desktop timings do not predict phone timings. |
| Existing fixed-form reference | PASS: 5 hashes, 85 groups, all six speech-text variants |
| Existing voice guidance | PASS: 111 groups, six languages |
| Android builds | PASS: `assembleDebug assembleRelease --offline` |
| Release APK signature | PASS: Android APK Signature Scheme v2 verification; signer `CN=SevaMithra MVP` |

Voice timing details: [desktop inference JSON](dynamic_voice_desktop_2026-12-06.json). The release APK is 317,014,003 bytes (302.33 MiB), arm64-v8a only, with the English voice bundled. This implementation did not meet a smaller APK size target; model assets dominate the package.

## Limits and required next validation

- Only English-printed forms are eligible for the fallback because bundled OCR is Latin. Tamil is a guidance language, not a promise to read Tamil-printed forms.
- The classifier recognizes 13 broad types. Novel or ambiguous field wording is intentionally skipped. It does not infer every question, table, rule, or supporting-document requirement on an unknown form.
- Candidate count is not field recall. No 99.99% or 100% accuracy claim is supported by these tests.
- No device UI, TTS playback, memory, latency, or thermal result was measured this iteration. Before public claims, run a blinded set of unfamiliar forms on a 4 GB phone and have a human verify every instruction, omission, and highlight.
- The voice output was checked numerically, not listened to by a reviewer. The release APK signature verified, but package contents and user experience still need device review before distribution.

## Reproduce

From the repository root:

```powershell
python tools/tests/run_dynamic_guide_tests.py
python tools/tests/score_dynamic_fixture.py
.venv\Scripts\python.exe tools/tests/check_dynamic_voice_text.py
.venv\Scripts\python.exe tools/tests/verify_dynamic_voice_inference.py
.venv\Scripts\python.exe tools/verify_fixed_form_reference.py
.venv\Scripts\python.exe tools/voice_eval/verify_voice_guidance.py
.\gradlew.bat assembleDebug assembleRelease --offline
```
