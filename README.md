# SevaMithra

**SevaMithra helps people fill government application forms with visual and multilingual voice guidance without internet.**

<p align="center">
  <img src="docs/architecture-assets/android-robot.svg" alt="Android robot" height="48" />
  &nbsp;&nbsp;&nbsp;
  <img src="docs/architecture-assets/mlkit.png" alt="Google ML Kit" height="48" />
  &nbsp;&nbsp;&nbsp;
  <img src="docs/architecture-assets/gemma.svg" alt="Gemma" height="48" />
  &nbsp;&nbsp;&nbsp;
  <img src="docs/architecture-assets/litert.png" alt="LiteRT" height="48" />
</p>

<p align="center"><strong>Native Android · On-device OCR · EmbeddingGemma field matching · Reviewed guidance · Offline speech</strong></p>

Government forms can be difficult when a field is unfamiliar, the user prefers another language, or the right supporting document is unclear. SevaMithra is designed to guide the person through a form one field at a time. It highlights the printed field, explains what it asks in simple language, and speaks the guidance aloud. Its intended document workflow reads a person's supporting documents **on their phone**, proposes answers with visible source evidence, and lets the person review a filled-form preview.

> **Current state:** This repository contains a working PAN Form 49A *prototype*, not a finished identity-document product. The app currently matches 17 selected printed fields. Supporting-document extraction, filled preview, and the full security controls in the architecture are still to be implemented and validated. See the [project context](docs/PROJECT_CONTEXT.md) for exact decisions and status.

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

The guide, rather than an AI-generated answer, is the authority for field meanings and accepted-document rules. **EmbeddingGemma finds the closest known field; it does not generate guidance or decide which documents are accepted.** Wrong or uncertain values must stay blank until the user reviews them.

## Architecture

![SevaMithra layered Android architecture](docs/SEVAMITHRA_ARCHITECTURE.png)

[Open the editable SVG diagram](docs/SEVAMITHRA_ARCHITECTURE.svg) · [Read the security and product decisions](docs/PROJECT_CONTEXT.md)

The target design keeps citizen forms, document images, OCR text, extracted values, and filled previews on the phone. It uses private capture and storage, Android process isolation, encrypted retention when needed, backup exclusions, protected screens, and explicit deletion. `FLAG_SECURE` is intended across the app to block ordinary screenshots and recordings. These controls reduce exposure on an uncompromised Android device; they cannot defeat a rooted operating system, privileged capture, or an external camera. The current APK has **no Internet permission**, but the full target security design has not yet been implemented.

## Technology and implementation status

| Component | Current repository | Target product |
| --- | --- | --- |
| Android app | Native Java prototype; `arm64-v8a` APK | Secure, accessible form and document workflow for 4 GB RAM phones |
| Form intake | Android image picker and bundled blank PAN pages | Private CameraX capture, bounded image/PDF import |
| Text recognition | Bundled ML Kit **Latin** OCR; text plus bounding boxes | Validate other scripts and document types on target devices |
| Field matching | EmbeddingGemma 300M TFLite through LiteRT, with PAN-specific phrase rules | Calibrated matching against reviewed, versioned form guides |
| Guidance | Draft text in Tamil, Hindi, Malayalam, English, Kannada, and Telugu | Form-expert and native-speaker reviewed scripts |
| Speech | Android's installed offline TTS voice | Verify offline voice availability in each language and never speak extracted ID values through an external engine |
| Private documents | No identity-document retention feature yet | Encrypted app-private retention, user review, deletion, and security tests |

The prototype has been tested in flight mode with clean rendered PAN sample pages. The tested Vivo had offline English, Tamil, and Hindi TTS voices; offline Malayalam, Kannada, and Telugu voices were not available on that device. Real camera photos, the complete six-language voice experience, and peak memory on a physical 4 GB phone remain validation work. [Read the test reports](docs/testing/).

## Build and run the prototype

You need Android Studio, Android SDK 34, JDK 17, and an `arm64-v8a` Android device or emulator. The included Gradle wrapper uses Gradle 8.9. Dependencies resolve from Google's Maven repository and Maven Central during the build; the installed app itself does not request Internet access.

Model weights are **not committed**. Obtain the EmbeddingGemma 300M sequence-256 mixed-precision TFLite model and its matching SentencePiece tokenizer from the publisher under its terms, then place them at:

```text
offline-demo/src/main/assets/model.tflite
offline-demo/src/main/assets/sentencepiece.model
```

From the repository root, run:

```powershell
Set-Location .\offline-demo
.\gradlew.bat assembleDebug
adb install -r .\build\outputs\apk\debug\sevamithra-offline-demo-debug.apk
```

The debug APK is for evaluation. A signed release build, real-photo testing, and the security checks below are required before asking people to use real identity documents. Offline TTS voice data belongs to the installed Android speech engine; the app cannot bundle those Google voice packs through the TTS API.

## Privacy and release gates

- Keep personal documents and OCR output out of Git, logs, analytics, crash reports, clipboard, and shared storage.
- Complete private CameraX capture, encrypted app-specific storage, backup and transfer exclusions, app-wide screen protection, overlay defense, and explicit deletion.
- Ship a signed nondebuggable build; load only trusted app code and model files. Test hostile files, cross-app access, screenshots, recording, casting, and backup behavior.
- Have form experts review accepted-document rules and field mappings. Test unknown revisions and reject uncertain matches.
- Test repeated processing, peak RAM, camera-photo quality, and offline TTS on physical 4 GB devices.

## Repository guide

| Path | Contents |
| --- | --- |
| [`offline-demo/`](offline-demo/) | Android prototype (Java, ML Kit, LiteRT, Android TTS) |
| [`embeddinggemma-test/`](embeddinggemma-test/) | Independent matching experiment and phone runner |
| [`florence-eval/`](florence-eval/) | Earlier Florence-2 and OCR evaluation |
| [`docs/PROJECT_CONTEXT.md`](docs/PROJECT_CONTEXT.md) | Product scope, decisions, risk, security architecture |
| [`docs/SEVAMITHRA_ARCHITECTURE.svg`](docs/SEVAMITHRA_ARCHITECTURE.svg) | Editable full architecture diagram |
| [`docs/testing/`](docs/testing/) | Test results and limitations |
| [`docs/samples/`](docs/samples/) | Blank form used for testing |

Technology marks are used solely to identify components; they do not imply endorsement. [Logo sources and attribution](docs/architecture-assets/README.md).
