# SevaMithra flight-mode pipeline check — 28 November 2026

## Scope and device

- Device: connected Vivo V2334, Android API 36. `airplane_mode_on=1` was read from Android settings before and after the tests.
- The two installed standalone benchmark apps declare no `INTERNET` permission. They process a previously bundled rendering of the blank PAN Form 49A PDF and local field-matching cases. No personal document was uploaded.
- This was **not a synchronized single-app, three-model run**. ML Kit OCR and EmbeddingGemma were rerun as separate local apps. Neither app draws highlights or performs speech synthesis.
- Device `/proc/meminfo` reports `MemTotal: 7597404 kB` (~7.25 GiB). It does not validate a 4 GB device.

## Results

| Requested stage | Result | Evidence |
| --- | --- | --- |
| Form input | PASS for the bundled clean two-page PAN PDF rendering | Existing app assets, `flight-mlkit.json` |
| Bundled ML Kit OCR | PASS offline | Page 1: 90 OCR lines, 3,932 ms inference; page 2: 85 lines, 2,109 ms inference |
| Field coordinates | AVAILABLE from ML Kit OCR | OCR JSON stores line geometry; actual UI overlay was not built in these benchmark apps |
| Field highlighting | NOT TESTED | No highlight drawing in current standalone apps |
| EmbeddingGemma matching | PASS for 17 selected OCR-to-guide queries | 17/17 selected queries rank expected field first; median query inference ~647 ms; model initialization 1,425 ms; peak sampled benchmark app PSS ~310 MiB |
| Descriptive guidance generation | NOT POSSIBLE with EmbeddingGemma alone | Embedding model returns 768-dimensional vectors, not sentences. Reviewed per-field guidance text has to be provided separately. |
| Tamil/Hindi/Malayalam/English translation | NOT IMPLEMENTED | Neither EmbeddingGemma nor TTS translates. Reviewed translations or a separate translation component are required. |
| Verba-TTS-Indic-Zero speech | BLOCKED / NOT TESTED | No model weights, Android library, local inference program, or verifiable redistribution license was available in the project or found in the creator's public documentation. The public demo uses a Cloudflare Durable Worker. |

## What Verba currently claims

The creator's page lists English, Hindi, Kannada, Tamil, Telugu, Malayalam, Bengali, Marathi, Gujarati, Punjabi, Odia, and Assamese; 24 voices (male and female per language), 16 kHz WAV output, and a 7.6 MB research model. It explicitly says the voices can sound robotic. These are publisher claims; they do not establish offline Android deployment or a right to redistribute the model. Source: https://suryatk.in/work/verba-tts and https://verba-tts.suryatk.in/.

## Logs and data

- `flight-mlkit.json`: full OCR output including bounding boxes and timings.
- `flight-embedding.json`: all 34 embedding vectors and timings (17 guide descriptions and 17 OCR queries), initialization time and sampled PSS.
- `flight-mlkit-logcat.txt` and `flight-embedding-logcat.txt`: app-specific Android logcat after the runs.
- `flight-logcat.txt`: a bounded recent system log excerpt captured during the runs; may contain unrelated device events, so treat as private diagnostic material.

## Next engineering gate

Build a single Android app that captures/imports the form, performs ML Kit OCR, aligns and draws its line highlights, matches against a real reviewed guide, and displays reviewed guidance text. Add an offline speech engine only after its actual model files, Android runtime, and commercial redistribution terms are verified. The complete app then needs a real photo and 4 GB device test. This report does not claim that gate has passed.
