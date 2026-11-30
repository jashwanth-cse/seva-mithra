# Architecture diagram assets

`generate.py` produces the self-contained `../SEVAMITHRA_ARCHITECTURE.svg`. The SVG embeds the three original product assets below so it works without an internet connection. The PNG is a rendered copy for presentations.

| Asset | Original source | Use |
| --- | --- | --- |
| `android-robot.svg` | [Android brand assets](https://developer.android.com/distribute/marketing-tools/brand-guidelines) | Identifies the Android phone boundary. Android robot attribution appears in the diagram. |
| `mlkit.png` | [ML Kit official site](https://developers.google.com/ml-kit/) | Identifies the bundled ML Kit OCR component. |
| `gemma.svg` | [Google Gemma official site](https://ai.google.dev/gemma) | Identifies the EmbeddingGemma model family. |
| `litert.png` | [Google AI Edge LiteRT](https://ai.google.dev/edge/litert) | Identifies the on-device model runtime. |

The diagram uses these marks only to identify technologies in the architecture. Their inclusion does not imply Google endorsement. Firebase is absent because the current product flow has no cloud data path. The diagram shows the complete target architecture without build-status labels. See [project context](../PROJECT_CONTEXT.md) for actual implementation status and security decisions.
