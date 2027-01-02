# Poses do estilo Nunchaku. Quem le: tools/estilos/animar.py. Depois de mudar qualquer coisa aqui, rode:
#     python tools/estilos/animar.py nunchaku
#     python tools/estilos/ver_poses.py nunchaku
#
# As letras das poses (r, l, sword, body...) sao as do guia, em docs/estilos/guia/03-ANIMACOES.md.
# O que e so deste estilo: o BASTAO SOLTO. Ele tem a propria trilha, separada da pose do corpo:
#     solto("hit1", Giro(DIRECAO).para(.05, DIRECAO).roda(.17, EIXO, graus, "o"))
# para = aponta para la naquele segundo. roda = gira em volta do eixo. A mao, o bastao da mao e o bastao solto
# nunca chegam juntos: a mao puxa, o bastao solto chicoteia depois e passa do ponto. E isso que da o peso.

FPS = 60                  # um bastao que da cinco voltas por segundo precisa do dobro de quadros
BAINHA, COSTAS, DUAS_MAOS = False, False, False
pendurar((-5.0, 13.4, -1.4), (.10, -.96, .26))
UPPER = set("hit1 hit2 hit3 skill1 skill1_awake skill1_end skill5 skill6 skill7".split())

X, Y, Z = (1, 0, 0), (0, 1, 0), (0, 0, 1)
FRENTE, TRAS, CIMA, BAIXO, DIREITA, ESQUERDA = (0, 0, -1), (0, 0, 1), (0, 1, 0), (0, -1, 0), (1, 0, 0), (-1, 0, 0)
SOLTO = {}
PRESO = [True]
_gripped = gripped


def gripped(samples, at=0):
    """Nos giros sustentados o pulso tambem trabalha."""
    if PRESO[0]:
        _gripped(samples, at)


def gira(v, n, graus):
    a, n, v = math.radians(graus), unit(n), np.array(v, float)
    return v * math.cos(a) + np.cross(n, v) * math.sin(a) + n * (n @ v) * (1 - math.cos(a))


class Giro:
    """A trilha do bastao solto: pedacos emendados, cada um comeca onde o outro parou."""

    def __init__(self, v):
        self.partes, self.t, self.v = [], 0, unit(v)

    def para(self, t, v, jeito="s"):
        a, b = self.v, unit(v)
        c = np.cross(a, b)
        n = c if np.linalg.norm(c) > 1e-4 else np.cross(a, (.3, 1, .2))
        return self.roda(t, n, math.degrees(math.acos(max(-1, min(1, float(a @ b))))), jeito)

    def roda(self, t, eixo, graus, jeito="l", ate=None):
        """ate: o eixo no fim do pedaco, para o plano do giro tombar no caminho."""
        v0, t0, eixo = self.v, self.t, np.array(eixo, float)
        fim = eixo if ate is None else np.array(ate, float)

        def parte(q):
            f = ease(max(0, min(1, (q - t0) / (t - t0))), jeito)
            return unit(gira(v0, unit(eixo * (1 - f) + fim * f), graus * f))
        self.partes.append((t, parte))
        self.t, self.v = t, parte(t)
        return self

    def __call__(self, t):
        for fim, parte in self.partes:
            if t <= fim + 1e-9:
                return parte(t)
        return self.v


def solto(nome, giro, no_corpo=False):
    """no_corpo: a direcao gira junto com o tronco (giro do corpo inteiro)."""
    SOLTO[nome] = (giro, no_corpo)


def legs(front, back, spread=3, turn=0):
    return dict(right_leg=((front, turn, spread), (0, 0, 0)), left_leg=((back, turn, -spread), (0, 0, 0)))


# ---------------------------------------------------------------- poses paradas
# De lado, mao esquerda aberta na frente medindo a distancia, a direita girando o nunchaku ao lado do ombro.
PALMA = ("t", -7.2, 20.5, -9.5)
LIVRE = ("t", -10, 20, 5)
GUARD = P(root=((0, 0, 0), (0, -.9, 0)), body=((7, -26, 0), (0, 0, 0)), head=((-5, 24, 0), (0, 0, 0)),
          r=(8.6, 18.2, -2.6), sword=((.10, .42, -1), UP), l=PALMA, **legs(-20, 17, 5, -12))
LOW = GUARD.but(root=((0, 0, 0), (0, -2.6, 1)), body=((17, -24, 0), (0, 0, 0)), head=((-13, 22, 0), (0, 0, 0)), r=(8.4, 15, -2.4),
                right_leg=((-38, -10, 5), (0, 0, 2)), left_leg=((38, -10, -5), (0, 0, -2)))
STAND = P(root=((0, 0, 0), (0, 0, 0)), body=((0, 0, 0), (0, 0, 0)), head=((0, 0, 0), (0, 0, 0)), r=(6.4, 12.7, -.8), l=("t", -6.4, 12.7, -.8), sword=((0, -.9, -.3), FRENTE), **legs(0, 0, 1.5))


def breathe(p, d=.5):
    q = p.but(root=(p["root"][0], tuple(np.array(p["root"][1]) + (0, -d, 0))), r=tuple(np.array(p["r"], float) + (.2, -d * 1.2, .3)))
    q["body"] = (tuple(np.array(p["body"][0], float) + (2.2, 2.5, 0)), p["body"][1])
    q["l"] = ("t", *(np.array(p["l"][1:], float) + (0, -d * 1.5, -.5)))
    return q


def other(p):
    (a, x), (b, y) = p["right_leg"], p["left_leg"]
    return p.but(right_leg=((b[0], a[1], a[2]), y), left_leg=((a[0], b[1], b[2]), x))


clip("idle", 3.2, [(0, GUARD), (.8, breathe(GUARD)), (1.6, GUARD), (2.4, breathe(GUARD)), (3.2, GUARD)], loop=True)
clip("idle2", 3.2, [(0, other(GUARD)), (.8, other(breathe(GUARD))), (1.6, other(GUARD)), (2.4, other(breathe(GUARD))), (3.2, other(GUARD))], loop=True)
clip("idle_crouch", 3.2, [(0, LOW), (1.6, breathe(LOW, .35)), (3.2, LOW)], loop=True)
clip("idle_crouch2", 3.2, [(0, other(LOW)), (1.6, other(breathe(LOW, .35))), (3.2, other(LOW))], loop=True)
# Parado ele nunca para: o bastao cai com peso, sobe devagar, e o plano do giro tomba de um lado para o outro.
VOLTA = lambda t: unit(gira(BAIXO, (1, .30 * math.sin(math.tau * t / 3.2), .34 * math.sin(math.tau * t / 1.6)), -(1440 * t / 3.2 + 24 * math.sin(math.tau * t / .8))))
for _n in ("idle", "idle2", "idle_crouch", "idle_crouch2"):
    solto(_n, VOLTA)

# ---------------------------------------------------------------- andar, correr, pular
ARMS = dict(r=("t", 8.0, 16.0, -4.6), sword=((.06, .34, -1), UP), l=("t", -7.4, 18, -7))
moving("walk", ARMS, sway=(.2, .6, 1.5), lean=(3, -12, 0), keep=.7)
moving("walk_left", ARMS, sway=(0, .4, .5), lean=(3, -14, 0), keep=.7)
moving("walk_right", ARMS, sway=(0, .4, .5), lean=(3, -14, 0), keep=.7)
moving("walk_back", ARMS, sway=(0, .4, .6), lean=(-2, -14, 0), keep=.7)
moving("walk_crouch", ARMS, sway=(0, .2, .4), lean=(4, -14, 0))
for _n in ("walk", "walk_left", "walk_right", "walk_back", "walk_crouch"):
    _l = SAMPLES[_n][0]
    solto(_n, lambda t, l=_l: unit(gira(BAIXO, (1, 0, .22 * math.sin(math.tau * t / l)), -(360 * t / l + 26 * math.sin(math.tau * t / l)))))
# Correndo o braco vai baixo e o bastao solto voa atras como uma fita.
moving("run", dict(r=("t", 8.6, 14, 6.0), sword=((.22, -.30, 1), UP), l=("t", -9.5, 17, 6)), sway=(.3, .9, 2.6), lean=(10, 0, 0))
solto("run", lambda t: unit((.22 + .20 * math.sin(math.tau * t / .5833), .10 + .26 * math.sin(math.tau * 2 * t / .5833), 1)))
AIR = dict(r=("t", 9.5, 21, -4), sword=((.35, .7, -.7), UP), l=("t", -9.5, 24, 1))
moving("jump", AIR)
moving("fall", AIR)
moving("fall_loop", dict(AIR, l=("t", -10, 27, 0)), sway=(.4, .5, .4))
solto("jump", Giro(BAIXO).roda(.5, X, -400, "o"))
solto("fall", lambda t: unit((.3, 1, .25 + .2 * math.sin(t * 9))))
solto("fall_loop", lambda t: unit((.3 * math.cos(t * math.tau / .8), 1, .25 + .3 * math.sin(t * math.tau / .8))))
LAND = dict(r=("t", 8.4, 15, -6), sword=((.1, .3, -1), UP), l=("t", -9, 15, 2))
moving("fall_ground", LAND)
moving("fall_ground_walk_transition", LAND)
for _n in ("fall_ground", "fall_ground_walk_transition"):
    solto(_n, Giro(CIMA).roda(.28, X, -190, "o").roda(.6, X, 24).roda(SAMPLES[_n][0], X, -14))

# Defesa: a corrente esticada entre as duas maos, na altura do rosto.
BLOCK = GUARD.but(body=((-5, -4, 0), (0, 0, .6)), head=((3, 4, 0), (0, 0, 0)), r=(9.4, 22.6, -9.4), sword=((-1, .05, -.06), UP), l=(-9.2, 23.4, -9.4), root=((0, 0, 0), (0, -1.6, 1)))
clip("defend_start", .25, [(0, GUARD), (.25, BLOCK, "o")])
clip("defend_loop", 3, [(0, BLOCK), (1.5, BLOCK.but(r=(9.2, 22.2, -9.4), l=(-9.0, 23.0, -9.4))), (3, BLOCK)], loop=True)
solto("defend_start", Giro((0, .4, -1)).para(.2, (-1, .05, 0), "o"))
solto("defend_loop", Giro((-1, .05, 0)))

# ---------------------------------------------------------------- pecas dos golpes
RIGHT = GUARD.but(body=((-6, -52, 6), (0, 0, .8)), head=((5, 46, -4), (0, 0, 0)), r=(13.4, 21.5, 3.0), sword=((.85, .40, .50), UP), l=("t", -5, 19.5, -10))
LEFT = GUARD.but(body=((-4, 52, -7), (0, 0, .6)), head=((3, -46, 5), (0, 0, 0)), r=(-6.2, 22, -6.5), sword=((-.90, .35, .50), UP), l=("t", -10.5, 16, 4))
MIDDLE = GUARD.but(body=((12, 6, 0), (0, 0, -1)), head=((-8, -5, 0), (0, 0, 0)), r=(3.6, 20, -14.5), sword=((-.05, .05, -1), UP), l=LIVRE, stretch=5)
TO_RIGHT = GUARD.but(body=((17, -48, 9), (.4, 0, -1.4)), head=((-12, 43, -6), (0, 0, 0)), r=(14.8, 17, -2), sword=((1, -.05, .25), UP), l=("t", -11, 21, 1))
TO_LEFT = GUARD.but(body=((17, 56, -8), (0, 0, -1.4)), head=((-12, -49, 5), (0, 0, 0)), r=(-6.4, 16.8, -8), sword=((-1, -.05, .25), UP), l=("t", -10.5, 19, 7))
ABOVE = GUARD.but(body=((-22, -14, 0), (0, 0, 1.5)), head=((11, 13, 0), (0, 0, 0)), r=(6.4, 32.5, 0), sword=((.05, .75, .65), UP), l=("t", -7, 24, -8))
BELOW = GUARD.but(body=((38, 22, 0), (0, 0, -2.2)), head=((-27, -18, 0), (0, 0, 0)), r=(3.2, 13.5, -14.5), sword=((-.05, -.45, -1), UP), l=("t", -11, 22, 8), stretch=6)


def after(p, down=.7, turn=3):
    (x, y, z), at = p["body"]
    livre = p["r"][0] == "t"
    q = tuple(np.array(p["r"][livre:], float) + (0, -down, .6))
    return p.but(body=((x + 2, y + (turn if y > 0 else -turn), z), at), r=("t", *q) if livre else q)


# ---------------------------------------------------------------- clique. Acertam em 0.10, 0.10 e 0.20 (BLOW_AT 2, 2, 4)
# 1 e 2 sao o mesmo golpe no espelho: o bastao solto sai de tras, chicoteia na frente e enrola atras do ombro oposto.
clip("hit1", .55, [(0, GUARD), (.05, RIGHT, "o"), (.10, MIDDLE, "l"), (.15, TO_LEFT, "o"), (.28, after(TO_LEFT)), (.55, GUARD)])
solto("hit1", Giro((.5, .3, 1)).para(.05, (.75, .12, .85), "o").roda(.10, Y, 130, "i").roda(.19, Y, 175, "o").roda(.30, Y, -40).para(.44, (-.1, .9, .4)).para(.55, BAIXO, "i"))
clip("hit2", .55, [(0, GUARD), (.05, LEFT, "o"), (.10, MIDDLE, "l"), (.15, TO_RIGHT, "o"), (.28, after(TO_RIGHT)), (.55, GUARD)])
solto("hit2", Giro((-.5, .3, 1)).para(.05, (-.75, .12, .85), "o").roda(.10, Y, -130, "i").roda(.19, Y, -175, "o").roda(.30, Y, 40).para(.44, (.1, .9, .4)).para(.55, BAIXO, "i"))
# 3: uma volta inteira por cima da cabeca e desce em pe, cruzando com o do fantasma.
clip("hit3", .85, [(0, GUARD), (.09, ABOVE, "o"), (.15, after(ABOVE, -1)), (.20, BELOW, "i"), (.40, after(BELOW)), (.85, GUARD)])
solto("hit3", Giro((0, .2, -1)).roda(.10, X, -290, "o").roda(.15, X, -60).roda(.20, X, -150, "i").roda(.27, X, -75, "o").roda(.42, X, 46).roda(.85, X, -46))

# ---------------------------------------------------------------- 1: moinho. Um ciclo de 0.8 s: direita, frente, esquerda, frente. Repete enquanto segura.
MR = GUARD.but(body=((5, -44, 5), (0, 0, 0)), head=((-3, 40, -3), (0, 0, 0)), r=(11.6, 19.5, -6.0), sword=((.15, .35, -1), UP), l=("t", -8, 20, -7), stretch=5)
MF = GUARD.but(body=((9, 0, 0), (0, 0, -.6)), head=((-6, 0, 0), (0, 0, 0)), r=(2.6, 21.5, -13.6), sword=((-.05, .25, -1), UP), l=("t", -10.5, 20, -2), stretch=5)
ML = GUARD.but(body=((5, 50, -6), (0, 0, 0)), head=((-3, -44, 4), (0, 0, 0)), r=(-6.2, 20, -9.0), sword=((-.15, .35, -1), UP), l=("t", -10.5, 17, 5), stretch=5)
PRESO[0] = False
for _n in ("skill1", "skill1_awake"):
    clip(_n, .8, [(0, MF), (.06, MR, "o"), (.19, after(MR, .3)), (.25, MF, "o"), (.39, after(MF, .3)), (.46, ML, "o"), (.59, after(ML, .3)), (.65, MF, "o"), (.8, MF)], loop=True)
    # Cada lado e uma volta completa, e toda troca acontece com o bastao la em cima.
    solto(_n, Giro(CIMA).roda(.2, X, -360, "l").roda(.4, Z, 360, "l").roda(.6, X, -360, "l").roda(.8, Z, -360, "l"))
PRESO[0] = True
clip("skill1_end", .55, [(0, MF), (.10, RIGHT, "o"), (.26, after(RIGHT)), (.55, GUARD)])
solto("skill1_end", Giro(CIMA).roda(.16, X, -400, "o").roda(.34, X, -150).roda(.55, X, -170, "i"))


# ---------------------------------------------------------------- 2: ciclone. O corpo inteiro vira o eixo. Pega em 0.20, solta em 1.50.
def pirueta(voltas, sobe=0.0):
    """voltas: [(segundo, graus acumulados, jeito)]."""
    def over(t, s):
        g = voltas[-1][1]
        for (a, x, _), (b, y, j) in zip(voltas, voltas[1:]):
            if a <= t <= b:
                g = x + (y - x) * ease((t - a) / (b - a), j)
                break
            if t < a:
                g = x
                break
        r, at = s["root"]
        s["root"] = (np.array(r, float) + (0, g, 0), np.array(at, float))
    return over


TORCIDO = GUARD.but(root=((0, 0, 0), (0, -1.4, 0)), body=((16, -62, 4), (0, 0, 0)), head=((-8, 50, 0), (0, 0, 0)), r=("t", 9, 16, 3), sword=((.6, .1, .8), UP), l=("t", -2, 19, -9.5), **legs(-26, 24, 6, -10))
ABERTO = P(root=((0, 0, 0), (0, .8, 0)), body=((6, 0, -7), (0, 0, 0)), head=((-4, 0, 4), (0, 0, 0)), r=("t", 14, 21.5, -2.5), sword=((1, .05, -.2), UP), l=("t", -13, 22.5, 1), stretch=5,
           right_leg=((4, 0, 3), (0, 0, 0)), left_leg=((58, -14, -24), (0, 1, 0)))
RODA2 = ABERTO.but(root=((0, 0, 0), (0, -1.2, 0)), body=((15, 0, -11), (0, 0, 0)), left_leg=((26, 0, -34), (0, 0, 0)), right_leg=((-12, 0, 8), (0, 0, 0)))
SOLTA = P(root=((0, 0, 0), (0, -2.2, 0)), body=((10, 34, -8), (0, 0, -1)), head=((-6, -30, 4), (0, 0, 0)), r=("t", 13.5, 23.5, -5), sword=((.8, .3, -.6), UP), l=("t", -12, 20, 4), stretch=5, **legs(34, -38, 8, 10))
clip("skill2", 2.0, [(0, GUARD), (.17, TORCIDO, "o"), (.30, ABERTO, "s"), (.65, RODA2), (1.0, ABERTO), (1.35, RODA2), (1.50, SOLTA, "o"), (1.72, after(SOLTA)), (2.0, GUARD)],
     over=pirueta([(.14, 0, "l"), (.45, 300, "i"), (1.15, 1260, "l"), (1.50, 1440, "o")]))
SAMPLES_LATERAL = lambda t: unit((1, .12 + .16 * math.sin(t * 13), .55))
solto("skill2", lambda t: unit(np.array((.7, .1, .7)) * (1 - ease(min(1, t / .25), "s")) + SAMPLES_LATERAL(t) * ease(min(1, t / .25), "s")) if t < 1.48
      else unit(np.array(SAMPLES_LATERAL(1.48)) * (1 - ease(min(1, (t - 1.48) / .1), "o")) + np.array((.5, .1, -1)) * ease(min(1, (t - 1.48) / .1), "o")) if t < 1.6
      else unit(np.array((.5, .1, -1)) * (1 - ease(min(1, (t - 1.6) / .4), "s")) + np.array((.05, -1, 0)) * ease(min(1, (t - 1.6) / .4), "s")), no_corpo=True)

# Desperta: tres puxoes para o chao em 0.40, 0.90 e 1.40, e joga longe em 1.90. Abre no alto, desaba girando, abre de novo.
ALTO = P(root=((0, 0, 0), (0, 1.6, 0)), body=((-12, 0, 5), (0, 0, 0)), head=((6, 0, 0), (0, 0, 0)), r=("t", 11.5, 29, -3), sword=((.8, .6, -.1), UP), l=("t", -11, 27, -2), stretch=5, right_leg=((8, 0, 4), (0, 0, 0)), left_leg=((62, -8, -10), (0, 2, 0)))
CHAO = P(root=((0, 0, 0), (0, -4.0, 0)), body=((34, 10, -6), (0, 0, -1)), head=((-20, -8, 0), (0, 0, 0)), r=("t", 11, 15, -9), sword=((.8, -.35, -.5), UP), l=("t", -11, 20, 6), stretch=5, right_leg=((54, 0, 8), (0, 1, -1)), left_leg=((-46, 0, -12), (0, 0, 2)))
clip("skill2_awake", 2.45, [(0, GUARD), (.16, TORCIDO, "o"), (.28, ALTO, "s"), (.40, CHAO, "i"), (.52, after(CHAO)), (.74, ALTO, "s"), (.90, CHAO, "i"), (1.02, after(CHAO)), (1.24, ALTO, "s"), (1.40, CHAO, "i"), (1.52, after(CHAO)), (1.74, ALTO, "s"), (1.90, SOLTA, "o"), (2.16, after(SOLTA)), (2.45, GUARD)],
     over=pirueta([(.14, 0, "l"), (.40, 360, "i"), (.56, 420, "o"), (.90, 900, "i"), (1.06, 960, "o"), (1.40, 1440, "i"), (1.56, 1500, "o"), (1.90, 2160, "i")]))
solto("skill2_awake", lambda t: unit((1, .1 + .35 * math.sin(t * math.tau * 2), .5)) if t < 1.9 else unit(np.array((.5, .1, -1)) * (1 - ease(min(1, (t - 1.9) / .5), "s")) + np.array((.05, -1, 0)) * ease(min(1, (t - 1.9) / .5), "s")), no_corpo=True)

# ---------------------------------------------------------------- 3: o nunchaku bate no chao em 0.40 e o pe em 0.70. A perna e do golpe: o corpo inteiro trabalha.
ERGUE = ABOVE.but(root=((0, 0, 0), (0, .6, .5)), **legs(-6, 14, 4, -8))
BATE = BELOW.but(root=((0, 0, 0), (0, -2.6, -1)), body=((52, 16, 0), (0, 0, -2.4)), head=((-36, -12, 0), (0, 0, 0)), r=(3.2, 9.2, -13.5), sword=((-.05, -.5, -1), UP), right_leg=((-34, 0, 5), (0, 0, 2)), left_leg=((48, 0, -5), (0, 0, -2)))
JOELHO = GUARD.but(root=((0, 0, 0), (0, 1.0, .5)), body=((-14, 8, 4), (0, 0, 1)), head=((8, -6, 0), (0, 0, 0)), r=(12, 27, -3), sword=((.55, .8, -.2), UP), l=("t", -12, 24, -3), right_leg=((96, 0, 8), (0, 4, -2)), left_leg=((-8, 0, -3), (0, 0, 0)))
PISA = GUARD.but(root=((0, 0, 0), (0, -2.9, -1.4)), body=((24, 4, -3), (0, 0, -1)), head=((-16, -3, 0), (0, 0, 0)), r=(13.4, 14.5, -4), sword=((.9, -.2, -.4), UP), l=("t", -13, 16, -3), stretch=5, right_leg=((44, 4, 12), (0, 0, -1)), left_leg=((-40, 4, -10), (0, 0, 2)))
TREME = PISA.but(root=((0, 0, 0), (0, -3.5, -1.4)), body=((28, 4, -3), (0, 0, -1)))
clip("skill3", 1.3, [(0, GUARD), (.20, ERGUE, "o"), (.32, after(ERGUE, -.8)), (.40, BATE, "i"), (.47, after(BATE)), (.60, JOELHO, "s"), (.645, JOELHO), (.70, PISA, "i"), (.76, TREME, "o"), (1.02, PISA), (1.3, GUARD)])
solto("skill3", Giro((0, .2, -1)).roda(.22, X, -290, "o").roda(.33, X, -70).roda(.40, X, -130, "i").para(.44, (0, -.12, -1), "o").roda(.60, X, 250, "s").roda(.70, X, 150, "i").para(.80, (.9, -.55, .1), "o").para(1.0, (.7, -.8, .1)).para(1.3, BAIXO))
# Desperta: bate, pisa em 0.70, comanda os fantasmas em 0.95, 1.20 e 1.45 e pisa junto com o pe gigante em 1.90.
MANDA = lambda s: GUARD.but(root=((0, 0, 0), (0, -2.0, 0)), body=((4, 34 * s, 6 * s), (0, 0, 0)), head=((-3, -30 * s, 0), (0, 0, 0)), r=(11 if s < 0 else 1, 25, -9), sword=((.5 if s < 0 else -.6, .8, -.4), UP), l=("t", -12, 20, 1 + 4 * s), right_leg=((32, 4, 9), (0, 0, -1)), left_leg=((-30, 4, -8), (0, 0, 2)))
clip("skill3_awake", 2.6, [(0, GUARD), (.20, ERGUE, "o"), (.32, after(ERGUE, -.8)), (.40, BATE, "i"), (.47, after(BATE)), (.60, JOELHO, "s"), (.645, JOELHO), (.70, PISA, "i"), (.76, TREME, "o"), (.95, MANDA(-1), "s"), (1.20, MANDA(1), "s"), (1.45, MANDA(-1), "s"),
                           (1.68, JOELHO.but(root=((0, 0, 0), (0, 2.4, .5)), body=((-20, 8, 4), (0, 0, 1)), r=(7, 32, -2), sword=((.1, 1, .2), UP)), "s"), (1.83, JOELHO.but(root=((0, 0, 0), (0, 2.9, .5)), body=((-22, 8, 4), (0, 0, 1)), r=(7, 32.5, -2), sword=((.1, 1, .2), UP))), (1.90, TREME, "i"), (1.97, TREME.but(root=((0, 0, 0), (0, -4.1, -1.4)), body=((34, 4, -3), (0, 0, -1))), "o"), (2.25, PISA), (2.6, GUARD)])
solto("skill3_awake", Giro((0, .2, -1)).roda(.22, X, -290, "o").roda(.33, X, -70).roda(.40, X, -130, "i").para(.44, (0, -.12, -1), "o").roda(.60, X, 250, "s").roda(.70, X, 150, "i").para(.80, (.9, -.3, .1), "o")
      .roda(.95, Z, 200).roda(1.20, Z, -360).roda(1.45, Z, 360).para(1.55, CIMA).roda(1.84, Y, 20).roda(1.92, X, -170, "i").para(2.05, (.9, -.5, 0), "o").para(2.6, BAIXO))

# ---------------------------------------------------------------- 4: helicoptero. leap = encolhe e sobe, hover = no ar, girando em cima da cabeca.
AGACHA = LOW.but(r=(8, 24, -4), sword=((0, 1, 0), FRENTE), l=("t", -8, 16, -7), body=((20, 0, 0), (0, 0, 0)), head=((-14, 0, 0), (0, 0, 0)))
SUSPENSO = P(root=((-4, 0, 0), (0, 0, 0)), body=((-4, 0, 3), (0, 0, 0)), head=((4, 0, -2), (0, 0, 0)), r=("t", 4.6, 33, -1.5), sword=((-.05, 1, 0), FRENTE), l=("t", -11, 19, -2), stretch=5, right_leg=((26, 0, 5), (0, 1, 0)), left_leg=((-14, 0, -5), (0, 0, 0)))
TROCA = SUSPENSO.but(root=((4, 0, 0), (0, .5, 0)), body=((3, 6, -3), (0, 0, 0)), right_leg=((-12, 0, 5), (0, 0, 0)), left_leg=((30, 0, -5), (0, 1, 0)), l=("t", -11.5, 21, 0))
clip("leap", .5, [(0, GUARD), (.10, AGACHA, "o"), (.26, SUSPENSO.but(root=((0, 0, 0), (0, 1.5, 0)), right_leg=((-10, 0, 3), (0, 0, 0)), left_leg=((-16, 0, -3), (0, 0, 0))), "o"), (.5, SUSPENSO)])
solto("leap", Giro(BAIXO).para(.10, (1, .1, 0), "o").roda(.5, Y, 680, "l"))
clip("hover", 1.6, [(0, SUSPENSO), (.8, TROCA), (1.6, SUSPENSO)], loop=True)
solto("hover", lambda t: unit(gira((1, .06, 0), Y, 320 + 360 * 8 * t / 1.6) + np.array((0, .10 * math.sin(math.tau * t / .8), 0))))
DIVE = P(root=((-14, 0, 0), (0, 0, 0)), body=((-16, -8, 0), (0, 0, 0)), head=((26, 6, 0), (0, 0, 0)), r=("t", 5, 33, 1), sword=((0, .7, .7), UP), l=("t", -6, 22, -10), stretch=5, right_leg=((62, 0, 5), (0, 2, -1)), left_leg=((-34, 0, -4), (0, 0, 0)))
clip("dive", .6, [(0, SUSPENSO), (.14, DIVE, "s"), (.6, DIVE.but(body=((-20, -8, 0), (0, 0, 0))))])
solto("dive", Giro((1, .1, 0)).para(.14, (.1, .8, .6), "o").para(.6, (.05, 1, .3)))
CRAVA = BATE.but(stretch=6)
clip("dive_land", .7, [(0, CRAVA), (.08, after(CRAVA), "o"), (.28, CRAVA), (.7, GUARD)])
solto("dive_land", Giro((0, -.2, -1)).para(.06, (0, .35, -1), "o").para(.16, (0, -.15, -1), "i").para(.7, BAIXO))

# ---------------------------------------------------------------- 5: chama a minhoca. Chicoteia o chao em 0.30, fisga e ergue em 0.60, e conduz.
FISGA = GUARD.but(body=((-20, -12, 4), (0, 0, 1.5)), head=((10, 10, 0), (0, 0, 0)), r=(8.5, 31, -3), sword=((.1, .9, -.3), UP), l=("t", -9, 26, -7))
CONDUZ = GUARD.but(body=((4, 26, 0), (0, 0, -.5)), head=((-3, -22, 0), (0, 0, 0)), r=(4, 23.5, -13), sword=((-.1, .25, -1), UP), l=("t", -10, 21, 3), stretch=5)
clip("skill5", 1.5, [(0, GUARD), (.16, ABOVE, "o"), (.24, after(ABOVE, -1)), (.30, BELOW, "i"), (.44, after(BELOW)), (.58, FISGA, "s"), (.72, after(FISGA, -.8)), (.84, CONDUZ, "o"), (1.14, after(CONDUZ)), (1.5, GUARD)])
solto("skill5", Giro((0, .2, -1)).roda(.17, X, -290, "o").roda(.24, X, -60).roda(.30, X, -140, "i").para(.36, (0, -.3, -1), "o").roda(.60, X, 200, "s").roda(.72, X, 30).roda(.86, X, -170, "i").roda(1.14, Z, 360).para(1.5, BAIXO, "i"))

# ---------------------------------------------------------------- 6: sumir. Estica a corrente na frente do rosto e solta em 0.40.
ESTICA = GUARD.but(body=((10, 0, 0), (0, 0, 0)), head=((8, 0, 0), (0, 0, 0)), r=(9.6, 20.6, -8.6), sword=((-1, .02, -.04), UP), l=(-9.4, 20.8, -8.6))
ABRE = GUARD.but(body=((-10, 0, 0), (0, 0, .6)), head=((4, 0, 0), (0, 0, 0)), r=(14.5, 23, -2), sword=((.9, .4, -.3), UP), l=("t", -14, 23, -2), stretch=5)
clip("skill6", .9, [(0, GUARD), (.18, ESTICA, "o"), (.34, ESTICA.but(r=(10.4, 20.4, -8.4), l=(-10.2, 20.6, -8.4))), (.40, ABRE, "o"), (.56, after(ABRE)), (.9, GUARD)])
solto("skill6", Giro(FRENTE).para(.15, (-1, .02, 0), "o").para(.34, (-1, .02, 0)).roda(.44, Z, -200, "o").roda(.9, Z, -250, "s"))

# ---------------------------------------------------------------- 7: junta as duas minhocas girando cada vez mais rapido, conduz a roda gigante e desaba em 3.10.
GIRA_ALTO = GUARD.but(body=((-10, -6, 3), (0, 0, .8)), head=((-8, 5, 0), (0, 0, 0)), r=(5, 32.5, -2), sword=((-.05, 1, -.05), FRENTE), l=("t", -11, 20, -3), stretch=5)
VARRE = lambda a: GIRA_ALTO.but(body=((-6 + 9 * math.sin(a), 16 * math.cos(a), 9 * math.sin(a + 1)), (0, 0, .4)), r=(5 + 3.4 * math.cos(a), 32, -2 + 3.4 * math.sin(a)), l=("t", -11.5, 21 + 2 * math.sin(a), -2 + 4 * math.cos(a)))
ARMA7 = ABOVE.but(body=((-32, -20, 0), (0, 0, 2)), head=((18, 18, 0), (0, 0, 0)), r=(6.6, 32, 3), sword=((.05, .55, .85), UP), l=(3.6, 31, 1.5), stretch=6)
DESABA = BELOW.but(body=((50, 10, 0), (0, 0, -2.6)), head=((-34, -8, 0), (0, 0, 0)), r=(3.4, 12, -13.5), l=(-.5, 13, -13), sword=((-.02, -.35, -1), UP), stretch=7)
clip("skill7", 4.1, [(0, GUARD), (.30, GIRA_ALTO, "s")] + [(.30 + .30 * i, VARRE(i * 1.6)) for i in range(1, 9)] + [(2.90, ARMA7, "s"), (3.02, after(ARMA7, -.6)), (3.10, DESABA, "i"), (3.55, after(DESABA)), (4.1, GUARD)])
solto("skill7", Giro(BAIXO).para(.24, (1, .05, 0)).roda(1.2, Y, 1440, "i").roda(2.72, Y, 2880, "l").para(2.92, (.1, .5, .9), "o").para(3.03, (.05, .7, .7)).roda(3.10, X, -150, "i").para(3.2, (0, .1, -1), "o").para(3.5, (0, -.3, -1)).para(4.1, BAIXO))

# ---------------------------------------------------------------- guardar e sacar. Guardado: os dois bastoes juntos na cintura, com a corrente em cima.
_r, _o = world({})["waist"]
CABO, PONTA, LADO = np.array(_o), tuple(-_r[:, 2]), tuple(_r[:, 1])
TURN = GUARD.but(body=((4, 14, 0), (0, 0, 0)), head=((6, -6, 0), (0, 0, 0)), r=(2, 19, -10), sword=((-.6, .6, -.4), UP), l=("t", -8.5, 15, -3))


def guardar(k, **more):
    at = CABO + np.array((1.2, 4.2, -2.4)) * (1 - k)
    return P(root=((0, 0, 0), (0, 0, 0)), body=((4, 18, 0), (0, 0, 0)), head=((12, -10, 0), (0, 0, 0)), r=tuple(at), sword=(PONTA, LADO), l=("t", -9.5, 15, 2), stretch=7, line=True, **legs(-14, 12, 4, -8)).but(**more)


GRIPPED = guardar(1)
OUT = guardar(0, root=((0, 0, 0), (0, -1.2, 0)))
SHOWN = TO_RIGHT.but(r=(14, 24, -5), sword=((.75, .75, -.2), UP), body=((-5, -26, 5), (0, 0, 0)), head=((3, 24, 0), (0, 0, 0)))
# Embaixo do braco: o bastao solto preso na axila, a outra mao na frente. A pose de quem ja terminou.
AXILA = GUARD.but(body=((6, -34, 0), (0, 0, 0)), head=((-4, 32, 0), (0, 0, 0)), r=(10.2, 20.0, -7.0), sword=((.10, -.10, 1), UP), l=(-3.4, 22.5, -12.5), stretch=5)
NUCA = GUARD.but(body=((8, 20, 4), (0, 0, 0)), head=((10, -16, 0), (0, 0, 0)), r=(5.5, 29.5, 4.5), sword=((-.9, .1, .35), UP), l=("t", -9.6, 24, 4.5), stretch=5)

clip("enter_mode_simple", .9, [(0, STAND), (.22, GRIPPED, "o"), (.28, GRIPPED), (.38, OUT, "o"), (.50, SHOWN, "o"), (.64, after(SHOWN)), (.9, GUARD)])
solto("enter_mode_simple", Giro(BAIXO).para(.30, BAIXO).roda(.52, (.3, 0, 1), 250, "o").roda(.9, X, -470, "s"))
BOWED = STAND.but(body=((20, 0, 0), (0, 0, 0)), head=((20, 0, 0), (0, 0, 0)), r=(5.6, 13, -3.4), l=("t", -5.6, 13, -3.4))
# Comum: cumprimenta, saca, moinho de um lado, do outro, passa pela nuca e prende embaixo do braco.
# A pose do caderno: pernas cruzadas em pe, braco esquerdo esticado para o lado e o bastao preso embaixo do outro.
CADERNO = AXILA.but(root=((0, 0, 0), (0, -.25, 0)), body=((-4, -10, 3), (0, 0, 0)), head=((2, 12, -4), (0, 0, 0)), l=("t", -17, 21.5, -1.5), right_leg=((5, 0, -11), (0, 0, .8)), left_leg=((-9, 0, 11), (0, 0, -1.4)))
clip("enter_mode_common", 2.8, [(0, STAND), (.32, BOWED, "s"), (.62, BOWED), (.84, GRIPPED.but(**legs(0, 0, 1.5)), "s"), (.94, GRIPPED.but(**legs(0, 0, 1.5))), (1.04, OUT, "o"), (1.16, MR, "o"), (1.34, after(MR)), (1.44, ML, "o"), (1.60, after(ML)), (1.74, NUCA, "s"), (1.90, NUCA),
                                (2.02, TO_RIGHT, "o"), (2.14, after(TO_RIGHT)), (2.24, CADERNO, "o"), (2.60, after(CADERNO, .2)), (2.8, GUARD)])
solto("enter_mode_common", Giro(BAIXO).para(.96, BAIXO).roda(1.10, (.3, 0, 1), 180, "o").roda(1.36, X, -720, "l").roda(1.46, Z, 180).roda(1.66, X, -540, "l").para(1.76, (-1, -.1, .2), "o").para(1.90, (-.9, -.5, .2)).roda(2.04, Y, -260, "i").roda(2.14, Y, -40, "o").para(2.24, (-.05, -.2, 1), "o").para(2.56, (-.05, -.2, 1)).para(2.8, BAIXO, "i"))
clip("enter_mode_common2", 1.5, [(0, GUARD), (.12, MR, "o"), (.30, after(MR)), (.40, ML, "o"), (.58, after(ML)), (.72, TO_RIGHT, "o"), (.84, after(TO_RIGHT)), (.94, AXILA, "o"), (1.24, after(AXILA, .2)), (1.5, GUARD)])
solto("enter_mode_common2", Giro(BAIXO).roda(.34, X, -900, "l").roda(.62, X, -720, "l").roda(.84, Y, -300, "s").para(.94, (-.05, -.2, 1), "o").para(1.24, (-.05, -.2, 1)).para(1.5, BAIXO, "i"))
# Despertar: ajoelha com o nunchaku nas duas maos (calma), treme e os fantasmas saem dele (tensao), gira ate virar um borrao,
# estoura em 3.0 com os fantasmas voltando para dentro, e termina com o bastao preso embaixo do braco.
REZA = GUARD.but(root=((0, 0, 0), (0, -5.0, 1)), body=((22, 0, 0), (0, 0, 0)), head=((26, 0, 0), (0, 0, 0)), r=(8.6, 14.6, -9.4), sword=((-1, 0, 0), UP), l=(-8.6, 14.6, -9.4), stretch=5, right_leg=((-64, 0, 4), (0, 0, 3)), left_leg=((52, 0, -4), (0, 0, -2)))
ERGUIDO = GIRA_ALTO.but(root=((0, 0, 0), (0, -.4, 0)), **legs(-14, 12, 7, 0))
ESTOURA = P(root=((0, 0, 0), (0, -3.4, 0)), body=((16, 0, 0), (0, 0, -1)), head=((-14, 0, 0), (0, 0, 0)), r=(14.5, 16, -4), sword=((.95, -.15, -.3), UP), l=("t", -14.5, 16.5, -3), stretch=5, **legs(40, -40, 12, 0))
clip("enter_mode_full", 4.4, [(0, GUARD), (.45, REZA, "s"), (1.05, REZA.but(body=((25, 0, 0), (0, 0, 0)))), (1.20, REZA.but(body=((26, 2, 1.5), (0, 0, 0)))), (1.32, REZA.but(body=((25, -2, -1.5), (0, 0, 0)))), (1.44, REZA.but(body=((27, 0, 0), (0, 0, 0)))),
                              (1.66, ERGUIDO, "o"), (1.95, ERGUIDO.but(body=((-12, 8, 5), (0, 0, .6)), r=(7, 32.5, 0))), (2.25, ERGUIDO.but(body=((-8, -8, -5), (0, 0, .6)), r=(3.4, 32.5, -3))), (2.55, ERGUIDO.but(body=((-14, 6, 4), (0, 0, .6)), r=(7, 33, -1))), (2.84, ERGUIDO.but(root=((0, 0, 0), (0, 1.4, 0)), body=((-20, 0, 0), (0, 0, 1)), r=(5.4, 33.5, 0))),
                              (3.0, ESTOURA, "i"), (3.34, after(ESTOURA)), (3.52, TO_RIGHT.but(root=((0, 0, 0), (0, -2, 0))), "s"), (3.66, AXILA.but(root=((0, 0, 0), (0, -1.8, 0))), "o"), (4.12, after(AXILA.but(root=((0, 0, 0), (0, -1.8, 0))), .2)), (4.4, GUARD)])
solto("enter_mode_full", Giro(BAIXO).para(.38, ESQUERDA, "o").para(1.44, ESQUERDA).para(1.60, (1, .1, 0), "o").roda(2.1, Y, 720, "i").roda(2.88, Y, 2160, "l").para(3.0, (.9, -.3, -.2), "i").para(3.34, (.8, -.55, -.1), "o").roda(3.56, Y, -330, "s").para(3.66, (-.05, -.2, 1), "o").para(4.12, (-.05, -.2, 1)).para(4.4, BAIXO, "i"))
clip("exit_mode_simple", 1.0, [(0, GUARD), (.20, TURN, "s"), (.42, guardar(0), "s"), (.60, guardar(1), "i"), (.74, guardar(1)), (1.0, STAND)])
solto("exit_mode_simple", Giro(BAIXO).roda(.30, X, -330, "s").para(.44, CIMA, "s").para(.58, tuple(PONTA), "i").para(1.0, BAIXO))
clip("exit_mode", 1.7, [(0, GUARD), (.12, MR, "o"), (.30, after(MR)), (.40, ML, "o"), (.56, after(ML)), (.74, TURN, "s"), (.94, guardar(0), "s"), (1.12, guardar(1), "i"), (1.30, guardar(1)), (1.7, STAND)])
solto("exit_mode", Giro(BAIXO).roda(.34, X, -900, "l").roda(.60, X, -720, "l").roda(.80, X, -180, "o").para(.96, CIMA).para(1.10, tuple(PONTA), "i").para(1.7, BAIXO))

TIMING = {
    "enter_mode_simple": dict(length=.9, draw=.28), "enter_mode_common": dict(length=2.8, draw=.94), "enter_mode_common2": dict(length=1.5),
    "enter_mode_full": dict(length=4.4, impact=3.0), "exit_mode_simple": dict(length=1.0, sheath=.60), "exit_mode": dict(length=1.7, sheath=1.12),
}
for _nome in sorted(UPPER) + ["skill2", "skill2_awake", "skill3", "skill3_awake", "leap", "hover", "dive", "dive_land"]:
    TIMING.setdefault(_nome, dict(length=SAMPLES[_nome][0]))


# ---------------------------------------------------------------- primeira pessoa
# F(mao direita, ponta, mao esquerda): x direita, y cima, z para LONGE do olho. V(...) e uma direcao nas mesmas contas.
def F(r, sword, l=(-13, -13, 7), **k):
    return P(body=((0, 0, 0), (0, -6.5, 4)), r=(r[0], 28 + r[1], 3 - r[2]), sword=((sword[0], sword[1], -sword[2]), k.get("edge", UP)), l=(l[0], 28 + l[1], 3 - l[2]), stretch=9)


def fp(name, length, keys, loop=False):
    clip("fp_" + name, length, keys, loop)


def slip(p, y=-.5):
    return p.but(r=tuple(np.array(p["r"], float) + (0, y, .3)))


FI = F((10.2, -8.0, 14), (-.24, .62, .75), (-11.5, -10.5, 15))
FI2 = F((10.3, -8.5, 13.8), (-.22, .64, .74), (-11.6, -11.0, 14.8))
fp("idle", 3.2, [(0, FI), (.8, FI2), (1.6, FI), (2.4, FI2), (3.2, FI)], True)
fp("walk", .8333, [(0, FI), (.21, F((10.7, -8.9, 13.6), (-.22, .62, .76), (-11.9, -11.3, 14.6))), (.42, FI), (.62, F((9.8, -8.9, 14.2), (-.26, .62, .76), (-11.1, -11.3, 15.2))), (.8333, FI)], True)
FR = F((11.2, -9.0, 13), (-.10, .35, 1), (-12, -12, 11))
fp("run", .5833, [(0, FR), (.15, F((11.6, -10.2, 12), (-.10, .30, 1), (-11.4, -10.6, 13))), (.29, FR), (.44, F((10.6, -10.2, 14), (-.12, .38, 1), (-12.6, -13, 9.6))), (.5833, FR)], True)
FA = F((11.4, -8.0, 13), (-.10, .85, .5), (-12, -8.5, 13))
FA2 = F((11.4, -7.4, 13), (-.10, .9, .45), (-12, -7.2, 13))
fp("jump", .6, [(0, FI), (.2, FA, "o"), (.6, FA)])
fp("fall", .6, [(0, FA), (.6, FA2)])
fp("fall_loop", 1.6, [(0, FA2), (.8, F((11.7, -7.0, 13), (-.10, .92, .42), (-12.4, -6.8, 13))), (1.6, FA2)], True)
FB = F((10.4, -5.0, 15), (-1, .05, .05), (-10.4, -4.6, 15))
fp("defend_start", .25, [(0, FI), (.25, FB, "o")])
fp("defend_loop", 3, [(0, FB), (1.5, F((10.3, -5.4, 15), (-1, .05, .05), (-10.3, -5.0, 15))), (3, FB)], True)
solto("fp_idle", lambda t: unit(gira((-.25, -1, -.1), (1, .2, .5 * math.sin(math.tau * t / 3.2)), 24 * math.sin(math.tau * t / 1.6) if t < 1.6 else -360 * ease((t - 1.6) / 1.6, "s"))))
solto("fp_walk", lambda t: unit(gira((-.15, -1, -.1), (1, 0, .4), 26 * math.sin(math.tau * t / .8333))))
solto("fp_run", lambda t: unit((.15 + .3 * math.sin(math.tau * t / .5833), -.75 + .25 * math.cos(math.tau * 2 * t / .5833), .55)))
solto("fp_jump", Giro((-.1, -1, 0)).roda(.45, X, -330, "o"))
solto("fp_fall", lambda t: unit((.1, 1, .2 + .2 * math.sin(t * 9))))
solto("fp_fall_loop", lambda t: unit((.2 * math.cos(t * math.tau / .8), 1, .2 + .3 * math.sin(t * math.tau / .8))))
solto("fp_defend_start", Giro((-.1, .2, -1)).para(.2, (-1, .03, 0), "o"))
solto("fp_defend_loop", Giro((-1, .03, 0)))

VR = F((14, -5.5, 12), (.72, .62, .30), (-9, -7.5, 14))
VL = F((-5.5, -5.0, 13), (-.78, .55, .30), (-12, -12, 10))
VM = F((3.4, -5.6, 17), (-.05, .22, 1), (-12.5, -12, 9))
VTR = F((14.2, -8.0, 12.5), (.92, .10, .36), (-12, -11, 10))
VTL = F((-6.4, -8.2, 13), (-.92, .10, .36), (-12, -13, 8))
VA = F((8.4, .2, 12), (-.05, .92, -.30), (-10, -6, 14))
VB = F((4.6, -8.6, 17), (-.08, -.05, 1), (-12.5, -11, 9))
fp("hit1", .55, [(0, FI), (.05, VR, "o"), (.10, VM, "l"), (.15, VTL, "o"), (.28, slip(VTL)), (.55, FI)])
solto("fp_hit1", Giro((.5, .2, -1)).para(.05, (.9, .15, .35), "o").roda(.10, Y, 76, "i").roda(.19, Y, 190, "o").roda(.30, Y, -40).para(.55, (-.25, -1, -.1)))
fp("hit2", .55, [(0, FI), (.05, VL, "o"), (.10, VM, "l"), (.15, VTR, "o"), (.28, slip(VTR)), (.55, FI)])
solto("fp_hit2", Giro((-.5, .2, -1)).para(.05, (-.9, .15, .35), "o").roda(.10, Y, -76, "i").roda(.19, Y, -190, "o").roda(.30, Y, 40).para(.55, (-.25, -1, -.1)))
fp("hit3", .85, [(0, FI), (.09, VA, "o"), (.15, slip(VA, .5)), (.20, VB, "i"), (.40, slip(VB)), (.85, FI)])
solto("fp_hit3", Giro((0, .2, -1)).roda(.10, X, -290, "o").roda(.15, X, -60).roda(.20, X, -140, "i").roda(.27, X, -50, "o").roda(.42, X, 36).para(.85, (-.25, -1, -.1)))
# O moinho: nos lados a roda fica de perfil, na frente ela abre inteira, um pouco abaixo da mira.
WR, WF, WL = F((11.2, -4.6, 16), (.10, .25, 1), (-12, -10, 12)), F((1.6, -7.2, 19), (-.04, .18, 1), (-12.5, -11, 11)), F((-9.0, -4.8, 17), (-.12, .25, 1), (-13, -13, 8))
PRESO[0] = False
for _n in ("skill1", "skill1_awake"):
    fp(_n, .8, [(0, WF), (.06, WR, "o"), (.19, slip(WR)), (.25, WF, "o"), (.39, slip(WF)), (.46, WL, "o"), (.59, slip(WL)), (.65, WF, "o"), (.8, WF)], True)
    solto("fp_" + _n, Giro(CIMA).roda(.2, X, -360, "l").roda(.4, Z, 360, "l").roda(.6, X, -360, "l").roda(.8, Z, -360, "l"))
PRESO[0] = True
fp("skill1_end", .55, [(0, WF), (.10, VR, "o"), (.26, slip(VR)), (.55, FI)])
solto("fp_skill1_end", Giro(CIMA).roda(.16, X, -400, "o").roda(.34, X, -150).para(.55, (-.25, -1, -.1)))
# Os giros do corpo: a camera nao roda, entao e o nunchaku que atravessa a tela, sempre da direita para a esquerda.
VS = lambda y, x=11: F((x, y, 15), (.75, .05, .65), (-13, -9, 12))


def varrida(nome, fim, batidas, ultimo):
    """Passadas da direita para a esquerda ate o ultimo golpe."""
    chaves, giro, antes = [(0, FI)], Giro((.4, .2, -.8)), 0
    for a, b in batidas:
        chaves += [(max(antes + .02, a - .05), VR, "s"), ((a + b) / 2, VM, "l"), (b, VTL, "l")]
        antes = b
    giro.para(batidas[0][0] - .04, (1, .1, .1), "o")
    for (a, b), prox in zip(batidas, [x[0] for x in batidas[1:]] + [ultimo - .08]):
        giro.roda(b, Y, 200, "l").roda(prox, Y, 160, "l")
    chaves += [(ultimo - .07, VR, "s"), (ultimo, VM.but(r=(5, 28 - 4, 3 - 18)), "i"), (ultimo + .22, slip(VM)), (fim, FI)]
    giro.roda(ultimo, Y, 84, "i").roda(ultimo + .1, Y, 24, "o").para(fim, (-.25, -1, -.1))
    fp(nome, fim, chaves)
    solto("fp_" + nome, giro)


varrida("skill2", 2.0, [(.20, .36), (.50, .64), (.78, .92), (1.06, 1.20)], 1.50)
varrida("skill2_awake", 2.45, [(.26, .40), (.52, .66), (.78, .90), (1.02, 1.16), (1.28, 1.40), (1.54, 1.68)], 1.90)
fp("skill3", 1.3, [(0, FI), (.20, VA, "o"), (.32, slip(VA, .6)), (.40, VB.but(r=(4.6, 28 - 11, 3 - 17)), "i"), (.47, slip(VB)), (.60, F((12, -1.5, 14), (.4, .9, .2), (-12, -2, 13)), "s"), (.645, F((12, -1.2, 14), (.4, .9, .2), (-12, -1.6, 13))), (.70, F((13.6, -10, 14), (.85, -.1, .5), (-13.4, -10, 14)), "i"), (.76, F((13.8, -11, 14), (.85, -.15, .5), (-13.6, -11, 14)), "o"), (1.02, F((13.6, -10.4, 14), (.85, -.1, .5), (-13.4, -10.4, 14))), (1.3, FI)])
solto("fp_skill3", Giro((0, .2, -1)).roda(.22, X, -290, "o").roda(.33, X, -70).roda(.40, X, -130, "i").para(.45, (0, .1, -1), "o").roda(.60, X, 200, "s").roda(.70, X, 130, "i").para(.80, (.8, -.5, -.3), "o").para(1.3, (-.25, -1, -.1)))
FM = lambda s: F((9 if s < 0 else -2, -3.4, 16), (.4 if s < 0 else -.5, .8, .4), (-12, -9, 12 + 2 * s))
fp("skill3_awake", 2.6, [(0, FI), (.20, VA, "o"), (.32, slip(VA, .6)), (.40, VB.but(r=(4.6, 28 - 11, 3 - 17)), "i"), (.47, slip(VB)), (.60, F((12, -1.5, 14), (.4, .9, .2), (-12, -2, 13)), "s"), (.70, F((13.6, -10, 14), (.85, -.1, .5), (-13.4, -10, 14)), "i"), (.95, FM(-1)), (1.20, FM(1)), (1.45, FM(-1)),
                         (1.68, F((8.6, 1, 14), (0, 1, 0), (-11, -1, 14), edge=FRENTE)), (1.83, F((8.6, 1.6, 14), (0, 1, 0), (-11, -.4, 14), edge=FRENTE)), (1.90, F((13.6, -11, 14), (.85, -.2, .5), (-13.4, -11, 14)), "i"), (2.25, F((13.6, -10.4, 14), (.85, -.1, .5), (-13.4, -10.4, 14))), (2.6, FI)])
solto("fp_skill3_awake", Giro((0, .2, -1)).roda(.22, X, -290, "o").roda(.33, X, -70).roda(.40, X, -130, "i").para(.45, (0, .1, -1), "o").roda(.60, X, 200, "s").roda(.70, X, 130, "i").para(.80, (.8, .2, -.3), "o").roda(.95, Z, 200).roda(1.20, Z, -360).roda(1.45, Z, 360).para(1.60, CIMA).para(1.83, CIMA).roda(1.92, X, -150, "i").para(2.05, (.8, -.5, -.3), "o").para(2.6, (-.25, -1, -.1)))
# No ar a roda passa no alto da tela e deixa o alvo livre embaixo.
VH = F((10.2, .8, 16), (-.08, 1, .05), (-12.5, -9.5, 13), edge=FRENTE)
fp("leap", .5, [(0, FI), (.10, F((9, -9, 13), (-.1, 1, .2), (-10, -11, 12), edge=FRENTE), "o"), (.26, VH, "o"), (.5, VH)])
solto("fp_leap", Giro((-.25, -1, -.1)).para(.10, (1, .1, 0), "o").roda(.5, Y, 680, "l"))
fp("hover", 1.6, [(0, VH), (.8, F((10.6, .3, 16), (-.04, 1, .05), (-12.2, -8.5, 13), edge=FRENTE)), (1.6, VH)], True)
solto("fp_hover", lambda t: unit(gira((1, .02, 0), Y, 320 + 360 * 8 * t / 1.6)))
VD = F((8, 1.5, 13), (0, .8, -.5), (-9, -5, 15))
fp("dive", .6, [(0, VH), (.14, VD, "s"), (.6, VD)])
solto("fp_dive", Giro((1, .1, 0)).para(.14, (.1, .8, .5), "o").para(.6, (.05, 1, .2)))
VG = F((4.6, -11, 17), (-.05, -.2, 1), (-11, -11, 12))
fp("dive_land", .7, [(0, VG), (.28, slip(VG)), (.7, FI)])
solto("fp_dive_land", Giro((0, -.1, -1)).para(.06, (0, .35, -1), "o").para(.16, (0, -.05, -1), "i").para(.7, (-.25, -1, -.1)))
VC = F((4.6, -3.6, 18), (-.08, .22, 1), (-12, -10, 11))
fp("skill5", 1.5, [(0, FI), (.16, VA, "o"), (.24, slip(VA, .5)), (.30, VB, "i"), (.44, slip(VB)), (.58, F((9.4, .4, 13), (.05, .95, .2), (-10, -2, 14)), "s"), (.72, F((9.4, .9, 13), (.05, .95, .2), (-10, -1.4, 14))), (.84, VC, "o"), (1.14, slip(VC)), (1.5, FI)])
solto("fp_skill5", Giro((0, .2, -1)).roda(.17, X, -290, "o").roda(.24, X, -60).roda(.30, X, -140, "i").para(.36, (0, -.1, -1), "o").roda(.60, X, 180, "s").roda(.72, X, 30).roda(.86, X, -160, "i").roda(1.14, Z, 360).para(1.5, (-.25, -1, -.1)))
VE = F((10.6, -4.6, 15), (-1, .02, .03), (-10.6, -4.4, 15))
fp("skill6", .9, [(0, FI), (.18, VE, "o"), (.34, F((11.4, -4.7, 15), (-1, .02, .03), (-11.4, -4.5, 15))), (.40, F((15, -4, 13), (.8, .5, .3), (-15, -4, 13)), "o"), (.56, F((14.6, -4.6, 13), (.8, .5, .3), (-14.6, -4.6, 13))), (.9, FI)])
solto("fp_skill6", Giro(FRENTE).para(.15, (-1, .02, 0), "o").para(.34, (-1, .02, 0)).roda(.44, Z, -200, "o").roda(.66, Z, -160, "s").para(.9, (-.25, -1, -.1)))
V7 = lambda a: F((9.8 + 2 * math.cos(a), .8, 16 - 2 * math.sin(a)), (-.06, 1, .05), (-12.5 + math.cos(a), -9 + 1.5 * math.sin(a), 13), edge=FRENTE)
fp("skill7", 4.1, [(0, FI), (.30, VH, "s")] + [(.30 + .30 * i, V7(i * 1.6)) for i in range(1, 9)] + [(2.90, F((6, 1.6, 12), (0, .8, -.5), (-2, 1.2, 12)), "s"), (3.02, F((6, 2.2, 12), (0, .8, -.5), (-2, 1.8, 12))), (3.10, F((4.4, -9.4, 17), (-.05, -.05, 1), (-1, -9.8, 16)), "i"), (3.55, F((4.4, -10, 17), (-.05, -.05, 1), (-1, -10.4, 16))), (4.1, FI)])
solto("fp_skill7", Giro((-.25, -1, -.1)).para(.24, (1, .05, 0)).roda(1.2, Y, 1440, "i").roda(2.72, Y, 2880, "l").para(2.92, (.1, .6, .8), "o").para(3.03, (.05, .7, .7)).roda(3.10, X, -140, "i").para(3.2, (0, .15, -1), "o").para(3.5, (0, -.1, -1)).para(4.1, (-.25, -1, -.1)))


def fn(k, down=0):
    return F((-7.5 - 3 * k, -9 - 5 * k - down, 13 - 2 * k), (-.1, -.9, .3), (-13, -12, 8), edge=FRENTE)


FT = F((3, -6.5, 15), (-.5, .7, .4), (-12, -12, 9))
fp("enter_mode_simple", .9, [(0, fn(1, 12)), (.22, fn(1), "o"), (.28, fn(1)), (.38, fn(0), "o"), (.50, VTR, "o"), (.64, slip(VTR)), (.9, FI)])
solto("fp_enter_mode_simple", Giro(BAIXO).para(.30, BAIXO).roda(.52, (.3, 0, 1), 200, "o").roda(.74, X, -360, "s").para(.9, (-.25, -1, -.1)))
fp("exit_mode_simple", 1.0, [(0, FI), (.20, FT), (.42, fn(0)), (.60, fn(1), "i"), (.74, fn(1)), (1.0, fn(1, 12))])
solto("fp_exit_mode_simple", Giro((-.25, -1, -.1)).roda(.30, X, -330, "s").para(.58, BAIXO).para(1.0, BAIXO))
fp("exit_mode", 1.7, [(0, FI), (.12, WR, "o"), (.30, slip(WR)), (.40, WL, "o"), (.56, slip(WL)), (.74, FT, "s"), (.94, fn(0), "s"), (1.12, fn(1), "i"), (1.30, fn(1)), (1.7, fn(1, 12))])
solto("fp_exit_mode", Giro(BAIXO).roda(.34, X, -900, "l").roda(.60, X, -720, "l").roda(.80, X, -180, "o").para(1.10, BAIXO).para(1.7, BAIXO))

# ---------------------------------------------------------------- escreve o bastao solto em cada clipe: a direcao, vista do tronco, no canal position
for _n, (_length, _loop, _samples) in list(SAMPLES.items()):
    if _n not in SOLTO:
        raise SystemExit(f"ERRO: {_n} nao diz o que o bastao solto faz (solto)")
    _giro, _corpo = SOLTO[_n]
    for _t, _s in _samples:
        _d = unit(_giro(_t))
        if not _corpo:
            _d = world({k: v for k, v in _s.items() if ":" not in k})["torso"][0].T @ _d
        _s["flail_item"] = (np.zeros(3), _d * 16)
    store(_n, _length, _loop, _samples)
