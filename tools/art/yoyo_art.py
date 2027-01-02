#!/usr/bin/env python3
"""Desenhos do estilo Yoyo: folha da HUD, 7 selos das skills, emblema e o item.

    python tools/art/yoyo_art.py

So usa Pillow e numpy. Um pixel aqui e um pixel no jogo.
"""
import json
import math
import sys
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, str(Path(__file__).resolve().parent))
import hud_art as hud

ROOT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/fightingarts"
rgb = hud.rgb

# ---------------------------------------------------------------- cores
# Do mais escuro para o mais claro: contorno, escuro, meio, claro, brilho. TOM = cor normal, REALCE = cor do despertar.
TOM = (0x112130, 0x35729d, 0x8ed2f3, 0xc8f0fd, 0xf6feff)
REALCE = (0x21140b, 0x744010, 0xde9526, 0xf9c857, 0xfff5d0)
METAL = (0x4a3410, 0xa87c34, 0xf0cf86)
# De qual estilo vem o formato do aro (santoryu, enxada, materia, kungfu, highwood ou esgrima). As cores sao sempre as suas.
FORMATO = "esgrima"

# ---------------------------------------------------------------- o item, 16 x 16
CORES = {"o": 0x16203a, "d": 0x2c5f9c, "b": 0x4a9be6, "B": 0x86c6f8, "w": 0xd8f1fd, "W": 0xf8feff, "g": 0xe89c2a, "G": 0xffce62, "s": 0xf4f8ff, "S": 0xaebfd6}


def item():
    """Disco de 11 por 11 com volume (luz de cima e da esquerda), tres penas pintadas a mao e a linha que sobe ate o aro do dedo."""
    im = Image.new("RGBA", (16, 16))
    px = lambda x, y, c: im.putpixel((x, y), (*rgb(CORES[c]), 255))
    cx, cy = 5.5, 9.5
    for y in range(16):
        for x in range(16):
            r, luz = math.hypot(x - cx, y - cy), (x - cx) + (y - cy)
            if r < 6.1: px(x, y, "o")
            if r < 5.15: px(x, y, "B" if luz < -3 else "d" if luz > 4 else "b")
            if r < 3.7: px(x, y, "W" if luz < -2.4 else "w")
    for x, y, c in ((5, 9, "g"), (6, 9, "G"), (5, 10, "g"), (6, 10, "g"), (7, 8, "G"), (8, 7, "G"), (8, 8, "g"), (4, 9, "G"), (3, 8, "G"), (3, 7, "g"), (6, 11, "G"), (6, 12, "G"), (5, 13, "g"), (5, 12, "g")): px(x, y, c)
    for x, y in ((9, 6), (10, 5), (11, 4)): px(x, y, "s")
    for x, y in ((8, 5), (9, 5), (9, 4), (10, 4), (10, 6), (11, 5), (10, 3)): 
        if im.getpixel((x, y))[3] == 0: px(x, y, "o")
    for y, linha in enumerate((".ooo.", "osSSo", "os.So", "oSSSo", ".ooo.")):
        for x, c in enumerate(linha):
            if c != ".": px(x + 11, y, c)
    px(11, 4, "s")
    im.save(ROOT / "textures/item/yoyo_arma.png")
    (ROOT / "models/item/yoyo_arma.json").write_text(json.dumps({"parent": "minecraft:item/generated", "textures": {"layer0": "fightingarts:item/yoyo_arma"}}, indent=2) + "\n", encoding="utf-8")


# ---------------------------------------------------------------- selos: 8 quadros de 32 x 32. Os numeros abaixo vao de 0 a 32.
K = 8
CLARO, MEIO, BRILHO, VIVO, ESCURO = rgb(TOM[3]), rgb(TOM[2]), rgb(TOM[4]), rgb(REALCE[3]), rgb(TOM[0])


def m(*p):
    return [v * K for v in p]


def risco(d, a, b, largura, cor):
    d.line(m(*a, *b), fill=(*cor, 255), width=int(largura * K))


def lamina(d, a, b, largura=3):
    """Uma lamina de a ate a ponta b, metade clara e metade na cor."""
    n = math.hypot(b[0] - a[0], b[1] - a[1])
    ux, uy = (b[0] - a[0]) / n, (b[1] - a[1]) / n
    px, py = -uy * largura / 2, ux * largura / 2
    for s, cor in ((1, BRILHO), (-1, CLARO)):
        d.polygon(m(a[0] + px * s, a[1] + py * s, b[0] - ux * 3 + px * s, b[1] - uy * 3 + py * s, *b, b[0] - ux * 3, b[1] - uy * 3, *a), fill=(*cor, 255))


def pena(d, x, y, r, graus, cor, fundo=None):
    """Uma pena curva que sai do centro e gira: as tres juntas sao o emblema do estilo."""
    pts, volta = [], []
    for i in range(13):
        t = i / 12
        w = math.radians(graus) + t * 1.25
        raio, gordo = r * (.22 + .78 * t), r * .30 * math.sin(math.pi * min(1, t * .92 + .08)) ** .7
        cx, cy = x + raio * math.cos(w), y + raio * math.sin(w)
        pts.append((cx + gordo * math.cos(w), cy + gordo * math.sin(w)))
        volta.append((cx - gordo * .7 * math.cos(w), cy - gordo * .7 * math.sin(w)))
    d.polygon(m(*[v for q in pts + volta[::-1] for v in q]), fill=(*cor, 255))


def disco(d, x, y, r, aro=None, meio=None, penas=None, giro=0):
    d.ellipse(m(x - r, y - r, x + r, y + r), fill=(*(aro or MEIO), 255))
    d.ellipse(m(x - r * .68, y - r * .68, x + r * .68, y + r * .68), fill=(*(meio or BRILHO), 255))
    if penas:
        for i in range(3): pena(d, x, y, r * .66, giro + i * 120, penas)


def fio(d, pontos, largura=1.5, cor=None):
    d.line(m(*[v for p in pontos for v in p]), fill=(*(cor or BRILHO), 255), width=int(largura * K), joint="curve")


def arco(x, y, rx, ry, a, b, n=24):
    return [(x + rx * math.cos(math.radians(a + (b - a) * i / n)), y + ry * math.sin(math.radians(a + (b - a) * i / n))) for i in range(n + 1)]


def selo1(d):    # a helice: tres pas de vento em volta do yo-yo
    for i in range(3):
        d.polygon(m(*[v for q in arco(16, 16, 14.5, 14.5, i * 120 - 90, i * 120 - 12) + arco(16, 16, 8.5, 8.5, i * 120 - 12, i * 120 - 66) for v in q]), fill=(*CLARO, 255))
    disco(d, 16, 16, 6.5, VIVO, BRILHO)


def selo2(d):    # o passeio: rola no chao, sobe de repente
    risco(d, (2, 28.5), (22, 28.5), 2.2, MEIO)
    for y, x in ((18, 2), (23, 4)):
        risco(d, (x, y), (x + 5, y), 2, CLARO)
    disco(d, 16, 20.5, 7, CLARO, VIVO)
    d.polygon(m(26, 3, 31.5, 11, 20.5, 11), fill=(*BRILHO, 255))
    d.rectangle(m(24.3, 10, 27.7, 23), fill=(*BRILHO, 255))


def selo3(d):    # o laco: voltas de linha em volta do alvo
    d.ellipse(m(12.5, 2, 21.5, 11), fill=(*MEIO, 255))
    d.polygon(m(9, 30, 11, 12, 23, 12, 25, 30), fill=(*MEIO, 255))
    for y in (15.5, 20.5, 25.5):
        fio(d, arco(17, y, 10.5, 2.6, 200, -20), 2.4, BRILHO)
    fio(d, [(7, 16), (1, 7)], 2.2, BRILHO)
    disco(d, 26, 14, 4.6, VIVO, BRILHO)


def selo4(d):    # a barra e o balanco
    d.rectangle(m(3, 3, 29, 7.5), fill=(*VIVO, 255))
    for x in (3, 26):
        d.rectangle(m(x, 1.5, x + 3, 9), fill=(*BRILHO, 255))
    fio(d, [(16, 7), (24, 22)], 1.8, BRILHO)
    fio(d, arco(16, 7, 18, 18, 140, 75), 2.2, MEIO)
    d.ellipse(m(20, 19, 28.5, 27.5), fill=(*CLARO, 255))


def selo5(d):    # a lua de linha, que cai
    for x in (6, 16, 26):
        risco(d, (x, 1.5), (x, 8 if x != 16 else 4), 2.2, MEIO)
    d.ellipse(m(4, 6, 28, 30), fill=(*CLARO, 255))
    d.ellipse(m(6, 7, 22, 23), fill=(*BRILHO, 255))
    for a, b in ((28, 60), (70, 112), (118, 150)):
        fio(d, arco(16, 18, 9.5, 9.5, a, b), 1.7, MEIO)
    for i in range(3): pena(d, 16, 18, 7, i * 120 - 30, VIVO)


def selo6(d):    # o olho do furacao
    for i, (y, r) in enumerate(((5, 13), (11, 10.5), (17, 8), (22.5, 5.5), (27.5, 3.2))):
        x = 16 + (0, 1.2, -.6, 1, 2)[i]
        d.ellipse(m(x - r, y - r * .26 - .6, x + r, y + r * .26 + .6), fill=(*(CLARO if i % 2 else BRILHO), 255))
        d.ellipse(m(x - r * .62, y - r * .12 - .4, x + r * .62, y + r * .12), fill=(*MEIO, 255))
    fio(d, arco(16, 12, 15, 5, 20, 120), 2.2, VIVO)


def selo7(d):    # a cabeca do grifo
    d.polygon(m(2, 30, 3, 15, 8, 7, 7, 1.5, 12.5, 5.5, 17, 4, 23, 7, 25, 12, 19, 20, 20, 30), fill=(*BRILHO, 255))
    d.polygon(m(2, 30, 3, 15, 8, 9, 9, 18, 12, 30), fill=(*CLARO, 255))
    d.polygon(m(20, 9.5, 27, 10.5, 30.5, 15, 29.5, 23, 26, 18.5, 18.5, 19.5), fill=(*VIVO, 255))
    d.polygon(m(14, 9.5, 21, 11.5, 19, 15, 15, 14), fill=(*ESCURO, 255))


def emblema(d):  # aparece no canto da HUD e no titulo
    d.ellipse(m(2, 2, 30, 30), fill=(*MEIO, 255))
    d.ellipse(m(5.5, 5.5, 26.5, 26.5), fill=(*ESCURO, 255))
    for i in range(3): pena(d, 16, 16, 10, i * 120 - 60, VIVO)
    d.ellipse(m(13.6, 13.6, 18.4, 18.4), fill=(*BRILHO, 255))


def ferramentas():
    """As duas coisas que o R troca: o yo-yo e a barra, 16 x 16 cada."""
    folha = Image.new("RGBA", (32, 16))
    for i in range(2):
        g = Image.new("RGBA", (16 * K, 16 * K)); d = ImageDraw.Draw(g)
        if i == 0:
            disco(d, 7, 9, 5.6, MEIO, BRILHO)
            for k in range(3): pena(d, 7, 9, 3.9, k * 120 - 30, VIVO)
            fio(d, [(11.5, 6), (14, 2)], 1.3, CLARO)
        else:
            d.line(m(3, 13, 13, 3), fill=(*VIVO, 255), width=int(3 * K))
            for x, y in ((3.2, 12.8), (12.8, 3.2)):
                d.ellipse(m(x - 2.3, y - 2.3, x + 2.3, y + 2.3), fill=(*BRILHO, 255))
        a = np.array(g.resize((16, 16), Image.BOX)); a[..., 3] = np.where(a[..., 3] > 110, 255, 0)
        cheio = a[..., 3] > 0; borda = np.zeros_like(cheio)
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)): borda |= np.pad(cheio, 1)[1 - dy:17 - dy, 1 - dx:17 - dx]
        a[borda & ~cheio] = (*ESCURO, 255)
        folha.paste(Image.fromarray(a), (i * 16, 0))
    folha.save(ROOT / "textures/gui/yoyo_tools.png")


def selos():
    folha = Image.new("RGBA", (128, 64))
    for i, desenho in enumerate((selo1, selo2, selo3, selo4, selo5, selo6, selo7, emblema)):
        grande = Image.new("RGBA", (32 * K, 32 * K))
        desenho(ImageDraw.Draw(grande))
        a = np.array(grande.resize((32, 32), Image.BOX))
        a[..., 3] = np.where(a[..., 3] > 110, 255, 0)
        cheio = a[..., 3] > 0
        borda = np.zeros_like(cheio)
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            borda |= np.pad(cheio, 1)[1 - dy:33 - dy, 1 - dx:33 - dx]
        a[borda & ~cheio] = (*ESCURO, 255)
        folha.paste(Image.fromarray(a), (i % 4 * 32, i // 4 * 32))
    folha.save(ROOT / "textures/gui/yoyo_seals.png")
    return folha.crop((96, 32, 128, 64))


def contorno(a):
    cheio = a[..., 3] > 0; borda = np.zeros_like(cheio); h, w = cheio.shape
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)): borda |= np.pad(cheio, 1)[1 - dy:h + 1 - dy, 1 - dx:w + 1 - dx]
    a[borda & ~cheio] = (*ESCURO, 255)
    return a


def lado_da_barra():
    """48 x 20: a linha sai enrolada, da uma volta no ar e termina no yo-yo que gira, com duas penas soltas."""
    g = Image.new("RGBA", (48 * K, 20 * K)); d = ImageDraw.Draw(g)
    fio(d, [(1 + i * 1.5, 11 + 2.6 * math.sin(i * .62)) for i in range(11)] + arco(20, 8, 4.2, 4.2, 70, -290) + [(26, 12), (32, 10)], 1.3, BRILHO)
    disco(d, 38, 10, 7.4, MEIO, BRILHO)
    for k in range(3): pena(d, 38, 10, 5.2, k * 120 - 30, VIVO)
    for x, y, a in ((9, 4, 200), (27, 16.5, 20)): pena(d, x, y, 5.5, a, CLARO)
    a = np.array(g.resize((48, 20), Image.BOX)); a[..., 3] = np.where(a[..., 3] > 105, 255, 0)
    return contorno(a)


def com_pena(im, n, off):
    """Tres pontas de pena no alto do aro, do lado de fora. O aro pequeno fica liso."""
    if off < 5: return im
    g = Image.new("RGBA", (im.shape[1] * K, im.shape[0] * K)); d = ImageDraw.Draw(g)
    c, r = im.shape[0] / 2, n / 2
    for graus, l in ((-62, 4.5), (-45, 6), (-28, 4.5)):
        w = math.radians(graus); x, y = c + (r - .5) * math.cos(w), c + (r - .5) * math.sin(w)
        px, py = -math.sin(w) * 1.5, math.cos(w) * 1.5
        d.polygon(m(x - px, y - py, x + l * .5 * math.cos(w) - px, y + l * .5 * math.sin(w) - py, x + l * math.cos(w + .25), y + l * math.sin(w + .25), x + px, y + py), fill=(*(VIVO if graus == -45 else CLARO), 255))
    a = np.array(g.resize((im.shape[1], im.shape[0]), Image.BOX)); a[..., 3] = np.where(a[..., 3] > 105, 255, 0)
    a = contorno(a)
    fora = im[..., 3] == 0
    im = im.copy(); im[fora] = a[fora]
    return im


def folha_hud(crista):
    """A folha de 128 x 160 que CombatHud corta em pedacos. Os lugares de cada pedaco sao os mesmos em todos os estilos."""
    hud.STYLES[FORMATO] = dict(tone=TOM, accent=REALCE, extra=METAL)
    pequeno = np.array(crista)
    ys, xs = np.where(pequeno[..., 3] > 150)
    crista = crista.crop((xs.min(), ys.min(), xs.max() + 1, ys.max() + 1))
    lado = max(crista.size)
    quadrado = Image.new("RGBA", (lado, lado))
    quadrado.paste(crista, ((lado - crista.width) // 2, (lado - crista.height) // 2))
    pequeno = np.array(quadrado.resize((20, 20), Image.BOX))
    pequeno[..., 3] = np.where(pequeno[..., 3] > 150, 255, 0)
    hud.emblem = lambda estilo: pequeno
    hud.flank = lambda estilo: lado_da_barra()
    aro = hud.ring
    hud.ring = lambda estilo, n, off: com_pena(aro(estilo, n, off), n, off)
    Image.fromarray(hud.style_sheet(FORMATO)).save(ROOT / "textures/gui/hud/yoyo.png")


if __name__ == "__main__":
    item()
    ferramentas()
    folha_hud(selos())
    print("arte escrita")
