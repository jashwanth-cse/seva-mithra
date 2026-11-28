# EmbeddingGemma field-matching phone test — 28 November 2026

## Setup

- Device: connected Vivo V2334, Android API 36. `/proc/meminfo` reported `MemTotal: 7597404 kB` (~7.25 GiB usable physical memory), **not a 4 GB-class device**.
- Model: `embeddinggemma-300M_seq256_mixed-precision.tflite` (179,131,736 bytes); tokenizer `sentencepiece.model` (4,683,319 bytes). Input shape `[1,256]` INT32; output `[1,768]` FLOAT32.
- Runtime: LiteRT `com.google.ai.edge.litert:litert:1.4.2`, CPU, 4 threads. No NPU or cloud inference.
- APK declares no `android.permission.INTERNET`. Model and tokenized cases were pushed to app-local external storage by ADB.
- Inputs: 17 selected OCR lines from the existing ML Kit run on a clean, rendered two-page PAN Form 49A PDF, compared against 17 locally authored field descriptions. The selected OCR lines are not random and often closely match the guide descriptions. They are **not** camera photos, not multilingual and not a released human-reviewed guide.
- Tokenization ran on the computer using the supplied SentencePiece file and official retrieval prefixes; only model inference ran on phone. Therefore timing excludes on-phone tokenization and the current APK is not a complete end-to-end offline product prototype.

## Measured results

| Metric | Result |
| --- | ---: |
| Expected field ranked first | 17/17 (100%) |
| Expected field in top three | 17/17 (100%) |
| Query inference median | 684.7 ms |
| Query inference p95 and max | 758.4 ms |
| Model initialization | 1,828.7 ms |
| Peak benchmark process PSS | 324,377 kB = 316.8 MiB |
| Model + tokenizer files | 183,815,055 bytes = 175.3 MiB |

All 17 guide embeddings were computed on the phone in this experiment, then compared to 17 query embeddings by cosine similarity off phone. In production, guide embeddings can be precomputed and shipped in the reviewed guide package, so the per-query inference numbers above are the relevant on-device model cost. The recorded process PSS is the **whole benchmark app**, not incremental model-only RAM; it does not include the ML Kit and voice engines together.

A quick case-insensitive, punctuation-normalized `difflib.SequenceMatcher` comparison against the same 17 descriptions got 15/17; 56 ms total for all 17 queries on the computer. This is only a rough baseline, not an optimized Android matcher or calibrated rejection test.

## Decision

EmbeddingGemma works for the selected PAN OCR labels, including `Ofice Address` and `Proof of ldentity`, but **does not meet the proposed under-300 ms per-field threshold on this phone**. Its peak process PSS also exceeds 300 MiB, though this is not the incremental Slot A memory measurement. Keep it as a tested candidate rather than declaring it production-ready for the 4 GB target. Next: add on-phone SentencePiece tokenization, run a complete app with ML Kit and voice, and test 30–50 real photos including blur, tilt, bilingual text and no-match cases on an actual 4 GB device.

## Reproduce

`prepare.py` creates `cases.json` from the saved ML Kit OCR JSON. Android source is in `android/`; its activity writes private `benchmark.json`. `phone-results.json` holds raw on-device vectors and timings; `score.py` produces `scored.json`. The test app is separate from the SevaMithra product app.
