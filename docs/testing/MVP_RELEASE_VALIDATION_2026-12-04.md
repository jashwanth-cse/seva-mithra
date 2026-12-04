# SevaMithra v0.1.0 MVP validation — 2026-12-04

## Build and package

- `assembleDebug` and `assembleRelease`: passed after adding the six-language fixed-form bundle and branded icon.
- Release package: `org.sevamithra.offlinedemo`, version `0.1.0` (`versionCode 1`), Android 8.0+, `arm64-v8a` only.
- Signed release APK: 317,013,184 bytes (302.3 MiB); APK Signature Scheme v2 verification and `zipalign -c -v 4` passed.
- APK SHA-256: `D64A288BB484C1FAB123C5A5CC5919258956CA0DA394D5A06433AC9667B09BD1`.
- GitHub Release `v0.1.0` is published. GitHub reports one asset with the same 317,013,184-byte length and SHA-256 digest as the local signed APK.
- The largest payloads are EmbeddingGemma TFLite (179.1 MB), shared TTS vocoder (50.4 MB compressed), ONNX Runtime (19.3 MB), and English voice graphs (33.6 MB compressed). The other five voices are absent from the APK.
- No model quantization was added for this release: changing the pinned model weights without a new accuracy and voice-quality evaluation would risk the working pipeline.

## Content checks

- `tools/verify_fixed_form_reference.py`: passed; five exact PDF hashes and 85 guided groups with page geometry and six-language speech tokens.
- `tools/voice_eval/verify_voice_guidance.py`: passed; 111 guide groups × six languages have text that matches the token hashes used by offline speech.
- The fixed-form source translation metadata is `DRAFT_MACHINE_TRANSLATED_UNREVIEWED`. Four high-risk examples were manually revised; this is **not** a native-speaker or legal review of all 85 groups.

## Connected phone

- Vivo T3 5G, Android 16. Exact blank ECI Form 6 PDF: two pages opened, 16 reference groups on page 1; recorded PDF load 317.7 ms, match 25.0 ms, sampled app PSS 136,474 KB. This path uses the exact PDF SHA-256 and known field geometry, not OCR.
- A photographed/rendered blank Form 6 page used ML Kit OCR and the local catalog: 90 OCR lines, eight page-1 catalog fields matched, OCR 740.8 ms, total 833.5 ms, sampled PSS 406,438 KB. EmbeddingGemma was **not called** for that run because lexical/alias matching resolved the candidates.
- On the same blank image, all six languages previously completed one voice instruction without playback failure. See `six_language_form6_ocr_ui_voice_2026-12-04.json` for per-language load and first-audio measurements.
- On the exact blank Form 6 PDF, all six languages displayed a localized field title and guide and completed the first spoken instruction. First-audio times from the app logs were English 472 ms, Tamil 574 ms, Hindi 587 ms, Malayalam 421 ms, Kannada 494 ms, Telugu 389 ms. These are single-utterance measurements, not a latency distribution. The run is recorded in `mvp_fixed_form_six_language_phone_2026-12-04.json`.
- The branded debug APK was installed and opened on the Vivo phone. Its in-app logo and Telugu home screen were visually checked in `mvp_branded_home.png`. Android's adaptive icon resources include the original colours and no monochrome variant. A Pixel launcher was not available for a device-specific screenshot. Android 16 QPR2 may automatically theme the icon if the user enables themed icons, even without a monochrome layer; apps cannot promise the original colours in that launcher mode.

## Limits

- The exact-version PDF guide and OCR-matched photo path have different coverage. Eight matched catalog fields on the Form 6 image do **not** mean all 16 PDF guide groups were extracted from the image.
- No claim of 100% field recall, translation correctness, accepted-document-rule correctness, or phone-class-wide latency is supported by these tests.
- The final signed release package was verified statically. Device interaction used a same-source debug package because replacing its signing identity would remove the existing test voice packs and app data.
- Phone remained online per user request; the v0.1.0 package was not freshly tested in airplane mode. Only public blank forms were used.
- The project owner confirmed permission to use the supplied logo for this release. Permission evidence is held by the project owner, outside this repository.
