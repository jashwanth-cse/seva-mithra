"""Validate every runtime guidance branch against the installed voice vocab.

Uses local model frontend code, no device or network. Verifies that the Java
runtime tokenizer can feed the same text characters the model expects.
"""
import json
import re
import sys
from pathlib import Path

ROOT=Path(__file__).resolve().parents[2]
source=(ROOT/"offline-demo/src/main/java/org/sevamithra/offlinedemo/DynamicFormGuide.java").read_text(encoding="utf-8")
vocab=json.loads((ROOT/"offline-demo/src/main/assets/tts/runtime_vocab.json").read_text(encoding="utf-8"))
pairs=re.findall(r'main=tamil\?"([^"]+)":"([^"]+)"',source)
assert len(pairs)==13,len(pairs)
suffixes={
    "en": ["", " If this form marks it optional, you may leave it blank when you do not have that information.", " Fill this only if the printed condition applies to you."],
    "ta": ["", " படிவத்தில் இது விருப்பமானது என்று இருந்தால், தகவல் இல்லாதபோது காலியாக விடலாம்.", " இது உங்களுக்குப் பொருந்தினால் மட்டும் நிரப்புங்க."],
}
for language,index in (("en",1),("ta",0)):
    for pair in pairs:
        for suffix in suffixes[language]:
            text=pair[index]+suffix
            missing={char for char in text if char not in vocab[language]}
            assert not missing,(language,text,missing)
    if language=="en":
        sys.path.insert(0,str(ROOT/".model-cache/indic-tiny-english"))
        from indic_tiny_tts import textnorm
        from indic_tiny_tts.frontend.en_infer import normalize_en
        changed=[(english,textnorm.text_for_chars(normalize_en(english),"en")) for _,english in pairs
                 if textnorm.text_for_chars(normalize_en(english),"en")!=english]
        assert not changed,changed
        sys.path.pop(0)
        for key in tuple(sys.modules):
            if key=="indic_tiny_tts" or key.startswith("indic_tiny_tts."): del sys.modules[key]
    else:
        sys.path.insert(0,str(ROOT/".model-cache/indic-tiny-tamil"))
        from indic_tiny_tts import textnorm
        changed=[(tamil,textnorm.normalize_for_inference(tamil,"ta",latin="read",reading="translit").text)
                 for tamil,_ in pairs if textnorm.normalize_for_inference(tamil,"ta",latin="read",reading="translit").text!=tamil]
        assert not changed,changed
print("PASS: 13 runtime guide types x English/Tamil, all characters covered and normalizer-stable")
