"""Static editorial coverage gate for the exact, SHA-256-pinned ECI Form 6 guide."""
import hashlib
import json
from pathlib import Path

ROOT=Path(__file__).resolve().parents[2]
ASSETS=ROOT/'offline-demo/src/main/assets'
reference=json.loads((ASSETS/'fixed_form_reference.json').read_text(encoding='utf-8'))
form=next(form for form in reference['forms'] if form['id']=='eci-form-6-en-supplied')
source=ROOT/'test forms/Form_6_Voter ID.pdf'
assert hashlib.sha256(source.read_bytes()).hexdigest()==form['sha256']
guidance=json.loads((ASSETS/'fixed_guidance_multilingual.json').read_text(encoding='utf-8'))['fields']
active=[field for field in form['fields'] if not field['skip']]
assert len(active)==25,len(active)
assert sorted({field['page'] for field in active})==[1,2]
for field in active:
    assert field['id'] in guidance,field['id']
    assert field['titles']['en'].strip() and field['titles']['ta'].strip(),field['id']
    assert field['ta'].strip() and len(field['ta'])>=35,field['id']
    assert guidance[field['id']]['en'].strip() and len(guidance[field['id']]['en'])>=35,field['id']
    assert '**' not in field['ta'] and '**' not in guidance[field['id']]['en'],field['id']
    assert len(field['box'])==4 and field['box'][0]<field['box'][2] and field['box'][1]<field['box'][3],field['id']
print('Form 6 exact guide: 25 guided steps, 2 pages, English/Tamil text and coordinates PASS')
