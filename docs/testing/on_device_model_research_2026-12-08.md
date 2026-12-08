# Offline guidance model selection, 8 December 2026

## Decision

No tested general-purpose model is ready to generate authoritative, human-like guidance for arbitrary government forms on the 4 GB target phone. The exact model to **prototype next** is **Qwen3-1.7B-Instruct, Q3_K_M GGUF, llama.cpp Android CPU**, using a 1,024-token context and short outputs. This is a research candidate, not an approved replacement for the reviewed guide. Its approximately 1.073 GB weight file leaves little room inside the assumed 1.5 GB whole-app budget; peak Android memory, speed, Tamil quality, and factuality still require measurement. Do not route accepted-document rules or legal decisions through it.

The production architecture remains: local OCR → field/section detection → retrieve a reviewed, versioned local guide → show and speak reviewed guidance. An optional LLM may rephrase only retrieved facts after validation. For unknown forms, show the identified field text and ask for review where the app has no verified guidance; avoid invented instructions.

## What was actually tested

All prompts, PDFs, and outputs remained on the PC. The evaluator blocks Python socket connections during inference. No phone was connected for this run. Local weights and runtime binaries are outside the repository.

| Model | Local runtime | Test | Result | Peak memory |
| --- | --- | --- | --- | --- |
| Qwen3-0.6B INT4 | LiteRT-LM | Earlier eight-case comparison | Weak Tamil and unsafe/generic answers; see prior report | Not remeasured here |
| Qwen3.5-0.8B mixed48 | LiteRT-LM 0.20.1 | 14 field questions from seven local PDFs | Six of seven Tamil requests produced zero Tamil letters; one Tamil-script answer was unusable. Several English answers inferred unsupported meanings or requirements. | 744.9 MiB peak desktop working set (measured, not Android PSS) |
| Minmini-1B IQ4_XS | llama.cpp `b13043` CPU | Three minimal prompts plus one focused prompt | Tamil fragment, prompt repetition, and one English answer that says to write the field label instead of the Aadhaar number. Focused prompt did not yield an answer. | 1,142.6 MiB peak desktop working set for focused case (measured, not Android PSS) |

Qwen3.5-0.8B: exact weight `Qwen3.5-0.8B_mixed48_h1024.litertlm`, 486,539,264 bytes, SHA-256 `61C65DBCAA86461184DF1B60A82941C5D3E65FB535411D1B2192CCF222E98B35`. Desktop median generation time across 14 cases: 4.55 s. The primary raw outputs are in `qwen35_all_forms.json`.

Minmini-1B: exact weight `minmini-1b-IQ4_XS.gguf`, 722,640,672 bytes, SHA-256 `DEAEF449672BD6D9BACE4112EECD1433B80FD869FB8BE903E260B844ECA13D25`. The three-prompt raw outputs are in `minmini_minimal_3.json`. Its quantization was described by its publisher as optimized mainly for Tamil-to-English translation. The tests do not prove that the base model itself cannot be adapted; they do show this build and prompting are not suitable as shipped guidance.

These are **small diagnostic sets**, not a calibrated accuracy benchmark. They are sufficient to reject the tested models for unsupervised user guidance, not sufficient to establish population-level accuracy.

## Why Qwen3-1.7B Q3_K_M is the next candidate

It is a larger multilingual instruction model with an Android-capable llama.cpp runtime. The published Q3_K_M GGUF is approximately 1.073 GB. That file size is **not peak RAM**. On a phone with only around 1.5 GB available to the whole app, it is a high-risk fit once OCR, TTS, UI, KV cache, and runtime overhead are included. The alternative Q4_K_M is approximately 1.282 GB and has even less headroom. This exact model has **not yet been downloaded, run on the forms, or measured on the phone**; selection is a next test, not an accuracy claim.

If it fails the RAM or language gate, the workable route is a small task-specific model or classifier trained on reviewed field/section examples, plus reviewed guidance text. Fine-tuning can improve the narrow form task but cannot make an unreviewed model reliably know current accepted-document rules.

## Release gates before integration

1. Run at least 50 held-out photographed form fields across English, Tamil, Hindi, Malayalam, Telugu, and Kannada, including forms absent from development data. Keep field IDs and accepted-document rules reviewed by humans.
2. Record correct field identification, action correctness, unsupported claims, target-language quality, abstention, and missing-field rate separately. A generated answer that mentions a wrong required document is a hard fail.
3. Measure peak **Android PSS**, time to first token, full answer time, OCR and TTS overlap, crashes, and thermals on the actual 4 GB Vivo T3 5G. Reject if the whole app exceeds its working budget or Android kills it.
4. Keep only outputs that cite the retrieved local guide fact and pass deterministic checks. No confident match means abstain or request user review.

## Sources

- [Qwen3-1.7B GGUF files and quantized sizes](https://huggingface.co/tensorblock/Qwen_Qwen3-1.7B-GGUF)
- [Qwen3.5-0.8B model card and license](https://huggingface.co/Qwen/Qwen3.5-0.8B)
- [LiteRT Qwen3.5-0.8B artifact and device claims](https://huggingface.co/litert-community/Qwen3.5-0.8B)
- [Minmini-1B model card](https://huggingface.co/Felamity-Technologies/Minmini-1B)
- [Minmini-1B IQ4_XS artifact](https://huggingface.co/Docglasses-AI/minmini-1b-gguf)
- [llama.cpp Android integration](https://github.com/ggml-org/llama.cpp/blob/master/docs/android.md)
- [Gemma 3n E2B memory description](https://gemma.ai/models/gemma-3n/)
