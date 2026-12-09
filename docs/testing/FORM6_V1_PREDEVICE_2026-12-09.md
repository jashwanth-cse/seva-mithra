# ECI Form 6 guided flow — pre-device checkpoint

Date: 9 December 2026. This is a PC test report, not a v1.0.0 release approval.

## Scope

- Primary guided application: the exact supplied two-page ECI Form 6 PDF, pinned by SHA-256. Its 25 applicant-facing guide steps cover both pages. Office-only fields are skipped.
- Supporting-document intake: Aadhaar, PAN, driving licence and voter ID. Form 6 uses Aadhaar, PAN or driving licence for relevant age details; voter ID intake is offered for Form 8's existing EPIC-number step. The local checklist follows the [official Form 6](https://voters.eci.gov.in/formspdf/Form_6_English.pdf) and [Form 6 guidelines](https://voters.eci.gov.in/guidelines/Form-6_en.pdf).
- Document images and PDFs up to three pages are processed locally. Values remain editable and require user confirmation. A masked Aadhaar can contribute a confirmed name or birth date while its full number remains unavailable.
- When OCR sees only a generic document label, the app asks the user to confirm the type. It does not treat a form that merely mentions Aadhaar as a verified card.
- Confirmed values can change the Form 6 Aadhaar and birth-date guidance in Tamil or English. The app does not speak full identity numbers aloud.

## PC checks

| Check | Result |
| --- | --- |
| Conservative document extraction tests, including DigiLocker-like text, masked Aadhaar, 16-digit VID exclusion, driving licence and EPIC | Pass |
| Confirmed-value mapping, source checks, conflicts and equivalent DOB formats | Pass |
| Six-language document-intake string coverage | Pass |
| Form 6 exact guide: 25 steps, both pages, Tamil/English wording and coordinates | Pass |
| Existing five-form reference and 111 six-language voice-token integrity checks | Pass |
| Synthetic two-page DigiLocker-like PDF generated, reopened and visually inspected | Pass |
| Android release build | Pass |

The current release APK is about 317 MB. Its largest entries are the bundled EmbeddingGemma TFLite model (~171 MB) and the offline English voice graphs plus vocoder (~81 MB compressed). Removing the matcher would reduce size but would change existing fuzzy-matching behavior; this checkpoint keeps it. APK size is still above the product's desired small-download target.

## Required before v1.0.0

- On-device OCR and review for all four synthetic fixture types, including the two-page PDF and masked Aadhaar.
- Verify the page arrows, type-confirmation checkbox, correction flow, Tamil/English contextual voice, and absence of crashes or clipped UI.
- Measure import and OCR latency and peak PSS on the phone. The available Vivo has ~7.25 GiB RAM, so 4 GB behavior requires separate validation.
- Have a person review the six-language prose and the current official Form 6 instructions before claiming production content quality.
- Automatic PDF filling is **not** included in this guided-flow scope. The app must not claim to produce a completed form.
