#!/usr/bin/env python3
"""Desenhos do estilo Viela: folha da HUD, 7 selos das skills, emblema.

    python tools/art/viela_art.py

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
TOM = (0x14161f, 0x40495a, 0x8e9eb4, 0xc3d0e0, 0xf4f8fc)
REALCE = (0x1d0f0d, 0x622a17, 0xda7432, 0xfab466, 0xfff2d6)
METAL = (0x4a3410, 0xa87c34, 0xf0cf86)
# Paleta se quiser: de qual estilo vem o formato do aro (santoryu, enxada, materia, kungfu, highwood ou esgrima). As cores sao sempre as suas.
FORMATO = "enxada"

K = 8
CLARO, MEIO, BRILHO, VIVO, ESCURO = rgb(TOM[3]), rgb(TOM[2]), rgb(TOM[4]), rgb(REALCE[3]), rgb(TOM[0])


def m(*p):
    return [v * K for v in p]


PATHS = """5,6 14,12 27,14 18,20 8,18 5,6;6,26 16,21;21,24 26,26
4,15 24,10 26,15 13,19 10,26 5,26 8,18 4,15;17,5 21,6
5,12 13,9 19,11 23,19 19,26 10,27 4,21 5,12;17,10 19,4 24,8 27,4
4,27 11,12 26,4 20,19 4,27;5,18 6,9 11,5;14,27 23,24 27,19
4,19 10,8 19,4 16,11 25,9 19,24 10,27 4,19;12,23 16,16 17,23 12,23
5,10 20,5 23,7 20,11 5,15 5,10;8,18 24,13 26,17 8,22 8,18;13,27 26,23
4,6 13,12 16,3 19,12 28,6 23,16 29,22 19,21 15,29 12,21 3,24 9,16 4,6
5,6 26,26;6,26 26,5;6,14 10,5 21,5 26,14 21,21 12,21 6,14;11,12 13,14;19,14 21,12""".splitlines()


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
    folha.save(ROOT / "textures/gui/viela_seals.png")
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
    Image.fromarray(hud.style_sheet(FORMATO)).save(ROOT / "textures/gui/hud/viela.png")


if __name__ == "__main__":
    folha_hud(selos())
    print("arte escrita")
