"""Builds the ball, mod icon and colour wheel pictures. The logo is branding/logo-source.png."""
import colorsys
import math
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
gui = ROOT / "src/main/resources/assets/static/textures/gui"


def circle_mask(size):
    big = Image.new("L", (size * 8, size * 8), 0)
    ImageDraw.Draw(big).ellipse((0, 0, size * 8 - 1, size * 8 - 1), fill=255)
    return big.resize((size, size), Image.LANCZOS)


source = Image.open(ROOT / "branding/logo-source.png").convert("RGBA")
scale = source.width / 1254
# a square around the middle of the S, just big enough for both blue tips
cx, cy, half = 626 * scale, 590 * scale, 600 * scale
logo = source.crop((round(cx - half), round(cy - half), round(cx + half), round(cy + half))).resize((1024, 1024), Image.LANCZOS)
ball = logo.copy()
ImageDraw.Draw(ball).ellipse((0, 0, 1023, 1023), outline=(70, 90, 125, 255), width=22)
ball.putalpha(circle_mask(1024))
ball.resize((512, 512), Image.LANCZOS).save(ROOT / "branding/Static ball.png")
for size in sorted({base * s for base in (18, 24, 30, 36, 44) for s in (1, 2, 3, 4)}):
    ball.resize((size, size), Image.LANCZOS).save(gui / f"ball_{size}.png")
logo.resize((256, 256), Image.LANCZOS).save(gui.parent.parent / "icon.png")

# the colour wheel: hue around, strength outwards
for size in (72, 144, 216, 288):
    wheel = Image.new("RGBA", (size, size))
    r = size / 2
    for x in range(size):
        for y in range(size):
            dx, dy = x + 0.5 - r, y + 0.5 - r
            d = math.hypot(dx, dy)
            h = (math.atan2(dy, dx) / (2 * math.pi)) % 1
            rgb = colorsys.hsv_to_rgb(h, min(1, d / (r - 1)), 1)
            alpha = max(0, min(1, r - d))
            wheel.putpixel((x, y), tuple(round(v * 255) for v in rgb) + (round(alpha * 255),))
    wheel.save(gui / f"wheel_{size}.png")
