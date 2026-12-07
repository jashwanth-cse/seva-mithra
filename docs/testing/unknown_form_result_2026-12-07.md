# Unknown-form offline pipeline check — 7 December 2026

## What was tested

The two locally supplied PDFs were read without sending pages or text to a cloud service. The learner's licence PDF has a selectable text layer; the passport PDF is image only. The desktop coverage probe used Tesseract for the image-only PDF. This is a **desktop proxy**, not the app's bundled ML Kit OCR and not a phone end-to-end run.

| Sample | Pages | Text lines | Runtime candidate fields |
| --- | ---: | ---: | ---: |
| Learner's licence | 6 | 290 | 38 |
| Passport form | 5 | 143 | 38 |

These are candidate counts, **not accuracy or recall**. There is no complete, independently reviewed field annotation for these 11 pages. Some candidates may be duplicates or incorrect; some genuine fields may still be missing. See `unknown_samples_coverage_2026-12-07.json` for page-level counts and detected types. The sample PDFs are ignored by Git because user-supplied documents must not be pushed without review.

## Changes and verification

- Removed the length/word-count cutoff that silently discarded long form questions.
- Added generic categories for birth place, marital status, nationality, education, occupation, earlier documents and vehicle class. These are **rule-based** categories, not newly trained model capabilities or form-specific guide entries.
- Fixed captions so a dynamically detected field shows its translated title instead of an internal `dynamic_*` ID.
- `run_dynamic_guide_tests.py`: **pass** (20 field types, including long question, abstention and optional/conditional cases).
- `score_dynamic_fixture.py`: **pass** (prior phone OCR fixture: 90 lines, 20 candidate labels).
- Android `assembleDebug --offline`: **pass**. The APK compiles, but was not installed or exercised on a phone in this run.

## Generative model gate

EmbeddingGemma returns embeddings for matching; it does not generate explanatory prose. A downloaded Qwen3 0.6B INT4 LiteRT-LM model produced one simple English desktop explanation, but a short Tamil prompt returned empty visible output after 14.24 seconds in a 120-output-token test. This is one smoke check, not a language quality benchmark. The model card reports 1,924–1,929 MiB peak RSS on Pixel 8a for a 2,048-token KV cache, beyond the app's stated 1.5 GiB working budget. The model was **not integrated or shipped**. See the [model card](https://huggingface.co/litert-community/Qwen3-0.6B) and [EmbeddingGemma documentation](https://gemma.ai/models/embeddinggemma/).

## Remaining release gates

1. Human-annotate every fillable field and its section/condition across both PDFs and a held-out set. Measure precision, recall and guidance faithfulness; candidate counts cannot substitute for them.
2. Add runtime page-context retrieval and an on-device generator that passes Tamil, English, memory and latency checks on the target 4 GB phone. No accepted-document rule may be generated without a verified source.
3. Validate image-only form OCR with the actual Android ML Kit pipeline, including Indic scripts where required. The currently bundled Latin OCR does not establish Malayalam or Tamil form reading.
4. Run a real app end-to-end test on the target device, including peak memory, latency, audio, and crash checks. The phone was not connected to ADB during this run.

**Status:** useful recall and UI fixes are implemented; arbitrary-form human-quality offline guidance is **not complete**. Do not describe this build as a fully dynamic AI guide.
