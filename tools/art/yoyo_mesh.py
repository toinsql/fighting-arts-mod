#!/usr/bin/env python3
"""O yo-yo, as barras e o grifo: caixas como num modelo do Blockbench, e a pintura de cada face.

    python tools/art/yoyo_mesh.py

Medidas em unidades (16 = um bloco), -z e a frente e y e para cima. A origem do grifo e onde o quadril de quem monta encosta nas costas
dele. Cada parte tem um eixo (pivot) e um pai: quem mexe nelas e YoyoGriffin.java. Folhas de pena sao placas finas com a beirada recortada.
O yo-yo e redondo, entao a malha dele nasce no Java (YoyoModel); daqui sai so a pintura, yoyo.png.
"""
import json
import math
import sys
from pathlib import Path
import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/fightingarts"
SIDE, PX = 256, 2


def mirror(cubes):
    return [((-b[0], a[1], a[2]), (-a[0], b[1], b[2]), *rest) for a, b, *rest in cubes]


# nome: (pai, pivot, [(de, ate, material)])
PARTS = {
    "body": (None, (0, -5, 2), [((-5, -10, -9), (5, 0, 8), "pelo"), ((-4.5, -9.4, 8), (4.5, -.4, 16), "pelo")]),
    "chest": ("body", (0, -5, -9), [((-6, -11.6, -16), (6, 1.4, -8.5), "juba"), ((-4.5, -13.2, -14.5), (4.5, -11.6, -9.5), "juba"), ((-2.6, -12.4, -17.4), (2.6, -2, -16), "juba")]),
    "neck": ("chest", (0, -3, -14), [((-4.2, -7, -22), (4.2, 3.4, -13), "juba"), ((-3, 3.4, -21), (3, 5, -14), "juba")]),
    "head": ("neck", (0, -1.5, -21), [((-4, -5.6, -30), (4, 3.2, -20.5), "rosto"), ((-2.2, -3.2, -35), (2.2, .8, -30), "bico"), ((-1.3, -5.6, -36), (1.3, -2.2, -33.4), "bico"),
                                       ((-4.35, -.2, -28.6), (-3.4, 1.6, -26.4), "olho"), ((3.4, -.2, -28.6), (4.35, 1.6, -26.4), "olho"), ((-4.6, 1.5, -30.2), (4.6, 2.7, -25), "ouro"),
                                       ((2.2, 2.6, -25), (3.6, 7.6, -22.6), "juba"), ((-3.6, 2.6, -25), (-2.2, 7.6, -22.6), "juba"), ((2.5, 6.4, -23.4), (3.3, 9.4, -21.6), "ponta"), ((-3.3, 6.4, -23.4), (-2.5, 9.4, -21.6), "ponta"),
                                       ((-.5, 3.2, -26), (.5, 6.2, -20), "crista")]),
    "jaw": ("head", (0, -3.6, -30), [((-1.7, -4.9, -34), (1.7, -3.5, -29.5), "bico")]),
    "tail1": ("body", (0, -2.6, 15.4), [((-1.2, -3.8, 15), (1.2, -1.4, 24), "pelo")]),
    "tail2": ("tail1", (0, -2.6, 23.6), [((-1, -3.6, 23.4), (1, -1.6, 32), "pelo")]),
    "tail3": ("tail2", (0, -2.6, 31.6), [((-.9, -3.5, 31.4), (.9, -1.7, 37), "pelo"), ((-2.4, -5, 36), (2.4, -.2, 42), "ponta"), ((-1.5, -4.1, 42), (1.5, -1.1, 45.5), "ouro")]),
}
WING = {
    "wing": ("chest", (5, -1.6, -11), [((4.4, -2.9, -13.4), (22, .1, -8.6), "juba"), ((5, -1.9, -8.8), (22, -1.1, 6.5), "asa")]),
    "wing_tip": ("wing", (21.6, -1.5, -11), [((21.4, -2.5, -12.8), (37, -.3, -9), "juba"), ((20.6, -2.9, -13.3), (22.8, .1, -8.5), "ouro")]),
}
for i in range(6):
    a = 22 + i * 2.9
    WING[f"quill{i}"] = ("wing_tip", (a + 1.6, -1.3, -9.5), [((a, -1.65 + i * .05, -9.4), (a + 3.5, -1.05 + i * .05, 11.5 + 2.2 * math.sin(i * .9) + (1.5 if i > 2 else 0)), "pena")])
LEGS = {
    "arm": ("chest", (4, -8.5, -12), [((2, -15, -14.4), (6.2, -7, -9.4), "juba")]),
    "talon": ("arm", (4.1, -14.4, -12), [((3.1, -21, -13), (5.1, -14.4, -11), "perna"), ((3.4, -22.2, -17), (4.8, -20.9, -11.5), "perna"), ((1.9, -22.2, -16), (3.2, -20.9, -12), "perna"), ((5, -22.2, -16), (6.3, -20.9, -12), "perna"), ((3.5, -22.2, -11.6), (4.7, -20.9, -8.8), "perna"),
                                       ((3.7, -23.4, -18.2), (4.5, -21.4, -16.8), "garra"), ((2.1, -23.4, -17.2), (2.9, -21.4, -15.8), "garra"), ((5.3, -23.4, -17.2), (6.1, -21.4, -15.8), "garra"), ((3.7, -23.2, -9.2), (4.5, -21.4, -8), "garra")]),
    "thigh": ("body", (4, -5.5, 12), [((2.2, -13.6, 7.4), (6.7, -3.4, 16), "pelo")]),
    "shin": ("thigh", (4.5, -12.6, 14), [((3, -20, 12.4), (6.1, -12.2, 15.8), "pelo"), ((2.7, -22.4, 9), (6.4, -19.6, 15.9), "pata")]),
}
for name, (parent, pivot, cubes) in {**WING, **LEGS}.items():
    up = parent if parent in ("chest", "body") else parent + "_r"
    PARTS[name + "_r"] = (up, pivot, cubes)
    PARTS[name + "_l"] = (up[:-2] + "_l" if up.endswith("_r") else up, (-pivot[0], pivot[1], pivot[2]), mirror(cubes))

FACES = {"north": (0, 1, 2, -1), "south": (0, 1, 2, 1), "west": (2, 1, 0, -1), "east": (2, 1, 0, 1), "down": (0, 2, 1, -1), "up": (0, 2, 1, 1)}   # eixo u, eixo v, eixo da normal, lado
LIGHT = {"up": 1.06, "north": .96, "south": .90, "east": .96, "west": .96, "down": .74}
TONES = {       # escuro, meio, claro, brilho
    "pelo": ((196, 142, 62), (232, 186, 104), (248, 216, 146), (255, 240, 196)),
    "juba": ((182, 212, 232), (222, 239, 249), (242, 250, 255), (255, 255, 255)),
    "rosto": ((206, 226, 240), (234, 245, 252), (248, 253, 255), (255, 255, 255)),
    "asa": ((120, 176, 220), (182, 220, 244), (230, 246, 255), (255, 255, 255)),
    "pena": ((86, 150, 212), (150, 206, 242), (224, 244, 255), (255, 255, 255)),
    "ponta": ((92, 150, 206), (150, 204, 240), (206, 236, 252), (255, 255, 255)),
    "crista": ((222, 150, 40), (248, 196, 84), (255, 226, 138), (255, 248, 210)),
    "bico": ((196, 116, 24), (242, 168, 44), (255, 206, 92), (255, 240, 176)),
    "ouro": ((170, 104, 24), (232, 166, 54), (255, 210, 104), (255, 244, 190)),
    "perna": ((186, 124, 30), (232, 172, 56), (252, 208, 104), (255, 236, 170)),
    "pata": ((206, 158, 84), (240, 202, 130), (252, 228, 172), (255, 246, 214)),
    "garra": ((40, 44, 62), (74, 82, 108), (126, 138, 168), (200, 212, 232)),
    "olho": ((36, 96, 190), (80, 190, 255), (190, 240, 255), (255, 255, 255)),
}


def pack():
    todo = []
    for part, (_, _, cubes) in PARTS.items():
        for i, (a, b, mat) in enumerate(cubes):
            size = np.array(b) - np.array(a)
            for face, (u, v, n, s) in FACES.items():
                todo.append((part, i, face, mat, max(1, round(size[u] * PX)), max(1, round(size[v] * PX))))
    todo.sort(key=lambda t: (-t[5], -t[4]))
    x = y = row = 0
    spot = {}
    for part, i, face, mat, w, h in todo:
        if x + w > SIDE:
            x, y, row = 0, y + row, 0
        spot[part, i, face] = (x, y, w, h, mat)
        x += w
        row = max(row, h)
    assert y + row <= SIDE, (y + row)
    return spot


def scales(u, v, w=8, h=6):
    """Penas em escama: cada uma e um arco, as de baixo cobertas pelas de cima. Devolve 0 (sombra) a 3 (ponta clara)."""
    r = v // h
    q = (u + (r % 2) * (w // 2)) % w - (w - 1) / 2
    d = v % h
    edge = h - 1 - (abs(q) / (w / 2)) ** 2 * (h * .7)
    return 0 if d > edge else 3 if d > edge - 1.2 else 2 if abs(q) < w * .2 else 1


def paint():
    """u cresce com o eixo, v desce: a linha 0 e o alto da face. Nas placas (up e down) v desce para tras, para a beirada da asa."""
    im, glow = np.zeros((SIDE, SIDE, 4), np.uint8), np.zeros((SIDE, SIDE, 4), np.uint8)
    for (part, i, face), (x, y, w, h, mat) in pack().items():
        rng = np.random.default_rng(sum(map(ord, part.replace("_l", "_r") + face)) * 31 + i)
        tone = TONES[mat]
        flat = face in ("up", "down")
        grain = rng.normal(0, 1, (h, w))
        for v in range(h):
            for u in range(w):
                a = 255
                k = 2 if v <= h * .22 else 1
                if h > 2 and v == 0: k = 3
                elif h > 2 and v == h - 1: k = 0
                c = np.array(tone[k], float)
                back = h - 1 - v if flat else v             # 0 = frente, h-1 = tras
                if mat in ("juba", "rosto") and min(w, h) > 5:
                    c = np.array(tone[scales(u, back if flat else v)], float)
                elif mat == "pelo" and min(w, h) > 3:
                    # Pelo curto: fios para tras, mais claro no alto e no ventre.
                    c = np.array(tone[1], float) * (1 + .018 * grain[v, u])
                    along, over = (v, u) if flat else (u, v)
                    if grain[v, u] > 1.5 or (along % 6 < 2 and grain[over % h, (along // 6) % w] > 1.0): c = c * .6 + np.array(tone[0], float) * .4
                    if grain[v, u] < -1.6: c = c * .5 + np.array(tone[2], float) * .5
                    if not flat and v < 2: c = np.array(tone[2], float)
                    if not flat and v > h - 3: c = np.array(tone[0], float)
                elif mat == "asa" and flat:
                    # Tres fileiras de cobertura e a beirada em pontas.
                    row = back / h
                    q = (u % 7) - 3
                    if row < .30: c = np.array(TONES["juba"][scales(u, back)], float)
                    elif row < .58: c = np.array(tone[scales(u, back, 7, 7)], float)
                    else:
                        c = np.array(tone[2 if q == 0 else 1 if u % 7 else 0], float) * (1 - .18 * (row - .58))
                        if back > h - 1 - 4 * (abs(q) / 3.2) ** 2: a = 0
                elif mat == "pena" and flat:
                    row, mid = back / h, (w - 1) / 2
                    q = abs(u - mid) / (w / 2)
                    c = np.array(tone[3], float) if abs(u - mid) < .8 else np.array(tone[2], float) * (1 - row) + np.array(tone[0], float) * row
                    if (back + int(q * 4)) % 5 == 0 and abs(u - mid) > 1: c = c * .90
                    if row > .80 and abs(u - mid) >= .8: c = np.array((246, 190, 74), float) if row > .88 else c
                    if q > 1.08 - max(0, row - .72) * 3.2: a = 0
                elif mat in ("asa", "pena"):
                    a = 255 if max(w, h) > 0 and face == "north" else 0
                elif mat == "ponta":
                    c = np.array(tone[min(3, int(4 * (1 - v / h)))], float)
                elif mat == "olho":
                    c = np.array(tone[3 if (u < w / 2 and v < h / 2) else 1], float)
                    glow[y + v, x + u] = (255, 255, 255, 255)
                elif mat == "ouro" and (u + v) % 5 == 0:
                    c = np.array(tone[3], float)
                elif mat == "perna" and v % 3 == 0:
                    c = np.array(tone[0], float)
                if mat == "bico" and face in ("east", "west") and v == h - 1: c = np.array(tone[0], float)
                c = c * LIGHT[face] * (1 + rng.uniform(-.025, .025))
                im[y + v, x + u] = (*np.clip(c, 0, 255).astype(int), a)
                if a and mat in ("pena", "asa", "crista", "ponta", "ouro") and (flat or mat not in ("pena", "asa")):
                    g = 150 if mat == "pena" else 90
                    glow[y + v, x + u] = (g, g, g, 255)
    return im, glow


def model():
    spot = pack()
    return dict(size=SIDE, parts={part: dict(parent=parent, pivot=list(pivot), cubes=[dict(**{"from": list(a), "to": list(b), "uv": {f: list(spot[part, i, f][:4]) for f in FACES}}) for i, (a, b, _) in enumerate(cubes)])
                                  for part, (parent, pivot, cubes) in PARTS.items()})


# ---------------------------------------------------------------- a folha do yo-yo: 128 x 64
TOY = {  # aro escuro, aro, disco, disco claro, emblema, emblema claro
    "normal": ((34, 74, 120), (74, 150, 214), (190, 226, 246), (246, 253, 255), (226, 150, 38), (255, 222, 120)),
    "desperto": ((112, 62, 14), (226, 152, 36), (255, 224, 140), (255, 250, 224), (74, 150, 222), (212, 244, 255)),
}


def toy():
    """Duas tampas de 32 x 32 (normal em 0,0 e desperta em 32,0), o aro em 64,0 (64 x 8 cada), a linha em 64,16, o bastao em 64,24 e a lamina de vento em 64,40."""
    im = Image.new("RGBA", (128, 64))
    for n, (name, (dark, rim, disc, light, mark, shine)) in enumerate(TOY.items()):
        big = 8
        for y in range(32):
            for x in range(32):
                acc = np.zeros(4)
                for sy in range(4):
                    for sx in range(4):
                        px, py = x + (sx + .5) / 4 - 16, y + (sy + .5) / 4 - 16
                        r, w = math.hypot(px, py), math.atan2(py, px)
                        if r > 16: continue
                        lit = .5 - .5 * math.sin(w + .8)
                        if r > 14.2: c = np.array(dark) * (.8 + .5 * lit)
                        elif r > 11.6: c = np.array(rim) * (.78 + .5 * lit)
                        elif r > 10.8: c = np.array(dark)
                        else:
                            c = np.array(disc) * (1 - lit * .5) + np.array(light) * lit * .5
                            # Tres penas em espiral: o simbolo do estilo.
                            for k in range(3):
                                q = (w - k * math.tau / 3 - r * .16) % math.tau
                                wide = .95 * math.sin(min(1, max(0, (r - 2.6) / 7.6)) * math.pi) ** .6 if 2.6 < r < 10.2 else 0
                                if q < wide: c = np.array(shine if q < wide * .22 or abs(q - wide * .5) < .05 else mark)
                            if r < 2.8: c = np.array(dark if r > 2.1 else shine)
                        acc += np.array((*np.clip(c, 0, 255), 255))
                acc /= 16
                if acc[3] > 120: im.putpixel((x + 32 * n, y), (*[int(v * 255 / acc[3]) for v in acc[:3]], 255))
        for y in range(8):
            for x in range(64):
                c = np.array(rim if 1 < y < 6 else dark, float)
                if x % 8 == 0: c = np.array(dark, float)
                if x % 8 in (3, 4) and 2 < y < 5: c = np.array(shine, float)
                im.putpixel((64 + x, y + 8 * n), (*c.astype(int), 255))
    for y in range(8):
        for x in range(64):
            c = (250, 253, 255) if (x + y) % 4 < 2 else (206, 224, 238)
            im.putpixel((64 + x, 16 + y), (*c, 255))
    for y in range(16):                       # bastao: madeira clara com aneis de ouro nas pontas
        for x in range(64):
            k = x / 63
            c = np.array((236, 240, 250) if y % 8 < 3 else (190, 206, 226) if y % 8 < 6 else (126, 146, 178), float)
            if k < .12 or k > .88: c = np.array((255, 222, 120) if y % 8 < 3 else (230, 156, 44) if y % 8 < 6 else (150, 88, 20), float)
            if abs(k - .12) < .015 or abs(k - .88) < .015: c = np.array((80, 46, 12), float)
            if .44 < k < .56: c = np.array((110, 190, 240) if y % 8 < 3 else (60, 132, 200) if y % 8 < 6 else (30, 74, 130), float)
            im.putpixel((64 + x, 24 + y), (*c.astype(int), 255))
    for y in range(24):                       # lamina: uma pena curva
        for x in range(64):
            u, v = x / 63, y / 23
            edge = .5 - .46 * math.sin(math.pi * min(1, u * 1.02)) ** .7
            if edge < v < 1 - edge * .6:
                mid = abs(v - .55)
                c = (255, 255, 255) if mid < .05 else (220, 244, 255) if (x + int(mid * 20)) % 5 else (150, 206, 244)
                im.putpixel((64 + x, 40 + y), (*c, 235))
    return im


def moon():
    """A face da Lua de Linha, 128 x 128: as tres penas do yo-yo viram mares de prata, com crateras na borda."""
    size, out = 128, np.zeros((128, 128, 4))
    rng = np.random.default_rng(7)
    holes = [(rng.uniform(0, math.tau), rng.uniform(.28, .80), rng.uniform(.035, .095)) for _ in range(26)]
    for y in range(size):
        for x in range(size):
            px, py = (x + .5) / 64 - 1, (y + .5) / 64 - 1
            r, w = math.hypot(px, py), math.atan2(py, px)
            if r > 1: continue
            lit = .5 - .5 * math.sin(w + .8)
            if r > .93: c = np.array((170, 108, 24)) * (.85 + .5 * lit)
            elif r > .84: c = np.array((250, 196, 84)) * (.86 + .28 * lit)
            elif r > .81: c = np.array((120, 84, 40), float)
            else:
                c = np.array((214, 226, 246)) * (1 - lit) + np.array((255, 255, 250)) * lit
                for k in range(3):
                    q, d = (w - k * math.tau / 3 - r * 2.4) % math.tau, (r - .17) / .6
                    wide = .95 * math.sin(min(1, max(0, d)) * math.pi) ** .6 if 0 < d < 1 else 0
                    if q < wide: c = np.array((150, 186, 232) if abs(q - wide * .5) > .05 else (226, 242, 255), float) * (1 - .10 * ((int(r * 40) + int(q * 9)) % 3 == 0))
                for a, far, big in holes:
                    hx, hy = px - math.cos(a) * far, py - math.sin(a) * far
                    d = math.hypot(hx, hy) / big
                    if d < 1: c = c * (.80 if hx + hy < 0 else .94)
                    elif d < 1.28: c = c * .6 + np.array((255, 255, 255)) * .4
                if r < .18: c = np.array((170, 108, 24) if r > .14 else (255, 236, 160), float)
            out[y, x] = (*np.clip(c, 0, 255), 255)
    return Image.fromarray(out.astype(np.uint8))


if __name__ == "__main__":
    (ROOT / "textures/entity").mkdir(parents=True, exist_ok=True)
    (ROOT / "styles/yoyo_grifo.json").write_text(json.dumps(model(), separators=(",", ":")) + "\n")
    im, glow = paint()
    Image.fromarray(im).save(ROOT / "textures/entity/yoyo_grifo.png")
    Image.fromarray(glow).save(ROOT / "textures/entity/yoyo_grifo_brilho.png")
    toy().save(ROOT / "textures/entity/yoyo.png")
    moon().save(ROOT / "textures/entity/yoyo_lua.png")
    print("yo-yo, barras e grifo escritos")
