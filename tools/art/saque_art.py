#!/usr/bin/env python3
"""Desenhos do estilo Saque: folha da HUD, 7 selos das skills, emblema e o item.

    python tools/art/saque_art.py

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
TOM = (0x14040a, 0x5c0711, 0xd3142c, 0xff4a45, 0xffdcd2)
REALCE = (0x050103, 0x230812, 0x8c0716, 0xee1230, 0xffb0a4)
METAL = (0x4a3410, 0xa87c34, 0xf0cf86)
# De qual estilo vem o formato do aro (santoryu, enxada, materia, kungfu, highwood ou esgrima). As cores sao sempre as suas.
FORMATO = "esgrima"

# ---------------------------------------------------------------- o item, 32 x 32: uma katana curva, desenhada por fora para dentro
def item():
    n = 32
    im = np.zeros((n, n, 4), np.uint8)
    y, x = np.mgrid[0:n, 0:n] + .5
    # u corre do pomo para a ponta, v atravessa a lamina. O fio fica do lado de fora da curva, em cima e a esquerda.
    u = ((x - 2.2) + (29.8 - y)) / math.sqrt(2)
    v = ((x - 2.2) - (29.8 - y)) / math.sqrt(2)
    fim = 38.6
    k = np.clip((u - 11.2) / (fim - 11.2), 0, 1)
    v = v + 2.5 * 4 * k * (1 - k) * .55 - 1.0 * k ** 2

    def tinta(m, c):
        im[m] = (*rgb(c), 255)

    lamina = (u > 11) & (u < fim - np.clip(-v + .9, 0, 2) * 1.0) & (np.abs(v) < 1.75 - .5 * k)
    miolo = (u > 11) & (u < fim - 1.2 - np.clip(-v + .4, 0, 2)) & (np.abs(v) < .92 - .22 * k)
    tinta(lamina, 0x14060a)
    tinta(miolo, 0xb9c3d2)
    tinta(miolo & (v < -.02 + .26 * np.sin(u * 1.25)), 0xffffff)
    tinta(miolo & (v > .42), 0x4a4552)
    cabo = (u > -.4) & (u < 10) & (np.abs(v) < 1.75)
    tinta(cabo, 0x120508)
    tranca = np.abs(((u / 2.35) % 1) - .5) * 2.35
    tinta((u > .6) & (u < 9.4) & (np.abs(v) < 1.1), 0x2b1015)
    tinta((u > .6) & (u < 9.4) & (np.abs(v) + tranca < 1.02), 0xf0162f)
    tinta((u > -1.2) & (u < .7) & (np.abs(v) < 1.5), 0x8a6424)
    tinta((u > -.8) & (u < .3) & (np.abs(v) < .8), 0xf0cf86)
    guarda = (np.abs(u - 10.4) < 1.0) & (np.abs(v) < 3.5)
    tinta(guarda, 0x3d2509)
    tinta((np.abs(u - 10.4) < .55) & (np.abs(v) < 2.9), 0xe0a83e)
    tinta((np.abs(u - 10.4) < .55) & (np.abs(v - 1.9) < .55), 0xffe9ad)
    Image.fromarray(im).save(ROOT / "textures/item/iai_katana.png")
    (ROOT / "models/item/iai_katana.json").write_text(json.dumps({"parent": "minecraft:item/handheld", "textures": {"layer0": "fightingarts:item/iai_katana"}}, indent=2) + "\n", encoding="utf-8")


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


def lente(d, a, b, largura, cor):
    """Um rasgo: fino nas pontas e gordo no meio."""
    n = math.hypot(b[0] - a[0], b[1] - a[1])
    px, py = -(b[1] - a[1]) / n * largura / 2, (b[0] - a[0]) / n * largura / 2
    cima, baixo = [], []
    for i in range(17):
        k = i / 16
        w = math.sin(math.pi * k) ** .8
        x, y = a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k
        cima.append((x + px * w, y + py * w))
        baixo.append((x - px * w, y - py * w))
    d.polygon(m(*[c for q in cima + baixo[::-1] for c in q]), fill=(*cor, 255))


def seta(d, x, y, para, cor):
    d.polygon(m(x, y - 4.5, x, y + 4.5, x + 6 * para, y), fill=(*cor, 255))


def selo1(d):    # dash para a frente com corte
    for y, x in ((9, 8), (16, 4), (23, 8)):
        risco(d, (x, y), (18, y), 2.2, MEIO)
    lente(d, (14, 29), (29, 3), 7, CLARO)
    lente(d, (15.5, 26.5), (27.5, 5.5), 2.6, BRILHO)


def selo2(d):    # recuo com dois cortes
    lente(d, (2, 25), (13, 5), 6, CLARO)
    lente(d, (19, 27), (30, 7), 6, CLARO)
    seta(d, 20, 16, -1, BRILHO)
    risco(d, (19, 16), (25, 16), 3, BRILHO)


def selo3(d):    # pisao
    risco(d, (16, 2), (16, 13), 4.4, BRILHO)
    d.polygon(m(8, 11, 24, 11, 16, 21), fill=(*BRILHO, 255))
    d.arc(m(2, 18, 30, 32), 180, 360, fill=(*CLARO, 255), width=int(2.8 * K))
    risco(d, (3, 27), (29, 27), 2.6, MEIO)


def selo4(d):    # viagem por varios pontos
    p = [(3, 24), (10, 9), (16, 22), (22, 7), (29, 14)]
    for a, b in zip(p, p[1:]):
        risco(d, a, b, 2, MEIO)
    for i, (x, y) in enumerate(p):
        r = 2.2 + i * .45
        d.ellipse(m(x - r, y - r, x + r, y + r), fill=(*(BRILHO if i == 4 else CLARO), 255))


def selo5(d):    # zigue-zague
    p = [(4, 28), (22, 23), (7, 15), (26, 11), (16, 3)]
    for a, b in zip(p, p[1:]):
        lente(d, a, b, 6.4, CLARO)
    for a, b in zip(p, p[1:]):
        lente(d, a, b, 2.2, BRILHO)


def selo6(d):    # dentes
    for x, alto, torto in ((6, 13, 3), (12.5, 21, 2), (19.5, 21, -2), (26, 13, -3)):
        d.polygon(m(x - 3.4, 26, x + 3.4, 26, x + torto, 26 - alto), fill=(*(BRILHO if 10 < x < 22 else CLARO), 255))
    risco(d, (2, 27.5), (30, 27.5), 3.2, MEIO)


def selo7(d):    # o circulo e o corte
    d.ellipse(m(3, 3, 29, 29), outline=(*MEIO, 255), width=int(2.6 * K))
    lente(d, (1, 24), (31, 8), 6.6, CLARO)
    lente(d, (3, 23), (29, 9), 2.4, BRILHO)


def emblema(d):  # canto da HUD e titulo: um olho que tambem e um corte
    d.ellipse(m(4, 4, 28, 28), outline=(*MEIO, 255), width=int(2.4 * K))
    lente(d, (2, 16), (30, 16), 13, CLARO)
    d.ellipse(m(12, 11, 20, 21), fill=(*ESCURO, 255))
    lente(d, (16, 8), (16, 24), 3.4, BRILHO)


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
    folha.save(ROOT / "textures/gui/saque_seals.png")
    return folha.crop((96, 32, 128, 64))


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
    Image.fromarray(hud.style_sheet(FORMATO)).save(ROOT / "textures/gui/hud/saque.png")


if __name__ == "__main__":
    item()
    folha_hud(selos())
    print("arte escrita")
