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
TOM = (0x21140b, 0x744010, 0xde9526, 0xf9c857, 0xfff5d0)
REALCE = (0x2f1e0d, 0xaa6617, 0xfbc34a, 0xffe794, 0xfffcea)
METAL = (0x4a3410, 0xa87c34, 0xf0cf86)
# De qual estilo vem o formato do aro (santoryu, enxada, materia, kungfu, highwood ou esgrima). As cores sao sempre as suas.
FORMATO = "esgrima"

# ---------------------------------------------------------------- o item, 16 x 16. Uma letra por pixel, ponto = vazio.
# Uma flor de papelao com o cabo de palito. O item so abre o estilo: na mao nao aparece nada.
CORES = {"o": 0x3a230f, "p": TOM[3], "P": TOM[2], "l": TOM[4], "c": 0xb98c5a, "C": 0x8a6238, "w": 0xfaf4e4, "s": 0xe3c48f, "S": 0xa87c4a, "f": 0x7fae4e, "F": 0x4f7a34}
ARMA = """
......ooo.......
.....oppPo.oo...
..oo.olpPoopPo..
.oppooplPoplpo..
.olppopPPpplPo..
..oppPocCoppPo..
...ooocwwCooo...
..oPPocwwCoPPo..
.oplppoCCoPppo..
.oppllpPpPolppo.
..oopPoplPooppo.
....oo.opPo.oo..
...of..ooso.....
..ofFo..osSo....
...oo....osSo...
..........oo....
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


PAPELAO, VERSO = rgb(0xfaf4e4), rgb(0xb98c5a)


def flor(d, x, y, r, petalas=5, giro=0.0, cor=CLARO, meio=BRILHO):
    """Uma flor de papel: petalas redondas e o miolo de papelao."""
    for i in range(petalas):
        w = giro + i * math.tau / petalas - math.pi / 2
        px, py = x + math.cos(w) * r * .62, y + math.sin(w) * r * .62
        d.ellipse(m(px - r * .44, py - r * .44, px + r * .44, py + r * .44), fill=(*cor, 255))
    d.ellipse(m(x - r * .34, y - r * .34, x + r * .34, y + r * .34), fill=(*meio, 255))


def boneco(d, x, y, t, cor):
    """Pessoa de papelao: cabeca quadrada, corpo e pernas."""
    d.rectangle(m(x - 2.6 * t, y - 8 * t, x + 2.6 * t, y - 3 * t), fill=(*cor, 255))
    d.polygon(m(x - 4 * t, y - 2.3 * t, x + 4 * t, y - 2.3 * t, x + 2.4 * t, y + 4 * t, x - 2.4 * t, y + 4 * t), fill=(*cor, 255))
    for l in (-1, 1):
        d.polygon(m(x + l * .4 * t, y + 4 * t, x + l * 2.4 * t, y + 4 * t, x + l * 3.2 * t, y + 9 * t, x + l * 1.0 * t, y + 9 * t), fill=(*cor, 255))


# Um desenho simples por skill, que se entende com 20 pixels: no maximo tres formas grandes.
def selo1(d):    # voadora: a perna esticada, o pe na frente e o rastro
    d.polygon(m(3, 20, 7, 13, 21, 12, 22, 18), fill=(*CLARO, 255))
    d.polygon(m(20, 7, 26, 6, 29, 9, 27, 24, 21, 24), fill=(*BRILHO, 255))
    for y, x in ((7, 14), (25, 17)):
        risco(d, (4, y), (x, y), 2.0, VIVO)


def selo2(d):    # o duble: um cheio e um vazado
    boneco(d, 11, 15, 1.15, MEIO)
    boneco(d, 21, 17, 1.15, BRILHO)


def selo3(d):    # a parede de papelao tombando
    d.polygon(m(6, 27, 14, 4, 27, 8, 19, 29), fill=(*PAPELAO, 255))
    d.polygon(m(6, 27, 14, 4, 11, 3, 3, 26), fill=(*VERSO, 255))
    for t in (.28, .55, .80):
        risco(d, (14 - 8 * t, 4 + 23 * t), (27 - 8 * t, 8 + 21 * t), 1.5, MEIO)


def selo4(d):    # a nuvem pendurada e o pulo
    for x, y, r in ((9, 22, 5.5), (16, 19, 7), (23, 22, 5.5)):
        d.ellipse(m(x - r, y - r, x + r, y + r), fill=(*PAPELAO, 255))
    d.rectangle(m(5, 22, 27, 27.4), fill=(*PAPELAO, 255))
    d.polygon(m(16, 2, 22, 9.5, 10, 9.5), fill=(*VIVO, 255))


def selo5(d):    # o elenco: tres figuras de cores diferentes
    boneco(d, 7.5, 18, .95, rgb(0xe2574f))
    boneco(d, 24.5, 18, .95, rgb(0x5aa9e6))
    boneco(d, 16, 14, 1.25, BRILHO)


def selo6(d):    # a placa de vida infinita
    d.rectangle(m(3, 5, 29, 21), fill=(*PAPELAO, 255))
    d.rectangle(m(14.4, 21, 17.6, 30), fill=(*VERSO, 255))
    for x in (10.6, 21.4):
        d.ellipse(m(x - 5.4, 8.4, x + 5.4, 17.8), outline=(*rgb(0xd8453c), 255), width=int(2.6 * K))


def selo7(d):    # o palco: cortinas abertas e o sol
    d.ellipse(m(9.5, 7, 22.5, 20), fill=(*BRILHO, 255))
    for l in (0, 1):
        f = lambda x: 32 - x if l else x
        d.polygon(m(f(2), 3, f(13), 3, f(8), 15, f(9), 28, f(2), 28), fill=(*rgb(0xd8453c), 255))
        risco(d, (f(5.4), 6), (f(4.8), 27), 1.4, rgb(0x8f2430))
    risco(d, (2, 4), (30, 4), 3, CLARO)


def emblema(d):  # aparece no canto da HUD e no titulo: a flor de cinco petalas
    flor(d, 16, 16, 14, 5, 0, CLARO, VERSO)
    d.ellipse(m(13, 13, 19, 19), fill=(*PAPELAO, 255))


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
    folha.save(ROOT / "textures/gui/flowery_seals.png")
    return folha.crop((96, 32, 128, 64))


def varal():
    """O enfeite ao lado das barras: flores de papel penduradas num barbante, maiores perto da barra."""
    grande = Image.new("RGBA", (48 * K, 20 * K))
    d = ImageDraw.Draw(grande)
    risco(d, (0, 3), (24, 7), .9, VERSO)
    risco(d, (24, 7), (48, 3), .9, VERSO)
    for x, y, r, giro in ((6, 7.5, 3.4, .3), (18, 10, 4.6, 0), (34, 11, 6.6, -.2)):
        risco(d, (x, y), (x, y - r - 1.5), .8, VERSO)
        flor(d, x, y, r, 5, giro, CLARO, PAPELAO)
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
    print("arte escrita")
