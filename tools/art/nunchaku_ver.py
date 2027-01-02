#!/usr/bin/env python3
"""ver_poses.py com o nunchaku de verdade: dois bastoes e a corrente. Mesmo uso:

    python tools/art/nunchaku_ver.py hit1 skill2 --passo .03
"""
import sys
from pathlib import Path
import numpy as np
sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "estilos"))
import ver_poses as V

ATRAS, PONTA, CORRENTE, BASTAO = 2.6, 7.2, 3.2, 9.6      # as mesmas medidas de NunchakuModel
_caixas = V.caixas


def caixas(nome, clipe, t, rig, tempo, sempre=False):
    lista = _caixas(nome, clipe, t, rig, tempo, sempre)
    corpo = [c for c in lista if c[4] not in ((120, 84, 54), (196, 204, 216), (226, 70, 60))]
    arma = [c for c in lista if c[4] == (120, 84, 54)]
    if not arma or "flail_item" not in clipe["bones"]:
        return corpo
    (r, o), *_ = arma[0]
    ossos = clipe["bones"]
    mundo = V.M["world"]({b: (V.valor(v.get("rotation"), t), V.valor(v.get("position"), t)) for b, v in ossos.items()})
    tr = np.eye(3) if nome.startswith("fp_") else mundo["torso"][0]
    d = tr @ V.M["unit"](V.valor(ossos["flail_item"]["position"], t))
    ponta = o + r @ np.array((0, 0, -PONTA))
    f = V.M["frame"](d, (0.01, 1, 0.02))
    z = np.zeros(3)
    return corpo + [((r, o), z, (-.8, -.8, -PONTA), (.8, .8, ATRAS), (110, 74, 48)), ((f, ponta), z, (-.3, -.3, -CORRENTE), (.3, .3, 0), (150, 156, 170)),
                    ((f, ponta), z, (-.8, -.8, -CORRENTE - BASTAO), (.8, .8, -CORRENTE), (214, 120, 60))]


V.caixas = caixas
sys.argv[1:1] = ["nunchaku"]
V.main()
