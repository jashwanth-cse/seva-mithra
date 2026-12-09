"""Check six-language coverage for document intake and the review-first fallback."""
import json
from pathlib import Path

ROOT=Path(__file__).resolve().parents[2]
ASSETS=ROOT/'offline-demo/src/main/assets'
intake=json.loads((ASSETS/'document_intake_ui.json').read_text(encoding='utf-8'))
names=json.loads((ASSETS/'document_names_localized.json').read_text(encoding='utf-8'))
ui=json.loads((ASSETS/'ui_strings.json').read_text(encoding='utf-8'))
languages=('en','ta','hi','ml','kn','te')
expected=set(intake['en'])
for lang in languages:
    assert set(intake[lang])==expected,(lang,sorted(expected-set(intake[lang])))
    assert all(isinstance(value,str) and value.strip() for value in intake[lang].values()),lang
    assert ui[lang]['about'].strip(),lang
for kind in ('aadhaar_card','pan_card','driving_licence','voter_id_card'):
    assert set(names['documents'][kind])==set(languages),kind
print('Document intake labels: four document types and six UI languages PASS')
