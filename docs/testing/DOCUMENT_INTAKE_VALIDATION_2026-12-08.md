# Private document intake validation — 8 December 2026

## Implemented in the debug build

- From the verified ECI checklist, “Help me fill it” enters a clearly labeled **document review** stage. Only Aadhaar and PAN are enabled for this test. Other document types remain on manual guidance; no application field is autofilled.
- Synthetic text-only templates mark the number with a red outline. A user can choose an image through Android's document picker or use an in-app Camera2 preview and capture. The camera returns JPEG bytes in memory; the app does not invoke an external camera app or write a camera photo to shared storage.
- Camera JPEG is decoded at bounded dimensions, its byte array is overwritten after decoding, and its bitmap is recycled after review. ML Kit OCR runs locally. The extractor checks type-specific anchors and conservatively proposes PAN/Aadhaar numbers and a labeled date of birth. Wrong type, masked/missing number, and multiple candidate numbers do not receive an auto-proposed number.
- The review screen shows the source photo with a red outline around the number line, masks the number field by default, allows corrections, and requires a user confirmation tap. Format checks are **not government authenticity checks**. Confirmed values stay in an in-memory session map, never in preferences or logs; home and Activity destruction clear them.
- Aadhaar number format or a user's confirmation does not establish that an Aadhaar document is authentic or belongs to the applicant. [UIDAI's offline-verification regulations](https://uidai.gov.in/images/The_Aadhaar_Authentication_and_Offline_Verifications_Regulations_2021-_Clean_copy-30122025.pdf) distinguish proper offline verification from merely reading a number. The app makes no government-verification claim.
- Sensitive capture and review screens set `FLAG_SECURE`, even while the general demo build permits screenshots of nonsensitive screens. No personal values are spoken automatically.

## Checks run

- `python tools/test_document_requirements.py`: pass, including six-language intake strings.
- `javac ... DocumentTextRules.java DocumentTextRulesTest.java` and the Java test runner: pass. Cases cover PAN, Aadhaar with leading zeros, wrong document type, masked number, duplicate conflicting numbers, and ignoring an issue date as date of birth.
- `offline-demo/gradlew.bat assembleDebug --offline`: pass after integrating Camera2 and the review UI.
- No Android phone or emulator was attached. **Camera preview, shutter, import picker, OCR accuracy, text-to-speech, memory, and the full on-device flow have not been exercised.** This is a compilation and pure-rule test, not a production or security certification.

## Outstanding release gates

- The current review only covers PAN/Aadhaar number and a labeled date of birth. It does not extract names or addresses, validate official authenticity, satisfy every ECI proof requirement, or retain a source image for later inspection.
- No field-to-answer map, filled PDF preview, PDF export, or completed application exists. The UI explicitly says automatic filling is still being checked.
- Camera behavior across device rotations, background transitions, permission denial, and low memory needs physical-device testing. OCR quality needs photographed, labeled fixtures. Native-speaker review of new six-language strings is pending.
- Imported images may already exist in a gallery or other location chosen by the user; the app cannot make those original files private retroactively.
