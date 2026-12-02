# Native Android UI redesign: device report

Date: 2 December 2026. Device: Vivo V2334, Android 16, 1080 × 2400, density 440 dpi, system font scale 1.15. The phone was online at the user's request. Tests used blank official ECI forms; no personal documents were uploaded.

## What changed

- First launch asks for one of six languages using large native-language buttons; the choice is saved and subsequent launches open Home.
- Home offers one primary action to add a PDF or image and a language control. No unimplemented sample form or cloud action is shown.
- Import proceeds directly to OCR and field matching. The guide keeps the document, yellow field highlight, short local explanation, Listen, full-text caption, and large Back/Next controls together.
- Next moves through the reviewed fields and then to the next PDF page. Completion offers another form or review. Previously analyzed pages reuse cached matches when reviewed; language changes also reuse them.
- Unknown forms display a localized explanation and a clear action to select another form.
- Forest green, warm off-white, restrained solid surfaces, and small native vector icons replace the plain button layout. No images or fonts from the reference mockups were put in the APK.
- Removed `largeHeap` and enabled `FLAG_SECURE` for app windows. The APK still has no `INTERNET` permission.

The OCR, form catalog, EmbeddingGemma confirmation path, LiteRT model, PDF renderer, highlighted document view, and offline TTS selection were left in place. No new runtime dependency or model was added.

## Visual evidence

These captures used blank public forms and were taken **before enabling `FLAG_SECURE`** in the final package. Screen capture from the installed final package shows a black app area, as intended.

- [Earlier guide UI](ui-redesign/before-guide.png)
- [Redesigned Home](ui-redesign/after-home.png)
- [Redesigned guide](ui-redesign/after-guide.png)
- [Redesigned completion](ui-redesign/after-completion.png)

The earlier guide capture uses a UIDAI form; the redesigned guide capture uses ECI Form 6. They demonstrate the UI change, not an image-by-image comparison of the same document.

## Device checks

| Check | Result |
|---|---|
| First-launch language selection | Passed; six native-language choices visible |
| Saved language after process restart | Passed; returned to localized Home |
| Localized Home screens | Rendered and inspected in English, Tamil, Hindi, Malayalam, Kannada, and Telugu |
| Guide language switching | Passed for all six; same Form 8 field stayed selected, with no new OCR run |
| Form intake and highlighting | ECI Form 6 and Form 8 PDFs processed; highlights and inline guidance visible |
| Multi-page navigation | Passed; Form 6 page 1 advanced to page 2 |
| Completion and review | Passed after fixing a cache-reference bug; review restored page-one guidance without OCR rerun |
| Unknown input | Standalone Form 6 continuation-page PNG was rejected with localized retry action |
| Screen capture protection | Passed on device; ADB capture of final app area was black |
| Crash while following tested flow | None observed |

The final protected build was run with official Form 8, returned `status: ok`, and showed localized guidance. Its page-one recorded processing time was 1,272 ms with 275 MB sampled PSS. Form 6 in the preceding visual build recorded 1,229 ms on page one and 925 ms on page two. These are single-run observations, not robust benchmarks.

## Size and memory

- APK before UI work: **214,512,054 bytes**.
- Final protected APK: **214,558,363 bytes**, an increase of **46,309 bytes** over the baseline, below the proposed 500 KB size budget.
- Previous first-screen idle PSS: **180,657 KB**. Redesigned language screen: **179,694 KB**; protected Home after restart: **178,860 KB**. Samples vary, and the screens are not identical.
- Processing PSS values above are **end samples**, not peak memory. Peak processing memory, cold-start time, thermal behavior, and 4 GB device performance were not measured. The proposed ≤5% performance gates cannot be certified from these runs.

## Remaining limitations

- The new official forms have field-specific English guidance. Tamil, Hindi, Malayalam, Kannada, and Telugu currently show safe generic field guidance; these require field-specific writing and native-speaker review.
- The connected phone has local TTS voices for English, Tamil, and Hindi, but none for Malayalam, Kannada, or Telugu. The app cannot bundle Google TTS voice packs as APK assets.
- The form title comes from its official English catalog entry. Product copy and translations need native-speaker review.
- TalkBack labels were added to the form preview and icon-only navigation controls, and the current guidance is readable as a separate text node. A human TalkBack walkthrough and low-literacy usability study remain necessary.
- `FLAG_SECURE` blocks ordinary screenshots and screen recordings of the app window; it is not protection against a compromised operating system or abuse of accessibility privileges.
- The current guide still covers only selected fields on three reviewed English form versions. The UI redesign does not change recognition coverage.
