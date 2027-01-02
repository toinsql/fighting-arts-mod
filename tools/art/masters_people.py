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


if __name__ == "__main__":
    for name in sys.argv[1:] or ALL:
        ALL[name]()
