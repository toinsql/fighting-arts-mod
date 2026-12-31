#!/usr/bin/env python3
"""Desenha os clipes de um estilo em imagens, sem abrir o jogo.

    python tools/estilos/ver_poses.py lancaderaio                 todos os golpes, skills e entradas
    python tools/estilos/ver_poses.py lancaderaio hit1 skill2     so estes
    python tools/estilos/ver_poses.py lancaderaio hit1 --passo 0.05

Saida: build/poses/<id>/<clipe>.png. Cada coluna e um instante. Linhas: de frente, de lado (olhando para a direita da imagem),
de cima e o que o jogador ve em primeira pessoa. Verde = braco direito. Azul = braco esquerdo. Vermelho = ponta da arma.
"""
import json
import sys
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw
import animar

M = animar.so_motor()
RECURSOS = animar.RAIZ / "src/main/resources/assets/fightingarts"
W, H = 190, 210
LINHA = 17.5
# osso: caixa (de, ate) no corpo parado, cor
CORPO = {"head": ((-4, 24, -4), (4, 32, 4), (222, 184, 150)), "torso": ((-4, 12, -2), (4, 24, 2), (120, 124, 138)), "right_arm": ((4, 12, -2), (8, 24, 2), (96, 178, 104)),
         "left_arm": ((-8, 12, -2), (-4, 24, 2), (88, 138, 214)), "right_leg": ((.1, 0, -2), (4, 12, 2), (84, 88, 104)), "left_leg": ((-4, 0, -2), (-.1, 12, 2), (62, 66, 82))}


def valor(faixa, t):
    if faixa is None:
        return np.zeros(3)
    ks = sorted((float(k), v) for k, v in faixa.items())
    if t <= ks[0][0]:
        return np.array(ks[0][1], float)
    for (a, x), (b, y) in zip(ks, ks[1:]):
        if a <= t <= b:
            f = (t - a) / max(1e-9, b - a)
            return np.array(x, float) * (1 - f) + np.array(y, float) * f
    return np.array(ks[-1][1], float)


def dentro(trechos, t):
    return any(a <= t < b for a, b in zip(trechos[::2], trechos[1::2]))


def espada(r, o, boca=0):
    return [((r, o), np.array((0, 0, -boca), float), (-.55, -.55, -3), (.55, .55, 3), (120, 84, 54)), ((r, o), np.array((0, 0, -boca), float), (-.3, -.9, -LINHA + 3), (.3, .9, -3), (196, 204, 216)),
            ((r, o), np.array((0, 0, -boca), float), (-.35, -.8, -LINHA), (.35, .8, -LINHA + 3), (226, 70, 60))]


def caixas(nome, clipe, t, rig, tempo, sempre=False):
    for g in rig["groups"]:
        M["BIND"][g["name"]] = (g["parent"], np.array(g["origin"], float), np.array(g["rotation"], float))
    ossos = clipe["bones"]
    mundo = M["world"]({b: (valor(v.get("rotation"), t), valor(v.get("position"), t)) for b, v in ossos.items()})
    fp = nome.startswith("fp_")
    saida = []
    for osso, (a, b, cor) in CORPO.items():
        if fp and not osso.endswith("arm"):
            continue
        saida.append((mundo[osso], M["BIND"][osso][1], a, b, cor))
    if sempre:                  # a espada mora na bainha, que fica na mao esquerda
        tempo = tempo or {}
        fora = dentro(tempo.get("out", []), t)
        na_mao = dentro(tempo.get("see" if fp else "hand", [-9, 99]), t) and "left_item" in mundo
        r, o = mundo["left_item" if na_mao else "waist"]
        boca = 2.6 if na_mao else 0
        if na_mao or not fp:
            saida.append(((r, o), np.array((0, 0, -boca)), (-.7, -1.2, -LINHA + 3), (.7, 1.2, 0), (92, 16, 24)))
            if not fora:
                saida.append(((r, o), np.array((0, 0, -boca)), (-.55, -.55, 0), (.55, .55, 6), (120, 84, 54)))
        if fora:
            saida += espada(*mundo["right_item"])
        return saida
    na_mao = True
    if tempo:
        na_mao = not ("draw" in tempo and t < tempo["draw"]) if "sheath" not in tempo else t <= tempo["sheath"] or "draw" in tempo and t >= tempo["draw"]
    osso = "right_item" if na_mao else "waist"
    if na_mao or not fp:
        r, o = mundo[osso]
        saida += [((r, o), np.zeros(3), (-.55, -.55, -3), (.55, .55, 3), (120, 84, 54)), ((r, o), np.zeros(3), (-.3, -.9, -LINHA + 3), (.3, .9, -3), (196, 204, 216)), ((r, o), np.zeros(3), (-.35, -.8, -LINHA), (.35, .8, -LINHA + 3), (226, 70, 60))]
    return saida


FACES = [((0, 1, 3, 2), (0, 0, -1)), ((4, 5, 7, 6), (0, 0, 1)), ((0, 1, 5, 4), (0, -1, 0)), ((2, 3, 7, 6), (0, 1, 0)), ((0, 2, 6, 4), (-1, 0, 0)), ((1, 3, 7, 5), (1, 0, 0))]


def quadro(lista, vista):
    im = Image.new("RGB", (W, H), (238, 240, 244))
    d = ImageDraw.Draw(im)
    if vista != "olhos":
        chao = H - 34
        d.line((0, chao, W, chao), fill=(200, 204, 212))
    faces = []
    for (r, o), pivo, a, b, cor in lista:
        cantos = np.array([[(b if i & 1 else a)[0], (b if i & 2 else a)[1], (b if i & 4 else a)[2]] for i in range(8)], float)
        p = (cantos - pivo) @ r.T + o
        for idx, n in FACES:
            q, normal = p[list(idx)], r @ np.array(n, float)
            if vista == "olhos":
                z = 3 - q[:, 2]
                if z.min() < 1:
                    continue
                e = W * .40
                xy = np.column_stack([W / 2 + q[:, 0] / z * e, H / 2 - (q[:, 1] - 28) / z * e])
                fundo, luz = z.mean(), normal @ np.array([.3, .8, .5])
            elif vista == "frente":     # camera na frente do lutador: a direita dele fica na esquerda da imagem
                xy, fundo, luz = np.column_stack([W / 2 - q[:, 0] * 3.6, H - 34 - q[:, 1] * 3.6]), q[:, 2].mean(), normal @ np.array([.3, .7, -.6])
            elif vista == "lado":       # camera na direita do lutador: a frente dele fica na direita da imagem
                xy, fundo, luz = np.column_stack([W / 2 - q[:, 2] * 3.6, H - 34 - q[:, 1] * 3.6]), -q[:, 0].mean(), normal @ np.array([.6, .7, -.2])
            else:                       # de cima: a frente do lutador fica no alto da imagem
                xy, fundo, luz = np.column_stack([W / 2 + q[:, 0] * 3.6, H / 2 + q[:, 2] * 3.6]), -q[:, 1].mean(), normal @ np.array([.2, 1, -.2])
            c = tuple(int(np.clip(v * (.72 + .30 * luz), 0, 255)) for v in cor)
            faces.append((fundo, [tuple(v) for v in xy], c))
    for _, xy, c in sorted(faces, key=lambda f: -f[0]):
        d.polygon(xy, fill=c, outline=tuple(int(v * .7) for v in c))
    if vista == "olhos":        # a tela do jogo e deitada: o que cai fora dela ninguem ve
        alto = (H - W * 9 // 16) // 2
        d.rectangle((0, 0, W, alto), fill="white")
        d.rectangle((0, H - alto, W, H), fill="white")
        d.rectangle((0, alto, W - 1, H - alto), outline=(150, 154, 166))
    return im


def folha(nome, clipes, rig, tempos, passo):
    c = clipes["fa_" + nome]
    n = c["animation_length"]
    fp = nome.startswith("fp_")
    base = nome[3:] if fp else nome
    instantes = list(np.arange(0, n + 1e-6, passo))
    while len(instantes) > 24:
        instantes = instantes[::2]
    linhas = [("olhos", nome)] if fp else [("frente", nome), ("lado", nome), ("cima", nome)] + ([("olhos", "fp_" + nome)] if "fa_fp_" + nome in clipes else [])
    im = Image.new("RGB", (len(instantes) * W, len(linhas) * H), "white")
    for j, (vista, qual) in enumerate(linhas):
        for i, t in enumerate(instantes):
            q = quadro(caixas(qual, clipes["fa_" + qual], t, rig, tempos.get(base), any("out" in v for v in tempos.values())), vista)
            ImageDraw.Draw(q).text((4, 3), f"{vista} {t:.2f}s tick {t * 20:.0f}", fill=(40, 44, 60))
            im.paste(q, (i * W, j * H))
    return im


def main():
    args = sys.argv[1:]
    passo = .05
    if "--passo" in args:
        i = args.index("--passo")
        passo = float(args[i + 1])
        del args[i:i + 2]
    if not args:
        raise SystemExit(__doc__)
    nome, quais = args[0], args[1:]
    clipes = json.loads((RECURSOS / f"animations/{nome}.json").read_text())["animations"]
    rig = json.loads((RECURSOS / f"styles/{nome}_rig.json").read_text())
    tempos = json.loads((RECURSOS / f"styles/{nome}_timing.json").read_text())
    if not quais:
        quais = sorted(k[3:] for k in clipes if not k.endswith(("_upper", "_legs")) and not k.startswith("fa_fp_"))
    pasta = animar.RAIZ / "build/poses" / nome
    pasta.mkdir(parents=True, exist_ok=True)
    for q in quais:
        folha(q, clipes, rig, tempos, passo).save(pasta / f"{q}.png")
        print(pasta / f"{q}.png")


if __name__ == "__main__":
    main()
