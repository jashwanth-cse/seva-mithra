"""Cycle six UI languages on an already-open blank form on a connected phone.

Run only after opening a known blank test form in SevaMithra. The script stops
if another app has focus. It records UI text and controls, not a user document.
"""
from __future__ import annotations

import json
import argparse
import subprocess
import time
import xml.etree.ElementTree as ET
from pathlib import Path


OPTIONS = {"en": 1000, "ta": 1210, "hi": 1415, "ml": 1620, "kn": 1825, "te": 2030}


def adb(*args: str) -> bytes:
    return subprocess.check_output(["adb", *args], stderr=subprocess.STDOUT)


def ensure_app() -> None:
    focused = adb("shell", "dumpsys", "window").decode(errors="replace")
    if "org.sevamithra.offlinedemo" not in next((line for line in focused.splitlines() if "mCurrentFocus" in line), ""):
        raise RuntimeError("SevaMithra lost focus; stopping to avoid touching another app")


def nodes() -> list[dict[str, str]]:
    adb("shell", "uiautomator", "dump", "/sdcard/seva-language-audit.xml")
    root = ET.fromstring(adb("shell", "cat", "/sdcard/seva-language-audit.xml"))
    return [node.attrib for node in root.iter("node") if node.get("text")]


def voice_lines() -> list[str]:
    log = adb("logcat", "-d", "-v", "brief", "-s", "SevaMithraVoice").decode(errors="replace")
    return [line for line in log.splitlines() if "SevaMithraVoice" in line]


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("output", type=Path)
    parser.add_argument("--speak", action="store_true")
    parser.add_argument("--languages", default=",".join(OPTIONS), help="Comma-separated subset, in test order")
    args = parser.parse_args()
    output = args.output
    selected = args.languages.split(",")
    if any(code not in OPTIONS for code in selected):
        raise ValueError("Unsupported language in --languages")
    observations = json.loads(output.read_text(encoding="utf-8")) if output.exists() else []
    for code in selected:
        y = OPTIONS[code]
        ensure_app()
        for attempt in range(3):
            adb("shell", "input", "tap", "900", "210")
            time.sleep(0.5)
            if any("Choose your language" in n["text"] for n in nodes()):
                break
            time.sleep(1)
        else:
            raise RuntimeError("Language picker did not open")
        adb("shell", "input", "tap", "500", str(y))
        time.sleep(2.5)
        ensure_app()
        screen = nodes()
        title = next((n["text"] for n in screen if "  ·  1/" in n["text"]), "")
        guide = next((n["text"] for n in screen if n.get("bounds", "").startswith("[33,1619]")), "")
        voice = next((n for n in screen if n.get("bounds", "").startswith("[33,1927]")), {})
        observation = {"language": code, "fieldTitle": title, "guidance": guide,
                       "voiceEnabled": voice.get("enabled") == "true",
                       "pageArrows": sum(n["text"] == "›" for n in screen)}
        if args.speak and observation["voiceEnabled"]:
            previous = len(voice_lines())
            adb("shell", "input", "tap", "260", "2000")
            deadline = time.monotonic() + 75
            while time.monotonic() < deadline:
                time.sleep(1)
                new_lines = voice_lines()[previous:]
                events = [line for line in new_lines if f"language={code}" in line or "Playback failed:" in line]
                if events:
                    observation["voiceLog"] = events[-1]
                    observation["voiceSuccess"] = "firstAudioMs=" in events[-1]
                    break
            else:
                observation["voiceLog"] = "timeout waiting for voice completion"
                observation["voiceSuccess"] = False
            # The completion log is written before the UI-thread callback
            # re-enables Listen. Wait so the next header tap is not swallowed.
            for _ in range(10):
                if any(n.get("bounds", "").startswith("[33,1927]") and n.get("enabled") == "true" for n in nodes()):
                    break
                time.sleep(0.5)
        observations.append(observation)
        print(code, title.encode("unicode_escape").decode(), "voice=", observation["voiceEnabled"])
        output.write_text(json.dumps(observations, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
