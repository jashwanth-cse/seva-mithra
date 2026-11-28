"""Compare ML Kit line output against the supplied PDF using the Florence metrics."""
from collections import Counter
import json
from pathlib import Path
import re
import sys
import unicodedata

import pdfplumber

ANCHORS = [
    ['Form No. 49A', 'Application for Allotment of Permanent Account Number',
     'Assessing officer (AO code)', 'Last Name / Surname', 'First Name', 'Middle Name',
     'Date of Birth', 'Details of Parents', 'Residence Address', 'Pincode / Zip code'],
    ['Office Address', 'Address for Communication', 'Telephone / Mobile number',
     'Email ID', 'Status of applicant', 'Registration Number',
     'Please mention your AADHAAR number', 'Source of Income',
     'Representative Assessee', 'Proof of Date of Birth'],
]


def tokens(text):
    return re.findall(r'[^\W_]+', unicodedata.normalize('NFKC', text).casefold())


def padded_tokens(text):
    return ' ' + ' '.join(tokens(text)) + ' '


def main(pdf_path, json_path):
    results = json.loads(Path(json_path).read_text(encoding='utf-8-sig'))
    scores = []
    with pdfplumber.open(pdf_path) as doc:
        if len(doc.pages) != len(results) or len(results) != len(ANCHORS):
            raise ValueError('Expected the two-page PAN fixture and two OCR results.')
        for index, (page, result, anchors) in enumerate(zip(doc.pages, results, ANCHORS), 1):
            if result['input'] != f'pan-page-{index}.png':
                raise ValueError(f'Unexpected input for page {index}: {result["input"]}')
            labels = result['regions']['labels']
            reference = Counter(tokens(page.extract_text()))
            extracted = Counter(tokens(' '.join(labels)))
            shared = sum((reference & extracted).values())
            lines = [padded_tokens(line) for line in labels]
            hits = [phrase for phrase in anchors if any(padded_tokens(phrase) in line for line in lines)]
            quads = result['regions']['quad_boxes']
            scores.append({
                'page': index, 'referenceWords': reference.total(), 'outputWords': extracted.total(),
                'referenceWordsMatched': shared, 'recallPct': round(100 * shared / reference.total(), 1),
                'precisionPct': round(100 * shared / extracted.total(), 1) if extracted else 0,
                'anchorsMatched': len(hits), 'anchorsTotal': len(anchors),
                'missedAnchors': [phrase for phrase in anchors if phrase not in hits],
                'lineRegions': len(labels), 'regionsWithCoordinates': sum(len(quad) == 8 for quad in quads),
                'maxRegionY': max((y for quad in quads for y in quad[1::2]), default=None),
                'imageSize': result['imageSize'], 'inferenceMs': result['inferenceMs'], 'pageMs': result['pageMs'],
            })
    print(json.dumps(scores, ensure_ascii=False, indent=2))


if __name__ == '__main__':
    if len(sys.argv) != 3:
        raise SystemExit('Usage: python score.py <reference.pdf> <benchmark.json>')
    main(sys.argv[1], sys.argv[2])
