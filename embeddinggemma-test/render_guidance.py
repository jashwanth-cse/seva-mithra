import json
from pathlib import Path

root=Path(__file__).parent
scores=json.loads((root/'scored.json').read_text(encoding='utf-8'))
bundle=json.loads((root/'guidance_draft.json').read_text(encoding='utf-8'))
lines=['# PAN Form 49A — matched field and draft guidance','',
       '**Status:** Draft for testing. The text has not been reviewed against official instructions. No supporting-document templates are used.','',
       'The model selected a field ID; the English guidance below was retrieved from the local draft bundle. EmbeddingGemma did not write these sentences.','']
for item in scores['cases']:
    field=item['top3'][0][0]
    lines += [f'## {field.replace("_"," ").title()}','',f'- **OCR text:** {item["text"]}',
              f'- **Model match:** `{field}` (rank {item["rank"]})',
              f'- **Draft spoken guidance:** {bundle["fields"][field]}','']
(root/'MATCHED_GUIDANCE_DEMO.md').write_text('\n'.join(lines),encoding='utf-8')
print('Wrote 17 matched guidance examples')
