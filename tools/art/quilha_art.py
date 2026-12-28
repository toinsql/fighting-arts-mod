#!/usr/bin/env python3
"""Desenhos do estilo Quilha: folha da HUD, 7 selos das skills, emblema.

    python tools/art/quilha_art.py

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
TOM = (0x170b0c, 0x4c1b12, 0xae4926, 0xe48853, 0xffe4ce)
REALCE = (0x21140b, 0x744010, 0xde9526, 0xf9c857, 0xfff5d0)
METAL = (0x4a3410, 0xa87c34, 0xf0cf86)
# Paleta se quiser: de qual estilo vem o formato do aro (santoryu, enxada, materia, kungfu, highwood ou esgrima). As cores sao sempre as suas.
FORMATO = "materia"

K = 8
CLARO, MEIO, BRILHO, VIVO, ESCURO = rgb(TOM[3]), rgb(TOM[2]), rgb(TOM[4]), rgb(REALCE[3]), rgb(TOM[0])


def m(*p):
    return [v * K for v in p]


PATHS = """5,26 9,13 17,6 28,4 24,14 17,21 5,26;6,8 24,26
5,24 16,4 27,24;9,21 14,21 12,27 23,16
4,18 12,24 22,22 28,14 16,18 4,18;5,11 16,13 25,6
4,27 16,15 28,27;10,15 16,5 22,15;6,27 26,27
5,24 11,5 16,22 22,9 27,24 5,24;4,28 28,28
4,26 4,20 10,20 10,14 17,14 17,8 26,8;20,4 28,8 24,16
3,11 8,16 13,10 15,25 18,14 26,7 28,20 17,29 6,24 3,11;11,4 18,9 20,3
5,9 16,4 27,9 27,19 16,28 5,19 5,9;6,10 16,17 26,10;16,17 16,27""".splitlines()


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
    folha.save(ROOT / "textures/gui/quilha_seals.png")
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
    Image.fromarray(hud.style_sheet(FORMATO)).save(ROOT / "textures/gui/hud/quilha.png")


if __name__ == "__main__":
    folha_hud(selos())
    print("arte escrita")
