# Florence-2 INT8 accuracy on the supplied PAN application

**Result: fail for full-page OCR and reliable identification using this tested configuration.**

## Setup

Both pages of the supplied blank Form No. 49A PDF were rasterized with Poppler at 1,800 pixels on the long edge and processed locally on desktop CPU using the pinned community Florence-2-base export (revision d59e079711c57174f29265539fb4cc9f0f335916), INT8 for all four graphs, with the OCR_WITH_REGION task and a 512 new-token cap. The PDF's built-in text layer provided the transcription reference. This test uses clean renders of one document, so it does not establish accuracy on phone photos, Android latency, or memory use.

| Page | Reference tokens recovered | Output tokens supported by reference | Sampled phrases matched | OCR regions | Page time |
| --- | --- | --- | --- | --- | --- |
| 1 | 37 / 461 (8.0%) | 37 / 127 (29.1%) | 2 / 10 | 21 | 56.6 s |
| 2 | 65 / 438 (14.8%) | 65 / 134 (48.5%) | 3 / 10 | 30 | 78.8 s |
| Total | 102 / 899 (11.3%) | 102 / 261 (39.1%) | 5 / 20 | 51 | — |

Token overlap is case- and punctuation-insensitive and counts repeated words up to their reference frequency. It ignores reading order and location, so it can credit a word emitted in the wrong place. Sampled phrases required contiguous matching within one OCR region after normalization. Both full-page runs reached the generation cap. Desktop times describe these runs only.

## What it got right and wrong

- Page 1 read “Form No. 49A” but misspelled two words in the title and produced garbled text in several regions. Boxes stopped around the top 32% of the page.
- Page 2 read “Office Address” and “Telephone / Mobile number.” It missed the sampled Aadhaar number prompt and returned no boxes in the lower half of the page.
- Spot checks on three uniquely identifiable text labels produced 0.68 (form number), 0.68 (office address), and 0.57 (telephone/mobile number) rectangle intersection-over-union. This compares the enclosing OCR rectangle with the corresponding PDF text rectangle. It does not measure placement on blank answer boxes.

## Targeted crops

- Page 1 header crop (783 × 143 px) recovered the full title but read the key identifier as “Form No. 4A.”
- Page 2 Aadhaar section crop (1,148 × 140 px) found text in the right area but garbled the Aadhaar number prompt and enrolment terminology.

Keep the lightweight OCR baseline. Before revisiting Florence, compare the exact form identifiers and selected labels using the same rendered pages and the lightweight OCR engine. Any mixed-precision or calibrated export is a separate candidate. Form alignment and the final blank-field overlay need their own accuracy check.

## Artifacts

- [Overlay overview](PAN-49A-OCR-overview.png)
- Page 1 [raw OCR](001-pan-page-1.json) and [overlay](001-pan-page-1.svg)
- Page 2 [raw OCR](002-pan-page-2.json) and [overlay](002-pan-page-2.svg)
- [Header crop OCR](002-pan-header-crop.json) and [Aadhaar crop OCR](001-pan-aadhaar-crop.json)
