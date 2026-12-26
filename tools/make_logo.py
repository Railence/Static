"""Draws the Static logo: an angular "static electricity" S with a spark, on blue."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parent.parent
BIG = 2048
S_PATH = [(0.66, 0.27), (0.40, 0.27), (0.31, 0.41), (0.69, 0.59), (0.60, 0.73), (0.33, 0.73)]


def gradient():
    top, bottom = (110, 196, 255), (36, 96, 226)
    column = Image.new("RGB", (1, 256))
    for y in range(256):
        column.putpixel((0, y), tuple(round(a + (b - a) * y / 255) for a, b in zip(top, bottom)))
    return column.resize((BIG, BIG)).convert("RGBA")


def mark(scale):
    """The white S and spark, shrunk or grown around the middle."""
    def p(x, y):
        return ((0.5 + (x - 0.5) * scale) * BIG, (0.5 + (y - 0.5) * scale) * BIG)

    layer = Image.new("L", (BIG, BIG), 0)
    d = ImageDraw.Draw(layer)
    width = int(0.115 * scale * BIG)
    points = [p(*q) for q in S_PATH]
    d.line(points, fill=255, width=width)
    for x, y in points:
        d.ellipse((x - width / 2, y - width / 2, x + width / 2, y + width / 2), fill=255)
    cx, cy, r, k = 0.79, 0.25, 0.085, 0.018
    d.polygon([p(cx, cy - r), p(cx + k, cy - k), p(cx + r, cy), p(cx + k, cy + k),
               p(cx, cy + r), p(cx - k, cy + k), p(cx - r, cy), p(cx - k, cy - k)], fill=255)
    return layer


def logo(scale):
    image = gradient()
    glow = Image.new("L", (BIG, BIG), 0)
    ImageDraw.Draw(glow).ellipse((-BIG * 0.25, -BIG * 0.55, BIG * 0.9, BIG * 0.45), fill=46)
    image.paste((255, 255, 255, 255), (0, 0), glow.filter(ImageFilter.GaussianBlur(BIG * 0.05)))
    shape = mark(scale)
    shadow = Image.new("L", (BIG, BIG), 0)
    shadow.paste(shape.point(lambda v: v * 90 // 255), (0, int(BIG * 0.022)))
    image.paste((12, 45, 120, 255), (0, 0), shadow.filter(ImageFilter.GaussianBlur(BIG * 0.018)))
    image.paste((255, 255, 255, 255), (0, 0), shape)
    return image


def cut(image, shape, radius=0):
    mask = Image.new("L", (BIG, BIG), 0)
    d = ImageDraw.Draw(mask)
    if shape == "circle":
        d.ellipse((0, 0, BIG - 1, BIG - 1), fill=255)
    else:
        d.rounded_rectangle((0, 0, BIG - 1, BIG - 1), radius=int(BIG * radius), fill=255)
    out = Image.new("RGBA", (BIG, BIG), (0, 0, 0, 0))
    out.paste(image, (0, 0), mask)
    return out


def save(image, size, path):
    path.parent.mkdir(parents=True, exist_ok=True)
    image.resize((size, size), Image.LANCZOS).save(path)


assets = ROOT / "src/main/resources/assets/static"
branding = ROOT / "branding"
# profile picture: a full square, safe to crop into a circle
save(logo(1.0), 1024, branding / "Static logo.png")
rounded = cut(logo(1.05), "rounded", 0.22)
save(rounded, 1024, branding / "Static app icon.png")
save(rounded, 256, assets / "icon.png")
# the ball: the same mark in a circle with a white glass rim
ball = cut(logo(0.9), "circle")
rim = Image.new("RGBA", (BIG, BIG), (0, 0, 0, 0))
ImageDraw.Draw(rim).ellipse((0, 0, BIG - 1, BIG - 1), outline=(255, 255, 255, 235), width=int(BIG * 0.065))
ball.alpha_composite(rim)
save(ball, 512, branding / "Static ball.png")
for size in (18, 30, 36, 54, 60, 72, 90, 120):  # exact sizes for the ball and menu header
    save(ball, size, assets / f"textures/gui/ball_{size}.png")
