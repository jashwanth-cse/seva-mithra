"""Desktop-only synthesis check for composed English and Tamil guidance."""
import json
import math
import sys
import time
from pathlib import Path

import numpy as np

ROOT=Path(__file__).resolve().parents[2]
cases={
    "en":"Write an email address you use here. Check its letters and symbols after writing. If this form marks it optional, you may leave it blank when you do not have that information.",
    "ta":"நீங்க பயன்படுத்தும் மின்னஞ்சல் முகவரியை இங்கே எழுதுங்க. எழுதின பிறகு எழுத்துகளையும் குறிகளையும் சரிபாருங்க. படிவத்தில் இது விருப்பமானது என்று இருந்தால், தகவல் இல்லாதபோது காலியாக விடலாம்.",
}
results={}
for code,name in (("en","english"),("ta","tamil")):
    folder=ROOT/f".model-cache/indic-tiny-{name}"
    sys.path.insert(0,str(folder))
    from indic_tiny_tts import TinyTTSOnnx
    start=time.perf_counter();tts=TinyTTSOnnx.from_pretrained(str(folder),threads=2)
    load_ms=round((time.perf_counter()-start)*1000)
    start=time.perf_counter();audio=tts.synthesize(cases[code],voice="female",seed=0)
    synthesis_ms=round((time.perf_counter()-start)*1000)
    rms=float(np.sqrt(np.mean(np.square(audio,dtype=np.float64))))
    assert audio.size>0 and np.isfinite(audio).all() and math.isfinite(rms) and rms>0.001
    results[code]={"loadMs":load_ms,"synthesisMs":synthesis_ms,"audioSeconds":round(audio.size/tts.sample_rate,2),"rms":round(rms,4)}
    del tts
    sys.path.pop(0)
    for key in tuple(sys.modules):
        if key=="indic_tiny_tts" or key.startswith("indic_tiny_tts."):del sys.modules[key]
target=ROOT/"docs/testing/dynamic_voice_desktop_2026-12-06.json"
target.write_text(json.dumps(results,indent=2)+"\n",encoding="utf-8")
print("PASS: English and Tamil dynamic guidance produced non-silent offline desktop audio",results)
