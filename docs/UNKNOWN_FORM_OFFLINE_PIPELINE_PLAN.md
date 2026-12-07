# Unknown-form offline guidance: implementation plan

## Outcome

Preserve reviewed exact-form guidance. For a previously unknown document, read every page locally, identify candidate questions and their nearby context, retrieve trusted local facts where available, and speak evidence-backed English or Tamil guidance. Never claim that all fields or official document rules are understood without evidence.

## Inputs and baseline

- `sample_docs/PASSPORT_FORM.pdf`: five image-only pages; OCR is mandatory. It contains old form wording, so no current eligibility or accepted-document claim may be inferred from its date or appearance.
- `sample_docs/learner's license.pdf`: six pages with an extractable PDF text layer. It includes service selection, applicant details, conditional sections, declarations, and an annexure. An exact text layer should be used where available, with OCR as fallback.
- Maintain a held-out set beyond these two documents. Avoid tuning only to their phrases.

## Stages

1. **Capture and page text**: render one page at a time. Use native PDF text plus coordinates if accessible, else bundled ML Kit OCR. Do not upload or persist photos/OCR outside app-private temporary memory.
2. **Field candidates**: group OCR spans into sections and questions. Retain long question lines, checkbox options and numbered prompts. Exclude office-only regions and document instructions from the list of fields, while retaining their text as context. Detect repeated field names separately by region and section.
3. **Semantic interpretation**: a small on-device instruction model converts one candidate and nearby evidence into a strict typed record (`question`, `answer_kind`, `condition`, `source_span`, `confidence`). Validate that each source span exists; permit an explicit unknown result. Gemma 3 270M LiteRT weights require authenticated, restricted Hugging Face access, so the first openly downloadable candidate is Qwen3 0.6B INT4 with LiteRT-LM. Its published CPU peak memory may exceed our whole-app budget; it must pass a measured device gate before shipping. Do not substitute an unaudited model silently.
4. **Local retrieval**: EmbeddingGemma retrieves reviewed field guidance and form-specific official rules from a versioned, app-private local pack. A high-scoring semantic match is not itself evidence of a legal rule. When no reviewed rule applies, use only the uploaded form's explicit wording.
5. **Guidance**: compose a field-specific English/Tamil instruction from the validated record and evidence. Optional local LLM rephrasing must pass fact-preservation tests; the app cannot name accepted documents without source. Highlight the original field span; speak only the approved text.
6. **Memory**: OCR, embedding, generation, and TTS run serially. Release one model before loading the next; cache only field records and approved text in app-private storage.

## Verification gates

- Annotate every field and instruction on both sample PDFs and a separate held-out set.
- Measure field-candidate recall, semantic field accuracy, supporting-evidence coverage, false accepted-document claims, Tamil intelligibility, page latency, peak process RAM, and crashes.
- No fixed confidence score: calibrate thresholds against held-out examples and expose unknown states.
- Run script tests and Android build first; perform a real 4 GB phone test before claiming production readiness.

## Current task status

The first runtime field-recall and captions fixes are implemented. See `docs/testing/unknown_form_result_2026-12-07.md` for measured desktop coverage and remaining release gates. A language model or OCR component is not considered integrated merely because it appears in the plan.
