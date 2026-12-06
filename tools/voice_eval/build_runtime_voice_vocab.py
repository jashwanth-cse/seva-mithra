"""Export the pinned English/Tamil character vocabularies for offline Android text.

Only vocabulary symbols are exported. ONNX weights remain subject to the
existing pinned voice catalog and are not checked into the repository.
"""
import json
from pathlib import Path

ROOT=Path(__file__).resolve().parents[2]
out={}
for code,name in (("en","english"),("ta","tamil")):
    config=json.loads((ROOT/f".model-cache/indic-tiny-{name}/config.json").read_text(encoding="utf-8"))
    vocab=config["vocab"]
    assert vocab["mode"]=="chr" and (code!="en" or vocab.get("en_mode")=="chr")
    out[code]={symbol[2:]:index for index,symbol in enumerate(vocab["symbols"]) if symbol.startswith("c:")}
target=ROOT/"offline-demo/src/main/assets/tts/runtime_vocab.json"
target.write_text(json.dumps(out,ensure_ascii=False,separators=(",",":"))+"\n",encoding="utf-8")
print(f"Wrote {target} ({len(out['en'])} English and {len(out['ta'])} Tamil symbols)")
