# Offline model comparison for unfamiliar forms — 7 December 2026

## Decision

**Do not ship an arbitrary-form generative guide from the locally available models.** The Qwen3 0.6B candidate failed the language and factual-safety gates on the supplied PDFs. EmbeddingGemma remains a retrieval model for matching text to *reviewed* guide entries; it cannot create human guidance. For reviewed English forms, BM25 with a fuzzy tie-break is the best lightweight first-pass matcher in this narrow test. Its 17/17 result is not a generalization claim.

The app still has a generic fallback for unfamiliar forms. It should not be represented to judges or users as a verified, dynamic form expert. A follow-up product change should make unsupported or low-confidence explanations explicit rather than speak generic advice as if it were authoritative.

## Plan and offline test boundary

1. Inventory only locally available weights and runtimes. No model downloads, web searches, remote APIs, or cloud inference were used.
2. Extract selected questions from all seven supplied PDFs. Use their text layer where present and local Tesseract English OCR for the image-only passport PDF. This is a **desktop proxy**, not the app's Android ML Kit output.
3. Feed the same question labels to the current Java rule path and to Qwen3 0.6B. Test both context-rich and minimal prompts. Review whether each output identifies the field, gives the correct action, stays within the printed facts, and uses the requested English or Tamil.
4. Compare the historic EmbeddingGemma PAN retrieval result with fresh BM25 and fuzzy baselines on the same 17 historic phone OCR queries. Keep retrieval and prose generation metrics separate.

The evaluation ran inside the restricted workspace with Python socket calls blocked. The restriction was applied to the Python harness; it is **not proof of operating-system-level network isolation for arbitrary native libraries**. The scripts contain no HTTP calls and all model/PDF inputs were local. The seven blank source PDFs remain local and are not committed.

## Local inventory

| Candidate | Local artifact | Actual role | Status |
| --- | --- | --- | --- |
| EmbeddingGemma mixed precision | 179,131,736-byte TFLite | Semantic matching | Previously executed on phone for 17 PAN labels; no prose generation |
| Qwen3 0.6B dynamic INT4 | 343,490,560-byte LiteRT-LM | Text generation | Executed in this desktop sandbox |
| BM25 + fuzzy tie-break | No model weights | Lexical matching | Executed in this desktop sandbox |
| Current Java fallback | No model weights | Typed field templates | Executed in this desktop sandbox |

There were no other local instruction-model weights to compare. The no-internet constraint prevented obtaining additional model families. This is a comparison of **available** candidates, not a comprehensive survey of every model that exists.

## Results

| Path | Test set | Result | Efficiency | Interpretation |
| --- | --- | --- | --- | --- |
| Current rule guidance | 8 selected questions across all 7 PDFs | Detected 3/8 labels | No model weights | Generic wording; cannot interpret unseen form conditions |
| Qwen3 0.6B, context prompt | Same 8 questions | 8/8 nonempty outputs; **0/8 acceptable without editing** under the conservative review below | Desktop generation 2.65–10.55 s, median 4.92 s; desktop peak process working set about 719 MiB in a separate probe | Cross-field contamination, unsupported claims, and wrong output language |
| Qwen3 0.6B, minimal prompt | First 3 of the 8 | 0/3 acceptable | Desktop 6.13–15.21 s; peak about 719 MiB | Less context produced invented fields, repetition, and malformed Tamil |
| EmbeddingGemma | Historical 17 PAN OCR queries against 17 known guide entries | Top-1 17/17; top-3 17/17 | Prior phone median 684.7 ms/query, peak process PSS 316.8 MiB | Accurate on this tiny *known-form retrieval* set; exceeds the earlier 300 ms/300 MiB target and provides no prose |
| BM25 | Same historical 17 PAN queries | Top-1 16/17; top-3 17/17 | No model load; no phone timing recorded | Missed OCR typo “Ofice Address” |
| Fuzzy string similarity | Same historical 17 PAN queries | Top-1 15/17; top-3 15/17 | No model load; no phone timing recorded | Failed some long relative-name labels |
| BM25, fuzzy tie-break | Same historical 17 PAN queries | Top-1 17/17; top-3 17/17 | No model load; no phone timing recorded | Useful lightweight baseline; needs a held-out multilingual test |

**Conservative acceptance rule for generated guidance:** the answer must identify the exact field and applicant, say what to do, follow the requested language, avoid unrelated fields, and avoid any unsupported requirement. Each of the eight Qwen answers failed at least one criterion. Examples: the passport father/guardian answer was English despite a Tamil request and added an unrelated place-of-birth instruction; the learner's-licence Aadhaar answer asserted the applicant was required to apply for Aadhaar; the voter email answer told the user to tick an Aadhaar box; the Malayalam pension inputs produced unusable text. See `qwen_offline_probe.json` for every raw output.

The pension PDFs' extracted Malayalam text is visibly corrupted, and the desktop Tesseract installation has only English language data. These failures include **input decoding/OCR problems** and cannot be attributed only to the language model. The app currently bundles Latin ML Kit OCR, so those forms are not production-ready.

## Safety fix made during evaluation

The rule path treated “including surname, if any” as permission to leave the *entire* father/guardian-name field blank. The global `if any` optional cue has been removed, and a regression test now protects this case. Whether any particular field is optional must come from a scoped form rule, not a substring found anywhere in a line.

## What to build next

1. Create independent field-level ground truth for all seven PDFs and at least one held-out form, including section, condition, and evidence span. Eight selected questions cannot measure whole-form recall or accuracy.
2. Add reliable Malayalam and other needed script OCR. Confirm against Android screenshots and actual ML Kit or another bundled offline OCR engine.
3. Use BM25/fuzzy as a low-cost retrieval gate over human-reviewed guides. Evaluate EmbeddingGemma only on a held-out multilingual/noisy benchmark and invoke it when lexical confidence is low, if phone RAM/latency permit.
4. Try other generator weights **only after they are made available locally**. Require grounded English/Tamil output, explicit abstention, no invented accepted-document rules, and measured peak memory on the 4 GB phone before integration.
5. If a new form has no reviewed source and the model cannot establish meaning safely, ask the user to verify the field instead of presenting generic or fabricated guidance.

## Reproduce

- `python tools/model_eval/retrieval_baselines.py`
- `python tools/model_eval/compare_results.py`
- `python tools/tests/run_dynamic_guide_tests.py`
- `python tools/model_eval/offline_compare.py --model <local-litertlm-file> --output <local-json>` (requires local PyMuPDF and LiteRT-LM; never downloads weights)

Artifacts: `offline_model_comparison.json`, `qwen_offline_probe.json`, `qwen_minimal_probe.json`, `qwen_memory_probe.json`, and `retrieval_baselines.json`.
