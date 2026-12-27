#!/usr/bin/env python3
"""Draws what Esgrima needs besides the clips: the sheath materials, the cane sword and its model, the skill seals.

    python3 tools/art/esgrima_art.py
"""
import json
import math
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/fightingarts"
R = np.random.default_rng(11)


def rgb(h):
    return (h >> 16 & 255, h >> 8 & 255, h & 255)


# ---------------------------------------------------------------- materials, four rows of 32x8, grey so that colours tint them
def materials():
    img = np.zeros((32, 32, 4), np.uint8)
    img[..., 3] = 255
    for x in range(32):
        for y in range(8):
            lac = 214 + (18 if (x * 3 + y * 5) % 11 == 0 else 0) - (y in (3, 7)) * 26 + (y == 1) * 34
            hide = 196 + int(R.integers(-20, 20)) - (y in (0, 4)) * 30 + (18 if x % 4 == 0 and y in (2, 6) else 0)
            metal = 206 + (40 if (x + y) % 8 < 2 else 0) - (y % 4 == 3) * 38
            for row, v in ((0, lac), (1, hide), (2, metal)):
                img[row * 8 + y, x, :3] = min(255, v)
            # The cane: nearly black teal, a violet inlay that winds around it.
            wind = (x + y * 2) % 16
            c = 0x7f63b8 if wind == 0 else 0x4a3a78 if wind == 1 else 0x1a2430 if (x * 5 + y * 3) % 7 else 0x263547
            if y == 1 and wind > 1:
                c = 0x3a5066
            img[24 + y, x, :3] = rgb(c)
    Image.fromarray(img).save(ROOT / "textures/item/scabbard.png")


# ---------------------------------------------------------------- cane sword
PAL = {"b": 0xf4fbff, "B": 0xc3d5e8, "c": 0x8ea6c4, "d": 0x5d7394, "g": 0xf6d489, "G": 0xc9973f, "h": 0x7f5a24,
       "i": 0xf7efdc, "I": 0xd9c8a4, "j": 0xa28d68, "k": 0x1a2430, "K": 0x314358, "v": 0x7f63b8, "V": 0x4a3a78, "o": 0x0e1219}
SPRITE = """
.............bbo
............bBdo
...........bBdo.
..........bBdo..
.........bBdo...
........bBdo.oo.
.......bBdo.oKk.
......bBdo.oKvo.
.....gBdo.oKvko.
....gGho.oKkko..
...vkhoooKvko...
..iIko.oGvko....
.iIjo.ogGho.....
iIjo...oho......
iIIo............
.oo.............
"""


def cane():
    skin = Image.new("RGBA", (16, 16))
    for y, row in enumerate(SPRITE.strip("\n").split("\n")):
        for x, ch in enumerate(row[:16]):
            if ch != ".":
                skin.putpixel((x, y), (*rgb(PAL[ch]), 255))
    skin.save(ROOT / "textures/item/cane_sword.png")
    # Texture of the model: columns of two texels for blade, brass, cane and ivory.
    tex = np.zeros((32, 32, 4), np.uint8)
    tex[..., 3] = 255
    for y in range(32):
        for x in range(8):
            tex[y, x, :3] = rgb([0xf4fbff, 0xc3d5e8, 0x8ea6c4, 0xdbe8f5][(x + (y % 9 == 0)) % 4])
            tex[y, x + 8, :3] = rgb([0xf6d489, 0xdcae58, 0xc9973f, 0x9a6d2c][(x + y) % 4])
            wind = (x + y * 2) % 11
            tex[y, x + 16, :3] = rgb(0x7f63b8 if wind == 0 else 0x4a3a78 if wind == 1 else 0x1a2430 if (x * 3 + y) % 5 else 0x314358)
            tex[y, x + 24, :3] = rgb([0xe9dcc0, 0xd6c6a2, 0xe0d2b2, 0xc2ae86][(x * 2 + y * 3 + (y // 5)) % 4])
    Image.fromarray(tex).save(ROOT / "textures/item/cane_sword_model.png")

    def box(name, a, b, col, up=0):
        w, h, d = (max(.5, abs(b[i] - a[i])) for i in range(3))
        u = col * 4
        f = lambda p, q: {"uv": [u + .25, up % 8, u + min(3.75, .25 + p), min(16, up % 8 + min(8, q))], "texture": "#0"}
        return {"name": name, "from": list(a), "to": list(b), "rotation": {"angle": -45, "axis": "z", "origin": [8, 8, 8]},
                "faces": {"north": f(w, h), "south": f(w, h), "east": f(d, h), "west": f(d, h), "up": f(w, d), "down": f(w, d)}}

    parts = [
        box("blade", (7.62, 4.6, 7.74), (8.38, 17.6, 8.26), 0), box("ridge", (7.84, 4.6, 7.62), (8.16, 16.8, 8.38), 0, 3),
        box("point", (7.74, 17.6, 7.80), (8.26, 18.5, 8.20), 0, 5), box("tip", (7.87, 18.5, 7.87), (8.13, 19.1, 8.13), 0, 6),
        box("collar", (7.05, 4.0, 7.05), (8.95, 4.7, 8.95), 1), box("neck", (7.25, 3.2, 7.25), (8.75, 4.0, 8.75), 2, 2),
        box("ring", (7.1, 2.8, 7.1), (8.9, 3.2, 8.9), 1, 4), box("handle", (7.25, -1.0, 7.25), (8.75, 2.8, 8.75), 2),
        box("band", (7.1, -1.5, 7.1), (8.9, -1.0, 8.9), 1, 2),
        # The crook of the cane: dark wood that turns back on itself and ends in a small ivory cap.
        box("stem", (7.4, -2.3, 7.4), (8.6, -1.5, 8.6), 2, 1), box("bend", (7.6, -3.0, 7.4), (8.7, -2.1, 8.6), 2, 3),
        box("arch", (8.4, -3.3, 7.4), (10.1, -2.4, 8.6), 2, 5), box("turn", (9.8, -3.0, 7.4), (10.8, -1.9, 8.6), 2, 2),
        box("hook", (10.0, -2.1, 7.4), (11.0, -.7, 8.6), 2, 4), box("cap", (9.9, -.8, 7.3), (11.1, -.3, 8.7), 1, 3),
        box("tipcap", (10.1, -.3, 7.5), (10.9, .1, 8.5), 3, 2),
    ]
    display = {"thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 4, .5], "scale": [.85, .85, .85]}, "thirdperson_lefthand": {"rotation": [0, 90, -55], "translation": [0, 4, .5], "scale": [.85, .85, .85]},
               "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [.68, .68, .68]}, "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [1.13, 3.2, 1.13], "scale": [.68, .68, .68]},
               "ground": {"translation": [0, 2, 0], "scale": [.5, .5, .5]}}
    models = ROOT / "models/item"
    (models / "cane_sword_3d.json").write_text(json.dumps({"texture_size": [32, 32], "gui_light": "front", "textures": {"0": "fightingarts:item/cane_sword_model", "particle": "fightingarts:item/cane_sword_model"}, "elements": parts, "display": display}, indent=1) + "\n")
    (models / "cane_sword_flat.json").write_text(json.dumps({"parent": "minecraft:item/generated", "textures": {"layer0": "fightingarts:item/cane_sword"}}, indent=1) + "\n")
    flat = {"parent": "fightingarts:item/cane_sword_flat"}
    (models / "cane_sword.json").write_text(json.dumps({"loader": "neoforge:separate_transforms", "gui_light": "front", "base": {"parent": "fightingarts:item/cane_sword_3d"}, "perspectives": {"gui": flat, "fixed": flat}, "display": display}, indent=1) + "\n")


# ---------------------------------------------------------------- seals, cells of 32
def seals():
    """Eight pictures, drawn four times larger and brought down, on the dark face of the disc."""
    K = 8
    sheet = Image.new("RGBA", (128, 64))
    ICE, PALE, DEEP, GOLD, VIO, BONE, WHITE, DARK = (rgb(c) for c in (0x9fd8f2, 0xd9f3ff, 0x3f6fb0, 0xf6d489, 0x8f73d0, 0xf7efdc, 0xffffff, 0x141b2c))

    def cell(i, draw):
        im = Image.new("RGBA", (32 * K, 32 * K))
        d = ImageDraw.Draw(im)
        draw(lambda *p: [v * K for v in p], d)
        small = im.resize((32, 32), Image.BOX)
        a = np.array(small)
        a[..., 3] = np.where(a[..., 3] > 110, 255, 0)
        # A dark rim keeps the picture readable.
        m = a[..., 3] > 0
        rim = np.zeros_like(m)
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            rim |= np.roll(m, (dy, dx), (0, 1))
        a[rim & ~m] = (*DARK, 255)
        sheet.paste(Image.fromarray(a), (i % 4 * 32, i // 4 * 32))

    def line(d, s, a, b, w, c):
        d.line(s(*a, *b), fill=(*c, 255), width=int(w * K))

    def blade(d, s, a, b, w=2.4):
        ax, ay, bx, by = *a, *b
        n = math.hypot(bx - ax, by - ay)
        ux, uy = (bx - ax) / n, (by - ay) / n
        px, py = -uy * w / 2, ux * w / 2
        d.polygon(s(ax + px, ay + py, bx - ux * 3 + px, by - uy * 3 + py, bx, by, bx - ux * 3, by - uy * 3, ax, ay), fill=(*WHITE, 255))
        d.polygon(s(ax - px, ay - py, bx - ux * 3 - px, by - uy * 3 - py, bx, by, bx - ux * 3, by - uy * 3, ax, ay), fill=(*ICE, 255))

    def one(s, d):    # the sheath in flight
        line(d, s, (7, 25), (23, 9), 4.2, VIO)
        line(d, s, (6, 26), (9, 23), 5, GOLD)
        line(d, s, (21, 11), (24, 8), 5, GOLD)
        for a, b in (((4, 17), (9, 12)), ((10, 28), (16, 22)), ((3, 22), (6, 19))):
            line(d, s, a, b, 1.6, ICE)

    def two(s, d):    # a blade through the circle
        d.ellipse(s(8, 4, 25, 28), outline=(*VIO, 255), width=3 * K)
        d.ellipse(s(10, 6, 23, 26), outline=(*PALE, 255), width=int(1.2 * K))
        blade(d, s, (3, 21), (29, 10), 3.2)

    def three(s, d):  # a long cut over smoke
        d.polygon(s(4, 20, 12, 8, 28, 5, 17, 12, 10, 24), fill=(*WHITE, 255))
        d.polygon(s(4, 20, 14, 10, 28, 5, 16, 14, 10, 24), fill=(*ICE, 255))
        for x, y, r in ((10, 25, 4), (17, 24, 4.6), (24, 25, 3.6)):
            d.ellipse(s(x - r, y - r, x + r, y + r), fill=(*rgb(0xb8b6be), 255))
            d.ellipse(s(x - r * .4, y - r * .9, x + r * .7, y + r * .1), fill=(*rgb(0xe6e4ea), 255))

    def four(s, d):   # a leap that turns over
        d.arc(s(5, 6, 27, 34), 180, 350, fill=(*ICE, 255), width=int(2.6 * K))
        d.polygon(s(22, 18, 30, 17, 26.5, 25), fill=(*PALE, 255))
        d.arc(s(11, 12, 21, 22), 30, 330, fill=(*GOLD, 255), width=int(2 * K))
        blade(d, s, (16, 17), (16, 5), 2.4)

    def five(s, d):   # the giant: a skull under a hat with a feather
        d.polygon(s(3, 14, 29, 14, 25, 17, 7, 17), fill=(*VIO, 255))
        d.rectangle(s(9, 7, 23, 14), fill=(*VIO, 255))
        line(d, s, (9, 13), (23, 13), 1.8, GOLD)
        d.arc(s(15, 1, 31, 15), 180, 320, fill=(*PALE, 255), width=int(2.4 * K))
        d.rectangle(s(9, 17, 23, 24), fill=(*PALE, 255))
        d.rectangle(s(11, 24, 21, 28), fill=(*ICE, 255))
        d.rectangle(s(11, 18.5, 14.6, 22.3), fill=(*DARK, 255))
        d.rectangle(s(17.4, 18.5, 21, 22.3), fill=(*DARK, 255))
        for x in (13.4, 16, 18.6):
            line(d, s, (x, 24.4), (x, 28), .8, DARK)

    def six(s, d):    # a note
        line(d, s, (12, 24), (12, 8), 2.2, PALE)
        line(d, s, (24, 21), (24, 5), 2.2, PALE)
        d.polygon(s(11, 7, 25, 4, 25, 9, 11, 12), fill=(*ICE, 255))
        d.ellipse(s(5, 21, 13, 27), fill=(*VIO, 255))
        d.ellipse(s(17, 18, 25, 24), fill=(*VIO, 255))

    def seven(s, d):  # a clock whose hand is a blade
        d.ellipse(s(4, 4, 28, 28), fill=(*DEEP, 255))
        d.ellipse(s(4, 4, 28, 28), outline=(*PALE, 255), width=int(2 * K))
        for k in range(12):
            a = k * math.tau / 12
            line(d, s, (16 + 9 * math.cos(a), 16 + 9 * math.sin(a)), (16 + 10.4 * math.cos(a), 16 + 10.4 * math.sin(a)), 1.2, PALE)
        blade(d, s, (13, 21), (21, 7), 2.6)
        line(d, s, (16, 16), (22, 19), 1.8, GOLD)

    def crest(s, d):  # a crossed cane and blade, the sign of the style
        line(d, s, (6, 26), (25, 7), 3.4, VIO)
        d.arc(s(1, 20, 11, 30), 90, 300, fill=(*BONE, 255), width=int(2.6 * K))
        blade(d, s, (25, 25), (5, 5), 3)
        line(d, s, (20, 27), (27, 20), 2.4, GOLD)

    for i, f in enumerate((one, two, three, four, five, six, seven, crest)):
        cell(i, f)
    sheet.save(ROOT / "textures/gui/esgrima_seals.png")


# ---------------------------------------------------------------- icons of the two effects
def effects():
    out = ROOT / "textures/mob_effect"
    out.mkdir(exist_ok=True)
    drop = Image.new("RGBA", (18, 18))
    d = ImageDraw.Draw(drop)
    d.polygon([(9, 1), (4, 9), (14, 9)], fill=(165, 22, 42, 255))
    d.ellipse((3, 6, 15, 16), fill=(165, 22, 42, 255))
    d.ellipse((5, 9, 8, 13), fill=(239, 74, 78, 255))
    drop.save(out / "bleeding.png")
    eye = Image.new("RGBA", (18, 18))
    d = ImageDraw.Draw(eye)
    d.ellipse((1, 4, 16, 13), fill=(217, 243, 255, 255), outline=(63, 111, 176, 255))
    d.ellipse((6, 5, 11, 12), fill=(143, 115, 208, 255))
    for y in (6, 9, 12):
        d.line((0, y, 17, y - 1), fill=(159, 216, 242, 150))
    eye.save(out / "blurred.png")


if __name__ == "__main__":
    materials()
    cane()
    seals()
    effects()
