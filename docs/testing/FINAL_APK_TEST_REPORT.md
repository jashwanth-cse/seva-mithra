# SevaMithra offline Android APK test — 28 November 2026

> Historical test report for the preceding APK. The current APK and its verification are documented in `LOCALIZATION_AND_STABILITY_REPORT.md`.

## Deliverable

- APK: `build/outputs/apk/debug/sevamithra-offline-demo-debug.apk`
- Size: 214,491,403 bytes (about 204.6 MiB), down from the earlier 260,002,377-byte prototype.
- SHA-256: `03FA5D5CB53FCFB26F8CBE1777A94F8C0D385252A7ABB55B5CBA8F1962AFC97A`
- Android package: `org.sevamithra.offlinedemo`; debug signed; arm64-v8a only.
- The merged manifest has no `INTERNET` or `ACCESS_NETWORK_STATE` permission. Device flight-mode setting was `1` during the run.

## What was implemented

1. Language selection: English, Tamil, Hindi, Malayalam, Kannada, Telugu.
2. Choose a local image with Android's file picker, or use either bundled blank PAN Form 49A sample page.
3. Bundled ML Kit Latin OCR reads the image on device and returns text plus bounding boxes.
4. EmbeddingGemma runs on device via LiteRT to match selected OCR lines to 17 guide field IDs. A form-specific alias rule corrects its Mother's Name error.
5. The current label is highlighted on the whole form; users can pinch and drag the image. The guidance pane scrolls separately. Next Field advances one field at a time.
6. Conversational draft guidance for each of the 17 fields is bundled in all six languages. It is retrieved by field ID. It has not been reviewed by native speakers or an authority on form instructions.
7. Android Google Text-to-Speech is used only if an installed voice reports that it does not require a network connection and its data is installed. The app reports a missing voice instead of selecting a network voice.

## The EmbeddingGemma question

EmbeddingGemma produces numerical embeddings for semantic matching. It cannot be initialized with a persona prompt and generate spoken explanations; the prompt would still produce a vector. Its role here is to select a field ID. The selected ID retrieves the bundled conversational guidance. There is no generative LLM in the app. The guidance is draft text, not an output authored by EmbeddingGemma.

## Connected phone results

Target: Vivo V2334, Android 16, about 7.25 GiB physical RAM. This does **not** validate performance on the intended 4 GB class.

| Check | Result |
|---|---|
| Install and launch in flight mode | Pass |
| Six-language selection screen | Pass, visual/UI inspection |
| Bundled PAN page 1 OCR | Pass; 90 OCR lines, 766 ms in final run |
| Model matches on page 1 | 7 of 8 model top-1 correct; Mother's Name was predicted as Father's Name |
| Final selected fields after alias rule | 8 of 8 intended candidates on page 1 |
| Highlight on full-page preview | Pass, screenshot inspected; pinch/drag gesture implemented but not manually exercised |
| Tamil conversational guidance | Pass, visible on screen for first field |
| Tamil Google TTS | Pass; `ta-in-x-tac-local` selected and a 723,980-byte WAV synthesized locally |
| Malayalam, Kannada, Telugu speech | Fail on this phone: no installed offline Google voices found |
| Hindi/English offline voices | Installed according to Android TTS voice inventory; current final build did not resynthesize them |
| Local photo picker | Passed in preceding prototype test with a clean rendered page in Downloads, not a camera photograph |

In the preceding integrated run, page 2 returned 9 candidates and all 9 model top-1 matches were correct. The preceding page 1 run had 8 candidates with the same Mother's Name error. These are clean rendered form images, so they do not establish real-camera or low-quality-photo accuracy. The app's current candidate filter is tailored to 17 PAN Form 49A labels; it is not a general arbitrary-form product. There is no calibrated confidence threshold or no-match outcome yet.

Final page 1 run metrics are in `final-phone-run.json`; screenshot in `final-tamil-highlight.png`; voice inventory in `final-offline-voices.json`; recent phone logs in `final-logcat.txt`. The sampled process PSS in this class of run is about 660–680 MiB. This is an instantaneous sample, not measured peak RAM.

## Voice-pack constraint

Google TTS voice data belongs to the installed Android TTS engine. The Android TTS API does not provide a way to package Google's voice data as app assets. This APK uses installed offline engine voices. On this phone, English, Tamil, and Hindi offline voices were available; Malayalam, Kannada, and Telugu were absent. A teammate testing those three languages must install the corresponding offline Google TTS voice data in Android settings beforehand. That installation may require internet once. Afterward, the app itself needs no internet permission. The six-language *text* guidance is bundled and available offline.

## Remaining blockers before a full product claim

- Test camera photographs, blur, tilt, shadows, and actual 4 GB devices. The current clean-image test is insufficient.
- Extend OCR beyond Latin if forms are printed in Tamil, Hindi, Malayalam, Kannada, or Telugu. This APK bundles Latin ML Kit OCR only.
- Have native speakers review all six draft explanations and have form experts review field rules. Accepted-document lists are intentionally absent until sourced and reviewed.
- Install and verify offline Malayalam, Kannada, and Telugu voices, or choose a separately licensed offline engine for those languages.
- Add confidence calibration and a clear no-match path. The current exact-phrase candidate filter is PAN-specific and can miss or misidentify variant forms.
- Validate gesture behavior manually and measure **peak** memory plus thermal performance on a 4 GB phone.
- Produce a release-signed build before external distribution. This is a debug APK for testing.

## Reproduce

Install with `adb install -r build/outputs/apk/debug/sevamithra-offline-demo-debug.apk`. Turn on flight mode, open SevaMithra, choose a language, and tap PAN Page 1 or Choose Form Photo. Tap Speak Guidance to test the selected offline voice. Inspect Android's Text-to-speech voice data settings if a language is reported missing.
