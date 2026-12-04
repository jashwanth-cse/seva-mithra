"""Authoring-only translation draft for public, static form guidance.

This script is NOT part of the Android app or release build. It sends only the
authored blank-form guidance text, never a user photo, OCR output or personal
detail. Output must be reviewed by native speakers and form experts.
"""
from __future__ import annotations

import hashlib
import json
import re
import sys
import time
from pathlib import Path

import requests

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "offline-demo/src/main/assets/fixed_form_reference.json"
OUTPUT = ROOT / "offline-demo/src/main/assets/fixed_guidance_multilingual.json"
LANGUAGES = ("en", "hi", "ml", "kn", "te")
MARKER = "999999"
ENGLISH_OVERRIDES = {
    "eci-form-6-en-02": "Let's start with your constituency. Write its official number and name here. If you are unsure, check with the election office instead of guessing.",
    "eci-form-6-en-03": "Write your first and middle names here in your state's official language. Compare the spelling with the name shown on your ID card.",
    "eci-form-6-en-04": "If you use a surname, write it here as it appears on your identity document. Leave it blank if you do not have one; please do not invent one.",
    "eci-form-6-en-05": "Now write those same names in English capital letters. Check that both language sections refer to the same person.",
    "eci-form-6-en-10": "Write your mobile number if you have one. Otherwise, the form lets you use the selected relative's number; mark clearly whose number it is.",
    "eci-form-6-en-11": "If you have an email address, write it here and mark whether it is yours or the relative's. This field is optional.",
    "eci-form-6-en-15": "Choose one of the listed documents that shows your date of birth. Attach a self-attested copy of the document you choose.",
    "eci-form-6-en-20": "If the disability section applies to you, enter the category, percentage and certificate information. Otherwise, you may leave this optional section blank.",
    "eci-form-6-en-23": "Write the month and year when you started living at this address. Check your own records if you are unsure.",
    "eci-form-6-en-24": "Read this declaration carefully. Confirm your Indian citizenship and that this is your first voter registration. Do not use a first-registration form if you are already registered.",
    "eci-form-8-en-02": "Copy your name and EPIC number from your voter card into these spaces. Check every letter and digit before moving on.",
    "eci-form-8-en-04": "Write the mobile number and email address, if available. Mark whether each contact belongs to you or the relative named on the form.",
    "eci-form-8-en-05": "What do you need to do: change address, correct details, replace the card, or mark disability? Choose only the applicable purpose, then fill that section.",
    "eci-form-8-en-07": "Choose a document that supports the new address and attach a self-attested copy. Check the printed eligibility rules if the proof is in a family member's name.",
    "eci-form-8-en-09": "Write the correct version of each detail you selected for correction. Check the spelling or number against the supporting document.",
    "eci-form-8-en-10": "Write the name of the document that proves the correction, and attach a self-attested copy.",
    "eci-form-8-en-13": "If the old card is damaged, return it as the form directs. If it is lost, check the printed police-report requirement and attach the requested report.",
    "eci-form-8-en-14": "If disability details apply, enter the category, percentage and certificate information requested here. Otherwise, leave this optional section blank.",
    "pan-form-93-individual-en-01": "You need two recent colour photos. Put your signature across the edge of the left photo and the form, as the printed instructions show. Do not write on the right photo.",
    "pan-form-93-individual-en-02": "Write your full first, middle and last names in the separate boxes. Expand initials where the form asks for the full name.",
    "pan-form-93-individual-en-06": "If you have an office address, fill its separate address boxes. Check the form's rule for sole proprietors and use the relevant address proof.",
    "pan-form-93-individual-en-12": "Check the form's definition of a single parent before choosing Yes. Do not decide from a death or separation alone.",
    "pan-form-93-individual-en-16": "Fill this representative section only if it applies to your application. Then use that person's own name, PAN or Aadhaar, Indian address and contact details.",
    "pan-form-93-individual-en-18": "For identity, address and date of birth, write which proof you are actually attaching. Check the current official Annexure A lists; this PDF alone does not establish which documents are accepted.",
    "pan-form-93-individual-en-20": "Check who must sign this application: you or an authorized representative. Enter that person's name and capacity, then add the place, date and signature or thumb impression.",
    "kerala-ign-old-age-pension-ml-01": "Attach your passport-size photo in the marked place. Leave the application number and pension code for the office to complete.",
    "kerala-ign-old-age-pension-ml-05": "Write your phone number and the requested voter, ration and Aadhaar numbers in their separate spaces. Copy each number from its own card. Check the card again if you are unsure.",
    "kerala-ign-old-age-pension-ml-06": "Enter your income and the name of your current ward member or councillor in the spaces provided. Check a reliable record if you are unsure.",
    "kerala-ign-old-age-pension-ml-08": "Answer each eligibility question truthfully: other pension, income tax, family land and years lived in Kerala. Check your records instead of guessing.",
    "kerala-ign-old-age-pension-ml-09": "Mark only the statements that are true for you: other benefits, BPL status, marital status and the other conditions printed here. Take them one at a time.",
    "kerala-agricultural-labour-pension-ml-03": "Write your present ward, house number and full address in the separate spaces. Check the address against your supporting record.",
    "kerala-agricultural-labour-pension-ml-06": "Answer each question truthfully: other pension, tax, family land and how long you have lived in Kerala. Check your records if unsure.",
    "kerala-agricultural-labour-pension-ml-09": "Mark whether your name is on the BPL list and whether you are married. Do not guess either answer.",
    "kerala-agricultural-labour-pension-ml-12": "Check whether the form asks for your welfare-fund registration proof and agricultural-labour certificate. Mark the documents you actually attach.",
}

TARGETED_TRANSLATION_OVERRIDES = {
    "eci-form-6-en-03": {
        "hi": "यहाँ अपना पहला और बीच का नाम अपने राज्य की आधिकारिक भाषा में लिखें। पहचान पत्र पर लिखा नाम देखकर वर्तनी जाँच लें।",
        "ml": "നിങ്ങളുടെ ആദ്യ പേരും ഇടപ്പേരും ഇവിടെ സംസ്ഥാനത്തിന്റെ ഔദ്യോഗിക ഭാഷയിൽ എഴുതൂ. തിരിച്ചറിയൽ രേഖയിലെ പേരുമായി ഒത്തുനോക്കി അക്ഷരങ്ങൾ ശരിയാണെന്ന് ഉറപ്പാക്കൂ.",
        "kn": "ನಿಮ್ಮ ಮೊದಲ ಮತ್ತು ಮಧ್ಯದ ಹೆಸರನ್ನು ಇಲ್ಲಿ ನಿಮ್ಮ ರಾಜ್ಯದ ಅಧಿಕೃತ ಭಾಷೆಯಲ್ಲಿ ಬರೆಯಿರಿ. ಗುರುತಿನ ಚೀಟಿಯಲ್ಲಿರುವ ಹೆಸರನ್ನು ನೋಡಿ ಅಕ್ಷರಗಳು ಸರಿಯಾಗಿವೆಯೇ ಎಂದು ಪರಿಶೀಲಿಸಿ.",
        "te": "మీ మొదటి, మధ్య పేర్లను ఇక్కడ మీ రాష్ట్ర అధికారిక భాషలో రాయండి. గుర్తింపు కార్డులో ఉన్న పేరుతో పోల్చి అక్షరాలు సరిగ్గా ఉన్నాయో చూడండి.",
    },
    "eci-form-8-en-02": {
        "hi": "अपने वोटर कार्ड पर लिखा नाम और EPIC नंबर यहाँ भरें। आगे बढ़ने से पहले हर अक्षर और अंक जाँच लें।",
        "ml": "വോട്ടർ കാർഡിലെ പേരും EPIC നമ്പറും ഇവിടെ എഴുതൂ. മുന്നോട്ട് പോകുന്നതിന് മുമ്പ് ഓരോ അക്ഷരവും അക്കവും ശരിയാണെന്ന് നോക്കൂ.",
        "kn": "ನಿಮ್ಮ ಮತದಾರರ ಚೀಟಿಯಲ್ಲಿರುವ ಹೆಸರು ಮತ್ತು EPIC ಸಂಖ್ಯೆಯನ್ನು ಇಲ್ಲಿ ಬರೆಯಿರಿ. ಮುಂದುವರಿಯುವ ಮೊದಲು ಪ್ರತಿಯೊಂದು ಅಕ್ಷರ ಮತ್ತು ಅಂಕೆಯನ್ನು ಪರಿಶೀಲಿಸಿ.",
        "te": "మీ ఓటరు కార్డులో ఉన్న పేరు, EPIC నంబరును ఇక్కడ రాయండి. ముందుకు వెళ్లే ముందు ప్రతి అక్షరం, అంకె సరిగ్గా ఉన్నాయో చూడండి.",
    },
    "pan-form-93-individual-en-01": {
        "hi": "दो हाल की रंगीन फ़ोटो रखें। छपे हुए निर्देश के अनुसार बाईं फ़ोटो के किनारे और फ़ॉर्म पर हस्ताक्षर करें। दाईं फ़ोटो पर कुछ न लिखें।",
        "ml": "അടുത്തിടെ എടുത്ത രണ്ട് കളർ ഫോട്ടോകൾ വേണം. ഫോമിലെ നിർദ്ദേശം പോലെ ഇടത് ഫോട്ടോയുടെ അരികിലും ഫോമിലും ഒപ്പ് ഇടൂ. വലത് ഫോട്ടോയിൽ ഒന്നും എഴുതരുത്.",
        "kn": "ಇತ್ತೀಚೆಗೆ ತೆಗೆದ ಎರಡು ಬಣ್ಣದ ಫೋಟೊಗಳು ಬೇಕು. ಮುದ್ರಿತ ಸೂಚನೆಯಂತೆ ಎಡ ಫೋಟೊದ ಅಂಚು ಮತ್ತು ಫಾರ್ಮಿನ ಮೇಲೆ ಸಹಿ ಮಾಡಿ. ಬಲ ಫೋಟೊದ ಮೇಲೆ ಏನೂ ಬರೆಯಬೇಡಿ.",
        "te": "ఇటీవల తీసిన రెండు రంగుల ఫోటోలు కావాలి. ఫారంలోని సూచన ప్రకారం ఎడమ ఫోటో అంచు మీద, ఫారం మీద సంతకం చేయండి. కుడి ఫోటోపై ఏమీ రాయవద్దు.",
    },
    "kerala-ign-old-age-pension-ml-05": {
        "hi": "फ़ोन नंबर, वोटर कार्ड नंबर, राशन कार्ड नंबर और आधार नंबर अलग-अलग जगह लिखें। हर नंबर अपने कार्ड से देखकर भरें। संदेह हो तो कार्ड फिर जाँचें।",
        "ml": "ഫോൺ നമ്പർ, വോട്ടർ കാർഡ് നമ്പർ, റേഷൻ കാർഡ് നമ്പർ, ആധാർ നമ്പർ എന്നിവ അതത് ഇടങ്ങളിൽ എഴുതൂ. ഓരോ നമ്പറും അതിന്റെ കാർഡ് നോക്കി പൂരിപ്പിക്കൂ. സംശയമുണ്ടെങ്കിൽ കാർഡ് വീണ്ടും പരിശോധിക്കൂ.",
        "kn": "ಫೋನ್ ಸಂಖ್ಯೆ, ಮತದಾರರ ಚೀಟಿ ಸಂಖ್ಯೆ, ಪಡಿತರ ಚೀಟಿ ಸಂಖ್ಯೆ ಮತ್ತು ಆಧಾರ್ ಸಂಖ್ಯೆಯನ್ನು ಪ್ರತ್ಯೇಕ ಜಾಗಗಳಲ್ಲಿ ಬರೆಯಿರಿ. ಪ್ರತಿಯೊಂದು ಸಂಖ್ಯೆಯನ್ನು ಅದರ ಚೀಟಿ ನೋಡಿ ತುಂಬಿರಿ. ಅನುಮಾನವಿದ್ದರೆ ಮತ್ತೆ ಪರಿಶೀಲಿಸಿ.",
        "te": "ఫోన్ నంబరు, ఓటరు కార్డు నంబరు, రేషన్ కార్డు నంబరు, ఆధార్ నంబరును వేర్వేరు చోట్ల రాయండి. ప్రతి నంబరును ఆ కార్డు చూసి నింపండి. సందేహం ఉంటే మళ్లీ కార్డును చూడండి.",
    },
}


def apply_targeted_overrides(result: dict) -> None:
    for field_id, english in ENGLISH_OVERRIDES.items():
        if field_id in TARGETED_TRANSLATION_OVERRIDES:
            result["fields"][field_id]["en"] = english
    for field_id, by_language in TARGETED_TRANSLATION_OVERRIDES.items():
        result["fields"][field_id].update(by_language)


def translate(session: requests.Session, text: str, language: str, source_language: str) -> str:
    for retry in range(4):
        try:
            response = session.post(
                "https://translate.googleapis.com/translate_a/single",
                data={"client": "gtx", "sl": source_language, "tl": language, "dt": "t", "q": text},
                timeout=40,
            )
            response.raise_for_status()
            return "".join(piece[0] for piece in response.json()[0])
        except (requests.RequestException, ValueError, IndexError, KeyError):
            if retry == 3:
                raise
            time.sleep(2 ** retry)
    raise AssertionError("unreachable")


def main() -> None:
    source_bytes = SOURCE.read_bytes()
    forms = json.loads(source_bytes)["forms"]
    fields = [field for form in forms for field in form["fields"] if not field["skip"]]
    assert len(fields) == 85
    assert all(not re.search(r"\b\d{12}\b", field["ta"]) for field in fields)
    result = {"schemaVersion": 1, "status": "DRAFT_MACHINE_TRANSLATED_UNREVIEWED",
              "sourceSha256": hashlib.sha256(source_bytes).hexdigest(),
              "note": "Static public form-guide text only. Native-speaker and form-expert review required.",
              "fields": {field["id"]: {} for field in fields}}
    with requests.Session() as session:
        for language in LANGUAGES:
            for offset in range(0, len(fields), 8):
                batch = fields[offset:offset + 8]
                original = [field["ta"] if language == "en" else result["fields"][field["id"]]["en"] for field in batch]
                translated = translate(session, f"\n{MARKER}\n".join(original), language, "ta" if language == "en" else "en")
                parts = translated.split(MARKER)
                if len(parts) != len(batch):
                    parts = [translate(session, text, language, "ta" if language == "en" else "en") for text in original]
                for field, text in zip(batch, parts):
                    clean = ENGLISH_OVERRIDES.get(field["id"], text) if language == "en" else text
                    clean = " ".join(clean.split()).strip(" .।")
                    if len(clean) < 15 or MARKER in clean:
                        raise ValueError(f"Invalid translation for {field['id']} / {language}")
                    result["fields"][field["id"]][language] = clean + ("।" if language == "hi" else ".")
            print(language, len(result["fields"]), flush=True)
    apply_targeted_overrides(result)
    assert all(set(value) == set(LANGUAGES) for value in result["fields"].values())
    OUTPUT.write_text(json.dumps(result, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(OUTPUT)


if __name__ == "__main__":
    if "--apply-targeted-overrides" in sys.argv:
        existing = json.loads(OUTPUT.read_text(encoding="utf-8"))
        apply_targeted_overrides(existing)
        OUTPUT.write_text(json.dumps(existing, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        print(f"Updated {len(TARGETED_TRANSLATION_OVERRIDES)} fixed-form guide groups")
    else:
        main()
