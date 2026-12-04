"""Exercise six languages on an already-open blank, pinned Form 6 PDF.

The script reads accessibility labels and voice completion logs only. It never
copies a citizen document or OCR text. Stop if another app gains focus.
"""
from __future__ import annotations

import json
import argparse
import re
import subprocess
import time
import xml.etree.ElementTree as ET
from pathlib import Path


PACKAGE = "org.sevamithra.offlinedemo"
LANGUAGES = {"en": "English", "ta": "தமிழ்", "hi": "हिन्दी", "ml": "മലയാളം", "kn": "ಕನ್ನಡ", "te": "తెలుగు"}
FIELD = "eci-form-6-en-02"
UI_STRINGS = json.loads(Path("offline-demo/src/main/assets/ui_strings.json").read_text(encoding="utf-8"))


def adb(*args: str) -> str:
    return subprocess.check_output(["adb", *args], stderr=subprocess.STDOUT).decode("utf-8", errors="replace")


def nodes() -> list[dict[str, str]]:
    focus = adb("shell", "dumpsys", "window")
    line = next((line for line in focus.splitlines() if "mCurrentFocus" in line), "")
    if PACKAGE not in line:
        raise RuntimeError(f"App lost focus: {line}")
    adb("shell", "uiautomator", "dump", "/sdcard/seva-fixed-smoke.xml")
    return [node.attrib for node in ET.fromstring(adb("shell", "cat", "/sdcard/seva-fixed-smoke.xml")).iter("node")]


def tap(node: dict[str, str]) -> None:
    x0, y0, x1, y1 = map(int, re.findall(r"\d+", node["bounds"]))
    adb("shell", "input", "tap", str((x0 + x1) // 2), str((y0 + y1) // 2))


def wait_for(predicate, seconds: int = 15) -> list[dict[str, str]]:
    deadline = time.monotonic() + seconds
    while time.monotonic() < deadline:
        screen = nodes()
        if predicate(screen):
            return screen
        time.sleep(0.6)
    raise TimeoutError("Expected app screen did not appear")


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--start", choices=list(LANGUAGES), default="en")
    args = parser.parse_args()
    output = Path("docs/testing/mvp_fixed_form_six_language_phone_2026-12-04.json")
    observations = json.loads(output.read_text(encoding="utf-8")) if args.start != "en" and output.exists() else []
    for code, label in list(LANGUAGES.items())[list(LANGUAGES).index(args.start):]:
        current = nodes()
        if not any("1/16" in n.get("text", "") for n in current):
            raise RuntimeError("Open page 1 of the pinned blank Form 6 PDF first")
        selector = next(n for n in current if n.get("content-desc", "").startswith(("Language:", "भाषा:", "மொழி:", "ഭാഷ:", "ಭಾಷೆ:", "భాష:")))
        tap(selector)
        picker = wait_for(lambda x: any(n.get("content-desc") == label for n in x))
        tap(next(n for n in picker if n.get("content-desc") == label))
        screen = wait_for(lambda x: any("1/16" in n.get("text", "") for n in x), 30)
        title = next(n["text"] for n in screen if "1/16" in n.get("text", ""))
        texts = [n["text"] for n in screen if n.get("text")]
        guide = next((value for value in texts if len(value) > 90 and value != title), "")
        listen = next((n for n in screen if n.get("class") == "android.widget.Button" and
                       n.get("text") == UI_STRINGS[code]["listen_short"]), None)
        if not guide or not listen or listen.get("enabled") != "true":
            raise AssertionError(f"Missing {code} guidance or installed voice: {texts}")
        log_before = adb("logcat", "-d", "-s", "SevaMithraVoice")
        tap(listen)
        deadline = time.monotonic() + 75
        voice_line = ""
        while time.monotonic() < deadline:
            time.sleep(1)
            new = adb("logcat", "-d", "-s", "SevaMithraVoice")
            if len(new) > len(log_before):
                for line in new[len(log_before):].splitlines():
                    if f"language={code} field={FIELD}" in line or "Playback failed:" in line:
                        voice_line = line
                        break
            if voice_line:
                break
        observation = {"language": code, "fieldTitle": title, "guidance": guide,
                       "voiceSuccess": "firstAudioMs=" in voice_line, "voiceLog": voice_line}
        observations.append(observation)
        output.write_text(json.dumps(observations, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        print(code, "guide", bool(guide), "voice", observation["voiceSuccess"], flush=True)
    assert all(row["voiceSuccess"] for row in observations)


if __name__ == "__main__":
    main()
