#!/usr/bin/env python3
"""Desenhos do estilo Nunchaku: folha da HUD, 7 selos das skills, emblema e o item.

    python tools/art/nunchaku_art.py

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
REALCE = (0x071719, 0x0e4b43, 0x3ab69a, 0x81e9cb, 0xe3fff5)
METAL = (0x4a3410, 0xa87c34, 0xf0cf86)
# De qual estilo vem o formato do aro (santoryu, enxada, materia, kungfu, highwood ou esgrima). As cores sao sempre as suas.
FORMATO = "esgrima"

# ---------------------------------------------------------------- o item, 16 x 16: dois bastoes e a corrente
EBANO = (0x1b1219, 0x38242c, 0x5c3c42, 0x8a5f58)
PRATA = (0x5a667c, 0x9fb0c6, 0xe0ebf6)


def item():
    im = Image.new("RGBA", (16, 16))
    ponto = lambda x, y, c: im.putpixel((x, y), (*rgb(c), 255))
    # O da mao, na diagonal. O outro pende da corrente.
    for i in range(8):
        x, y = 1 + i, 14 - i
        ponta = i > 5
        ponto(x, y, PRATA[1] if ponta else EBANO[2])
        ponto(x, y - 1, PRATA[2] if ponta else EBANO[3])
        ponto(x + 1, y, PRATA[0] if ponta else EBANO[1])
    for x, y, c in ((9, 5, 2), (10, 5, 0), (10, 4, 2), (11, 3, 1), (12, 3, 2), (13, 4, 1), (13, 5, 2)):
        ponto(x, y, PRATA[c])
    for y in range(6, 15):
        ponta = y < 8
        for x, c in ((12, 2), (13, 1), (14, 0)):
            ponto(x, y, PRATA[c] if ponta else EBANO[1 + c])
    for x, y in ((3, 12), (4, 12), (12, 11), (13, 11), (14, 11)):      # a fita clara de cada bastao
        ponto(x, y, TOM[3])
    a = np.array(im)
    cheio = a[..., 3] > 0
    borda = np.zeros_like(cheio)
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        borda |= np.pad(cheio, 1)[1 - dy:17 - dy, 1 - dx:17 - dx]
    a[borda & ~cheio] = (*rgb(0x14131f), 255)
    Image.fromarray(a).save(ROOT / "textures/item/nunchaku_arma.png")
    (ROOT / "models/item/nunchaku_arma.json").write_text(json.dumps({"parent": "minecraft:item/handheld", "textures": {"layer0": "fightingarts:item/nunchaku_arma"}}, indent=2) + "\n", encoding="utf-8")


def pele():
    """A textura dos bastoes em 3D, 64 x 32. Linhas 0 a 7: o lado do bastao, da ponta de fora ate a corrente. 8 a 15: tampa e elo. 16 a 31: o rastro."""
    r = np.random.default_rng(7)
    a = np.zeros((32, 64, 4), np.uint8)
    for x in range(64):
        for y in range(8):
            veio = .5 + .5 * math.sin(x * .42 + 2.1 * math.sin(x * .11 + y)) * (.6 + .4 * math.sin(y * 2.3))
            n = min(3, int(veio * 2.4 + r.random() * .9))
            c = EBANO[n]
            if x < 3 or x in (40, 41):                                  # aneis entalhados
                c = EBANO[0] if x in (2, 40) else EBANO[3]
            if 26 <= x < 34:                                            # a fita clara, com a trama
                c = TOM[3] if (x + y) % 3 else TOM[2]
                if x in (26, 33):
                    c = REALCE[2]
            if x >= 54:                                                 # o anel de metal que segura a corrente
                c = PRATA[2] if x == 55 else PRATA[0] if x in (54, 63) else PRATA[1]
            a[y, x] = (*rgb(c), 255)
    for y in range(8, 16):
        for x in range(64):
            d = math.hypot(x - 3.5, y - 11.5)
            c = EBANO[3 if int(d) % 2 else 1] if x < 8 else PRATA[2 if (x + y) % 5 == 0 else 1 if x % 8 < 5 else 0]
            a[y, x] = (*rgb(c), 255)
    # Rastro: x = do mais novo para o mais velho, y = da ponta do bastao para a corrente. Faixas duras, como nos outros efeitos.
    for y in range(16, 32):
        v = (y - 16) / 15
        for x in range(64):
            u = x / 63
            forca = (1 - u) ** 1.3 * (1 - .55 * v)
            fio = v < .12 or abs(v - .34) < .05 and u < .8 or abs(v - .62) < .04 and u < .55
            alfa = 0 if forca < .07 + .10 * r.random() else 255 if fio and forca > .18 else 150 if forca > .45 else 96 if forca > .22 else 48
            a[y, x] = (255, 255, 255, alfa)
    (ROOT / "textures/entity").mkdir(parents=True, exist_ok=True)
    Image.fromarray(a).save(ROOT / "textures/entity/nunchaku.png")


# ---------------------------------------------------------------- selos: 8 quadros de 32 x 32. Os numeros abaixo vao de 0 a 32.
K = 8
CLARO, MEIO, BRILHO, VIVO, ESCURO = rgb(TOM[3]), rgb(TOM[2]), rgb(TOM[4]), rgb(REALCE[3]), rgb(TOM[0])


def m(*p):
    return [v * K for v in p]


def risco(d, a, b, largura, cor):
    d.line(m(*a, *b), fill=(*cor, 255), width=int(largura * K))


PAU = rgb(0xa9785f)


def bastao(d, a, b, largura=4, cor=None):
    risco(d, a, b, largura, cor or PAU)
    n = math.hypot(b[0] - a[0], b[1] - a[1])
    u = ((b[0] - a[0]) / n, (b[1] - a[1]) / n)
    risco(d, (b[0] - u[0] * 2.6, b[1] - u[1] * 2.6), b, largura, BRILHO)


def fantasma(d, x, y, r, cor, olhos=True):
    d.pieslice(m(x - r, y - r, x + r, y + r), 180, 360, fill=(*cor, 255))
    d.rectangle(m(x - r, y - .2, x + r, y + r), fill=(*cor, 255))
    for i in (-1, 0, 1):
        d.pieslice(m(x + (i - .5) * r * .667, y + r * .6, x + (i + .5) * r * .667, y + r * 1.45), 0, 180, fill=(*cor, 255))
    if olhos:
        for i in (-1, 1):
            d.ellipse(m(x + i * r * .42 - r * .2, y - r * .25, x + i * r * .42 + r * .2, y + r * .3), fill=(*ESCURO, 255))


def selo1(d):    # moinho
    d.arc(m(3, 3, 29, 29), 20, 300, fill=(*CLARO, 255), width=int(3 * K))
    d.polygon(m(15, 0, 15, 10, 23, 5), fill=(*CLARO, 255))
    bastao(d, (22, 24), (13, 13), 4.4)


def selo2(d):    # ciclone
    for y, w, cor in ((7, 13, BRILHO), (14, 10, CLARO), (20.5, 6.5, CLARO), (26, 3.5, MEIO)):
        d.ellipse(m(16 - w, y - 3.4, 16 + w, y + 3.4), outline=(*cor, 255), width=int(2.5 * K))


def selo3(d):    # pisao
    d.ellipse(m(2, 20, 30, 31), outline=(*VIVO, 255), width=int(2.4 * K))
    d.rectangle(m(11, 2, 19, 18), fill=(*CLARO, 255))
    d.rectangle(m(11, 17, 25, 24), fill=(*BRILHO, 255))


def selo4(d):    # helicoptero
    d.ellipse(m(2, 4, 30, 13), outline=(*CLARO, 255), width=int(2.3 * K))
    bastao(d, (16, 9), (29, 8), 3.6)
    risco(d, (16, 9), (16, 18), 2.6, PAU)
    d.polygon(m(16, 18, 9, 26, 23, 26), fill=(*VIVO, 255))


def selo5(d):    # minhoca
    d.ellipse(m(2, 23, 20, 31), fill=(*rgb(REALCE[1]), 255))
    d.arc(m(7, 5, 27, 45), 180, 300, fill=(*VIVO, 255), width=int(6.5 * K))
    d.ellipse(m(16, 3, 30, 17), fill=(*VIVO, 255))
    d.polygon(m(31, 6, 31, 19, 21, 12), fill=(*ESCURO, 255))
    for y in (7.5, 14):
        d.polygon(m(25, y - 1.5, 30, y - 1.5, 27.5, y + 2.5), fill=(*BRILHO, 255))


def selo6(d):    # clones
    fantasma(d, 9, 15, 7, MEIO)
    fantasma(d, 23, 15, 7, MEIO)
    fantasma(d, 16, 16, 9, BRILHO)


def selo7(d):    # o ultimo elo
    d.ellipse(m(9, 9, 23, 23), fill=(*rgb(REALCE[1]), 255))
    d.ellipse(m(9, 9, 23, 23), outline=(*VIVO, 255), width=int(2 * K))
    bastao(d, (3, 29), (12, 16), 6, CLARO)
    bastao(d, (29, 3), (20, 16), 6, CLARO)
    d.arc(m(10, 10, 22, 22), 200, 340, fill=(*BRILHO, 255), width=int(2.6 * K))


def emblema(d):  # dois elos presos um no outro, com a chama de uma alma dentro. Aparece no canto da HUD e no titulo
    d.ellipse(m(2, 9, 20, 27), outline=(*CLARO, 255), width=int(3.2 * K))
    d.ellipse(m(12, 9, 30, 27), outline=(*rgb(METAL[2]), 255), width=int(3.2 * K))
    d.arc(m(2, 9, 20, 27), 300, 360, fill=(*CLARO, 255), width=int(3.2 * K))
    d.polygon(m(16, 1, 20, 9, 18.5, 13, 13.5, 13, 12, 9), fill=(*VIVO, 255))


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
    folha.save(ROOT / "textures/gui/nunchaku_seals.png")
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
    Image.fromarray(hud.style_sheet(FORMATO)).save(ROOT / "textures/gui/hud/nunchaku.png")


if __name__ == "__main__":
    item()
    pele()
    folha_hud(selos())
    print("arte escrita")
