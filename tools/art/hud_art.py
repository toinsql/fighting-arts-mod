#!/usr/bin/env python3
"""Draws the combat HUD: one texel is one GUI pixel, so it sits next to the hearts of the game.

    python3 tools/art/hud_art.py            writes textures/gui/hud/*.png

common.png holds what every style tints: discs, the clock that uncovers a skill, the arc of light and the ready pulse.
<style>.png holds the ring, the flank of the row, the two bars and the emblem of one style.
"""
import math
from pathlib import Path
import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/fightingarts/textures"
OUT = ROOT / "gui/hud"
FRAMES = 24
SIZES = (30, 26, 20)


def rgb(h):
    return (h >> 16 & 255, h >> 8 & 255, h & 255)


def polar(n):
    c = (n - 1) / 2
    y, x = np.mgrid[0:n, 0:n].astype(float)
    dx, dy = x - c, y - c
    return np.hypot(dx, dy), np.arctan2(dx, -dy) % math.tau, dx, dy   # the angle starts at the top and runs clockwise


def put(img, mask, color, alpha=255):
    img[mask] = (*rgb(color), alpha)


def stamp(img, art, colors, x, y, mirror=False, under=False):
    """Pastes a picture written in letters. Dots and spaces stay clear."""
    rows = [r for r in art.strip("\n").split("\n")]
    w = max(map(len, rows))
    for j, row in enumerate(rows):
        for i, ch in enumerate(row.ljust(w)):
            if ch in ". ":
                continue
            px, py = x + (w - 1 - i if mirror else i), y + j
            if 0 <= py < img.shape[0] and 0 <= px < img.shape[1] and not (under and img[py, px, 3] > 0):
                img[py, px] = (*rgb(colors[ch]), 255)


def common():
    sheet = np.zeros((512, 512, 4), np.uint8)
    y = 0
    for n in SIZES:
        r, a, dx, dy = polar(n)
        disc = np.zeros((n, n, 4), np.uint8)
        edge = n / 2 - 1.2
        inside = r < edge
        shade = np.clip((dy + n / 2) / n, 0, 1)
        for lo, hi, c in ((0, .30, 0x23232d), (.30, .62, 0x1a1a23), (.62, 2, 0x131319)):
            put(disc, inside & (shade >= lo) & (shade < hi), c, 226)
        put(disc, inside & (r > edge - 1.6) & (dy < 0), 0x0c0c11, 236)
        sheet[y:y + n, 0:n] = disc
        for f in range(FRAMES):
            left = (f + 1) / FRAMES
            cell = np.zeros((n, n, 4), np.uint8)
            covered = inside & (a >= math.tau * (1 - left) - 1e-6)
            put(cell, covered, 0x08080c, 172)
            if left < 1:
                hand = inside & (np.abs(np.sin(a - math.tau * (1 - left))) * r < .75) & (np.cos(a - math.tau * (1 - left)) > 0)
                put(cell, hand, 0xffffff, 120)
            cx, cy = 32 + (f % 12) * 32, y + (f // 12) * 32
            sheet[cy:cy + n, cx:cx + n] = cell
        y += 64
    # Arc of light on the rim, for the time that already went by and for the awakened glint.
    y = 192
    for n in SIZES:
        r, a, dx, dy = polar(n)
        rim = (r < n / 2 - .1) & (r >= n / 2 - 2.2)
        for f in range(FRAMES + 1):
            cell = np.zeros((n, n, 4), np.uint8)
            put(cell, rim & (a <= math.tau * f / FRAMES), 0xffffff)
            cx, cy = (f % 16) * 32, y + (f // 16) * 32
            sheet[cy:cy + n, cx:cx + n] = cell
        y += 64
    # The pulse when a skill is ready again: a ring that opens and breaks.
    rng = np.random.default_rng(4)
    for f in range(7):
        n = 56
        r, a, dx, dy = polar(n)
        t = f / 6
        radius, wide = 14 + 12.5 * (1 - (1 - t) ** 2), 2.6 - 2.0 * t
        cell = np.zeros((n, n, 4), np.uint8)
        ring = np.abs(r - radius) < wide
        teeth = np.sin(a * 9 + f) * .5 + np.sin(a * 5 - f * 2) * .5
        put(cell, ring & (teeth > -1.1 + 1.55 * t), 0xffffff)
        cx = f * 60
        sheet[384:384 + n, cx:cx + n] = cell
    # Small marks: pip full, pip empty, arrows of the sidestep, drop of energy.
    stamp(sheet, ".##.\n####\n####\n.##.", {"#": 0xffffff}, 0, 448)
    stamp(sheet, ".##.\n#..#\n#..#\n.##.", {"#": 0xffffff}, 8, 448)
    stamp(sheet, """
#...#....
##..##...
###.###..
.###.###.
..###.###
.###.###.
###.###..
##..##...
#...#....""", {"#": 0xffffff}, 16, 448)
    Image.fromarray(sheet).save(OUT / "common.png")


# ---------------------------------------------------------------- styles
# tones: outline, dark, middle, light, glare. Then the accent in the same order.
STYLES = {
    "santoryu": dict(tone=(0x08130f, 0x14533a, 0x2c9a63, 0x6be59a, 0xe4ffdc), accent=(0x1a0d26, 0x4b2a78, 0x8a55c9, 0xc79bf2, 0xf3e4ff), extra=(0x5a3a12, 0xb58330, 0xf2cf72)),
    "enxada": dict(tone=(0x140a08, 0x4a2a1c, 0x8a5230, 0xc98a4c, 0xf6d59a), accent=(0x1c0508, 0x5c0f1c, 0xa51d2d, 0xe0484a, 0xffb39a), extra=(0x24300f, 0x55702a, 0x9ab24e)),
    "materia": dict(tone=(0x0d0d14, 0x5a5f78, 0x9da5bf, 0xdfe5f2, 0xffffff), accent=(0x10101a, 0x3c4566, 0x7d8fc4, 0xbcd2ff, 0xffffff), extra=(0x23232e, 0x6d6f86, 0xf4f0e6)),
    "kungfu": dict(tone=(0x06121f, 0x14447e, 0x2684c8, 0x5fd4f0, 0xe6fffb), accent=(0x1e1206, 0x7a4a12, 0xcf8f2a, 0xf7cf62, 0xfff4c4), extra=(0x3a1008, 0xa8351d, 0xf0713a)),
    "highwood": dict(tone=(0x100b06, 0x4b3018, 0x855a2c, 0xc2904a, 0xf1d790), accent=(0x0b1a0c, 0x27592b, 0x4f9a42, 0x9bd866, 0xeeffc0), extra=(0x5a3408, 0xc98526, 0xffd766)),
    "esgrima": dict(tone=(0x0d0a18, 0x322a52, 0x6a5c9c, 0xb3a4e0, 0xf4eeff), accent=(0x07162a, 0x1d4f86, 0x3f9ad8, 0x9be4ff, 0xf0fdff), extra=(0x4a3410, 0xa87c34, 0xf0cf86)),
}

WING = """
..............hh
...........hhlll
........hhllllmm
.....hhlllllmmmd
...hllllllmmmddo
.hlllllmmmmddoo.
hllmmmmmdddoo...
.oddddddoohhlm..
..oooohhlllmmd..
.....hlllmmddo..
......oddddoo...
.......ohllmd...
........omddo...
.........ooo....
"""
ROSE = """
..aba..
.abcba.
abcdcba
bcdcdcb
abcdcba
.abcba.
..aba..
"""
LEAF = """
.....lh
...llmh
.llmmm.
lmmdm..
mdmm...
dm.....
"""
THORN_L = """
......o.........................
.....omo..............o.........
....omlo...oo........omo....oo..
oo.omlo...ommo......omlo...ommo.
mmoomo...omllmo....omlo...omllmo
llmmmo..omlo.omo..omlo...omlo.om
.llmmmoomlo...omooomo...omlo...m
..oommmmlo.....ommmmoo.omlo.....
....ooommoo.oo..oolmmmmmlo......
.......ommmmmmo...oommmoo.......
........oomllmo.....ooo.........
..........oooo..................
"""
BLADE = """
................gG............................
................gG............................
................gG............................
.oo.oo.oo.oo.ooogGgooooooooooooooooooooo......
ommdmmdmmdmmdmmoGGGohhhhhhhhhhhhhhhhhhhhoo....
odlldlldlldlldloGGGosssssssshhhhhhhhssssssoo..
ommdmmdmmdmmdmmoGGGottttttttssssssssttttttttoo
.oo.oo.oo.oo.ooogGgooooooooooooooooooooooooo..
................gG............................
................gG............................
................gG............................
"""


def shade_ring(img, radius, wide, tones, off, wobble=None):
    """A band with light from the top left and hard steps between the tones."""
    n = img.shape[0]
    r, a, dx, dy = polar(n)
    rad = radius if wobble is None else radius + wobble(a)
    lit = -(dx + dy * 1.25) / np.maximum(r, 1e-6)
    band = np.abs(r - rad)
    put(img, band < wide / 2 + 1.0, tones[0])
    inner = (r - rad) / (wide / 2)
    level = lit * .55 - inner * .55
    core = band < wide / 2
    for lo, c in ((-9, tones[1]), (-.38, tones[2]), (.18, tones[3]), (.80, tones[4])):
        put(img, core & (level > lo), c)
    return r, a


def ring(style, n, off):
    s = STYLES[style]
    o, d, m, l, h = s["tone"]
    ao, ad, am, al, ah = s["accent"]
    e = s["extra"]
    size = n + off * 2
    img = np.zeros((size, size, 4), np.uint8)
    r, a, dx, dy = polar(size)
    base, small = n / 2 - 1.6, n < 24
    if style == "santoryu":      # guard of a sword: four lobes, golden collar at the notches
        shade_ring(img, base, 2.4 if not small else 1.8, s["tone"], off, lambda q: .75 * np.abs(np.sin(2 * q)) ** .7 - .25)
        if not small:
            for k in range(4):
                q = k * math.pi / 2
                near = (np.abs(np.angle(np.exp(1j * (a - q)))) * r < 2.6) & (np.abs(r - base) < 1.9)
                put(img, near, e[1])
                put(img, near & (dx + dy < (0 if k in (1, 2) else -base * .72)), e[2])
                put(img, near & (np.abs(np.angle(np.exp(1j * (a - q)))) * r > 1.7), e[0])
    elif style == "enxada":      # two roots twisted around each other, thorns, a rose
        for ph, tones in ((0, s["tone"]), (math.pi, (o, ad, d, m, l))):
            shade_ring(img, base, 1.7, tones, off, lambda q, ph=ph: .95 * np.sin(q * 7 + ph))
        if not small:
            for q in (.55, 1.75, 2.5, 4.35, 5.35):
                c, z = (size - 1) / 2, q
                for k, col in ((n / 2 + .2, m), (n / 2 + 1.2, l), (n / 2 + 2.2, h)):
                    x, y = int(round(c + math.sin(z) * k)), int(round(c - math.cos(z) * k))
                    img[y, x] = (*rgb(col), 255)
            c = (size - 1) / 2
            stamp(img, ROSE, {"a": ad, "b": am, "c": al, "d": ah}, int(c - n * .36) - 4, int(c + n * .36) - 3)
            put(img, (np.abs(dx + n * .36 - 4.5) < .6) & (np.abs(dy - n * .36 - 1.5) < .6), e[2])
    elif style == "materia":     # thin halo with a second line of light and two feathers
        shade_ring(img, base, 1.8 if not small else 1.4, s["tone"], off)
        if not small:
            c = (size - 1) / 2
            F = "..hl\n.hlm\nhllm\n.lmd\n..do"
            stamp(img, F, {"h": h, "l": l, "m": m, "d": d, "o": o}, int(c - n / 2) - 3, int(c) - 8)
            stamp(img, F, {"h": h, "l": l, "m": m, "d": d, "o": o}, int(c + n / 2) + 1, int(c) - 8, mirror=True)
            F2 = ".hl\nhlm\n.md"
            stamp(img, F2, {"h": h, "l": l, "m": m, "d": d}, int(c - n / 2) - 2, int(c) - 2)
            stamp(img, F2, {"h": h, "l": l, "m": m, "d": d}, int(c + n / 2) + 1, int(c) - 2, mirror=True)
    elif style == "kungfu":      # one stroke of ink that turns into a wave
        w = 2.4 if not small else 1.8
        full = np.zeros_like(img)
        shade_ring(full, base, w, s["tone"], off)
        q = (a - .62) % math.tau / math.tau          # the stroke starts at the upper right and thins out
        thin = np.abs(r - base) < (w / 2 + 1.0) * (1 - .62 * np.clip((q - .55) / .45, 0, 1))
        keep = thin & (q < .975)
        img[keep] = full[keep]
        put(img, (np.abs(r - base) < .8) & ~keep, ad)
        if not small:
            c = (size - 1) / 2
            stamp(img, """
...ohho....
.ohhllho...
ohllmmlho..
ohm.oomlho.
.o...omlho.
.....omlho.
""", {"o": o, "h": h, "l": l, "m": m}, int(c + n * .16), int(c - n / 2) - 3)
    elif style == "esgrima":     # guard of a rapier: a thin hoop, a second one crossing it, a small button of gold
        shade_ring(img, base, 1.7 if not small else 1.4, s["tone"], off)
        if not small:
            swing = base + 1.15 * np.cos(2 * a + .6)
            put(img, (np.abs(r - swing) < .62) & (np.cos(2 * a + .6) > -.35), l)
            put(img, (np.abs(r - swing) < .62) & (np.cos(2 * a + .6) > .55) & (dy < 0), h)
            for q in (0, math.pi):
                near = (np.abs(np.angle(np.exp(1j * (a - q)))) * r < 1.7) & (np.abs(r - base) < 1.7)
                put(img, near, e[0])
                put(img, near & (np.abs(np.angle(np.exp(1j * (a - q)))) * r < 1.1) & (np.abs(r - base) < 1.1), e[1])
                put(img, near & (np.abs(np.angle(np.exp(1j * (a - q)))) * r < .6) & (r > base - .4) & (r < base + .8), e[2])
    else:                        # bent branch with rings of growth, two leaves, a golden nock
        shade_ring(img, base, 2.6 if not small else 1.9, s["tone"], off)
        grain = (np.abs(r - base) < 1.2) & (np.sin(a * 13 + np.sin(a * 3) * 2) > .78)
        put(img, grain, d)
        if not small:
            c = (size - 1) / 2
            L = {"d": ad, "m": am, "l": al, "h": ah}
            stamp(img, LEAF, L, int(c + n * .27), int(c - n / 2) - 3)
            stamp(img, "h.....\nmll...\n.mmml.\n..mdml\n...mdm", L, int(c + n * .42), int(c - n * .22) - 2, mirror=True)
            put(img, (np.abs(dx) < 1.6) & (dy > base - 1.7) & (dy < base + 2.6), e[1])
            put(img, (np.abs(dx) < .6) & (dy > base - 1.7) & (dy < base + 1.6), e[2])
    return img


def flank(style):
    """Ornament on the left of the row. The game mirrors it for the right side."""
    s = STYLES[style]
    o, d, m, l, h = s["tone"]
    ao, ad, am, al, ah = s["accent"]
    e = s["extra"]
    img = np.zeros((20, 48, 4), np.uint8)
    if style == "santoryu":
        stamp(img, BLADE, {"o": o, "m": m, "d": d, "l": l, "s": 0xb9c8cc, "t": 0x7f9196, "h": 0xf4fbf7, "g": e[1], "G": e[2]}, 1, 5)
    elif style == "enxada":
        stamp(img, THORN_L, {"o": o, "m": m, "l": l}, 15, 4)
        stamp(img, ROSE, {"a": ad, "b": am, "c": al, "d": ah}, 10, 5)
        stamp(img, "lh.\nmlh\n.mm", {"l": e[1], "h": e[2], "m": e[0]}, 6, 11)
    elif style == "materia":
        # Feathers that open from a root next to the row, the longest on top.
        root = (45, 13)
        for k, (ang, long) in enumerate(((3.62, 31), (3.44, 33), (3.27, 30), (3.11, 24), (2.93, 17), (2.70, 11))):
            for t in np.linspace(0, 1, 90):
                q = ang - .16 * math.sin(t * 2.6)
                x, y = root[0] + math.cos(q) * long * t, root[1] + math.sin(q) * long * t * .92
                wide = 1.9 * math.sin(math.pi * min(1, .18 + t * .80)) + .3
                for j in np.arange(-wide - 1, wide + 1.01, .5):
                    px, py = int(round(x)), int(round(y + j))
                    if not (0 <= px < 48 and 0 <= py < 20):
                        continue
                    tone = o if abs(j) > wide else h if j < -wide * .2 else l if j < wide * .45 else m
                    if tone == o and img[py, px, 3]:
                        continue
                    img[py, px] = (*rgb(tone), 255)
    elif style == "kungfu":
        stamp(img, """
..............ooooooo.............
...........ooohhhhhhhoo...........
.........oohhhllllllhhho..........
.......oohhlllmmmmmmllhho.........
......ohhllmmmoooooommlhho........
.....ohhlmmoo......oommlho........
....ohhllmo..........ommho........
...ohhllmmo.........ohho..........
..ohhllmmdo........oho............
oohhllmmddmo...........oooooo.....
hhhlllmmdddmmooo....ooohhhhhhooooo
lllmmmddddddmmmmmmmmmmllllllllhhhh
mmddddddddddddddddddddddddmmmmmmmm
""", {"o": o, "h": h, "l": l, "m": m, "d": d}, 13, 4)
        for x, y in ((9, 9), (6, 13), (14, 4)):
            img[y:y + 2, x:x + 2] = (*rgb(al), 255)
    elif style == "esgrima":     # a rapier on a stave with two notes
        for k in range(5):
            for x in range(8 + k * 2, 46 - abs(k - 2)):
                y = 3 + k * 3 + round(1.3 * math.sin(x * .17 + .4))
                img[y, x] = (*rgb(d if x < 18 + k * 2 else m), 170 if x < 14 + k * 2 else 235)
        stamp(img, """
...................................ggo.....
.................................ogGGgo....
ooooooooooooooooooooooooooooooooooGooGoooo.
hhsssssssssssssssssssssssssssssssgGllmdmdgo
otttttttttttttttttttttttttttttttttGddodod go
.oooooooooooooooooooooooooooooooooGooGoooo.
.................................ogGGgo....
...................................ggo.....
""".replace(" ", ""), {"o": o, "l": l, "m": m, "d": d, "s": 0xe6ecf4, "t": 0x9aa7bd, "h": 0xffffff, "g": e[1], "G": e[2]}, 5, 2)
        for x, y in ((14, 12), (25, 14)):
            stamp(img, "..hh\n..h.\n..h.\nolho\nlllo\n.oo.", {"h": al, "l": ah, "o": ao}, x, y)
    else:
        for x in range(4, 46):
            y = 10 + round(1.6 * math.sin(x * .16))
            for k, c in enumerate((o, l, m, o)):
                img[y - 1 + k, x] = (*rgb(c), 255)
        L = {"d": ad, "m": am, "l": al, "h": ah}
        for x, y, mir in ((9, 3, True), (20, 4, False), (30, 3, True)):
            stamp(img, LEAF, L, x, y, mirror=mir)
        for x, y in ((14, 12), (25, 13), (36, 11)):
            stamp(img, "dm....\nmdmm..\n.mmmll\n...lhh", L, x, y)
    return img


def bar(style, w, h, big):
    """Frame and filling. The bar hangs from the emblem on its right and ends in the shape of the style."""
    s = STYLES[style]
    o, d, m, l, hh = s["tone"]
    c = s["tone"] if big else s["accent"]
    e = s["extra"]
    cut = {"santoryu": lambda y: (h - 1 - y) * 1.0, "enxada": lambda y: abs(y - (h - 1) / 2) * 1.1,
           "materia": lambda y: y * 1.0, "kungfu": lambda y: 2.2 + 2.2 * math.cos(y * math.tau / max(3, h - 1)) if big else abs(y - (h - 1) / 2),
           "highwood": lambda y: abs(y - (h - 1) / 2) * 1.6, "esgrima": lambda y: abs(y - (h - 1) / 2) * 2.6}[style]
    frame = np.zeros((h, w, 4), np.uint8)
    fill = np.zeros((h, w, 4), np.uint8)
    for y in range(h):
        x0 = int(round(cut(y)))
        frame[y, x0:w] = (*rgb(o), 240)
    solid = frame[..., 3] > 0
    edge = np.zeros_like(solid)
    edge[1:-1, 1:] = solid[1:-1, 1:] & solid[:-2, 1:] & solid[2:, 1:] & solid[1:-1, :-1]
    put(frame, edge, 0x17171f, 225)
    rail = (0x3a3a48, 0x565668)
    frame[0][solid[0]] = (*rgb(d), 255)
    frame[h - 1][solid[h - 1]] = (*rgb(o), 255)
    left = solid & ~edge
    left[0] = left[h - 1] = False
    put(frame, left, m if big else d)
    rows = h - 2
    for y in range(1, h - 1):
        for x in range(w):
            if not edge[y, x]:
                continue
            t = (y - 1) / max(1, rows - 1)
            tone = c[3] if t < .34 else c[2] if t < .75 else c[1]
            if big:
                if style == "santoryu" and (x + y * 2) % 11 < 2 and t < .8:
                    tone = c[4] if t < .34 else c[3]
                elif style == "enxada" and math.sin(x * .23 + math.sin(x * .07 + y) * 2.2 + y * 1.9) > .72:
                    tone = c[4] if t < .34 else c[1]
                elif style == "materia" and (x - y) % 13 < 3 and t < .7:
                    tone = c[4]
                elif style == "kungfu" and y - 1 < 1.2 + 1.1 * math.sin(x * .55):
                    tone = c[4]
                elif style == "highwood" and (x + abs(y - h // 2) * 2) % 12 < 2:
                    tone = s["accent"][3] if t < .6 else s["accent"][2]
                elif style == "esgrima" and (y % 2 == 0 and t < .9 or (x * 7 + y * 3) % 23 < 2):
                    tone = c[4] if t < .5 else c[3]
            elif y == 1:
                tone = c[4] if (x // 3) % 4 == 0 else c[3]
            fill[y, x] = (*rgb(tone), 255)
    return frame, fill


def emblem(style):
    """The crest of the style, taken from the art that the mod already has."""
    def load(path, box=None):
        im = Image.open(ROOT / path).convert("RGBA")
        return im.crop(box) if box else im
    im = {"santoryu": lambda: load("gui/style_symbol.png"), "enxada": lambda: load("enxada/crest.png"),
          "materia": lambda: load("matter/eye.png"), "kungfu": lambda: load("gui/kungfu_seals.png", (96, 96, 128, 128)),
          "highwood": lambda: load("gui/highwood_flow.png", (1024, 0, 1536, 512)),
          "esgrima": lambda: load("gui/esgrima_seals.png", (96, 32, 128, 64))}[style]()
    a = np.asarray(im)[..., 3] > 150
    ys, xs = np.where(a)
    im = im.crop((xs.min(), ys.min(), xs.max() + 1, ys.max() + 1))
    side = max(im.size)
    square = Image.new("RGBA", (side, side))
    square.paste(im, ((side - im.width) // 2, (side - im.height) // 2))
    small = np.asarray(square.resize((20, 20), Image.BOX)).copy()
    small[..., 3] = np.where(small[..., 3] > 150, 255, 0)
    return small


def awakened(img, style):
    """The same ring with the second colour of the style burning around it."""
    s = STYLES[style]
    solid = img[..., 3] > 0
    grown = solid.copy()
    out = img.copy()
    for step, (color, alpha) in enumerate(((s["accent"][3], 255), (s["accent"][2], 130))):
        wide = grown.copy()
        wide[1:] |= grown[:-1]
        wide[:-1] |= grown[1:]
        wide[:, 1:] |= grown[:, :-1]
        wide[:, :-1] |= grown[:, 1:]
        r, *_ = polar(img.shape[0])
        put(out, wide & ~grown & (r > img.shape[0] / 2 - 8.5), color, alpha)
        grown = wide
    return out


def style_sheet(style):
    sheet = np.zeros((160, 128, 4), np.uint8)
    x = 0
    for n, off in ((30, 7), (26, 7), (20, 2)):
        im = ring(style, n, off)
        sheet[0:im.shape[0], x:x + im.shape[1]] = im
        im = awakened(im, style)
        sheet[104:104 + im.shape[0], x:x + im.shape[1]] = im
        x += im.shape[1]
    sheet[44:64, 0:48] = flank(style)
    frame, fill = bar(style, 80, 9, True)
    sheet[66:75, 0:80], sheet[76:85, 0:80] = frame, fill
    frame, fill = bar(style, 70, 6, False)
    sheet[86:92, 0:70], sheet[93:99, 0:70] = frame, fill
    sheet[44:64, 50:70] = emblem(style)
    return sheet


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    common()
    for style in STYLES:
        Image.fromarray(style_sheet(style)).save(OUT / f"{style}.png")


if __name__ == "__main__":
    main()
