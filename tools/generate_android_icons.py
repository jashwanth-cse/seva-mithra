"""Package the supplied app-logo.png as full-colour Android launcher assets.

Adaptive foreground uses the logo unchanged within the safe centre. We omit a
monochrome layer; Android 16 QPR2 launchers may still theme it automatically
if the user enables themed icons.
"""
from pathlib import Path
from PIL import Image


ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "offline-demo/src/main/res"
source = Image.open(ROOT / "app-logo.png").convert("RGBA")
alpha = source.getchannel("A")
art = source.crop(alpha.getbbox())
CREAM = (255, 252, 245, 255)


def fit(canvas_size: int, art_fraction: float, background: bool) -> Image.Image:
    canvas = Image.new("RGBA", (canvas_size, canvas_size), CREAM if background else (0, 0, 0, 0))
    limit = int(canvas_size * art_fraction)
    image = art.copy()
    image.thumbnail((limit, limit), Image.Resampling.LANCZOS)
    canvas.alpha_composite(image, ((canvas_size - image.width) // 2, (canvas_size - image.height) // 2))
    return canvas


for density, size in {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}.items():
    folder = RES / f"mipmap-{density}"
    folder.mkdir(parents=True, exist_ok=True)
    icon = fit(size, 0.86, True).convert("RGB")
    icon.save(folder / "ic_launcher.png", optimize=True)
    icon.save(folder / "ic_launcher_round.png", optimize=True)

foreground = RES / "drawable-nodpi"
foreground.mkdir(parents=True, exist_ok=True)
fit(432, 0.66, False).save(foreground / "ic_launcher_foreground.png", optimize=True)
fit(640, 0.74, False).save(foreground / "app_logo.png", optimize=True)
print("Created full-colour launcher and in-app logo assets from app-logo.png")
