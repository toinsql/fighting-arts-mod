#!/usr/bin/env python3
"""Draws what the masters need: skins, the training dummy, the panels of talk and missions, and two items.

    python3 tools/art/masters_art.py

A new master needs one more entry in SKINS. The panels are grey and take the colour of the style in the game.
"""
from pathlib import Path
import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/fightingarts/textures"
CLEAR = (0, 0, 0, 0)


def rgb(h, a=255):
    return (h >> 16 & 255, h >> 8 & 255, h & 255, a)


# Four steps each, from shadow to light, with the hue moving along.
RAMP = {
    "skin": (0x8a5236, 0xb0724b, 0xcf9266, 0xe6b184), "tan": (0x7a452c, 0x9d6340, 0xbd8257, 0xd6a075),
    "grey": (0x55566a, 0x85879a, 0xb3b6c4, 0xdfe2e9), "black": (0x12121b, 0x1e1f2b, 0x2d303e, 0x434859),
    "green": (0x0c2a26, 0x15443a, 0x24644f, 0x3f8c68), "lime": (0x1f6b3c, 0x35a457, 0x6fe08a, 0xd0ffd0),
    "white": (0x8b8ca4, 0xb8b9ca, 0xdcdde6, 0xf6f5f2), "red": (0x4a0e1e, 0x7c1828, 0xb32b33, 0xd9524a),
    "brown": (0x2b1a17, 0x472b22, 0x684231, 0x8b5e43), "navy": (0x151a33, 0x232c50, 0x364474, 0x52659b),
    "straw": (0x7b5224, 0xa9782f, 0xd0a247, 0xecca72), "wood": (0x3f2618, 0x623d25, 0x875938, 0xa97850),
    "steel": (0x3b4257, 0x66718a, 0x9aa7bb, 0xd7e1ea), "rope": (0x6d5138, 0x967452, 0xbe9c73, 0xdcc09a),
    "hair": (0x1d1b25, 0x302d3a, 0x494455, 0x676175),
}
PARTS = {  # u, v, wide, high, deep
    "head": (0, 0, 8, 8, 8), "hat": (32, 0, 8, 8, 8), "body": (16, 16, 8, 12, 4), "jacket": (16, 32, 8, 12, 4),
    "arm_r": (40, 16, 4, 12, 4), "sleeve_r": (40, 32, 4, 12, 4), "arm_l": (32, 48, 4, 12, 4), "sleeve_l": (48, 48, 4, 12, 4),
    "leg_r": (0, 16, 4, 12, 4), "pants_r": (0, 32, 4, 12, 4), "leg_l": (16, 48, 4, 12, 4), "pants_l": (0, 48, 4, 12, 4),
}


def face(part, side):
    u, v, w, h, d = PARTS[part] if isinstance(part, str) else part
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
            "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}[side]


class Skin:
    def __init__(self, seed, size=64):
        self.a = np.zeros((size, size, 4), np.uint8)
        self.r = np.random.default_rng(seed)

    def px(self, part, side, x, y, ramp, step=None):
        u, v, w, h = face(part, side)
        if 0 <= x < w and 0 <= y < h:
            self.a[v + y, u + x] = CLEAR if ramp is None else rgb(ramp if step is None else RAMP[ramp][int(np.clip(step, 0, 3))])

    def fill(self, part, ramp, sides="front back left right top bottom", y0=0, y1=99, x0=0, x1=99, bias=0., folds=0.):
        """Cloth or skin: lit from above, darker at the sides, with a little grain."""
        for side in sides.split():
            u, v, w, h = face(part, side)
            for y in range(max(0, y0), min(h, y1)):
                for x in range(max(0, x0), min(w, x1)):
                    s = {"front": 2.0, "left": 1.55, "right": 1.75, "back": 1.45, "top": 2.7, "bottom": .5}[side] + bias
                    if side not in ("top", "bottom"):
                        s -= .9 * (y / max(1, h - 1)) ** 1.6
                        s -= .5 * (x in (0, w - 1))
                    s += folds * np.sin((x * 1.9 + y * .55) + len(side)) + (self.r.random() - .5) * .55
                    self.px(part, side, x, y, ramp, round(s))

    def row(self, part, y, ramp, step, sides="front back left right", x0=0, x1=99):
        for side in sides.split():
            for x in range(x0, min(x1, face(part, side)[2])):
                self.px(part, side, x, y, ramp, step)

    def art(self, part, side, x, y, rows, colors):
        for j, row in enumerate(rows):
            for i, c in enumerate(row):
                if c == ".":
                    continue
                value = colors[c]
                self.px(part, side, x + i, y + j, *(value if isinstance(value, tuple) else (value, None)))

    def save(self, name):
        path = ROOT / "entity/master" / f"{name}.png"
        path.parent.mkdir(parents=True, exist_ok=True)
        Image.fromarray(self.a).save(path)


def man(s, skin, hair, eye, old=True, scar=True, glow=False):
    s.fill("head", skin)
    for side in "left right back top".split():
        u, v, w, h = face("head", side)
        for y in range(h):
            for x in range(w):
                if side in ("top", "back") or y < 3 or (side == "right" and x < 5) or (side == "left" and x > 2):
                    if side == "back" and y > 6:
                        continue
                    s.px("head", side, x, y, hair, round(1.7 - y * .16 + (s.r.random() - .5) * 1.3 + (x % 3 == 0) * .6))
    s.art("head", "front", 0, 0, ["hHhLhHhh", "hh.hL.Hh", "h......h"], {"h": (hair, 1), "H": (hair, 2), "L": (hair, 3)})
    whites = 0xf1efe8
    brow = (hair, 1)
    s.art("head", "front", 1, 3, ["bb..bb", "We..eW"], {"b": brow, "W": whites, "e": eye})
    if glow:
        s.art("head", "front", 1, 4, ["ee..ee"], {"e": eye})
    s.art("head", "front", 3, 5, ["nn"], {"n": (skin, 1)})
    if scar:
        # One eye stays shut under a thin scar.
        s.art("head", "front", 1, 4, ["kk"], {"k": 0x3c231b})
        s.art("head", "front", 2, 2, ["s", ".", ".", "s"], {"s": 0xa9604c})
    if old:
        s.art("head", "front", 1, 5, ["......", "gGggGg", "g.mm.g"], {"g": ("grey", 1), "G": ("grey", 2), "m": ("grey", 0)})
    else:
        s.art("head", "front", 3, 6, ["mm"], {"m": (skin, 0)})


def limbs(s, ramp):
    for p in ("arm_r", "arm_l"):
        s.fill(p, ramp)


def trousers(s, ramp, boots="black", folds=.6):
    for a, b in (("leg_r", "pants_r"), ("leg_l", "pants_l")):
        s.fill(a, ramp, folds=folds)
        s.fill(a, boots, y0=10)
        s.fill(b, ramp, sides="front back left right", y0=0, y1=10, folds=folds, bias=.2)
        s.row(b, 9, ramp, 0)
        # Straps around the shin.
        for y in (8, 10):
            s.row(a, y, "white", 1 + (y == 10))


def sash(s, part, y, ramp, high=2):
    for j in range(high):
        s.row(part, y + j, ramp, 2 - j)
    s.art(part, "front", 5, y, ["kk", "kK", ".k", ".k"], {"k": (ramp, 3), "K": (ramp, 1)})


def coat(s, ramp, trim, sleeves=True, mark=None):
    """A wide coat that stays open in front."""
    s.fill("jacket", ramp, sides="back left right", folds=.5)
    s.fill("jacket", ramp, sides="front", x0=0, x1=2, folds=.3)
    s.fill("jacket", ramp, sides="front", x0=6, x1=8, folds=.3)
    for y in range(12):
        s.px("jacket", "front", 2, y, trim, 2 - (y > 7))
        s.px("jacket", "front", 5, y, trim, 2 - (y > 7))
    s.row("jacket", 11, trim, 1, sides="back left right")
    if mark is None:
        # Three strokes on the back: one for each sword.
        s.art("jacket", "back", 1, 2, ["w....w", ".w..w.", "..ww..", ".w..w.", "w.ww.w", "..ww.."], {"w": ("white", 3)})
        s.art("jacket", "back", 3, 1, ["ww"], {"w": ("white", 2)})
    else:
        mark(s)
    if sleeves:
        for p in ("sleeve_r", "sleeve_l"):
            s.fill(p, ramp, sides="front back left right top", y1=8, folds=.4)
            s.row(p, 7, trim, 2)


def santoryu():
    s = Skin(3)
    man(s, "tan", "grey", 0x2f6b4d)
    # Long hair tied at the back.
    s.fill("hat", "grey", sides="back", x0=2, x1=6, y0=2, bias=.5)
    s.art("hat", "back", 2, 2, ["rrrr"], {"r": ("red", 2)})
    for side in ("left", "right"):
        s.art("hat", side, 3 if side == "left" else 2, 0, ["gGg", "gg.", "g.."], {"g": ("grey", 1), "G": ("grey", 3)})
    s.fill("body", "white", folds=.4)
    s.art("body", "front", 2, 0, ["SSSS", ".SS.", ".Ss.", "..s."], {"S": ("tan", 2), "s": ("tan", 1)})
    limbs(s, "tan")
    for p in ("arm_r", "arm_l"):
        s.fill(p, "black", y0=8, y1=11)
    trousers(s, "black")
    sash(s, "body", 8, "red", 3)
    coat(s, "green", "straw")
    s.save("santoryu")

    for name, glow in (("santoryu_duel", False), ("santoryu_full", True)):
        s = Skin(5)
        man(s, "tan", "grey", 0x6dff9a if glow else 0x2f6b4d, glow=glow)
        # The cloth goes around the head when it gets serious.
        s.fill("hat", "green", sides="front back left right", y0=0, y1=3, bias=-.1)
        s.fill("hat", "green", sides="top")
        s.row("hat", 2, "green", 0)
        s.art("hat", "back", 2, 2, ["GggG", "g..g", "g..G", ".g.g"], {"g": ("green", 2), "G": ("green", 3)})
        s.fill("body", "tan", folds=.2)
        s.art("body", "front", 0, 1, ["S..DD..S", ".dd..dd.", "...dd...", ".d.dd.d.", "...dd..."], {"S": ("tan", 3), "D": ("tan", 1), "d": ("tan", 1)})
        # The long scar, from the shoulder to the hip.
        for i in range(8):
            s.px("body", "front", i, i, 0x9a4a3c)
            if i % 2:
                s.px("body", "front", i - 1, i, 0x7a3a30)
        for y in (5, 6, 7):
            s.row("body", y, "white", 3 - (y == 7), sides="back left right")
            s.row("body", y, "white", 2 + (y == 5), sides="front", x0=0, x1=5 if y == 6 else 4)
        limbs(s, "tan")
        for p in ("arm_r", "arm_l"):
            for y in range(6, 11):
                s.row(p, y, "white", 3 if y % 2 else 1)
        s.art("arm_l", "left", 0, 2, ["kkkk", "....", "kkkk"], {"k": ("green", 2)})
        trousers(s, "black")
        sash(s, "body", 9, "red", 3)
        # The coat hangs from the sash, off the shoulders.
        for p in ("pants_r", "pants_l"):
            s.fill(p, "green", sides="back left right", y0=0, y1=9, folds=.6)
            s.row(p, 8, "straw", 2, sides="back left right")
        s.art("jacket", "back", 0, 9, ["gGggGggG", "gggggggg", "sssssss."], {"g": ("green", 1), "G": ("green", 2), "s": ("straw", 2)})
        if glow:
            for part, side, cells in (("body", "front", [(2, 3), (3, 3), (5, 2), (6, 4), (1, 6), (4, 6)]), ("arm_r", "front", [(1, 1), (1, 2), (2, 3), (2, 4)]),
                                      ("arm_l", "front", [(2, 1), (2, 2), (1, 3), (1, 4)]), ("head", "front", [(1, 5), (6, 5), (6, 3)])):
                for x, y in cells:
                    s.px(part, side, x, y, "lime", 2)
        s.save(name)


def disciples():
    s = Skin(8)
    man(s, "skin", "brown", 0x4a3426, old=False, scar=False)
    s.row("hat", 2, "white", 3)
    s.row("hat", 3, "white", 1)
    s.art("hat", "back", 3, 3, ["ww", "w.", "w."], {"w": ("white", 2)})
    s.fill("body", "white", folds=.5)
    s.art("body", "front", 1, 0, ["g.SS.g", "gg.Sgg", ".gggg.", "..gg..", "...g.."], {"g": ("green", 2), "S": ("skin", 2)})
    limbs(s, "skin")
    for p in ("sleeve_r", "sleeve_l"):
        s.fill(p, "white", sides="front back left right top", y1=6, folds=.4)
        s.row(p, 5, "green", 2)
    trousers(s, "green")
    sash(s, "body", 9, "black")
    s.save("santoryu_disciple")

    s = Skin(9)
    man(s, "tan", "hair", 0x3a2a20, old=False, scar=False)
    s.fill("head", "tan", sides="top")
    s.art("head", "front", 1, 5, ["h....h", "hhmmhh", "hhhhhh"], {"h": ("hair", 1), "m": ("hair", 0)})
    s.fill("hat", "hair", sides="top", x0=3, x1=5, y0=3, y1=6, bias=-1)
    s.fill("body", "tan", folds=.2)
    s.fill("jacket", "steel", sides="front back left right", y0=0, y1=8, folds=.3)
    for y in (2, 5, 7):
        s.row("jacket", y, "green", 1)
    s.art("jacket", "front", 2, 2, [".YY.", "YggY", ".YY."], {"Y": ("straw", 3), "g": ("green", 3)})
    limbs(s, "tan")
    for p in ("sleeve_r", "sleeve_l"):
        s.fill(p, "steel", sides="front back left right top", y1=5, folds=.3)
        s.row(p, 4, "straw", 2)
        s.fill(p, "brown", sides="front back left right", y0=8, y1=11)
    trousers(s, "brown")
    sash(s, "body", 9, "red", 3)
    s.save("santoryu_disciple_1")


def dummy():
    """Parts as in DummyModel."""
    s = Skin(21, 128)
    boxes = {"base": (0, 0, 10, 2, 10), "post": (40, 0, 4, 12, 4), "body": (0, 12, 10, 13, 7), "arms": (0, 32, 22, 4, 4), "head": (0, 40, 8, 8, 8),
             "knot": (34, 16, 11, 2, 8), "fist": (32, 40, 5, 5, 5)}
    for name, ramp in (("base", "wood"), ("post", "wood"), ("arms", "wood"), ("fist", "straw")):
        s.fill(boxes[name], ramp, folds=.5)
    # Straw lies in strands.
    for side in "front back left right top bottom".split():
        u, v, w, h = face(boxes["body"], side)
        strand = s.r.random(w) * 1.4
        for x in range(w):
            for y in range(h):
                s.px(boxes["body"], side, x, y, "straw", round(1.0 + strand[x] + (s.r.random() - .5) * 1.1 - .9 * (y > h - 3) - .6 * (x in (0, w - 1))))
    for y in (1, 11):
        s.row(boxes["body"], y, "rope", 3 - (y > 5))
        s.row(boxes["body"], y + 1, "rope", 0)
    # The mark to strike.
    s.art(boxes["body"], "front", 1, 3, ["..rrrr..", ".rwwwwr.", "rwwrrwwr", "rwrRRrwr", "rwrRRrwr", "rwwrrwwr", ".rwwwwr.", "..rrrr.."],
          {"r": ("red", 2), "R": ("red", 3), "w": ("white", 2)})
    s.art(boxes["body"], "back", 2, 4, ["b....b", ".b..b.", "..bb..", ".b..b.", "b....b"], {"b": ("rope", 0)})
    s.fill(boxes["head"], "rope", folds=.35, bias=.3)
    s.art(boxes["head"], "front", 1, 2, ["kk..kk", ".kk.k.", "......", "k.k.kk", ".k.k.."], {"k": ("brown", 0)})
    s.row(boxes["head"], 7, "red", 2)
    s.fill(boxes["knot"], "red", folds=.3)
    for name in ("arms",):
        for side in ("front", "back", "top", "bottom"):
            u, v, w, h = face(boxes[name], side)
            for x in (3, 4, w - 5, w - 4):
                for y in range(h):
                    s.px(boxes[name], side, x, y, "rope", 2 - (x + y) % 2)
    (ROOT / "entity").mkdir(exist_ok=True)
    Image.fromarray(s.a).save(ROOT / "entity/training_dummy.png")


# ---------------------------------------------------------------- panels

def panel(w, h, top, low, alpha, cut):
    """Dark lacquer. The corners are cut like the collar of a sheath."""
    a = np.zeros((h, w, 4), np.uint8)
    rng = np.random.default_rng(w * h)
    grain = np.repeat(rng.random((h, w // 6 + 2)), 6, 1)[:, :w]
    for y in range(h):
        for x in range(w):
            if min(x, w - 1 - x) + min(y, h - 1 - y) < cut:
                continue
            t = np.clip(y / (h - 1) + (grain[y, x] - .5) * .22, 0, 1)
            c = [round(p + (q - p) * (round(t * 5) / 5)) for p, q in zip(rgb(top)[:3], rgb(low)[:3])]
            a[y, x] = (*c, alpha)
    return a


def rim(w, h, cut, inner):
    a = np.zeros((h, w, 4), np.uint8)
    def line(k, lo, hi):
        for y in range(h):
            for x in range(w):
                dx, dy = min(x, w - 1 - x), min(y, h - 1 - y)
                d = min(dx, dy, dx + dy - cut)
                if d == k:
                    v = lo + (hi - lo) * (1 - y / h)
                    a[y, x] = (int(v), int(v), int(v), 255)
    line(0, 120, 255)
    if inner:
        line(2, 55, 95)
    return a


def gui():
    out = ROOT / "gui/master"
    out.mkdir(parents=True, exist_ok=True)
    save = lambda n, a: Image.fromarray(a).save(out / f"{n}.png")
    save("panel", panel(64, 48, 0x1d1f2b, 0x0c0d14, 232, 5))
    r = rim(64, 48, 5, True)
    for sx in (0, 1):   # a small blade at each upper corner
        for i in range(7):
            x = 6 + i if not sx else 57 - i
            r[3, x] = (255, 255, 255, 255)
            if i < 4:
                r[4, x] = (150, 150, 150, 255)
    save("panel_rim", r)
    save("button", panel(48, 20, 0x2a2d3c, 0x151722, 236, 3))
    save("button_on", panel(48, 20, 0x4b5068, 0x272a3a, 246, 3))
    save("button_rim", rim(48, 20, 3, False))
    # A brush stroke behind the banners.
    w, h = 256, 40
    a = np.zeros((h, w, 4), np.uint8)
    rng = np.random.default_rng(12)
    hair = rng.random(h)
    for y in range(h):
        left = 14 + 26 * hair[y] * abs(y - h / 2) / (h / 2) + rng.integers(0, 6)
        right = w - 10 - 74 * hair[(y * 7) % h] * (.25 + abs(y - h / 2) / (h / 2)) - rng.integers(0, 10)
        for x in range(w):
            if abs(y - h / 2 + 2 * np.sin(x * .021)) > h / 2 - 3 - 3 * np.sin(x * .05 + 1) * .5:
                continue
            if left < x < right and not (x > w * .55 and hair[y] > .74 and rng.random() < (x / w - .5) * 2.4):
                a[y, x] = (18, 18, 26, 218)
    save("brush", a)
    # Boss bar: 260 wide. Row 0 frame, 24 fill, 32 stance.
    a = np.zeros((48, 260, 4), np.uint8)
    for y in range(12):
        for x in range(260):
            dx, dy = min(x, 259 - x), min(y, 11 - y)
            tip = dx + dy * 1.0
            if tip < 6:
                continue
            edge = dy == 0 or tip < 7
            v = 255 - y * 9
            a[y, x] = (v, v, v, 255) if edge else (10, 10, 15, 225)
    for y in range(6):
        for x in range(260):
            v = (255, 232, 214, 190, 160, 128)[y] - (6 if (x // 3 + y) % 5 == 0 else 0)
            a[24 + y, x] = (v, v, v, 255)
    for y in range(3):
        a[32 + y, :] = ((255, 215, 160)[y],) * 3 + (255,)
    save("boss_bar", a)
    # Lock, tick, circle, sword: 12 pixels each.
    marks = [["...####...", "..#....#..", "..#....#..", ".########.", ".##.##.##.", ".###..###.", ".###..###.", ".########.", "..######.."],
             [".........#", "........##", ".......##.", "##....##..", ".##..##...", "..####....", "...##....."],
             ["...####...", "..#....#..", ".#......#.", ".#......#.", ".#......#.", ".#......#.", "..#....#..", "...####..."],
             ["........##", ".......##.", "......##..", ".....##...", "#...##....", ".#.##.....", "..##......", ".#..#.....", "#........."]]
    a = np.zeros((12, 48, 4), np.uint8)
    for i, m in enumerate(marks):
        for y, row in enumerate(m):
            for x, c in enumerate(row):
                if c == "#":
                    v = 255 - y * 8
                    a[y + 1, i * 12 + x + 1] = (v, v, v, 255)
    save("marks", a)


def items():
    def icon(name, rows, colors):
        a = np.zeros((16, 16, 4), np.uint8)
        for y, row in enumerate(rows):
            for x, c in enumerate(row):
                if c != ".":
                    a[y, x] = rgb(colors[c])
        Image.fromarray(a).save(ROOT / "item" / f"{name}.png")
    (ROOT / "item").mkdir(exist_ok=True)
    st, ro, re, wo, wh = (RAMP[k] for k in ("straw", "rope", "red", "wood", "white"))
    icon("training_dummy", [
        "......oooo......", ".....oRRRro.....", ".....oRkRko.....", ".....orRRro.....", "..oooeeeeeeooo..", ".oWWwSSsSSswWWo.",
        ".owwwSrrrrswwwo.", "..oooSrWWrsooo..", "....oSrWErso....", "....osrrrrso....", "....oSsSSsSo....", "....oeeeeeeo....",
        ".....osSsso.....", "......owwo......", "....oowwWwoo....", "....oWWwwwwo...."],
        dict(o=0x24161a, R=ro[3], r=re[2], k=0x2b1a17, e=re[1], W=wo[3], w=wo[1], S=st[3], s=st[1], E=re[3]))
    icon("master_letter", [
        "................", "..........ooo...", "........ooWWWo..", "......ooWWWWWo..", "....ooWWWWwWWWo.", "..ooWWWWwwWWWWo.",
        ".oWWWWwwWWWWWWWo", ".oWWwwWWrrWWwWWo", "..oWWWWrRRrWWWWo", "..oWWwWrRErWWWo.", "...oWWWWrrWWoo..", "...oWwWWWWoo....",
        "....oWWWoo......", "....oWoo........", ".....o..........", "................"],
        dict(o=0x2a1d22, W=wh[3], w=wh[0], r=re[1], R=re[2], E=re[3]))


if __name__ == "__main__":
    santoryu()
    disciples()
    dummy()
    gui()
    items()
