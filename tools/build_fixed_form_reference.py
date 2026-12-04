"""Build audited PDF-label positions for the five pinned blank form versions.

The inputs are the exact fixture PDFs and the human-readable Tamil audit. This
is a deterministic reference map, not OCR or model training. Fail closed when
an anchor or audited source PDF changes.
"""

from __future__ import annotations

import hashlib
import json
import re
from pathlib import Path

import pdfplumber
from fixed_form_localizations import TITLES as LOCALIZED_TITLES

ROOT = Path(__file__).resolve().parents[1]
AUDIT = ROOT / "docs/testing/FIVE_FORM_FIELD_AUDIT_2026-12-03.md"
MANIFEST = ROOT / "docs/testing/five_form_reference_manifest.json"
OUTPUT = ROOT / "offline-demo/src/main/assets/fixed_form_reference.json"
TITLES = {
    "eci-form-6-en-supplied": "Voter Form 6",
    "eci-form-8-en-supplied": "Voter Form 8",
    "pan-form-93-individual-en-supplied": "PAN Form 93",
    "kerala-ign-old-age-pension-ml-supplied": "Old-age pension",
    "kerala-agricultural-labour-pension-ml-supplied": "Agricultural labour pension",
}
TAMIL_TITLES = {
    "eci-form-6-en-supplied": [
        "அலுவலக எண்", "தொகுதி விவரம்", "பெயர் - மாநில மொழி", "குடும்பப் பெயர்", "பெயர் - ஆங்கிலம்",
        "குடும்பப் பெயர் - ஆங்கிலம்", "புகைப்படம்", "உறவினர் பெயர்", "உறவினர் பெயர் - ஆங்கிலம்",
        "கைபேசி எண்", "மின்னஞ்சல்", "ஆதார் விவரம்", "பாலினம்", "பிறந்த தேதி", "வயது சான்று",
        "மாற்று வயது சான்று", "தற்போதைய முகவரி", "முகவரி சான்று", "மாற்று முகவரி சான்று",
        "மாற்றுத்திறன் விவரம்", "குடும்ப உறுப்பினர்", "பிறந்த ஊர்", "வசித்த காலம்",
        "முதல் வாக்காளர் பதிவு", "மாற்று வயது ஆவணம்", "தேதி மற்றும் கையெழுத்து", "அலுவலக ரசீது",
    ],
    "eci-form-8-en-supplied": [
        "அலுவலக எண்", "பெயர் மற்றும் EPIC", "ஆதார் விவரம்", "தொடர்பு விவரம்", "விண்ணப்பக் காரணம்",
        "புதிய முகவரி", "முகவரி சான்று", "திருத்த வேண்டிய விவரம்", "சரியான விவரம்", "திருத்தச் சான்று",
        "புதிய புகைப்படம்", "அட்டை மாற்றக் காரணம்", "பழைய அட்டை அல்லது FIR", "மாற்றுத்திறன் விவரம்",
        "உறுதிமொழி மற்றும் கையெழுத்து", "அலுவலக ரசீது",
    ],
    "pan-form-93-individual-en-supplied": [
        "இரண்டு புகைப்படங்கள்", "முழுப் பெயர்", "ஆதாரில் உள்ள பெயர்", "பாலினம், பிறந்த தேதி, ஆதார்",
        "வீட்டு முகவரி", "அலுவலக முகவரி", "வசிப்பாளர் நிலை", "பாஸ்போர்ட் எண்", "வெளிநாட்டு வரி எண்",
        "தொலைபேசி மற்றும் மின்னஞ்சல்", "வருமான மூலம்", "ஒற்றைப் பெற்றோர் நிலை", "பெற்றோர் பெயர்கள்",
        "அட்டையில் வரவேண்டிய பெற்றோர்", "AO குறியீடு", "பிரதிநிதி விவரம்", "அஞ்சல் முகவரி",
        "விண்ணப்பதாரர் சான்றுகள்", "பிரதிநிதி சான்றுகள்", "உறுதிமொழி மற்றும் கையெழுத்து",
    ],
    "kerala-ign-old-age-pension-ml-supplied": [
        "புகைப்படம்", "பாலினம் மற்றும் சமூகப் பிரிவு", "பெயர் மற்றும் பராமரிப்பாளர்", "வீட்டு முகவரி",
        "அட்டை மற்றும் தொடர்பு எண்கள்", "வருமானம்", "பென்ஷன் வழங்கும் முறை", "மற்ற பென்ஷன் மற்றும் நிலம்",
        "உதவித்தொகை மற்றும் நிலை", "வயது சான்று", "மருத்துவச் சான்று", "வருமானச் சான்று", "கையெழுத்து",
    ],
    "kerala-agricultural-labour-pension-ml-supplied": [
        "புகைப்படம்", "பெயர் மற்றும் சமூகப் பிரிவு", "வீட்டு முகவரி", "அட்டை மற்றும் வருமானம்",
        "பென்ஷன் வழங்கும் முறை", "மற்ற பென்ஷன் மற்றும் நிலம்", "நில உரிமையாளர் விவரம்",
        "விவசாயக் கூலி வேலை காலம்", "BPL மற்றும் திருமண நிலை", "வயது மற்றும் மருத்துவச் சான்று",
        "வருமானச் சான்று", "விவசாயத் தொழிலாளர் சான்றுகள்", "கையெழுத்து",
    ],
}

# One label per guidance row, in the same order as the five audit tables.
# Format: PDF page | printed label substring | occurrence on that page.
# A leading ! marks an office-only row that must never be presented as an input.
ANCHORS = {
    "eci-form-6-en-supplied": [
        "!1|FORM No.", "1|No. & Name of Assembly Constituency", "1|Name (In Official Language of State)",
        "1|Surname (if any)|0", "1|Name (In English in BLOCK LETTERS)", "1|Surname (if any)|1",
        "1|SPACE FOR PASTING", "1|Name and Surname (in official language of State)",
        "1|Name and Surname (In English in BLOCK LETTERS)", "1|Mobile No. of Self",
        "1|Email ID of Self", "1|Aadhaar Details", "1|Gender Male", "1|Date of Birth",
        "1|Document for Proof of Date of Birth", "1|Any Other Document for Proof of Date of Birth",
        "1|Present House/Building/Apartment No.", "2|Document for proof of residence",
        "2|Any Other document for Proof of residence", "2|Category of disability",
        "2|Name of family member", "2|place of my birth", "2|ordinarily a resident at the address",
        "2|applying for inclusion in Electoral Roll for the first time", "2|I don't possess any of the documents",
        "2|Signature of Applicant", "!2|Acknowledgment Number",
    ],
    "eci-form-8-en-supplied": [
        "!1|FORM No.", "1|Name of the applicant", "1|Aadhaar Details",
        "1|Mobile No. of Self", "1|I submit application for", "1|Present House/Building/Apartment No.",
        "1|Self-attested copy of address proof", "2|Please correct my following details",
        "2|The correct particulars", "2|Name of Document in support", "2|SPACE FOR PASTING",
        "2|I request that a replacement EPIC may be issued to me as my original EPIC",
        "2|I hereby return my mutilated", "2|Category of disability", "2|Signature of Applicant",
        "!2|Acknowledgment Number",
    ],
    "pan-form-93-individual-en-supplied": [
        "1|Recent colour", "1|A. Name", "1|B. Name (as per Aadhaar)",
        "1|Gender (select one)", "1|Residence Address", "1|Office Address",
        "1|Residential Status", "1|Passport Number", "1|Taxpayer Identification Number",
        "1|Contact Details", "1|Source of Income", "1|Whether mother/father is a single parent",
        "1|Father’s First Name", "2|Name of parent to be printed", "2|Assessing Officer",
        "2|RA’s First Name", "2|Address for Communication", "2|Documents submitted as Proof of Identity, Proof of Address and Proof of Date of Birth of the Applicant",
        "2|Documents submitted as Proof of Identity, Proof of Address of Representative Assessee",
        "2|Verification & Declaration",
    ],
    "kerala-ign-old-age-pension-ml-supplied": [
        "1|പപെന്‍ഷനറുപടെ", "1|സതസ് ശീ", "1|ഇഫോംഗശീഷന്ദില്‍", "1|വസാര്‍ഡസ് നമ്പര്‍",
        "1|പമസാബബൈല്‍ നമ്പര്‍", "1|വരുമസാനഫോം", "1|വന്ദിതരണതന്ദിനസായന്ദി",
        "1|സര്‍വശീസസ് പപെന്‍ഷന്‍", "1|അപപെകക(ന്‍) കുഷഫോം",
        "2|സ്ക്കൂള", "2|ശസാരശീരന്ദിക അവശത",
        "2|വരുമസാന സര്‍ടന്ദിഫന്ദികറ്റേസ് ഹസാജെരസാകന്ദിയന്ദിട്ടുപണസാ", "2|സ്ഥലഫോം",
    ],
    "kerala-agricultural-labour-pension-ml-supplied": [
        "1|പപെന്‍ഷനറുപടെ", "1|സസ് തഫീ", "1|വസാര്‍ഡസ് നമ്പര്‍", "1|പമസാബബൈല്‍ നമ്പര്‍",
        "1|വഴിതരണതഴിനസായഴി", "1|സര്‍വഫീസസ് പപെന്‍ഷന്‍", "2|ഭൂവുടെമയുപടെ പപെരസ്",
        "2|കര്‍ഷക പതസാഴഴിലസാളഴി ആയഴിരുന്ന", "2|ലഴിസഴില്‍ ഉളപപെടുന്ന",
        "2|സ്ക്കൂള", "2|വരുമസാന സര്‍ടഴിഫഴികറസ് ഹസാജെരസാകഴിയഴിട്ടുപണസാ",
        "2|കര്‍ഷക പതസാഴഴിലസാളഴി പകമനഴിധഴി രജെഴിപസ്ട്രേഷന്‍ പരഖ", "2|സ്ഥലഫോം",
    ],
}


def audited_rows() -> dict[str, list[dict[str, str]]]:
    text = AUDIT.read_text(encoding="utf-8")
    sections = re.split(r"\n## [1-5]\. ", text)[1:]
    if len(sections) != 5:
        raise ValueError("Expected five form audit sections")
    result = {}
    for form_id, section in zip(ANCHORS, sections):
        rows = []
        for line in section.splitlines():
            if not line.startswith("| ") or line.startswith("| Printed field"):
                continue
            cells = [part.strip() for part in line.strip("|").split("|")]
            if len(cells) != 4:
                raise ValueError(f"Malformed audit row: {line}")
            label, rule, tamil, source = cells
            rows.append({"label": label, "rule": rule, "ta": tamil.strip("“”"), "source": source})
        result[form_id] = rows
    return result


def main() -> None:
    manifest = json.loads(MANIFEST.read_text(encoding="utf-8"))
    rows_by_id = audited_rows()
    result = {"schemaVersion": 1, "status": "DRAFT_UNREVIEWED", "forms": []}
    for form in manifest["forms"]:
        form_id = form["id"]
        pdf_path = ROOT / form["file"]
        if hashlib.sha256(pdf_path.read_bytes()).hexdigest() != form["sha256"]:
            raise ValueError(f"PDF changed: {pdf_path}")
        rows, anchors = rows_by_id[form_id], ANCHORS[form_id]
        if len(rows) != len(anchors) or len(rows) != len(TAMIL_TITLES[form_id]):
            raise ValueError(f"Audit/anchor/title count differs for {form_id}")
        localized = {lang: values.split("|") for lang, values in LOCALIZED_TITLES[form_id].items()}
        if set(localized) != {"hi", "ml", "te", "kn"} or any(len(values) != len(rows) or any(not value.strip() for value in values) for values in localized.values()):
            raise ValueError(f"Localized title count differs for {form_id}")
        fields = []
        with pdfplumber.open(pdf_path) as pdf:
            for index, (row, anchor) in enumerate(zip(rows, anchors), 1):
                skip = anchor.startswith("!")
                if skip:
                    anchor = anchor[1:]
                parts = anchor.split("|")
                page_number, needle = int(parts[0]), parts[1]
                occurrence = int(parts[2]) if len(parts) > 2 else 0
                page = pdf.pages[page_number - 1]
                hits = page.search(needle, regex=False)
                if occurrence >= len(hits):
                    raise ValueError(f"Missing PDF anchor {form_id}/{index}: page {page_number} {needle!r} (found {len(hits)})")
                hit = hits[occurrence]
                fields.append({
                    "id": f"{form_id.split('-supplied')[0]}-{index:02d}",
                    "page": page_number,
                    "skip": skip,
                    "branch": (
                        1 if form_id == "eci-form-8-en-supplied" and index in (6, 7) else
                        2 if form_id == "eci-form-8-en-supplied" and index in (8, 9, 10, 11) else
                        3 if form_id == "eci-form-8-en-supplied" and index in (12, 13) else
                        4 if form_id == "eci-form-8-en-supplied" and index == 14 else 0
                    ),
                    "label": row["label"],
                    "titleTa": TAMIL_TITLES[form_id][index - 1],
                    "titles": {"en": row["label"], "ta": TAMIL_TITLES[form_id][index - 1],
                               **{lang: values[index - 1] for lang, values in localized.items()}},
                    "rule": row["rule"],
                    "ta": row["ta"],
                    "source": row["source"],
                    "box": [round(hit[key], 2) for key in ("x0", "top", "x1", "bottom")],
                })
        with pdfplumber.open(pdf_path) as pdf:
            page_sizes = [[round(p.width, 2), round(p.height, 2)] for p in pdf.pages]
        result["forms"].append({
            "id": form_id,
            "title": TITLES[form_id],
            "sha256": form["sha256"],
            "pages": form["pages"],
            "pageSizes": page_sizes,
            "fields": fields,
        })
        print(f"{form_id}: {len(fields)} audited guidance groups, {sum(not f['skip'] for f in fields)} user groups")
    OUTPUT.write_text(json.dumps(result, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(OUTPUT)


if __name__ == "__main__":
    main()
