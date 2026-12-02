# Dynamic form import: connected-phone test (2 December 2026)

## Scope and method

This test used the official, blank English PDFs for [ECI Form 6](https://voters.eci.gov.in/formspdf/Form_6_English.pdf), [ECI Form 8](https://voters.eci.gov.in/formspdf/Form_8_English.pdf), and [UIDAI adult Form 1](https://uidai.gov.in/images/Form_1_Eng.pdf). Each was opened through Android's document picker on a Vivo V2334 running Android 16. Form 6 page 1 was also rendered to a PNG and imported alone. The phone remained **online at the user's request**. The APK's manifest removes the `INTERNET` and `ACCESS_NETWORK_STATE` permissions; this run is therefore an on-device processing test, not an airplane-mode test.

The test phone reports approximately 7.25 GiB physical RAM. These numbers cannot establish suitability for a 4 GB phone. The images were clean PDF renders, not real camera photographs. The expected fields below are the selected fields in the local guide, not every field on the documents. Visual inspection covered the highlighted screen for UIDAI's gender row; it was not a full manual box-by-box audit.

## Implementation

- Imports the selected image or PDF dynamically. A PNG displays one page; a two-page PDF displays two pages with page navigation.
- Uses the bundled ML Kit OCR on the rendered page and identifies only forms on the local allow-list.
- Locates reviewed fields in two matching passes: exact aliases, then conservative OCR-tolerant text matching. EmbeddingGemma confirms uncertain fuzzy matches; very strong lexical matches skip the model to avoid unnecessary seconds of inference.
- Renders one translucent yellow field highlight at a time and displays the corresponding local guide entry. Unknown or ambiguous forms receive no field guidance.
- Adds a form-specific UIDAI gender-row fallback because OCR groups the gender and birth-date labels. This is a reviewed form-layout rule, not a general solution for arbitrary documents.
- Rejects the historical PAN 49A and current PAN Form 93 as unsupported by this guide rather than presenting obsolete PAN guidance.

## Measured results

Times are app-recorded wall times from the start of ML Kit processing through matching, excluding Android picker interaction and PDF page rendering. RAM is one sampled proportional set size (PSS) at the end of each run, **not peak RAM**. Results are for the optimized path on the connected phone; reruns vary with device activity.

| Input | Page | Selected guide fields found | Total time | OCR time | Sampled app PSS | Embedding calls |
|---|---:|---:|---:|---:|---:|---:|
| ECI Form 6 PDF | 1 | 8/8 | 1,298 ms | 1,180 ms | 286 MB | 0 |
| ECI Form 6 PDF | 2 | 1/1 | Not remeasured after final speed change | Earlier run: 869 ms | Earlier run: 524 MB | 0 |
| ECI Form 8 PDF | 1 | 7/7 | 935 ms | 855 ms | 290 MB | 0 |
| ECI Form 8 PDF | 2 | 2/2 | 840 ms | 774 ms | 287 MB | 0 |
| UIDAI Form 1 PDF | 1 | 8/8 IDs after the gender-row fix | 2,101 ms | 1,978 ms | 305 MB | 0 |
| ECI Form 6 page-1 PNG | 1/1 | 8/8 | 944 ms | 836 ms | 287 MB | 0 |
| ECI Form 6 page-2 PNG imported alone | 1/1 | No fields assigned: unknown form | 966 ms | 949 ms | Not recorded | 0 |

The 8/8 UIDAI result is **field-ID coverage**, not a claim of 100% location accuracy. Screenshot review found that the first gender highlight included the nearby birth-date label. The final installed build narrows that region; a second screenshot confirmed the yellow highlight ends before “Date of Birth.” The clean PDFs do not measure performance on blurry, tilted, handwritten, or bilingual photographs.

One earlier Form 6 run invoked EmbeddingGemma nine times, took 10,585 ms, and sampled 593 MB PSS. Skipping model inference for high-confidence lexical matches reduced the same page to 1,298 ms and 286 MB sampled PSS. The model remains integrated for lower-confidence matches, but its worst-case latency and **peak** memory have not been bounded on this build.

The APK is arm64-only. The final debug APK is **214,512,054 bytes** (about 214.5 MB decimal), dominated by the bundled EmbeddingGemma assets.

The UIDAI gender field's English caption displayed its field-specific guide text, and tapping **Listen** produced no visible app error. This is not an audible quality test. The installed offline TTS engine reported local voices for **English, Tamil, and Hindi**, but **none for Malayalam, Kannada, or Telugu**. The APK does not bundle Google TTS voice packs. Six-language offline voice support therefore **fails** on this phone until a distributable offline voice solution or verified device packs are supplied.

## Accuracy limits and remaining work

- The current guide supports three specific English form versions. It is not a general form-understanding system. It should ask for a reviewed guide when a form or version is unknown.
- Standalone continuation pages without identifying anchors are intentionally rejected. Multi-page PDFs work when page 1 identifies the form.
- The selected 26 guide fields across three PDFs were found in clean PDF renders. That is not a statistically meaningful estimate of accuracy on real user photos, and it does not prove 100% correctness.
- Official-form guidance is field-specific in **English**. The other five languages currently use a safe generic fallback for these new forms; native-speaker reviewed field-specific guidance and voice checks remain to be done.
- No accepted-document lists were generated. Those need current official source review and human sign-off.
- No peak-RAM trace, thermal test, 4 GB phone test, cold-launch benchmark, or airplane-mode rerun was completed in this test.
- The app does not yet implement a second or third OCR image scan. Its two passes are **matching passes** over one OCR result. An extra OCR pass should be triggered only for poor-quality images after measuring its accuracy benefit and latency cost.
- No production accuracy claim should be made until a labeled set of real photos covers multiple devices, lighting conditions, languages, and form revisions, with manual review of every highlighted coordinate and guidance text.
