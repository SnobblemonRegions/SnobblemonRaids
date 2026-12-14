"""Draws the celestial boss's floor into src/main/resources (run from the repo root: python tools/meteor_floor_art.py).

A galaxy lying flat under the boss, in the same two full-bright panels as the Daily Boss's gold seal (see WorldBossSeal and
daily_seal_art.py): an OUTER panel 62 blocks across with three spiral arms, one for each comet overhead, inside a rim of stardust at
radius 30, and an INNER panel 28 blocks across with the bright core. Drawn at about four times the seal's detail (33 and 37 pixels a
block). Three colourings: moonlight while players gather, starlight once the fight opens, nova pink when the boss burns low.

The arms curve clockwise outwards and the panels turn anticlockwise seen from above, so the arms trail the way a galaxy's do.
Deterministic: the same pixels on every run.
"""
import json
import math
import random
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parent.parent / "src" / "main" / "resources" / "assets" / "cobbleraids"
SS = 2   # supersampling for clean round dots
TAU = math.tau
CLOUD = 512   # the clouds are worked out at this size and scaled up: they are soft, the stars carry the fine detail

PALETTES = {
    "gather": {"deep": (26, 34, 66), "neb": (70, 96, 160), "neb2": (86, 80, 140), "line": (116, 146, 204), "dot": (176, 198, 236), "hot": (228, 238, 255), "halo": (78, 108, 190)},
    "open": {"deep": (22, 28, 82), "neb": (58, 112, 224), "neb2": (146, 86, 222), "line": (128, 186, 255), "dot": (198, 228, 255), "hot": (255, 255, 255), "halo": (86, 130, 255)},
    "low": {"deep": (54, 18, 72), "neb": (206, 64, 170), "neb2": (118, 70, 222), "line": (255, 138, 214), "dot": (255, 204, 240), "hot": (255, 255, 255), "halo": (232, 70, 176)},
}

OUTER_BLOCKS, OUTER_PX = 62.0, 2048
INNER_BLOCKS, INNER_PX = 28.0, 1024


def arms(scale, tight, fade):
    """Three spiral arms and a bright middle, out to {scale} blocks, thinning away over the last {fade} share so no edge shows."""
    def density(r, a):
        if r >= scale:
            return 0.0
        wave = 0.5 + 0.5 * math.cos(3 * (a - r / scale * tight))
        edge = min(1.0, (scale - r) / (scale * fade))
        return (wave ** 2.4 * max(0.0, 1.25 - r / scale) * 1.7 + max(0.0, 1 - r / (scale * 0.34))) * edge * edge * (3 - 2 * edge)
    return density


def cloud_shape(blocks, density, seed):
    """Where a cloud lies and how its hue drifts, as two greyscale pictures; the colouring is laid on afterwards."""
    m = CLOUD
    rng, fine = random.Random(seed), random.Random(seed + 1000)

    def noise(source, cells):
        small = Image.frombytes("L", (cells, cells), bytes(source.randrange(256) for _ in range(cells * cells)))
        return small.resize((m, m), Image.BICUBIC).tobytes()

    layers = [(noise(rng, cells), weight) for cells, weight in ((6, 1.0), (13, 0.6), (29, 0.35), (64, 0.22))]
    total = sum(weight for _, weight in layers)
    hue = noise(rng, 5)
    grain, wisps = noise(fine, 160), noise(fine, 84)
    alpha, mix = bytearray(m * m), bytearray(m * m)
    for j in range(m):
        z = blocks / 2 - (j + 0.5) / m * blocks
        for i in range(m):
            x = (i + 0.5) / m * blocks - blocks / 2
            k = j * m + i
            body = sum(layer[k] * weight for layer, weight in layers) / (255 * total)
            d = density(math.hypot(x, z), math.atan2(x, z) % TAU) * min(1.25, max(0.0, (body - 0.30) * 2.3))
            d *= 0.72 + 0.36 * grain[k] / 255 + 0.20 * wisps[k] / 255   # the mottling that keeps the arms from looking airbrushed
            alpha[k] = int(255 * min(1.0, max(0.0, d)))
            mix[k] = int(255 * min(1.0, max(0.0, (hue[k] / 255 - 0.35) * 2.2)))
    return Image.frombytes("L", (m, m), bytes(alpha)), Image.frombytes("L", (m, m), bytes(mix))


class Panel:
    def __init__(self, px, blocks, pal):
        self.px, self.blocks, self.pal = px, blocks, pal
        self.n = px * SS
        self.scale = self.n / blocks
        self.c = self.n / 2
        blank = (0, 0, 0, 0)
        self.wash, self.lines, self.glow, self.dots = (Image.new("RGBA", (self.n, self.n), blank) for _ in range(4))
        self.L, self.G, self.D = ImageDraw.Draw(self.lines), ImageDraw.Draw(self.glow), ImageDraw.Draw(self.dots)

    def at(self, r, a):
        return self.c + r * math.sin(a) * self.scale, self.c - r * math.cos(a) * self.scale

    def circle(self, draw, xy, r, fill=None, outline=None, width=1):
        x, y = xy
        rr = r * self.scale
        draw.ellipse([x - rr, y - rr, x + rr, y + rr], fill=fill, outline=outline, width=width)

    def dot(self, r, a, size, hot=False, glow=2.0, alpha=255):
        p = self.at(r, a)
        if glow:
            self.circle(self.G, p, size * glow, fill=(*self.pal["halo"], 120 * alpha // 255))
        if hot and size >= 0.08:   # a bright star is shaded: a coloured skirt round a smaller white heart
            self.circle(self.D, p, size, fill=(*self.pal["dot"], alpha * 2 // 5))
            self.circle(self.D, p, size * 0.56, fill=(*self.pal["hot"], alpha))
        else:
            self.circle(self.D, p, size, fill=(*(self.pal["hot"] if hot else self.pal["dot"]), alpha))

    def star(self, r, a, size, turn=0.0):
        """A four-pointed glint: long thin points with a bright heart."""
        x, y = self.at(r, a)
        s = size * self.scale
        def points(reach, waist):
            out = []
            for i in range(8):
                angle = turn + i * TAU / 8
                d = reach if i % 2 == 0 else reach * waist
                out.append((x + d * math.sin(angle), y - d * math.cos(angle)))
            return out

        self.G.polygon(points(s, 0.16), fill=(*self.pal["halo"], 220))
        self.D.polygon(points(s, 0.16), fill=(*self.pal["dot"], 150))   # long points fading into colour, white only near the heart
        self.D.polygon(points(s * 0.62, 0.17), fill=(*self.pal["hot"], 235))
        self.circle(self.G, (x, y), size * 0.55, fill=(*self.pal["halo"], 170))
        self.circle(self.D, (x, y), size * 0.13, fill=(*self.pal["hot"], 255))

    def ring(self, r, width, alpha):
        self.circle(self.L, (self.c, self.c), r, outline=(*self.pal["line"], alpha), width=max(1, int(width * self.scale)))

    def cloud(self, shape, colour_a, colour_b, strength):
        alpha, mix = shape
        flat = lambda name: Image.new("RGB", alpha.size, self.pal[name])
        layer = Image.composite(flat(colour_b), flat(colour_a), mix).convert("RGBA")
        layer.putalpha(alpha.point(lambda v: v * strength // 255))
        self.wash = Image.alpha_composite(self.wash, layer.resize((self.n, self.n), Image.BICUBIC))

    def save(self, path):
        glow = self.glow.filter(ImageFilter.GaussianBlur(self.scale * 0.32))
        lines = self.lines.filter(ImageFilter.GaussianBlur(self.scale * 0.04))
        halo = lines.filter(ImageFilter.GaussianBlur(self.scale * 0.45))
        # seen from a few blocks away a pixel is large, and a hard little dot reads as a chip on the grass; a soft skirt reads as light
        bloom = self.dots.filter(ImageFilter.GaussianBlur(self.scale * 0.11))
        bloom.putalpha(bloom.getchannel("A").point(lambda a: min(255, a * 2)))
        out = self.wash
        for layer in (halo, glow, lines, bloom, self.dots):
            out = Image.alpha_composite(out, layer)
        out = out.resize((self.px, self.px), Image.LANCZOS)
        # every player downloads these: values rounded to steps of 4, and nothing hidden in clear pixels, save a third and look the same
        out = out.point([min(255, (v + 2) // 4 * 4) for v in range(256)] * 4)
        clear = Image.new("RGBA", out.size, (0, 0, 0, 0))
        Image.composite(out, clear, out.getchannel("A").point(lambda a: 255 if a else 0)).save(path, optimize=True)


def disc(blocks, radius):
    return cloud_shape(blocks, lambda r, a: 0.5 if r < radius else 0.0, 8)


def outer(pal, shapes):
    p = Panel(OUTER_PX, OUTER_BLOCKS, pal)
    p.cloud(shapes["arms"], "neb", "neb2", 235)
    p.cloud(shapes["disc"], "deep", "deep", 130)
    rng = random.Random(7)
    for _ in range(1500):
        r = rng.uniform(3, 28.5)
        a = TAU * rng.randrange(3) / 3 + r / 30 * 4.6 + rng.gauss(0, 0.26)
        big = rng.random() < 0.035
        p.dot(r, a, 0.17 if big else rng.uniform(0.04, 0.095), hot=big, alpha=255 if big else rng.randint(90, 215))
    dust = random.Random(70)
    for _ in range(6000):   # the fine grain only a sharp texture can hold: pinprick stars thick in the arms
        r = math.sqrt(dust.uniform(2 * 2, 29 * 29))
        a = TAU * dust.randrange(3) / 3 + r / 30 * 4.6 + dust.gauss(0, 0.42)
        p.dot(r, a, dust.uniform(0.018, 0.040), hot=dust.random() < 0.05, glow=0, alpha=dust.randint(60, 190))
    for _ in range(14):
        r, k = 11 + rng.random() * 16, rng.randrange(3)
        p.star(r, TAU * k / 3 + r / 30 * 4.6 + rng.gauss(0, 0.12), rng.uniform(0.8, 1.6))
    for n in range(820):   # the rim is a band of stardust, not a drawn line
        a = TAU * n / 820 + rng.uniform(-0.003, 0.003)
        p.dot(29.6 + rng.gauss(0, 0.26), a, rng.uniform(0.040, 0.115), hot=n % 13 == 0)
    p.ring(30.0, 0.16, 190)
    return p


def inner(pal, shapes):
    p = Panel(INNER_PX, INNER_BLOCKS, pal)
    p.cloud(shapes["core"], "neb2", "neb", 245)
    rng = random.Random(9)
    for _ in range(420):
        r = abs(rng.gauss(0, 5.0))
        if r > 12:
            continue
        a = TAU * rng.randrange(3) / 3 + r / 13.5 * 3.4 + rng.gauss(0, 0.3)
        p.dot(r, a, rng.uniform(0.035, 0.085), hot=rng.random() < 0.1, alpha=rng.randint(110, 235))
    for _ in range(1600):
        r = abs(rng.gauss(0, 4.6))
        if r > 12.5:
            continue
        a = TAU * rng.randrange(3) / 3 + r / 13.5 * 3.4 + rng.gauss(0, 0.45)
        p.dot(r, a, rng.uniform(0.014, 0.032), glow=0, alpha=rng.randint(70, 200))
    p.circle(p.G, (p.c, p.c), 3.4, fill=(*pal["hot"], 210))
    p.star(0, 0, 5.4)
    p.circle(p.D, (p.c, p.c), 0.9, fill=(*pal["hot"], 255))
    return p


def model(texture):
    face = {"uv": [0, 0, 16, 16], "texture": "#panel"}
    return {"textures": {"panel": texture, "particle": texture},
            "elements": [{"from": [0, 0, 8], "to": [16, 16, 8], "shade": False, "faces": {"north": face, "south": face}}]}


if __name__ == "__main__":
    tex, mod = ROOT / "textures" / "item", ROOT / "models" / "item"
    shapes = {"arms": cloud_shape(OUTER_BLOCKS, arms(30.0, 4.6, 0.10), 3),
              "disc": disc(OUTER_BLOCKS, 30.0),
              "core": cloud_shape(INNER_BLOCKS, arms(13.5, 3.4, 0.55), 12)}
    for name, pal in PALETTES.items():
        for part, make in (("outer", outer), ("inner", inner)):
            base = f"meteor_floor_{part}_{name}"
            make(pal, shapes).save(tex / f"{base}.png")
            (mod / f"{base}.json").write_text(json.dumps(model(f"cobbleraids:item/{base}"), indent=2) + "\n", encoding="utf-8")
    print("wrote the celestial floor: outer and inner, gather, open and low")
