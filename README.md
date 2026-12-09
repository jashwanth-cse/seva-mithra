# SevaMithra

<p align="center"><img src="app-logo.png" alt="SevaMithra multilingual form and voice logo" width="180" /></p>

**SevaMithra helps people fill government application forms with visual and multilingual voice guidance without internet.**

[Download the v0.1.0 arm64 APK](https://github.com/jashwanth-cse/seva-mithra/releases/download/v0.1.0/SevaMithra-v0.1.0-arm64.apk) · [Release notes](docs/RELEASE_V0_1_NOTES.md) · [Measured validation and limits](docs/testing/MVP_RELEASE_VALIDATION_2026-12-04.md)

<p align="center">
  <img src="docs/architecture-assets/android-robot.svg" alt="Android robot" height="48" />
  &nbsp;&nbsp;&nbsp;
  <img src="docs/architecture-assets/mlkit.png" alt="Google ML Kit" height="48" />
  &nbsp;&nbsp;&nbsp;
  <img src="docs/architecture-assets/gemma.svg" alt="Gemma" height="48" />
  &nbsp;&nbsp;&nbsp;
  <img src="docs/architecture-assets/litert.png" alt="LiteRT" height="48" />
</p>

<p align="center"><strong>Native Android · On-device OCR · EmbeddingGemma field matching · Versioned guidance · Offline speech</strong></p>

Government forms can be difficult when a field is unfamiliar, the user prefers another language, or the right supporting document is unclear. SevaMithra is designed to guide the person through a form one field at a time. It highlights the printed field, explains what it asks in simple language, and speaks the guidance aloud. Its intended document workflow reads a person's supporting documents **on their phone**, proposes answers with visible source evidence, and lets the person review a filled-form preview.

> **Current state:** This repository contains a testable Android form-guidance MVP, not a finished identity-document product. It has an OCR-matched catalog for selected fields on ECI Form 6, ECI Form 8, and UIDAI Form 1, plus exact-version guides for five pinned blank PDFs. A local document checklist now precedes manual guidance for verified ECI Form 6 and purpose-specific Form 8. An early assisted path can capture or select Aadhaar/PAN images, propose a number with on-device OCR, and let the user correct and confirm it in memory; this path has **not** been tested on a phone. Automatic form filling is still gated. A v0.2.0 fallback detects common fields on unfamiliar **English-printed** forms and composes general English or Tamil guidance locally. Existing guide text and new checklist translations need expert/native-speaker review. The legacy PAN Form 49A remains unsupported. Wider supporting-document extraction, filled preview, Tamil-printed form OCR, and full security controls still need implementation. See the [project context](docs/PROJECT_CONTEXT.md), [feature plan](docs/DOCUMENT_ASSISTED_MVP_PLAN.md), [source audit](docs/DOCUMENT_REQUIREMENTS_AUDIT.md), and [intake validation](docs/testing/DOCUMENT_INTAKE_VALIDATION_2026-12-08.md) for decisions and status.

## Product flow

```mermaid
flowchart LR
    A[Choose language] --> B[Capture or import application form]
    B --> C[On-device OCR reads field labels]
    C --> D[Match to reviewed, versioned form guide]
    D --> E[Highlight a field and explain it]
    E --> F[Add relevant supporting documents]
    F --> G[Read candidate values locally]
    G --> H[User checks sources and filled preview]
    D -->|Uncertain form or field| I[Confirm, retake, or leave blank]
```

The versioned guide, rather than an AI-generated answer, is the source for field explanations. Its accepted-document wording needs official-source and expert review before real applications. **EmbeddingGemma finds the closest known field; it does not generate or translate guidance or decide which documents are accepted.** Wrong or uncertain values must stay blank until the user reviews them.

## Architecture

![SevaMithra layered Android architecture](docs/SEVAMITHRA_ARCHITECTURE.png)

[Open the editable SVG diagram](docs/SEVAMITHRA_ARCHITECTURE.svg) · [Read the security and product decisions](docs/PROJECT_CONTEXT.md)

The target design keeps citizen forms, document images, OCR text, extracted values, and filled previews on the phone. Voice models alone may be downloaded on first selection; the app never uploads a document or OCR result. The current APK requests `INTERNET` for these optional model downloads. Demo capture is enabled so screenshots and video can be recorded; restore screen protection before handling real identity documents. These controls reduce exposure on an uncompromised Android device; they cannot defeat a rooted operating system, privileged capture, or an external camera. The full security design has not yet been implemented.

## Technology and implementation status

| Component | Current repository | Target product |
| --- | --- | --- |
| Android app | Native Java prototype; `arm64-v8a` APK | Secure, accessible form and document workflow for 4 GB RAM phones |
| Brand | Original full-colour logo on the launcher, system splash and in-app screens; adaptive icon has no monochrome variant | Check appearance across OEM launchers and display densities |
| Form intake | Android picker accepts a complete PDF or image; PDF pages render in the zoomable viewer | Private CameraX capture and bounded import |
| Text recognition | Bundled ML Kit **Latin** OCR; text plus bounding boxes | Validate other scripts and document types on target devices |
| Field matching | ML Kit + EmbeddingGemma for cataloged forms; exact SHA-256 reference positions for the five pinned blank test PDFs | Version and geometry checks for photographed forms and changed PDFs |
| Guidance | Draft six-language text for 26 OCR catalog fields and 85 groups in five pinned PDFs; text and speech tokens checked for consistency | Native-speaker and form-expert review of each language and document rule |
| Unknown forms | Runtime label classification and conditional English/Tamil guidance for common fields on English-printed forms; local OCR boxes supply highlights | Measure held-out form recall and add an independently validated Tamil OCR path |
| Speech | Indic Tiny TTS ONNX with English and a shared vocoder bundled; the other five voices download once when selected | Review pronunciation and timing on 4 GB phones; never speak extracted ID values |
| Private documents | No identity-document retention feature yet | Encrypted app-private retention, user review, deletion, and security tests |

The initial voice integration was tested on a Vivo T3 5G with all six language packs installed in app-private storage. The first-audio and storage measurements are in the [voice integration report](docs/testing/VOICE_INTEGRATION_REPORT.md). The [six-language end-to-end report](docs/testing/SIX_LANGUAGE_E2E_2026-12-04.md), [five-form audit](docs/testing/FIVE_FORM_FIELD_AUDIT_2026-12-03.md), and [PDF implementation report](docs/testing/FIVE_FORM_DEVICE_IMPLEMENTATION_2026-12-03.md) state measured results and limits. App text needs native-speaker and form-expert review. Real camera photos and full privacy release tests remain validation work.

The [dynamic offline MVP plan](docs/DYNAMIC_OFFLINE_MVP_PLAN.md) and [scripted validation](docs/testing/DYNAMIC_OFFLINE_MVP_REPORT_2026-12-06.md) describe the unfamiliar-form fallback. It classifies only common labels and deliberately withholds unverified document lists. EmbeddingGemma remains a matcher for cataloged forms; unknown-form guidance is composed from detected field types and printed optional/conditional cues. English and Tamil speech for this path use the installed on-device voices with runtime character tokenization.

## Build and run the prototype

You need Android Studio, Android SDK 34, JDK 17, Python 3, and an `arm64-v8a` Android device or emulator. The included Gradle wrapper uses Gradle 8.9. Dependencies resolve from Google's Maven repository and Maven Central during the build. The installed app uses network access only to download optional voice models chosen by the user; forms and OCR text remain local.

Model weights are **not committed**. Obtain the EmbeddingGemma 300M sequence-256 mixed-precision TFLite model and its matching SentencePiece tokenizer from the publisher under its terms, then place them at:

```text
offline-demo/src/main/assets/model.tflite
offline-demo/src/main/assets/sentencepiece.model
```

From the repository root, run:

```powershell
python .\tools\voice_eval\fetch_bundled_voice_assets.py
Set-Location .\offline-demo
.\gradlew.bat assembleDebug
adb install -r .\build\outputs\apk\debug\sevamithra-offline-demo-debug.apk
```

The voice-fetch script verifies pinned SHA-256 hashes; model weights are gitignored. The five optional voice packs download from pinned Hugging Face revisions when selected, are verified, and are stored in app-private files. After installation, those packs work offline. The MVP APK is for evaluation with blank forms. Real-photo testing, expert review, and the security checks below are required before asking people to use real identity documents.

**Voice attribution:** Indic Tiny TTS acoustic models by Sulabh Katiyar are [CC BY 4.0](https://huggingface.co/sulabhkatiyar/indic-tiny-tts-tamil/blob/main/LICENSE.md); Rasa training data is by AI4Bharat (CC BY 4.0); the shared Vocos vocoder by Charactr is MIT licensed. ONNX Runtime is MIT licensed. The app also displays these credits.

## Privacy and release gates

- Keep personal documents and OCR output out of Git, logs, analytics, crash reports, clipboard, and shared storage.
- Complete private CameraX capture, encrypted app-specific storage, backup and transfer exclusions, app-wide screen protection for sensitive release builds, overlay defense, and explicit deletion. The current demo build intentionally permits capture.
- Ship a signed nondebuggable build; load only trusted app code and model files. Test hostile files, cross-app access, screenshots, recording, casting, and backup behavior.
- Have form experts review accepted-document rules and field mappings. Test unknown revisions and reject uncertain matches.
- Test repeated processing, peak RAM, camera-photo quality, and offline TTS on physical 4 GB devices.

## Repository guide

| Path | Contents |
| --- | --- |
| [`offline-demo/`](offline-demo/) | Android prototype (Java, ML Kit, LiteRT, Indic Tiny TTS ONNX) |
| [`embeddinggemma-test/`](embeddinggemma-test/) | Independent matching experiment and phone runner |
| [`florence-eval/`](florence-eval/) | Earlier Florence-2 and OCR evaluation |
| [`docs/PROJECT_CONTEXT.md`](docs/PROJECT_CONTEXT.md) | Product scope, decisions, risk, security architecture |
| [`docs/SEVAMITHRA_ARCHITECTURE.svg`](docs/SEVAMITHRA_ARCHITECTURE.svg) | Editable full architecture diagram |
| [`docs/testing/`](docs/testing/) | Test results and limitations |
| [`docs/samples/`](docs/samples/) | Blank form used for testing |

Technology marks are used solely to identify components; they do not imply endorsement. [Logo sources and attribution](docs/architecture-assets/README.md).
