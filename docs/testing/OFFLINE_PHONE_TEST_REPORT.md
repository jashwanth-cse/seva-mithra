# SevaMithra offline phone integration test — 28 November 2026

## Verdict

**Working prototype for a clean PAN Form 49A image with English draft guidance. Not yet a full product.** The installable APK contains bundled ML Kit Latin OCR, EmbeddingGemma LiteRT weights, a SentencePiece tokenizer, a draft English guide, and two clean PAN sample-page images. It accepts a local image through Android's file picker. On a connected Vivo V2334 with flight mode on, the app performed OCR, tokenization, field matching, one-label-at-a-time highlighting, guidance retrieval, and offline English Android TTS locally.

This APK does not contain Verba-TTS-Indic-Zero, Tamil/Hindi/Malayalam guidance, real camera capture, document-template guidance, accepted-document lists, or a production-ready confidence/rejection policy. A clean image selected from Downloads was used for the import test; blurry/tilted camera photos were not tested here. The device reports ~7.25 GiB physical memory, so it is not a 4 GB RAM validation.

## Network and packaging

- Android setting `airplane_mode_on` returned `1` throughout the final runs.
- The final installed package's `dumpsys package` output contained no `android.permission.INTERNET`. An earlier build inherited that permission from a dependency; it was removed in the final APK before these runs.
- Final debug APK: `build/outputs/apk/debug/sevamithra-offline-demo-debug.apk`, 260,002,377 bytes. The model and tokenizer are bundled in it; no model download is required after installation.
- Test inputs and outputs stayed on the phone except for ADB copies of diagnostics and screenshots to this local project folder. No cloud service was called by the app.

## Results from the final app

| Test | Measured result | Outcome |
| --- | --- | --- |
| Bundled PAN page 1 | OCR 90 lines in 781 ms; 8 field-label steps; model init 298 ms; sum of 8 query inference times ~4.36 s; median query ~556 ms; sampled app PSS ~666 MiB | Pass with one safety override |
| Bundled PAN page 2 | OCR 85 lines in 917 ms; 9 field-label steps; model init 399 ms; sum of 9 query inference times ~5.09 s; median query ~581 ms; sampled app PSS ~663 MiB | Pass for selected labels |
| Local image picked from Downloads, same PAN page 2 | OCR 85 lines in 1,366 ms; 9 field-label steps; model init 313 ms; sampled app PSS ~624 MiB | Pass: user-facing local import works offline |
| Highlight and guidance | A screenshot shows the printed label highlighted on the image and matching draft text displayed below; Next Field changes the highlighted line | Pass for selected labels |
| Offline English speech | System Android offline English voice generated a mono WAV at 24 kHz, duration 13.18 seconds | Pass for one English guidance step; this is **Google Android TTS, not Verba** |

The PSS figures are sampled after matching, not guaranteed peak usage. The full process includes UI, images, OCR, tokenizer, and EmbeddingGemma. The app runs the 17 guide-description embeddings locally each time; shipping reviewed precomputed guide embeddings would reduce initial work. The current model query latency exceeds the earlier 300 ms target.

### Safety finding

The first integrated page 1 run mapped the `Mother's Name` label to `father_name`. The final app applies a deterministic, form-specific alias check for these two parent-name labels; the final log records `modelTop=father_name`, `field=mother_name`, `aliasOverride=true`. Thus the final 17 displayed field IDs are correct on these selected clean test labels, but **EmbeddingGemma alone was 16/17** in the initial integrated run. The result is not a calibrated accuracy estimate for real photos. Generic OCR lines were also wrongly mapped in the first broad scan; the final test limits candidate lines to known PAN field-label phrases.

## What was not established

- The app has a **Choose photo** action, but no in-app camera capture. The imported file was a clean rendered image of the form, not a camera photograph.
- This is one known two-page PAN form and a draft, unreviewed English guide. Other form versions and official accepted-document rules are not included.
- No offline Tamil, Hindi, or Malayalam speech or translation was tested. TTS speaks existing text; it does not translate it.
- Verba's publisher describes 12 languages, but no verified offline Android weights/runtime/license were available in the project. Verba did not run in this test.
- No 4 GB phone or long thermal test was performed.
- A similarity score by itself is not a trustworthy confidence value. An unknown field must not be assigned a guide entry without calibrated rejection and user confirmation.

## Artifacts

- `phone-run-page1-final.json` and `phone-run-page2-filtered.json`: OCR/match timing, selected field IDs, scores, and sampled memory.
- `phone-run-imported-photo.json`: same flow through Android's file picker.
- `phone-page1-final.png`, `phone-page2-filtered.png`, `phone-imported-photo.png`, `phone-final-screen.png`: screenshots captured on the device.
- `guidance-english.wav`: actual offline English audio generated on the phone by Android TTS.
- `phone-logcat-final.txt`, `phone-logcat-imported-photo.txt`: app-specific Android logs. They are diagnostic files; do not publish them without inspection.
- `src/main/java/org/sevamithra/offlinedemo/MainActivity.java`: standalone prototype source; `src/main/assets/guide.json`: draft guide.

## Reproduce on this connected device

1. Install the APK from `build/outputs/apk/debug/` with `adb install -r` while the development computer is connected. A normal user could install the APK without needing network access; ADB is only our test transport.
2. Enable flight mode and open **SevaMithra Offline Test**.
3. Tap PAN page 1, PAN page 2, or Choose photo and select a local image.
4. Wait for OCR and matching, then tap **Next field** to move the highlight and **Speak English** to hear the selected draft guidance.

The Android build used Gradle 8.9, Android Gradle Plugin 8.5.0, bundled ML Kit `text-recognition:16.0.1`, LiteRT `1.4.2`, and a Java SentencePiece implementation. This is a test app, not the eventual Kotlin/Compose product codebase.
