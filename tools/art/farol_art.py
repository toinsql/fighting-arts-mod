#!/usr/bin/env python3
"""Desenhos do estilo Farol: folha da HUD, 7 selos das skills, emblema.

    python tools/art/farol_art.py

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
REALCE = (0x201c2c, 0x6d5f8f, 0xccbff1, 0xefe6ee, 0xfffcf4)
METAL = (0x4a3410, 0xa87c34, 0xf0cf86)
# Paleta se quiser: de qual estilo vem o formato do aro (santoryu, enxada, materia, kungfu, highwood ou esgrima). As cores sao sempre as suas.
FORMATO = "kungfu"

K = 8
CLARO, MEIO, BRILHO, VIVO, ESCURO = rgb(TOM[3]), rgb(TOM[2]), rgb(TOM[4]), rgb(REALCE[3]), rgb(TOM[0])


def m(*p):
    return [v * K for v in p]


PATHS = """8,4 23,9 21,21 12,28 6,19 8,4;11,10 19,13 12,21 11,10;24,14 29,15
3,22 27,7 23,17 3,22;8,27 20,21;5,14 14,8
4,8 14,5 23,8 20,22 14,28 7,20 4,8;13,12 26,24;14,21 27,8
4,21 12,9 28,5 18,13 26,14 13,22 4,21;6,27 16,25
4,16 10,6 24,8 29,17 22,25 9,24 4,16;8,14 22,12 16,21 8,14
5,26 5,10 10,5 16,11 22,5 27,10 27,26;11,25 11,17 21,17 21,25
16,3 19,12 29,16 19,19 16,29 12,19 3,16 12,12 16,3;6,6 11,10;22,22 26,26
5,6 16,9 27,6 25,20 16,28 7,20 5,6;16,9 16,27;6,15 25,15""".splitlines()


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
    folha.save(ROOT / "textures/gui/farol_seals.png")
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
    Image.fromarray(hud.style_sheet(FORMATO)).save(ROOT / "textures/gui/hud/farol.png")


if __name__ == "__main__":
    folha_hud(selos())
    print("arte escrita")
