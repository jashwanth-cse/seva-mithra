# Feature 2 phone smoke test — 9 December 2026

Device: Vivo V2334, Android 16, `MemTotal: 7597404 kB` (~7.25 GiB), connected by ADB. The phone remained online, as requested. This is **not** a 4 GB performance test or an offline isolation test.

Build: commit `429fb78`; release-signed APK built with `gradlew assembleRelease --offline`. A debug APK update was rejected because its signing certificate did not match the installed app. The release-signed APK installed with `adb install -r` successfully, preserving app data. No uninstall was performed.

Fixtures: a blank supplied Form 6 PDF and two generated images marked `SYNTHETIC TEST DOCUMENT`, with fictional Aadhaar/PAN numbers and test dates. No personal documents were used. The three test files were removed from phone Downloads after testing.

| Check | Result | Evidence / limit |
|---|---|---|
| Open app after force-stop | Pass | Android `am start -W` reported `Status: ok`, `TotalTime: 652 ms`. One run only. |
| Load blank Form 6 | Pass | App showed the Tamil document checklist after selecting the PDF. |
| Assisted document flow | Pass | Aadhaar and PAN capture choices displayed. |
| Synthetic Aadhaar image OCR | Pass on this fixture | Review showed a masked 12-digit identifier and `01/01/1990` DOB. `dumpsys meminfo` showed 217,661 kB total PSS and 302,084 kB total RSS at this screen. |
| Synthetic PAN image OCR | Pass on this fixture | Review showed a masked 10-character PAN and `01/01/1990` DOB. Total PSS was 354,300 kB and total RSS 332,124 kB at this screen; swap PSS was 147,748 kB. These snapshots are not peak-memory measurements. |
| User confirmation | Pass | Confirming Aadhaar returned to the checklist with a confirmed indicator. |
| Conflicting confirmed details | Pass | Editing the synthetic PAN DOB to `02/01/1990` and confirming raised the Tamil conflict warning. The mapper did not choose a DOB. |
| Private camera launch | Pass | Camera screen opened after permission grant; no photo was taken. |
| Crash check | No crash observed | Android crash log search for the app returned no result during this run. This is not a stress test. |

## Still unverified or incomplete

- The app **does not yet write confirmed values into the PDF** or export a filled form. Only three Form 6 and one Form 8 synthetic answer regions have PC placement probes.
- This test did not exercise a real camera capture, low-quality document, voice audibility, six-language behavior, or repeated scans.
- Network isolation was not tested because the phone remained online. The app declares `INTERNET` for optional first-time voice-model downloads. The tested OCR and field mapping paths run locally in code, but this run is not proof of zero network traffic.
- The device has ~7.25 GiB physical RAM. The 4 GB target needs a separate device or constrained emulator and peak-memory measurement.
- `FLAG_SECURE` is enabled on sensitive document screens; the demonstration screenshot setting does not override that. No screenshot of a sensitive review screen was taken.
