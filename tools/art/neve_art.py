#!/usr/bin/env python3
"""Desenhos do estilo Neve: folha da HUD, 7 selos das skills, emblema e o item.

    python tools/art/neve_art.py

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
TOM = (0x141522, 0x404269, 0x959bd1, 0xc9cff4, 0xf5f7ff)
REALCE = (0x0d1b2f, 0x225a99, 0x6bbcf5, 0xaee5ff, 0xf0fcff)
METAL = (0x4a3410, 0xa87c34, 0xf0cf86)
# Paleta se quiser: de qual estilo vem o formato do aro (santoryu, enxada, materia, kungfu, highwood ou esgrima). As cores sao sempre as suas.
FORMATO = "esgrima"

# ---------------------------------------------------------------- o item, 16 x 16. Uma letra por pixel, ponto = vazio.
# Paleta: desenhe a sua arma. Regras: cabo embaixo na ESQUERDA, ponta em cima na DIREITA, na diagonal. A mao segura perto do canto de baixo.
CORES = {"o": 0x14131f, "b": 0xf4fbff, "B": 0xc3d5e8, "d": 0x5d7394, "g": 0xf0cf86, "G": 0xa87c34, "h": 0x7a5230, "H": 0x4b3018,
         "t": TOM[2], "T": TOM[3], "r": REALCE[2], "R": REALCE[3]}
ARMA = """
................
...............o
..............ob
............oobd
..........oobbdo
.........obbddo.
........obddoo..
.......obdoo....
...o..obdo......
..oBoobdo.......
..oGrbdo........
...oGBo.........
..otHGo.........
.otHoo..........
otHo............
gGo.............
"""


def item():
    im = Image.new("RGBA", (16, 16))
    linhas = ARMA.strip("\n").split("\n")
    assert len(linhas) == 16 and all(len(l) == 16 for l in linhas), "ARMA precisa ter 16 linhas de 16 letras"
    for y, linha in enumerate(linhas):
        for x, c in enumerate(linha):
            if c != ".":
                im.putpixel((x, y), (*rgb(CORES[c]), 255))
    im.save(ROOT / "textures/item/neve_arma.png")
    (ROOT / "models/item/neve_arma.json").write_text(json.dumps({"parent": "minecraft:item/handheld", "textures": {"layer0": "fightingarts:item/neve_arma"}}, indent=2) + "\n", encoding="utf-8")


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


# Paleta: um desenho simples por skill, que se entenda com 20 pixels: no maximo tres formas grandes.
def selo1(d):    # onda
    d.pieslice(m(3, 3, 29, 29), -60, 60, fill=(*CLARO, 255))
    d.ellipse(m(-2, 5, 20, 27), fill=(0, 0, 0, 0))
    for y in (10, 16, 22):
        risco(d, (4, y), (13, y), 1.8, VIVO)


def selo2(d):    # estocada
    d.ellipse(m(13, 6, 29, 26), outline=(*VIVO, 255), width=int(2.2 * K))
    lamina(d, (3, 20), (29, 12), 4)


def selo3(d):    # estouro no chao
    for x, alto in ((7, 14), (16, 25), (25, 14)):
        d.polygon(m(x - 3.4, 27, x + 3.4, 27, x, 27 - alto), fill=(*(BRILHO if x == 16 else CLARO), 255))
    risco(d, (3, 27), (29, 27), 2.4, VIVO)


def selo4(d):    # salto
    d.arc(m(4, 6, 28, 34), 180, 345, fill=(*CLARO, 255), width=int(3 * K))
    d.polygon(m(22, 17, 31, 17, 27, 25), fill=(*BRILHO, 255))
    risco(d, (3, 27), (11, 27), 2.4, VIVO)


def selo5(d):    # rajada
    for i, cor in enumerate((MEIO, CLARO, BRILHO)):
        d.arc(m(2 + i * 4, 4 + i * 2, 24 + i * 4, 28 + i * 2), -80, 40, fill=(*cor, 255), width=int(3 * K))
    risco(d, (5, 27), (13, 19), 2.4, VIVO)


def selo6(d):    # ondas calmas
    for r, cor in ((13, MEIO), (8.5, CLARO)):
        d.ellipse(m(16 - r, 16 - r, 16 + r, 16 + r), outline=(*cor, 255), width=int(2.4 * K))
    d.ellipse(m(12, 12, 20, 20), fill=(*BRILHO, 255))


def selo7(d):    # golpe final
    for i in range(8):
        w = i * math.tau / 8 + .2
        risco(d, (16 + 7 * math.cos(w), 16 + 7 * math.sin(w)), (16 + 14 * math.cos(w), 16 + 14 * math.sin(w)), 2.6, VIVO if i % 2 else CLARO)
    d.ellipse(m(10, 10, 22, 22), fill=(*BRILHO, 255))


def emblema(d):
    for j in range(6):
        a=j*math.pi/3
        risco(d,(16,16),(16+13*math.cos(a),16+13*math.sin(a)),2.5,CLARO)
        for b in (-.4,.4):risco(d,(16+6*math.cos(a),16+6*math.sin(a)),(16+11*math.cos(a+b),16+11*math.sin(a+b)),1.6,BRILHO)
    d.ellipse(m(13,13,19,19),fill=VIVO)


def selos():
    folha = Image.new("RGBA", (128, 64))
    for i, desenho in enumerate((selo1, selo2, selo3, selo4, selo5, selo6, selo7, emblema)):
        grande = Image.new("RGBA", (32 * K, 32 * K))
        pen = ImageDraw.Draw(grande)
        desenho(pen)
        if i < 7:
            # Signature of the school, sharing the same silhouette with its crest.
            if i == 6:
                grande = Image.new("RGBA", grande.size)
                pen = ImageDraw.Draw(grande)
                emblema(pen)
                pen.arc(m(2,2,30,30),-60,240,fill=VIVO,width=K)
            else:
                for j in range(5):
                    a = j*.26 + 3.48
                    risco(pen,(16+12*math.cos(a),16+12*math.sin(a)),(16+15*math.cos(a),16+15*math.sin(a)),1.5,BRILHO)
        a = np.array(grande.resize((32, 32), Image.BOX))
        a[..., 3] = np.where(a[..., 3] > 110, 255, 0)
        cheio = a[..., 3] > 0
        borda = np.zeros_like(cheio)
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            borda |= np.pad(cheio, 1)[1 - dy:33 - dy, 1 - dx:33 - dx]
        a[borda & ~cheio] = (*ESCURO, 255)
        folha.paste(Image.fromarray(a), (i % 4 * 32, i // 4 * 32))
    folha.save(ROOT / "textures/gui/neve_seals.png")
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
    Image.fromarray(hud.style_sheet(FORMATO)).save(ROOT / "textures/gui/hud/neve.png")


if __name__ == "__main__":
    item()
    folha_hud(selos())
    print("arte escrita")
