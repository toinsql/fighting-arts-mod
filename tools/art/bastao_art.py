#!/usr/bin/env python3
"""Desenhos do estilo Bastao: folha da HUD, selos das skills, emblema, o item e a pele do bastao.

    python tools/art/bastao_art.py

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
TOM = (0x1b1410, 0x5a3a1c, 0xa9702c, 0xd9a050, 0xf7e3b4)
REALCE = (0x07201c, 0x0f5d52, 0x2cb79c, 0x7fe9cf, 0xe4fff6)
METAL = (0x33261c, 0x6b5138, 0xc79a58)
# O aro vem do da Enxada, que tambem e terra.
FORMATO = "enxada"

# ---------------------------------------------------------------- o item, 16 x 16. Uma letra por pixel, ponto = vazio.
CORES = {"o": 0x1b1410, "s": 0x4a372a, "S": 0x6f5540, "g": 0xa9702c, "G": 0xe0b060, "l": 0xf7e3b4, "j": 0x2cb79c, "J": 0x9df5de, "k": 0x8d8378, "K": 0xb9b0a3}
ARMA = """
.............oo.
............oKJo
...........oGjKo
..........olGoo.
.........olGgo..
........oGGgo...
.......oSGgo....
......oSSso.....
.....oGSso......
....olGso.......
...olGgo........
..oGGgo.........
.okjgo..........
.oJko...........
..oo............
................
"""


def item():
    im = Image.new("RGBA", (16, 16))
    linhas = ARMA.strip("\n").split("\n")
    assert len(linhas) == 16 and all(len(l) == 16 for l in linhas), "ARMA precisa ter 16 linhas de 16 letras"
    for y, linha in enumerate(linhas):
        for x, c in enumerate(linha):
            if c != ".":
                im.putpixel((x, y), (*rgb(CORES[c]), 255))
    im.save(ROOT / "textures/item/bastao_arma.png")
    (ROOT / "models/item/bastao_arma.json").write_text(json.dumps({"parent": "minecraft:item/handheld", "textures": {"layer0": "fightingarts:item/bastao_arma"}}, indent=2) + "\n", encoding="utf-8")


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


def bastao(d, a, b, largura=3.2, ponta=True):
    """O bastao: um tubo claro com as duas pontas em jade."""
    n = math.hypot(b[0] - a[0], b[1] - a[1])
    ux, uy = (b[0] - a[0]) / n, (b[1] - a[1]) / n
    risco(d, a, b, largura, CLARO)
    px, py = -uy * largura * .22, ux * largura * .22
    risco(d, (a[0] + px, a[1] + py), (b[0] + px, b[1] + py), largura * .4, BRILHO)
    if ponta:
        for o, s in ((a, 1), (b, -1)):
            risco(d, o, (o[0] + ux * 3.4 * s, o[1] + uy * 3.4 * s), largura * 1.35, VIVO)


def pedra(d, x, y, r, cor=None, giro=.3):
    """Um bloco visto de frente, torto."""
    p = [(x + r * math.cos(giro + i * math.pi / 2) * 1.2, y + r * math.sin(giro + i * math.pi / 2) * 1.2) for i in range(4)]
    d.polygon(m(*[v for q in p for v in q]), fill=(*(cor or MEIO), 255))
    d.polygon(m(*p[2], *p[3], x, y), fill=(*BRILHO, 255))


def selo1(d):    # o mastro fincado e o giro em volta
    d.arc(m(2, 11, 30, 23), 20, 340, fill=(*VIVO, 255), width=int(2.8 * K))
    bastao(d, (16, 2), (16, 28), 3.6)
    d.arc(m(2, 11, 30, 23), 30, 150, fill=(*VIVO, 255), width=int(2.8 * K))
    d.polygon(m(25, 11, 31, 17, 23.5, 18.5), fill=(*VIVO, 255))


def selo2(d):    # quica no chao e volta
    for a, b in (((3, 5), (12, 25)), ((12, 25), (20, 9)), ((20, 9), (27, 25))):
        risco(d, a, b, 1.9, VIVO)
    risco(d, (4, 28), (28, 28), 2.6, MEIO)
    bastao(d, (12, 14), (29, 4), 3.6)


def selo3(d):    # a estaca abre em cima
    bastao(d, (16, 1), (16, 21), 4.4)
    for x, alto, lado in ((7, 9, -1), (25, 9, 1), (3.5, 5, -1), (28.5, 5, 1)):
        d.polygon(m(x - 2.6, 29, x + 2.6, 29, x + lado * 2.4, 29 - alto), fill=(*CLARO, 255))
    d.polygon(m(10, 21, 22, 21, 16, 29), fill=(*VIVO, 255))


def selo4(d):    # helice
    d.ellipse(m(2, 4, 30, 13), outline=(*VIVO, 255), width=int(1.8 * K))
    bastao(d, (3, 10.5), (29, 6.5), 3.4)
    risco(d, (16, 9), (16, 18), 2.4, BRILHO)
    d.polygon(m(10, 18, 22, 18, 16, 29), fill=(*CLARO, 255))


def selo5(d):    # o bloco rebatido
    pedra(d, 21, 11, 7.4, MEIO, .35)
    for y, x in ((16, 2), (21, 4), (26, 8)):
        risco(d, (x, y), (x + 9, y - 5), 1.9, VIVO)
    bastao(d, (4, 30), (17, 21), 3.4)


def tijolos(d, x0, y0, colunas, linhas, w, h):
    for j in range(linhas):
        for i in range(colunas):
            x, y = x0 + i * w + (w / 2 if j % 2 else 0), y0 + j * h
            d.rectangle(m(x + .5, y + .5, x + w - .5, y + h - .5), fill=(*(CLARO if (i + j) % 3 else BRILHO), 255))


def selo6(d):    # o paredao com a escada
    tijolos(d, 5, 3, 3, 5, 7, 5)
    for i in range(4):
        d.rectangle(m(3 + i * 6, 25 - i * 5, 29, 29.5 - i * 5) if i < 1 else m(3 + i * 6, 25 - i * 5, 9 + i * 6, 29), fill=(*VIVO, 255))
    for i in range(4):
        risco(d, (3 + i * 6, 25 - i * 5), (9 + i * 6, 25 - i * 5), 1.4, rgb(REALCE[4]))


def selo7(d):    # a coluna que tomba
    d.arc(m(-14, 3, 38, 55), 268, 318, fill=(*VIVO, 255), width=int(2.4 * K))
    bastao(d, (5, 29), (24, 9), 7.4)
    for x, y in ((29, 16), (30, 24), (22, 29)):
        pedra(d, x, y, 1.9, CLARO)


def torre(d):
    d.rectangle(m(10, 7, 22, 29), fill=(*CLARO, 255))
    for y in (12, 17.5, 23):
        risco(d, (10, y), (22, y), 1.2, MEIO)
    d.rectangle(m(8, 5, 24, 9), fill=(*BRILHO, 255))
    for x in (4.5, 27.5):
        risco(d, (x, 28), (x, 15), 2, VIVO)
        d.polygon(m(x - 3.3, 16, x + 3.3, 16, x, 10), fill=(*VIVO, 255))


def escudo(d):
    d.ellipse(m(4, 4, 28, 28), outline=(*VIVO, 255), width=int(1.7 * K))
    for i in range(6):
        w = i * math.tau / 6 + .3
        pedra(d, 16 + 11.5 * math.cos(w), 16 + 11.5 * math.sin(w), 3.3, CLARO, w)
    d.ellipse(m(11.5, 11.5, 20.5, 20.5), fill=(*BRILHO, 255))


def soltar(d):
    for i in range(6):
        w = i * math.tau / 6 + .3
        risco(d, (16 + 4 * math.cos(w), 16 + 4 * math.sin(w)), (16 + 9 * math.cos(w), 16 + 9 * math.sin(w)), 1.9, VIVO)
        pedra(d, 16 + 12.5 * math.cos(w), 16 + 12.5 * math.sin(w), 2.9, CLARO, w)


def anel(d):     # a Crosta vazia
    bastao(d, (5, 27), (27, 5), 3.4)
    d.ellipse(m(8, 8, 24, 24), outline=(*MEIO, 255), width=int(3 * K))


def emblema(d):  # aparece no canto da HUD e no titulo: a serra com o bastao atravessado
    d.polygon(m(2, 27, 12, 9, 17, 17, 21, 12, 30, 27), fill=(*MEIO, 255))
    d.polygon(m(12, 9, 17, 17, 14, 21, 10, 17), fill=(*BRILHO, 255))
    d.polygon(m(21, 12, 25, 19, 20, 18), fill=(*BRILHO, 255))
    bastao(d, (4, 25), (29, 4), 3.6)


def folha(desenhos, arquivo):
    alto = (len(desenhos) + 3) // 4 * 32
    folha = Image.new("RGBA", (128, alto))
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
    folha.save(ROOT / "textures/gui" / arquivo)
    return folha


def selos():
    folha((torre, escudo, soltar, anel), "bastao_extra.png")
    return folha((selo1, selo2, selo3, selo4, selo5, selo6, selo7, emblema), "bastao_seals.png").crop((96, 32, 128, 64))


# ---------------------------------------------------------------- a pele do bastao, lida por BastaoModel
def pele():
    """128 x 64. Cada faixa de 8 linhas e um gomo: uma linha por face do tubo, 2 pixels por unidade, o meio em x = 64.
    Faixas: 0 a luva do meio, 1 o gomo grosso, 2 o gomo fino, 3 as pontas. A faixa 4 tem a tampa."""
    sorte = np.random.default_rng(7)
    cor, luz = np.zeros((64, 128, 4), np.uint8), np.zeros((64, 128, 4), np.uint8)
    cor[..., 3] = 255
    face = np.array([.86, 1.0, 1.10, 1.0, .88, .76, .70, .76])

    def pinta(faixa, x0, x1, base, grao=.05):
        n = x1 - x0
        c = np.array(rgb(base), float)[None, None] * face[:, None, None] * (1 + sorte.normal(0, grao, (8, n)))[..., None]
        cor[faixa * 8:faixa * 8 + 8, x0:x1, :3] = np.clip(c, 0, 255)

    # a luva: couro escuro de terra com dois aneis de bronze e a veia de jade no meio
    pinta(0, 0, 128, 0x4a372a, .09)
    for x in range(64 - 7, 64 + 8, 3):
        for f in range(8):
            cor[f, x + (f % 2), :3] = cor[f, x + (f % 2), :3] * .66
    for x in (57, 69):
        pinta(0, x, x + 2, 0xc79a58)
    for f in range(8):
        for x in (63 + (f % 2), 64 - (f % 2)):
            cor[f, x] = (*rgb(REALCE[2]), 255)
            luz[f, x] = (*rgb(REALCE[3]), 255)
    # os gomos: bronze claro, com um friso a cada quatro unidades e a borda mais escura onde um sai do outro
    for faixa, base, friso in ((1, 0xd0a260, 0x8a5c28), (2, 0xe9cf96, 0xa9783c)):
        pinta(faixa, 0, 128, base)
        for x in range(0, 128, 8):
            pinta(faixa, x, x + 1, friso)
            for f in (1, 5):
                cor[faixa * 8 + f, min(127, x + 4), :3] = rgb(friso)
        for x in (118, 119, 120, 8, 9, 7):
            pinta(faixa, x, x + 1, 0x6b4722)
    # as pontas: pedra com um anel de jade e a quina de bronze
    pinta(3, 0, 128, 0x8d8378, .10)
    for x in (62, 65):
        pinta(3, x, x + 1, 0xc79a58)
    for x in (63, 64):
        for f in range(8):
            cor[24 + f, x] = (*rgb(REALCE[2] if f % 2 else REALCE[3]), 255)
            luz[24 + f, x] = (*rgb(REALCE[3]), 255)
    # a tampa
    for y in range(8):
        for x in range(8):
            r = math.hypot(x - 3.5, y - 3.5)
            c = REALCE[3] if r < 1.3 else REALCE[2] if r < 2.2 else 0xc79a58 if r < 3.1 else 0x6f655b
            cor[32 + y, x] = (*rgb(c), 255)
            if r < 2.2:
                luz[32 + y, x] = (*rgb(REALCE[3]), 255)
    (ROOT / "textures/entity").mkdir(parents=True, exist_ok=True)
    Image.fromarray(cor).save(ROOT / "textures/entity/bastao.png")
    Image.fromarray(luz).save(ROOT / "textures/entity/bastao_brilho.png")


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
    Image.fromarray(hud.style_sheet(FORMATO)).save(ROOT / "textures/gui/hud/bastao.png")


if __name__ == "__main__":
    item()
    pele()
    folha_hud(selos())
    print("arte escrita")
