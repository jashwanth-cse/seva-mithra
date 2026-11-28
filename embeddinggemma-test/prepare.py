import json
import sentencepiece as spm
from pathlib import Path

ROOT = Path(__file__).parent
ocr = json.loads((ROOT.parent / 'florence-eval/results/PAN-49A-MLKit-raw.json').read_text(encoding='utf-8'))
fields = {
 'full_name': 'Full Name of applicant as per proof of identity',
 'pan_card_name': 'Abbreviations of the above name as you would like it printed on PAN card',
 'other_name': 'Have you ever been known by any other name',
 'gender': 'Gender of applicant',
 'date_of_birth': 'Date of Birth Incorporation Agreement Partnership or Trust Deed',
 'father_name': 'Father name of applicant',
 'mother_name': 'Mother name of applicant',
 'residence_address': 'Residence Address of applicant',
 'office_address': 'Office Address of applicant',
 'contact': 'Telephone Number and Email ID details',
 'applicant_status': 'Status of applicant',
 'registration_number': 'Registration Number for company firms LLPs',
 'aadhaar_number': 'Please mention your AADHAAR number if allotted',
 'aadhaar_name': 'Name as per AADHAAR letter or card',
 'income_source': 'Source of Income',
 'representative_assessee': 'Representative Assessee',
 'proof_documents': 'Documents submitted as Proof of Identity POI Proof of Address POA and Proof of Date of Birth POB',
}
cases = [
 (0, 'Full Name (Full expanded name', 'full_name'),
 (0, 'Abbreviations of the above name', 'pan_card_name'),
 (0, 'Have you ever been known', 'other_name'),
 (0, 'Gender (for Individual', 'gender'),
 (0, 'Date of Birth/Incorporation', 'date_of_birth'),
 (0, "Father's Name (Mandatory", 'father_name'),
 (0, "Mother's Name (optional", 'mother_name'),
 (0, 'Residence Address', 'residence_address'),
 (1, 'Ofice Address', 'office_address'),
 (1, 'Telephone Number & Email', 'contact'),
 (1, 'Status of applicant', 'applicant_status'),
 (1, 'Registration Number', 'registration_number'),
 (1, 'Please mention your AADHAAR number', 'aadhaar_number'),
 (1, 'Name as per AADHAAR', 'aadhaar_name'),
 (1, 'Source of Income', 'income_source'),
 (1, 'Representative Assessee (RA)', 'representative_assessee'),
 (1, 'Documents submitted as Proof', 'proof_documents'),
]
sp = spm.SentencePieceProcessor(model_file=str(ROOT / 'sentencepiece.model'))
def ids(text):
    tokens = [sp.bos_id()] + sp.encode(text, out_type=int)[:254] + [sp.eos_id()]
    return tokens + [sp.pad_id()] * (256-len(tokens))

out = []
for field_id, text in fields.items():
    out.append(dict(kind='guide', id=field_id, text=text,
                    tokens=ids('title: none | text: ' + text)))
for page, prefix, expected in cases:
    matches = [s for s in ocr[page]['regions']['labels'] if prefix in s]
    if len(matches) != 1: raise ValueError((page,prefix,matches))
    text = matches[0]
    out.append(dict(kind='query', id=expected, page=page+1, text=text,
                    tokens=ids('task: search result | query: ' + text)))
(ROOT / 'cases.json').write_text(json.dumps(out, ensure_ascii=False), encoding='utf-8')
print(f'{len(fields)} guides, {len(cases)} real OCR queries; tokenizer BOS={sp.bos_id()} EOS={sp.eos_id()} PAD={sp.pad_id()}')
