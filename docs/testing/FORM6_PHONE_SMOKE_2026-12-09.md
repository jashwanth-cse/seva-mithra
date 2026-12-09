# Form 6 guided flow — connected-phone smoke test

Date: 9 December 2026. Device: Vivo V2334, Android 16, arm64. The phone stayed online because ADB depended on the user's hotspot; this run does not prove network isolation. Only the official blank test forms and synthetic ID fixtures were used. No personal document was collected.

## Build and fixtures

- Release APK installed with `adb install -r`: pass. App version remains `0.2.0`; this run is not approval for `1.0.0`.
- Blank Form 6: `test forms/Form_6_Voter ID.pdf` (two pages, exact reviewed revision).
- Blank Form 8: `test forms/Voter ID Correction.pdf`.
- Synthetic supporting documents: two-page DigiLocker-like Aadhaar PDF, masked Aadhaar PNG, PAN PNG, driving licence PNG, voter ID PNG from `tools/tests/make_document_intake_fixtures.py`.

## Observed results

| Test | Result |
| --- | --- |
| Form 6 import and document checklist | Pass; birth-date and address-proof choices shown. |
| Two-page DigiLocker-like Aadhaar PDF | Pass; OCR found fake 12-digit number, DOB and name; review opened on page 2/2; confirmation returned to checklist. |
| Masked Aadhaar | Pass; no full number was invented, DOB and name were extracted. Final patched build shows a specific masked-number explanation in Tamil. |
| Driving licence | Pass; fake number `TN0120201234567`, DOB and name appeared in review. |
| PAN | Pass; fake PAN, DOB and name appeared in review. Conflicting fake DOB/name triggered a warning after confirmation. |
| Form 6 page navigation | Pass; 16 guided steps on page 1 led to 9 on page 2, then completion. This checks navigation, not human factual review of every utterance. |
| Form 8 correction and voter card | Pass after patch; correction choice led to checklist, synthetic EPIC `ABC1234567` and name appeared in review, then guided Form 8 opened. |
| English Form 8 voice | Synthesis and playback completed; first audio 1,049 ms, generated audio 9,340 ms, playback 10,655 ms. Audible quality was not independently rated. |
| Tamil Form 8 voice | Synthesis and playback completed; first audio 715 ms, generated audio 4,934 ms, playback 5,698 ms. Audible quality was not independently rated. |
| App memory | Sampled total PSS 218,246 KB during Aadhaar PDF review; 234,078 KB during Form 6 guidance after document intake. These are point samples, not peak RAM. |

## Failure found and fix

During Form 8 import, Android killed the background app process because the system Downloads provider died (`am_kill` event). On recreation, an asynchronous language-setup callback could replace the imported form screen with Home. `finishLanguageSelection` now keeps an imported form visible when that older callback completes. Form 8 correction, checklist and voter-card flow passed on the patched APK. A forced recreation test could not be run because ADB shell lacked permission to kill the app process directly; the exact provider-death path remains a regression risk.

The masked Aadhaar review originally called its hidden number unreadable. The parser now distinguishes a masked number, and the six localized review strings explain what can still be confirmed. The patched APK was installed and the Tamil message was observed on device.

## Release limits

- The user's actual DigiLocker proof was not tested; only a synthetic DigiLocker-like PDF was used. Its different layout or language may still fail OCR or type checks.
- This Vivo reports about 7.25 GiB physical RAM, so 4 GB target behavior remains unverified. PSS values above are not peak measurements.
- The test used an online phone; document OCR and guide matching are local in code, but this run did not capture network traffic or enforce flight mode.
- English and Tamil audio completion was observed through app logs and Android AudioTrack events; the person listening must judge pronunciation, warmth and cutoffs. Other four languages were not retested in this phone run.
- The APK is about 317 MB, above the intended small download size.
- Exact reviewed Form 6 PDF guidance is complete for 25 steps; arbitrary government forms and different Form 6 revisions are not guaranteed complete.
- Native-speaker editorial review of guidance and current official-document rules remains before a stable public `1.0.0` claim.
- The app guides users; it does not yet create a filled PDF.
