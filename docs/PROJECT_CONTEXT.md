# SevaMithra — current project context

Updated **30 November 2026**. This is the current handoff for product, design, engineering, and pitch work. The [earlier plan](archive/PROJECT_CONTEXT_2026-11-27.md) is archived because its cloud dummy-document catalog and Verba speech decision have been superseded. In this file, **Decided** means agreed product behavior, **Built and tested** means observed in the Android prototype, and **Tentative / needs validation** means planned but unproven.

## 1. One-line summary and elevator pitch

**Decided — One line:** SevaMithra helps people understand and fill government application forms offline through visual highlights, multilingual voice guidance, and information read privately from their own supporting documents.

**Tentative / needs validation — 30 seconds:** A person opens a form and does not know what a field means or which document has the answer. SevaMithra reads the form on their phone, highlights one question at a time, explains it in their language, and shows a reviewed checklist of required documents. The user can add their own documents. The phone proposes values and shows a filled form for the person to check and use as a guide. Forms, identity documents, OCR text, and answers stay on the phone. The document upload, value extraction, and filled preview are the new product direction; they are not built yet.

## 2. Problem

- **Decided** — Government forms can be hard for people facing language barriers, limited digital literacy, unfamiliar document requirements, and unreliable connectivity.
- **Decided** — The user needs to understand each field, know which supporting documents are acceptable, locate the right value, and put it in the right place. A wrong document instruction or answer is harmful.
- **Tentative / needs validation** — People may rely on family, community helpers, or general AI assistants. We have no measured prevalence, cost, or completion data. Do not invent statistics.

## 3. Target users and customers

- **Decided** — Primary users are applicants in India, especially people with entry-level Android phones, intermittent connectivity, or literacy and language barriers. Target hardware is **4 GB RAM**.
- **Decided** — App guidance languages: **Tamil, Hindi, Malayalam, English, Kannada, and Telugu**. A helper or family member can use the same workflow with the applicant.
- **Tentative / needs validation** — Paying customers, partners, and distribution channels have **not yet been discussed**.

## 4. Solution and core value

- **Decided** — The user photographs or imports an application form. The app reads printed fields locally, highlights one field at a time, and gives simple captions and spoken guidance in the chosen language.
- **Decided — New direction:** For supported forms, a local **human-reviewed guide** identifies required or applicable supporting documents. Users may add their own identity and other supporting documents. The app reads those documents on-device, proposes values for matching form fields, and shows a filled-form preview for user review and manual copying or completion.
- **Decided** — The cloud/CDN catalog of dummy PAN, Aadhaar, driving-licence, and passbook illustrations is dropped from the core product. User-owned documents replace the dummy examples. The app should function without an internet connection after installation and any required offline voice setup.
- **Decided** — User forms, document images, OCR text, extracted values, and filled previews never go to a cloud service. Local-only handling reduces cloud exposure but does not automatically make stored identity documents safe; storage and deletion need a security design.

## 5. Key features

### Existing prototype

- **Built and tested** — Native Android **Java** app with image picker and bundled blank PAN Form 49A sample pages. Bundled ML Kit **Latin** OCR returns local text and bounding boxes. EmbeddingGemma through LiteRT matches selected OCR lines to 17 PAN guide field IDs. A yellow highlight marks the current printed label. Controls and field names are localized, while longer guidance opens in a captions panel.
- **Built and tested** — Android Google TTS speaks through an installed offline voice. The tested Vivo had offline English, Tamil, and Hindi voices; Malayalam, Kannada, and Telugu offline voices were absent. The six-language text guidance is bundled but still a **draft requiring review**.
- **Built and tested** — The APK has no internet permission. Clean rendered PAN pages worked in flight mode. One Mother's Name line was misclassified by the model and corrected by an explicit form rule. Three repeat analyses completed after an out-of-memory fix; no physical 4 GB phone test has passed yet. See the [stability report](testing/LOCALIZATION_AND_STABILITY_REPORT.md).

### Next supported-form workflow

- **Decided requirement; tentative implementation** — Identify an exact supported form and revision or ask the user to confirm/retake when uncertain.
- **Decided requirement; tentative implementation** — Display a checklist of required or potentially applicable supporting documents from reviewed local rules. A model must never invent accepted-document lists.
- **Decided requirement; tentative implementation** — Import supporting documents locally, read candidate values with offline OCR, and let the user inspect the source and correct mistakes.
- **Decided requirement; tentative implementation** — Propose answers with source evidence, leave uncertain fields blank, and display a reviewable filled preview.
- **Decided** — Keep a manual path: the user can use the preview to fill their form themselves. No silent submission or unreviewed autofill.

### Later or outside scope

- **Tentative / needs validation** — More form versions, more document types, regional-script OCR, editable PDF export, and resume across sessions.
- **Decided** — Eligibility decisions, legal advice, government submission, and arbitrary unknown-form autofill are outside the current scope.

## 6. User flow

1. **Decided** — Select a language and add a form by photo or local file.
2. **Tentative / needs validation** — The phone reads it and checks the supported form and revision. Unclear images or versions prompt confirmation or retake.
3. **Decided requirement** — Show a reviewed list of documents relevant to that form and situation. The user chooses which documents to add.
4. **Tentative / needs validation** — Local OCR reads each added document and displays candidate values beside their source for user correction.
5. **Decided requirement** — Highlight each form field and explain it. Propose a value only if the source-to-field mapping is reliable.
6. **Tentative / needs validation** — Show the proposed filled form for final review. The user checks it and can fill a paper or official form by looking at the preview.

```mermaid
flowchart TD
    A["Choose language and add application form"] --> B["On-device OCR and form match"]
    B --> C{"Form/revision certain?"}
    C -->|No| R["Confirm or retake"]
    R --> B
    C -->|Yes| D["Reviewed local document checklist"]
    D --> E["User adds supporting documents on phone"]
    E --> F["Local OCR extracts candidate values"]
    F --> G["Map values to fields with confidence checks"]
    G --> H["Highlight and explain each field"]
    H --> I["User reviews filled preview"]
```

## 7. How it works, in plain language

- **Decided** — A reviewed guide for each supported form version holds field meanings, applicability, supporting-document rules, and source-to-answer mappings. That guide is the authority. OCR reads text; EmbeddingGemma helps match a printed question to a known field. Neither determines legal document requirements.
- **Decided** — If the user adds a supporting document, the app reads it locally and shows a candidate answer with its source. The user can confirm, edit, or leave it blank. Wrong or uncertain values should not be placed automatically.
- **Tentative / needs validation** — A filled preview needs reliable page geometry or digital PDF fields. If a photographed form cannot be aligned safely, show guidance and candidate answers without placing them on the page.
- **Decided** — The yellow highlight must leave printed text legible. Longer explanation text belongs in the captions view so the form remains visible.

## 8. Technical architecture and stack

| Layer | Status | Role and next work |
| --- | --- | --- |
| Android UI | **Decided:** native Android. **Built:** Java prototype. **Tentative:** Kotlin/Jetpack Compose migration. | Preserve the tested workflow while planning a product architecture. Current APK is arm64-v8a only. |
| Form intake | **Built:** local image picker and sample pages. **Tentative:** CameraX, PDF rendering, and document picker. | Bound photo and page size to protect memory. |
| OCR | **Built:** bundled ML Kit Latin OCR, offline. **Tentative:** regional-script OCR. | Six-language UI does not imply six-script OCR support. |
| Matching | **Built:** EmbeddingGemma 300M sequence-256 mixed-precision TFLite via LiteRT, plus PAN-specific phrase rules. | It outputs numeric embeddings, not conversational explanations. Add confidence calibration and no-match behavior. |
| Form guide | **Built:** local 17-field PAN guide and draft text. **Tentative:** reviewed, versioned document rules and field mappings. | Required-document lists must come from approved local data. Bundle guides with app releases if full offline installation is required. |
| Document extraction | **Tentative / needs validation:** on-device OCR, document-type checks, value parsing, and user confirmation. | Link each proposal to a visible source region. |
| Filled preview | **Tentative / needs validation:** local overlay or PDF renderer with verified field geometry. | Keep values editable; leave uncertain fields blank. |
| Speech | **Decided and built:** installed offline Android Google TTS voices plus captions. | Verba was dropped because its available form is hosted. Google voice packs belong to the device TTS engine and cannot be bundled via the TTS API. |
| Sensitive storage | **Tentative / needs validation:** app-private encrypted storage, explicit deletion, backup exclusion, and minimal retention. | New document upload requires a security and privacy design before release. |
| Cloud/Firebase | **Decided:** no citizen data path to cloud; current app has no internet permission. | The earlier cloud dummy-template catalog and Firebase AI fallback are not part of the core product. |

```mermaid
flowchart LR
    subgraph Phone["Android phone — private offline workflow"]
        A["User's application form"] --> O["Local OCR"]
        S["User's supporting documents"] --> O
        O --> M["Local matching"]
        R["Reviewed bundled rules"] --> M
        M --> P["Proposed field values"]
        P --> V["User review and filled preview"]
        M --> H["Highlights and captions"]
        H --> T["Installed offline voice"]
    end
```

## 9. Differentiation and competitors

- **Decided** — The comparison previously discussed was general AI chatbots and **Live with Gemini**. The intended distinction is a form-specific workflow with reviewed rules, local processing of private documents, and field-by-field visual and spoken help.
- **Tentative / needs validation** — No competitor survey or comparative study has been done. Do not make unsupported claims about competitors' privacy or offline behavior.

## 10. Business model and monetization

**Tentative / needs validation — Not yet discussed.** No price, paying customer, partner, or distribution plan has been chosen. The cost of reviewing and maintaining form rules should be considered.

## 11. Roadmap and implementation plan

**Tentative / needs validation** — No agreed phase durations. The target is a complete, reliable product, not a deadline-shortened demo.

| Phase | Done when |
| --- | --- |
| 1. Reviewed form package | An exact official form/revision has approved field meanings, document rules, and source-to-field mappings. |
| 2. Private document intake | Local import, bounded OCR, and correction work on representative clean and poor photos without data leaving the device. |
| 3. Safe field proposals | Supported values have visible sources; wrong or ambiguous values remain blank in held-out tests. |
| 4. Filled preview and guidance | The preview is correctly aligned, editable/reviewable, and synchronized with field highlights, captions, and offline speech. |
| 5. Release validation | A physical 4 GB phone passes peak-memory, repeated-use, photo-quality, language, privacy, and form-review gates. |

## 12. Risks and challenges

- **Decided** — Incorrect accepted-document rules or field placement can harm users. Use versioned human review, source attribution, confidence checks, blank-on-uncertainty behavior, and final user approval.
- **Tentative / needs validation** — Glare, blur, regional scripts, document variants, and damaged cards can break OCR. Test consented or fictional examples; never place real identity data in Git.
- **Tentative / needs validation** — On-device data can still leak through backups, screenshots, temporary files, logs, or a compromised phone. Define retention, encryption, and deletion before shipping upload.
- **Built and observed** — The prototype had Java-heap out-of-memory crashes. Reuse and bounded input improved stability on the Vivo, but do not prove 4 GB performance.
- **Tentative / needs validation** — The tested Vivo lacked offline Malayalam, Kannada, and Telugu Google voices. Voice availability must be checked per device.
- **Tentative / needs validation** — The prototype's PAN-specific filter cannot safely fill arbitrary forms.

## 13. Decisions log

| Status | Decision | Superseded option or reason |
| --- | --- | --- |
| **Decided** | Private form and document processing stays on the phone. | Cloud inference or upload of citizen documents is outside the core flow. |
| **Decided** | Use user-provided supporting documents for proposals. | The dummy-document cloud/CDN catalog was dropped. |
| **Decided** | Use reviewed local rules for document requirements. | A model must not invent accepted-document lists. |
| **Decided** | EmbeddingGemma matches known fields only. | It cannot be persona-prompted to generate guidance text. |
| **Decided** | Use installed offline Google TTS and captions. | Hosted Verba is not a standalone offline Android voice engine. |
| **Decided** | Show a filled preview for human review. | Silent autofill and submission are not accepted. |
| **Tentative / needs validation** | Keep the Java prototype while evaluating a Kotlin/Compose migration. | Kotlin/Compose was selected earlier; the current working app is Java. |

## 14. Open questions and assumptions

- **Tentative / needs validation** — Which exact official form and revision will be the first complete supported form? Who reviews its document rules and changes?
- **Tentative / needs validation** — Which user documents are recognized first? How are missing, conflicting, and low-confidence values handled?
- **Tentative / needs validation** — Does “filled document” mean a preview overlay on a photo, a local editable PDF, or an answer sheet? The current requirement is a reviewable filled preview; export is undecided.
- **Tentative / needs validation** — How long are uploaded identity documents retained? Should the default be delete-on-exit or opt-in encrypted resume? How are backup and screenshots controlled?
- **Tentative / needs validation** — Which OCR and offline voice packages work on the target 4 GB devices for all six languages?
- **Tentative / needs validation** — If pursuing a specific hackathon track, check its current rules separately. Do not imply the offline product meets any cloud/hybrid requirement without a tested, privacy-safe feature.

## 15. Glossary

| Term | Meaning |
| --- | --- |
| **OCR** | On-device recognition of printed text and its position. |
| **EmbeddingGemma** | On-device numeric text embedding model used to match known fields; it does not write explanations. |
| **Reviewed form guide** | Versioned local field meanings, document rules, source mappings, and guidance approved by people. |
| **Supporting document** | A user-provided identity or other document that may contain a form answer. |
| **Field proposal** | A possible answer shown with its source for confirmation. |
| **Filled preview** | A local rendering of proposed answers on the application for checking and copying. |
| **TTS** | Text-to-speech through a voice installed in Android's speech engine. |

## 16. Suggested pitch deck outline

| Slide | Message | Visual |
| --- | --- | --- |
| 1. Promise | The one-line summary and primary user. | Phone, form, and voice cue. |
| 2. Problem | Confusing field, document uncertainty, and language barrier. | One example field. |
| 3. Tested prototype | Form upload, yellow highlight, captions, and offline speech. | Real app screenshots; label tested scope. |
| 4. Planned document flow | Reviewed checklist, private scan, field proposal, filled preview. | The user-flow diagram above; label planned. |
| 5. Privacy boundary | Citizen content remains on phone. | The architecture diagram above. |
| 6. Safety | Reviewed rules, source evidence, uncertainty, and user confirmation. | Source → proposal → review. |
| 7. Roadmap | What has passed and what needs 4 GB/photo/language validation. | Milestone strip. |

## Gaps to fill before pitching

- [ ] Choose and review the first official form and accepted-document rules.
- [ ] Decide first supported source documents and filled-preview format.
- [ ] Use a fictional demo; do not put real identity documents in slides or Git.
- [ ] Test extraction and field proposals before calling them working features.
- [ ] Measure the complete flow on a physical 4 GB phone and confirm six-language offline speech.
