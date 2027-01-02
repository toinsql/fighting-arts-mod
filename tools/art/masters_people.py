#!/usr/bin/env python3
"""The people of every style but the first: the master, the master in the two battles, and two students.

    python3 tools/art/masters_people.py [style ...]
"""
import sys
from masters_art import RAMP, Skin, coat, limbs, man, sash, trousers

RAMP.update({
    "denim": (0x1b2740, 0x2b3f66, 0x40608f, 0x5f86b8), "plaid": (0x5a1420, 0x8c1f2b, 0xb93a3a, 0xdc6a58), "moss": (0x232c17, 0x3a4724, 0x586835, 0x7f9150),
    "sack": (0x6a5638, 0x94794f, 0xbca06c, 0xdcc594), "gold": (0x7a4710, 0xb87a1c, 0xe8b53a, 0xffe58c), "ice": (0x3c5a8c, 0x6a95c8, 0xa4cdec, 0xe2f5ff),
    "violet": (0x24123f, 0x3f2268, 0x643a9a, 0x9a6cd0), "crimson": (0x3a0612, 0x680c1e, 0xa4142c, 0xe03a44), "teal": (0x0c3238, 0x155660, 0x24848a, 0x54bdb8),
    "leaf": (0x1b3a1e, 0x2e5f2c, 0x4f8c3c, 0x86bd58), "cream": (0xa08a6a, 0xcab592, 0xe8dabc, 0xfaf4e2), "pink": (0x8a2f5c, 0xc2568a, 0xea8cb6, 0xffc8de),
    "fair": (0x9a6450, 0xc48b70, 0xe6b294, 0xf7d2b6), "deep": (0x3a2018, 0x583224, 0x774834, 0x966046), "blond": (0x7d5a1e, 0xb48730, 0xdfb450, 0xf7de8c),
    "iron": (0x22252e, 0x3a3f4b, 0x5a616f, 0x828a99), "orange": (0x7a3210, 0xb4541a, 0xe2822c, 0xffb65c), "bone": (0x8a846e, 0xb9b298, 0xded8c0, 0xf6f2e4),
})
ALL = {}


def style(f):
    ALL[f.__name__] = f
    return f


def shirt(s, ramp, second=None, sleeves=8, folds=.3):
    """second makes squares of it."""
    s.fill("body", ramp, folds=folds)
    for p in ("arm_r", "arm_l"):
        s.fill(p, ramp, y1=sleeves, folds=folds)
    if second:
        for part, top in (("body", 12), ("arm_r", sleeves), ("arm_l", sleeves)):
            for side in "front back left right".split():
                for y in range(top):
                    for x in range(8):
                        if (x % 3 == 1) != (y % 3 == 1):
                            s.px(part, side, x, y, second, 1)
                        elif x % 3 == 1:
                            s.px(part, side, x, y, second, 0)


def boots(s, ramp, y=8):
    for p in ("leg_r", "leg_l"):
        s.fill(p, ramp, y0=y)
        s.row(p, y, ramp, 3)


def legs(s, ramp, shoe="brown", y=8, folds=.5):
    for p in ("leg_r", "leg_l"):
        s.fill(p, ramp, folds=folds)
    boots(s, shoe, y)


def beard(s, ramp, long=2):
    s.art("head", "front", 0, 5, ["h......h", "hhhMMhhh", "hhhhhhhh"], {"h": (ramp, 2), "M": (ramp, 0)})
    s.art("hat", "front", 1, 6, ["hHhhHh", ".hHHh."], {"h": (ramp, 2), "H": (ramp, 3)})
    for side in ("left", "right"):
        s.art("head", side, 0 if side == "left" else 5, 5, ["hhh", "hhh", "hh." if side == "left" else ".hh"], {"h": (ramp, 1)})
    for y in range(long):
        s.art("jacket", "front", 2, y, ["hHHh" if y == 0 else ".hh."], {"h": (ramp, 2), "H": (ramp, 3)})


def cap(s, ramp, band=None, low=3):
    s.fill("hat", ramp, sides="top", bias=.1)
    s.fill("hat", ramp, sides="front back left right", y0=0, y1=low, bias=.2)
    s.row("hat", low - 1, ramp, 0)
    if band:
        s.row("hat", low - 2, band, 2)


# ------------------------------------------------------------------ the last farmer

def bram(name, duel=False, full=False):
    s = Skin(31)
    man(s, "tan", "white", 0xffd14a if full else 0x4a6a8a, glow=full, scar=False)
    beard(s, "white", 3 if not duel else 2)
    cap(s, "straw", "plaid")
    shirt(s, "plaid", "navy", 9 if not duel else 5)
    for p in ("arm_r", "arm_l"):
        s.fill(p, "tan", y0=9 if not duel else 5, bias=-.2)
    # Overalls with one strap that gave up.
    s.fill("jacket", "denim", y0=5, y1=12, folds=.3)
    for y in range(5):
        s.px("jacket", "front", 1, y, "denim", 2)
        s.px("jacket", "back", 1 + y // 2, y, "denim", 1)
        s.px("jacket", "back", 6 - y // 2, y, "denim", 1)
        if not duel:
            s.px("jacket", "front", 6, y, "denim", 2)
    s.art("jacket", "front", 2, 6, ["pppp", "p..p", "pppp"], {"p": ("denim", 3)})
    s.px("jacket", "front", 1, 5, "gold", 3)
    s.px("jacket", "front", 6, 5, "gold", 3)
    legs(s, "denim", "brown", 8)
    s.art("leg_l", "front", 1, 4, ["ss", "ss"], {"s": ("sack", 1)})
    if duel:
        sash(s, "body", 10, "sack", 1)
        for p in ("arm_r", "arm_l"):
            s.fill(p, "sack", sides="front back left right", y0=8, y1=11)
    if full:
        for i, (x, y) in enumerate([(1, 1), (2, 2), (2, 3), (5, 2), (5, 3), (4, 4), (3, 5)]):
            s.px("jacket", "front", x, y, "lime", 2 + i % 2)
    s.save(name)


@style
def enxada():
    bram("enxada")
    bram("enxada_duel", duel=True)
    bram("enxada_full", duel=True, full=True)
    s = Skin(33)
    man(s, "skin", "orange", 0x3a5a3a, old=False, scar=False)
    cap(s, "sack", "leaf")
    shirt(s, "cream", None, 6)
    for p in ("arm_r", "arm_l"):
        s.fill(p, "skin", y0=6)
    s.fill("jacket", "leaf", sides="back left right", y1=9, folds=.3)
    for x in (0, 1, 6, 7):
        for y in range(9):
            s.px("jacket", "front", x, y, "leaf", 2 - (x in (1, 6)))
    legs(s, "brown", "black")
    sash(s, "body", 10, "rope", 1)
    s.save("enxada_disciple")
    # The second one works at night, with a sack on the head.
    s = Skin(34)
    s.fill("head", "sack", folds=.2)
    s.art("head", "front", 1, 3, ["kk..kk", "k....k", "......", "k.kk.k", ".k..k."], {"k": 0x1c1410})
    s.px("head", "front", 2, 3, 0xff5a3c)
    s.px("head", "front", 5, 3, 0xff5a3c)
    cap(s, "moss", "crimson", 2)
    shirt(s, "moss", None, 12)
    for side in ("front", "back"):
        s.art("body", side, 1, 2, [".ss...", ".ss.p.", "....pp", "pp....", "pp.ss."], {"s": ("sack", 2), "p": ("plaid", 1)})
    for p in ("arm_r", "arm_l"):
        s.fill(p, "straw", y0=9)
    legs(s, "brown", "straw", 10)
    sash(s, "body", 9, "rope", 1)
    s.save("enxada_disciple_1")


def mark_of(rows, colors):
    """A drawing for the back of a coat."""
    def draw(s):
        s.art("jacket", "back", 1, 2, rows, colors)
    return draw


def ruffle(s, ramp):
    s.art("jacket", "front", 2, 0, ["wWWw", "WwwW", ".wW.", ".Ww."], {"w": (ramp, 2), "W": (ramp, 3)})


def long_hair(s, ramp, down=5):
    s.fill("hat", ramp, sides="back", y0=0, folds=.5)
    s.fill("hat", ramp, sides="left right", y0=1, x0=0, x1=8, folds=.4)
    for side, xs in (("left", range(0, 3)), ("right", range(5, 8))):
        for y in range(3, 8):
            for x in xs:
                s.px("hat", side, x, y, None)
    s.fill("jacket", ramp, sides="back", y0=0, y1=down, x0=1, x1=7, folds=.5)


def gloves(s, ramp, y=9):
    for p in ("sleeve_r", "sleeve_l"):
        s.fill(p, ramp, sides="front back left right bottom", y0=y)


def shins(s, ramp, y=3):
    """A leg that burns or flows from the knee."""
    for p in ("pants_r", "pants_l"):
        for side in "front back left right".split():
            for x in range(4):
                for yy in range(y + int(s.r.integers(0, 3)), 12):
                    s.px(p, side, x, yy, ramp, int(s.r.integers(1, 4)))


# ------------------------------------------------------------------ the cook

def flambard(name, duel=False, full=False):
    s = Skin(41)
    man(s, "fair", "blond", 0x6ad8ff if full else 0x3a6ab8, old=False, scar=False, glow=full)
    long_hair(s, "blond", 3)
    # A wave of hair over one eye, and lipstick.
    s.art("hat", "front", 4, 0, ["hHHh", ".hHH", "..hH", "..hH", "...h"], {"h": ("blond", 2), "H": ("blond", 3)})
    s.art("head", "front", 3, 6, ["ll"], {"l": 0xb3263a})
    if not duel:
        for side in "front back left right".split():
            s.fill("hat", "white", sides=side, y0=0, y1=2, bias=.4)
            s.row("hat", 2, "white", 1, sides=side)
        s.fill("hat", "white", sides="top", bias=.3)
    s.fill("body", "white", bias=.2, folds=.3)
    limbs(s, "white")
    s.fill("jacket", "white", y1=12, folds=.3, bias=.2)
    for y in (2, 4, 6, 8):
        s.px("jacket", "front", 2, y, "gold", 3)
        s.px("jacket", "front", 5, y, "gold", 3)
    s.art("jacket", "front", 2, 0, ["rRRr", ".rr."], {"r": ("red", 2), "R": ("red", 3)})
    s.fill("jacket", "black", sides="front", x0=1, x1=7, y0=9)
    sash(s, "body", 9, "red", 1)
    for p in ("arm_r", "arm_l"):
        s.fill(p, "fair", y0=6 if duel else 10)
        s.row(p, 5 if duel else 9, "red", 2)
    legs(s, "black", "black", 9)
    if duel:
        shins(s, "ice" if full else "orange", 2 if full else 4)
    if full:
        s.art("jacket", "back", 1, 2, ["..bb..", ".bBb..", ".bBBb.", "bBWBb.", "bBWWBb", ".bBBb."], {"b": ("ice", 0), "B": ("ice", 2), "W": ("ice", 3)})
    s.save(name)


@style
def diable():
    flambard("diable")
    flambard("diable_duel", duel=True)
    flambard("diable_full", duel=True, full=True)
    for n, (skin, hair, apron) in enumerate((("tan", "black", "red"), ("deep", "hair", "navy"))):
        s = Skin(44 + n)
        man(s, skin, hair, 0x3a2a1c, old=False, scar=False)
        cap(s, apron, None, 2)
        shirt(s, "white", "steel" if n else None, 5)
        for p in ("arm_r", "arm_l"):
            s.fill(p, skin, y0=5)
        s.fill("jacket", apron, sides="front", y0=3, x0=1, x1=7, folds=.3)
        s.art("jacket", "front", 2, 7, ["pppp", "p..p"], {"p": (apron, 0)})
        sash(s, "body", 9, apron, 1)
        legs(s, "black", "brown", 9)
        s.save("diable_disciple" + ("_1" if n else ""))


# ------------------------------------------------------------------ the monk of the waterfalls

def monk(name, duel=False, full=False):
    s = Skin(51)
    man(s, "tan", "tan", 0x7ff0ff if full else 0x2f6f7f, old=False, scar=False, glow=full)
    # Bald, with six points on the forehead and eyebrows that reach the ears.
    s.fill("head", "tan", sides="top back left right", bias=.3)
    s.fill("head", "tan", sides="front", y1=3, bias=.3)
    for x in (2, 3, 4, 5):
        s.px("head", "top", x, 6, "tan", 0)
    s.art("hat", "front", 0, 3, ["HHh..hHH"], {"h": ("white", 1), "H": ("white", 3)})
    beard(s, "white", 4 if not duel else 3)
    s.fill("body", "teal", folds=.4)
    limbs(s, "teal")
    if duel:
        # One shoulder bare.
        s.fill("arm_r", "tan")
        for y in range(12):
            for x in range(0, max(0, 5 - y // 2)):
                s.px("body", "front", x, y, "tan", 2 - (x == 0))
                s.px("body", "back", 7 - x, y, "tan", 1)
        s.fill("arm_l", "tan", y0=8)
    else:
        s.fill("jacket", "orange", sides="front back", folds=.5)
        for y in range(12):
            for x in range(8):
                if x > 5 - y // 3:
                    s.px("jacket", "front", x, y, None)
        s.fill("sleeve_l", "orange", y1=9, folds=.5)
    for i, (x, y) in enumerate([(1, 0), (1, 1), (2, 2), (3, 3), (4, 3), (5, 2), (6, 1), (6, 0)]):
        s.px("jacket", "front", x, y, "brown", 2 + i % 2)
    sash(s, "body", 9, "orange", 2)
    trousers(s, "cream" if duel else "teal", "black")
    if full:
        # A dragon of water drawn on the skin.
        for p in ("arm_r", "arm_l"):
            s.art(p, "front", 0, 1, ["cC..", ".cC.", "..cC", ".cC.", "cC..", ".cC.", "..Cc", "..CC"], {"c": ("teal", 2), "C": ("ice", 3)})
        s.art("jacket", "back", 1, 1, [".CCc..", "Cc..C.", "..cC..", ".Cc...", "..CCc.", "....C.", ".CCc..", "C....."], {"c": ("teal", 3), "C": ("ice", 3)})
    s.save(name)


@style
def kungfu():
    monk("kungfu")
    monk("kungfu_duel", duel=True)
    monk("kungfu_full", duel=True, full=True)
    for n, robe in enumerate(("orange", "navy")):
        s = Skin(54 + n)
        man(s, "fair" if n else "skin", "hair", 0x2a1f1a, old=False, scar=False)
        if n:
            s.art("jacket", "back", 3, 0, ["hH", "hH", "hH", "hH", "hH", "rr", "h."], {"h": ("hair", 1), "H": ("hair", 2), "r": ("red", 2)})
        else:
            s.fill("head", "skin", sides="top back left right", bias=.2)
            s.fill("head", "skin", sides="front", y1=3, bias=.2)
        s.fill("body", robe, folds=.5)
        limbs(s, robe)
        for p in ("arm_r", "arm_l"):
            s.fill(p, "white", y0=8)
        for y in range(6):
            s.px("body", "front", 2 + y // 2, y, "white", 2)
            s.px("body", "front", 6 - y // 2, y, "white", 1)
        sash(s, "body", 9, "black")
        trousers(s, "black" if n else robe, "black")
        s.save("kungfu_disciple" + ("_1" if n else ""))


# ------------------------------------------------------------------ the warden of the tree

def warden(name, duel=False, full=False):
    s = Skin(61)
    man(s, "deep", "crimson", 0xb6ff6a if full else 0x5f9a3c, old=False, scar=False, glow=full)
    s.art("head", "front", 1, 5, ["v....v"], {"v": ("lime", 2)})
    s.art("head", "front", 0, 5, ["........" , "gGGGGGGg", "GgGGGGgG"], {"g": ("moss", 1), "G": ("moss", 2)})
    if not duel:
        s.fill("hat", "moss", sides="top back left right", folds=.4)
        s.row("hat", 0, "moss", 2, sides="front")
        for y in range(1, 7):
            s.px("hat", "front", 0, y, "moss", 1)
            s.px("hat", "front", 7, y, "moss", 1)
        s.px("hat", "front", 1, 1, "moss", 1)
        s.px("hat", "front", 6, 1, "moss", 1)
    else:
        long_hair(s, "crimson", 6)
        # Leaves and two small horns of wood.
        s.art("hat", "front", 0, 0, ["lL.ll.Ll"], {"l": ("leaf", 2), "L": ("leaf", 3)})
    s.fill("body", "brown", folds=.3)
    limbs(s, "leaf" if not duel else "deep")
    s.fill("jacket", "moss", sides="back left right", folds=.5)
    s.fill("jacket", "moss", sides="front", y0=7, folds=.4)
    for i in range(8):
        s.px("jacket", "front", i, i + 1, "sack", 2)
        s.px("jacket", "front", i, i + 2, "sack", 1)
    s.art("jacket", "back", 4, 0, ["rwr", "bbb", "bBb", "bBb", "bBb", "bbb", ".b."], {"r": ("red", 3), "w": ("white", 3), "b": ("brown", 1), "B": ("brown", 3)})
    gloves(s, "brown", 7)
    s.row("sleeve_l", 7, "gold", 2)
    legs(s, "moss", "brown", 6)
    sash(s, "body", 9, "sack", 1)
    if full:
        for p in ("arm_r", "arm_l", "leg_r", "leg_l"):
            s.art(p, "front", 0, 0, [".l..", "..l.", ".lL.", "..l.", ".l..", ".Ll."], {"l": ("lime", 2), "L": ("lime", 3)})
        s.art("jacket", "front", 2, 2, [".ll.", "lLLl", ".ll."], {"l": ("lime", 2), "L": ("lime", 3)})
    s.save(name)


@style
def highwood():
    warden("highwood")
    warden("highwood_duel", duel=True)
    warden("highwood_full", duel=True, full=True)
    for n, cloth in enumerate(("leaf", "sack")):
        s = Skin(64 + n)
        man(s, "skin" if n else "fair", "brown" if n else "orange", 0x3d5a2c, old=False, scar=False)
        cap(s, cloth, "brown", 2)
        s.art("hat", "right", 2, 0, ["r..", "rR.", ".rR"], {"r": ("red", 2), "R": ("red", 3)})
        s.fill("body", "cream", folds=.3)
        limbs(s, "cream")
        s.fill("jacket", cloth, sides="front back left right", y1=10, folds=.4)
        for y in range(5):
            s.px("jacket", "front", 3, y, None)
            s.px("jacket", "front", 4, y, None)
        gloves(s, "brown", 8)
        sash(s, "body", 9, "brown", 1)
        legs(s, "brown", "black", 8)
        s.save("highwood_disciple" + ("_1" if n else ""))


# ------------------------------------------------------------------ the conductor

def maestro(name, duel=False, full=False):
    s = Skin(71)
    man(s, "bone", "white", 0xa8f0ff if full else 0x54328a, old=False, scar=False, glow=full)
    long_hair(s, "white", 4)
    # Half of the face is porcelain.
    s.art("head", "front", 4, 2, ["WWWw", "W..w", "Wkew", "WWWw", "WrWw", "wWw."], {"W": ("white", 3), "w": ("white", 2), "k": 0x0c0a14, "e": 0xa8f0ff if full else 0x0c0a14, "r": ("violet", 2)})
    if not duel:
        # A top hat begins where the head ends.
        s.fill("hat", "black", sides="top")
        for side in "front back left right".split():
            s.fill("hat", "black", sides=side, y0=0, y1=2)
            s.row("hat", 1, "violet", 2, sides=side)
    s.fill("body", "white", folds=.2)
    limbs(s, "violet")
    coat(s, "ice" if full else "violet", "gold", mark=mark_of(["..gg..", ".g..g.", "...g..", "..g...", ".ggg..", "g.g.g.", ".gg..."], {"g": ("gold", 3)}))
    ruffle(s, "white")
    gloves(s, "white", 9)
    legs(s, "black", "black", 7)
    s.row("leg_r", 7, "gold", 2)
    s.row("leg_l", 7, "gold", 2)
    if full:
        for p in ("pants_r", "pants_l"):
            s.fill(p, "ice", sides="front back left right", y0=0, y1=9, folds=.8)
    s.save(name)


@style
def esgrima():
    maestro("esgrima")
    maestro("esgrima_duel", duel=True)
    maestro("esgrima_full", duel=True, full=True)
    for n, cloth in enumerate(("black", "crimson")):
        s = Skin(74 + n)
        man(s, "fair", "blond" if n else "hair", 0x4a3a6a, old=False, scar=False)
        if n:
            long_hair(s, "blond", 5)
        s.fill("body", "white", folds=.2)
        limbs(s, "white")
        s.fill("jacket", cloth, sides="front back left right", y1=12, folds=.3)
        ruffle(s, "white")
        for y in (4, 6, 8):
            s.px("jacket", "front", 3, y, "gold", 3)
        for p in ("sleeve_r", "sleeve_l"):
            s.fill(p, cloth, sides="front back left right top", y1=8, folds=.3)
        legs(s, "cream", "black", 6)
        s.save("esgrima_disciple" + ("_1" if n else ""))


# ------------------------------------------------------------------ the one who cuts the moon

def moon(name, duel=False, full=False):
    s = Skin(81)
    man(s, "bone", "hair", 0xff2a3a, old=False, scar=False, glow=full)
    long_hair(s, "crimson" if full else "hair", 7)
    # Blindfolded until it matters.
    if not duel:
        s.fill("head", "black", sides="front back left right", y0=4, y1=5)
        s.art("head", "front", 0, 3, ["kkkkkkkk"], {"k": ("black", 2)})
    else:
        s.art("head", "front", 1, 5, ["r....r", "r....."], {"r": ("crimson", 3)})
    s.fill("body", "black", folds=.3)
    limbs(s, "black")
    coat(s, "black", "crimson", mark=mark_of([".rrr..", "rRRRr.", "rRRr..", "rRr...", "rRRr..", "rRRRr.", ".rrr.."], {"r": ("crimson", 2), "R": ("crimson", 3)}))
    for p in ("sleeve_r", "sleeve_l"):
        s.row(p, 6, "crimson", 1)
    if duel:
        for side in "front back left right top".split():
            s.fill("sleeve_r", "black", sides=side)
            for x in range(8):
                for y in range(12):
                    s.px("sleeve_r", side, x, y, None)
        s.fill("arm_r", "bone")
        s.art("arm_r", "front", 0, 0, ["rr..", ".rr.", "..rr", ".rr.", "rr..", ".r.."], {"r": ("crimson", 2)})
        s.art("arm_r", "right", 0, 0, ["..rr", ".rr.", "rr..", ".rr.", "..r."], {"r": ("crimson", 1)})
    sash(s, "body", 8, "crimson", 2)
    trousers(s, "black", "black")
    if full:
        for p in ("leg_r", "leg_l", "arm_l"):
            s.art(p, "front", 0, 2, ["R...", ".R..", ".RR.", "..R."], {"R": ("crimson", 3)})
    s.save(name)


@style
def saque():
    moon("saque")
    moon("saque_duel", duel=True)
    moon("saque_full", duel=True, full=True)
    for n in range(2):
        s = Skin(84 + n)
        man(s, "skin", "hair", 0x241a1a, old=False, scar=False)
        if n:
            # A basket hides the whole face.
            s.fill("hat", "straw", sides="front back left right top", folds=.6)
            s.art("hat", "front", 1, 4, ["k.kk.k"], {"k": 0x2a1a10})
        else:
            s.art("head", "front", 0, 5, ["rrrrrrrr", "rRRRRRRr", "rrrrrrrr"], {"r": ("crimson", 1), "R": ("crimson", 2)})
        s.fill("body", "iron", folds=.4)
        limbs(s, "iron")
        for y in range(6):
            s.px("body", "front", 2 + y // 2, y, "crimson", 2)
            s.px("body", "front", 6 - y // 2, y, "crimson", 1)
        for p in ("arm_r", "arm_l"):
            s.fill(p, "white", y0=7)
        sash(s, "body", 8, "crimson")
        trousers(s, "black", "black")
        s.save("saque_disciple" + ("_1" if n else ""))


# ------------------------------------------------------------------ the actor

def actor(name, duel=False, full=False):
    s = Skin(91)
    man(s, "cream", "crimson", 0xffd84a if full else 0x2b1a2a, old=False, scar=False, glow=full)
    # The mask laughs on one side and cries on the other.
    s.art("head", "front", 0, 1, ["WWWWkkkk", "WWWWkkkk", "WrWWkkwk", "WkkWkwwk", "WWWWkkbk", "WkWWkbkk", "WWkkwwkk"],
          {"W": ("white", 3), "k": ("black", 1), "r": ("red", 3), "w": ("white", 3), "b": 0x58a6e8})
    if not duel:
        cap(s, "crimson", "gold", 2)
        s.art("hat", "left", 1, 0, ["Ww.", "wW.", ".W."], {"w": ("white", 2), "W": ("white", 3)})
    s.fill("body", "cream", folds=.2)
    limbs(s, "white")
    for part, h in (("body", 12), ("arm_r", 12), ("arm_l", 12)):
        for side in "front back left right".split():
            for y in range(h):
                for x in range(8):
                    if (x // 2 + (part != "body")) % 2 == 0:
                        s.px(part, side, x, y, "crimson", 2 - (y > 7))
    ruffle(s, "white")
    if not duel:
        s.fill("jacket", "navy", sides="back left right", folds=.5)
        for i, (x, y) in enumerate([(1, 2), (5, 1), (3, 4), (6, 6), (2, 7), (4, 9)]):
            s.px("jacket", "back", x, y, "gold", 3)
    gloves(s, "white", 9)
    sash(s, "body", 9, "gold", 1)
    for n, p in enumerate(("leg_r", "leg_l")):
        s.fill(p, "black" if n else "white", folds=.3)
        s.fill(p, "crimson", y0=9)
    if full:
        # Painted gold for the last act.
        s.fill("jacket", "gold", sides="back left right", folds=.6)
        s.art("jacket", "back", 1, 2, [".cccc.", "cWccWc", "cccccc", "cWWWWc", ".cccc."], {"c": ("crimson", 2), "W": ("white", 3)})
        for p in ("sleeve_r", "sleeve_l"):
            s.fill(p, "gold", sides="front back left right top", y1=3)
    s.save(name)


@style
def teatro():
    actor("teatro")
    actor("teatro_duel", duel=True)
    actor("teatro_full", duel=True, full=True)
    for n in range(2):
        s = Skin(94 + n)
        if n:
            # Somebody drew this one in a hurry.
            s.fill("head", "sack", folds=.1)
            s.art("head", "front", 1, 2, ["kk..kk", "k....k", "......", "k....k", ".kkkk."], {"k": 0x2a1c10})
            s.fill("body", "sack", folds=.1)
            limbs(s, "sack")
            s.art("jacket", "front", 3, 1, ["kk", "..", "kk", "..", "kk"], {"k": 0x2a1c10})
            legs(s, "sack", "sack", 9, .1)
            s.row("body", 9, 0x2a1c10, None)
        else:
            man(s, "skin", "blond", 0x3a2a1c, old=False, scar=False)
            cap(s, "navy", None, 2)
            shirt(s, "cream", None, 7)
            s.fill("jacket", "navy", sides="front back left right", y1=10, folds=.3)
            for y in range(4):
                s.px("jacket", "front", 3, y, None)
                s.px("jacket", "front", 4, y, None)
            legs(s, "brown", "black", 9)
        s.save("teatro_disciple" + ("_1" if n else ""))


# ------------------------------------------------------------------ the one who builds

def builder(name, duel=False, full=False):
    s = Skin(101)
    man(s, "bone", "white", 0xffe27a if full else 0xd8a22e, old=False, scar=False, glow=duel or full)
    s.fill("head", "white", sides="top back", bias=.5)
    long_hair(s, "white", 9)
    s.art("head", "front", 3, 1, ["gg", "GG"], {"g": ("gold", 2), "G": ("gold", 3)})
    s.px("head", "front", 2, 5, "gold", 3)
    s.px("head", "front", 2, 6, "gold", 2)
    s.fill("body", "white", bias=.4, folds=.4)
    limbs(s, "white")
    coat(s, "white", "gold", mark=mark_of([".gggg.", "g.ww.g", "gwkkwg", "gwkkwg", "g.ww.g", ".gggg."], {"g": ("gold", 3), "w": ("white", 3), "k": 0x1a1420}))
    gloves(s, "black", 7)
    for p in ("sleeve_r", "sleeve_l"):
        s.row(p, 7, "gold", 2)
        # Chains around the forearm.
        for side in "front back left right".split():
            for x in range(4):
                s.px(p, side, x, 8 + x % 2, "steel", 2 + x % 2)
                s.px(p, side, x, 10 + x % 2, "steel", 2 + x % 2)
    sash(s, "body", 9, "gold", 1)
    for p in ("leg_r", "leg_l"):
        s.fill(p, "white", folds=.6, bias=.2)
        s.fill(p, "black", y0=10)
    for p in ("pants_r", "pants_l"):
        s.fill(p, "white", sides="front back left right", y1=9, folds=.8, bias=.3)
        s.row(p, 8, "gold", 2)
    if duel:
        # Cracks where the light comes out.
        s.art("jacket", "front", 2, 2, [".gg.", "gGGg", ".Gg.", "..G.", ".G.."], {"g": ("gold", 2), "G": ("gold", 3)})
        s.art("head", "front", 5, 3, ["G.", "gG", "G.", ".g"], {"g": ("gold", 2), "G": ("gold", 3)})
    if full:
        for p in ("arm_r", "arm_l", "leg_r", "leg_l"):
            s.art(p, "front", 0, 1, ["G...", ".G..", ".gG.", "..g.", ".G..", "G..."], {"g": ("gold", 2), "G": ("gold", 3)})
    s.save(name)


@style
def materia():
    builder("materia")
    builder("materia_duel", duel=True)
    builder("materia_full", duel=True, full=True)
    for n in range(2):
        s = Skin(104 + n)
        # Statues that were people, or the other way around.
        ramp = "white" if n == 0 else "iron"
        s.fill("head", ramp, folds=.2)
        s.art("head", "front", 1, 3, ["gggggg", "gGggGg", "gggggg"] if n == 0 else ["......", ".gg...", "..gg.."], {"g": ("gold", 1), "G": ("gold", 3)})
        s.fill("hat", ramp, sides="top back left right", folds=.5)
        s.fill("body", ramp, folds=.5)
        limbs(s, ramp)
        for y in range(12):
            s.px("body", "front", 3 + (y // 3) % 2, y, "gold", 2)
        for p in ("arm_r", "arm_l"):
            s.row(p, 8, "gold", 2)
        sash(s, "body", 9, "gold", 1)
        for p in ("leg_r", "leg_l"):
            s.fill(p, ramp, folds=.7)
            s.row(p, 9, "gold", 2)
        s.save("materia_disciple" + ("_1" if n else ""))


# ------------------------------------------------------------------ the gardener with the kind smile

def gardener(name, duel=False, full=False):
    s = Skin(111)
    man(s, "fair", "brown", 0xffe04a if full else 0x3f8c4a, old=False, scar=False, glow=full)
    # The smile is a little too wide.
    s.art("head", "front", 1, 5, ["......", "mwwwwm", ".mmmm."], {"m": 0x4a1a1e, "w": 0xfff6e0})
    s.art("head", "front", 0, 5, ["p......p"], {"p": ("pink", 2)})
    # A crown of golden petals.
    for side in "front back left right".split():
        s.art("hat", side, 0, 0, ["gGggGggG", "GG.GG.GG", ".g..g..g"], {"g": ("gold", 2), "G": ("gold", 3)})
    s.fill("hat", "leaf", sides="top", folds=.5)
    shirt(s, "cream", None, 7)
    for p in ("arm_r", "arm_l"):
        s.fill(p, "fair", y0=7)
    s.fill("jacket", "leaf", sides="front", y0=3, x0=1, x1=7, folds=.3)
    s.fill("jacket", "leaf", sides="back left right", y0=7, folds=.3)
    for y in range(3):
        s.px("jacket", "front", 1, y, "leaf", 2)
        s.px("jacket", "front", 6, y, "leaf", 2)
    s.art("jacket", "front", 2, 5, [".GG.", "GooG", ".GG."], {"G": ("gold", 3), "o": ("orange", 1)})
    gloves(s, "gold", 9)
    legs(s, "brown", "leaf", 7)
    if duel:
        # Roots and thorns under the sleeves.
        for p in ("sleeve_r", "sleeve_l"):
            s.art(p, "front", 0, 0, ["v...", ".v..", ".vV.", "..v.", ".v..", "vV..", ".v.."], {"v": ("leaf", 1), "V": ("leaf", 3)})
        s.art("head", "front", 1, 4, ["v....v", "......"], {"v": ("leaf", 1)})
    if full:
        s.fill("jacket", "black", sides="back left right front", y0=6, folds=.5)
        s.art("jacket", "back", 1, 1, [".G..G.", "GGGGGG", "GkGGkG", "GGGGGG", "GkkkkG", ".GGGG."], {"G": ("gold", 3), "k": 0x140c10})
        s.art("head", "front", 1, 4, ["kGkkGk"], {"k": 0x0a0608, "G": ("gold", 3)})
    s.save(name)


@style
def flowery():
    gardener("flowery")
    gardener("flowery_duel", duel=True)
    gardener("flowery_full", duel=True, full=True)
    for n, (petal, cloth) in enumerate((("pink", "violet"), ("ice", "navy"))):
        s = Skin(114 + n)
        man(s, "skin" if n else "deep", "hair", 0x2c3a2c, old=False, scar=False)
        for side in "front back left right".split():
            s.art("hat", side, 0, 0, ["pPp.pPpP", ".P...P.."], {"p": (petal, 2), "P": (petal, 3)})
        s.fill("hat", petal, sides="top", folds=.7)
        shirt(s, "cream", None, 8)
        s.fill("jacket", cloth, sides="front back left right", y0=2, folds=.4)
        s.art("jacket", "front", 3, 4, ["PP", "PP"], {"P": (petal, 3)})
        legs(s, "brown", "black", 8)
        s.save("flowery_disciple" + ("_1" if n else ""))


# ------------------------------------------------------------------ the champion who did not fall

def champion(name, duel=False, full=False):
    s = Skin(121)
    man(s, "deep", "grey", 0xffb03a if full else 0x3a2416, glow=full, scar=False)
    beard(s, "white", 1)
    # A nose that was broken three times, and a plaster that became a habit.
    s.art("head", "front", 2, 4, [".pp.", "nnnn"], {"p": ("bone", 2), "n": ("deep", 1)})
    s.px("head", "front", 2, 2, 0x2a130e)
    s.row("hat", 2, "red", 2)
    s.row("hat", 1, "red", 3)
    s.art("hat", "back", 3, 3, ["rr", "r.", ".r"], {"r": ("red", 2)})
    s.fill("body", "deep", folds=.35, bias=.1)
    s.art("body", "front", 0, 1, [".HHddHH.", "HHHddHHH", ".HHddHH.", "...dd...", ".hhddhh.", "...dd...", ".hhddhh."], {"H": ("deep", 3), "h": ("deep", 2), "d": ("deep", 0)})
    limbs(s, "deep")
    for p in ("arm_r", "arm_l"):
        for y in range(7, 12):
            s.row(p, y, "red", 2 + (y % 2 == 0) - (y == 7))
        s.row(p, 7, "white", 3)
    s.fill("leg_r", "red", folds=.3); s.fill("leg_l", "red", folds=.3)
    for p in ("leg_r", "leg_l"):
        s.fill(p, "deep", y0=6, y1=8)
        s.fill(p, "black", y0=8)
        s.row(p, 8, "white", 3)
        s.art(p, "front", 1, 9, ["ww", "..", "ww"], {"w": ("white", 2)})
        for y in range(6):
            s.px(p, "right" if p == "leg_r" else "left", 1, y, "gold", 3)
            s.px(p, "right" if p == "leg_r" else "left", 2, y, "gold", 2)
    # The belt he defended for twenty two years.
    for y in (9, 10):
        s.row("jacket", y, "gold", 2 + (y == 9))
    s.art("jacket", "front", 2, 8, ["gGGg", "GrRG", "GRrG", "gGGg"], {"g": ("gold", 1), "G": ("gold", 3), "r": ("red", 2), "R": ("orange", 3)})
    if not duel:
        coat(s, "crimson", "gold", mark=mark_of([".o..o.", "ooOOoo", "oOYYOo", ".oYYo.", "..OO..", ".o..o."], {"o": ("orange", 1), "O": ("orange", 3), "Y": ("gold", 3)}))
        s.fill("hat", "crimson", sides="back left right", y0=4, bias=-.2)
    if full:
        for part, cells in (("body", [(1, 2), (2, 3), (2, 4), (5, 1), (6, 2), (5, 3), (4, 5), (3, 6)]), ("arm_r", [(1, 1), (2, 2), (2, 3), (1, 4)]), ("arm_l", [(2, 1), (1, 2), (1, 3), (2, 4)])):
            for x, y in cells:
                s.px(part, "front", x, y, "orange", 3)
        s.art("body", "back", 1, 1, ["o....o", "oo..oo", ".oYYo.", "..YY..", ".o..o."], {"o": ("orange", 2), "Y": ("gold", 3)})
    s.save(name)


@style
def boxe():
    champion("boxe")
    champion("boxe_duel", duel=True)
    champion("boxe_full", duel=True, full=True)
    for n, (skin, hair, short) in enumerate((("tan", "hair", "navy"), ("fair", "orange", "teal"))):
        s = Skin(124 + n)
        man(s, skin, hair, 0x2c3a5a, old=False, scar=False)
        for side in "front back left right".split():
            s.fill("hat", short, sides=side, y0=0, y1=3, bias=.2)
        for side, x in (("left", 2), ("right", 3)):
            s.fill("hat", short, sides=side, y0=3, x0=x, x1=x + 3)
        s.fill("body", "grey" if n else "white", folds=.3)
        limbs(s, skin)
        for p in ("arm_r", "arm_l"):
            s.fill(p, short, y0=8)
            s.row(p, 8, "white", 3)
        for p in ("leg_r", "leg_l"):
            s.fill(p, short, folds=.3)
            s.fill(p, skin, y0=6, y1=9)
            s.fill(p, "black", y0=9)
        sash(s, "body", 10, "white", 1)
        s.save("boxe_disciple" + ("_1" if n else ""))


# ------------------------------------------------------------------ the queen of the last bullet

def queen(name, duel=False, full=False):
    s = Skin(131)
    man(s, "skin", "hair", 0xa8ff4a if full else 0x4f9a2e, old=False, scar=False, glow=full)
    # A woman: long lashes, painted lips, a beauty spot, black hair to the waist with one green lock.
    s.art("head", "front", 0, 3, ["........", "kW....Wk", "........", "...lL.s.", "........"], {"k": 0x14101a, "W": 0xf6f2ea, "l": 0xc22c46, "L": 0x8e1a34, "s": 0x3a2018})
    s.art("head", "front", 2, 4, ["e..e"], {"e": 0xa8ff4a if full else 0x4f9a2e})
    s.art("head", "front", 1, 3, ["bb..bb"], {"b": 0x1a1620})
    s.art("head", "front", 1, 5, ["r....r"], {"r": 0xd98a72})
    long_hair(s, "hair", 9)
    for y in range(8):
        s.px("jacket", "back", 2, y, "leaf", 3)
    for side, xs in (("left", (0, 1)), ("right", (6, 7))):
        for x in xs:
            for y in range(1, 8):
                s.px("hat", side, x, y, "hair", 2 - y // 4)
    s.art("hat", "front", 0, 0, ["hHhhhHHh", "h.....Hh", "h......g", "g......g", "h......h", "h......h"], {"h": ("hair", 1), "H": ("hair", 3), "g": ("leaf", 3)})
    if not duel:
        # The hat has a snakeskin band. Nobody asked the snake.
        s.fill("hat", "black", sides="top", bias=.5)
        s.fill("hat", "black", sides="front back left right", y0=0, y1=2, bias=.5)
        for side in "front back left right".split():
            for x in range(8):
                s.px("hat", side, x, 2, "leaf", 3 if x % 2 else 1)
    # White shirt, corset of scales, short jacket.
    s.fill("body", "white", bias=.2, folds=.3)
    s.art("body", "front", 2, 0, ["SSSS", ".SS.", ".Ss."], {"S": ("skin", 2), "s": ("skin", 1)})
    for side in "front back left right".split():
        for y in range(4, 10):
            for x in range(8):
                s.px("body", side, x, y, "leaf", 0 if (x + y) % 2 else 1 + (y % 3 == 0))
    s.art("body", "front", 3, 4, ["gg", "..", "gg", "..", "gg"], {"g": ("gold", 3)})
    for x in (0, 7):
        for y in range(5, 9):
            s.px("body", "front", x, y, "black", 0)
    limbs(s, "white")
    for p in ("arm_r", "arm_l"):
        s.fill(p, "skin", y0=8 if not duel else 3)
        s.fill(p, "black", y0=10)
        s.row(p, 9, "gold", 3)
    s.fill("jacket", "crimson", sides="left right", y1=6, folds=.3)
    for y in range(6):
        for x in (0, 1, 6, 7):
            s.px("jacket", "front", x, y, "crimson", 2 - (x in (1, 6)))
    if not duel:
        for p in ("sleeve_r", "sleeve_l"):
            s.fill(p, "crimson", sides="front back left right top", y1=7, folds=.4)
            s.row(p, 6, "gold", 2)
    else:
        # On the arm: one snake that goes around three times.
        for p in ("arm_r", "arm_l"):
            for k, side in enumerate(("front", "left", "back", "right")):
                for x in range(4):
                    for turn in range(2):
                        s.px(p, side, x, 3 + turn * 3 + (k * 4 + x) // 6, "lime" if full else "leaf", 2)
    # Gun belt low on the hip, tight trousers, tall boots with spurs.
    for p in ("leg_r", "leg_l"):
        s.fill(p, "black", folds=.3)
        s.fill(p, "brown", y0=6, bias=.3)
        s.row(p, 6, "gold", 2)
        s.px(p, "back", 1, 10, "gold", 3)
        s.px(p, "back", 2, 10, "gold", 3)
    for side in "front back left right".split():
        for x in range(8):
            s.px("jacket", side, x, 10, "brown", 2)
            s.px("jacket", side, x, 11, "gold" if x % 2 else "brown", 3 if x % 2 else 1)
    s.art("jacket", "front", 3, 10, ["GG", "GG"], {"G": ("gold", 3)})
    for p, side in (("pants_r", "right"), ("pants_l", "left")):
        s.fill(p, "brown", sides=side, y0=0, y1=5, x0=1, x1=3)
        s.row(p, 4, "gold", 2, sides=side, x0=1, x1=3)
    if full:
        for x, y in ((1, 5), (6, 5), (1, 6), (6, 6)):
            s.px("head", "front", x, y, "lime", 2)
    s.save(name)


@style
def pistolas():
    queen("pistolas")
    queen("pistolas_duel", duel=True)
    queen("pistolas_full", duel=True, full=True)
    for n, (skin, hair, vest) in enumerate((("tan", "brown", "leaf"), ("deep", "hair", "gold"))):
        s = Skin(134 + n)
        man(s, skin, hair, 0x3a2a1c, old=False, scar=False)
        cap(s, "brown", vest, 2)
        s.art("head", "front", 0, 5, ["vVvvVvvV", "VvVVvVVv", ".vVvvVv."], {"v": (vest, 1), "V": (vest, 2)})
        shirt(s, "cream" if n else "grey", "white" if not n else None, 10)
        for side in ("back", "left", "right"):
            s.fill("jacket", "brown", sides=side, y1=9, folds=.3)
        for y in range(9):
            for x in (0, 1, 6, 7):
                s.px("jacket", "front", x, y, "brown", 2 - (x in (1, 6)))
        for p in ("arm_r", "arm_l"):
            s.fill(p, skin, y0=10)
        legs(s, "denim", "brown", 8)
        sash(s, "body", 10, "black", 1)
        s.px("body", "front", 3, 10, "gold", 3)
        s.px("body", "front", 4, 10, "gold", 3)
        s.save("pistolas_disciple" + ("_1" if n else ""))


# ------------------------------------------------------------------ she who talks with the dead

def keeper(name, duel=False, full=False):
    s = Skin(141)
    man(s, "fair", "white", 0x8ef0ff if full else 0x5a6a8a, old=False, scar=False, glow=full)
    # Small glasses, deep lines, a bun with two sticks.
    s.art("head", "front", 1, 5, ["w....w", ".w..w.", "..mm.."], {"w": ("fair", 1), "m": 0xb0605a})
    s.art("hat", "front", 0, 4, ["ggg..ggg" if not duel else "........"], {"g": ("gold", 2)})
    s.fill("hat", "white", sides="top", bias=.1)
    s.fill("hat", "white", sides="back", y0=0, y1=5, x0=1, x1=7, bias=.4, folds=.5)
    s.art("hat", "back", 0, 1, ["t......t", ".t.ww.t.", "..wWWw..", ".twWWwt.", "t..ww..t"], {"t": ("red", 3), "w": ("white", 1), "W": ("white", 3)})
    s.row("hat", 0, "white", 3)
    # A kimono the colour of the morning, with cranes.
    s.fill("body", "teal", folds=.3)
    s.art("body", "front", 1, 0, ["wSSSSw", "ww.Sww", ".wwww.", "..ww..", "...w.."], {"w": ("white", 3), "S": ("fair", 2)})
    limbs(s, "fair")
    for p in ("sleeve_r", "sleeve_l"):
        s.fill(p, "teal", sides="front back left right top", y1=9 if not duel else 5, folds=.4)
        s.row(p, 8 if not duel else 4, "ice", 3)
        for x, y in ((1, 2), (2, 3), (2, 2), (0, 5), (1, 5)):
            s.px(p, "front", x, y, "white", 3)
    if duel:
        for p in ("arm_r", "arm_l"):
            for y in range(6, 11):
                s.row(p, y, "white", 3 if y % 2 else 1)
        # The cord that ties the sleeves back.
        for i in range(6):
            s.px("jacket", "front", 1 + i, i, "red", 2); s.px("jacket", "front", 6 - i, i, "red", 3)
            s.px("jacket", "back", 1 + i, i, "red", 2); s.px("jacket", "back", 6 - i, i, "red", 3)
    for y in range(7, 11):
        s.row("body", y, "ice", 1 + (y % 2) + (y == 7))
    s.art("body", "front", 3, 8, ["gg", "gg"], {"g": ("gold", 3)})
    s.art("jacket", "back", 2, 7, ["iIIi", "IiiI", "iIIi", ".II."], {"i": ("ice", 1), "I": ("ice", 3)})
    for a, b in (("leg_r", "pants_r"), ("leg_l", "pants_l")):
        s.fill(a, "white", folds=.2)
        s.fill(a, "brown", y0=11)
        s.fill(b, "teal", sides="front back left right", y0=0, y1=9 if not duel else 7, folds=.6)
        s.row(b, 8 if not duel else 6, "ice", 2)
        for x, y in ((1, 4), (2, 5), (1, 6), (2, 4)):
            s.px(b, "front", x, y, "white", 3)
    if full:
        for part in ("body", "jacket"):
            for x, y in ((0, 4), (7, 3), (1, 6), (6, 5)):
                s.px(part, "front", x, y, "ice", 3)
        for p in ("arm_r", "arm_l"):
            s.fill(p, "ice", y0=9, bias=.5)
    s.save(name)


@style
def nunchaku():
    keeper("nunchaku")
    keeper("nunchaku_duel", duel=True)
    keeper("nunchaku_full", duel=True, full=True)
    for n, (skin, hair, cloth) in enumerate((("skin", "hair", "white"), ("tan", "brown", "ice"))):
        s = Skin(144 + n)
        man(s, skin, hair, 0x2c4a5a, old=False, scar=False)
        s.row("hat", 2, "teal", 3)
        s.art("hat", "back", 3, 3, ["tt", "t.", "t."], {"t": ("teal", 2)})
        if n:
            # The mask of a small ghost, pushed to the side.
            s.art("hat", "left", 1, 1, ["wwww", "wkwk", "wwww", ".ww."], {"w": ("white", 3), "k": 0x14202a})
        s.fill("body", cloth, folds=.4)
        s.art("body", "front", 1, 0, ["t.SS.t", "tt.Stt", ".tttt.", "..tt..", "...t.."], {"t": ("teal", 2), "S": (skin, 2)})
        limbs(s, skin)
        for p in ("sleeve_r", "sleeve_l"):
            s.fill(p, cloth, sides="front back left right top", y1=6, folds=.4)
            s.row(p, 5, "teal", 2)
        trousers(s, "teal" if not n else "navy")
        sash(s, "body", 9, "black")
        s.save("nunchaku_disciple" + ("_1" if n else ""))


# ------------------------------------------------------------------ the hermit

def hermit(name, duel=False, full=False):
    s = Skin(151)
    man(s, "tan", "brown", 0xffc83a if full else 0x6a4a22, old=False, scar=False, glow=full)
    # More beard than man, with a leaf in it.
    s.art("head", "front", 0, 5, ["h......h", "hhhMMhhh", "hHhhhhHh"], {"h": ("brown", 2), "H": ("brown", 3), "M": ("brown", 0)})
    s.art("hat", "front", 0, 5, ["h......h", "hHh..hHh", "hhHHHHhh"], {"h": ("brown", 1), "H": ("brown", 3)})
    for y in range(6):
        s.art("jacket", "front", 1 + y // 3, y, ["hHhhHh"[: 6 - 2 * (y // 3)]], {"h": ("brown", 2), "H": ("brown", 3)})
    s.px("jacket", "front", 5, 3, "leaf", 3); s.px("jacket", "front", 5, 2, "leaf", 2)
    long_hair(s, "brown", 7)
    s.row("hat", 1, "gold", 2)
    s.fill("body", "tan", folds=.3)
    s.fill("jacket", "sack", sides="back left right", y0=0, folds=.5)
    for y in range(12):
        s.px("jacket", "front", 0, y, "sack", 2); s.px("jacket", "front", 7, y, "sack", 1)
    if duel:
        for side in "back left right".split():
            for y in range(12):
                for x in range(8):
                    if y < 8:
                        s.px("jacket", side, x, y, None)
        for i in range(8):
            s.px("body", "front", i, 1 + i, "rope", 2); s.px("body", "back", 7 - i, 1 + i, "rope", 2)
    limbs(s, "tan")
    for p in ("arm_r", "arm_l"):
        for y in range(7, 11):
            s.row(p, y, "rope", 3 if y % 2 else 1)
        s.fill(p, "iron", y0=11, bias=.4)
    if not duel:
        for p in ("sleeve_r", "sleeve_l"):
            s.fill(p, "sack", sides="front back left right top", y1=5, folds=.6)
    s.fill("leg_r", "moss", folds=.5); s.fill("leg_l", "moss", folds=.5)
    for p in ("leg_r", "leg_l"):
        s.fill(p, "tan", y0=7)
        for y in (8, 10):
            s.row(p, y, "rope", 1)
        s.row(p, 11, "brown", 1)
    for y in (9, 10):
        s.row("jacket", y, "rope", 3 - (y == 10))
    s.art("jacket", "front", 3, 9, ["gg", "gg", "r.", "r."], {"g": ("gold", 3), "r": ("rope", 2)})
    if full:
        for part in ("arm_r", "arm_l"):
            s.fill(part, "iron", y0=4, bias=.5)
            for x, y in ((0, 4), (1, 5), (2, 6), (1, 8), (2, 9)):
                s.px(part, "front", x, y, "gold", 3)
    s.save(name)


@style
def bastao():
    hermit("bastao")
    hermit("bastao_duel", duel=True)
    hermit("bastao_full", duel=True, full=True)
    for n, (skin, hair, cloth) in enumerate((("skin", "brown", "orange"), ("deep", "hair", "gold"))):
        s = Skin(154 + n)
        man(s, skin, hair, 0x3a2a1c, old=False, scar=False)
        if n:
            s.fill("hat", "straw", sides="top", bias=.3)
            s.fill("hat", "straw", sides="front back left right", y0=0, y1=3, folds=.5)
        s.row("hat", 3 if n else 2, "gold", 2)
        s.fill("body", cloth, folds=.5)
        s.art("body", "front", 0, 0, ["..SSSS..", "....SSS.", ".....SSS"], {"S": (skin, 2)})
        limbs(s, skin)
        for p in ("arm_r", "arm_l"):
            s.row(p, 9, "iron", 3); s.row(p, 10, "iron", 1)
        s.fill("sleeve_l", cloth, sides="front back left right top", y1=6, folds=.5)
        trousers(s, "sack", "brown")
        sash(s, "body", 9, "brown", 2)
        s.save("bastao_disciple" + ("_1" if n else ""))


# ------------------------------------------------------------------ the professor of toys

def professor(name, duel=False, full=False):
    s = Skin(161)
    man(s, "fair", "ice", 0xfff08a if full else 0x3a8ac8, old=False, scar=False, glow=full)
    # A moustache with two curls, round pink cheeks, hair blown to one side.
    s.art("head", "front", 0, 5, ["wp....pw", ".wWWWWw.", "...mm..."], {"w": ("white", 1), "W": ("white", 3), "p": 0xe89a86, "m": 0x9a4a44})
    s.art("hat", "front", 0, 5, ["W......W", ".WW..WW."], {"W": ("white", 3)})
    s.art("hat", "front", 0, 0, ["iIiIIiII", ".iI.iIiI", ".....iIi", "......iI"], {"i": ("ice", 1), "I": ("ice", 3)})
    s.fill("hat", "ice", sides="back left right", y0=0, y1=5, folds=.7)
    if not duel:
        # Top hat with a propeller. It works.
        s.fill("hat", "navy", sides="top", bias=.5)
        s.fill("hat", "navy", sides="front back left right", y0=0, y1=3, bias=.5)
        s.row("hat", 2, "gold", 3)
        s.art("hat", "top", 1, 3, ["rrRYYbBB", "rR.YY.bB"][:1], {"r": ("red", 2), "R": ("red", 3), "Y": ("gold", 3), "b": ("ice", 1), "B": ("ice", 3)})
    s.fill("body", "white", bias=.2)
    for side in "front back left right".split():
        for x in range(8):
            for y in range(12):
                if x % 2 == 0:
                    s.px("body", side, x, y, "ice", 2 - y // 8)
    s.art("body", "front", 2, 0, ["rRRr", ".rr."], {"r": ("red", 2), "R": ("red", 3)})
    for p in ("arm_r", "arm_l"):
        s.fill(p, "white", bias=.2)
        for side in "front back left right".split():
            for x in range(4):
                for y in range(9):
                    if y % 2 == 0:
                        s.px(p, side, x, y, "ice", 2)
        s.fill(p, "white", y0=10, bias=.6)
        s.row(p, 9, "gold", 3)
    # Braces, and under them a waistcoat with a watch that is late.
    s.fill("jacket", "gold", sides="front", y0=4, y1=10, x0=1, x1=7, folds=.2)
    s.fill("jacket", "gold", sides="back left right", y0=4, y1=10, folds=.2)
    for y in range(4):
        for x in (1, 6):
            s.px("jacket", "front", x, y, "gold", 2); s.px("jacket", "back", x, y, "gold", 1)
    s.art("jacket", "front", 3, 4, ["nn", "..", "nn", "..", "nn"], {"n": ("navy", 1)})
    s.art("jacket", "front", 4, 7, ["ww", ".w"], {"w": ("white", 3)})
    if not duel:
        for p in ("pants_r", "pants_l"):
            s.fill(p, "navy", sides="back", y0=0, y1=7, folds=.4)
    for p in ("leg_r", "leg_l"):
        s.fill(p, "navy", folds=.3)
        for side in "front back left right".split():
            for y in range(7, 10):
                s.row(p, y, "white" if y % 2 else "red", 3 if y % 2 else 2, sides=side)
        s.fill(p, "brown", y0=10, bias=.4)
    if full:
        s.fill("hat", "white", sides="front", y0=0, y1=1, bias=1)
        for p in ("arm_r", "arm_l"):
            s.art(p, "front", 0, 1, ["Y..Y", ".YY.", "Y..Y"], {"Y": ("gold", 3)})
        s.art("jacket", "back", 0, 1, ["W......W", "WW....WW", "wWW..WWw", ".wWWWWw.", "..wWWw.."], {"w": ("ice", 2), "W": ("white", 3)})
    s.save(name)


@style
def yoyo():
    professor("yoyo")
    professor("yoyo_duel", duel=True)
    professor("yoyo_full", duel=True, full=True)
    for n, (skin, hair, cloth) in enumerate((("tan", "hair", "gold"), ("fair", "orange", "ice"))):
        s = Skin(164 + n)
        man(s, skin, hair, 0x2c5a8a, old=False, scar=False)
        cap(s, "red" if n else "navy", "gold", 2)
        s.art("hat", "top", 1, 3, ["YYrrYY"], {"Y": ("gold", 3), "r": ("red", 3)})
        s.art("head", "front", 1, 5, ["pp..pp"], {"p": 0xe09a80 if n else 0xb0684c})
        shirt(s, "white", None, 7)
        for side in "front back left right".split():
            for y in range(0, 12, 2):
                s.row("body", y, cloth, 2, sides=side)
        for p in ("arm_r", "arm_l"):
            s.fill(p, skin, y0=5)
        for y in range(10):
            for x in (1, 6):
                s.px("jacket", "front", x, y, "red", 2); s.px("jacket", "back", x, y, "red", 1)
        legs(s, "navy" if n else "brown", "red" if not n else "brown", 9)
        for p in ("leg_r", "leg_l"):
            s.fill(p, skin, y0=6, y1=8)
        s.save("yoyo_disciple" + ("_1" if n else ""))


@style
def hats():
    """The boxes of MasterHats, on one sheet of 128."""
    s = Skin(170, 128)
    brim, crown, curl, top = (0, 0, 14, 1, 16), (0, 20, 9, 4, 9), (64, 0, 1, 3, 14), (40, 20, 3, 1, 8)
    for p in (brim, crown, curl, top):
        s.fill(p, "black", bias=.7, folds=.15)
    for side in "front back left right".split():
        for x in range(9):
            # Scales all around, and a clasp in front.
            s.px(crown, side, x, 3, "leaf", 1 + 2 * (x % 2))
            s.px(crown, side, x, 2, "leaf", 3 - 2 * (x % 2))
    s.art(crown, "front", 3, 1, [".g.", "gyg", ".g."], {"g": ("gold", 2), "y": ("lime", 3)})
    for side in ("left", "right"):
        s.row(curl, 0, "gold", 2, sides=side)
    low, tube = (0, 40, 12, 1, 12), (0, 56, 9, 7, 9)
    s.fill(low, "navy", bias=.7); s.fill(tube, "navy", bias=.6, folds=.2)
    for y in (4, 5):
        s.row(tube, y, "gold", 3 - (y == 5))
    s.art(tube, "front", 6, 2, ["W.", "wW", "w."], {"W": ("ice", 3), "w": ("ice", 2)})
    s.fill((40, 56, 1, 3, 1), "steel")
    s.fill((48, 64, 2, 1, 2), "gold", bias=1)
    for v, c in ((56, "red"), (59, "gold"), (68, "ice")):
        s.fill((48, v, 6, 1, 2), c, bias=.6)
    bun = (64, 40, 5, 5, 4)
    s.fill(bun, "white", folds=.6, bias=.3)
    s.row(bun, 4, "red", 2)
    s.fill((84, 40, 1, 12, 1), "red", bias=.5)
    s.fill((84, 40, 1, 12, 1), "gold", y1=2, bias=1)
    bird, head = (92, 40, 3, 3, 4), (108, 40, 2, 2, 2)
    s.fill(bird, "gold", bias=.5); s.fill(bird, "white", sides="bottom front", bias=.5)
    s.fill(head, "gold", bias=.8)
    for side in ("left", "right"):
        s.px(head, side, 1, 0, 0x17131c)
        for x in range(1, 4):
            s.px(bird, side, x, 1, "black", 2)
    s.fill((118, 40, 1, 1, 1), "orange", bias=.5); s.fill((108, 46, 2, 1, 3), "black", bias=.6)
    s.save("hats")


if __name__ == "__main__":
    for name in sys.argv[1:] or ALL:
        ALL[name]()
