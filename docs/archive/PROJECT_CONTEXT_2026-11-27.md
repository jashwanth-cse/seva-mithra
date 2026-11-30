# SevaMithra — Project context for the pitch team

**Decided** — The project name is **SevaMithra**. This handoff describes the product as of **27 November 2026**. A decision describes intended product behavior or a selected technology. It does not imply that the app is built or tested.

**Tentative / needs validation** — The project is at the planning and ideation stage. Treat the walkthrough as illustrative and performance, impact, and catalog coverage as goals. The user verified that the selected voice model runs offline. An end-to-end app result on a physical 4 GB Android phone has yet to be established.

## 1. One-line summary and 30-second elevator pitch

**Decided — One-line summary**

> SevaMithra shows people where to find the right information on a supporting document and where to enter it on their own government form, with spoken guidance that works offline after setup.

30-second pitch draft:

> Imagine filling out a government form that asks for your driving licence number. Where is that number on your licence, and which box does it go in? SevaMithra highlights the number’s location on a dummy licence, highlights the box on the form you photographed, and talks you through the step in Tamil, Hindi, Malayalam, or English. We’re designing it for 4 GB Android phones and unreliable internet. After setup, the guidance works offline for supported forms, and your photo and personal details stay on your phone.

## 2. Problem

- **Decided** — The project addresses difficulty completing government application forms in India. The initial audience includes people in rural areas with entry-level Android phones, intermittent connectivity, limited digital literacy, or difficulty reading the language of the form.
- **Decided** — The central task is concrete. An applicant has to understand what a field asks for, find the corresponding value on a supporting document, and enter it in the correct place. Form revisions can also move fields. Incorrect guidance can lead to an incorrectly completed application.
- **Tentative / needs validation** — The conversation framed a family member, community helper, or other person sitting beside the applicant as a way to get guidance today. General AI assistants are another alternative discussed. How often people use any of these approaches, what they struggle with most, and how much time or effort it takes are **Not yet discussed** with supporting evidence. Gather real observations before making prevalence, cost, or outcome claims.

## 3. Target users / customers

| Status | Segment | Need |
| --- | --- | --- |
| **Decided** | Primary users are applicants in India, initially with a focus on people in rural areas using entry-level Android phones. | Understand unfamiliar forms and find the right information even with intermittent connectivity. |
| **Decided** | Applicants who prefer Tamil, Hindi, Malayalam, or English for guidance. | Hear simple, friendly explanations in their chosen language. Guidance language is independent of the language printed on the form. |
| **Decided** | Family members or community helpers assisting an applicant are secondary users. | Follow the same step-by-step instructions while the applicant controls the document and session. |
| **Tentative / needs validation** | Paying customers, institutional buyers, and partner organizations. | **Not yet discussed.** Identify these separately from the people using the app if the deck requires an adoption or funding plan. |

## 4. Solution

- **Decided** — SevaMithra is a native Android voice and visual guide for a reviewed catalog of government application forms. A user photographs or imports a form. The app identifies the form and revision on the device and locates the current field on the user’s own photo or imported page.
- **Decided** — When a field needs a value from a supporting document, the app shows a clearly labeled dummy example from the catalog. It highlights the **source** on the dummy document and the **destination** on the user’s form. One natural instruction explains both. The applicant looks at their own corresponding document and enters the value themselves.
- **Decided** — Public blank application templates, dummy examples, and reviewed instructions can be published in the cloud and cached. User photos, imported forms, text extracted from them, and entered values stay on the device. Supported guidance works offline once the required assets are available.
- **Decided** — The core value is helping someone act on a specific field independently by combining speech with two synchronized visual cues. A supported experience is based on reviewed templates and instructions. The product guides completion and leaves eligibility decisions and application submission to the relevant authority and user.

## 5. Key features

### MVP

| Status | Feature |
| --- | --- |
| **Decided** | Photograph a paper form or import a locally available image or PDF. Process pages locally with bounded memory use. |
| **Decided** | Identify a supported form and revision from its printed cues. Ask for confirmation, offer template selection, or request a retake when uncertain. |
| **Decided** | Highlight the current destination field directly on the user's uploaded form after local page alignment. Show a labeled blank reference when the version is confirmed and the uploaded page needs adjustment. |
| **Decided** | Show a source highlight on a dummy PAN card, Aadhaar card, driving licence, or bank passbook when that document provides the required value. The initial forms and document variants to publish still need selection. |
| **Decided** | Speak reviewed field instructions in Tamil, Hindi, Malayalam, and English. Keep the experience usable with visible text and repeat, back, and next controls. Use reviewed audio clips as the offline fallback for live synthesis. |
| **Decided** | Cache the relevant templates and guidance for offline use. Keep citizen documents and OCR results out of cloud inference, storage, analytics, crash reports, and logs. |
| **Tentative / needs validation** | Add a separate public-template explanation feature using Firebase AI Logic hybrid inference for #BuildHybridAI, if we pursue the official entry. See sections 8 and 16. |

### Later phases or open scope

- **Tentative / needs validation** — Expand to more reviewed forms, revisions, and supporting document layouts. Add regional OCR packs as the catalog requires them.
- **Tentative / needs validation** — Decide whether users can resume private sessions across app restarts and what progress data to retain.
- **Tentative / needs validation** — Voice questions and offline speech recognition are open product choices. The baseline uses speech output and on-screen navigation. Earlier real-time voice translation was an idea explored before the team settled on SevaMithra.
- **Decided** — The planned scope covers reviewed forms. Arbitrary unreviewed form interpretation, eligibility decisions, and government submission are outside the MVP.

## 6. User flow

1. **Decided** — The user selects a guidance language and photographs or imports the application form. The app checks whether the image is usable.
2. **Decided** — The phone reads the printed text and looks for a matching form and revision in the installed catalog. If needed, the user compares candidate templates or retakes the photo.
3. **Decided** — Once the version and alignment are reliable, the app highlights the destination field on the user’s uploaded page.
4. **Decided** — For a field that needs supporting information, the app opens a dummy example and highlights the source region. The user locates the corresponding value on their own document.
5. **Decided** — The app speaks a reviewed instruction and shows it as text. The user fills in the value, then repeats the instruction, moves back, or continues.

**Decided — Illustrative driving licence walkthrough**

> “டிரைவிங் லைசென்ஸ்ல இங்க ஒரு நம்பர் இருக்கும். அதுதான் உங்க லைசென்ஸ் நம்பர். அதை இந்தப் படிவத்துல காட்டுற இடத்துல எழுதுங்க.”

In English, the instruction says that the number in the highlighted spot on the driving licence is the licence number, and asks the user to write it in the highlighted spot on the form. Use a fictional licence and application in pitch visuals.

```mermaid
flowchart TD
    A["Choose language and capture or import form"] --> B["Read and match form on phone"]
    B --> C{"Version and alignment reliable?"}
    C -->|Yes| D["Highlight destination on uploaded form"]
    C -->|Unclear version| E["Ask user to compare likely templates"]
    C -->|Poor image or alignment| F["Adjust or retake photo"]
    E --> B
    F --> B
    D --> G{"Supporting document needed?"}
    G -->|Yes| H["Highlight source on dummy document"]
    G -->|No| I["Speak and display the step"]
    H --> I
    I --> J["User fills field, repeats, or moves on"]
```

## 7. How it works

- **Decided** — The catalog holds two kinds of templates. A **blank application template** tells the app where each destination field belongs. A **dummy supporting document** shows where a number or other value usually appears on a card, licence, or passbook. Reviewers link the two locations when preparing a field.
- **Decided** — The phone reads the photo’s printed text, checks it against known forms, and checks how the reviewed page lines up with the photograph. This lets the app draw the right box even when the two pages appear at different sizes. Where alignment or identification is unreliable, the guide asks for help from the user.
- **Decided** — A single step controls the two highlights, the on-screen words, and the voice. The app reads reviewed instructions with the selected offline voice model. The choice of spoken language can differ from the printed language.
- **Decided** — The cloud publishes shared reference material. The phone downloads the packs it needs ahead of time and handles the applicant’s form privately during the session.
- **Tentative / needs validation** — A separate optional explanation could use Firebase AI Logic with a term from a public blank template as input. This would complement the reviewed instructions while preserving the same privacy boundary.

## 8. Technical architecture & tech stack

The Android app uses independently testable modules with clear handoffs. Separately operated cloud components can support catalog preparation and publishing where useful. The citizen flow runs locally after setup.

| Layer | Status and technology | Purpose and rationale |
| --- | --- | --- |
| App and UI | **Decided** — Kotlin, native Android, Jetpack Compose. **Tentative / needs validation** — Android 6.0 / API 23 is the proposed floor. | The project selected a native Android stack and later chose Compose over Android Views. Compose renders the page, field overlays, and playback controls. Confirm the full dependency set against the proposed Android floor. |
| Capture and import | **Decided** — CameraX, Android Photo Picker, Storage Access Framework, and `PdfRenderer` are the documented baseline. **Tentative / needs validation** — ML Kit Document Scanner is optional. | CameraX supports the local still-photo path. The picker and document framework provide access to selected files. Render one PDF page at a time. The scanner can improve capture where its Play services assets are available. |
| OCR | **Decided** — Bundled ML Kit Text Recognition v2 Latin and Devanagari for printed English and Hindi as the baseline. **Tentative / needs validation** — Tamil `ta_PP-OCRv5_mobile_rec` versus Tesseract `tessdata_fast`, and Tesseract `mal` for Malayalam. | Bundled OCR keeps recognition available after installation. Paddle’s Tamil recognizer is listed at 7.5 MB before detector and runtime. Its documented ONNX Runtime Android demo uses API 26, so verify compatibility with the app floor before adopting it. Printed-script support depends on actual form benchmarks. |
| Form matching | **Decided** — Exact form codes and version signals, local title matching, and an uncertainty path. **Tentative / needs validation** — EmbeddingGemma 2 Text (270M) via LiteRT-LM on CPU. | Read OCR text and rank known local templates when simple matching needs help. The published model file is 165 MB. Precompute public catalog vectors if the model passes testing. A similarity score suggests candidates. Exact evidence or user verification is still needed for ambiguous revisions. |
| Alignment and highlights | **Decided** — Use reviewed field coordinates and draw the destination overlay on the upload in Compose. **Tentative / needs validation** — Local alignment method. OpenCV feature matching and homography are candidates from earlier planning. | Map boxes from a confirmed reference page to the photographed page, accounting for rotation, scale, and camera angle. Source boxes are annotations on dummy examples. Test overlay error and memory use on 4 GB phones. |
| Catalog and storage | **Decided** — Versioned cloud catalog with local packs. **Tentative / needs validation** — GCS for admin source assets, static HTTPS delivery, and Room/SQLite for local metadata or progress. | Publish only approved public or dummy content. Use revision IDs, field links, and integrity checks. Pick a publishing and rollback workflow. The citizen app can open the installed catalog without a login or live sync. |
| Guidance | **Decided** — Reviewed scripts and predictable local navigation. | The app can advance or repeat a field without calling a text generator. A reviewed field ID connects the destination, any supporting document source region, and the instruction. |
| Speech | **Decided** — SuryaTK’s Verba-TTS-Indic-Zero for offline synthesis, with reviewed compressed audio fallback. **Tentative / needs validation** — Android runtime, packaging and distribution terms, device performance, and voice quality. | Covers all four guidance languages. The author reports 1.8 million parameters, a 7.6 MB model, 24 voices overall, and 16 kHz output. The owner confirmed offline operation. Storage size alone does not establish Android latency or RAM use. [Author’s project page](https://suryatk.in/work/verba-tts) |
| Firebase and publishing assistance | **Decided** — Firebase AI Logic is allowed for public catalog content. **Tentative / needs validation** — Demonstrate an optional public-template explanation using Gemini Nano 4 on a supported Android device with Gemini cloud fallback for the same public prompt. | EmbeddingGemma runs separately through LiteRT-LM. The Firebase hybrid feature uses the SDK’s supported local model. Using the cloud catalog or a cloud-only call by itself leaves the competition’s hybrid requirement unaddressed. [Firebase Android hybrid guide](https://firebase.google.com/docs/ai-logic/hybrid/android/get-started) |
| Evaluation and diagnostics | **Decided** — Check the private flow on physical 4 GB Android hardware in airplane mode. **Tentative / needs validation** — Numerical release gates and whether to use limited remote reporting. | Measure correctness, time, peak memory, and storage. Verify that app requests, logs, backups, and diagnostics exclude private session content. An emulator can help with functional checks. |

**Decided — Private and public data paths.** Dashed arrows show the **Tentative / needs validation** hackathon feature.

```mermaid
flowchart TB
    subgraph Cloud["Cloud — public and dummy assets"]
        P["Blank forms and dummy supporting documents"] --> R["Human review and versioned field annotations"]
        R --> CAT["Published template packs and reviewed scripts"]
        F["Firebase AI Logic cloud inference for public prompts"]
    end
    subgraph Phone["Android phone — private form processing"]
        U["User photo or imported form"] --> O["Local image or PDF processing and OCR"]
        O --> M["Local form and version matching"]
        M --> L["Local page alignment"]
        C["Cached template packs and field maps"] --> M
        C --> L
        L --> H["Compose destination highlight on user form"]
        C --> S["Compose source highlight on dummy example"]
        H --> G["Current field guidance"]
        S --> G
        G --> V["Offline Verba speech or reviewed audio"]
        C -.-> N["Optional public-template explanation"]
        N -.-> A["Gemini Nano 4 via Firebase AI Logic on supported devices"]
    end
    CAT -->|"Download reviewed packs"| C
    N -.->|"Public template content only"| F
```

### Florence-2 on Android evaluation

**Tentative / needs validation (28 November 2026)** — Evaluate Microsoft `Florence-2-base` with an INT8 ONNX export as an optional on-device OCR and text localization engine. The model supports `OCR_WITH_REGION`, which produces recognized text and quadrilateral regions. Use that output to propose printed-text anchors for form matching or alignment. Keep exact revision checks and reviewed template coordinates for blank destination fields. [Microsoft model card](https://huggingface.co/microsoft/Florence-2-base) · [Florence-2 task documentation](https://huggingface.co/docs/transformers/model_doc/florence2)

- **Tentative / needs validation** — Start with ONNX Runtime Mobile on CPU. The community INT8 vision encoder, text encoder, token embeddings, and merged decoder total about 275 MB on disk before the runtime and tokenizer. Verify the exact artifact and quantization scheme. An INT8 filename does not establish that the export uses static, calibration-based quantization. Compare static INT8 with the available INT8 export only if useful. Include image preprocessing, sequence decoding, and region parsing in the Android test. [Community exports](https://huggingface.co/onnx-community/Florence-2-base/tree/main/onnx) · [ONNX Runtime quantization](https://onnxruntime.ai/docs/performance/model-optimizations/quantization.html)
- **Decided benchmark approach** — Treat NNAPI as an optional comparison. It requires API 27 and Android deprecated it in Android 15. Check which operators it actually runs and measure total latency, since graph partitions may still run on CPU. The app's proposed API 23 baseline needs a working local path. [Android NNAPI guide](https://developer.android.com/ndk/guides/neuralnetworks/) · [ONNX Runtime mobile guide](https://onnxruntime.ai/docs/tutorials/mobile/)
- **Tentative / needs validation** — Compare against the existing local OCR baseline on the same public blank or synthetic English, Hindi, Tamil, Malayalam, and mixed-script forms. Measure cold load, capture-to-highlight latency, peak process RAM, installed size, exact form and revision matches, text region accuracy, and final overlay error. Include blur, skew, and ambiguous revisions on a physical 4 GB phone in airplane mode. Use the Vivo T3 5G for an additional test. Keep the existing OCR baseline until the new engine demonstrates a useful improvement.

**Desktop smoke test passed** — The community all-INT8 export recognized the expected title, form ID, revision and field label on a synthetic English form using cached weights and CPU inference. Native Android and multilingual tests are pending. See [the standalone evaluation guide](florence-eval/README.md).

## 9. Differentiation / competitors

- **Decided** — The comparison discussed was with general AI chatbots and **Live with Gemini**, which the conversation used as an example of general visual AI assistance. SevaMithra’s pitch is the specific form workflow with reviewed field mappings, two visual highlights tied to one spoken instruction, and private offline operation after setup.
- **Tentative / needs validation** — Comparative performance, a named competitor survey, and alternatives used by actual applicants are **Not yet discussed** beyond those examples and human help. The deck should explain the product difference without making unsupported claims about competitors’ features or privacy.

## 10. Business model & monetization

**Tentative / needs validation** — **Not yet discussed.** No pricing, revenue model, or paying customer has been selected. If the deck needs a business slide, frame distribution, funding, and the cost of reviewing additional forms as questions to investigate. No cost-per-1,000-users figure has been validated. The linked Devpost event calls for the project to be available free of charge for its submission. [Devpost requirements](https://firebasehybridaihackathon.devpost.com/)

## 11. Roadmap & implementation plan

**Tentative / needs validation** — Phase durations are **Not yet discussed** as agreed estimates. The sequence below is proposed for a solo developer or small team. The build was explicitly scoped as a full functional product rather than shortened to fit the hackathon deadline. Estimate each phase after the first supported form, the device matrix, and integration effort are known.

| Phase | Modules | Milestone and done check |
| --- | --- | --- |
| 1. Define content and walkthrough | 02, 03, 04 | Approve a sample narrative for the pitch. Later, choose the first official form and revision, annotate it and its dummy source examples, and review the four scripts. Done when each applicable field has a verified source-to-destination link. |
| 2. Build the private intake path | 01, 02 | Connect capture or import, local OCR, and form/version matching. Done when representative clean, skewed, and unclear fixtures produce correct results or safe uncertainty. |
| 3. Build the complete guided session | 02, 04, 05, 06 | Add local page alignment, both highlights, voice, navigation, and local packs. Done when an applicant can follow a supported form in airplane mode on a physical 4 GB phone and both highlights stay synchronized with the spoken step. |
| 4. Publish and evaluate | 03, 06, 07 | Publish reviewed packs, test updates and rollback, and verify privacy, accessibility, and performance. Done when release checks pass on the target hardware and content reviewers approve the supported forms. |
| 5. Grow coverage | 03–07 | Test with first-time applicants and native speakers. Expand the reviewed catalog and consider saved progress or voice questions as evidence warrants. |
| Hackathon integration, if pursued | 03, 04, 07 | Build and demonstrate the separate public-data Firebase hybrid feature. Verify on-device Gemini Nano 4 on supported hardware and the cloud branch, and prepare the official demo and repository. |

**Decided — Build reporting.** Implementation begins after approval. After each build phase, report files changed, exact run and test commands, pass or fail against the done check, and assumptions or open questions.

## 12. Risks & challenges

| Status | Risk | Mitigation or validation |
| --- | --- | --- |
| **Decided** | Wrong form revision, wrong destination, or outdated source layout could mislead the user. | Review and version assets. Require reliable local matching and alignment. Ask for a retake or version confirmation where needed. Test similar revisions and supporting-document variants. |
| **Decided** | Blurry photos, cropped pages, low light, or skew can degrade OCR and alignment. | Check image quality, process one bounded page at a time, and offer adjustment or capture again. |
| **Decided** | Private information could leak through cloud prompts, logs, crash reports, analytics, temp files, or backup. | Keep private processing on the device, avoid logging or retaining sensitive values, remove app-owned temporary data, and test the data boundaries. Privacy law obligations for public release still need review. |
| **Tentative / needs validation** | Four GB phones can run out of memory when OCR, rendering, models, and speech overlap. | Test peak memory and latency on real hardware. Use exact matching first, make the model conditional, and profile the entire offline flow. |
| **Tentative / needs validation** | Speech may sound robotic or mispronounce numbers and mixed-language terms. | Have native speakers review warmth, exact meaning, dates, digits, acronyms, and required versus optional wording. Keep reviewed audio available. |
| **Tentative / needs validation** | Model redistribution and native runtime support may affect shipping. | Record the exact Verba build, integration details, and distribution terms. Verify candidate OCR and embedding runtimes on the supported device tiers. |
| **Tentative / needs validation** | User demand and ease of completion have yet to be demonstrated. Catalog creation may take meaningful reviewer effort. | Observe first-time applicants using sample forms. Measure completion, time or help needed, voice comprehension, and the effort to publish a new reviewed form. |
| **Tentative / needs validation** | A deck or separate cloud-only Firebase feature may miss the linked hackathon’s submission requirements. | Confirm which ideation brief applies. For an official entry, demonstrate Firebase AI Logic hybrid behavior with public inputs and prepare the working-project deliverables. |

## 13. Decisions log

| Status | Decision | Alternatives and rationale |
| --- | --- | --- |
| **Decided** | Focus on voice and visual form guidance. | Real-time voice translation was explored earlier. The chosen problem is helping someone complete an application field by field. |
| **Decided** | Native Kotlin and Jetpack Compose on a physical 4 GB Android target. | TypeScript and Android Views were discussed earlier. The selected platform is native Android. Firebase or Nano eligibility is a separate requirement from platform choice. |
| **Decided** | Keep citizen scans, OCR, and answers on the device. | Cloud fallback for scan identification was discussed and the local scan workflow was confirmed. The cloud is available for public templates. |
| **Decided** | Review field mappings once per version and publish them. | Live extraction from every template or unknown citizen form would increase runtime cost and the risk of wrong instructions. |
| **Decided** | Highlight the destination on the user’s uploaded form and the source on a dummy document. | An earlier plan treated the uploaded-page overlay as optional and used the clean template for guidance. The two-highlight walkthrough supersedes it. |
| **Decided** | Use Verba-TTS-Indic-Zero as the primary speech model. | Android system TTS was discussed earlier. Verba was locked after the owner verified offline operation, with reviewed clips available as fallback. |
| **Tentative / needs validation** | Benchmark a small text embedding model for difficult matches. | Gemma 4 E2B was removed from the required 4 GB path because the published model file is 2.58 GB and the cited memory results were from stronger hardware. EmbeddingGemma 2 Text fits ranking better and still needs testing. |
| **Tentative / needs validation** | Keep PaddleOCR-VL (0.9B) as a potential tool for preparing public templates. | Its original checkpoint is 1.92 GB, official 4 GB Android performance was unverified, and the original published language list did not include Malayalam. PP-OCRv5 Mobile is a separate, smaller Tamil OCR candidate. |
| **Decided** | Cloud catalog with downloadable local packs. | The core citizen journey uses an installed pack for offline use. Firebase storage, authentication, and live sync are optional tools for a demonstrated need. |

## 14. Open questions & assumptions

- **Tentative / needs validation** — Choose the first official form, exact revision, source, and required supporting document layouts when implementation planning needs them. The user deferred this decision for the ideation deck.
- **Tentative / needs validation** — Choose the local alignment method and when to stop, retry, or ask for confirmation. Define how the catalog handles new revisions and variations across issuers.
- **Tentative / needs validation** — Confirm Tamil and Malayalam OCR per supported form, EmbeddingGemma performance, the Android minimum, and the 4 GB device matrix. The Vivo T3 5G on Android 16 is an available additional test device from the discussion.
- **Tentative / needs validation** — Confirm Verba’s exact runtime and redistribution terms, pronunciation acceptance, and package readiness without internet.
- **Tentative / needs validation** — Decide what ships with the app versus downloads later, the publishing and rollback mechanism, and whether to retain any private progress.
- **Tentative / needs validation** — Confirm whether users need spoken questions, the pilot and measurement plan, team names and roles, and any distinct ideation-round format.
- **Tentative / needs validation** — Confirm the Firebase hybrid feature and availability of supported Android hardware for official judging if entering #BuildHybridAI. Citizen matching remains private regardless of the competition path.

## 15. Glossary

**Decided — Terms used in this project**

| Term | Meaning |
| --- | --- |
| **OCR** | Optical character recognition. It reads printed text from a photo or rendered PDF page and can return the text’s position. |
| **Blank application template** | A reviewed reference version of a form with field identifiers and destination coordinates. |
| **Dummy supporting document** | A labeled illustration with fictional data that shows where to look on a PAN card, Aadhaar card, driving licence, or passbook. |
| **Source / destination** | The location where the applicant finds the value and the box on their own application where they enter it. |
| **Page alignment** | Mapping the reviewed template positions to the corresponding positions on the user's photographed or imported page. |
| **On-device / offline after setup** | Private processing runs locally. Supported guidance works without a connection once the required packs are installed. |
| **TTS** | Text-to-speech. It turns the reviewed instruction into audio. |
| **Embedding / EmbeddingGemma** | A numeric representation of text used to compare similarities. The candidate model ranks known templates based on locally read text. |
| **GCS** | Google Cloud Storage. Proposed storage for catalog source assets. |
| **Firebase AI Logic / hybrid inference** | An SDK for supported on-device and cloud AI models. For SevaMithra’s proposed competition feature, its prompt content comes from a public template. |
| **MVP / API level** | Minimum viable product, the first complete product scope. Android API level identifies the operating system capabilities the app can depend on. |

## 16. Suggested pitch deck outline

**Tentative / needs validation — Adapt the outline to the organizer’s format.** The visual notes describe concepts the deck team can mock up.

| Slide | Story and section references | Suggested visual |
| --- | --- | --- |
| 1. SevaMithra | Present the one-line promise and introduce the two highlights. Sections 1 and 4. | Dummy driving licence with the number region highlighted beside an illustrative application with its destination box highlighted. |
| 2. Who gets stuck and why | Tell the story of an applicant with an unfamiliar form, limited connectivity, or a language barrier. Sections 2–3. | One clearly labeled example of a confusing field and a short applicant scenario. |
| 3. One field with SevaMithra | Show capture, confirmation, two highlights, and spoken guidance. Sections 5–6. | Three or four phone frames plus the Tamil quote and English translation. |
| 4. Why this design helps | Show how the app links the correct source to the exact destination, and what happens with an unclear scan. Sections 4 and 9. | Two highlighted regions connected by a line and a small retake or confirm frame. |
| 5. What stays private | Explain what happens locally and what comes from the catalog. Sections 7–8. | Simplified architecture diagram with a visible phone boundary and the one-way download of public template packs. |
| 6. Firebase hybrid feature | For #BuildHybridAI, show the proposed public-template explanation and its local and cloud branches. Sections 8, 12, and 14. | Public sample input and two runtime paths. Label the feature proposed until demonstrated. |
| 7. Feasibility and impact | Show the plan for an airplane-mode 4 GB test and the outcomes to measure. Sections 11–12. | Mock walkthrough or verified demo stills, with planned measures for accuracy, time or help needed, and voice comprehension. |
| 8. Roadmap and team | Show the first end-to-end flow, review and test, and catalog expansion. Add actual team roles when supplied. Sections 10–11 and 14. | Milestone strip and team names or roles. Add commercial information only if the round asks for it and the team has decided it. |

**Tentative / needs validation — Which event requirements apply.** The public #BuildHybridAI Devpost pages reviewed for this project list a working-project submission and initial eligibility screening. No separate deck-only ideation round was found there. If this is a separate round, use its brief, slide limit, rubric, and deadline. For the official Android submission, Devpost specifies Gemini Nano 4 through Firebase AI Logic, App Check, an English description, a public open-source repository with a runtime Firebase AI Logic call, and a public YouTube demo showing working functionality. Only the first three minutes may be evaluated. The official deadline listed is **30 November 2026, 2:00 p.m. PST**, equivalent to **1 December 2026, 3:30 a.m. IST**. The judging criteria are implementation, design, potential impact, and quality of the idea. [Devpost overview](https://firebasehybridaihackathon.devpost.com/) · [Official rules](https://firebasehybridaihackathon.devpost.com/rules)

## Gaps to fill before pitching

- [ ] **Tentative / needs validation** — Confirm the organizer’s round, deck format, and rubric, and add team names and roles.
- [ ] **Tentative / needs validation** — Prepare the fictional form and dummy driving licence visuals. Make both highlights and the spoken prompt easy to follow.
- [ ] **Tentative / needs validation** — Add a real user observation or sourced evidence if available. Label illustrative scenarios and planned results clearly.
- [ ] **Tentative / needs validation** — State the project stage accurately. Mark the 4 GB benchmark, OCR and alignment checks, and four-language voice quality as pending until measured.
- [ ] **Tentative / needs validation** — For the official Devpost entry, confirm the Firebase hybrid demonstration and supporting submission artifacts.
