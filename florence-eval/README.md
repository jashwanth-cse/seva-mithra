# Florence-2 standalone evaluation

This experiment evaluates Microsoft's Florence-2-base through the community INT8 ONNX export. It does not change the SevaMithra stack. Use public blank forms or fictional test data only.

## 1. Run the desktop smoke test

Open PowerShell with Node.js 22 available.

```powershell
Set-Location .\florence-eval
npm.cmd ci
npm.cmd run eval -- --prepare
npm.cmd run eval
```

- `--prepare` downloads and caches the model on the computer. It does not read any test images. Allow roughly 275 MB for model graphs plus space for the runtime, tokenizer, dependencies, and outputs.
- The evaluation command uses only cached models and processes a built-in fictional form on CPU. You can disconnect internet before running it.
- Open `results\001-synthetic-en.svg` in your browser. The outlines should enclose printed lines. The empty licence field is deliberately present. Its destination rectangle comes from reviewed template geometry in the product, independent of whether Florence finds it.
- Inspect `results\001-synthetic-en.json`. Compare the result with the expected title, form code **SM-12**, revision **R03**, and label **Driving licence number**. The JSON includes each line's quadrilateral in the resized image's pixel coordinates, model inference time, and page processing time. Check for missing text, wrong characters, shifted regions, or generation reaching the output-token cap. The result folder contains the input image inside each SVG.

### Recorded smoke result

With Node 22.14.0 and Transformers.js 4.3.2, cached revision d59e079711c57174f29265539fb4cc9f0f335916 ran on desktop CPU with INT8 selected for all four graphs. It returned all four expected text anchors across five regions. Model setup from cache took 2,959 ms, generation took 4,004 ms, and total page processing took 6,741 ms in this single run. The initial Transformers.js 3.8.1 setup failed to load a ConvInteger node, so use the lockfile to reproduce the successful runtime. This result covers one clean English fixture. No Android device was connected during the run.

## 2. Test realistic, labeled examples

1. Make a folder called `samples`. Add local photos or page images of two similar fictional form revisions, recognizable public blank forms, and an unsupported form. Use English, Hindi, Tamil, Malayalam, and mixed scripts if the first release will accept them. Include a clean image and a phone photo with skew, blur, glare, small print, a crop, or shadows. Add one lookalike form with a different revision and destination box. Render any test PDF to PNG first.
2. Before running inference, write down the expected title, exact form/revision codes, whether the app should accept or ask for help, and mark the printed anchors and blank destination box on the sample. Keep some examples out of any calibration or tuning set.
3. Run `npm.cmd run eval -- .\samples` and compare the JSON and overlays against your labels. Run one clean/poor pair first and then the whole set. Group the results by printed script and capture condition.
4. Compare the same photos with bundled ML Kit for English and Hindi, and the regional OCR candidates for Tamil and Malayalam. Start with identical inputs and inspect both a full page and a tighter header crop if small revision codes are missed. A crop must be mapped back to page coordinates in the actual app.
5. Evaluate OCR, matching, and highlighting separately. Florence supplies printed text and regions. Feed both OCR engines' results into the same local catalog matcher. Use the same alignment method to project a reviewed blank field onto the photo. Verify that a weak or wrong match results in a retake or selection prompt. The script provides OCR and region evidence. Form-version matching and projection need their own test implementation or manual verification before the full flow can pass.

## 3. Run the Android gate separately

The desktop script uses Node and ONNX Runtime on a computer. It does not measure Android performance or NNAPI coverage. The next Android work is a small native runner for the same model, separate from the SevaMithra app.

1. Connect the Vivo and a physical 4 GB target phone by USB with debugging enabled. Run `adb devices -l`, `adb shell getprop ro.build.version.sdk`, `adb shell getprop ro.product.cpu.abilist`, and `adb shell cat /proc/meminfo` with one phone connected at a time. Record model, Android version, ABI, and physical RAM. Use the Vivo for compatibility and the 4 GB phone for the release gate.
2. In a standalone Android Studio project, use the ONNX Runtime Android package and load the exact vision encoder, token embeddings, text encoder, and merged decoder plus processor and tokenizer settings. A session runs one graph. The runner must stitch the graphs together and handle deterministic token generation and parsing, including decoder state. Use the desktop outputs as reference for the same normalized input. Record the artifact revision and whether it is static INT8. A calibrated static export is a separate candidate and must be checked with representative images and held-out evaluation.
3. Run CPU first with one bounded page at a time. Preload the assets, enable airplane mode with Wi-Fi disabled, and run repeated scans. Measure cold initialization after a fresh process start and warm page inference separately. Compare median and p95 only after collecting enough runs and report the sample size. Test sequential pages, app restart, and low available memory. Include local OCR baseline timings on the same phone.
4. Capture peak observed process memory during the run with Android Studio profiling or repeated `adb shell dumpsys meminfo <test-package>` samples. A single sample after inference can miss the peak. Record packaged size and process failures as well as timing.
5. Where supported, repeat the same tests using the NNAPI execution provider, accounting for any operators that fall back to CPU. Compare total page latency, outputs, and memory. Android deprecated NNAPI in Android 15, and the ONNX Runtime NNAPI provider needs API 27 or newer. Keep CPU as the required path and verify the proposed app floor separately.

## Decision record

Record per case: `phone / backend / export / script / condition / expected and observed revision / correct accept or reject / correct region and overlay / cold ms / warm ms / peak RAM / issues`.

Lock the model only after the agreed Android checks pass. Reject silent wrong-form or wrong-revision acceptance in the evaluation corpus. Check per-script accuracy and ensure useful latency, memory, and size relative to the lightweight baseline. Set numeric budgets with the team before the final comparison. If Florence helps only on difficult images, evaluate calling it only when the lighter path is uncertain. Never assume the bigger model wins on speed or accuracy.

- [Florence-2 model card](https://huggingface.co/microsoft/Florence-2-base)
- [Community ONNX artifacts](https://huggingface.co/onnx-community/Florence-2-base/tree/main/onnx)
- [Transformers.js quantization guide](https://huggingface.co/docs/transformers.js/guides/dtypes)
- [ONNX Runtime Mobile](https://onnxruntime.ai/docs/tutorials/mobile/)
- [ONNX Runtime quantization](https://onnxruntime.ai/docs/performance/model-optimizations/quantization.html)
- [Android memory commands](https://developer.android.com/tools/dumpsys)
