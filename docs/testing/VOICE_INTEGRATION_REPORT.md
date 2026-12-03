# Indic Tiny TTS Android integration report

**Date:** 3 December 2026. **Device:** Vivo T3 5G (V2334), Android 16, arm64-v8a. **Input:** blank official ECI Form 6 page 1 already held in the test phone's Downloads folder. The active guide matched eight printed fields; the same first field (`eci6_name`) was spoken in six languages. These are device observations, not a broader quality or accessibility study.

## Implemented flow

1. Language picker marks English, Hindi, and Tamil as bundled. Malayalam, Kannada, and Telugu show a roughly 35 MB first-use download; the user confirms before it starts.
2. The app copies the selected bundled voice or downloads the selected optional voice, checks SHA-256 and byte length, then stores it under app-private `filesDir/tts-v1`. A `.part` file is replaced atomically only after validation. The vocoder is shared by all six voices. Only the chosen language's sessions are loaded for speech.
3. A local, prepared token bundle maps reviewed guide field IDs to the publisher's own text normalization for that language. ONNX Runtime Android runs the text encoder, flow decoder, and Vocos vocoder. The resulting PCM plays through Android `AudioTrack`; no Android or Google TTS engine is called.
4. Screen capture is enabled for demo video through `ALLOW_DEMO_CAPTURE=true`. It must be disabled for a sensitive-document release.

The app requests `INTERNET` for optional voice downloads. The only network URL built by app code is a pinned Hugging Face model URL. No form image, OCR text, or applicant value is sent to it. Once the voice is installed, guide matching and speech use local files. This was not an airplane-mode run; the phone's hotspot was kept online as requested.

## Measured on the phone

Times below are from `SevaMithraVoice` logs for the same first guidance field. First audio is measured from tapping Listen after the language pack is ready; it excludes first-use download or copying. `totalSpeechMs` in this preliminary build included audio-buffer writes and roughly tracked spoken duration. A final build separates synthesis from playback time.

| Language | Distribution | Model load | First audio | Preliminary total speech |
| --- | --- | ---: | ---: | ---: |
| Kannada | Downloaded | 596 ms | 971 ms | 9,976 ms |
| English | Bundled | 434 ms | 539 ms | 11,715 ms |
| Hindi | Bundled | 432 ms | 577 ms | 7,919 ms |
| Tamil | Bundled | 440 ms | 587 ms | 8,433 ms |
| Malayalam | Downloaded | 430 ms | 664 ms | 7,513 ms |
| Telugu | Downloaded | 438 ms | 499 ms | 9,571 ms |

After Telugu playback, `dumpsys meminfo` showed **382,091 kB total PSS** and **446,492 kB total RSS** for the app. This is a point-in-time reading, not a sampled peak. All six installed model packs together occupied **263 MiB** in private app storage. No SevaMithra crash appeared in the sampled log window. `FLAG_SECURE` is disabled in the demo build; a complete SevaMithra video recording has not yet been checked.

## Size and optimization

- Previous debug APK without these voices: **214,505,825 bytes** (204.6 MiB).
- Three-bundled-language debug APK with shared vocoder: **390,064,897 bytes** (372.0 MiB), measured before the final UI polish build. The models contribute most of the increase; this is **not** a small initial APK.
- All six voices installed on the phone: **263 MiB** extra in app-private files, in addition to installed APK data. Only the selected language is copied or downloaded at first use, but the APK already contains the three bundled languages.
- A temporary all-six-bundled comparison APK built from the same source measured **491,269,842 bytes (468.5 MiB)**. It is a size comparison, not the requested distribution default. The normal APK keeps only three bundled languages.
- Female-only speech uses one speaker ID. These released ONNX graphs contain male and female speaker weights together, so choosing only female does **not** meaningfully reduce file size.
- Dynamic INT8 probes failed: the flow decoder failed shape inference; the vocoder and even an encoder-only hybrid used unsupported `ConvInteger` operators in the tested CPU runtime. These quantized graphs are not shipped. The file-size reduction alone is not proof of runtime compatibility or speech quality. See [the probe](../voice-evaluation/quantization-probe.json).

## Remaining tests before sensitive or public release

- Native speakers should assess pronunciation, cadence, proper nouns, English loanwords, and whether guidance sounds understandable in all six languages. The model playing audio does not prove voice quality or instruction accuracy.
- Retest the final APK for all six languages, audio-stop and rapid switching, partial/corrupt downloads, no-space behavior, and repeated loading. Measure sampled peak PSS and thermal behavior during longer instructions.
- Verify the app works with airplane mode **after** all packs are provisioned on a device that can be disconnected safely. This test kept the phone online to preserve the user's hotspot connection.
- Restore `FLAG_SECURE` and complete document privacy gates before accepting real identity documents. The current screenshot-enabled demo is for blank synthetic or official forms.
- Build and sign a release APK or AAB; this debug APK is for teammate evaluation only.

The first six-language phone run used the initial integration build. After that run, a final code revision added a download-confirmation prompt, shared-vocoder session reuse, and explicit audio-buffer draining. The user requested that phone control stop while they were using the device, so these final UI and playback changes were compiled but not retested on the phone in this session. Do not treat the first run as final-build validation.
