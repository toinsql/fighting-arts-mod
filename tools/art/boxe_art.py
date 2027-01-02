#!/usr/bin/env python3
"""Desenhos do estilo Boxe: folha da HUD, 7 selos das skills, emblema, bolas de brasa e Fenix, as luvas do corpo e o item.

    python tools/art/boxe_art.py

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
TOM = (0x250c0a, 0x801f0b, 0xec6618, 0xffa935, 0xffefc0)
REALCE = (0x2a0710, 0x8c0716, 0xff5a1c, 0xffc23a, 0xfff6cc)
METAL = (0x4a3410, 0xa87c34, 0xf0cf86)
# De qual estilo vem o formato do aro (santoryu, enxada, materia, kungfu, highwood ou esgrima). As cores sao sempre as suas.
FORMATO = "kungfu"

# ---------------------------------------------------------------- o item, 16 x 16. Uma letra por pixel, ponto = vazio.
# Uma luva de boxe vermelha com a ponta em brasa, e a fita branca do pulso solta.
CORES = {"o": 0x1c070b, "d": 0x6d0d18, "r": 0xa8141f, "R": 0xd8303a, "L": 0xff7a72, "w": 0xf4ead8, "W": 0xc4b49c, "s": 0x7a6a58, "f": 0xff7a1c, "y": 0xffd04a}
ARMA = """
......ooooo.....
....ooRRRRRoo...
...oRLLRRRRRro..
..oRLLRRRRRRrro.
..oRLRRRRRrrrro.
.ooRRRRRRrrrrdo.
oRRoRRRRrrrrddo.
oRLRoRRrrrrrddo.
orRRRoorrrrddo..
.orrrrddddddoo..
..oodddddddo....
..owwwwwwwwo....
..oWwWwWwWwo....
..osWWWWWWsoo...
...ooooooooWwo..
............oWo.
"""


def item():
    im = Image.new("RGBA", (16, 16))
    linhas = ARMA.strip("\n").split("\n")
    assert len(linhas) == 16 and all(len(l) == 16 for l in linhas), "ARMA precisa ter 16 linhas de 16 letras"
    for y, linha in enumerate(linhas):
        for x, c in enumerate(linha):
            if c != ".":
                im.putpixel((x, y), (*rgb(CORES[c]), 255))
    im.save(ROOT / "textures/item/boxe_arma.png")
    (ROOT / "models/item/boxe_arma.json").write_text(json.dumps({"parent": "minecraft:item/handheld", "textures": {"layer0": "fightingarts:item/boxe_arma"}}, indent=2) + "\n", encoding="utf-8")


# ---------------------------------------------------------------- selos: 8 quadros de 32 x 32. Os numeros abaixo vao de 0 a 32.
K = 8
CLARO, MEIO, BRILHO, VIVO, ESCURO = rgb(TOM[3]), rgb(TOM[2]), rgb(TOM[4]), rgb(REALCE[3]), rgb(TOM[0])


def m(*p):
    return [v * K for v in p]


def risco(d, a, b, largura, cor):
    d.line(m(*a, *b), fill=(*cor, 255), width=int(largura * K))


COURO, COURO_CLARO, FITA = (0xc8, 0x20, 0x2c), (0xff, 0x6a, 0x5c), (0xff, 0xf3, 0xdc)


def luva(d, x, y, r, graus=0):
    """Uma luva de boxe vista de lado. graus = para onde ela aponta: 0 direita, 90 cima."""
    w = math.radians(graus)
    c, s = math.cos(w), -math.sin(w)

    def q(a, b):
        return x + a * c * r - b * -s * r, y + a * s * r + b * c * r

    def bola(a, b, raio, cor):
        px, py = q(a, b)
        d.ellipse(m(px - raio * r, py - raio * r, px + raio * r, py + raio * r), fill=(*cor, 255))

    for a, b, raio in ((.25, 0, .74), (-.15, .05, .66)):
        bola(a, b, raio, COURO)
    bola(.38, -.22, .34, COURO_CLARO)
    bola(.02, .52, .32, COURO)
    d.polygon(m(*q(-.72, -.52), *q(-1.18, -.58), *q(-1.18, .58), *q(-.72, .52)), fill=(*FITA, 255))


def chama(d, x, y, alto, largo, cor):
    """Uma lingua de fogo em pe, com a base em (x, y)."""
    d.polygon(m(x - largo, y - alto * .22, x - largo * .75, y - alto * .55, x - largo * .25, y - alto * .5, x + largo * .1, y - alto, x + largo * .45, y - alto * .55,
                x + largo * .8, y - alto * .68, x + largo, y - alto * .25, x + largo * .5, y, x - largo * .5, y), fill=(*cor, 255))


# Um desenho simples por skill, que se entenda com 20 pixels: no maximo tres formas grandes.
def selo1(d):    # Shoryuken: o punho no alto e o giro embaixo
    for i, cor in enumerate((MEIO, CLARO)):
        d.arc(m(5 + i * 3, 16 - i * 5, 27 - i * 3, 28 - i * 6), 10 if i else 330, 200, fill=(*cor, 255), width=int(2.6 * K))
    luva(d, 17, 9, 7, 90)


def selo2(d):    # barragem: tres punhos
    luva(d, 12, 8, 4.6, 0)
    luva(d, 12, 24.5, 4.6, 0)
    luva(d, 22, 16, 6, 0)
    for y in (13, 19):
        risco(d, (2, y), (11, y), 1.6, CLARO)


def selo3(d):    # joelhada: a perna dobrada e a estrela
    d.line(m(5, 27, 16, 13, 26, 28), fill=(*MEIO, 255), width=int(6 * K), joint="curve")
    d.ellipse(m(12.5, 9.5, 19.5, 16.5), fill=(*CLARO, 255))
    for i in range(6):
        w = i * math.tau / 6 - .5
        risco(d, (16 + 6 * math.cos(w), 8 + 5 * math.sin(w)), (16 + 11 * math.cos(w), 8 + 8 * math.sin(w)), 2.2, BRILHO)


def selo4(d):    # investida
    luva(d, 21, 16, 7.5, 0)
    for y, x in ((9, 5), (15, 2), (21, 4)):
        risco(d, (x, y), (11, y), 2.2, VIVO if y == 15 else CLARO)


def selo5(d):    # Hadouken: a bola e a cauda
    d.polygon(m(2, 9, 15, 7, 15, 25, 6, 27, 9, 21, 2, 19, 8, 15), fill=(*MEIO, 255))
    d.ellipse(m(10, 6, 30, 26), fill=(*MEIO, 255))
    d.ellipse(m(13, 9, 28, 24), fill=(*CLARO, 255))
    d.ellipse(m(17, 12, 26, 21), fill=(*BRILHO, 255))


def selo6(d):    # o ar racha
    for i in range(7):
        w = i * math.tau / 7 + .25
        e = w + (.30 if i % 2 else -.30)
        d.line(m(18, 16, 18 + 7 * math.cos(w), 16 + 7 * math.sin(w), 18 + 14 * math.cos(e), 16 + 14 * math.sin(e)), fill=(*(CLARO if i % 2 else BRILHO), 255), width=int(2.2 * K), joint="curve")
    luva(d, 12, 16, 6.4, 0)


def selo7(d):    # Fenix de asas abertas
    for s in (-1, 1):
        for i, cor in enumerate((MEIO, CLARO, VIVO)):
            d.polygon(m(16, 19 - i * 2, 16 + s * (14 - i * 3), 3 + i * 3.5, 16 + s * (13 - i * 3), 12 + i * 2, 16 + s * (9 - i * 2), 20 + i * .5, 16, 24 - i * 2), fill=(*cor, 255))
    d.polygon(m(13, 14, 19, 14, 17.5, 24, 20, 30, 16, 27, 12, 30, 14.5, 24), fill=(*BRILHO, 255))
    d.ellipse(m(12.8, 7.5, 19.2, 14.5), fill=(*BRILHO, 255))


def emblema(d):  # aparece no canto da HUD e no titulo: a luva dentro da chama
    chama(d, 16, 31, 30, 13, MEIO)
    chama(d, 16, 31, 23, 10, CLARO)
    luva(d, 16, 20, 7.2, 90)


def selos():
    folha = Image.new("RGBA", (128, 64))
    for i, desenho in enumerate((selo1, selo2, selo3, selo4, selo5, selo6, selo7, emblema)):
        folha.paste(recorte(desenho), (i % 4 * 32, i // 4 * 32))
    folha.save(ROOT / "textures/gui/boxe_seals.png")
    return folha.crop((96, 32, 128, 64))


def recorte(desenho):
    """Um desenho grande virado 32 x 32 com contorno."""
    grande = Image.new("RGBA", (32 * K, 32 * K))
    desenho(ImageDraw.Draw(grande))
    a = np.array(grande.resize((32, 32), Image.BOX))
    a[..., 3] = np.where(a[..., 3] > 110, 255, 0)
    cheio = a[..., 3] > 0
    borda = np.zeros_like(cheio)
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        borda |= np.pad(cheio, 1)[1 - dy:33 - dy, 1 - dx:33 - dx]
    a[borda & ~cheio] = (*ESCURO, 255)
    return Image.fromarray(a)


def bolas():
    """As bolas do canto da HUD: brasa dormindo, brasa cheia e a pena da Fenix."""
    def dormindo(d):
        chama(d, 16, 28, 20, 8, rgb(TOM[1]))
        chama(d, 16, 28, 11, 5, MEIO)

    def cheia(d):
        chama(d, 16, 30, 28, 12, MEIO)
        chama(d, 16, 30, 20, 8.5, CLARO)
        chama(d, 16, 30, 11, 5, BRILHO)

    def pena(d):
        d.polygon(m(7, 29, 8, 17, 14, 8, 26, 2, 27, 11, 21, 20, 12, 25), fill=(*MEIO, 255))
        d.polygon(m(8, 28, 11, 17, 17, 10, 25, 4, 24, 11, 19, 18), fill=(*CLARO, 255))
        risco(d, (6, 30), (22, 8), 1.6, BRILHO)

    folha = Image.new("RGBA", (96, 32))
    for i, desenho in enumerate((dormindo, cheia, pena)):
        folha.paste(recorte(desenho), (i * 32, 0))
    folha.save(ROOT / "textures/gui/boxe_tools.png")


def couro():
    """As luvas do corpo, 64 x 32, no mapa de cubos do jogo (BoxeModel.bake), e a mesma folha em brasa."""
    frio, quente = np.zeros((32, 64, 4), np.uint8), np.zeros((32, 64, 4), np.uint8)
    sorte = np.random.default_rng(7)

    def cubo(u, v, w, h, d, pinta):
        # Ordem do jogo: lado do ombro, lado do punho, e os quatro lados.
        for nome, x, y, a, b in (("ombro", u + d, v, w, d), ("ponta", u + d + w, v, w, d), ("dentro", u, v + d, d, h), ("frente", u + d, v + d, w, h), ("fora", u + d + w, v + d, d, h), ("tras", u + 2 * d + w, v + d, w, h)):
            for j in range(b):
                for i in range(a):
                    c, q = pinta(nome, i, j, a, b)
                    frio[y + j, x + i] = (*c, 255)
                    quente[y + j, x + i] = q

    TONS = [(0x6d, 0x0c, 0x18), (0x93, 0x12, 0x1e), (0xb8, 0x1a, 0x26), (0xd6, 0x2c, 0x34), (0xf0, 0x50, 0x4c), (0xff, 0x92, 0x84)]
    FOGO = [(0xb5, 0x2a, 0x0c, 60), (0xe2, 0x4a, 0x10, 120), (0xff, 0x7a, 0x1c, 185), (0xff, 0xa9, 0x35, 225), (0xff, 0xdc, 0x70, 245), (0xff, 0xf8, 0xd8, 255)]

    def punho(nome, i, j, a, b):
        if nome == "ponta":
            # As juntas: um brilho redondo no meio.
            tom = 4 if 1 <= i <= 4 and 1 <= j <= 3 else 3
            tom = 5 if i in (2, 3) and j == 2 else tom
            fogo = 5 if 1 <= i <= 4 and 1 <= j <= 4 else 4
        elif nome == "ombro":
            tom, fogo = 1, 0
        else:
            tom, fogo = (1, 2, 3, 3, 4, 3)[j], (0, 1, 2, 2, 4, 4)[j]
            if i in (0, a - 1):
                tom -= 1
            if nome == "frente" and j == 2 and 1 <= i <= 4:      # a costura
                tom, fogo = 0, 5
            if nome == "fora" and i == 2 and 1 <= j <= 4:
                tom, fogo = 1, 5
            if nome == "tras" and j == 1:
                tom, fogo = 5 if i in (1, 2) else 4, 3
        if sorte.random() < .18:
            tom = max(0, tom - 1)
        return TONS[int(np.clip(tom, 0, 5))], FOGO[fogo]

    def dedo(nome, i, j, a, b):
        tom = 4 if nome == "ponta" else 3 if j > 1 else 2
        return TONS[tom], FOGO[4 if nome == "ponta" else min(4, 1 + j)]

    def punheira(nome, i, j, a, b):
        c = (0xf6, 0xee, 0xdc) if (i + j) % 3 else (0xd8, 0xca, 0xb2)
        if nome not in ("ponta", "ombro") and j == 1:
            c = (0xd6, 0x2c, 0x34) if i % 5 else (0xf0, 0xcf, 0x86)
        if nome == "ombro":
            c = (0x9a, 0x8a, 0x76)
        return c, (0xff, 0x7a, 0x1c, 90 if j == b - 1 else 30)

    cubo(0, 0, 6, 6, 6, punho)
    cubo(24, 0, 2, 4, 2, dedo)
    cubo(0, 12, 5, 3, 5, punheira)
    for j in range(20, 30):      # a fita do pulso
        for i in (24, 25):
            frio[j, i] = (*((0xfa, 0xf4, 0xe6) if (i + j) % 2 else (0xe2, 0xd6, 0xc2)), 255) if j < 28 else (0xd6, 0x2c, 0x34, 255)
    destino = ROOT / "textures/entity"
    destino.mkdir(parents=True, exist_ok=True)
    Image.fromarray(frio).save(destino / "boxe_gloves.png")
    Image.fromarray(quente).save(destino / "boxe_gloves_hot.png")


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
    Image.fromarray(hud.style_sheet(FORMATO)).save(ROOT / "textures/gui/hud/boxe.png")


if __name__ == "__main__":
    item()
    folha_hud(selos())
    bolas()
    couro()
    print("arte escrita")
