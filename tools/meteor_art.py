"""Draws the meteor's sprites into src/main/resources (run from the repo root: python tools/meteor_art.py).

Each is a flat quad shown as a full-bright, camera-facing item display (the shockwave lies on the ground): the meteor itself (a shaded rock
split by molten seams inside a gold-to-violet corona, four frames), the stars of the constellation and the comets (gold and blue glints), a
soft mote for the constellation's lines and the comets' tails, and the shockwave ring. See MeteorSky for where they go.

Deterministic: the same pixels on every run.
"""
import json
import math
import random
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent / "src" / "main" / "resources" / "assets" / "cobbleraids"


def clamp(v, lo=0.0, hi=1.0):
    return lo if v < lo else hi if v > hi else v


def mix(a, b, t):
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(len(a)))


def ramp(stops, t):
    """stops: [(position, (r, g, b)), ...] in rising order."""
    if t <= stops[0][0]:
        return stops[0][1]
    for (p0, c0), (p1, c1) in zip(stops, stops[1:]):
        if t <= p1:
            return mix(c0, c1, (t - p0) / (p1 - p0))
    return stops[-1][1]


def paint(size, shader):
    """shader(x, y) with x and y in [-1, 1] returns (r, g, b, a 0..1); 2x2 supersampled."""
    im = Image.new("RGBA", (size, size))
    px = im.load()
    for j in range(size):
        for i in range(size):
            acc = [0.0, 0.0, 0.0, 0.0]
            for dy in (0.25, 0.75):
                for dx in (0.25, 0.75):
                    r, g, b, a = shader((i + dx) / size * 2 - 1, (j + dy) / size * 2 - 1)
                    acc[0] += r * a
                    acc[1] += g * a
                    acc[2] += b * a
                    acc[3] += a
            a = acc[3] / 4
            if a > 0.004:
                px[i, j] = (*(round(clamp(acc[k] / acc[3], 0, 255)) if acc[3] else 0 for k in range(3)), round(a * 255))
    return im


# ---- the meteor ----

def cells(seed, n):
    rng = random.Random(seed)
    return [(rng.uniform(-0.55, 0.55), rng.uniform(-0.55, 0.55)) for _ in range(n)]


def meteor(frame):
    points = cells(7, 13)
    pulse = math.sin(frame / 4 * math.tau)
    corona = [(0.0, (255, 246, 214)), (0.35, (255, 190, 82)), (0.65, (214, 92, 150)), (1.0, (96, 74, 190))]

    def shader(x, y):
        r = math.hypot(x, y)
        a = math.atan2(y, x)
        edge = 0.42 + 0.03 * math.sin(a * 3 + 1.0) + 0.02 * math.sin(a * 7 + 2.4)
        # the blaze is part of the picture (a second sprite over the rock would hide it): four long rays and four short
        d1, d2 = (x + y) / math.sqrt(2), (x - y) / math.sqrt(2)

        def ray(u, v, length, width):
            along = clamp(1 - abs(u) / length)
            return along ** 0.6 * math.exp(-(v / (width * (0.35 + along))) ** 2)

        blaze = max(ray(x, y, 1.0, 0.09), ray(y, x, 1.0, 0.09), 0.75 * ray(d1, d2, 0.8, 0.07), 0.75 * ray(d2, d1, 0.8, 0.07))
        blaze *= 0.9 + 0.1 * pulse
        if r < edge:
            d = sorted(math.hypot(x - px, y - py) for px, py in points)
            seam = clamp(1 - (d[1] - d[0]) / (0.075 + 0.015 * pulse))
            # a lit sphere: light from the upper left
            nz = math.sqrt(max(0.0, 1 - (r / edge) ** 2))
            light = clamp(0.25 + 0.75 * clamp((-x * 0.55 - y * 0.65) / edge + nz * 0.55))
            grain = 0.88 + 0.12 * math.sin(x * 41 + y * 17) * math.sin(y * 37 - x * 11)
            rock = mix((44, 30, 56), (142, 108, 130), light)
            rock = tuple(c * grain for c in rock)
            hot = ramp([(0.0, (255, 120, 40)), (0.6, (255, 196, 80)), (1.0, (255, 250, 220))], seam)
            colour = mix(rock, hot, seam ** 1.5)
            rim = clamp((r / edge - 0.82) / 0.18)
            colour = mix(colour, (255, 186, 96), rim * 0.75)
            return (*colour, 1.0)
        t = (r - edge) / (0.86 - edge)
        lick = 0.75 + 0.25 * math.sin(a * 9 + frame * math.tau / 4) * math.sin(a * 4 - frame * math.tau / 4)
        alpha = (1 - t) ** 2.1 * lick if t < 1 else 0.0
        colour = ramp(corona, clamp(t))
        if blaze > alpha:
            colour = mix(colour, (255, 224, 150), clamp(blaze * 1.4))
            alpha = blaze
        return (*colour, clamp(alpha)) if alpha > 0 else (0, 0, 0, 0)

    return paint(96, shader)


# ---- stars, motes, the ring ----

def star(core, mid, halo):
    def shader(x, y):
        r = math.hypot(x, y)
        if r >= 1:
            return (0, 0, 0, 0)

        def ray(u, v, length, width):
            along = clamp(1 - abs(u) / length)
            return along ** 1.4 * math.exp(-(v / (width * (0.25 + along))) ** 2)

        d1, d2 = (x + y) / math.sqrt(2), (x - y) / math.sqrt(2)
        cross = max(ray(x, y, 1.0, 0.055), ray(y, x, 1.0, 0.055))
        diag = max(ray(d1, d2, 0.55, 0.04), ray(d2, d1, 0.55, 0.04)) * 0.8
        ball = math.exp(-(r / 0.17) ** 2)
        glow = math.exp(-(r / 0.42) ** 2) * 0.55 * (1 - r)
        bright = max(ball, cross, diag)
        colour = ramp([(0.0, halo), (0.45, mid), (0.9, core)], bright)
        return (*colour, clamp(bright + glow))

    return paint(64, shader)


def mote():
    def shader(x, y):
        r = math.hypot(x, y)
        if r >= 1:
            return (0, 0, 0, 0)
        core = math.exp(-(r / 0.28) ** 2)
        colour = mix((132, 150, 255), (244, 248, 255), core)
        return (*colour, clamp(core + 0.45 * (1 - r) ** 2))

    return paint(32, shader)


def ring():
    def shader(x, y):
        r = math.hypot(x, y)
        if r >= 1:
            return (0, 0, 0, 0)
        a = math.atan2(y, x)
        rim = math.exp(-((r - 0.90) / 0.035) ** 2)
        wake = clamp((r - 0.35) / 0.55) ** 3 * (1.0 if r < 0.90 else 0.0)
        streak = 0.75 + 0.25 * math.sin(a * 23) * math.sin(a * 11 + 1.3)
        colour = ramp([(0.0, (118, 86, 214)), (0.5, (255, 180, 86)), (1.0, (255, 248, 222))], max(rim, wake * 0.6))
        return (*colour, clamp(rim + wake * 0.55 * streak))

    return paint(128, shader)


def model(texture):
    face = {"uv": [0, 0, 16, 16], "texture": "#panel"}
    return {"textures": {"panel": texture, "particle": texture},
            "elements": [{"from": [0, 0, 8], "to": [16, 16, 8], "shade": False, "faces": {"north": face, "south": face}}]}


if __name__ == "__main__":
    tex, mod = ROOT / "textures" / "item", ROOT / "models" / "item"
    tex.mkdir(parents=True, exist_ok=True)
    mod.mkdir(parents=True, exist_ok=True)
    frames = [meteor(f) for f in range(4)]
    strip = Image.new("RGBA", (96, 384))
    for i, f in enumerate(frames):
        strip.paste(f, (0, i * 96))
    images = {
        "rock": strip,
        "star_gold": star((255, 255, 244), (255, 214, 112), (226, 132, 70)),
        "star_blue": star((248, 252, 255), (150, 198, 255), (112, 100, 224)),
        "mote": mote(),
        "ring": ring(),
    }
    for name, image in images.items():
        base = f"meteor_{name}"
        image.save(tex / f"{base}.png")
        (mod / f"{base}.json").write_text(json.dumps(model(f"cobbleraids:item/{base}"), indent=2) + "\n", encoding="utf-8")
    (tex / "meteor_rock.png.mcmeta").write_text('{\n  "animation": { "frametime": 3, "interpolate": true }\n}\n', encoding="utf-8")
    print("wrote the meteor sprites: " + ", ".join(images))
