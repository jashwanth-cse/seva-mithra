# SevaMithra v1.0.0 — guided-form MVP

SevaMithra is an independent Android app that reads a selected government form on the phone, highlights one field at a time, and gives spoken guidance in the chosen language. This release focuses on a complete guided path for the **reviewed, exact two-page ECI Form 6 PDF**. It is an evaluation MVP for blank forms and synthetic identity documents, not an official government service.

## Install

- Android 8.0 or newer, `arm64-v8a` device.
- Install `SevaMithra-v1.0.0-arm64.apk` from this release.
- English speech is included. For Tamil, Hindi, Malayalam, Kannada or Telugu, select the language and download its pinned voice pack once. The selected pack then works without internet. Written guidance is available if a pack is missing.
- For the most complete demo, import the exact blank Form 6 PDF used in the [phone test](testing/FORM6_PHONE_SMOKE_2026-12-09.md). Changed revisions and photographs use OCR matching and may have fewer supported fields.

## Included

- Original launcher icon and splash, six-language interface, short onboarding tour, zoomable PDF/image preview, side page arrows, yellow printed-label highlights, captions and offline speech.
- A versioned 25-step guide across both pages of the reviewed ECI Form 6 PDF. The reviewed Form 8 PDF has purpose-specific guidance. Three other pinned blank PDFs have versioned guides.
- A local required-document checklist for Form 6 and Form 8.
- On-device image/PDF review for Aadhaar, PAN, driving licence and voter ID. The person can correct or confirm extracted values; masked Aadhaar does not produce an invented full number. Conflicting details from two documents are flagged.
- A filled-draft path for the exact reviewed Form 8 PDF when requesting a replacement EPIC without correction. In English and Tamil, the app checks the answers, shows a two-page preview, and can save a local PDF. The person must still add the signature and required attachments manually.
- A limited offline English/Tamil fallback for common fields on unfamiliar English-printed forms. It does not invent accepted-document lists.

## Privacy and scope

Form images, supporting-document images, OCR text and extracted details stay on the phone. The app's Internet permission is used for optional voice-pack downloads. Sensitive document intake, review, and autofill screens request Android screen protection; the form-guide screen allows capture for the hackathon demo. Confirmed document values are session-only. The filled draft is saved only when the person chooses a local document provider. The app does not submit an application.

The phone test used only blank forms and synthetic IDs. The user's actual DigiLocker document, low-memory 4 GB phone behavior, camera photos, the filled-PDF export on a phone, and a full security audit were not verified. The six-language content still needs native-speaker and form-expert review before anyone relies on it for a real application. An unfamiliar form may have missed fields or generic guidance; the exact pinned PDF path is the recommended demo.

## Validation

The [connected-phone report](testing/FORM6_PHONE_SMOKE_2026-12-09.md) records the Form 6 25-step navigation, synthetic document OCR, conflict warning, Form 8 voter-card path, memory samples and English/Tamil voice timings. The [Form 8 draft validation](testing/FORM8_AUTOFILL_VALIDATION_2026-12-09.md) records the synthetic Android renderer test and its remaining UI checks. The [fixed-form reference check](testing/FIVE_FORM_DEVICE_IMPLEMENTATION_2026-12-03.md) and [six-language report](testing/SIX_LANGUAGE_E2E_2026-12-04.md) cover earlier data and voice checks. No claim of 100% extraction accuracy is made.

**Attribution:** Indic Tiny TTS acoustic models by Sulabh Katiyar (CC BY 4.0), Rasa data by AI4Bharat (CC BY 4.0), Vocos by Charactr (MIT), ONNX Runtime by Microsoft (MIT). Model credits are also in the app.
