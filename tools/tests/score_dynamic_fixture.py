"""Probe the unknown-form classifier with prior real phone OCR on a blank form.

This measures type coverage on one public form only; it is not a general recall
benchmark and does not invoke a device or network.
"""
import json
import subprocess
import tempfile
from pathlib import Path

ROOT=Path(__file__).resolve().parents[2]
fixture=json.loads((ROOT/"docs/testing/ocr_device_baseline_2026-12-04.json").read_text(encoding="utf-8"))
labels=fixture[0]["regions"]["labels"]
with tempfile.TemporaryDirectory() as folder:
    java=ROOT/"offline-demo/src/main/java/org/sevamithra/offlinedemo/DynamicFormGuide.java"
    probe=ROOT/"tools/tests/DynamicFixtureProbe.java"
    subprocess.run(["javac","-encoding","UTF-8","-d",folder,str(java),str(probe)],check=True)
    output=subprocess.run(["java","-cp",folder,"org.sevamithra.offlinedemo.DynamicFixtureProbe"],
                          input="\n".join(labels),text=True,capture_output=True,check=True).stdout
types=output.splitlines()
required={"name","mobile","email","aadhaar","gender","dob"}
assert required.issubset(types),(required-set(types),types)
print(f"PASS: prior blank Form 6 OCR fixture had {len(labels)} lines and {len(types)} typed label candidates; {sorted(set(types))}")
