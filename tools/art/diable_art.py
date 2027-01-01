#!/usr/bin/env python3
"""Desenhos do estilo Diable: folha da HUD, 7 selos das skills, emblema, o bife e o item.

    python tools/art/diable_art.py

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
REALCE = (0x1d0f0d, 0x622a17, 0xda7432, 0xfab466, 0xfff2d6)
METAL = (0x4a3410, 0xa87c34, 0xf0cf86)
# De qual estilo vem o formato do aro (santoryu, enxada, materia, kungfu, highwood ou esgrima). As cores sao sempre as suas.
FORMATO = "kungfu"

# ---------------------------------------------------------------- o item, 16 x 16. Uma letra por pixel, ponto = vazio.
# Sapato social preto engraxado, de bico fino, com a sola raspada em brasa.
CORES = {"o": 0x0c0b12, "k": 0x1d1c26, "K": 0x33323f, "w": 0x62627a, "W": 0xc9cfe6, "l": 0x4a3520, "r": 0xb52a0c, "f": 0xff7a1c, "y": 0xffd04a}
SAPATO = """
................
................
..ooooo.........
..oKwKko........
..okKwKko.......
..okKKkkoo......
..okkKkWkoo.....
..okkkWkKkoo....
..okkkkWkKKooo..
..okkkkkkKKwWKo.
..okkkkkkkkKKwKo
..ollllkkkkkkkko
..olll.oooolllo.
..oll....rffyro.
..yfr.....yf....
...y............
"""


def item():
    im = Image.new("RGBA", (16, 16))
    linhas = SAPATO.strip("\n").split("\n")
    assert len(linhas) == 16 and all(len(l) == 16 for l in linhas), "SAPATO precisa ter 16 linhas de 16 letras"
    for y, linha in enumerate(linhas):
        for x, c in enumerate(linha):
            if c != ".":
                im.putpixel((x, y), (*rgb(CORES[c]), 255))
    im.save(ROOT / "textures/item/diable_arma.png")
    (ROOT / "models/item/diable_arma.json").write_text(json.dumps({"parent": "minecraft:item/generated", "textures": {"layer0": "fightingarts:item/diable_arma"}}, indent=2) + "\n", encoding="utf-8")


# ---------------------------------------------------------------- selos: 8 quadros de 32 x 32. Os numeros abaixo vao de 0 a 32.
K = 8
CLARO, MEIO, BRILHO, VIVO, ESCURO = rgb(TOM[3]), rgb(TOM[2]), rgb(TOM[4]), rgb(REALCE[3]), rgb(TOM[0])


def m(*p):
    return [v * K for v in p]


def risco(d, a, b, largura, cor):
    d.line(m(*a, *b), fill=(*cor, 255), width=int(largura * K))


VERMELHO, AZUL, GELO, NEVE = rgb(0xc9260c), rgb(0x3a78ff), rgb(0x9fe0ff), (255, 255, 255)
COURO, BRILHO_COURO = rgb(0x2b2a36), rgb(0x6c6c86)


def forma(d, cor, *p):
    d.polygon(m(*[v for q in p for v in q]), fill=(*cor, 255))


def perna(d, a, b, largura=5.5, ponta=(1, 0), pe=7, cor=COURO, sola=BRILHO):
    """Uma perna de calca social de a (quadril) ate b (calcanhar), com o sapato apontado para ponta."""
    risco(d, a, b, largura, cor)
    r = largura / 2
    d.ellipse(m(b[0] - r, b[1] - r, b[0] + r, b[1] + r), fill=(*cor, 255))
    bico = (b[0] + ponta[0] * pe, b[1] + ponta[1] * pe)
    risco(d, b, bico, largura * .78, cor)
    q = largura * .39
    d.ellipse(m(bico[0] - q, bico[1] - q, bico[0] + q, bico[1] + q), fill=(*cor, 255))


def chama(d, x, y, alto, largura, cores=None, torto=0.0):
    """Uma chama de tres camadas com o pe em x, y."""
    for k, cor in zip((1, .68, .36), cores or (MEIO, CLARO, BRILHO)):
        w, h = largura * k / 2, alto * k
        forma(d, cor, (x - w, y - h * .22), (x - w * .9, y - h * .50), (x - w * .25 + torto * k, y - h * .72), (x + torto * 2 * k, y - h), (x + w * .45 + torto * k, y - h * .62), (x + w, y - h * .40), (x + w * .85, y - h * .12), (x + w * .3, y), (x - w * .5, y))


def selo1(d):    # Mouton Shot: o pe de lado, que estoura na ponta
    for w in (-52, -18, 18, 52):
        c, s = math.cos(math.radians(w)), math.sin(math.radians(w))
        risco(d, (22 + 3.5 * c, 15 + 3.5 * s), (22 + 9 * c, 15 + 9 * s), 2.6, BRILHO if abs(w) < 20 else CLARO)
    perna(d, (1, 17), (18, 15), 7, (0, -1), 6.5)
    for y in (6, 27):
        risco(d, (3, y), (12, y), 1.8, VIVO)


def selo2(d):    # Concasse: o calcanhar que desce e racha o chao
    perna(d, (17, 0), (17, 17), 7.5, (1, .12), 7)
    forma(d, BRILHO, (4, 22), (12, 25), (17, 21), (22, 25), (30, 21), (24, 30), (17, 27), (9, 31))
    forma(d, MEIO, (8, 25), (13, 27), (17, 24.5), (21, 27), (25, 25), (21, 29), (17, 26.5), (12, 29.5))
    for x in (5, 28):
        risco(d, (x, 4), (x, 15), 1.8, VIVO)


def selo3(d):    # Extra Hachis: um leque de pernas
    for i, (w, cor) in enumerate(((-46, MEIO), (46, MEIO), (-24, CLARO), (24, CLARO), (0, COURO))):
        c, s = math.cos(math.radians(w)), math.sin(math.radians(w))
        a, b = (2 + 2 * c, 16 + 2 * s), (2 + 22 * c, 16 + 22 * s)
        perna(d, a, b, 4.6 if i < 4 else 6, (-s, c) if w < 0 else (s, -c) if w > 0 else (0, -1), 4.5, cor)
    for w in (-34, -12, 12, 34):
        c, s = math.cos(math.radians(w)), math.sin(math.radians(w))
        risco(d, (26 + 0 * c, 16 + 28 * s * .8), (30, 16 + 32 * s * .8), 1.8, BRILHO)


def selo4(d):    # Sky Walk: o pe pisa no ar
    perna(d, (10, 0), (14, 13), 6.5, (1, .2), 7)
    for i, (r, cor) in enumerate(((12, BRILHO), (8.5, CLARO), (5, VIVO))):
        y = 20 + i * 4.2
        d.ellipse(m(17 - r, y - r * .26, 17 + r, y + r * .26), outline=(*cor, 255), width=int(2.1 * K))


def selo5(d):    # Party Table: o tornado de fogo
    for i, (y, r, cor) in enumerate(((27, 4, BRILHO), (21.5, 6.5, CLARO), (15.5, 9.5, MEIO), (8.5, 13, VERMELHO))):
        d.ellipse(m(16 - r, y - r * .34, 16 + r, y + r * .34), outline=(*cor, 255), width=int(3.1 * K))
    chama(d, 7, 9, 8, 6, torto=-1)
    chama(d, 25, 9, 8, 6, torto=1)
    chama(d, 16, 7, 7, 6)


def selo6(d):    # Pedalada: a roda, e a grelha no meio
    d.ellipse(m(3, 3, 29, 29), outline=(*MEIO, 255), width=int(3.6 * K))
    d.arc(m(3, 3, 29, 29), 190, 330, fill=(*BRILHO, 255), width=int(3.6 * K))
    for i in (-1, 0, 1):
        risco(d, (10.5 + i * 4.4 - 1, 21 + i), (16.5 + i * 4.4 + 1, 11 + i), 2.5, CLARO if i else BRILHO)
    for w in (100, 220, 340):
        c, s = math.cos(math.radians(w)), math.sin(math.radians(w))
        forma(d, VIVO, (16 + 15.5 * c, 16 + 15.5 * s), (16 + 9.5 * c, 16 + 9.5 * s), (16 + 13 * math.cos(math.radians(w + 30)), 16 + 13 * math.sin(math.radians(w + 30))))


def selo7(d):    # Ifrit Jambe: a perna no fogo azul
    chama(d, 16, 31, 30, 27, (AZUL, GELO, NEVE))
    perna(d, (9, 30), (15, 17), 5.6, (.75, -.66), 9)
    risco(d, (17.5, 15), (21, 12), 1.6, GELO)


def emblema(d):  # O cartaz dele: a perna levantada pegando fogo
    chama(d, 20, 24, 23, 19)
    perna(d, (10, 31), (10, 13), 6, (0, 0), 0)
    perna(d, (10, 13), (21, 15), 5.6, (.3, 1), 7)
    risco(d, (22, 15), (24, 22), 1.8, BRILHO)


def bife():
    """O ponto da carne na HUD: 4 quadros de 32 x 32. Cru, mal passado, ao ponto, bem passado."""
    folha = Image.new("RGBA", (128, 32))
    tons = ((0x5a5560, 0x77727e, 0x9a95a0, 0x8b8791), (0xa3232c, 0xe0525a, 0xf6b0a4, 0xf4e2cf), (0x7a3518, 0xb8612c, 0xe0976a, 0xf2d6a8), (0x3d1a0c, 0x74391a, 0xffa935, 0xffe27a))
    for i, (escuro, meio, claro, gordura) in enumerate(tons):
        g = Image.new("RGBA", (32 * K, 32 * K))
        d = ImageDraw.Draw(g)
        corpo = ((5, 17), (6, 10), (12, 6), (20, 6), (27, 10), (28, 17), (24, 23), (17, 24), (13, 27), (7, 25))
        forma(d, rgb(gordura), *corpo)
        forma(d, rgb(meio), *[(16.5 + (x - 16.5) * .82, 16 + (y - 16) * .80) for x, y in corpo])
        d.ellipse(m(19, 11, 24, 16), fill=(*rgb(gordura), 255))
        for j in range(i):
            risco(d, (9 + j * 4.5, 20.5), (14 + j * 4.5, 10.5), 2, rgb(escuro))
        if i == 3:
            chama(d, 8, 9, 8, 6)
            chama(d, 25, 10, 8, 6)
        a = np.array(g.resize((32, 32), Image.BOX))
        a[..., 3] = np.where(a[..., 3] > 110, 255, 0)
        contorno(a)
        folha.paste(Image.fromarray(a), (i * 32, 0))
    folha.save(ROOT / "textures/gui/diable_steak.png")


def inferno():
    """Hell Memories na HUD: o corpo de bracos abertos dentro do fogo. Quadro 0 recarregando, 1 pronto."""
    folha = Image.new("RGBA", (64, 32))
    for i in range(2):
        g = Image.new("RGBA", (32 * K, 32 * K))
        d = ImageDraw.Draw(g)
        chama(d, 16, 31, 31, 30)
        preto = rgb(0x1d0f0d)
        d.ellipse(m(13, 7, 19, 13), fill=(*preto, 255))
        for a, b, w in (((16, 14), (16, 21), 5), ((16, 15), (7, 11), 2.6), ((16, 15), (25, 11), 2.6), ((16, 21), (10, 29), 3), ((16, 21), (22, 29), 3)):
            risco(d, a, b, w, preto)
        a = np.array(g.resize((32, 32), Image.BOX))
        a[..., 3] = np.where(a[..., 3] > 110, 255, 0)
        if i == 0:
            cinza = a[..., :3].mean(axis=2, keepdims=True)
            a[..., :3] = (cinza * .62 + a[..., :3] * .10).astype(np.uint8)
        contorno(a)
        folha.paste(Image.fromarray(a), (i * 32, 0))
    folha.save(ROOT / "textures/gui/diable_hell.png")


def contorno(a):
    cheio = a[..., 3] > 0
    borda = np.zeros_like(cheio)
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        borda |= np.pad(cheio, 1)[1 - dy:33 - dy, 1 - dx:33 - dx]
    a[borda & ~cheio] = (*ESCURO, 255)


def selos():
    folha = Image.new("RGBA", (128, 64))
    for i, desenho in enumerate((selo1, selo2, selo3, selo4, selo5, selo6, selo7, emblema)):
        grande = Image.new("RGBA", (32 * K, 32 * K))
        desenho(ImageDraw.Draw(grande))
        a = np.array(grande.resize((32, 32), Image.BOX))
        a[..., 3] = np.where(a[..., 3] > 110, 255, 0)
        contorno(a)
        folha.paste(Image.fromarray(a), (i % 4 * 32, i // 4 * 32))
    folha.save(ROOT / "textures/gui/diable_seals.png")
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
    Image.fromarray(hud.style_sheet(FORMATO)).save(ROOT / "textures/gui/hud/diable.png")


if __name__ == "__main__":
    item()
    bife()
    inferno()
    folha_hud(selos())
    print("arte escrita")
