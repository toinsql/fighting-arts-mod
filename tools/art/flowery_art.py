#!/usr/bin/env python3
"""Desenhos do estilo Flowery: folha da HUD, 7 selos das skills, emblema e o item.

    python tools/art/flowery_art.py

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
TOM = (0x0b0b16, 0x17307e, 0x2c62ff, 0x7fa8ff, 0xf2f7ff)
REALCE = (0x1c1030, 0x9a3f8f, 0xff6fa8, 0xffe27a, 0xffffff)
METAL = (0x1d3a2a, 0x2fae58, 0x9af0a8)
# De qual estilo vem o formato do aro (santoryu, enxada, materia, kungfu, highwood ou esgrima). As cores sao sempre as suas.
FORMATO = "esgrima"

# ---------------------------------------------------------------- o item, 16 x 16. Uma letra por pixel, ponto = vazio.
# Um vaso azul com uma flor dourada. O item so abre o estilo: na mao nao aparece nada.
CORES = {"o": 0x0b0b16, "p": 0xffc93a, "P": 0xe08a1e, "l": 0xfff3a8, "w": 0xffffff, "f": 0x2fae58, "F": 0x1d6b46, "b": 0x2c62ff, "B": 0x17307e, "c": 0x7fa8ff}
ARMA = """
.....ooo.ooo....
....olpoolpo....
..ooopppopppooo.
.olpppowwopppPo.
.opppowwwwoppPo.
..ooopowwopPooo.
....opPooppPo...
....oPo.fFoPo...
.....o..oFo.....
...oo...oFo.....
..offo.oofoo....
.oooffoofoooooo.
.occbbbbbbbbBBo.
..oocbbbbbbBoo..
...ocbbbbbBBo...
....oooooooo....
"""


def item():
    im = Image.new("RGBA", (16, 16))
    linhas = ARMA.strip("\n").split("\n")
    assert len(linhas) == 16 and all(len(l) == 16 for l in linhas), "ARMA precisa ter 16 linhas de 16 letras"
    for y, linha in enumerate(linhas):
        for x, c in enumerate(linha):
            if c != ".":
                im.putpixel((x, y), (*rgb(CORES[c]), 255))
    im.save(ROOT / "textures/item/flowery_arma.png")
    (ROOT / "models/item/flowery_arma.json").write_text(json.dumps({"parent": "minecraft:item/generated", "textures": {"layer0": "fightingarts:item/flowery_arma"}}, indent=2) + "\n", encoding="utf-8")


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


SETE = [rgb(c) for c in (0xff4b5c, 0xff9a3c, 0xffe14d, 0x5ce07a, 0x4fe0e8, 0x4a7bff, 0xb56bff)]
AMIGOS = [rgb(c) for c in (0xa066e8, 0x6fe3f2, 0xff8f38, 0x58d86a, 0xffe24a, 0x3f6bff)]
BRANCO, VERDE, MATO = rgb(0xffffff), rgb(0x2fae58), rgb(0x1d6b46)


def flor(d, x, y, r, petalas=5, giro=0.0, cor=CLARO, meio=BRILHO):
    """Uma flor: petalas redondas e o miolo."""
    for i in range(petalas):
        w = giro + i * math.tau / petalas - math.pi / 2
        px, py = x + math.cos(w) * r * .62, y + math.sin(w) * r * .62
        d.ellipse(m(px - r * .44, py - r * .44, px + r * .44, py + r * .44), fill=(*(cor[i % len(cor)] if isinstance(cor, list) else cor), 255))
    d.ellipse(m(x - r * .34, y - r * .34, x + r * .34, y + r * .34), fill=(*meio, 255))


def voador(d, x, y, t, cor):
    """Alguem voando de lado para a direita, com o pe na frente."""
    d.ellipse(m(x - 9 * t, y - 8 * t, x - 3.4 * t, y - 2.4 * t), fill=(*cor, 255))
    d.polygon(m(x - 6 * t, y - 3 * t, x - 1.6 * t, y - 5 * t, x + 9.4 * t, y + .4 * t, x + 8.6 * t, y + 3.6 * t, x - 1 * t, y + 2.6 * t), fill=(*cor, 255))
    d.polygon(m(x - 3.4 * t, y + .4 * t, x + .6 * t, y + 2.4 * t, x - .8 * t, y + 6.6 * t, x - 4.8 * t, y + 5.4 * t), fill=(*cor, 255))


# Um desenho simples por skill, que se entende com 20 pixels: no maximo tres formas grandes.
def selo1(d):    # Jarona: a fila de sombras
    voador(d, 9.5, 21.5, .92, rgb(TOM[1]))
    voador(d, 14.5, 17.5, 1.02, MEIO)
    voador(d, 20, 13, 1.14, BRANCO)


def selo2(d):    # bambuzal: dois brancos e o azul no meio
    for x, cor, topo in ((6.5, BRANCO, 5), (16, MEIO, 2), (25.5, BRANCO, 7)):
        for i in range(3):
            y = 29 - i * (29 - topo) / 3
            d.rectangle(m(x - 2.7, y - (29 - topo) / 3 + 1.1, x + 2.7, y), fill=(*cor, 255))


def selo3(d):    # espinheiro: o arco com espinhos
    d.arc(m(4, 5, 28, 41), 180, 360, fill=(*VERDE, 255), width=int(4.4 * K))
    d.rectangle(m(4, 22, 8.4, 29), fill=(*VERDE, 255))
    d.rectangle(m(23.6, 22, 28, 29), fill=(*VERDE, 255))
    for a, b, c in (((5, 13), (1, 8), (8.6, 9.4)), ((12, 6.6), (13, .8), (17, 5.6)), ((23, 9), (29.4, 6.4), (26.4, 13)), ((11, 13), (13.4, 19), (15.6, 11)), ((19, 11.4), (21, 19), (23, 14))):
        d.polygon(m(*a, *b, *c), fill=(*BRANCO, 255))


def selo4(d):    # vitoria-regia: a folha com o corte e a seta do pulo
    d.pieslice(m(2, 15, 30, 30), -62, 242, fill=(*VERDE, 255))
    d.polygon(m(16, 1.6, 23.6, 10.4, 18.6, 10.4, 18.6, 19, 13.4, 19, 13.4, 10.4, 8.4, 10.4), fill=(*BRANCO, 255))


def selo5(d):    # amigos: seis flores em roda
    for i in range(6):
        w = i * math.tau / 6 - math.pi / 2
        flor(d, 16 + 9.6 * math.cos(w), 16 + 9.6 * math.sin(w), 5.8, 5, w, AMIGOS[i], BRANCO)


def selo6(d):    # quatro copias abrindo
    for i, cor in enumerate((BRANCO, MEIO, BRANCO, MEIO)):
        w = i * math.tau / 4 + .5
        x, y = 16 + 8.6 * math.cos(w), 16 + 8.6 * math.sin(w)
        d.ellipse(m(x - 2.8, y - 6.6, x + 2.8, y - 1), fill=(*cor, 255))
        d.polygon(m(x - 4, y - .4, x + 4, y - .4, x + 2.8, y + 6.6, x - 2.8, y + 6.6), fill=(*cor, 255))


def selo7(d):    # a Ultima: o risco branco e os aneis das sete cores
    for i, r in enumerate((14.6, 11.6, 8.6)):
        d.ellipse(m(16 - r, 16 - r, 16 + r, 16 + r), outline=(*SETE[(i * 2 + 1) % 7], 255), width=int(2.2 * K))
    d.polygon(m(1, 28, 14, 13.4, 31, 4, 18, 18.6), fill=(*BRANCO, 255))


def emblema(d):  # aparece no canto da HUD e no titulo: a flor dourada
    flor(d, 16, 16, 14, 6, 0, rgb(0xffc93a), BRANCO)
    d.ellipse(m(13, 13, 19, 19), fill=(*MEIO, 255))


# ---------------------------------------------------------------- a segunda folha: os sete padroes da caixa e a fonte
def caixa(d):    # o quadro verde que todos os padroes dividem
    d.rectangle(m(3, 3, 29, 29), outline=(*rgb(0x35e05a), 255), width=int(2.4 * K))
    d.rectangle(m(5.4, 5.4, 26.6, 26.6), fill=(*rgb(0x0b0b16), 255))


def padrao1(d):
    caixa(d)
    voador(d, 12, 22, .78, SETE[5])
    voador(d, 19, 14, .9, BRANCO)


def padrao2(d):
    caixa(d)
    for x in (8.4, 13, 24):
        for y in (8, 14.4, 20.8):
            d.rectangle(m(x - 1.7, y, x + 1.7, y + 5), fill=(*BRANCO, 255))
    d.rectangle(m(16.6, 24, 21.4, 26.6), fill=(*SETE[5], 255))


def padrao3(d):
    caixa(d)
    for y0, y1 in ((5.4, 12), (20, 26.6)):
        d.rectangle(m(14, y0, 18, y1), fill=(*VERDE, 255))
    for y in (7, 10.4, 22, 25):
        d.polygon(m(14, y - 1.6, 9.4, y, 14, y + 1.6), fill=(*BRANCO, 255))
        d.polygon(m(18, y - 1.6, 22.6, y, 18, y + 1.6), fill=(*BRANCO, 255))


def padrao4(d):
    caixa(d)
    for a, b in (((7, 25), (23, 9)), ((7, 11), (12, 24)), ((25, 23), (19, 8))):
        lamina(d, a, b, 3.4)


def padrao5(d):
    caixa(d)
    for i in range(6):
        w = i * math.tau / 6 - math.pi / 2
        flor(d, 16 + 12 * math.cos(w), 16 + 12 * math.sin(w), 4.6, 5, w, AMIGOS[i], BRANCO)
        for r in (6.4, 2.8):
            x, y = 16 + r * math.cos(w + .5), 16 + r * math.sin(w + .5)
            d.ellipse(m(x - 1.3, y - 1.3, x + 1.3, y + 1.3), fill=(*AMIGOS[i], 255))


def padrao6(d):
    caixa(d)
    d.rounded_rectangle(m(8.4, 11, 24, 24), radius=5 * K, fill=(*SETE[1], 255))
    for i in range(3):
        d.line(m(12.6 + i * 3.8, 18, 12.6 + i * 3.8, 23.4), fill=(*rgb(0xa84a10), 255), width=int(1.3 * K))
    d.rectangle(m(10.4, 6.4, 22, 11.4), fill=(*BRANCO, 255))


def padrao7(d):
    caixa(d)
    for i, r in enumerate((11, 8, 5)):
        d.arc(m(16 - r, 16 - r, 16 + r, 16 + r), 20 + i * 70, 320 + i * 70, fill=(*SETE[(i * 2 + 1) % 7], 255), width=int(2.2 * K))
    d.ellipse(m(13.6, 13.6, 18.4, 18.4), fill=(*BRANCO, 255))


def fonte(d):    # o jato escuro com a borda colorida
    for i, t in enumerate((1.0, .80)):
        pontos = []
        for s in (-1, 1):
            lado = [(16 + s * t * (5 + 7.5 * u ** 3 - 1.8 * math.sin(u * 3.1) + 2.4 * (1 - u) ** 4), 29 - 26 * u) for u in np.linspace(0, 1, 12)]
            pontos += lado if s < 0 else lado[::-1]
        if i == 0:
            d.polygon(m(*[v for q in pontos for v in q]), fill=(*SETE[6], 255))
            for j in range(7):
                y = 29 - 26 * j / 7
                faixa = [(x, max(y - 26 / 7, min(y, yy))) for x, yy in pontos]
                d.polygon(m(*[v for q in faixa for v in q]), fill=(*SETE[j], 255))
        else:
            d.polygon(m(*[v for q in pontos for v in q]), fill=(*rgb(0x0b0b16), 255))
    flor(d, 16, 13, 5.2, 6, 0, rgb(0xffc93a), BRANCO)


def padroes():
    folha = montar((padrao1, padrao2, padrao3, padrao4, padrao5, padrao6, padrao7, fonte))
    folha.save(ROOT / "textures/gui/flowery_fonte.png")


def montar(desenhos):
    folha = Image.new("RGBA", (128, 64))
    for i, desenho in enumerate(desenhos):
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
    return folha


def selos():
    folha = montar((selo1, selo2, selo3, selo4, selo5, selo6, selo7, emblema))
    folha.save(ROOT / "textures/gui/flowery_seals.png")
    return folha.crop((96, 32, 128, 64))


def varal():
    """O enfeite ao lado das barras: um cipo com folhas e flores de cores diferentes, maiores perto da barra."""
    grande = Image.new("RGBA", (48 * K, 20 * K))
    d = ImageDraw.Draw(grande)
    pontos = [(x, 9 + 3.4 * math.sin(x * .24)) for x in range(0, 49, 2)]
    for a, b in zip(pontos, pontos[1:]):
        risco(d, a, b, 1.3, VERDE)
    for x in (11, 25, 42):
        y = 9 + 3.4 * math.sin(x * .24)
        d.polygon(m(x, y, x + 3, y - 4, x + 5.4, y - 3.4, x + 3.4, y - .2), fill=(*VERDE, 255))
    for x, r, cor in ((5, 3.2, AMIGOS[0]), (18, 4.6, AMIGOS[4]), (34, 6.4, AMIGOS[5])):
        flor(d, x, 9 + 3.4 * math.sin(x * .24), r, 5, .2 * x, cor, BRANCO)
    a = np.array(grande.resize((48, 20), Image.BOX))
    a[..., 3] = np.where(a[..., 3] > 96, 255, 0)
    cheio = a[..., 3] > 0
    borda = np.zeros_like(cheio)
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        borda |= np.pad(cheio, 1)[1 - dy:21 - dy, 1 - dx:49 - dx]
    a[borda & ~cheio] = (*ESCURO, 255)
    return Image.fromarray(a)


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
    folha = Image.fromarray(hud.style_sheet(FORMATO))
    folha.paste(varal(), (0, 44))
    folha.save(ROOT / "textures/gui/hud/flowery.png")


if __name__ == "__main__":
    item()
    folha_hud(selos())
    padroes()
    print("arte escrita")
