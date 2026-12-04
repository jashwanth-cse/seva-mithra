# Six-language form pipeline test — 2026-12-04

## What was tested

Device: connected Vivo V2334, Android 16. The phone was kept online, as the user previously requested. Test documents were blank official forms; no identity document or applicant information was used. The UI test used the exact hash-pinned ECI Form 6 PDF from the phone's Downloads folder. A separate PNG rendered from its first page was prepared to test the OCR path, but ADB disconnected before that image could be opened and measured.

This app has **two distinct form paths**:

- Exact PDF version: SHA-256 selects a drafted position guide. It does **not** run OCR for field extraction. The first Form 6 page displayed 16 user guidance groups and the yellow highlight, with page arrows at the left and right of the preview. A screenshot is in `six_language_tamil_form6.png`.
- Image or nonmatching PDF: ML Kit Latin OCR returns text and boxes; the matcher consults a 26-field catalog across three forms. That path could not be rerun on the phone in this session because the device disconnected while selecting the test PNG. Static bundle checks do not prove OCR accuracy.

## Exact Form 6 PDF: six-language UI results

We cycled the selected language on the same open form. A bug that discarded the open form when changing languages was fixed before this test. The JSON UI observations are in `six_language_form6_ui_2026-12-04.json`.

| Selected language | Localized field title | Detailed Form 6 guidance | Speak button | Result |
|---|---|---|---|---|
| English | Present | Unavailable message | Disabled | **Fail** for full guidance |
| Tamil | Present | Present | Enabled | **Pass** for first field |
| Hindi | Present | Unavailable message | Disabled | **Fail** for full guidance |
| Malayalam | Present | Unavailable message | Disabled | **Fail** for full guidance |
| Telugu | Present | Unavailable message | Disabled | **Fail** for full guidance |
| Kannada | Present | Unavailable message | Disabled | **Fail** for full guidance |

Tamil first-field speech completed on the phone: `loadMs=337`, `firstAudioMs=752`, `synthesisMs=1395`, `playbackMs=9226`, and `audioDurationMs=8284` in `SevaMithraVoice` logcat. Playback completion is a software observation; no native-speaker quality assessment was made.

The five exact-form guides contain 85 active groups. All have six-language short **draft field titles**, but detailed guidance and speech tokens for these groups exist only in Tamil. The app intentionally disables speech in the other languages, so the localized title must not be mistaken for complete guidance.

## OCR catalog: six-language asset and voice checks

`verify_voice_guidance.py` passed: **26 catalog fields × 6 languages** have guidance text with matching voice token hashes. `verify_fixed_form_reference.py` passed: all five PDF hashes, 85 active group positions, and six-language draft titles are present. These are content-integrity checks, not semantic translation review or live OCR results.

The desktop ONNX smoke test synthesized one long `eci6_age_proof` instruction per language from the same draft guidance source. All six output WAVs had finite samples, more than two seconds of audio, and nonzero RMS. The test files are in ignored `.model-cache/long-guidance-smoke/`.

| Language | Chunks | Synthesis time (desktop) | Audio duration | RMS (full scale) |
|---|---:|---:|---:|---:|
| English | 3 | 1.33 s | 24.62 s | 0.1308 |
| Hindi | 3 | 5.89 s | 22.81 s | 0.0797 |
| Tamil | 3 | 7.03 s | 23.16 s | 0.0536 |
| Malayalam | 3 | 7.01 s | 23.77 s | 0.0563 |
| Telugu | 3 | 6.85 s | 23.53 s | 0.0184 |
| Kannada | 3 | 8.09 s | 30.23 s | 0.0247 |

All six voice folders were present in the app's private phone storage before the device disconnected. Presence alone does not verify playback or model integrity on the final APK for five unplayed languages. The current APK requests Internet permission for optional first-use voice downloads, so keeping the phone online does not demonstrate offline operation during this test.

## Outcome and remaining work

**A full six-language end-to-end pass was not achieved.** The exact Form 6 PDF path fails detailed guidance and speech in five languages. The generic image OCR path has six-language guide assets, but its current-APK extraction and six-device-voice run were interrupted by ADB loss. There is no new field precision, recall, CER, WER, or semantic translation accuracy measurement from this session. Existing native-speaker review and the held-out photo dataset are still required before claiming reliable guidance in all six languages.

After the phone reconnects: open `Form6-page1.png` from the blank test folder, capture the OCR log and matched field IDs, cycle all six languages on the same open image, and play one full instruction per language. Compare the extracted fields against a separately labeled ground truth; do not interpret catalog or token presence as accuracy.
