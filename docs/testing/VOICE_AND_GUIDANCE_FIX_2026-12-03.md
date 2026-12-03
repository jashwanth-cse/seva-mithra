# Voice cutoff and generic guidance: diagnosis and fix

**Date:** 3 December 2026. **Scope:** the three currently supported catalog forms: ECI Form 6, ECI Form 8, and UIDAI Form 1. The legacy PAN Form 49A is still marked unsupported.

## What was happening

1. **The generic advice was a routing error.** The active forms have 26 field IDs in `official_field_text.json`, with specific English text. The app loaded `guidance_multilingual.json`, an older PAN test bundle with different field IDs. For Hindi, Tamil, Malayalam, Kannada, and Telugu, the lookup missed and `genericGuidance()` returned the equivalent of “read the form and fill this field.” The TTS token pack was generated from the same fallback. Thus the screen and voice consistently repeated poor guidance. This was not a failure of the voice model or EmbeddingGemma. Indic Tiny TTS converts text to audio; EmbeddingGemma only helps match OCR text to a field ID. Neither generates instructions.
2. **The player had a truncation path.** `AudioTrack.write()` can return a partial count, zero, or an error. The old code stopped a chunk on a nonpositive result but could still report speech success. It also stopped the track as soon as the reported playback head reached the last submitted sample, leaving no output tail. These are credible causes of an utterance ending early. No phone recording was captured to prove which path caused the reported cutoff.

## Changes

- Added a dedicated active-form guide with specific, conversational steps for all **26 fields in five Indian languages**. English continues to use the form-specific English guide, with document-proof fields improved. The app no longer falls through to vague “follow the form” advice for a supported field; if guidance is missing, it says so and advises against guessing.
- Form 6 age and address proof and Form 8 address proof guidance now names document choices from the official [ECI Form 6](https://voters.eci.gov.in/formspdf/Form_6_English.pdf) and [ECI Form 8](https://voters.eci.gov.in/formspdf/Form_8_English.pdf). UIDAI field directions follow [UIDAI Form 1](https://uidai.gov.in/images/Form_1_Eng.pdf). These translations and explanations are **drafts requiring form-expert and native-speaker review** before use with real applications; no model invents accepted-document lists.
- Rebuilt all six speech-token bundles from the exact text displayed in the app. Each field's stored SHA-256 is checked against its displayed guidance before speaking, so a stale voice bundle cannot silently read different instructions.
- Audio writing now queues every sample or reports a playback error, confirms that all guide chunks were generated, appends 700 ms of silence, and waits for the playback head to pass the tail before releasing the track. A failed playback shows a localized retry message instead of a raw error.

## Verification completed without controlling the user's phone

- `python tools/voice_eval/verify_voice_guidance.py` passed: all **26 supported field IDs × 6 languages** have guidance and matching speech tokens; no old generic fallback phrase remains in the active bundle; every chunk is under the model token limit.
- A desktop ONNX smoke run synthesized the long Form 6 age-proof instruction in all six languages. Every language produced **three chunks** and a finite, nonempty waveform. Durations: English 24.62 s; Hindi 22.81 s; Tamil 23.16 s; Malayalam 23.77 s; Telugu 23.53 s; Kannada 30.23 s. These are desktop outputs, not Android playback measurements.
- The arm64 Android debug APK compiled successfully. The final playback change has **not** been installed or listened to on the phone because the user asked us not to interrupt their game. The cutoff fix remains to be confirmed by listening to a long instruction on the phone.

## What remains true

Guidance is still **prewritten and form-specific**, because the agreed v1 architecture keeps a general-purpose LLM out of the critical path. It can explain the supported field and its source-backed rules, but it does not yet personalize instructions from a user's uploaded supporting documents. That requires the later local document-extraction and rule-branching modules. Human review is required before shipping the draft text as authoritative guidance.
