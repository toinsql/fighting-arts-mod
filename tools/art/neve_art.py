#!/usr/bin/env python3
"""Desenhos do estilo Neve: folha da HUD, 7 selos das skills, emblema.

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

K = 8
CLARO, MEIO, BRILHO, VIVO, ESCURO = rgb(TOM[3]), rgb(TOM[2]), rgb(TOM[4]), rgb(REALCE[3]), rgb(TOM[0])


def m(*p):
    return [v * K for v in p]


PATHS = """3,22 27,8 16,19 3,22;4,26 24,20
6,27 20,6 26,4 24,12 6,27;9,13 17,22
5,7 27,7;16,7 16,24 9,19;7,28 25,28
4,18 26,6 20,17 6,22 4,18;9,27 25,21;4,10 11,8
4,25 15,8 25,6 10,23 4,25;12,27 28,12;4,16 10,7
5,8 25,5 27,24 8,27 5,8;11,12 21,11 12,21 21,20
3,13 27,4 20,16 25,28 5,24 10,18 3,13;5,27 25,8
6,4 25,7 22,28 4,24 6,4;11,10 18,12 10,20 19,22;16,9 14,23""".splitlines()


def selos():
    folha = Image.new("RGBA", (128, 64))
    for i, icon in enumerate(PATHS):
        grande = Image.new("RGBA", (32 * K, 32 * K))
        pen = ImageDraw.Draw(grande)
        for index, line in enumerate(icon.split(";")):
            points = [tuple(int(v)*K for v in pair.split(",")) for pair in line.split()]
            if points[0] == points[-1]:
                pen.polygon(points, fill=MEIO if index==0 else VIVO)
            pen.line(points, fill=BRILHO if index==0 else CLARO if index==1 else VIVO,
                     width=int(K*(2.45 if index==0 else 1.95)), joint="curve")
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
    folha_hud(selos())
    print("arte escrita")
