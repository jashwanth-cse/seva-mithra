# Indic Tiny TTS independent voice evaluation

This folder is a pre-integration evaluation. It does **not** add or change an Android TTS engine. The previous sherpa-onnx/MMS experiment was rolled back. Listen to the six language samples before deciding whether to integrate this voice family.

## Source and test scope

- Publisher: [INDIC TINY TTS MODELS](https://huggingface.co/collections/sulabhkatiyar/indic-tiny-tts-models) by Sulabh Katiyar. Six pinned model revisions are recorded in `tools/voice_eval/indic_tiny_dry_run.py` and each result JSON.
- The [model licence](https://huggingface.co/sulabhkatiyar/indic-tiny-tts-tamil/blob/main/LICENSE.md) identifies acoustic graphs as CC BY 4.0 and the shared Vocos vocoder as MIT. Attribution and model-specific licence review are required before distribution.
- Samples use existing SevaMithra `full_name` and `aadhaar_number` guidance. They contain no real applicant data.
- Test machine: Windows desktop CPU, ONNX Runtime 1.23.2, four inference threads, 24 kHz output. These timings and RSS values are **measured on desktop**, not on the target 4 GB Android phone. Listening quality and Android latency are not yet verified.

## Voice samples

Each language has `female-name`, `male-name`, and `female-aadhaar` WAV files in `samples/`. The first two test voice variation; the third tests a different field. Review pronunciation of English loanwords and numbers, naturalness, and whether the spoken instruction is easy to follow. Waveform validity and non-silence checks passed for all 18 files; that does not prove intelligibility.

| Language | Female name | Male name | Female Aadhaar |
| --- | --- | --- | --- |
| English | [Listen](samples/en-female-name.wav) | [Listen](samples/en-male-name.wav) | [Listen](samples/en-female-aadhaar.wav) |
| Hindi | [Listen](samples/hi-female-name.wav) | [Listen](samples/hi-male-name.wav) | [Listen](samples/hi-female-aadhaar.wav) |
| Tamil | [Listen](samples/ta-female-name.wav) | [Listen](samples/ta-male-name.wav) | [Listen](samples/ta-female-aadhaar.wav) |
| Malayalam | [Listen](samples/ml-female-name.wav) | [Listen](samples/ml-male-name.wav) | [Listen](samples/ml-female-aadhaar.wav) |
| Telugu | [Listen](samples/te-female-name.wav) | [Listen](samples/te-male-name.wav) | [Listen](samples/te-female-aadhaar.wav) |
| Kannada | [Listen](samples/kn-female-name.wav) | [Listen](samples/kn-male-name.wav) | [Listen](samples/kn-female-aadhaar.wav) |

## Measured baseline

The synthesis times below are for the female name sample, generated as a whole utterance. They are **not** time to first audio and cannot predict perceived delay if the app later streams chunks. Peak RSS samples the desktop process every 10 ms and includes Python, NumPy, ONNX Runtime and one loaded model; values are not Android app memory measurements.

| Language | Model load (ms) | Female name synthesis (ms) | Audio duration (s) | Sampled peak RSS (MiB) |
| --- | ---: | ---: | ---: | ---: |
| English | 616 | 525 | 6.30 | 217.7 |
| Hindi | 694 | 3664 | 7.64 | 221.3 |
| Tamil | 448 | 1273 | 12.85 | 284.3 |
| Malayalam | 714 | 3555 | 6.87 | 215.8 |
| Telugu | 722 | 5735 | 7.02 | 217.1 |
| Kannada | 655 | 4534 | 8.50 | 226.2 |

## Model storage decision

Use **one shared vocoder plus six language-specific acoustic models** when and if this family is integrated. All six downloaded `vocoder.onnx` files have the same SHA-256, `44D36238A761750447038895AB194E2378F6F4BA2C2D089A4766FA52810EF353`. Measured ONNX payload: 520.8 MiB with six separate vocoders, 262.6 MiB with one shared vocoder. This is a storage calculation, not an APK or RAM measurement. Keep the initial APK small by downloading verified model packs on first setup, with an explicit offline provisioning alternative if the device has no connectivity. Store packs in app-private `filesDir`, verify hashes and version before activation, download to a temporary file then atomically rename, and load only one language's acoustic graphs at a time. Android shared `/sdcard/` storage is unsuitable for private app provisioning because it weakens control over model integrity and access.

**Do not assume INT8 will shrink this model to 25–30 MB per language or run faster.** A single-language probe using ONNX Runtime dynamic INT8 quantization reduced Tamil `text_encoder.onnx` from 16.87 to 5.06 MiB and the shared vocoder from 51.64 to 13.05 MiB. `flow_decoder.onnx` failed quantization with a shape inference error. The quantized vocoder then failed synthesis because this CPU runtime lacked a `ConvInteger` implementation. See `quantization-probe.json`. These numbers describe a failed probe, not a deployable voice package. ONNX Runtime's [quantization guidance](https://onnxruntime.ai/docs/performance/quantization/) also distinguishes transformer/RNN dynamic quantization from CNN static calibration and warns that accuracy can regress. A deployable INT8 path needs a compatible Android runtime, representative calibration, perceptual listening tests, and device timing/memory tests.

## Reproduce

Use a clean Python environment with `numpy==2.2.6`, `onnxruntime==1.23.2`, `huggingface_hub==2.5.0`, `psutil==7.2.2`, and `onnx==1.23.2`. Download each pinned publisher snapshot to `.model-cache/indic-tiny-<language>` with `huggingface_hub.snapshot_download(repo_id=..., revision=..., local_dir=...)`, keeping `config.json`, `indic_tiny_tts/`, and `onnx/`. The exact repository IDs and revisions are in the evaluation script. Run `python tools/voice_eval/indic_tiny_dry_run.py <language>` for each of `english hindi tamil malayalam telugu kannada`. Run `python tools/voice_eval/quantization_probe.py` for the Tamil-only INT8 compatibility probe. The `.model-cache/` folder and Python environment are gitignored; only scripts, reports and samples are committed.

## Remaining gate

User listening approval comes first. If approved, a separate Android prototype must prove all six voices on the target Vivo T3 5G with no network access **after provisioning**, along with installation size, first audio latency, peak app RAM, stop/switch behavior, thermal behavior, storage failures and integrity checks. Keep the tested app TTS unchanged until that gate is passed.
