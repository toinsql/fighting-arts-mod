#!/usr/bin/env python3
"""Desenhos do estilo Sonda: folha da HUD, 7 selos das skills, emblema.

    python tools/art/sonda_art.py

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
TOM = (0x06151c, 0x0b4450, 0x28b4a2, 0x7beacc, 0xe6fff4)
REALCE = (0x081328, 0x103b7d, 0x2491db, 0x68cbf6, 0xdcf8ff)
METAL = (0x4a3410, 0xa87c34, 0xf0cf86)
# Paleta se quiser: de qual estilo vem o formato do aro (santoryu, enxada, materia, kungfu, highwood ou esgrima). As cores sao sempre as suas.
FORMATO = "highwood"

K = 8
CLARO, MEIO, BRILHO, VIVO, ESCURO = rgb(TOM[3]), rgb(TOM[2]), rgb(TOM[4]), rgb(REALCE[3]), rgb(TOM[0])


def m(*p):
    return [v * K for v in p]


PATHS = """5,27 22,9;15,9 29,3 23,17 21,11 15,9;4,18 10,12
25,5 10,20 5,16 5,25 15,26 23,18 25,11;12,19 22,16
4,25 11,22 16,16 17,7 23,4 22,15 17,22 4,25;5,17 11,15 13,9
8,28 19,5 24,12;5,24 17,24 26,18;5,16 11,9
4,8 27,8 22,13;22,8 16,22 10,23 7,17 11,14;14,27 23,23 27,17
3,13 12,6 23,7 28,14 23,24 11,26 5,20 11,14 20,14 20,19 15,20
4,4 12,9 15,23 21,8 28,4 24,20 16,29 7,20 4,4;16,3 16,14
16,3 11,11 16,9 21,11 16,3;16,9 16,27;4,16 7,24 16,28 25,24 28,16;9,15 23,15""".splitlines()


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
    folha.save(ROOT / "textures/gui/sonda_seals.png")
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
    Image.fromarray(hud.style_sheet(FORMATO)).save(ROOT / "textures/gui/hud/sonda.png")


if __name__ == "__main__":
    folha_hud(selos())
    print("arte escrita")
