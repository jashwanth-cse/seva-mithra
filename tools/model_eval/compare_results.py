"""Join the local generator probe with the current app fallback, without network."""
import json
from pathlib import Path
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / "offline-demo/src/main/java/org/sevamithra/offlinedemo/DynamicFormGuide.java"
PROBE = ROOT / "tools/model_eval/DynamicGuidanceProbe.java"
QWEN = ROOT / "docs/testing/qwen_offline_probe.json"
OUTPUT = ROOT / "docs/testing/offline_model_comparison.json"

def main():
    data = json.loads(QWEN.read_text(encoding="utf-8"))
    rows = data["cases"]
    with tempfile.TemporaryDirectory() as temp:
        subprocess.run(["javac", "-encoding", "UTF-8", "-d", temp,
                        str(SOURCE), str(PROBE)], check=True)
        input_text = "\n".join((row["language"] + "\t" + (row["label"] or ""))
                               for row in rows) + "\n"
        result = subprocess.run(["java", "-Dfile.encoding=UTF-8", "-cp", temp,
                                 "org.sevamithra.offlinedemo.DynamicGuidanceProbe"],
                                input=input_text, text=True, encoding="utf-8",
                                capture_output=True, check=True)
    outputs = result.stdout.splitlines()
    if len(outputs) != len(rows):
        raise RuntimeError("Rule probe returned the wrong number of rows")
    for row, output in zip(rows, outputs):
        row["rule_type"], row["rule_guidance"] = output.split("\t", 1)
    historic = json.loads((ROOT / "embeddinggemma-test/scored.json").read_text(encoding="utf-8"))["summary"]
    joined = {"caution": "Different task sets: historic EmbeddingGemma scores are PAN-only retrieval; Qwen and rules use the eight selected questions across seven PDFs. None proves whole-form accuracy.",
              "embeddinggemma_historic_pan_only": historic, "qwen": data}
    OUTPUT.write_text(json.dumps(joined, ensure_ascii=False, indent=2), encoding="utf-8")
    print("Rule matches:", sum(row["rule_type"] != "NO_MATCH" for row in rows), "/", len(rows))
    print("Qwen nonempty:", sum(bool(row.get("output")) for row in rows), "/", len(rows))
    print("Wrote", OUTPUT)

if __name__ == "__main__":
    main()
