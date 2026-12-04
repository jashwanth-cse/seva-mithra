# SevaMithra v0.1.0 — MVP preview

SevaMithra guides a person through supported government-form fields with a yellow highlight, a simple explanation, and optional offline speech. A form photo or PDF stays on the Android device. The app does not upload forms or OCR text.

## What is in this build

- Native `arm64-v8a` Android APK with the original full-colour SevaMithra launcher icon, splash image, and in-app branding. Screen capture is enabled for the hackathon demo.
- Six-language interface, field names, draft explanations, captions, and voice token sets: English, Tamil, Hindi, Malayalam, Kannada, and Telugu.
- English voice bundled. A selected non-English voice downloads once from a pinned model revision into app-private storage, verifies SHA-256, then works offline. Written guidance remains available if a voice download fails.
- Three short onboarding cards in the selected language, shown once after language selection.
- Zoomable image/PDF viewer, side page arrows, sequential field highlighting, and text/voice controls.
- OCR-matched field catalog for selected official forms. Five exact-version blank PDFs also have pinned, page-by-page guidance; the app refuses to apply their coordinates to a changed PDF hash.

## Install and try it

Install the APK on an Android 8.0+ `arm64-v8a` phone. Choose a language. If it is not English, download its voice once while connected, or continue with written guidance. Import a blank supported form image or one of the pinned blank PDFs. Tap the arrows to move through fields and pages, and tap Listen for the current instruction.

## Scope and limits

This is an evaluation MVP for **blank test forms**. The six-language fixed-form guide text is an unreviewed draft and needs native-speaker and form-expert review before real applications. OCR-matched photos can miss fields; no 99.99% or 100% extraction claim is made. The pinned PDF path depends on the exact PDF bytes. The app does not yet read identity documents, fill forms, or provide the full planned security controls. It is an independent project, not a government service.

The APK requests Internet permission only for optional voice-pack downloads. Once a voice is installed, form analysis and speech use local models and assets. This release permits screen recording for demo capture, so avoid real sensitive documents.

## Verification

The release APK is signed and zip-aligned. The guide/token integrity checks cover 111 guide groups × six languages. Device results and caveats are in [MVP release validation](testing/MVP_RELEASE_VALIDATION_2026-12-04.md).

**Attribution:** Indic Tiny TTS acoustic models by Sulabh Katiyar (CC BY 4.0), Rasa data by AI4Bharat (CC BY 4.0), Vocos by Charactr (MIT), ONNX Runtime by Microsoft (MIT). The app includes model credits.
