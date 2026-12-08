"""Desktop-only, no-network probe of locally installed LiteRT-LM models.

The listed PDF questions are test annotations, never application rules.
"""
import argparse
import ctypes
import json
import os
from pathlib import Path
import socket
import subprocess
import tempfile
import time

import pymupdf

ROOT = Path(__file__).resolve().parents[2]
TESSERACT = Path(r"C:\Program Files\Tesseract-OCR\tesseract.exe")
CASES = [
    ("sample_docs/PASSPORT_FORM.pdf", 1, "Father/Legal Guardian's Full Name", "ta"),
    ("sample_docs/learner's license.pdf", 2, "Aadhaar Card Number", "en"),
    ("test forms/Form-93 New PAN.pdf", 1, "B. Name (as per Aadhaar)", "ta"),
    ("test forms/Form-93 New PAN.pdf", 2, "Name of parent to be printed", "en"),
    ("test forms/Form_6_Voter ID.pdf", 1, "Email ID of Self", "ta"),
    ("test forms/Voter ID Correction.pdf", 2, "Relation Name", "en"),
    ("test forms/Indira Gandhi National Old Age Pension.pdf", 1, "പമസാബബൈല്‍ നമ്പര്‍", "ta"),
    ("test forms/Agricultural Labour Pension form.pdf", 1, "പമസാബബൈല്‍ നമ്പര്‍", "en"),
    ("sample_docs/PASSPORT_FORM.pdf", 1, "Mother’s Full Name", "en"),
    ("sample_docs/PASSPORT_FORM.pdf", 1, "Place of Birth", "ta"),
    ("sample_docs/learner's license.pdf", 1, "Class of Vehicles (COV)", "ta"),
    ("sample_docs/learner's license.pdf", 3, "Particulars of existing Licence", "en"),
    ("test forms/Form_6_Voter ID.pdf", 2, "Document for proof  of residence", "en"),
    ("test forms/Voter ID Correction.pdf", 2, "Please correct my following details", "ta"),
]

def deny_network():
    os.environ["HF_HUB_OFFLINE"] = "1"
    os.environ["TRANSFORMERS_OFFLINE"] = "1"
    def denied(*_args, **_kwargs):
        raise RuntimeError("Network disabled in offline model evaluation")
    socket.socket.connect = denied
    socket.create_connection = denied

def peak_mib():
    if os.name != "nt":
        return None
    class Counters(ctypes.Structure):
        _fields_ = [("cb", ctypes.c_ulong), ("PageFaultCount", ctypes.c_ulong)] + [
            (name, ctypes.c_size_t) for name in (
                "PeakWorkingSetSize", "WorkingSetSize", "QuotaPeakPagedPoolUsage",
                "QuotaPagedPoolUsage", "QuotaPeakNonPagedPoolUsage",
                "QuotaNonPagedPoolUsage", "PagefileUsage", "PeakPagefileUsage")]
    c = Counters()
    c.cb = ctypes.sizeof(c)
    kernel = ctypes.WinDLL("Kernel32.dll")
    kernel.GetCurrentProcess.restype = ctypes.c_void_p
    psapi = ctypes.WinDLL("Psapi.dll")
    psapi.GetProcessMemoryInfo.argtypes = [ctypes.c_void_p, ctypes.c_void_p, ctypes.c_ulong]
    if not psapi.GetProcessMemoryInfo(kernel.GetCurrentProcess(), ctypes.byref(c), c.cb):
        return None
    return round(c.PeakWorkingSetSize / 1048576, 1)

def page_lines(path, number):
    with pymupdf.open(path) as pdf:
        page = pdf[number - 1]
        text = page.get_text("text")
        if text.strip():
            return [x.strip() for x in text.splitlines() if x.strip()], "pdf-text"
        if not TESSERACT.is_file():
            raise RuntimeError("Local Tesseract is required for image-only PDF")
        with tempfile.TemporaryDirectory() as temp:
            image = Path(temp) / "page.png"
            page.get_pixmap(matrix=pymupdf.Matrix(2, 2), alpha=False).save(image)
            run = subprocess.run([str(TESSERACT), str(image), "stdout", "-l", "eng"],
                                 capture_output=True, text=True, encoding="utf-8",
                                 errors="replace", check=True)
            return [x.strip() for x in run.stdout.splitlines() if x.strip()], "desktop-ocr"

def find_context(lines, needle):
    target = needle.casefold().replace("\u200d", "")
    for index, line in enumerate(lines):
        if target in line.casefold().replace("\u200d", ""):
            return line, " | ".join(lines[max(0, index - 2):index + 4])[:450]
    return None, None

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--model", required=True, type=Path)
    parser.add_argument("--output", required=True, type=Path)
    parser.add_argument("--limit", type=int, default=len(CASES))
    parser.add_argument("--prompt-style", choices=("context", "minimal", "focused"), default="context")
    args = parser.parse_args()
    deny_network()
    from litert_lm import Engine, interfaces
    if not args.model.is_file():
        raise SystemExit(f"Local model missing: {args.model}")
    rows = []
    for relative, page, needle, language in CASES[:args.limit]:
        lines, source = page_lines(ROOT / relative, page)
        label, context = find_context(lines, needle)
        rows.append(dict(document=Path(relative).name, page=page, language=language,
                         label=label, context=context, source=source, found=label is not None))
    began = time.perf_counter()
    engine = Engine(str(args.model), max_num_tokens=768)
    init_s = round(time.perf_counter() - began, 2)
    for row in rows:
        if not row["found"]:
            continue
        language = "spoken Tamil" if row["language"] == "ta" else "simple spoken English"
        if args.prompt_style == "focused":
            language_rule = ("தமிழ் எழுத்துகளில் மட்டும் இரண்டு எளிய வாக்கியங்கள் எழுதுங்கள். "
                             if row["language"] == "ta" else "Write exactly two simple English sentences. ")
            prompt = (language_rule + "You are helping the applicant fill only the FIELD named below. "
                      "Nearby text can contain other fields; do not tell the user to fill any other field. "
                      "Explain whose information belongs here and what to copy or choose. "
                      "Use a printed condition only when it applies to this exact field. "
                      "Do not invent required documents, eligibility, or form rules. "
                      "If the field meaning is unclear, say so.\n"
                      f"FIELD: {row['label']}\nPRINTED CONTEXT: {row['context']}")
        elif args.prompt_style == "minimal":
            instruction = ("இந்தப் படிவ இடத்தில் என்ன எழுத வேண்டும் என்று தமிழில் இரண்டு எளிய வாக்கியங்களில் சொல்லுங்கள். "
                           "தெரியாத விதிகளை உருவாக்க வேண்டாம். " if row["language"] == "ta" else
                           "In two simple sentences, say what the applicant should write in this field. "
                           "Do not invent any rule. ")
            prompt = instruction + "Field: " + row["label"]
        else:
            prompt = (f"Explain to someone filling a paper form, in {language}, what to write "
                      "for this field and why. Use only the printed context below. Do not invent "
                      "accepted documents, eligibility, or legal rules. If unreadable, say you "
                      "cannot safely explain it. Two short sentences.\n"
                      f"Field: {row['label']}\nNearby printed text: {row['context']}")
        conversation = engine.create_conversation(
            max_output_tokens=128,
            thinking_config=interfaces.ThinkingConfig(enable_thinking=False))
        began = time.perf_counter()
        try:
            row["output"] = str(conversation.send_message(prompt)).strip()
            row["generation_s"] = round(time.perf_counter() - began, 2)
            row["peak_working_set_mib"] = peak_mib()
            row["tamil_letters"] = sum(0x0B80 <= ord(char) <= 0x0BFF for char in row["output"])
        except Exception as error:
            row["error"] = type(error).__name__ + ": " + str(error)[:200]
        finally:
            conversation.close()
        print(row["document"], row["language"], row.get("generation_s"),
              row.get("output", row.get("error", ""))[:110], flush=True)
    engine.close()
    result = dict(model=args.model.name, model_bytes=args.model.stat().st_size,
                  prompt_style=args.prompt_style,
                  init_s=init_s, desktop_only=True, network="Python sockets blocked",
                  cases=rows)
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(result, ensure_ascii=False, indent=2), encoding="utf-8")

if __name__ == "__main__":
    main()
