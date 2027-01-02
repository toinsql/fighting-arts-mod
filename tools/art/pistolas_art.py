#!/usr/bin/env python3
"""Desenhos do estilo Pistolas: folha da HUD, 7 selos das skills, emblema e o item.

    python tools/art/pistolas_art.py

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
TOM = (0x21140b, 0x744010, 0xde9526, 0xf9c857, 0xfff5d0)
REALCE = (0x0f1a0c, 0x2e5713, 0x7bc435, 0xb9ef68, 0xf3ffd6)
METAL = (0x4a3410, 0xa87c34, 0xf0cf86)
# De qual estilo vem o formato do aro (santoryu, enxada, materia, kungfu, highwood ou esgrima). As cores sao sempre as suas.
FORMATO = "esgrima"

# ---------------------------------------------------------------- o item, 16 x 16: a marfim em cima e a preta embaixo, as duas de perfil. Uma letra por pixel, ponto = vazio.
CORES = {"o": 0x14131f, "I": 0xfffaec, "i": 0xe8dcc2, "j": 0xc4b496, "k": 0x2c2c3a, "K": 0x4a4a5e, "l": 0x7c7e98, "g": 0xf0cf86, "G": 0xa87c34, "p": 0x8a6240, "P": 0x5a3c26,
         "s": 0x4e6254, "S": 0x2c3a34, "y": 0xffd23c, "r": REALCE[3], "b": 0x5a5f72}
ARMA = """
................
..ooooooooo.....
.oIIIIIIIIIo....
.ogggggiiyioooo.
.oiiiiijjjjobbo.
..oppogo.ooooo..
..oPpoo.........
.oPpo.oooooooo..
.oGgoolllllllloo
..oo.ogggggkkyko
.....okkkkkKKKko
......osSogooooo
......oSsoo.....
.....oSso.......
.....oGgo.......
......oo........
"""


def item():
    im = Image.new("RGBA", (16, 16))
    linhas = ARMA.strip("\n").split("\n")
    assert len(linhas) == 16 and all(len(l) == 16 for l in linhas), "ARMA precisa ter 16 linhas de 16 letras"
    for y, linha in enumerate(linhas):
        for x, c in enumerate(linha):
            if c != ".":
                im.putpixel((x, y), (*rgb(CORES[c]), 255))
    im.save(ROOT / "textures/item/pistolas_arma.png")
    (ROOT / "models/item/pistolas_arma.json").write_text(json.dumps({"parent": "minecraft:item/generated", "textures": {"layer0": "fightingarts:item/pistolas_arma"}}, indent=2) + "\n", encoding="utf-8")


# ---------------------------------------------------------------- selos: 8 quadros de 32 x 32. Os numeros abaixo vao de 0 a 32.
K = 8
CLARO, MEIO, BRILHO, VIVO, ESCURO = rgb(TOM[3]), rgb(TOM[2]), rgb(TOM[4]), rgb(REALCE[3]), rgb(TOM[0])


def m(*p):
    return [v * K for v in p]


def risco(d, a, b, largura, cor):
    d.line(m(*a, *b), fill=(*cor, 255), width=int(largura * K))


def bala(d, x, y, graus, tam=1.0, cor=None):
    """Uma bala que aponta para esse lado: ponta de latao claro, corpo dourado, fundo escuro."""
    c, n = math.cos(math.radians(graus)), math.sin(math.radians(graus))
    def q(*ps):
        return [v * K for a, b in ps for v in (x + (a * c - b * n) * tam, y + (a * n + b * c) * tam)]
    d.polygon(q((-5, -2.6), (1, -2.6), (1, 2.6), (-5, 2.6)), fill=(*(cor or MEIO), 255))
    d.polygon(q((1, -2.6), (4, -2), (6, 0), (4, 2), (1, 2.6)), fill=(*BRILHO, 255))
    d.polygon(q((-5, -2.6), (-3.6, -2.6), (-3.6, 2.6), (-5, 2.6)), fill=(*CLARO, 255))


def cobra(d, pontos, largura, cor, cabeca=None):
    """Corpo por pontos, com as juntas redondas."""
    d.line(m(*[v for p in pontos for v in p]), fill=(*cor, 255), width=int(largura * K), joint="curve")
    for x, y in pontos:
        d.ellipse(m(x - largura / 2, y - largura / 2, x + largura / 2, y + largura / 2), fill=(*cor, 255))
    if cabeca:
        x, y, r = cabeca
        d.ellipse(m(x - r * 1.25, y - r, x + r * 1.25, y + r), fill=(*cor, 255))
        d.ellipse(m(x - .2, y - r * .75, x + r * .75, y + r * .15), fill=(*ESCURO, 255))
        d.ellipse(m(x + .25, y - r * .55, x + r * .55, y - r * .02), fill=(*BRILHO, 255))


def estrela(d, x, y, r, pontas, cor, giro=0.0, dentro=.42):
    d.polygon(m(*[v for i in range(pontas * 2) for v in (x + (r if i % 2 == 0 else r * dentro) * math.cos(giro + i * math.pi / pontas), y + (r if i % 2 == 0 else r * dentro) * math.sin(giro + i * math.pi / pontas))]), fill=(*cor, 255))


def selo1(d):    # dois canos viram um tiro so
    for y in (9, 23):
        risco(d, (2, y), (11, 16), 3, MEIO)
    estrela(d, 12, 16, 8, 6, VIVO, .3)
    bala(d, 21, 16, 0, 1.55)


def selo2(d):    # a bala que pula de alvo em alvo
    pts = [(3, 27), (11, 8), (17, 23), (28, 6)]
    for a, b in zip(pts, pts[1:]):
        risco(d, a, b, 2.4, CLARO)
    for x, y in pts[1:]:
        d.ellipse(m(x - 4, y - 4, x + 4, y + 4), fill=(*VIVO, 255))
        d.rectangle(m(x - .8, y - 2.8, x + .8, y + 2.8), fill=(*ESCURO, 255))


def selo3(d):    # mini uzi
    d.rectangle(m(3, 9, 20, 16), fill=(*CLARO, 255))
    d.rectangle(m(20, 11, 25, 14), fill=(*MEIO, 255))
    d.rectangle(m(3, 9, 20, 11), fill=(*BRILHO, 255))
    d.polygon(m(8, 16, 13, 16, 11, 29, 6, 29), fill=(*MEIO, 255))
    d.line(m(14, 16, 14, 20, 11, 20), fill=(*CLARO, 255), width=int(1.4 * K))
    for x, y in ((27, 7), (29.5, 12.5), (27, 18)):
        risco(d, (x - 1.5, y), (x + 1.5, y), 2.2, VIVO)


def selo4(d):    # o tiro vai, ele volta
    estrela(d, 24, 24, 8, 7, VIVO, .2)
    d.ellipse(m(21.5, 21.5, 26.5, 26.5), fill=(*BRILHO, 255))
    d.arc(m(5, 7, 31, 33), 182, 262, fill=(*CLARO, 255), width=int(3.2 * K))
    d.polygon(m(1, 19, 11, 19, 6, 28), fill=(*BRILHO, 255))


def selo5(d):    # tres que viram a esquina e acham o alvo
    for i, (a, b) in enumerate(((2, 9), (2, 16), (2, 23))):
        cobra(d, [(a, b), (9, b + (-5, 5, 5)[i] * .9), (16, 16 + (-5, 1, 6)[i]), (23, 16)], 2.6, (CLARO, VIVO, CLARO)[i])
    d.ellipse(m(18.5, 10.5, 29.5, 21.5), fill=(*MEIO, 255))
    estrela(d, 24, 16, 5, 4, BRILHO, 0)


def selo6(d):    # a prisao: duas voltas e a cabeca
    d.rectangle(m(12.5, 5, 19.5, 29), fill=(*CLARO, 255))
    for y in (13, 20, 27):
        cobra(d, [(7.5, y + 1.6), (16, y), (24.5, y - 1.6)], 3.6, VIVO)
    cobra(d, [(24.5, 11.4), (25.5, 8), (22, 6)], 3.6, VIVO, (20, 6.5, 4.2))


def selo7(d):    # a boca que vira canhao
    d.polygon(m(2, 15, 9, 4, 24, 3, 30, 9, 15, 13), fill=(*VIVO, 255))
    d.polygon(m(2, 17, 15, 20, 29, 25, 22, 29, 8, 28), fill=(*VIVO, 255))
    d.ellipse(m(9, 6, 14, 11), fill=(*ESCURO, 255))
    d.ellipse(m(10.5, 7, 12.5, 10), fill=(*BRILHO, 255))
    for x in (21, 26):
        d.polygon(m(x, 9, x + 3.4, 8.5, x + 1.2, 15), fill=(255, 255, 255, 255))
    d.ellipse(m(16, 12, 24, 20), fill=(*BRILHO, 255))
    risco(d, (24, 16.5), (31, 17.5), 3, BRILHO)


def emblema(d):  # a cabeca da vibora de frente
    d.polygon(m(16, 2, 26, 7, 29, 15, 22, 26, 16, 30, 10, 26, 3, 15, 6, 7), fill=(*CLARO, 255))
    d.polygon(m(16, 2, 20, 8, 16, 15, 12, 8), fill=(*MEIO, 255))
    for s in (-1, 1):
        d.polygon(m(16 + s * 4, 17, 16 + s * 11, 11.5, 16 + s * 10.5, 17.5), fill=(*ESCURO, 255))
        d.polygon(m(16 + s * 6, 16, 16 + s * 9.6, 13.2, 16 + s * 9.2, 16.2), fill=(*VIVO, 255))
        d.polygon(m(16 + s * 2.2, 23, 16 + s * 5.2, 22.4, 16 + s * 3.4, 29), fill=(255, 255, 255, 255))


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
    folha.save(ROOT / "textures/gui/pistolas_seals.png")
    return folha.crop((96, 32, 128, 64))


def enfeite(_):
    """A cobra que fica do lado da fileira: o corpo vem de tras das bolas em curva e a cabeca olha para fora."""
    im = np.zeros((20, 48, 4), np.uint8)
    o, d, c, l, h = (rgb(v) for v in TOM)
    for passo in range(2):
        for x in range(9, 48):
            y, g = 10 + 4.2 * math.sin((x - 9) * .21), 1.9 if x < 40 else 2.3
            for k in range(20):
                f = (k - y) / g
                if passo == 0 and abs(f) <= 1.55:
                    im[k, x] = (*o, 255)
                if passo == 1 and abs(f) <= 1:
                    im[k, x] = (*(h if f < -.55 else l if f < .2 else c if f < .75 else d), 255)
        if passo == 1:
            for x in range(13, 47, 6):
                y = round(10 + 4.2 * math.sin((x - 9) * .21))
                im[y, x:x + 2] = (*rgb(REALCE[3]), 255)
    hud.stamp(im, """
...ooooo...
.oohhhhhoo.
ohhlllllllo
ollloAllllo
occllllllco
.odwcccdoo.
..owoooo...
..oo.......
""", {"o": TOM[0], "h": TOM[4], "l": TOM[3], "c": TOM[2], "d": TOM[1], "A": REALCE[4], "w": 0xffffff}, 1, 6)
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
    hud.flank = enfeite
    Image.fromarray(hud.style_sheet(FORMATO)).save(ROOT / "textures/gui/hud/pistolas.png")


if __name__ == "__main__":
    item()
    folha_hud(selos())
    print("arte escrita")
