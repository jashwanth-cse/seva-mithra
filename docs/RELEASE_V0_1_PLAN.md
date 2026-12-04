# SevaMithra v0.1.0 MVP release plan

1. **Finish the phone regression.** Reopen the blank Form 6 image after the OCR reading-order fix; verify that the highlighted label matches its spoken instruction. Keep the six-language voice and field logs.
2. **Make fixed-form guidance multilingual.** EmbeddingGemma only retrieves a field ID. It cannot generate or translate text. Build a versioned, on-device text bundle for all 85 active guide groups in English, Tamil, Hindi, Malayalam, Kannada and Telugu. The Tamil source is an authored, unreviewed draft; other languages are authoring drafts from public form guidance. Reject missing text, generic filler, stale TTS tokens and unsupported document claims at build time. Retain a clear native-speaker/form-expert review status.
3. **Package one default voice.** Bundle English acoustic graphs and the shared vocoder only. Offer the other five voice packs as one-time, SHA-256 checked downloads into private storage. Keep text guidance usable when a voice pack is unavailable. Do not transmit documents or OCR text.
4. **Onboard and polish.** Show three short tour cards after the first language choice, localized in that language, with a skip path. Keep progress feedback and error recovery responsive. Screen capture stays enabled for the demo MVP.
5. **Release gate.** Build a signed arm64-v8a release APK, inspect the manifest and package size, run static/content tests and at least one connected-phone flow, then publish GitHub Release `v0.1.0` with the APK, scope, setup, and known limits. Record any device test that could not be completed.

The target is a testable MVP, not a claim that all government forms or all translations are verified. Exact PDF versions and OCR-matched images are different paths and will be described separately.
