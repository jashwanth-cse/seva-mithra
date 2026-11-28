# ML Kit Text Recognition on the PAN 49A application

**Result:** ML Kit passed this clean English PDF benchmark as the stronger OCR baseline. It matched 19 of 20 sampled phrases and recovered 873 of 899 reference words.

## Setup

Bundled ML Kit Text Recognition v2 Latin (com.google.mlkit:text-recognition:16.0.1), run locally on the connected Vivo T3 5G (V2334), Android 16. The standalone APK used the exact PNG pixels embedded in the Florence full-page overlays. Both images are 1,273 × 1,800. The APK was verified to have no INTERNET permission. System airplane mode was not verified.

| Page | ML Kit reference words recovered | Florence reference words recovered | ML Kit phrases | Florence phrases | ML Kit page time on Vivo |
| --- | --- | --- | --- | --- | --- |
| 1 | 444 / 461 (96.3%) | 37 / 461 (8.0%) | 10 / 10 | 2 / 10 | 1.89 s |
| 2 | 429 / 438 (97.9%) | 65 / 438 (14.8%) | 9 / 10 | 3 / 10 | 1.31 s |
| Total | 873 / 899 (97.1%) | 102 / 899 (11.3%) | 19 / 20 | 5 / 20 | — |

ML Kit emitted 890 word tokens, of which 873 (98.1%) matched the reference counts. The scoring ignores case, punctuation, and reading order, and limits repeat-word credit to the reference frequency. A phrase has to appear contiguously inside an OCR line. These are overlap measures against the PDF text layer. Page timings are from one run and include bitmap decode and result extraction. Florence ran on desktop, so cross-device speed ratios are excluded.

## Key observations

- ML Kit correctly read the form number 49A, full title, and Aadhaar number prompt.
- The single missed sampled phrase was “Office Address,” read as “Ofice Address.”
- It returned line coordinates for every detected region (90 on page 1 and 85 on page 2), extending to y=1706 and 1778 of 1800 respectively. These are printed text regions. Template alignment and blank answer box placement are separate tasks.
- Keep bundled ML Kit Latin as the baseline for English forms. The current fixture covers one clean, two-page PDF. Phone photos under poor lighting, skew, regional OCR, and memory on verified 4 GB hardware remain untested.

## Reproduce or inspect

- [Raw ML Kit OCR and coordinates](PAN-49A-MLKit-raw.json)
- [Overlay overview](PAN-49A-MLKit-overview.png)
- [Previous Florence accuracy report](PAN-49A-accuracy.md)
- [Standalone app source](../mlkit-pan-eval/src/main/java/org/sevamithra/mlkitbench/BenchmarkActivity.java)
- [Scoring script](../mlkit-pan-eval/score.py)
