"""A soft round light, used for the moving glows and streaks. White, fading out to nothing."""
import random
from pathlib import Path
from PIL import Image

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/static/textures/gui/glow.png"
SIZE = 256
random.seed(1)
image = Image.new("RGBA", (SIZE, SIZE), (255, 255, 255, 0))
half = SIZE / 2
for y in range(SIZE):
    for x in range(SIZE):
        r2 = ((x + 0.5 - half) ** 2 + (y + 0.5 - half) ** 2) / half ** 2
        if r2 < 1:
            # a little noise hides the steps between shades
            alpha = 255 * (1 - r2) ** 2 + random.random() - 0.5
            image.putpixel((x, y), (255, 255, 255, max(0, min(255, round(alpha)))))
image.save(OUT, optimize=True)
