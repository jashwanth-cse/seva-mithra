# SevaMithra interface and stability update — 28 November 2026

## Changes

- Language selection now localizes the app's buttons, progress and error messages, field names, captions, and guidance in English, Tamil, Hindi, Malayalam, Kannada, and Telugu. Switching language keeps the currently analyzed form and changes its field names and guidance without rerunning OCR.
- Removed technical OCR/model progress and match logs from the screen. A spinner and short localized loading message appear while processing.
- The form occupies the main screen area. Only the selected field's localized name and field number appear above it. The longer explanation opens in a dark, scrollable Captions panel with large text.
- The current printed field line has a yellow multiply-blend highlight so black text stays readable. The localized field name also appears beside the line. The red outline is gone.
- Android file picker images are decoded to at most approximately 2,400 pixels on their longest dimension. New analysis cannot start while one is running. The tokenizer is reused across analyses, and the app requests a larger Java heap for its model.
- Saved local diagnostics no longer contain OCR text or personal form content. Errors save only the exception type.

## Crash diagnosis and verification

The phone's crash buffer showed repeated `java.lang.OutOfMemoryError` at the 256 MiB Java heap limit. Most crashes occurred while `sentencepiece4j` rebuilt its trie; one occurred during ML Kit OCR. The changes above address those observed paths.

On the connected Vivo V2334 in flight mode, three consecutive analyses of the bundled PAN pages completed. The app remained foregrounded and the new crash buffer contained no SevaMithra fatal exception. The last run finished on page 2 with `status: ok`, about 518 ms OCR, and sampled PSS of about 676 MiB. An idle `dumpsys meminfo` after repeated use showed total PSS about 545 MiB. These are samples, not peak-memory measurements. This phone has about 7.25 GiB RAM, so stability on the intended 4 GB class remains unverified.

I inspected the Tamil form screen and Captions panel, then switched the analyzed form to Hindi without rerunning OCR; the existing field name and controls changed to Hindi. The six-language asset check passed for 18 interface strings and 17 field names and guidance entries per language.

## Limits before public release

- The app remains a debug-signed PAN Form 49A prototype. The 17-field detector is tailored to this form, and the guidance translations are drafts requiring native-speaker and form-expert review.
- Malayalam, Kannada, and Telugu offline Google TTS voices were not installed on this Vivo during the last voice inventory. Speech for those languages requires their offline voice data on the test device.
- Camera photos, document variants, peak memory, thermal behavior, and 4 GB phones need validation. This stability run used bundled clean form images.
- The Android system file picker follows the phone's system language, not SevaMithra's language choice.

## Artifacts

- APK: `build/outputs/apk/debug/sevamithra-offline-demo-debug.apk`
- Final APK size: 214,493,904 bytes. SHA-256: `AC651D40C032481E603ED0AA1C5CA00982F8609E9A02E1C9DA484134FEC3CF9B`. Only `arm64-v8a` native libraries are packaged. The merged manifest contains no Internet or network-state permission.
- Tamil form screen: `localized-highlight.png`
- Tamil Captions panel: `localized-captions.png`
