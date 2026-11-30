"""Render the current SevaMithra architecture as a self-contained SVG."""

from base64 import b64encode
from html import escape
from pathlib import Path

HERE = Path(__file__).resolve().parent
OUT = HERE.parent / "SEVAMITHRA_ARCHITECTURE.svg"
W, H = 1920, 1560
parts = []


def add(s):
    parts.append(s)


def rect(x, y, w, h, fill, stroke="none", radius=18, sw=1.5, dash=""):
    add(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{radius}" '
        f'fill="{fill}" stroke="{stroke}" stroke-width="{sw}" '
        f'{f"stroke-dasharray={chr(34)}{dash}{chr(34)}" if dash else ""}/>')


def txt(x, y, content, size=20, color="#17243A", weight=400, anchor="start"):
    add(f'<text x="{x}" y="{y}" font-size="{size}" fill="{color}" '
        f'font-family="Arial, Segoe UI, sans-serif" font-weight="{weight}" '
        f'text-anchor="{anchor}">{escape(content)}</text>')


def line(x1, y1, x2, y2, color="#64748B", width=3, dash="", arrow=False):
    marker = 'marker-end="url(#arrow)"' if arrow else ""
    add(f'<path d="M{x1} {y1} L{x2} {y2}" fill="none" stroke="{color}" '
        f'stroke-width="{width}" stroke-linecap="round" '
        f'{f"stroke-dasharray={chr(34)}{dash}{chr(34)}" if dash else ""} '
        f'{marker}/>')


def image(x, y, w, h, name, media):
    payload = b64encode((HERE / name).read_bytes()).decode("ascii")
    add(f'<image x="{x}" y="{y}" width="{w}" height="{h}" '
        f'preserveAspectRatio="xMidYMid meet" href="data:{media};base64,{payload}"/>')


def card(x, y, w, h, title, lines, fill, status="planned", logo=None):
    rect(x, y, w, h, fill, "#CBD5E1", 15, 2)
    tx = x + 22
    if logo:
        image(x + 17, y + 16, 43, 43, *logo)
        tx += 47
    txt(tx, y + 35, title, 20, "#10233F", 700)
    for i, value in enumerate(lines):
        txt(x + 22, y + 66 + i * 25, value, 17, "#41516A")


add(f'<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" '
    f'width="{W}" height="{H}" viewBox="0 0 {W} {H}">')
add('''<defs><marker id="arrow" markerWidth="11" markerHeight="11" refX="9" refY="5.5" orient="auto"><path d="M1 1 L10 5.5 L1 10" fill="none" stroke="#64748B" stroke-width="2"/></marker></defs>''')
rect(0, 0, W, H, "#F5F8FC", radius=0)
rect(0, 0, W, 144, "#12233D", radius=0)
txt(76, 64, "SevaMithra  |  Full product architecture", 42, "#FFFFFF", 750)
txt(77, 105, "Offline Android guidance · reviewed rules · private document processing", 22, "#C9D8EA")
image(1710, 34, 130, 77, "android-robot.svg", "image/svg+xml")

rect(58, 168, 1804, 1136, "#FFFFFF", "#8097B2", 25, 3)
rect(75, 183, 442, 42, "#EAF7EF", radius=21)
txt(101, 211, "ANDROID PHONE · PRIVACY BOUNDARY", 19, "#136B43", 750)
txt(1819, 210, "No app Internet permission  •  No citizen data cloud path", 17, "#396851", 650, "end")

# Experience layer.
rect(82, 245, 1756, 193, "#EAF4FF", "#B5D8FA", 20, 2)
txt(110, 280, "01  USER EXPERIENCE", 23, "#155E9D", 800)
card(110, 300, 390, 114, "Choose language + form", ["6 UI languages; local picker", "Private CameraX photo capture"], "#FFFFFF", "built")
card(527, 300, 390, 114, "Field-by-field guide", ["Zoomable form; yellow text highlight", "Reviewed captions + offline speech"], "#FFFFFF", "built")
card(944, 300, 390, 114, "Source documents", ["User adds only relevant documents", "Inspect source and correct values"], "#FFFFFF")
card(1361, 300, 449, 114, "Filled-form review", ["Proposals only with source evidence", "Uncertain answers stay blank"], "#FFFFFF")
for a, b in [(500, 527), (917, 944), (1334, 1361)]:
    line(a, 356, b, 356, arrow=True)

# Workflow / orchestration layer.
rect(82, 462, 1756, 187, "#F2EDFF", "#D2C1F5", 20, 2)
txt(110, 497, "02  APPLICATION WORKFLOW + SAFETY GATES", 23, "#6D45A6", 800)
card(110, 516, 390, 108, "Session controller", ["Local state and bounded memory", "No implicit export or clipboard"], "#FFFFFF", "planned")
card(527, 516, 390, 108, "Form + revision gate", ["Match exact supported guide", "Confirm / retake when uncertain"], "#FFFFFF", "planned")
card(944, 516, 390, 108, "Field + source mapping", ["Reviewed rule → candidate value", "Confidence checks; visible evidence"], "#FFFFFF", "planned")
card(1361, 516, 449, 108, "Human review gate", ["User confirms or edits each answer", "No silent submission or autofill"], "#FFFFFF", "planned")
for a, b in [(500, 527), (917, 944), (1334, 1361)]:
    line(a, 568, b, 568, arrow=True)

# On-device intelligence layer.
rect(82, 674, 1756, 206, "#FFF4E5", "#F2CF9B", 20, 2)
txt(110, 710, "03  ON-DEVICE RECOGNITION + MATCHING", 23, "#A35B11", 800)
card(110, 730, 390, 124, "ML Kit OCR", ["Bundled Latin recognizer", "Text lines + bounding boxes"], "#FFFFFF", "built", ("mlkit.png", "image/png"))
card(527, 730, 390, 124, "EmbeddingGemma", ["LiteRT + tokenizer + 300M model", "Matches OCR to known field IDs"], "#FFFFFF", "built", ("gemma.svg", "image/svg+xml"))
card(944, 730, 390, 124, "Match validation", ["Phrase + layout constraints", "Reject low-confidence field matches"], "#FFFFFF", "planned")
card(1361, 730, 449, 124, "Document extraction", ["Local OCR + typed value parsers", "Source region tied to each proposal"], "#FFFFFF", "planned")
for a, b in [(500, 527), (917, 944), (1334, 1361)]:
    line(a, 789, b, 789, arrow=True)

# Knowledge and sensitive state.
rect(82, 905, 1756, 171, "#E9F8F6", "#A9DBD2", 20, 2)
txt(110, 942, "04  LOCAL KNOWLEDGE + DATA", 23, "#147D70", 800)
card(110, 962, 390, 90, "Reviewed form package", ["Versioned fields + document rules"], "#FFFFFF", "planned")
card(527, 962, 390, 90, "Guidance + language text", ["Reviewed scripts; no model-generated rules"], "#FFFFFF", "built")
card(944, 962, 390, 90, "Session memory", ["Images, OCR text, candidate values"], "#FFFFFF", "planned")
card(1361, 962, 449, 90, "Encrypted private vault", ["Retained docs only, opt-in policy TBD"], "#FFFFFF", "planned")

# Cross-cutting trust controls.
rect(82, 1101, 1756, 174, "#EAF0F8", "#ACC0D9", 20, 2)
txt(110, 1138, "05  CROSS-CUTTING SECURITY + DEVICE SERVICES", 23, "#275078", 800)
card(110, 1157, 390, 91, "Process isolation", ["App UID + SELinux; no exposed IPC"], "#FFFFFF")
card(527, 1157, 390, 91, "Runtime hardening", ["Signed release; no untrusted code/models"], "#FFFFFF")
card(944, 1157, 390, 91, "Screen capture defense", ["App-wide FLAG_SECURE; overlay guard"], "#FFFFFF")
card(1361, 1157, 449, 91, "Storage + data lifecycle", ["Keystore; no backup; delete on request"], "#FFFFFF")

# Vertical lane relationships, drawn on layer gutters and not across text.
for x in [305, 722, 1139, 1585]:
    line(x, 438, x, 462, "#64748B", 3, arrow=True)
    line(x, 649, x, 674, "#64748B", 3, arrow=True)
    line(x, 880, x, 905, "#64748B", 3, arrow=True)
    line(x, 1076, x, 1101, "#64748B", 3, arrow=True)

# Bottom key and trust notes.
rect(58, 1325, 1804, 181, "#FFFFFF", "#C7D3E1", 18, 2)
txt(85, 1365, "KEY", 21, "#23364F", 800)
line(205, 1357, 266, 1357, arrow=True)
txt(287, 1363, "local data/control flow", 18, "#40516A")
txt(718, 1363, "Layer 05 applies to every stage; the outer frame is the device boundary.", 18, "#40516A")
txt(85, 1412, "TRUST BOUNDARY", 18, "#23364F", 800)
txt(295, 1412, "App memory is isolated from ordinary apps; TTS gets guidance only, never identity values.", 18, "#40516A")
txt(295, 1442, "FLAG_SECURE blocks normal capture. Rooted OS, privileged capture, and external cameras remain outside app control.", 18, "#40516A")
txt(85, 1480, "Source: SevaMithra docs/PROJECT_CONTEXT.md  ·  Architecture as of 30 Nov 2026  ·  Android robot © Google, CC BY 3.0; Android is a trademark of Google LLC.", 15, "#65758B")
add('</svg>')
OUT.write_text("\n".join(parts), encoding="utf-8")
print(OUT)
