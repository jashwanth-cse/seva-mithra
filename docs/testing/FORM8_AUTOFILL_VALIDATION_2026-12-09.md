# Form 8 filled-draft validation — 9 December 2026

## Scope

This feature accepts only the reviewed two-page ECI Form 8 PDF with SHA-256 `0d13376771469c665a10913e4d27cddd137d1a138078f1be9fd434f6c6be3fc7` and purpose **replacement EPIC without correction**. It is available in English and Tamil. Signature and attachments remain manual.

## Completed checks

| Check | Result |
| --- | --- |
| Exact form reference check | Pass: five pinned PDF hashes and guide coordinates |
| Form 8 answer geometry generator | Pass: 44 character cells, six text lines, six checkboxes |
| Synthetic answer overlay on both rendered PDF pages | Pass: both pages visually inspected; no observed overlap with printed labels |
| Conservative document parser tests | Pass: split Aadhaar name, split driving-licence DOB, competing issue date, and cross-page false match |
| Form 6 and Form 8 guide checks | Pass |
| Document intake locale and requirements checks | Pass |
| Dynamic guide and voice text checks | Pass |
| Release APK build | Pass: Gradle `assembleRelease --offline` |
| Install on connected Vivo V2334 Android 16 | Pass |
| Form 8 replacement purpose and seven guidance steps on phone | Pass |
| Filled-draft action opens sensitive input on phone | Pass; Android screen protection blocks screenshots |
| Android instrumentation with invented answers | Pass: both page overlays have ink and `PdfDocument` produces a PDF on the Vivo V2334 |
| Filled-draft preview and local PDF export on phone | **Unverified**. No personal values were read or copied from protected screens. |
| Real Aadhaar and driving-licence extraction | **Unverified**. Only synthetic document inputs were used by the engineer. |

The tested APK is `302.4 MiB` (`317065590` bytes), SHA-256 `870A085A68F9B9BCFA9D00237713CA0D5D70E25D59FC296B5D97EE5D43E0423E`. A single phone memory sample on the guide flow showed `190219 KiB` total PSS and `262492 KiB` total RSS; this is not a peak-memory measurement. The handset used for this check is not a 4 GB class device.

## Limits before calling this production-stable

The interactive filled-PDF save path needs a controlled synthetic on-phone pass, including opening both exported pages and confirming answer placement. The on-device renderer itself passed a synthetic instrumentation test. Real document recognition needs user-side confirmation on the phone because the engineer should not extract personal data. OCR and matching cannot promise 100% accuracy; the review screen remains mandatory. Full language and form-expert review, camera capture, and a 4 GB memory test also remain open.
