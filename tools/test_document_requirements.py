"""Validate checked-in offline document rules without relying on the app UI."""
import json
import hashlib
from pathlib import Path

ASSETS = Path(__file__).resolve().parents[1] / "offline-demo/src/main/assets"
rules = json.loads((ASSETS / "document_requirements.json").read_text(encoding="utf-8"))
ui = json.loads((ASSETS / "document_ui.json").read_text(encoding="utf-8"))
names = json.loads((ASSETS / "document_names_localized.json").read_text(encoding="utf-8"))
intake = json.loads((ASSETS / "document_intake_ui.json").read_text(encoding="utf-8"))
fixed = json.loads((ASSETS / "fixed_form_reference.json").read_text(encoding="utf-8"))
assert rules["schemaVersion"] == 1
assert rules["verifiedOn"] == "2026-12-08"
assert len(rules["forms"]) == 2
langs = {"en", "ta", "hi", "ml", "kn", "te"}
assert langs <= ui.keys()
for lang in langs:
    assert len(ui[lang]["form8_purpose_choices"]) == 4
    assert ui[lang]["form8_purpose_title"]
    assert ui[lang]["other_route"]
    for key in ("review_only", "capture_title", "take_photo", "choose_image", "check_details", "confirm", "wrong_type", "unreadable", "invalid"):
        assert intake[lang][key]

by_id = {fid: form for form in rules["forms"] for fid in form["ids"]}
assert "eci-form-6-en-supplied" in by_id
assert "eci-form-8-en-supplied" in by_id
assert "eci-form-6-en" not in by_id and "eci-form-8-en" not in by_id
fixed_by_id = {form["id"]: form for form in fixed["forms"]}
for form_id, filename in (("eci-form-6-en-supplied", "Form_6_Voter ID.pdf"),
                          ("eci-form-8-en-supplied", "Voter ID Correction.pdf")):
    pdf = ASSETS.parents[3] / "test forms" / filename
    assert pdf.is_file()
    assert hashlib.sha256(pdf.read_bytes()).hexdigest() == fixed_by_id[form_id]["sha256"]
form6 = by_id["eci-form-6-en-supplied"]
assert {r["id"] for r in form6["requirements"]} == {"photo", "age_proof", "residence_proof"}
age = next(r for r in form6["requirements"] if r["id"] == "age_proof")
address = next(r for r in form6["requirements"] if r["id"] == "residence_proof")
assert "aadhaar_card" in age["options"] and "aadhaar_card" in address["options"]
assert "pan_card" in age["options"] and "pan_card" not in address["options"]
assert all("aadhaar_card" not in r["options"] for r in by_id["eci-form-8-en-supplied"]["requirements"] if r["id"] == "existing_epic_number")

for form in rules["forms"]:
    assert form["source"].startswith("https://voters.eci.gov.in/")
    seen = set()
    for req in form["requirements"]:
        assert req["id"] not in seen
        seen.add(req["id"])
        assert req["options"] and len(req["options"]) == len(set(req["options"]))
        assert req["kind"] in {"required", "any_one", "conditional", "information"}
        for lang in langs:
            assert names["requirements"][req["id"]][lang]
            for option in req["options"]:
                assert names["documents"][option][lang]
for purpose in ("shift", "correct", "replace", "disability"):
    selected = [r for r in by_id["eci-form-8-en-supplied"]["requirements"]
                if not r.get("when") or r["when"] == purpose]
    assert len(selected) == 2
    assert sum("when" in r for r in selected) == 1
print("Document rule schema, alternatives, branches and six locales: PASS")
