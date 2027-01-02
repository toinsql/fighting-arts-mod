# Poses do Bastao. Quem le: tools/estilos/animar.py. Depois de mudar qualquer coisa aqui, rode:
#     python tools/estilos/animar.py bastao
#
# Como ler uma pose e uma lista de clipe: o comeco de tools/art/esgrima_anim.py e o guia 03-ANIMACOES.
# O que so este estilo tem e a trilha do bastao, staff(...): em cada instante, o comprimento dele, onde a mao segura
# (0 = no meio, positivo = a ponta da frente fica mais longe) e quantos graus ele ja girou dentro da mao. O giro acontece
# no plano formado pela direcao do bastao e pelo segundo vetor de sword. O jogo le tudo isso do styles/bastao_timing.json.

# ---------------------------------------------------------------- escolhas do estilo
BAINHA = COSTAS = False
SEGUNDA_MAO[0] = 9.0
pendurar((-5.4, 12.4, -1.2), (.05, -.95, -.30))
UPPER = set("hit1 hit2 hit3 skill2 skill2_awake catch catch_awake skill5 skill6 skill6_escudo".split())
OPEN, SHUT, OUTW = 32.0, 8.5, (1, 0, 0)
STAFF, TIMING = {}, {}


def staff(name, *keys, eyes=None):
    """keys: (segundo, comprimento, onde segura, giro, jeito de chegar). eyes: o mesmo para a primeira pessoa, se for outro."""
    def track(keys):
        length = max(k[0] for k in keys)
        out = []
        for i in range(round(length * 40) + 1):
            t = min(length, i / 40)
            j = max(0, sum(1 for k in keys if k[0] <= t + 1e-9) - 1)
            if j + 1 < len(keys):
                a, b = keys[j], keys[j + 1]
                f = ease((t - a[0]) / (b[0] - a[0]), b[4] if len(b) > 4 else "s")
                out.append([round(t, 3)] + [round(a[n] + (b[n] - a[n]) * f, 2) for n in (1, 2, 3)])
            else:
                out.append([round(t, 3)] + [round(float(v), 2) for v in keys[-1][1:4]])
        lean = [out[0]]
        for a, b, c in zip(out, out[1:], out[2:] + [None]):
            if c is None or max(abs(b[n] - (a[n] + c[n]) / 2) for n in (1, 2, 3)) > .02:
                lean.append(b)
        return [v for k in lean for v in k]
    STAFF[name] = dict(staff=track(keys), **(dict(eyes=track(eyes)) if eyes else {}))


def legs(front, back, spread=3, turn=0):
    return dict(right_leg=((front, turn, spread), (0, 0, 0)), left_leg=((back, turn, -spread), (0, 0, 0)))


# ---------------------------------------------------------------- poses paradas
# A guarda do caderno: curvado, o bastao arrastando a ponta no chao atras e a outra mao aberta na frente.
GUARD = P(root=((0, 0, 0), (0, -1.0, 0)), body=((15, -34, 2), (0, 0, 0)), head=((-9, 30, 0), (0, 0, 0)),
          r=(9.4, 13.4, 5.2), sword=((.42, -.56, .74), UP), l=(-4.6, 20.5, -11.5), stretch=4, **legs(-24, 19, 5, -12))
LOW = GUARD.but(root=((0, 0, 0), (0, -3.0, 1)), body=((27, -38, 2), (0, 0, 0)), head=((-20, 33, 0), (0, 0, 0)), r=(9.6, 11.4, 5.8), sword=((.48, -.42, .80), UP), l=(-4.8, 16.5, -12),
                right_leg=((-44, -10, 5), (0, 0, 2)), left_leg=((42, -10, -5), (0, 0, -2)))
STAND = P(root=((0, 0, 0), (0, 0, 0)), body=((0, 0, 0), (0, 0, 0)), head=((0, 0, 0), (0, 0, 0)), r=(6.4, 12.7, -.8), l=(-6.4, 12.7, -.8), sword=(-.1, -.6, -1), **legs(0, 0, 1.5))


def breathe(p, d=.4):
    q = p.but(root=(p["root"][0], tuple(np.array(p["root"][1]) + (0, -d, 0))), r=tuple(np.array(p["r"], float) + (0, -d * .6, .2)), l=tuple(np.array(p["l"], float) + (0, -d * 2.2, .3)))
    q["body"] = (tuple(np.array(p["body"][0], float) + (2.0, 1.4, 0)), p["body"][1])
    return q


def other(p):
    (a, x), (b, y) = p["right_leg"], p["left_leg"]
    return p.but(right_leg=((b[0], a[1], a[2]), y), left_leg=((a[0], b[1], b[2]), x))


clip("idle", 3.2, [(0, GUARD), (1.6, breathe(GUARD)), (3.2, GUARD)], loop=True)
clip("idle2", 3.2, [(0, other(GUARD)), (1.6, other(breathe(GUARD))), (3.2, other(GUARD))], loop=True)
clip("idle_crouch", 3.2, [(0, LOW), (1.6, breathe(LOW, .25)), (3.2, LOW)], loop=True)
clip("idle_crouch2", 3.2, [(0, other(LOW)), (1.6, other(breathe(LOW, .25))), (3.2, other(LOW))], loop=True)

# ---------------------------------------------------------------- andar, correr, pular: as pernas sao as do mod
ARMS = dict(r=("t", 9.2, 13.6, 3.4), sword=((.30, -.50, .82), UP), l=("t", -5.6, 19.0, -9.5))
moving("walk", ARMS, sway=(.2, .5, 1.5), lean=(7, -14, 0), keep=.8)
moving("walk_left", ARMS, sway=(0, .3, .5), lean=(7, -16, 0), keep=.8)
moving("walk_right", ARMS, sway=(0, .3, .5), lean=(7, -16, 0), keep=.8)
moving("walk_back", ARMS, sway=(0, .3, .6), lean=(3, -16, 0), keep=.8)
moving("walk_crouch", ARMS, sway=(0, .2, .4), lean=(9, -16, 0))
# Correndo, o bastao deita para tras debaixo do braco.
moving("run", dict(r=("t", 8.6, 14.2, 2.5), sword=((.16, -.06, 1), UP), l=("t", -8.4, 17.5, -3)), sway=(.3, .9, 4.6), lean=(13, 0, 0))
AIR = dict(r=("t", 10.5, 21, 1), sword=((.50, .35, .80), UP), l=("t", -10, 23, -4))
moving("jump", AIR)
moving("fall", AIR)
moving("fall_loop", dict(AIR, l=("t", -11, 26, -1)), sway=(.4, .6, .5))
LAND = dict(r=("t", 9.4, 14, 3), sword=((.42, -.35, .80), UP), l=("t", -6, 13, -9))
moving("fall_ground", LAND)
moving("fall_ground_walk_transition", LAND)

# Defesa: o bastao deitado na frente do rosto, com as duas maos.
BLOCK = GUARD.but(body=((-3, -8, 0), (0, 0, 0)), head=((2, 6, 0), (0, 0, 0)), r=(8.2, 21.5, -8.6), sword=((-1, .16, -.04), UP), l=(-7.6, 24, -8.6), root=((0, 0, 0), (0, -1.4, 1)))
clip("defend_start", .25, [(0, GUARD), (.25, BLOCK, "o")])
clip("defend_loop", 3, [(0, BLOCK), (1.5, BLOCK.but(r=(8.2, 21.1, -8.6), l=(-7.6, 23.6, -8.6))), (3, BLOCK)], loop=True)
staff("defend_start", (0, OPEN, 8, 0), (.25, 34, 8.2, 0, "o"))
staff("defend_loop", (0, 34, 8.2, 0), (3, 34, 8.2, 0))

# ---------------------------------------------------------------- pecas dos golpes
RIGHT = GUARD.but(body=((-5, -66, 6), (0, 0, 1.0)), head=((3, 58, -3), (0, 0, 0)), r=(12.6, 19.5, 8.5), sword=((.80, .18, .62), UP), l=("t", -5, 20, -10.5), stretch=5)       # armado atras da direita
LEFT = GUARD.but(body=((-3, 66, -7), (0, 0, .8)), head=((2, -58, 5), (0, 0, 0)), r=(-8.0, 20.5, -4.5), sword=((-.84, .26, .50), UP), l=("t", -10, 17, 5), stretch=5)           # armado atras da esquerda
CROSS = GUARD.but(body=((10, 4, 0), (0, 0, -1.2)), head=((-7, -3, 0), (0, 0, 0)), r=(5.5, 18.0, -14.5), sword=((.06, -.02, -1), UP), l=("t", -10, 19, 5), stretch=5)             # passando pela frente
TO_LEFT = GUARD.but(body=((19, 58, -7), (0, 0, -1.6)), head=((-13, -50, 5), (0, 0, 0)), r=(-5.0, 16.5, -11.5), sword=((-.97, -.08, -.10), UP), l=("t", -11, 19, 7), stretch=5)   # acabou na esquerda
TO_RIGHT = GUARD.but(body=((18, -54, 8), (.4, 0, -1.6)), head=((-12, 47, -5), (0, 0, 0)), r=(14.2, 16.0, -5.5), sword=((.98, -.10, .06), UP), l=("t", -9, 18, -7), stretch=5)    # acabou na direita
ABOVE = GUARD.but(body=((-26, 6, 0), (0, 0, 1.8)), head=((12, -5, 0), (0, 0, 0)), r=(2.8, 31.5, 1.5), sword=((-.04, .42, .90), UP), stretch=6, junto=1)                          # atras da cabeca
BELOW = GUARD.but(body=((42, 8, 0), (0, 0, -2.6)), head=((-32, -6, 0), (0, 0, 0)), r=(2.2, 11.5, -14), sword=((0, -.36, -1), UP), stretch=6, junto=1)                            # no chao
RAISED = GUARD.but(body=((-12, -6, 0), (0, 0, .8)), head=((-14, 5, 0), (0, 0, 0)), r=(2.6, 33, -3.5), sword=((0, 1, -.05), (1, 0, 0)), l=("t", -11, 18, 4), stretch=5)          # de pe, erguido
TAP = GUARD.but(body=((20, -18, 0), (0, 0, -.6)), head=((-14, 14, 0), (0, 0, 0)), r=(8.6, 13.5, -8.5), sword=((0, 1, 0), (0, 0, 1)), l=("t", -10, 19, 4), stretch=4)              # a ponta de baixo bate no chao
WHEEL_L = GUARD.but(body=((6, 34, -3), (0, 0, 0)), head=((-4, -30, 3), (0, 0, 0)), r=(-2.5, 20.5, -12.5), sword=((-.95, .05, -.25), UP), l=("t", -11, 15, 4))                     # a roda gira na esquerda
WHEEL_R = GUARD.but(body=((5, -34, 3), (0, 0, 0)), head=((-4, 31, -2), (0, 0, 0)), r=(13.5, 20.5, -6.5), sword=((.95, .05, -.10), UP), l=("t", -9, 16, -5))                       # a roda gira na direita


def after(p, down=.8, turn=3):
    """A mesma pose um pouco mais adiante: nada fica congelado."""
    (x, y, z), at = p["body"]
    q = np.array(p["r"], float) + (0, -down, .6)
    return p.but(body=((x + 2, y + (turn if y > 0 else -turn), z), at), r=tuple(q))


# ---------------------------------------------------------------- clique: um lado, gira, outro lado, gira, chao. Acertam em 0.15, 0.15 e 0.30
clip("hit1", .86, [(0, GUARD), (.075, RIGHT, "o"), (.12, CROSS, "i"), (.17, TO_LEFT, "o"), (.28, after(TO_LEFT)), (.40, WHEEL_L, "s"), (.56, WHEEL_L.but(body=((7, 20, 0), (0, 0, 0)))), (.86, GUARD)])
staff("hit1", (0, OPEN, 8, 0), (.075, 30, 9, 0), (.13, 46, 15, 0, "o"), (.27, 44, 15, 0), (.40, OPEN, 3, -200, "i"), (.60, OPEN, 3, -660, "l"), (.86, OPEN, 8, -720, "o"))
clip("hit2", .90, [(0, WHEEL_L), (.08, LEFT, "o"), (.12, CROSS, "i"), (.175, TO_RIGHT, "o"), (.29, after(TO_RIGHT)), (.42, WHEEL_R, "s"), (.58, WHEEL_R.but(body=((7, -24, 0), (0, 0, 0)))), (.90, GUARD)])
staff("hit2", (0, OPEN, 5, 0), (.08, 30, 9, 0), (.13, 46, 15, 0, "o"), (.28, 44, 15, 0), (.42, OPEN, 3, -200, "i"), (.62, OPEN, 3, -660, "l"), (.90, OPEN, 8, -720, "o"))
clip("hit3", 1.10, [(0, WHEEL_R.but(junto=0)), (.15, ABOVE, "o"), (.24, after(ABOVE, -1.4)), (.30, BELOW, "i"), (.36, BELOW.but(r=(2.2, 13.2, -14), body=((38, 8, 0), (0, 0, -2.6))), "o"), (.42, BELOW, "s"), (.66, after(BELOW, .4)), (1.10, GUARD)])
staff("hit3", (0, OPEN, 4, 0), (.15, OPEN, 8, 0), (.24, 36, 10, 0), (.30, 50, 13, 0, "i"), (.64, 48, 13, 0), (.86, OPEN, 8, 0), (1.10, OPEN, 8, 0))

# ---------------------------------------------------------------- 1: Giro no Mastro. O mastro fica no centro do jogador e o corpo voa em volta dele
CRANK = GUARD.but(root=((0, 0, 0), (0, -2.5, 3)), body=((20, -58, 0), (0, 0, 0)), head=((-10, 50, 0), (0, 0, 0)), r=(9, 26, -2), sword=((.15, 1, .15), (0, 0, 1)), l=(1, 29, -5), stretch=6, right_leg=((-36, -10, 5), (0, 0, 2)), left_leg=((36, -10, -5), (0, 0, -2)))
PLANT = GUARD.but(solved=1, root=((0, 0, 0), (0, -2.5, 11)), body=((24, 0, 0), (0, 0, 0)), head=((-18, 0, 0), (0, 0, 0)), r=(0, 23, 0), sword=((0, 1, 0), (0, 0, 1)), l=(0, 15, 0), stretch=7, right_leg=((30, 0, 5), (0, 0, -2)), left_leg=((-32, 0, -5), (0, 0, 2)))
FLAG = P(solved=1, root=((78, 0, 0), (0, 5.5, -14.5)), body=((-8, 0, 0), (0, 0, 0)), head=((26, 0, 0), (0, 0, 0)), r=(0, 27, 0), sword=((0, 1, 0), (0, 0, 1)), l=(0, 17, 0), stretch=8, right_leg=((8, 0, 7), (0, 1, 0)), left_leg=((-26, 0, -7), (0, 1, 0)))
FLAG2 = FLAG.but(right_leg=((-26, 0, 7), (0, 1, 0)), left_leg=((8, 0, -7), (0, 1, 0)), body=((-4, 10, 0), (0, 0, 0)))
COIL = FLAG.but(root=((60, 0, 0), (0, 7.5, -11)), body=((20, 0, 0), (0, 0, 0)), right_leg=((84, 0, 3), (0, 2, -1)), left_leg=((76, 0, -3), (0, 2, -1)))
BOTH = FLAG.but(root=((92, 0, 0), (0, 8.5, -17)), body=((-14, 0, 0), (0, 0, 0)), right_leg=((-4, 0, 2), (0, 1, 0)), left_leg=((-4, 0, -2), (0, 1, 0)))


def orbit(a, b, turns):
    """Leva o corpo em volta do mastro. As maos estao no eixo, entao nao saem do lugar."""
    def go(t, s):
        k = max(0, min(1, (t - a) / (b - a)))
        k = .5 * k * k * (3 - 2 * k) + .5 * k
        w = math.radians(360 * turns * k)
        r, x = s["root"]
        s["root"] = (r + np.array([0, math.degrees(w), 0]), np.array([x[0] * math.cos(w) + x[2] * math.sin(w), x[1], -x[0] * math.sin(w) + x[2] * math.cos(w)]))
    return go


def pole(name, last, turns, end):
    """last = instante do coice com os dois pes, end = fim do clipe."""
    swap = [(.46 + .13 * i, FLAG2 if i % 2 else FLAG) for i in range(int((last - .20 - .46) / .13) + 1)]
    clip(name, end, [(0, GUARD), (.16, CRANK, "o"), (.24, CRANK.but(r=(9, 27.4, -2), l=(1, 30.4, -5))), (.30, PLANT, "i"), (.40, FLAG.but(root=((40, 0, 0), (0, 4, 2))), "o"), *swap,
                     (last - .10, COIL, "s"), (last, BOTH, "i"), (last + .12, BOTH.but(root=((80, 0, 0), (0, 9, -15)))), (end - .28, LOW.but(r=(0, 20, -7), l=(-2, 14, -7), sword=((.1, 1, 0), (0, 0, 1))), "s"), (end, GUARD)], over=orbit(.34, last + .08, turns))
    staff(name, (0, OPEN, 8, 0), (.16, 34, 0, 0), (.30, 50, 2, 0, "i"), (.42, 50, -2, 0), (last + .12, 50, -2, 0), (end - .22, OPEN, 0, 0), (end, OPEN, 8, 180),
          eyes=[(0, OPEN, 4, 0), (.16, 34, 2, 0), (.30, 60, 4, 0, "i"), (last + .12, 60, 4, 0), (end - .22, OPEN, 4, 0), (end, OPEN, 4, 0)])


pole("skill1", 1.10, 2, 1.50)
pole("skill1_awake", 1.35, 3, 1.75)

# ---------------------------------------------------------------- 2: Quique. Sai da mao em 0.30 e a mao espera aberta
REEL = GUARD.but(body=((-12, -76, 8), (0, 0, 1.4)), head=((6, 66, -4), (0, 0, 0)), r=(12.4, 28.5, 7), sword=((.35, .70, .60), (-.6, .5, -.3)), l=("t", -4, 21, -11), stretch=6)
FLUNG = GUARD.but(body=((36, 44, -8), (0, 0, -2.4)), head=((-28, -38, 6), (0, 0, 0)), r=(-1, 10.5, -16.5), sword=((-.2, -.5, -1), UP), l=("t", -11, 21, 8), stretch=6)
EMPTY = GUARD.but(body=((12, -14, 0), (0, 0, 0)), head=((-8, 12, 0), (0, 0, 0)), r=(8.6, 19.5, -11), sword=((0, .2, -1), UP), l=("t", -8.5, 15, -2))
for _n in ("skill2", "skill2_awake"):
    clip(_n, .80, [(0, GUARD), (.16, REEL, "o"), (.24, after(REEL, -.8, 4)), (.30, FLUNG, "i"), (.48, after(FLUNG)), (.80, EMPTY)])
    staff(_n, (0, OPEN, 8, 0), (.16, OPEN, 0, 200, "i"), (.30, OPEN, 0, 720, "l"), (.80, OPEN, 0, 720))
clip("await", 1.6, [(0, EMPTY), (.8, breathe(EMPTY.but(l=(-8, 16, -3)))), (1.6, EMPTY)], loop=True)
GRAB = EMPTY.but(body=((4, 18, 0), (0, 0, 0)), r=(8.5, 24.5, -12.5), l=("t", -9, 16, 3), stretch=5)
YANK = GUARD.but(body=((-8, -62, 6), (0, 0, 1.2)), head=((4, 54, -3), (0, 0, 0)), r=(14, 22, 5), sword=((.55, .55, .5), (-.5, .7, 0)), l=("t", -6, 20, -10), stretch=5)
clip("catch", .60, [(0, GRAB), (.10, YANK, "o"), (.28, after(YANK)), (.60, GUARD)])
staff("catch", (0, OPEN, 0, -900), (.10, OPEN, 0, -560, "l"), (.34, OPEN, 2, -40, "o"), (.60, OPEN, 8, 0))
# Desperto: pega e crava a ponta, e a terra fecha em quem esta preso (0.30).
clip("catch_awake", .95, [(0, GRAB), (.08, YANK, "o"), (.20, RAISED.but(r=(6, 32, -5)), "s"), (.30, TAP.but(body=((34, -10, 0), (0, 0, -1.4)), head=((-26, 8, 0), (0, 0, 0)), r=(6.5, 11, -10)), "i"), (.58, TAP.but(body=((32, -12, 0), (0, 0, -1.2)), head=((-24, 9, 0), (0, 0, 0)), r=(6.5, 11.4, -10))), (.95, GUARD)])
staff("catch_awake", (0, OPEN, 0, -900), (.08, OPEN, 0, -640, "l"), (.20, 34, 4, -360, "o"), (.30, 36, 6, -360, "i"), (.58, 36, 6, -360), (.95, OPEN, 8, -360))

# ---------------------------------------------------------------- 3: Bate-Estaca. Pula com ele fechado, e em 0.78 ele abre para baixo
SPRING = P(root=((0, 0, 0), (0, 0, 0)), body=((-8, 0, 0), (0, 0, 0)), head=((-16, 0, 0), (0, 0, 0)), r=("t", 3, 35, -2), sword=((0, -1, -.1), (0, 0, -1)), l=("t", -3, 34, -2), stretch=6, right_leg=((-14, 0, 2), (0, -1, 0)), left_leg=((16, 0, -2), (0, 0, 0)))
BALL = P(root=((0, 0, 0), (0, 0, 0)), body=((38, 0, 0), (0, 0, 0)), head=((20, 0, 0), (0, 0, 0)), r=("t", 3, 17, -9), sword=((0, -1, -.1), (0, 0, -1)), l=("t", -3, 17, -9), stretch=4, right_leg=((96, 0, 4), (0, 4, -3)), left_leg=((88, 0, -4), (0, 4, -3)))
HANG = SPRING.but(body=((-30, 0, 0), (0, 0, 1)), head=((26, 0, 0), (0, 0, 0)), r=("t", 2.2, 36, 3), l=("t", -2.2, 35, 3), sword=((0, -1, .25), (0, 0, -1)), right_leg=((-46, 0, 6), (0, 1, 1)), left_leg=((-30, 0, -6), (0, 0, 1)))
RAM = P(root=((0, 0, 0), (0, 2, 0)), body=((46, 0, 0), (0, 0, -1)), head=((-4, 0, 0), (0, 0, 0)), r=(1.6, 9.5, -4), sword=((0, -1, 0), (0, 0, -1)), l=(-1.6, 11.5, -4), stretch=6, right_leg=((74, 0, 14), (0, 3, -2)), left_leg=((66, 0, -14), (0, 3, -2)))
PERCH = P(root=((0, 0, 0), (0, 3, 0)), body=((30, 0, 0), (0, 0, 0)), head=((2, 0, 0), (0, 0, 0)), r=(0, 11, -5), sword=((0, -1, 0), (0, 0, -1)), l=("t", -13, 24, 2), stretch=6, right_leg=((88, 0, 12), (0, 3, -2)), left_leg=((20, 0, -10), (0, 1, 0)))
flip = lambda a, b, turns=-1: (lambda t, s: s.__setitem__("root", (s["root"][0] + np.array([360 * turns * ease(max(0, min(1, (t - a) / (b - a))), "s"), 0, 0]), s["root"][1])))
DROP = SPRING.but(body=((6, 10, 0), (0, 0, 0)), r=("t", 9, 20, -4), sword=((.3, .6, -.6), UP), l=("t", -11, 24, 0), right_leg=((30, 0, 5), (0, 1, 0)), left_leg=((-18, 0, -5), (0, 0, 0)))
clip("skill3", 1.45, [(0, GUARD), (.13, LOW, "o"), (.20, SPRING, "o"), (.32, BALL, "s"), (.48, BALL), (.58, HANG, "o"), (.73, HANG.but(body=((-35, 0, 0), (0, 0, 1)))), (.78, RAM, "i"), (1.00, RAM.but(root=((0, 0, 0), (0, 3.4, 0)))), (1.14, DROP, "o"), (1.45, DROP)], over=flip(.22, .56))
staff("skill3", (0, OPEN, 8, 0), (.10, OPEN, 8, 0), (.16, SHUT, 0, 0, "i"), (.73, SHUT, 0, 0), (.78, 62, 27, 0, "i"), (1.02, 62, 27, 0), (1.14, OPEN, 0, 0, "o"), (1.45, OPEN, 4, 360))
clip("skill3_awake", 2.05, [(0, GUARD), (.13, LOW, "o"), (.20, SPRING, "o"), (.32, BALL, "s"), (.48, BALL), (.58, HANG, "o"), (.73, HANG.but(body=((-35, 0, 0), (0, 0, 1)))), (.78, RAM, "i"), (.96, RAM.but(root=((0, 0, 0), (0, 3.4, 0)))),
                            (1.14, PERCH, "s"), (1.34, PERCH.but(l=("t", -13, 21, 3))), (1.45, SPRING.but(r=("t", 8, 31, -3), l=("t", -12, 27, 0)), "o"), (1.70, DROP, "s"), (2.05, DROP)], over=flip(.22, .56))
staff("skill3_awake", (0, OPEN, 8, 0), (.10, OPEN, 8, 0), (.16, SHUT, 0, 0, "i"), (.73, SHUT, 0, 0), (.78, 62, 27, 0, "i"), (1.38, 62, 27, 0), (1.52, OPEN, 0, 0, "o"), (2.05, OPEN, 4, 720))

# ---------------------------------------------------------------- 4: salto com vara, e na queda ele gira em cima da cabeca
VAULT = P(root=((-14, 0, 0), (0, 0, 0)), body=((-6, 0, 0), (0, 0, 0)), head=((-14, 0, 0), (0, 0, 0)), r=("t", 2.5, 9, -7), sword=((0, -1, .30), (0, 0, -1)), l=("t", -2.5, 12, -7), stretch=6, right_leg=((52, 0, 3), (0, 3, -2)), left_leg=((-12, 0, -3), (0, 0, 0)))
TUCK = BALL.but(r=("t", 7, 15, -8), sword=((.1, .2, -1), UP), l=("t", -7, 15, -8))
SPREAD = P(root=((0, 0, 0), (0, 0, 0)), body=((-8, 14, 0), (0, 0, 0)), head=((4, -10, 0), (0, 0, 0)), r=("t", 9, 33, -3), sword=((.8, .2, -.5), (.4, .1, .9)), l=("t", -13, 23, 0), right_leg=((34, 0, 5), (0, 2, 0)), left_leg=((-26, 0, -5), (0, 0, 0)))
clip("leap", 1.4, [(0, LOW.but(r=(2.5, 14, -7), sword=((0, -1, 0), (0, 0, -1)), l=(-2.5, 16, -7))), (.10, VAULT, "o"), (.26, VAULT.but(r=("t", 2.5, 8, -5), l=("t", -2.5, 11, -5))), (.38, TUCK), (.64, TUCK), (.84, SPREAD, "o"), (1.4, SPREAD.but(body=((-4, 18, 0), (0, 0, 0))))], over=flip(.24, .80))
staff("leap", (0, 24, 2, 0), (.06, 30, 8, 0), (.24, 74, 36, 0, "o"), (.36, 20, 0, 0, "i"), (.60, 20, 0, 0), (.84, 40, 0, 360), (1.4, 40, 0, 1440, "l"),
      eyes=[(0, 24, 2, 0), (.24, 60, 24, 0, "o"), (.36, 20, 0, 0, "i"), (.84, 40, 0, 360), (1.4, 40, 0, 1440, "l")])
GLIDE = P(root=((-16, 0, 0), (0, 0, 0)), body=((-4, 6, 0), (0, 0, 0)), head=((-4, -6, 0), (0, 0, 0)), r=("t", 3.0, 36.5, -2), sword=((0, 0, -1), (1, 0, 0)), l=("t", -13, 20, 3), stretch=7, right_leg=((-14, 0, 4), (0, 0, 0)), left_leg=((-40, 0, -4), (0, 1, 1)))
clip("glide", 1.2, [(0, GLIDE), (.6, GLIDE.but(l=("t", -13.5, 22.5, 2), right_leg=((-30, 0, 4), (0, 0, 0)), left_leg=((-20, 0, -4), (0, 1, 1)))), (1.2, GLIDE)], loop=True)
staff("glide", (0, 46, 0, 0), (1.2, 46, 0, 1440, "l"))
HAMMER = P(root=((8, 0, 0), (0, 0, 0)), body=((-34, 0, 0), (0, 0, 1)), head=((26, 0, 0), (0, 0, 0)), r=("t", 2.5, 34.5, 3), sword=((0, .30, 1), UP), l=("t", -2.5, 33, 1), stretch=6, right_leg=((-52, 0, 6), (0, 1, 1)), left_leg=((-34, 0, -6), (0, 0, 1)))
clip("dive", .6, [(0, SPREAD), (.12, HAMMER, "o"), (.6, HAMMER.but(body=((-38, 0, 0), (0, 0, 1))))])
staff("dive", (0, 40, 0, 0), (.12, 38, 11, 0), (.6, 40, 12, 0))
SMASH = BELOW.but(root=((0, 0, 0), (0, -4.5, 0)), right_leg=((52, 0, 8), (0, 0, -2)), left_leg=((-50, 0, -8), (0, 0, 2)))
clip("dive_land", .85, [(0, SMASH), (.06, SMASH.but(r=(2.2, 9.4, -14)), "o"), (.32, SMASH), (.85, GUARD)])
staff("dive_land", (0, 50, 13, 0), (.32, 48, 13, 0), (.85, OPEN, 8, 0))

# ---------------------------------------------------------------- 5: Pedreira. Bate em blocos que pulam do chao: 0.50 0.80 1.10 1.40 1.70 e o grande em 2.30
SMACK_L = CROSS.but(r=(4.5, 15.5, -14.5), body=((16, 2, 0), (0, 0, -1.4)), sword=((.05, -.10, -1), UP))
_k = [(0, GUARD), (.14, RAISED, "o"), (.24, TAP.but(body=((30, -18, 0), (0, 0, -1.2)), head=((-22, 14, 0), (0, 0, 0)), r=(8.6, 10.8, -8.5)), "i"), (.34, TAP), (.43, RIGHT, "s"), (.50, SMACK_L, "i"), (.54, TO_LEFT, "o")]
for _i, _t in enumerate((.80, 1.10, 1.40, 1.70)):
    _from, _to = (LEFT, TO_RIGHT) if _i % 2 == 0 else (RIGHT, TO_LEFT)
    _k += [(_t - .10, _from, "s"), (_t, SMACK_L, "i"), (_t + .04, _to, "o")]
BIGR = RIGHT.but(body=((-14, -84, 8), (0, 0, 1.6)), head=((8, 72, -4), (0, 0, 0)), r=(12, 25, 9), sword=((.62, .50, .70), UP), stretch=6)
_k += [(1.86, RAISED, "s"), (1.97, TAP.but(body=((34, -18, 0), (0, 0, -1.6)), head=((-26, 14, 0), (0, 0, 0)), r=(8.6, 10, -8.5)), "i"), (2.12, BIGR, "o"), (2.24, after(BIGR, -1, 4)), (2.30, SMACK_L.but(body=((24, 16, 0), (0, 0, -2.6))), "i"), (2.36, TO_LEFT.but(body=((26, 84, -9), (0, 0, -2.4)), head=((-18, -70, 6), (0, 0, 0))), "o"), (2.62, after(TO_LEFT, 1)), (3.0, GUARD)]
clip("skill5", 3.0, _k)
_s = [(0, OPEN, 8, 0), (.14, 34, 0, 0), (.24, 36, 7.5, 0, "i"), (.34, 34, 7, 0), (.43, OPEN, 8, 0)]
for _t in (.50, .80, 1.10, 1.40, 1.70):
    _s += [(_t, 44, 15, 0, "i"), (_t + .10, OPEN, 9, 0, "o")]
_s += [(1.86, 34, 0, 360), (1.97, 36, 8, 360, "i"), (2.12, 36, 8, 360), (2.30, 64, 24, 360, "i"), (2.50, 58, 22, 360), (3.0, OPEN, 8, 360)]
staff("skill5", *_s)

# ---------------------------------------------------------------- 6: Obra. Parede: crava e faz alavanca (0.40). Escudo: a roda em volta. Torre: crava e sobe junto
DIG = GUARD.but(body=((44, -14, 0), (0, 0, -2.4)), head=((-34, 10, 0), (0, 0, 0)), r=(3.2, 14.5, -11), sword=((0, -.80, -.60), UP), junto=1, stretch=6)
LEVER = GUARD.but(body=((-18, -10, 0), (0, 0, 1.6)), head=((-4, 8, 0), (0, 0, 0)), r=(3.0, 26, -9.5), sword=((0, .72, -.70), UP), junto=1, stretch=6)
clip("skill6", 1.45, [(0, GUARD), (.20, ABOVE, "o"), (.33, after(ABOVE, -1)), (.40, DIG, "i"), (.50, DIG.but(body=((48, -14, 0), (0, 0, -2.6)))), (.78, LEVER, "s"), (1.00, LEVER.but(r=(3.0, 27, -9.5), body=((-22, -10, 0), (0, 0, 1.8)))), (1.45, GUARD)])
staff("skill6", (0, OPEN, 8, 0), (.33, 34, 8, 0), (.40, 44, 9, 0, "i"), (.55, 44, 9, 0), (.80, 38, 11, 0), (1.05, 38, 11, 0), (1.45, OPEN, 8, 0))
MONK = GUARD.but(body=((8, 0, 0), (0, 0, 0)), head=((-4, 0, 0), (0, 0, 0)), r=(3.4, 19, -11), sword=((0, 1, 0), (1, 0, 0)), l=(-3.4, 23, -10.5), stretch=5)
clip("skill6_escudo", 1.20, [(0, GUARD), (.18, WHEEL_R, "o"), (.34, RAISED, "s"), (.48, WHEEL_L.but(junto=0), "s"), (.60, MONK.but(r=(3.4, 15.5, -11), l=(-3.4, 19.5, -10.5), body=((20, 0, 0), (0, 0, -1))), "i"), (.86, MONK), (1.20, GUARD)])
staff("skill6_escudo", (0, OPEN, 8, 0), (.12, OPEN, 0, 90), (.60, 34, 3, 1080, "l"), (.86, 34, 1, 1080), (1.20, OPEN, 8, 1080))
SURF = P(root=((0, 0, 0), (0, -4.5, 0)), body=((34, -26, 0), (0, 0, 0)), head=((-34, 22, 0), (0, 0, 0)), r=(6.5, 17, -7), sword=((0, 1, 0), (0, 0, 1)), l=(-13, 20, 4), stretch=5, right_leg=((-38, -18, 10), (0, 0, 2)), left_leg=((54, -18, -10), (0, 0, -3)))
clip("skill6_torre", 1.60, [(0, GUARD), (.16, RAISED.but(root=((0, 0, 0), (0, .6, 0))), "o"), (.30, SURF.but(root=((0, 0, 0), (0, -6, 0)), body=((44, -26, 0), (0, 0, 0))), "i"), (.55, SURF), (1.05, SURF.but(l=(-13, 23, 3), root=((0, 0, 0), (0, -3.8, 0)))), (1.25, RAISED, "o"), (1.60, GUARD)])
staff("skill6_torre", (0, OPEN, 8, 0), (.16, 34, 0, 0), (.30, 36, 2, 0, "i"), (1.05, 36, 2, 0), (1.25, 34, 0, 0), (1.60, OPEN, 8, 360))

# ---------------------------------------------------------------- 7: Coluna do Mundo. 0.70 crava, sobe ate 1.70, escolhe ate 2.20, tomba e bate em 2.80, e o bastaozinho volta em 3.40
TWIRL = RAISED.but(body=((-6, -4, 0), (0, 0, 0)), head=((-22, 3, 0), (0, 0, 0)), r=(1.6, 35.5, -2), l=(-1.6, 34.5, -2), sword=((0, 0, -1), (1, 0, 0)), stretch=7)
DRIVE = GUARD.but(root=((0, 0, 0), (0, -5, 0)), body=((48, 0, 0), (0, 0, -1.6)), head=((-10, 0, 0), (0, 0, 0)), r=(1.4, 8.5, -7), sword=((0, -1, 0), (0, 0, -1)), l=(-1.4, 11, -7), stretch=7, right_leg=((56, 0, 9), (0, 0, -3)), left_leg=((-46, 0, -9), (0, 0, 2)))
RIDE = P(root=((0, 0, 0), (0, -5, 0)), body=((40, 10, 0), (0, 0, 0)), head=((-26, -8, 0), (0, 0, 0)), r=(5, 3, -7), sword=((0, -1, 0), (0, 0, -1)), l=(-14, 17, 3), stretch=5, right_leg=((66, 10, 12), (0, 0, -4)), left_leg=((-34, 10, -10), (0, 1, 2)))
CRANE = P(root=((0, 0, 0), (0, 0, 0)), body=((-4, -20, 0), (0, 0, 0)), head=((8, 18, 0), (0, 0, 0)), r=("t", 13, 29, 2), sword=((0, 1, 0), (0, 0, 1)), l=("t", -13, 27, -2), stretch=4, right_leg=((92, 8, 6), (0, 3, -2)), left_leg=((-3, 0, -2), (0, 0, 0)))
LEAN = P(root=((-28, 0, 0), (0, -2, 0)), body=((22, -24, 0), (0, 0, 0)), head=((-16, 22, 0), (0, 0, 0)), r=("t", 12, 26, 5), sword=((0, 1, 0), (0, 0, 1)), l=("t", -11, 17, -9), stretch=5, right_leg=((-20, 0, 9), (0, 0, 0)), left_leg=((48, 0, -9), (0, 2, -2)))
HERO = P(root=((0, 0, 0), (0, -6.5, 0)), body=((46, -14, 0), (0, 0, 0)), head=((-22, 12, 0), (0, 0, 0)), r=("t", 11, 30, 8), sword=((0, 1, 0), (0, 0, 1)), l=(-4, 3.5, -11), stretch=6, right_leg=((-62, -8, 10), (0, 0, 3)), left_leg=((74, -8, -8), (0, 1, -5)))
RISE = GUARD.but(body=((6, -10, 0), (0, 0, 0)), head=((-16, 8, 0), (0, 0, 0)), r=(9, 29.5, -8), sword=((0, 1, -.2), (1, 0, 0)), l=("t", -9, 14, 2), stretch=5)
clip("skill7", 4.1, [(0, GUARD), (.20, TWIRL, "o"), (.50, TWIRL.but(r=(1.6, 36.5, -2), l=(-1.6, 35.5, -2))), (.62, RAISED.but(l=(0, 31, -3), sword=((0, -1, 0), (0, 0, -1))), "s"), (.70, DRIVE, "i"), (.86, DRIVE), (1.02, RIDE, "s"), (1.62, RIDE.but(l=(-14, 21, 2), root=((0, 0, 0), (0, -4, 0)))),
                     (1.80, CRANE, "o"), (2.16, CRANE.but(l=("t", -13, 30, -2))), (2.32, LEAN, "s"), (2.72, LEAN.but(l=("t", -12, 22, -7))), (2.80, HERO, "i"), (3.24, HERO.but(r=("t", 11, 31, 8))), (3.40, RISE, "s"), (3.62, WHEEL_R, "s"), (4.1, GUARD)])
staff("skill7", (0, OPEN, 8, 0), (.20, 40, 0, 120, "i"), (.56, 40, 0, 1440, "l"), (.64, 40, 6, 1440), (.70, 44, 12, 1440, "i"), (.84, 44, 12, 1440), (3.39, SHUT, 0, 1440, "l"), (3.48, SHUT, 0, 1440), (3.56, OPEN, 0, 1500, "o"), (3.85, OPEN, 3, 2160, "l"), (4.1, OPEN, 8, 2160))

# ---------------------------------------------------------------- guardar e sacar
_r, _o = world({})["waist"]
CABO, PONTA, CIMA = np.array(_o), tuple(-_r[:, 2]), tuple(_r[:, 1])


def guardar(k, **more):
    """A mao vai ate o bastaozinho na cintura. k: 1 = no lugar, 0 = acabou de sair."""
    puxa = CABO + np.array((1.5, 4.5, -5.0)) * (1 - k)
    return P(root=((0, 0, 0), (0, 0, 0)), body=((4, 14, 0), (0, 0, 0)), head=((12, 2, 0), (0, 0, 0)), r=tuple(puxa), sword=(PONTA, CIMA), l=("t", -9.5, 15, 3), stretch=8, line=True, **legs(6, -8, 3, 4)).but(**more)


GRIPPED, OUT = guardar(1), guardar(0)
SHOWN = TO_RIGHT.but(r=(14, 23, -5), sword=((.80, .50, -.2), UP), body=((-2, -30, 4), (0, 0, 0)), head=((2, 27, 0), (0, 0, 0)))
CHEST = STAND.but(body=((6, -10, 0), (0, 0, 0)), head=((20, 4, 0), (0, 0, 0)), r=(3.5, 19.5, -10.5), sword=((-1, .1, -.1), UP), l=("t", -7.5, 13, -2), stretch=4)
TOSS = CHEST.but(r=(4.5, 22, -11), head=((4, 2, 0), (0, 0, 0)), body=((0, -6, 0), (0, 0, 0)))
STAKE = P(root=((0, 0, 0), (0, 0, 0)), body=((-4, -16, 0), (0, 0, 0)), head=((-4, 14, 0), (0, 0, 0)), r=(12, 19, -5), sword=((0, 1, 0), (0, 0, 1)), l=("t", -7.2, 14.2, -3.4), stretch=4, **legs(-4, 6, 5))

# ---------------------------------------------------------------- entradas (F simples, X comum, V despertar) e saidas
clip("enter_mode_simple", .90, [(0, STAND), (.22, GRIPPED, "o"), (.28, GRIPPED), (.38, OUT, "o"), (.48, SHOWN, "o"), (.64, after(SHOWN)), (.90, GUARD)])
staff("enter_mode_simple", (0, SHUT, 0, 0), (.38, SHUT, 0, 0), (.47, 38, 6, 0, "o"), (.56, OPEN, 6, 0), (.90, OPEN, 8, 360))
# Acha o bastaozinho, joga para o alto girando, pega sem olhar, aperta: abre um lado, abre o outro. Roda em volta do corpo e finca.
clip("enter_mode_common", 2.9, [(0, STAND), (.30, GRIPPED, "s"), (.42, GRIPPED), (.60, CHEST, "s"), (.72, TOSS, "o"), (1.02, TOSS.but(r=(4.5, 20, -11))), (1.10, CHEST, "s"), (1.24, CHEST.but(r=(3.5, 18.8, -10.5))), (1.30, CHEST.but(body=((2, -16, 0), (0, 0, 0)), r=(5, 20.5, -11)), "o"),
                                (1.42, CHEST.but(body=((2, -16, 0), (0, 0, 0)), r=(5, 20.2, -11))), (1.47, CHEST.but(body=((-2, -4, 0), (0, 0, 0)), head=((2, 2, 0), (0, 0, 0)), r=(3, 21, -12)), "o"), (1.62, WHEEL_R, "s"), (1.80, RAISED, "s"), (1.96, WHEEL_L, "s"), (2.10, RAISED.but(r=(10, 30, -4)), "s"), (2.20, STAKE.but(r=(12, 17, -5), body=((8, -16, 0), (0, 0, 0))), "i"), (2.30, STAKE, "o"), (2.58, STAKE), (2.9, GUARD)])
staff("enter_mode_common", (0, SHUT, 0, 0), (.66, SHUT, 0, 0), (1.06, SHUT, 0, 1080, "l"), (1.26, SHUT, 0, 1080), (1.31, 22, 6.8, 1080, "o"), (1.43, 21, 6.5, 1080), (1.48, 36, 0, 1080, "o"), (1.56, OPEN, 0, 1100), (2.10, OPEN, 0, 2160, "l"), (2.20, 34, -2, 2160, "o"), (2.58, 34, -2, 2160), (2.9, OPEN, 8, 2160))
# Do simples para o comum: um giro em volta do corpo e a ponta no chao.
clip("enter_mode_common2", 1.5, [(0, GUARD), (.22, WHEEL_R, "s"), (.42, RAISED, "s"), (.58, WHEEL_L, "s"), (.74, RAISED.but(r=(10, 30, -4)), "s"), (.84, STAKE.but(r=(12, 17, -5), body=((8, -16, 0), (0, 0, 0))), "i"), (.94, STAKE, "o"), (1.18, STAKE), (1.5, GUARD)])
staff("enter_mode_common2", (0, OPEN, 8, 0), (.20, OPEN, 0, 90), (.74, OPEN, 0, 1170, "l"), (.84, 34, -2, 1170, "o"), (1.18, 34, -2, 1170), (1.5, OPEN, 8, 1170))
# O despertar. Fecha o bastao, agacha e encosta a pontinha no chao, escuta. A terra responde. Ele abre para cima e bate em 3.00. Acaba com ele atravessado nos ombros.
CLOSE = GUARD.but(body=((4, -8, 0), (0, 0, 0)), head=((16, 6, 0), (0, 0, 0)), r=(5, 19, -10), sword=((0, -1, -.1), (0, 0, -1)), l=("t", -8, 13, -2))
KNEEL = P(root=((0, 0, 0), (0, -6.8, 0)), body=((40, -6, 0), (0, 0, 0)), head=((14, 4, 0), (0, 0, 0)), r=(3.5, 6.4, -12.5), sword=((0, -1, 0), (0, 0, -1)), l=("t", -8.5, 13, -3), stretch=5, right_leg=((-64, -6, 7), (0, 0, 3)), left_leg=((78, -6, -7), (0, 1, -5)))
HEAR = KNEEL.but(head=((24, 22, 8), (0, 0, 0)))
SHAKE = KNEEL.but(body=((34, -4, 2), (0, 0, 0)), head=((-6, 0, 0), (0, 0, 0)), r=(3.5, 7.6, -12.5))
PULL = P(root=((0, 0, 0), (0, 1.5, 0)), body=((-26, 0, 0), (0, 0, 1.2)), head=((-16, 0, 0), (0, 0, 0)), r=(2, 35.5, -2), sword=((0, 1, .25), (0, 0, 1)), l=(-2, 31, -2), stretch=7, **legs(-10, 12, 6))
QUAKE = BELOW.but(root=((0, 0, 0), (0, -5, -1)), body=((50, 6, 0), (0, 0, -3)), right_leg=((54, 6, 8), (0, 0, -2)), left_leg=((-52, 6, -8), (0, 0, 2)))
YOKE = P(root=((0, 0, 0), (0, -.6, 0)), body=((-4, -22, 0), (0, 0, 0)), head=((6, 20, -3), (0, 0, 0)), r=(13.5, 27.5, 2), sword=((-1, .03, .05), UP), l=(-12.5, 28.5, 1), stretch=6, **legs(-12, 12, 7, -8))
clip("enter_mode_full", 4.6, [(0, GUARD), (.28, CLOSE, "s"), (.44, CLOSE.but(r=(5, 18, -10))), (.80, KNEEL, "s"), (1.25, HEAR, "s"), (1.70, HEAR), (1.82, SHAKE, "o"), (1.95, KNEEL), (2.07, SHAKE.but(body=((32, -8, -3), (0, 0, 0))), "o"), (2.20, KNEEL), (2.30, SHAKE, "o"), (2.42, KNEEL.but(body=((44, -6, 0), (0, 0, 0)), head=((2, 4, 0), (0, 0, 0))), "s"),
                              (2.64, PULL, "o"), (2.90, PULL.but(body=((-31, 0, 0), (0, 0, 1.6)), r=(2, 36.5, 0), l=(-2, 32, 0), sword=((0, .7, .7), (0, 0, 1)))), (3.0, QUAKE, "i"), (3.10, QUAKE.but(r=(2.2, 9.5, -14)), "o"), (3.50, QUAKE), (3.78, RAISED, "s"), (3.98, YOKE, "o"), (4.34, YOKE.but(body=((-7, -22, 0), (0, 0, 0)))), (4.6, GUARD)])
staff("enter_mode_full", (0, OPEN, 8, 0), (.26, OPEN, 0, 0), (.33, SHUT, 0, 0, "i"), (2.46, SHUT, 0, 0), (2.62, 44, 8, 0, "o"), (2.90, 46, 10, 0), (3.0, 58, 17, 0, "i"), (3.50, 56, 16, 0), (3.66, 36, 0, 0), (3.98, 36, 13, 360, "l"), (4.34, 36, 13, 360), (4.6, OPEN, 8, 360))
TURN = WHEEL_L.but(body=((2, 10, 0), (0, 0, 0)), head=((6, -4, 0), (0, 0, 0)), r=(2, 21, -12))
clip("exit_mode_simple", 1.1, [(0, GUARD), (.22, TURN, "s"), (.40, TURN.but(r=(2, 20, -12))), (.56, guardar(0), "s"), (.74, guardar(1), "s"), (.84, guardar(1)), (1.1, STAND)])
staff("exit_mode_simple", (0, OPEN, 8, 0), (.30, OPEN, 0, 360), (.36, SHUT, 0, 360, "i"), (.56, SHUT, 0, 720), (1.1, SHUT, 0, 720))
clip("exit_mode", 1.7, [(0, GUARD), (.20, WHEEL_R, "s"), (.38, RAISED, "s"), (.54, WHEEL_L, "s"), (.70, TURN, "s"), (.84, TURN.but(r=(2, 20, -12))), (.94, TURN.but(r=(3, 23, -12)), "o"), (1.16, guardar(0), "s"), (1.34, guardar(1), "s"), (1.46, guardar(1)), (1.7, STAND)])
staff("exit_mode", (0, OPEN, 8, 0), (.18, OPEN, 0, 90), (.70, OPEN, 0, 1080, "l"), (.76, SHUT, 0, 1080, "i"), (.86, SHUT, 0, 1080), (1.14, SHUT, 0, 1800, "l"), (1.7, SHUT, 0, 1800))

# Segundos em que o bastao troca de lugar: draw = daqui em diante na mao, sheath = ate aqui, impact = o estouro do despertar.
TIMING.update({
    "enter_mode_simple": dict(length=.9, draw=.26), "enter_mode_common": dict(length=2.9, draw=.40), "enter_mode_common2": dict(length=1.5),
    "enter_mode_full": dict(length=4.6, impact=3.0), "exit_mode_simple": dict(length=1.1, sheath=.78), "exit_mode": dict(length=1.7, sheath=1.40),
})
for _nome in sorted(set(STAFF) | UPPER):
    TIMING.setdefault(_nome, dict(length=SAMPLES[_nome][0])).update(STAFF.get(_nome, {}))


# ---------------------------------------------------------------- primeira pessoa: um clipe fp_ para cada um dos de cima, com os MESMOS segundos
# F(mao direita, ponta, mao esquerda): x para a direita, y para cima, z para LONGE do olho. A tela vai mais ou menos de x -12 a 12 e y -9 a 9 em z 12.
def F(r, sword, l=(-13, -13, 7), junto=0, **k):
    return P(body=((0, 0, 0), (0, -6.5, 4)), r=(r[0], 28 + r[1], 3 - r[2]), sword=((sword[0], sword[1], -sword[2]), k.get("edge", UP)), l=(l[0], 28 + l[1], 3 - l[2]), stretch=10, junto=junto)


def fp(name, length, keys, loop=False, over=None):
    clip("fp_" + name, length, keys, loop, over)


def slip(p, y=-.5):
    return p.but(r=tuple(np.array(p["r"], float) + (0, y, .3)))


# Parado: o bastao sobe da direita de baixo para a frente, com a mao perto do meio.
FI = F((9.8, -7.4, 12), (-.34, .66, .66))
fp("idle", 3.2, [(0, FI), (1.6, F((9.8, -7.8, 12), (-.34, .65, .67))), (3.2, FI)], True)
fp("await", 1.6, [(0, F((7.5, -6.2, 14), (0, 1, 0), (-9, -10, 11))), (.8, F((7.5, -6.8, 14), (0, 1, 0), (-9, -10.5, 11))), (1.6, F((7.5, -6.2, 14), (0, 1, 0), (-9, -10, 11)))], True)
fp("walk", .8333, [(0, FI), (.21, F((10.2, -8.1, 11.8), (-.34, .66, .66))), (.42, FI), (.62, F((9.4, -8.1, 12.2), (-.34, .66, .66))), (.8333, FI)], True)
FR = F((10.6, -8.2, 11.5), (-.62, .60, .50))
fp("run", .5833, [(0, FR), (.15, F((11, -9.2, 11), (-.62, .58, .60))), (.29, FR), (.44, F((10.1, -9.2, 12.1), (-.64, .60, .58))), (.5833, FR)], True)
FA = F((11, -8.4, 11), (-.45, .85, .35), (-11, -9, 11))
FA2 = F((11, -7.8, 11), (-.45, .87, .32), (-11, -7.5, 11))
fp("jump", .6, [(0, FI), (.2, FA, "o"), (.6, FA)])
fp("fall", .6, [(0, FA), (.6, FA2)])
fp("fall_loop", 1.6, [(0, FA2), (.8, F((11.3, -7.4, 11), (-.45, .88, .30), (-11.4, -7, 11))), (1.6, FA2)], True)
FB = F((8.8, -5.2, 12), (-1, .16, .06), (-8.2, -3.0, 12))
fp("defend_start", .25, [(0, FI), (.25, FB, "o")])
fp("defend_loop", 3, [(0, FB), (1.5, F((8.8, -5.5, 12), (-1, .16, .06), (-8.2, -3.3, 12))), (3, FB)], True)

VR = F((13, -5.0, 9), (.72, .48, .30), (-10, -9, 11))
VL = F((-5.0, -4.8, 10.5), (-.80, .48, .30))
VM = F((4.5, -6.2, 13), (-.02, .16, 1))
VTR = F((12.6, -7.6, 10.5), (.90, .04, .40))
VTL = F((-4.8, -8.0, 11), (-.92, .02, .38), (-10, -11, 9))
VA = F((8.6, .2, 9.5), (-.16, .88, -.45), (-11, -10, 10))
VB = F((4.6, -9.0, 13.4), (-.08, -.10, 1), junto=1)
VU = F((6.4, -4.0, 12), (-.06, 1, .10), (-11, -11, 10), edge=OUTW)
VT = F((7.6, -8.8, 12.5), (-.04, 1, .04), (-11, -11, 10), edge=(0, 0, 1))
VWL = F((-1.5, -5.0, 14), (-.96, .10, .20), (-10, -11, 9))
VWR = F((10.5, -5.0, 13), (.96, .10, .20), (-10, -11, 9))
VPOLE = F((1.2, -3.4, 10.5), (0, 1, 0), (-1.2, -8.2, 10.5), edge=(0, 0, 1))
VD = F((2.4, -7.5, 12), (0, -.96, .25), (-2.2, -6.2, 12), edge=(0, 0, -1))
VO = F((7.5, 8.6, 11), (0, .02, 1), (-9.5, -9, 11), edge=OUTW)
VE = F((5.5, -7.0, 16), (-.1, -.3, 1), (-10, -11, 9))
VOPEN = F((7.5, -6.2, 14), (0, 1, 0), (-9, -10, 11))
VBIN = F((0, -11, 12), (-.2, -.6, .8))

fp("hit1", .86, [(0, FI), (.075, VR, "o"), (.12, VM, "i"), (.17, VTL, "o"), (.28, slip(VTL)), (.40, VWL, "s"), (.56, slip(VWL)), (.86, FI)])
fp("hit2", .90, [(0, VWL), (.08, VL, "o"), (.12, VM, "i"), (.175, VTR, "o"), (.29, slip(VTR)), (.42, VWR, "s"), (.58, slip(VWR)), (.90, FI)])
fp("hit3", 1.10, [(0, VWR), (.15, VA, "o"), (.24, slip(VA, .8)), (.30, VB, "i"), (.36, slip(VB, 1.4), "o"), (.42, VB), (.66, slip(VB)), (1.10, FI)])


def sway(a, b, turns, far):
    """Em primeira pessoa quem gira e o mundo: o mastro balanca a cada meia volta."""
    def go(t, s):
        if not a < t < b:
            return
        k = (t - a) / (b - a)
        w = math.sin(math.tau * turns * (.5 * k * k * (3 - 2 * k) + .5 * k)) * min(1, k * 6, (1 - k) * 6)
        for arm in ("right_arm", "left_arm"):
            if arm in s:
                s[arm] = (s[arm][0], s[arm][1] + np.array([w * far, 0, 0]))
    return go


fp("skill1", 1.50, [(0, FI), (.16, VU, "o"), (.24, slip(VU, 1)), (.30, VPOLE, "i"), (1.00, slip(VPOLE, .6)), (1.10, slip(VPOLE, 2), "o"), (1.24, VPOLE), (1.50, FI)], over=sway(.34, 1.12, 2, 1.3))
fp("skill1_awake", 1.75, [(0, FI), (.16, VU, "o"), (.24, slip(VU, 1)), (.30, VPOLE, "i"), (1.25, slip(VPOLE, .6)), (1.35, slip(VPOLE, 2), "o"), (1.48, VPOLE), (1.75, FI)], over=sway(.34, 1.38, 3, 1.3))
for _n in ("skill2", "skill2_awake"):
    fp(_n, .80, [(0, FI), (.16, F((12, -1.5, 9), (.3, .9, .2), edge=(-.6, .3, .7)), "o"), (.24, F((12.4, -.8, 8.6), (.3, .9, .2), edge=(-.6, .3, .7))), (.30, VE, "i"), (.48, slip(VE)), (.80, VOPEN)])
VC = F((7, -2.5, 15), (0, 1, .1), (-9, -10, 11), edge=(-.4, .2, .9))
fp("catch", .60, [(0, VC), (.10, F((12.5, -4, 9.5), (.35, .85, .30), edge=(-.5, .5, .5)), "o"), (.28, F((12, -5, 10), (.25, .85, .35), edge=(-.5, .5, .5))), (.60, FI)])
fp("catch_awake", .95, [(0, VC), (.08, F((12.5, -4, 9.5), (.35, .85, .30), edge=(-.5, .5, .5)), "o"), (.20, VU, "s"), (.30, VT, "i"), (.58, slip(VT)), (.95, FI)])
VS = F((3.2, 4.6, 12.5), (0, -1, .15), (-3.2, 3.6, 12.5), edge=(0, 0, -1))
fp("skill3", 1.45, [(0, FI), (.13, F((6, -9, 11), (-.1, -.3, 1)), "o"), (.20, VS, "o"), (.32, F((2.4, -7, 11), (0, -1, .15), (-2.4, -7.6, 11), edge=(0, 0, -1))), (.48, F((2.4, -7, 11), (0, -1, .15), (-2.4, -7.6, 11), edge=(0, 0, -1))), (.58, VS, "o"), (.73, slip(VS, .9)), (.78, VD, "i"), (1.00, slip(VD)), (1.14, FA, "o"), (1.45, FA)])
fp("skill3_awake", 2.05, [(0, FI), (.13, F((6, -9, 11), (-.1, -.3, 1)), "o"), (.20, VS, "o"), (.32, F((2.4, -7, 11), (0, -1, .15), (-2.4, -7.6, 11), edge=(0, 0, -1))), (.48, F((2.4, -7, 11), (0, -1, .15), (-2.4, -7.6, 11), edge=(0, 0, -1))), (.58, VS, "o"), (.73, slip(VS, .9)), (.78, VD, "i"), (1.34, slip(VD)), (1.45, FA, "o"), (2.05, FA)])
fp("leap", 1.4, [(0, VD), (.10, slip(VD, 1.6), "o"), (.26, VD), (.38, F((10, -9, 11), (-.5, .5, .6), (-9, -10, 11))), (.64, F((10, -9, 11), (-.5, .5, .6), (-9, -10, 11))), (.84, VO, "o"), (1.4, VO)])
fp("glide", 1.2, [(0, VO), (.6, slip(VO, .4)), (1.2, VO)], True)
fp("dive", .6, [(0, VO), (.12, VA, "o"), (.6, slip(VA, .6))])
fp("dive_land", .85, [(0, VB), (.06, slip(VB, -.9), "o"), (.32, VB), (.85, FI)])
_k = [(0, FI), (.14, VU, "o"), (.24, VT, "i"), (.34, VT), (.43, VR, "s"), (.50, VM, "i"), (.54, VTL, "o")]
for _i, _t in enumerate((.80, 1.10, 1.40, 1.70)):
    _from, _to = (VL, VTR) if _i % 2 == 0 else (VR, VTL)
    _k += [(_t - .10, _from, "s"), (_t, VM, "i"), (_t + .04, _to, "o")]
_k += [(1.86, VU, "s"), (1.97, VT, "i"), (2.12, VR, "o"), (2.24, slip(VR, .6)), (2.30, VM, "i"), (2.36, VTL, "o"), (2.62, slip(VTL)), (3.0, FI)]
fp("skill5", 3.0, _k)
fp("skill6", 1.45, [(0, FI), (.20, VA, "o"), (.33, slip(VA, .6)), (.40, F((4.4, -8, 13), (-.05, -.6, .8), junto=1), "i"), (.50, F((4.4, -8.4, 13), (-.05, -.6, .8), junto=1)), (.78, F((4.4, -5.5, 12.5), (-.05, .7, .7), junto=1), "s"), (1.00, F((4.4, -5, 12.5), (-.05, .72, .68), junto=1)), (1.45, FI)])
fp("skill6_escudo", 1.20, [(0, FI), (.18, VWR, "o"), (.34, VU, "s"), (.48, VWL, "s"), (.60, F((2.6, -7.5, 11), (0, 1, .05), (-2.6, -4.5, 11), edge=OUTW), "i"), (.86, F((2.6, -6.5, 11), (0, 1, .05), (-2.6, -3.5, 11), edge=OUTW)), (1.20, FI)])
fp("skill6_torre", 1.60, [(0, FI), (.16, VU, "o"), (.30, VT, "i"), (1.05, slip(VT, .6)), (1.25, VU, "o"), (1.60, FI)])
VHID = F((11, -17, 9), (0, 1, 0), (-11, -15, 9))
fp("skill7", 4.1, [(0, FI), (.20, VO, "o"), (.50, slip(VO, .5)), (.62, VS, "s"), (.70, VD, "i"), (.86, VD), (1.02, VHID.but(l=(-9, 18, -9)), "s"), (1.62, VHID.but(l=(-9, 19, -9))), (1.80, F((11, -8, 12), (0, 1, 0), (-11, -8, 12)), "o"), (2.16, F((11, -7.4, 12), (0, 1, 0), (-11, -7.4, 12))), (2.32, F((12, -10, 10), (0, 1, 0), (-9, -7, 13)), "s"), (2.72, F((12, -10, 10), (0, 1, 0), (-9, -6, 13))), (2.80, VHID, "i"), (3.24, VHID), (3.40, VC, "s"), (3.62, VWR, "s"), (4.1, FI)])
fp("enter_mode_simple", .90, [(0, slip(VBIN, -8)), (.22, VBIN, "o"), (.28, VBIN), (.38, F((6, -8, 13), (.3, .2, .9)), "o"), (.48, VTR, "o"), (.64, slip(VTR)), (.90, FI)])
fp("exit_mode_simple", 1.1, [(0, FI), (.22, F((3, -5.5, 13), (-.9, .2, .2)), "s"), (.40, F((3, -6, 13), (-.9, .2, .2))), (.56, F((0, -9, 12), (-.2, -.6, .8))), (.74, slip(VBIN, -4), "s"), (.84, slip(VBIN, -6)), (1.1, slip(VBIN, -12))])
fp("exit_mode", 1.7, [(0, FI), (.20, VWR, "s"), (.38, VU, "s"), (.54, VWL, "s"), (.70, F((3, -5.5, 13), (-.9, .2, .2)), "s"), (.84, F((3, -6, 13), (-.9, .2, .2))), (.94, F((3.5, -3, 13), (-.9, .2, .2)), "o"), (1.16, F((0, -9, 12), (-.2, -.6, .8)), "s"), (1.34, slip(VBIN, -4), "s"), (1.46, slip(VBIN, -6)), (1.7, slip(VBIN, -12))])
