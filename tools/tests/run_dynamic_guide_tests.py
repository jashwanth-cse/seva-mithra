"""Compile and run the device-independent dynamic guidance regression checks."""
import subprocess
import tempfile
from pathlib import Path

ROOT=Path(__file__).resolve().parents[2]
source=ROOT/"offline-demo/src/main/java/org/sevamithra/offlinedemo/DynamicFormGuide.java"
test=ROOT/"tools/tests/DynamicFormGuideScriptTest.java"
with tempfile.TemporaryDirectory() as folder:
    subprocess.run(["javac","-encoding","UTF-8","-d",folder,str(source),str(test)],check=True)
    subprocess.run(["java","-cp",folder,"org.sevamithra.offlinedemo.DynamicFormGuideScriptTest"],check=True)
