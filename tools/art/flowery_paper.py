#!/usr/bin/env python3
"""O cenario de papelao do Flowery: textures/fx/paper.png e client/Paper.java.

    python3 tools/art/flowery_paper.py

Cada peca tem a frente pintada na metade esquerda da folha e o papelao cru do verso na metade direita, no mesmo lugar.
"""
import math
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw

RAIZ = Path(__file__).resolve().parents[2]
L, A = 512, 512
CREME, PAPEL, ESCURO = (250, 244, 228), (196, 150, 98), (150, 108, 66)
PECAS = []


def peca(nome, w, h, desenho, borda=2):
    """Pinta a frente, poe a borda creme de quem recortou com tesoura e faz o verso com as ondas do papelao."""
    im = Image.new("RGBA", (w, h))
    desenho(ImageDraw.Draw(im), im)
    a = np.array(im)
    a[..., 3] = np.where(a[..., 3] > 110, 255, 0)
    cheio = a[..., 3] > 0
    p = cheio.copy()
    for _ in range(borda):
        q = p.copy()
        q[1:] |= p[:-1]; q[:-1] |= p[1:]; q[:, 1:] |= p[:, :-1]; q[:, :-1] |= p[:, 1:]
        p = q
    a[p & ~cheio] = (*CREME, 255)
    r = np.random.RandomState(sum(map(ord, nome)))
    v = np.zeros_like(a)
    for x in range(w):
        onda = x % 4
        c = np.array(PAPEL, float) * (1.06 if onda == 0 else .93 if onda == 2 else 1)
        v[:, x, :3] = np.clip(c + r.randint(-5, 6, (h, 1)), 0, 255)
    v[..., 3] = np.where(p, 255, 0)
    fora = ~p
    beira = np.zeros_like(p)
    beira[1:] |= fora[:-1]; beira[:-1] |= fora[1:]; beira[:, 1:] |= fora[:, :-1]; beira[:, :-1] |= fora[:, 1:]
    v[beira & p, :3] = ESCURO
    PECAS.append((nome, Image.fromarray(a), Image.fromarray(v)))


def martelo(d, im):
    d.rectangle([27, 44, 35, 99], fill=(150, 96, 52)); d.line([29, 46, 29, 98], fill=(186, 130, 76), width=2)
    d.rounded_rectangle([4, 5, 58, 44], 6, fill=(226, 58, 50)); d.rectangle([4, 19, 58, 28], fill=(255, 210, 84))
    d.rectangle([4, 9, 12, 41], fill=(160, 30, 40)); d.rectangle([50, 9, 58, 41], fill=(160, 30, 40)); d.rectangle([16, 9, 42, 12], fill=(255, 140, 120))


def espadona(d, im):
    d.polygon([(20, 2), (32, 17), (32, 94), (8, 94), (8, 17)], fill=(198, 214, 236)); d.polygon([(20, 2), (32, 17), (32, 94), (20, 94)], fill=(140, 160, 196))
    d.line([13, 19, 13, 90], fill=(255, 255, 255), width=2); d.rectangle([2, 94, 38, 101], fill=(246, 190, 60)); d.rectangle([15, 101, 25, 119], fill=(120, 60, 44)); d.ellipse([13, 115, 27, 125], fill=(246, 190, 60))


def parede(d, im):
    d.rectangle([2, 2, 97, 63], fill=(128, 126, 130)); r = np.random.RandomState(2)
    for y in range(8, 62, 11):
        o = ((y - 8) // 11 % 2) * 9
        for x in range(2 - o, 98, 18):
            c = int(r.randint(104, 164)); a, b = max(2, x + 1), min(97, x + 16)
            if b - a < 2: continue
            d.rectangle([a, y + 1, b, min(63, y + 9)], fill=(c, c, c + 5)); d.line([a, y + 1, b, y + 1], fill=(c + 26, c + 26, c + 30)); d.line([a, min(63, y + 9), b, min(63, y + 9)], fill=(c - 26, c - 26, c - 20))
    for x in range(2, 98, 16): d.rectangle([x + 10, 2, x + 15, 8], fill=(0, 0, 0, 0))
    for x, y in ((14, 30), (62, 20), (80, 44)): d.line([x, y, x + 4, y + 6, x + 1, y + 11], fill=(70, 68, 76), width=1)


def furada(d, im):
    parede(d, im)
    # O contorno de quem passou voando: cabeca, tronco, um pe na frente e os bracos abertos.
    v = (0, 0, 0, 0)
    d.rectangle([40, 10, 56, 25], fill=v); d.rectangle([38, 25, 58, 45], fill=v)
    d.polygon([(40, 26), (25, 12), (18, 19), (38, 38)], fill=v); d.polygon([(56, 26), (73, 13), (79, 20), (57, 38)], fill=v)
    d.polygon([(38, 43), (49, 45), (40, 62), (27, 58)], fill=v); d.polygon([(47, 45), (58, 43), (74, 54), (66, 62)], fill=v)

def nuvem(d, im):
    for b in ((3, 22, 37, 50), (21, 6, 59, 46), (47, 14, 85, 48), (67, 24, 98, 50)): d.ellipse(b, fill=(246, 250, 255))
    d.rectangle([17, 38, 86, 50], fill=(214, 226, 244))
    for b in ((27, 12, 45, 26), (52, 19, 66, 30)): d.ellipse(b, fill=(255, 255, 255))


def placa(trincas):
    def f(d, im):
        d.rounded_rectangle([3, 3, 91, 58], 6, fill=(255, 206, 64)); d.rounded_rectangle([7, 7, 87, 54], 4, fill=(160, 30, 42))
        # Um coracao e o infinito, sem nenhuma letra: serve em qualquer idioma.
        for i in range(160):
            a = i * math.tau / 160; k = 1 + math.sin(a) ** 2; x, y = 47 + 31 * math.cos(a) / k, 32 + 34 * math.sin(a) * math.cos(a) / k
            d.ellipse([x - 3, y - 3, x + 3, y + 3], fill=(255, 240, 190))
        for x in (14, 80): d.polygon([(x, 20), (x - 4, 14), (x - 2, 11), (x, 13), (x + 2, 11), (x + 4, 14)], fill=(255, 120, 120))
        r = np.random.RandomState(6)
        for c in range(trincas):
            x, y = 16 + c * 18, 4
            for _ in range(7):
                a, b = x + r.randint(-8, 9), y + r.randint(6, 11)
                d.line([x, y, a, b], fill=(0, 0, 0, 0), width=2); x, y = a, b
    return f


def sol(d, im):
    for i in range(12):
        a = i * math.tau / 12; d.polygon([(40 + 27 * math.cos(a - .13), 40 + 27 * math.sin(a - .13)), (40 + 38 * math.cos(a), 40 + 38 * math.sin(a)), (40 + 27 * math.cos(a + .13), 40 + 27 * math.sin(a + .13))], fill=(246, 150, 52))
    d.ellipse([12, 12, 68, 68], fill=(255, 206, 76)); d.ellipse([18, 18, 62, 62], fill=(255, 232, 140))
    for y in (45, 51, 57): d.rectangle([20, y, 60, y + 2], fill=(246, 160, 66))
    d.ellipse([24, 22, 36, 30], fill=(255, 250, 220))


def cortina(d, im):
    for x in range(2, 52, 10):
        d.rectangle([x, 0, x + 9, 127], fill=(170, 26, 40) if (x // 10) % 2 else (212, 44, 52)); d.line([x + 2, 12, x + 2, 127], fill=(236, 92, 88) if (x // 10) % 2 == 0 else (190, 40, 50))
    d.rectangle([2, 2, 51, 11], fill=(240, 190, 70)); d.rectangle([2, 9, 51, 11], fill=(196, 134, 40))


def montes(c1, c2, c3, seed):
    def f(d, im):
        w, h = im.size
        r = np.random.RandomState(seed); x = 0; pts = [(0, h)]
        while x < w:
            q = r.randint(10, 24); y = r.randint(8, h - 24); pts += [(x, y), (x + q, y)]; x += q
        pts += [(w, pts[-1][1]), (w, h)]
        d.polygon(pts, fill=c1)
        for i in range(1, len(pts) - 2, 2): d.rectangle([pts[i][0], pts[i][1], min(w, pts[i + 1][0]), pts[i][1] + 3], fill=c3)
        d.rectangle([0, h - 15, w, h], fill=c2)
        for i in range(14): x = r.randint(4, w - 8); d.rectangle([x, h - 22 - r.randint(0, 14), x + 4, h - 15], fill=c2)
    return f


def etiqueta(d, im):
    d.rounded_rectangle([3, 3, 92, 24], 5, fill=(255, 206, 64)); d.rounded_rectangle([5, 5, 90, 22], 4, fill=(60, 30, 24))


def flor(n):
    def f(d, im):
        for i in range(5):
            a = i * math.tau / 5 - math.pi / 2; x, y = 16 + 7.6 * math.cos(a), 16 + 7.6 * math.sin(a); vivo = i < n
            d.ellipse([x - 5, y - 5, x + 5, y + 5], fill=(255, 206, 64) if vivo else (104, 92, 84)); d.ellipse([x - 3, y - 3.5, x + 1.5, y + 1], fill=(255, 236, 150) if vivo else (128, 116, 106))
        d.ellipse([11, 11, 21, 21], fill=(150, 88, 34) if n else (78, 66, 60)); d.ellipse([13, 12, 17, 16], fill=(206, 140, 66) if n else (100, 88, 80))
    return f


def caco(seed, c):
    def f(d, im):
        r = np.random.RandomState(seed); d.polygon([(8 + (4 + 3 * r.rand()) * math.cos(a), 8 + (4 + 3 * r.rand()) * math.sin(a)) for a in np.linspace(0, 5.3, 5)], fill=c)
    return f


peca("HAMMER", 62, 104, martelo)
peca("BLADE", 40, 128, espadona)
peca("WALL", 100, 66, parede)
peca("HOLED", 100, 66, furada)
peca("CLOUD", 102, 56, nuvem)
for i in range(5): peca(f"SIGN_{i}", 95, 62, placa(i))
peca("SUN", 80, 80, sol)
peca("CURTAIN", 54, 130, cortina, 1)
peca("FAR", 200, 84, montes((96, 52, 110), (70, 36, 88), (132, 78, 140), 3), 1)
peca("NEAR", 200, 64, montes((214, 104, 70), (176, 76, 62), (246, 150, 90), 7), 1)
peca("TAG", 96, 28, etiqueta, 2)
for i in range(6): peca(f"FLOWER_{i}", 32, 32, flor(i), 1)
for i, c in enumerate(((128, 126, 134), (196, 150, 98), (226, 58, 50), (255, 206, 64))): peca(f"SCRAP_{i}", 16, 16, caco(i + 4, c), 1)
branco = Image.new("RGBA", (8, 8), (255, 255, 255, 255))
PECAS.append(("WHITE", branco, branco))

folha = Image.new("RGBA", (L * 2, A))
x = y = alto = 0
linhas = []
for nome, frente, verso in sorted(PECAS, key=lambda p: -p[1].size[1]):
    w, h = frente.size
    if x + w + 2 > L: x, y, alto = 0, y + alto + 2, 0
    assert y + h <= A, "a folha encheu"
    folha.paste(frente, (x, y)); folha.paste(verso, (x + L, y))
    linhas.append((nome, x, y, w, h)); x += w + 2; alto = max(alto, h)
folha.save(RAIZ / "src/main/resources/assets/fightingarts/textures/fx/paper.png", optimize=True)
ordem = {p[0]: i for i, p in enumerate(PECAS)}
linhas.sort(key=lambda l: ordem[l[0]])
java = "package fightingarts.client;\n\n/** Pecas de papelao de paper.png. Escrito por tools/art/flowery_paper.py. */\nenum Paper {\n" + ",\n".join(f"    {n}({a}, {b}, {c}, {d})" for n, a, b, c, d in linhas) + """;

    static final float WIDTH = %d, HEIGHT = %d;
    final int x, y, w, h;

    Paper(int x, int y, int w, int h) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
    }

    /** Largura para cada bloco de altura. */
    float ratio() { return (float) w / h; }

    static Paper sign(int cracks) { return values()[SIGN_0.ordinal() + Math.clamp(cracks, 0, 4)]; }

    static Paper flower(int petals) { return values()[FLOWER_0.ordinal() + Math.clamp(petals, 0, 5)]; }

    static Paper scrap(int n) { return values()[SCRAP_0.ordinal() + Math.floorMod(n, 4)]; }
}
""" % (L * 2, A)
(RAIZ / "src/main/java/fightingarts/client/Paper.java").write_text(java, encoding="utf-8")
print("papelao escrito", len(PECAS), "pecas, altura usada", y + alto)
