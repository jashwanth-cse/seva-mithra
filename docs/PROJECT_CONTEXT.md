# SevaMithra — current project context

Updated **8 December 2026**. This is the current handoff for product, design, engineering, and pitch work. The [earlier plan](archive/PROJECT_CONTEXT_2026-11-27.md) is archived because its cloud dummy-document catalog and Verba speech decision have been superseded. In this file, **Decided** means agreed product behavior, **Built and tested** means observed in the Android prototype, and **Tentative / needs validation** means planned but unproven.

**New feature status, 8 December 2026:** A local, official-source-backed checklist is integrated for ECI Form 6 and purpose-specific Form 8. It has six-language draft labels, alternatives, and a route into existing manual field guidance. The workspace contains **seven** sample PDFs, although the new feature brief says six. Five exact PDFs have label highlights; none of the seven has fillable AcroForm fields. No current build should claim automatic form filling. See [implementation plan](DOCUMENT_ASSISTED_MVP_PLAN.md) and [official-source audit](DOCUMENT_REQUIREMENTS_AUDIT.md).

**Document intake prototype update, 8 December 2026:** The ECI checklist's assisted path now offers in-app private camera capture or local image selection for Aadhaar/PAN, conservative on-device number extraction, masked editable review, source-line highlighting, and in-memory user-confirmed values. It is **not yet phone tested** and does not fill the application. Sensitive capture/review screens block screenshots even in the demo build. Other document types, form mapping, source retention, and PDF output remain gated. See [intake validation](testing/DOCUMENT_INTAKE_VALIDATION_2026-12-08.md).

## 1. One-line summary and elevator pitch

**Decided — One line:** SevaMithra helps people understand and fill government application forms offline through visual highlights, multilingual voice guidance, and information read privately from their own supporting documents.

**Decided flow :** A person opens a form and does not know what a field means or which document has the answer. SevaMithra reads the form on their phone, highlights one field at a time, explains it in their language, and shows a reviewed checklist of required documents. The user can add their own documents. The phone proposes values and shows a filled form for the person to check and use as a guide. Forms, identity documents, OCR text, and answers stay on the phone.

**Prototype update, 3 December 2026:** The app accepts a complete PDF and renders its pages in sequence. Five exact blank PDFs have SHA-256-pinned printed-label positions and draft Tamil guidance for 85 grouped steps, with Form 8 purpose branching. This reference path is local and avoids OCR misses on those precise PDF bytes. It is not model training, proof of 100% individual-field OCR, or support for photographed/modified copies. See [five-form audit](testing/FIVE_FORM_FIELD_AUDIT_2026-12-03.md) and [implementation record](testing/FIVE_FORM_DEVICE_IMPLEMENTATION_2026-12-03.md). Human review and individual subfield expansion remain required.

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

- **Decided** — User forms, document images, OCR text, extracted values, and filled previews never go to a cloud service. SevaMithra does not upload, share, or put its copies of documents in shared storage. Android app isolation protects against ordinary third-party apps on an uncompromised phone; this is not a guarantee against a rooted phone, malicious accessibility service, or an original already held by Gallery or a cloud provider.

## 5. Key features

### Existing prototype

- **Built and tested** — Native Android **Java** app with image/PDF picker. Bundled ML Kit **Latin** OCR returns local text and bounding boxes. EmbeddingGemma through LiteRT matches printed lines to supported form guide field IDs. A yellow highlight marks the current printed label. Controls and field names are localized, while longer guidance opens in a captions panel. The bundled blank PAN pages remain historical test assets, not an actively supported form.
- **Built and tested, with a new phone check pending** — Indic Tiny TTS ONNX speech worked on the tested Vivo for all six guidance languages. English, Hindi, and Tamil models are bundled; Malayalam, Kannada, and Telugu are downloaded on first selection into app-private storage. A single vocoder is shared. The 26 active fields now have specific six-language guidance and the player has stricter completion checks; that latest change still needs a phone listening test. All translations remain **drafts requiring review**. See the [voice integration report](testing/VOICE_INTEGRATION_REPORT.md) and [cutoff diagnosis](testing/VOICE_AND_GUIDANCE_FIX_2026-12-03.md).
- **Built and tested** — The APK has Internet permission solely for optional first-use model downloads; speech inference and form guidance run locally after provisioning. The active catalog supports ECI Form 6, ECI Form 8, and UIDAI Form 1; legacy PAN Form 49A is explicitly unsupported pending review. Earlier PAN tests remain historical prototype results. See the [stability report](testing/LOCALIZATION_AND_STABILITY_REPORT.md).
- **Implemented; script tested, phone validation pending** — Unknown English-printed forms now have a conservative offline fallback: Latin OCR finds likely field labels, a local classifier assigns common field types, and the app composes English or Tamil guidance, highlights the source label, and speaks it with the installed local voice. It skips uncertain labels and never invents accepted-document lists. This is not a general-purpose LLM or arbitrary-form understanding. See the [dynamic MVP plan](DYNAMIC_OFFLINE_MVP_PLAN.md) and [test report](testing/DYNAMIC_OFFLINE_MVP_REPORT_2026-12-06.md).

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

The [full layered architecture diagram](SEVAMITHRA_ARCHITECTURE.svg) shows the current prototype path, planned product modules, on-device privacy boundary, and cross-cutting security controls. A [PNG copy](SEVAMITHRA_ARCHITECTURE.png) is available for pitch decks.

| Layer | Status | Role and next work |
| --- | --- | --- |
| Android UI | **Decided:** native Android. **Built:** Java prototype. **Tentative:** Kotlin/Jetpack Compose migration. | Preserve the tested workflow while planning a product architecture. Current APK is arm64-v8a only. |
| Form intake | **Built:** local image picker and sample pages. **Tentative:** CameraX, PDF rendering, and document picker. | Bound photo and page size to protect memory. |
| OCR | **Built:** bundled ML Kit Latin OCR, offline. **Tentative:** regional-script OCR. | Six-language UI does not imply six-script OCR support. |
| Matching | **Built:** EmbeddingGemma 300M sequence-256 mixed-precision TFLite via LiteRT, plus form-specific phrase rules. | It outputs numeric embeddings, not conversational explanations. Add confidence calibration and no-match behavior. |
| Form guide | **Built:** local guides for ECI Form 6, ECI Form 8, and UIDAI Form 1, with draft multilingual guidance. **Tentative:** expert-reviewed, versioned document rules and field mappings. | Required-document lists must come from approved local data. Legacy PAN guidance remains archived test data, not active support. |
| Document extraction | **Tentative / needs validation:** on-device OCR, document-type checks, value parsing, and user confirmation. | Link each proposal to a visible source region. |
| Filled preview | **Tentative / needs validation:** local overlay or PDF renderer with verified field geometry. | Keep values editable; leave uncertain fields blank. |
| Speech | **Decided and built:** Indic Tiny TTS ONNX models through ONNX Runtime Android, with captions. | Three languages bundled, three optional model downloads, one shared vocoder, app-private storage, and local synthesis. Verba and device-dependent Google TTS were dropped. |
| Sensitive storage | **Decided architecture; not yet built:** app-private credential-protected storage, AES-GCM encryption with a non-exportable Android Keystore key, explicit deletion, backup exclusion, and minimal retention. | New document intake must pass the security gates in Section 8a before release. |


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
        H --> T["Indic Tiny TTS local voice"]
    end
```

### 8a. Locked on-device security architecture

**Decided architecture; implementation and device validation pending.** These controls apply to application forms, supporting documents, OCR text, extracted values, and filled previews throughout their life cycle.

1. **Capture privately.** Make an in-app CameraX camera the primary path. Capture into memory or directly into private app storage; never create a copy in DCIM, Pictures, Downloads, MediaStore, or a shared temporary directory. External camera apps are not the default capture path. For existing images or PDFs, use a system picker with access only to the selected item, read it, then release access. An imported original can remain in Gallery, Downloads, or a cloud provider outside our control.
2. **Validate untrusted input.** Check the actual file format, size, image dimensions, page count, and decode limits before processing; do not trust an extension, MIME label, or provider URI alone. Bound memory use on 4 GB phones.
3. **Process locally and briefly.** Keep raw images, OCR text, and candidate values in memory only as long as needed. Bundled OCR and matching must not call a cloud service. Android isolates the app process and its RAM from ordinary apps through per-app UID and SELinux boundaries; do not expose sensitive buffers through IPC, logs, debug interfaces, or untrusted native libraries. Never put citizen data in Logcat, analytics, crash reports, notifications, clipboard, or third-party SDKs. Close streams and remove abandoned temporary files after success, error, and restart. Clearing Java/Kotlin references reduces retention but cannot guarantee every RAM copy is overwritten.
4. **Encrypt retained data.** If users choose to keep documents, store encrypted files only in Android's internal, credential-protected app-specific storage. Use AES-GCM with unique nonces and a non-exportable Android Keystore key through a reviewed implementation. Use hardware-backed keys when available, with a tested fallback for low-cost phones without StrongBox. Require biometric or device credential to reopen saved documents. Lost or invalidated keys may require re-import.
5. **Keep backups out.** Exclude documents, previews, extracted values, and encryption metadata from cloud backup and device-to-device transfer using current `dataExtractionRules` and older-version backup rules; do not rely on `allowBackup="false"` alone. Verify the behavior on the target Vivo and another phone.
6. **Protect display and actions.** Set `FLAG_SECURE` for sensitive release builds, including document and filled-preview screens, to block ordinary screenshots, screen recordings, recent-app previews, and non-secure displays. The current demo build deliberately enables screenshots and recording; use blank test forms only. On Android 12+, hide third-party overlays; reject obscured touches on sensitive controls. Keep internal app components unexported and do not expose a document provider, share action, or clipboard copy by default. Preserve necessary accessibility features while limiting exposure of full identity numbers. These controls cannot stop a rooted OS, privileged capture, or a camera pointed at the screen.
7. **Constrain speech and deletion.** Indic Tiny TTS runs locally inside the app, using app-private model files. Speak only guide instructions, never extracted PAN/Aadhaar numbers or other personal values. Current guide wording is still a draft and needs human review. Provide an explicit Delete documents action; clear in-memory references and temporary files when a session ends. For retained encrypted data, destroying its key is more reliable than assuming physical flash erasure.
8. **Harden code and model loading.** Ship a signed, nondebuggable release; bundle executable code and model assets with the app or verify any locally installed model package cryptographically before loading. Never load scripts, native libraries, or models from shared or world-writable locations. Validate imported files and use maintained decoding/OCR libraries so malformed input cannot become a code-execution path. Audit dependencies, JNI/native code, and exported components. No app-level design can guarantee secrecy after OS compromise or a vulnerability that executes code inside our process.
9. **Verify the release build.** The app now requests `INTERNET` only to install optional first-use voice packs; check that network calls carry no form, OCR, or identity data. Inspect the merged release manifest and dependencies, and test the full flow offline after voice provisioning. Test with synthetic documents for cross-app file and RAM access, screenshots, screen recording, casting, overlays, backup and transfer, Logcat leaks, malformed input, crashes, and deletion.

**Current prototype gap:** The app uses local OCR and speech but can download voice models. Private CameraX capture, encrypted retained-document storage, backup exclusions, release screen protection, overlay defenses, and runtime-hardening checks are not yet implemented. Do not ask people to store real identity documents until these controls are built and tested.

**Primary Android references:** [app sandbox](https://source.android.com/docs/security/app-sandbox), [app-specific storage](https://developer.android.com/training/data-storage), [CameraX image capture](https://developer.android.com/media/camera/camerax/take-photo), [Android Keystore](https://developer.android.com/privacy-and-security/keystore), [Auto Backup and transfer](https://developer.android.com/identity/data/autobackup), [secure sensitive activities](https://developer.android.com/security/fraud-prevention/activities), [tapjacking](https://developer.android.com/privacy-and-security/risks/tapjacking), [dynamic code loading](https://developer.android.com/privacy-and-security/risks/dynamic-code-loading), [debuggable releases](https://developer.android.com/privacy-and-security/risks/android-debuggable), and [TTS service](https://developer.android.com/reference/android/speech/tts/TextToSpeechService).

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
| 2a. Security gate before real documents | Private CameraX capture, encrypted internal retention, backup exclusions, app-wide screenshot and recording protection, process hardening, minimal logs, and explicit deletion pass the tests in Section 8a. |
| 3. Safe field proposals | Supported values have visible sources; wrong or ambiguous values remain blank in held-out tests. |
| 4. Filled preview and guidance | The preview is correctly aligned, editable/reviewable, and synchronized with field highlights, captions, and offline speech. |
| 5. Release validation | A physical 4 GB phone passes peak-memory, repeated-use, photo-quality, language, privacy, and form-review gates. |

## 12. Risks and challenges

- **Decided** — Incorrect accepted-document rules or field placement can harm users. Use versioned human review, source attribution, confidence checks, blank-on-uncertainty behavior, and final user approval.
- **Tentative / needs validation** — Glare, blur, regional scripts, document variants, and damaged cards can break OCR. Test consented or fictional examples; never place real identity data in Git.
- **Decided mitigation; validation pending** — Backups, screenshots, overlays, temporary files, logs, imported originals, or a compromised phone can expose data. Apply the locked controls in Section 8a and test them before release. The current demo build intentionally allows screenshots. No app can promise protection against a compromised OS.
- **Built and observed** — The prototype had Java-heap out-of-memory crashes. Reuse and bounded input improved stability on the Vivo, but do not prove 4 GB performance.
- **Built and tested; further validation needed** — All six Indic Tiny TTS voices played on the tested Vivo. Native-speaker listening, repeated load/stop tests, and more 4 GB phones are still needed.
- **Tentative / needs validation** — The current supported-form catalog cannot safely fill arbitrary or outdated forms.

## 13. Decisions log

| Status | Decision | Superseded option or reason |
| --- | --- | --- |
| **Decided** | Private form and document processing stays on the phone. | Cloud inference or upload of citizen documents is outside the core flow. |
| **Decided** | Use user-provided supporting documents for proposals. | The dummy-document cloud/CDN catalog was dropped. |
| **Decided** | Use reviewed local rules for document requirements. | A model must not invent accepted-document lists. |
| **Decided** | EmbeddingGemma matches known fields only. | It cannot be persona-prompted to generate guidance text. |
| **Decided** | Use Indic Tiny TTS ONNX voices and captions, with first-use installation for three languages. | Hosted Verba is not a standalone offline Android voice engine; Google TTS voice availability varied by device. |
| **Decided** | Show a filled preview for human review. | Silent autofill and submission are not accepted. |
| **Decided** | Protect the full document life cycle with private capture, encrypted app storage when retained, backup exclusion, guarded display, minimal retention, and explicit deletion. | A hidden folder or missing Internet permission alone does not secure data from every leak path. |
| **Tentative / needs validation** | Keep the Java prototype while evaluating a Kotlin/Compose migration. | Kotlin/Compose was selected earlier; the current working app is Java. |

## 14. Open questions and assumptions

- **Tentative / needs validation** — Which exact official form and revision will be the first complete supported form? Who reviews its document rules and changes?
- **Tentative / needs validation** — Which user documents are recognized first? How are missing, conflicting, and low-confidence values handled?
- **Tentative / needs validation** — Does “filled document” mean a preview overlay on a photo, a local editable PDF, or an answer sheet? The current requirement is a reviewable filled preview; export is undecided.
- **Tentative / needs validation** — How long are identity documents retained? Should the default be delete-on-exit or opt-in encrypted resume? Backup exclusion and protected document screens are decided; implementation and device tests remain.
- **Tentative / needs validation** — How do six-language TTS quality, peak memory, and battery use compare across several 4 GB Android devices and varied guidance text?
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
| **TTS** | Text-to-speech synthesized locally with Indic Tiny TTS ONNX models inside the app. |
| **App-private storage** | Android storage isolated from ordinary other apps; retained citizen data is also encrypted. |
| **Android Keystore** | Android facility for using non-exportable encryption keys, with hardware protection when supported. |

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
- [ ] Build and validate the Section 8a security gate before using real identity documents.
