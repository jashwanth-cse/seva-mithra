# SevaMithra

<p align="center"><img src="app-logo.png" alt="SevaMithra multilingual form and voice logo" width="180" /></p>

**SevaMithra helps people fill government application forms with visual and multilingual voice guidance without internet.**

[Download the v1.0.0 arm64 APK](https://github.com/jashwanth-cse/seva-mithra/releases/download/v1.0.0/SevaMithra-v1.0.0-arm64.apk) · [Release notes](docs/RELEASE_V1_0_NOTES.md) · [Phone test and limits](docs/testing/FORM6_PHONE_SMOKE_2026-12-09.md)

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

Government forms can be difficult when a field is unfamiliar, the user prefers another language, or the right supporting document is unclear. SevaMithra guides the person through a form one field at a time. It highlights the printed field, explains what it asks in simple language, and speaks the guidance aloud. Its supporting-document flow reads a selected identity document **on the phone** and asks the person to check extracted details before using them in guidance.

> **v1.0.0 scope:** The exact reviewed two-page ECI Form 6 PDF has 25 guided steps, with a local document checklist and reviewable Aadhaar, PAN and driving-licence intake. The exact reviewed ECI Form 8 PDF has purpose-specific guidance, voter-card intake, and a reviewed filled-draft path for **replacement EPIC without correction** in English and Tamil. The draft uses user-confirmed or manually entered details, places answers on the exact PDF layout, and still requires manual signature and attachments. Five pinned blank PDFs have versioned guides; OCR matching covers selected fields on other known forms. An unfamiliar English-printed form gets a limited English/Tamil local fallback for common labels, which may omit fields and cannot supply verified document rules. All six interface languages have draft guidance; voice packs beyond English require a one-time download. Expert and native-speaker review is still needed before using the text for real applications. See the [phone test](docs/testing/FORM6_PHONE_SMOKE_2026-12-09.md), [project context](docs/PROJECT_CONTEXT.md), and [source audit](docs/DOCUMENT_REQUIREMENTS_AUDIT.md).

## Product flow

```mermaid
flowchart LR
    A[Choose language] --> B[Capture or import application form]
    B --> C[On-device OCR reads field labels]
    C --> D[Match to reviewed, versioned form guide]
    D --> E[Highlight a field and explain it]
    D --> F[See required-document checklist]
    F --> G[Optionally add supporting documents]
    G --> H[Check locally extracted details]
    H --> E
    D -->|Uncertain form or field| I[Confirm, retake, or leave blank]
```

The versioned guide, rather than an AI-generated answer, is the source for field explanations. Its accepted-document wording needs official-source and expert review before real applications. **EmbeddingGemma finds the closest known field; it does not generate or translate guidance or decide which documents are accepted.** Wrong or uncertain values must stay blank until the user reviews them.

## Architecture

![SevaMithra layered Android architecture](docs/SEVAMITHRA_ARCHITECTURE.png)

[Open the editable SVG diagram](docs/SEVAMITHRA_ARCHITECTURE.svg) · [Read the security and product decisions](docs/PROJECT_CONTEXT.md)

The current flow keeps imported forms, document images, OCR text and extracted values on the phone and does not upload them. Voice models alone may be downloaded on first selection; the APK requests `INTERNET` for that purpose. Sensitive document intake and review screens set Android's secure-window flag; the form guide permits screen recording for the hackathon demo. The app does not retain confirmed documents after leaving the session. This is not a guarantee against a rooted operating system, privileged capture, or an external camera. A full security audit has not been completed.

## Technology and implementation status

| Component | Current repository | Target product |
| --- | --- | --- |
| Android app | Native Java prototype; `arm64-v8a` APK | Secure, accessible form and document workflow for 4 GB RAM phones |
| Brand | Original full-colour logo on the launcher, system splash and in-app screens; adaptive icon has no monochrome variant | Check appearance across OEM launchers and display densities |
| Form intake | Android picker accepts a complete PDF or image; PDF pages render in the zoomable viewer | More phone and layout tests for changed form revisions |
| Text recognition | Bundled ML Kit **Latin** OCR; text plus bounding boxes | Validate other scripts and document types on target devices |
| Field matching | ML Kit + EmbeddingGemma for cataloged forms; exact SHA-256 reference positions for the five pinned blank test PDFs | Version and geometry checks for photographed forms and changed PDFs |
| Guidance | Draft six-language text for 26 OCR catalog fields and 85 groups in five pinned PDFs; Form 6 has 25 exact-version steps | Native-speaker and form-expert review of each language and document rule |
| Unknown forms | Runtime label classification and conditional English/Tamil guidance for common fields on English-printed forms; local OCR boxes supply highlights | Measure held-out form recall and add an independently validated Tamil OCR path |
| Speech | Indic Tiny TTS ONNX with English and a shared vocoder bundled; the other five voices download once when selected | Review pronunciation and timing on 4 GB phones; never speak extracted ID values |
| Private documents | On-device capture/import and editable review for Aadhaar, PAN, driving licence and voter ID; session-only confirmed values | Broader formats and a complete security audit |

The initial voice integration was tested on a Vivo T3 5G with all six language packs installed in app-private storage. The [voice integration report](docs/testing/VOICE_INTEGRATION_REPORT.md), [six-language report](docs/testing/SIX_LANGUAGE_E2E_2026-12-04.md), and [v1 phone smoke test](docs/testing/FORM6_PHONE_SMOKE_2026-12-09.md) state measurements and limits. App text needs native-speaker and form-expert review. The user's actual DigiLocker document, 4 GB RAM performance and full privacy release tests remain unverified.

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
- Complete a security audit of camera capture, backup and transfer exclusions, overlay defense, screenshot and recording behavior, and deletion. The form-guide screen permits capture for the demo; sensitive document screens request secure-window protection.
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
