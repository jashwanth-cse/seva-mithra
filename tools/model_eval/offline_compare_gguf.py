"""Run the same form questions through a local GGUF and a local llama.cpp binary.

No model, prompt, PDF page, or output is sent outside this process. The binary is
invoked with an absolute local model path and no repository/download options.
"""
import argparse
import ctypes
import json
from pathlib import Path
import subprocess
import time

from offline_compare import CASES, ROOT, deny_network, find_context, page_lines

def memory_mib(process):
    if not hasattr(process, "_handle"):
        return None
    class Counters(ctypes.Structure):
        _fields_ = [("cb", ctypes.c_ulong), ("PageFaultCount", ctypes.c_ulong)] + [
            (name, ctypes.c_size_t) for name in (
                "PeakWorkingSetSize", "WorkingSetSize", "QuotaPeakPagedPoolUsage",
                "QuotaPagedPoolUsage", "QuotaPeakNonPagedPoolUsage",
                "QuotaNonPagedPoolUsage", "PagefileUsage", "PeakPagefileUsage")]
    counters = Counters()
    counters.cb = ctypes.sizeof(counters)
    psapi = ctypes.WinDLL("Psapi.dll")
    psapi.GetProcessMemoryInfo.argtypes = [ctypes.c_void_p, ctypes.c_void_p, ctypes.c_ulong]
    if psapi.GetProcessMemoryInfo(process._handle, ctypes.byref(counters), counters.cb):
        return round(counters.WorkingSetSize / 1048576, 1)
    return None

def prompt_for(label, context, language, style):
    if style == "minimal":
        return (("தமிழில் எளிய பேச்சு வழக்கில், இந்த இடத்தில் யாருடைய எந்தத் தகவலை எழுத வேண்டும் என்று "
                 "இரண்டு வாக்கியங்களில் சொல்லுங்கள். ஊகித்து விதிகள் சொல்ல வேண்டாம். "
                 if language == "ta" else
                 "In two plain English sentences, explain whose information belongs in this field and what to write. ")
                + "Field: " + label)
    instruction = ("தமிழில் மட்டும், எளிய பேச்சு வழக்கில் இரண்டு வாக்கியங்களில் பதில் சொல்லுங்கள். "
                   if language == "ta" else "Answer in two plain English sentences. ")
    return (instruction + "You are helping a person fill ONLY the named field. Context may mention "
            "other fields; ignore them. Explain whose information is requested and what to enter. "
            "Use only a condition printed for this exact field. Never invent required documents, "
            "eligibility, or legal rules. If the field is unclear, say so.\n"
            f"Field: {label}\nNearby text: {context}")

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--model", type=Path, required=True)
    parser.add_argument("--llama-cli", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--limit", type=int, default=len(CASES))
    parser.add_argument("--style", choices=("minimal", "focused"), default="focused")
    args = parser.parse_args()
    deny_network()
    if not args.model.is_file() or not args.llama_cli.is_file():
        raise SystemExit("Local model or llama-cli binary missing")
    rows = []
    for relative, page, needle, language in CASES[:args.limit]:
        lines, source = page_lines(ROOT / relative, page)
        label, context = find_context(lines, needle)
        row = dict(document=Path(relative).name, page=page, label=label,
                   language=language, text_source=source)
        if label is None:
            row["error"] = "Field text not found in local PDF extraction"
            rows.append(row)
            continue
        prompt = prompt_for(label, context, language, args.style)
        formatted_prompt = "<start_of_turn>user\n" + prompt + "<end_of_turn>\n<start_of_turn>model\n"
        command = [str(args.llama_cli), "-m", str(args.model), "-ngl", "0",
                   "-c", "1024", "-n", "128", "-t", "4", "--temp", "0",
                   "--no-display-prompt", "--no-warmup", "--simple-io", "-no-cnv",
                   "-p", formatted_prompt]
        began = time.perf_counter()
        with args.output.with_suffix(".stderr.log").open("a", encoding="utf-8") as err:
            process = subprocess.Popen(command, stdout=subprocess.PIPE, stderr=err,
                                       text=True, encoding="utf-8", errors="replace")
            peak = 0.0
            while process.poll() is None:
                value = memory_mib(process)
                peak = max(peak, value or 0)
                time.sleep(0.1)
            output, _ = process.communicate(timeout=5)
        row["output"] = output.strip()
        row["exit_code"] = process.returncode
        row["generation_s"] = round(time.perf_counter() - began, 2)
        row["peak_working_set_mib"] = round(peak, 1)
        row["tamil_letters"] = sum(0x0B80 <= ord(c) <= 0x0BFF for c in row["output"])
        rows.append(row)
        print(row["document"], language, row["generation_s"], row["output"][:120], flush=True)
    args.output.write_text(json.dumps(dict(model=args.model.name, style=args.style,
                                            desktop_only=True, cases=rows),
                                      ensure_ascii=False, indent=2), encoding="utf-8")

if __name__ == "__main__":
    main()
