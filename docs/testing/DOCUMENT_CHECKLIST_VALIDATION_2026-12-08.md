# Document checklist validation — 8 December 2026

## Built and checked

- `document_requirements.json` contains local rules for the **exact pinned** ECI Form 6 and Form 8 PDFs only. Form 8 evaluates one of four selected purposes. An Aadhaar card is an alternative where listed, not a universal requirement.
- The app opens a checklist after recognizing these PDFs, offers manual field guidance, and shows an explicit accuracy-gate message for assisted filling. The five other local forms show an unverified-list message rather than invented requirements.
- Checklist headings, options, purpose choices, and action text have drafts in English, Tamil, Hindi, Malayalam, Kannada, and Telugu. Native-speaker review is still required. A local voice playback action reads each public checklist group where its voice pack is installed.
- `python tools/test_document_requirements.py`: **PASS**, including six-locale completeness, alternative-document groups, Form 8 branch selection, source URL, and SHA-256 checks against the two pinned PDFs.
- `offline-demo/gradlew.bat assembleDebug --offline`: **PASS**. Current debug APK size: **320,634,190 bytes**. This is a build size, not an installed storage measurement or a before/after performance comparison.
- No Android device or emulator was attached for this validation. Screen rendering, TalkBack, voice playback, latency, and peak RAM are **not measured** here.

## Not built or release gated

- Private in-app camera, supporting-document import/OCR, document classification, editable extracted-value review, confirmed-value session store, and source provenance.
- Human-reviewed field-to-document matrix and answer coordinates for every individual field across all seven PDFs.
- Filled-form preview, original-preserving PDF overlays, secure export, and end-to-end visual alignment checks.
- Official-source verification of all applicant conditions for PAN Form 93, the two Kerala pension forms, passport, and learner's licence; the ECI checklist is restricted to exact pinned source versions.
- Security tests for real identity documents, 4 GB device memory tests, flight-mode end-to-end tests, and six-language native-speaker review.

The assisted-filling action remains visibly gated because allowing it to fill or export without these checks would silently create incorrect application data. This build must not be described as a complete autofill MVP.
