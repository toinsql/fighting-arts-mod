#!/usr/bin/env python3
"""As duas pistolas em caixas, como um modelo do Blockbench, e a pintura de cada face.

    python tools/art/pistolas_gun.py

Medidas em unidades (16 = um bloco). A origem e o meio da mao que segura, o cano aponta para -z e y e para cima.
Cada parte tem um eixo (pivot) e o jogo mexe nela sozinha: a mandibula abre no tiro, o ferrolho volta, o pente cai.
Escreve styles/pistolas_gun.json e as texturas textures/entity/pistolas_*.png. Dois pixels por unidade.
"""
import json
import math
from pathlib import Path
import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/fightingarts"
SIDE, PX = 128, 2
TILT = -14          # o cabo cai para tras

# nome: (pivot, [(de, ate, material, graus em x em volta do pivot do cabo)])
GRIP = (0, 1, 0)
PARTS = {
    "frame": ((0, 0, 0), [
        ((-.95, -3.9, -.9), (.95, 1.4, 1.5), "escama", TILT), ((-1.15, -4.6, -1.05), (1.15, -3.8, 1.65), "latao", TILT),
        ((-.8, 1.1, -5.6), (.8, 2.35, 2.3), "corpo", 0), ((-.55, 1.5, 2.3), (.55, 2.3, 3.3), "corpo", 0),
        ((-.35, -1.0, -3.5), (.35, 1.1, -3.0), "latao", 0), ((-.35, -1.4, -3.5), (.35, -.9, -.8), "latao", 0), ((-.22, -.4, -2.2), (.22, 1.1, -1.7), "latao", 0),
        ((-.62, 1.8, -10.2), (.62, 3.0, -5.2), "cano", 0)]),
    "slide": ((0, 3, 0), [
        ((-1.1, 2.3, -5.6), (1.1, 4.3, 2.5), "ferrolho", 0), ((-.35, 4.3, -5.3), (.35, 4.8, 1.0), "latao", 0), ((-.8, 4.3, 1.1), (.8, 5.0, 1.9), "corpo", 0),
        ((-1.45, 2.7, -8.7), (1.45, 4.7, -5.3), "cabeca", 0), ((-1.05, 2.95, -9.7), (1.05, 4.25, -8.7), "focinho", 0),
        ((.75, 4.35, -7.9), (1.7, 5.05, -5.7), "corpo", 0), ((-1.7, 4.35, -7.9), (-.75, 5.05, -5.7), "corpo", 0),
        ((.5, 1.5, -9.45), (.92, 2.95, -9.05), "presa", 0), ((-.92, 1.5, -9.45), (-.5, 2.95, -9.05), "presa", 0)]),
    "eyes": ((0, 3, 0), [((1.3, 3.65, -7.5), (1.62, 4.35, -6.4), "olho", 0), ((-1.62, 3.65, -7.5), (-1.3, 4.35, -6.4), "olho", 0)]),
    "jaw": ((0, 1.7, -5.0), [((-1.25, .95, -9.2), (1.25, 1.75, -5.0), "queixo", 0), ((.75, 1.75, -9.0), (1.1, 2.3, -8.65), "presa", 0), ((-1.1, 1.75, -9.0), (-.75, 2.3, -8.65), "presa", 0)]),
    "hammer": ((0, 2.6, 2.6), [((-.3, 2.5, 2.4), (.3, 4.5, 3.1), "latao", 0)]),
    "mag": ((0, 1, 0), [((-.72, -5.3, -.65), (.72, .6, 1.2), "pente", TILT)]),
    # A mini uzi cresce em volta da pistola.
    "uzi": ((0, 3, 0), [
        ((-1.55, 2.05, -5.1), (1.55, 5.05, 3.8), "caixa", 0), ((-.5, 5.05, -4.5), (.5, 5.6, 3.1), "latao", 0), ((-1.0, 1.35, -15.8), (1.0, 3.45, -9.9), "silenciador", 0),
        ((-.85, -9.8, -.85), (.85, -4.4, 1.4), "pente", TILT), ((-.6, -1.8, -7.8), (.6, 1.2, -6.5), "escama", 0),
        ((-.45, 2.7, 3.8), (.45, 3.5, 7.2), "corpo", 0), ((-.65, .9, 7.0), (.65, 4.2, 7.9), "latao", 0)]),
    "holster": ((0, 0, 0), [((-1.55, .5, -10.4), (1.55, 4.95, -.9), "couro", 0), ((-1.8, 1.3, -4.4), (1.8, 5.2, -3.3), "fivela", 0), ((-1.7, .3, -10.9), (1.7, 5.1, -9.9), "latao", 0)]),
}
FACES = {"north": (0, 1, 2, -1), "south": (0, 1, 2, 1), "west": (2, 1, 0, -1), "east": (2, 1, 0, 1), "down": (0, 2, 1, -1), "up": (0, 2, 1, 1)}   # eixo u, eixo v, eixo da normal, lado
LIGHT = {"up": 1.08, "north": .92, "south": .84, "east": .95, "west": .95, "down": .66}
TONES = {       # escuro, meio, claro, brilho
    "preta": dict(corpo=((18, 18, 26), (36, 36, 48), (62, 62, 80), (122, 124, 150)), escama=((16, 20, 20), (34, 44, 40), (60, 78, 66), (110, 132, 110))),
    "marfim": dict(corpo=((120, 104, 82), (196, 180, 150), (232, 220, 194), (255, 250, 236)), escama=((70, 48, 34), (116, 82, 56), (160, 120, 84), (204, 168, 124))),
}
LATAO = ((92, 56, 16), (176, 120, 40), (232, 180, 78), (255, 236, 168))
AZUL = ((26, 28, 36), (54, 58, 70), (92, 98, 114), (170, 178, 196))


def pack():
    """Um lugar na folha para cada face, das mais altas para as mais baixas."""
    todo = []
    for part, (_, cubes) in PARTS.items():
        for i, (a, b, mat, _) in enumerate(cubes):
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


def paint(color):
    """u cresce com o eixo, v desce: a linha 0 e o alto da face."""
    im = np.zeros((SIDE, SIDE, 4), np.uint8)
    glow = np.zeros((SIDE, SIDE, 4), np.uint8)
    for (part, i, face), (x, y, w, h, mat) in pack().items():
        rng = np.random.default_rng(sum(map(ord, part + face)) * 31 + i)
        tone = {"latao": LATAO, "fivela": LATAO, "cano": AZUL, "pente": AZUL, "silenciador": AZUL, "couro": ((38, 22, 14), (72, 42, 26), (108, 66, 40), (150, 100, 62)),
                "presa": ((170, 158, 130), (226, 218, 196), (250, 246, 232), (255, 255, 255)), "olho": ((90, 60, 10), (240, 176, 40), (255, 226, 110), (255, 255, 220))}.get(mat) or TONES[color].get(mat) or TONES[color]["corpo"]
        side = face in ("east", "west")
        for v in range(h):
            for u in range(w):
                k = 2 if v <= h * .25 else 1
                if h > 1 and v == 0:
                    k = 3 if face != "down" else 2
                elif h > 2 and v == h - 1:
                    k = 0
                if w > 3 and u in (0, w - 1) and k == 1:
                    k = 2 if u == 0 else 1
                c = np.array(tone[k], float)
                mark = None
                if mat == "escama" and min(w, h) > 2:
                    q = (u + (v // 2 % 2) * 2) % 4
                    c = np.array(tone[(1, 2, 1, 0)[q] if v % 2 else (2, 3, 1, 1)[q]], float)
                if mat in ("ferrolho", "caixa") and side and h > 3:
                    along = u if face == "west" else w - 1 - u       # 0 = cano
                    if along > w - 6 and along % 2 == 0 and 0 < v < h - 1:
                        c = np.array(tone[0], float)
                    wave = h / 2 - .5 + math.sin(along * .9) * (h * .28)
                    if along < w - 7 and abs(v - wave) < .75:
                        mark = LATAO[2 if math.sin(along * .9) > 0 else 1]
                if mat in ("cabeca", "queixo", "focinho") and side and v == h - 1:
                    c = np.array(tone[0], float)
                if mat == "cabeca" and face == "up" and h > 3 and (u + v) % 4 == 0:
                    mark = LATAO[1]
                if mat == "focinho" and face == "north" and v == h // 2 and u in (1, w - 2):
                    c = np.zeros(3)
                if mat in ("cano", "silenciador") and face == "north":
                    edge = u in (0, w - 1) or v in (0, h - 1)
                    c = np.array(tone[2] if edge else (6, 5, 8), float)
                if mat == "silenciador" and face != "north" and (u if face in ("west", "down", "up") and w > h else v) % 3 == 1:
                    c = np.array(tone[0], float)
                if mat == "couro" and (u in (0, w - 1) or v in (0, h - 1)) and (u + v) % 2 == 0 and min(w, h) > 3:
                    mark = (196, 150, 96)
                if mat == "fivela" and side and 1 < v < h - 2:
                    c = np.array((60, 36, 22), float)
                if mat == "olho" and side:
                    along = u if face == "west" else w - 1 - u
                    if along == w // 2:
                        mark = (20, 10, 6)
                if mark is not None:
                    c = np.array(mark, float)
                c = c * LIGHT[face] * (1 + rng.uniform(-.05, .05))
                im[y + v, x + u] = (*np.clip(c, 0, 255).astype(int), 255)
                if mat == "olho" and mark is None:
                    glow[y + v, x + u] = (255, 255, 255, 255)
                if mat in ("ferrolho", "caixa") and mark is not None:
                    glow[y + v, x + u] = (150, 150, 150, 255)
    return im, glow


def model():
    spot = pack()
    out = {}
    for part, (pivot, cubes) in PARTS.items():
        out[part] = dict(pivot=list(pivot), cubes=[dict(**{"from": list(a), "to": list(b), "tilt": tilt, "uv": {f: list(spot[part, i, f][:4]) for f in FACES}}) for i, (a, b, _, tilt) in enumerate(cubes)])
    return dict(size=SIDE, grip=list(GRIP), parts=out)


if __name__ == "__main__":
    (ROOT / "textures/entity").mkdir(parents=True, exist_ok=True)
    (ROOT / "styles/pistolas_gun.json").write_text(json.dumps(model(), separators=(",", ":")) + "\n")
    for color in TONES:
        im, glow = paint(color)
        Image.fromarray(im).save(ROOT / f"textures/entity/pistolas_{color}.png")
    Image.fromarray(glow).save(ROOT / "textures/entity/pistolas_brilho.png")
    print("pistolas escritas")
