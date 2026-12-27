"""Builds Static's own menu sounds (assets/static/sounds). Needs numpy and ffmpeg.

One family: a tiny spark of noise, then a soft tone from the same five-note scale,
so every sound belongs to the others. All are short and quiet."""
import json
import subprocess
from pathlib import Path
import numpy as np

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "src/main/resources/assets/static"
RATE = 44100
D5, E5, FS5, A5, B5, D6, E6 = 587.33, 659.25, 739.99, 880.0, 987.77, 1174.66, 1318.51
random = np.random.default_rng(26)


def tone(freq, ms, bend=1.0, level=1.0):
    n = int(RATE * ms / 1000)
    t = np.arange(n) / RATE
    f = freq * (1 + (bend - 1) * t / t[-1])
    phase = 2 * np.pi * np.cumsum(f) / RATE
    wave = np.sin(phase) + 0.22 * np.sin(2 * phase) + 0.08 * np.sin(3 * phase)
    env = np.minimum(1, t / 0.003) * np.exp(-t / (ms / 1000 / 4.5))
    return wave * env * level


def spark(ms=4, level=0.5):
    n = int(RATE * ms / 1000)
    noise = np.diff(random.uniform(-1, 1, n + 1))  # the difference keeps only the bright part
    return noise * np.exp(-np.arange(n) / (n / 4)) * level


def at(*parts):
    """Each part is (start in ms, sound)."""
    end = max(int(RATE * s / 1000) + len(a) for s, a in parts)
    out = np.zeros(end + int(RATE * 0.012))
    for start, sound in parts:
        i = int(RATE * start / 1000)
        out[i:i + len(sound)] += sound
    return out


SOUNDS = {
    "tap": (at((0, spark()), (0, tone(A5, 55))), 0.26),
    "on": (at((0, spark()), (0, tone(D5 * 2, 45)), (38, tone(A5 * 2, 75, level=0.8))), 0.24),
    "off": (at((0, spark()), (0, tone(A5, 45)), (38, tone(D5, 80, level=0.9))), 0.24),
    "open": (at((0, spark(9, 0.35)), (0, tone(D5, 110, bend=1.5, level=0.8)), (55, tone(D6, 130, level=0.5))), 0.28),
    "close": (at((0, spark(6, 0.3)), (0, tone(A5, 110, bend=0.66))), 0.24),
    "step": (at((0, spark(3, 0.8)), (0, tone(E6, 22, level=0.6))), 0.17),
    "confirm": (at((0, spark()), (0, tone(FS5, 80)), (70, tone(B5, 140))), 0.27),
    "error": (at((0, tone(E5 / 2, 80)), (95, tone(D5 / 2, 120))), 0.34),
    "notify": (at((0, spark()), (0, tone(B5, 90, level=0.8)), (80, tone(E6, 160, level=0.7))), 0.26),
}

folder = OUT / "sounds"
folder.mkdir(parents=True, exist_ok=True)
for name, (wave, peak) in SOUNDS.items():
    pcm = (wave / np.abs(wave).max() * peak * 32767).astype("<i2").tobytes()
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "s16le", "-ar", str(RATE), "-ac", "1",
                    "-i", "pipe:0", "-c:a", "libvorbis", "-q:a", "5", str(folder / f"{name}.ogg")],
                   input=pcm, check=True)
(OUT / "sounds.json").write_text(json.dumps(
    {f"ui.{name}": {"sounds": [f"static:{name}"]} for name in SOUNDS}, indent=2) + "\n")
