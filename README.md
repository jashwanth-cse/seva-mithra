# SevaMithra

SevaMithra helps people fill government application forms with visual and multilingual voice guidance, even without internet.

This repository contains the Android prototype, a field-matching experiment, a Florence-2 evaluation, and project documentation. The current app demonstrates a **PAN Form 49A** flow: local ML Kit OCR reads a form image, on-device EmbeddingGemma matches selected printed labels to a bundled guide, the app highlights one field, and Android's installed offline text-to-speech voice reads its guidance. Form images and OCR text stay on the phone; the app does not request internet permission.

**Planned product expansion:** A reviewed local guide will identify supporting documents required for a supported form. Users will be able to add their own documents for on-device value extraction, review proposed answers, and view a filled-form preview. This is the [current product direction](docs/PROJECT_CONTEXT.md); document extraction and filling are not implemented yet. The earlier cloud catalog of dummy supporting-document images has been dropped from the core flow.

> **Prototype status:** The app recognizes 17 selected PAN Form 49A fields. The six-language guidance is draft text and needs native-speaker and form-expert review. It has not been validated on a 4 GB phone or on varied camera photos. See [test reports](docs/testing/) for measured results and limitations.

## Repository layout

| Path | Purpose |
| --- | --- |
| [`offline-demo/`](offline-demo/) | Standalone Android app (Java, ML Kit, LiteRT, Android TTS) |
| [`embeddinggemma-test/`](embeddinggemma-test/) | Independent EmbeddingGemma benchmark scripts and Android runner |
| [`florence-eval/`](florence-eval/) | Earlier Florence-2 desktop evaluation and ML Kit benchmark app |
| [`docs/PROJECT_CONTEXT.md`](docs/PROJECT_CONTEXT.md) | Product context and decisions |
| [`docs/testing/`](docs/testing/) | Phone and model evaluation reports |
| [`docs/samples/`](docs/samples/) | Blank test form |

## Build the Android prototype

Requirements: Android Studio with Android SDK 34 and JDK 17. The included Gradle wrapper uses Gradle 8.9. Build dependencies are resolved from Google's Maven repository and Maven Central.

The model weights are **not stored in Git**. Obtain the EmbeddingGemma 300M sequence-256 mixed-precision TFLite model and its matching SentencePiece tokenizer from the model publisher under its terms. Place them at:

```text
offline-demo/src/main/assets/model.tflite
offline-demo/src/main/assets/sentencepiece.model
```

Then build and install:

```powershell
Set-Location .\offline-demo
.\gradlew.bat assembleDebug
adb install -r .\build\outputs\apk\debug\sevamithra-offline-demo-debug.apk
```

The app is currently packaged for **arm64-v8a** only. The debug APK is a test artifact; release signing and further validation are required before public distribution. Android Google TTS voice data is supplied by the device's installed TTS engine. Install the desired offline voice data on the phone before testing speech. On the tested Vivo, offline English, Tamil, and Hindi voices were present; Malayalam, Kannada, and Telugu were not.

## Privacy and evaluation

Do not add real identity documents or personal form data to this repository. Generated APKs, model downloads, emulator files, device screenshots, OCR logs, local signing keys, and caches are ignored. The app's local diagnostics save aggregate timings and field IDs, not OCR text.

The [project context](docs/PROJECT_CONTEXT.md) describes the intended product. The [latest interface and stability report](docs/testing/LOCALIZATION_AND_STABILITY_REPORT.md) describes what was actually tested. Some older reports are historical and may describe earlier prototype behavior.

## Next release gates

1. Review every field explanation and translation with native speakers and form experts.
2. Evaluate real camera photos, form revisions, unknown forms, and no-match behavior.
3. Measure peak memory and repeated-run stability on a physical 4 GB Android phone.
4. Verify offline speech for every supported language on target devices.
5. Replace the prototype field filter with a versioned, reviewed form guide and calibrate match rejection.
