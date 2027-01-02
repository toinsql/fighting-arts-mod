# Poses do estilo Boxe. Quem le: tools/estilos/animar.py. Depois de mudar qualquer coisa aqui, rode:
#     python tools/estilos/animar.py boxe
#     python tools/estilos/ver_poses.py boxe
#
# COMO LER UMA POSE
#   Medidas em unidades: 16 = um bloco. O lutador olha para -z. x positivo = direita dele. y = altura (pe 0, cintura 12, ombro 22, olhos 28).
#   r / l   = onde fica a mao direita / esquerda: (x, y, z). Com "t" na frente, ("t", x, y, z), o ponto gira junto com o tronco.
#   sword   = para onde a ponta da arma aponta: (0,0,-1) frente, (0,1,0) cima, (1,0,0) direita.
#             Tambem pode ser (ponta, cima): o segundo diz para onde olha o lado de cima da arma.
#   body    = ((inclina para frente, gira, tomba), (anda x, y, z)). Girar positivo leva o ombro DIREITO para frente.
#   head    = igual ao body. Para o olhar ficar no inimigo, gire a cabeca o contrario do tronco.
#   root    = o corpo inteiro. right_leg / left_leg = ((frente, gira, abre), (x, y, z)). Perna positiva vai para frente.
#   junto=1 = a mao esquerda segura a mesma arma (ignora o l).
#   stretch = quanto o ombro pode sair do lugar para a mao alcancar (3.2 e o normal, 6 num golpe esticado).
# UM CLIPE
#   clip("nome", duracao, [(segundo, POSE), (segundo, POSE, "o"), ...])
#   A letra e o jeito de CHEGAR naquela pose: "s" suave, "o" rapido e freia (golpe), "i" devagar e acelera (peso), "l" reto, "b" passa um pouco e volta.
# OS PRINCIPIOS (Disney) EM TRES LINHAS
#   Antes do golpe a arma vai para o lado CONTRARIO (antecipacao). O golpe em si dura 0.05 a 0.09 segundo.
#   Depois do golpe a pose fica quase parada 0.15 a 0.4 segundo, escorregando um pouco (peso), e so entao volta para a GUARDA.
#   O golpe acontece no segundo = tick / 20 dos numeros de Boxe.java. Se mudar um, mude o outro.


# ---------------------------------------------------------------- escolhas do estilo
# Boxe: sem arma na mao. As luvas sao desenhadas em BoxeModel. "sword" so diz para onde o punho olha e ninguem ve.
BAINHA = False
DUAS_MAOS = False
COSTAS = False
SEGUNDA_MAO[0] = 7.0
pendurar((-5.2, 13.2, -2.6), (.10, -.45, .89))
# Nenhum clipe perde as pernas: todo soco nasce do pe. Andando, BoxeAnimation usa so tronco e bracos dos golpes que andam.
# As joelhadas (skill3) tambem ficam fora: o corpo inteiro e do clipe.
UPPER = set()
# A perna da joelhada: o gerador recusa o clipe se ela subir pouco.
KICKS = {"skill3": "right_leg", "skill3_awake": "right_leg"}


def legs(front, back, spread=3, turn=0):
    """front = perna ESQUERDA (a da frente na base do boxeador), back = direita."""
    return dict(left_leg=((front, turn, -spread), (0, 0, 0)), right_leg=((back, turn, spread), (0, 0, 0)))


# ---------------------------------------------------------------- poses paradas
CHIN_R, CHIN_L = ("t", 4.2, 24.6, -7.6), ("t", -4.2, 24.8, -7.8)        # punho colado no queixo
HIP_R, HIP_L = ("t", 7.6, 14.2, 2.5), ("t", -7.6, 14.2, 2.5)            # punho fechado na cintura
FREE_R, FREE_L = ("t", 11.5, 17, 6), ("t", -11.5, 17, 6)                # braco que voa para tras, equilibrando
# A guarda ortodoxa: ombro esquerdo na frente, queixo baixo, direita carregada no queixo, esquerda medindo a distancia.
GUARD = P(root=((0, 0, 0), (0, -.9, 0)), body=((10, -27, 0), (0, 0, 0)), head=((-4, 25, 0), (0, 0, 0)), r=(4.9, 21.6, -7.2), l=(-4.4, 22.6, -11.8), sword=(0, .5, -1), **legs(20, -22, 5, -14))
LOW = GUARD.but(root=((0, 0, 0), (0, -3.0, 1)), body=((24, -27, 0), (0, 0, 0)), head=((-16, 25, 0), (0, 0, 0)), r=(4.6, 18.6, -9.3), l=(-4.2, 19.4, -13.6), **legs(44, -42, 6, -12))
STAND = P(root=((0, 0, 0), (0, 0, 0)), body=((0, 0, 0), (0, 0, 0)), head=((0, 0, 0), (0, 0, 0)), r=(6.4, 12.7, -.8), l=(-6.4, 12.7, -.8), sword=(-.1, -.6, -1), **legs(0, 0, 1.5))


def add(h, d):
    """A mao um pouco adiante, com ou sem o "t" na frente."""
    t = h[0] == "t"
    v = np.array(h[1:] if t else h, float) + d
    return (("t",) if t else ()) + tuple(float(x) for x in v)


def shift(p, root=(0, 0, 0), up=(0, 0, 0), body=(0, 0, 0), head=(0, 0, 0), r=(0, 0, 0), l=(0, 0, 0)):
    """A pose com cada parte um pouco adiante."""
    more = lambda part, a, t=(0, 0, 0): (tuple(float(v) for v in np.array(p[part][0], float) + a), tuple(float(v) for v in np.array(p[part][1], float) + t))
    return p.but(root=more("root", root, up), body=more("body", body), head=more("head", head), r=add(p["r"], r), l=add(p["l"], l))


def other(p):
    """A mesma pose com a outra perna na frente. O jogo usa a que combina com o ultimo passo."""
    (a, x), (b, y) = p["right_leg"], p["left_leg"]
    return p.but(right_leg=((b[0], a[1], a[2]), y), left_leg=((a[0], b[1], b[2]), x))


def hop(p, d=1.0):
    """O balanco do boxeador: afunda, quica, o peso troca de pe, e as luvas chegam sempre um pouco depois do corpo."""
    a = d
    down_ = shift(p, up=(.3 * a, -.75 * a, -.5 * a), body=(3 * a, -2 * a, 2 * a), head=(-2 * a, 2 * a, -1 * a), r=(.2 * a, .5 * a, .2 * a), l=(-.1 * a, .5 * a, .1 * a))
    up_ = shift(p, up=(0, .55 * a, 0), body=(-1 * a, 1 * a, 0), r=(0, -.5 * a, .1), l=(0, -.6 * a, -.2 * a))
    back_ = shift(p, up=(-.3 * a, -.7 * a, .6 * a), body=(-1 * a, 3 * a, -2.4 * a), head=(0, -3 * a, 2 * a), r=(-.2 * a, .6 * a, -.3 * a), l=(.1 * a, .3 * a, .7 * a))
    roll = shift(p, up=(.2 * a, .5 * a, -.2 * a), r=(.1, -.6 * a, .4 * a), l=(.1, -.3 * a, -.6 * a))
    return [(0, p), (.24, down_), (.46, up_, "o"), (.62, p, "i"), (.88, back_), (1.10, roll, "o"), (1.28, p, "i"), (1.56, shift(down_, body=(0, 3, 0))), (1.78, up_, "o"), (1.94, p, "i"),
            (2.14, shift(back_, l=(.4 * a, .2, -1.2 * a))), (2.34, up_, "o"), (2.56, p, "i")]


clip("idle", 2.56, hop(GUARD), loop=True)
clip("idle2", 2.56, hop(other(GUARD)), loop=True)
clip("idle_crouch", 2.56, hop(LOW, .5), loop=True)
clip("idle_crouch2", 2.56, hop(other(LOW), .5), loop=True)

# ---------------------------------------------------------------- andar, correr, pular: as pernas sao as do mod, aqui vao os bracos
UPHELD = dict(r=CHIN_R, l=("t", -4.0, 25.2, -8.6), sword=(0, .5, -1), junto=0)
moving("walk", UPHELD, sway=(.3, .8, 1.3), lean=(8, -14, 0), keep=.8)
moving("walk_left", UPHELD, sway=(.2, .6, .8), lean=(6, -20, -2), keep=.8)
moving("walk_right", UPHELD, sway=(.2, .6, .8), lean=(6, -10, 2), keep=.8)
moving("walk_back", UPHELD, sway=(.2, .7, .9), lean=(0, -18, 0), keep=.8)
moving("walk_crouch", UPHELD, sway=(0, .4, .5), lean=(10, -16, 0))
# Corre como quem treina na rua: punhos fechados na altura do peito, bombeando.
moving("run", dict(r=("t", 6.4, 19.5, -6.5), l=("t", -6.4, 19.5, -6.5), sword=(0, .5, -1)), sway=(.5, 1.6, 5.2), lean=(18, 0, 0))
AIR = dict(r=("t", 7.5, 24, -6.5), l=("t", -7.5, 24.5, -7), sword=(.2, .5, -1))
moving("jump", AIR)
moving("fall", AIR)
moving("fall_loop", dict(r=("t", 12, 25, -2), l=("t", -12, 26, -2), sword=(.3, .5, -1)), sway=(.4, .6, .5))
LAND = dict(r=("t", 5.5, 19, -8), l=("t", -5.5, 19, -8), sword=(0, .3, -1))
moving("fall_ground", LAND)
moving("fall_ground_walk_transition", LAND)

# Defesa: as duas luvas fecham na frente do rosto e o corpo se encolhe atras delas.
BLOCK = GUARD.but(root=((0, 0, 0), (0, -1.8, 1.4)), body=((20, -8, 0), (0, 0, 0)), head=((2, 8, 0), (0, 0, 0)), r=(2.4, 27.2, -8.8), l=(-2.4, 27.4, -9.2), stretch=5, **legs(30, -30, 5, -10))
clip("defend_start", .25, [(0, GUARD), (.17, shift(BLOCK, up=(0, -.5, .4), r=(-.3, .8, .4), l=(.3, .8, .4)), "o"), (.25, BLOCK)])
clip("defend_loop", 3, [(0, BLOCK), (.75, shift(BLOCK, up=(.3, -.2, 0), body=(1, 1, 1.5))), (1.5, shift(BLOCK, up=(0, -.3, 0), r=(0, -.3, 0), l=(0, -.3, 0))), (2.25, shift(BLOCK, up=(-.3, -.2, 0), body=(1, -1, -1.5))), (3, BLOCK)], loop=True)


def turning(a, b, full, axis=1, way="s"):
    return lambda t, s: s.__setitem__("root", (s["root"][0] + np.array([full * ease(max(0, min(1, (t - a) / (b - a))), way) if i == axis else 0 for i in range(3)]), s["root"][1]))


# ---------------------------------------------------------------- o clique. Acertam em 0.15, 0.15 e 0.25 (BLOW_AT 3, 3, 5)
# 1: jab. A direita nem sai do queixo; o ombro esquerdo entra e o pe da frente desliza um palmo.
JAB0 = GUARD.but(root=((0, 0, 0), (0, -1.6, 1.0)), body=((6, -4, 3), (0, 0, .4)), head=((-3, 4, -2), (0, 0, 0)), r=(3.6, 23.6, -8.0), l=(-4.6, 23.2, -7.0), **legs(14, -26, 5, -10))
JAB = GUARD.but(root=((0, 0, 0), (0, -1.9, -2.4)), body=((17, -56, -4), (0, 0, -1)), head=((-10, 50, 3), (0, 0, 0)), r=CHIN_R, l=(-.8, 23.0, -22.5), stretch=7, **legs(32, -28, 5, -20))
clip("hit1", .55, [(0, GUARD), (.08, JAB0, "o"), (.1333, JAB, "i"), (.25, shift(JAB, up=(0, 0, -.4), body=(1, -4, 0), l=(.2, 0, -.5))), (.36, shift(GUARD, up=(0, -.5, -.8), l=(0, 0, -2))), (.55, GUARD, "b")])
# 2: cruzado de direita. O calcanhar de tras gira, o quadril passa e o braco vai ate o fim.
CROSS0 = GUARD.but(root=((0, 0, 0), (0, -2.2, .4)), body=((12, -44, 5), (0, 0, .6)), head=((-6, 40, -3), (0, 0, 0)), r=(7.0, 22.6, -2.5), l=CHIN_L, **legs(20, -24, 5, -22))
CROSS = GUARD.but(root=((0, 0, 0), (0, -2.6, -3.0)), body=((24, 52, 6), (0, 0, -1.6)), head=((-16, -47, -4), (0, 0, 0)), r=(-.4, 22.6, -24), l=CHIN_L, stretch=7.5, left_leg=((36, 0, -4), (0, 0, 0)), right_leg=((-40, 26, 6), (0, .8, 0)))
clip("hit2", .68, [(0, GUARD), (.08, CROSS0, "o"), (.1333, CROSS, "i"), (.30, shift(CROSS, up=(0, -.2, -.5), body=(2, 5, 0), r=(-.5, -.3, -.4))), (.46, shift(GUARD, up=(0, -.7, -.6), body=(2, 10, 0))), (.68, GUARD, "b")])
# 3: o soco pra cima. Afunda sobre a perna direita, e o corpo inteiro se desdobra debaixo do queixo do alvo.
DIP = GUARD.but(root=((0, 0, 0), (0, -5.0, .6)), body=((36, -46, 10), (0, 0, 0)), head=((-26, 40, -6), (0, 0, 0)), r=(9.0, 9.6, -1.0), l=CHIN_L, stretch=5, left_leg=((58, -10, -6), (0, 1.0, -1)), right_leg=((-30, -16, 10), (0, 1.6, 2)))
UPPERCUT = GUARD.but(root=((0, 16, 0), (0, 1.8, -2.4)), body=((-16, 44, -6), (0, 0, 0)), head=((-4, -50, 4), (0, 0, 0)), r=(-.6, 35.0, -8.6), l=("t", -7.5, 15.5, -3), stretch=7, sword=(0, 1, -.1), left_leg=((12, 0, -3), (0, -.3, 0)), right_leg=((-26, 20, 5), (0, .2, 1)))
clip("hit3", .95, [(0, GUARD), (.14, DIP, "o"), (.19, shift(DIP, up=(0, -.5, 0), body=(3, -3, 0))), (.24, UPPERCUT, "i"), (.46, shift(UPPERCUT, up=(0, .7, 0), body=(-4, 6, -2), r=(-.6, .6, .8))), (.66, GUARD.but(root=((0, 0, 0), (0, -2.0, 0)), body=((16, -12, 0), (0, 0, 0)), r=(2.6, 25, -8)), "s"), (.95, GUARD, "b")])

# ---------------------------------------------------------------- 1: Shoryuken
# Afunda ate 0.22, o punho sai em 0.25 (RISE_AT = 5) e o corpo sobe girando duas voltas. Cai aberto: quem errou paga. skill1_land quando pisa no chao.
COIL = GUARD.but(root=((0, -24, 0), (0, -6.4, .5)), body=((44, -44, 12), (0, 0, 0)), head=((-30, 58, -8), (0, 0, 0)), r=(8.6, 7.4, -1.5), l=("t", -5, 24, -8), stretch=6, left_leg=((72, -10, -7), (0, 2.0, -1.4)), right_leg=((-24, -20, 12), (0, 2.4, 2.4)))
RISE = P(root=((0, 10, 0), (0, 2, 0)), body=((-10, 30, -9), (0, 0, 0)), head=((-16, -20, 6), (0, 0, 0)), r=("t", 3.0, 36.6, -2.6), l=("t", -7.8, 14.6, -1.5), sword=(0, 1, -.1), stretch=7, left_leg=((82, 0, -4), (0, 3.4, -2)), right_leg=((-14, 6, 3), (0, -.6, .6)))
PEAK = P(root=((-6, 0, -4), (0, 2.6, 0)), body=((-20, 26, -12), (0, 0, 0)), head=((-22, -20, 8), (0, 0, 0)), r=("t", 3.4, 37.4, -1), l=("t", -9.5, 15, 3), sword=(0, 1, -.1), stretch=7, left_leg=((58, 0, -6), (0, 2.6, -1)), right_leg=((-28, 6, 5), (0, 0, 1)))
OPEN = P(root=((6, 0, 0), (0, 1, 0)), body=((14, -10, 4), (0, 0, 0)), head=((8, 8, 0), (0, 0, 0)), r=("t", 11.5, 28.5, -3), l=("t", -12, 24, 0), sword=(.3, .6, -.4), stretch=5, left_leg=((34, 0, -8), (0, 1.6, -1)), right_leg=((16, 0, 8), (0, 1, 0)))
SQUASH = P(root=((0, 0, 0), (0, -5.8, 0)), body=((46, 12, 0), (0, 0, 0)), head=((-26, -10, 0), (0, 0, 0)), r=(7.5, 6.0, -9.0), l=("t", -12, 22, 5), sword=(0, -1, -.3), stretch=6, left_leg=((66, 0, -8), (0, 2.2, -2)), right_leg=((-32, 0, 10), (0, 2.0, 2.4)))
RISING = [(0, GUARD), (.15, COIL, "o"), (.21, shift(COIL, up=(0, -.5, 0), body=(4, -4, 0))), (.27, RISE, "i")]
clip("skill1", 2.0, RISING + [(.62, shift(RISE, body=(-4, 0, -2), up=(0, .6, 0))), (.84, PEAK, "s"), (1.06, shift(PEAK, body=(6, 0, 2))), (1.30, OPEN, "s"), (2.0, shift(OPEN, body=(8, 0, 0)))], over=turning(.24, .86, 720, 1, "o"))
clip("skill1_awake", 2.4, RISING + [(.78, shift(RISE, body=(-4, 0, -2), up=(0, .6, 0))), (1.02, PEAK, "s"), (1.26, shift(PEAK, body=(6, 0, 2))), (1.54, OPEN, "s"), (2.4, shift(OPEN, body=(8, 0, 0)))], over=turning(.24, 1.04, 1440, 1, "o"))
clip("skill1_land", .7, [(0, OPEN), (.06, SQUASH, "o"), (.22, shift(SQUASH, up=(0, -.4, 0), body=(3, 0, 0))), (.44, LOW), (.7, GUARD, "b")])

# ---------------------------------------------------------------- 2: barragem lenta
# Sete socos pesados, um a cada tres ticks a partir de 0.25 (GATLING_AT), e o direto final em 1.50 depois de uma carga bem visivel.
def piston(i):
    """i-esimo soco: esquerda e direita, com altura e inclinacao diferentes. O quadril troca de lado todas as vezes."""
    right = i % 2 == 1
    high, across, roll = ((0, .8, 3), (-2.6, -1.0, -4), (2.8, 1.2, 5), (-.6, .6, -2), (-3.2, -1.4, 4), (2.2, -.6, -5), (.4, 1.0, 3))[i % 7]
    s = 1 if right else -1
    hit = (across - s * .3, 22.4 + high, -22.5)
    return GUARD.but(root=((0, 0, 0), (-s * .8, -2.8 - .3 * abs(roll) / 5, -2.2)), body=((21 - high * 2.4, s * 50, roll), (0, 0, -1)), head=((-14 + high * 1.4, -s * 45, -roll * .7), (0, 0, 0)),
                     r=hit if right else CHIN_R, l=CHIN_L if right else hit, stretch=7, left_leg=((34 - s * 4, -8, -7), (0, 0, 0)), right_leg=((-34 - s * 4, 8 + s * 10, 8), (0, .4, 0)))


def recoil(i):
    """Entre um soco e o outro: o punho volta, o corpo ja esta do outro lado."""
    p = piston(i)
    s = 1 if i % 2 == 1 else -1
    return shift(p, body=(-6, -s * 52, 0), head=(4, s * 44, 0), up=(s * .5, .9, 1.0)).but(r=("t", 5.6, 22.4, -5.4), l=("t", -5.6, 22.4, -5.4))


HAUL = GUARD.but(root=((0, -12, 0), (0, -4.2, 2.6)), body=((8, -62, 9), (0, 0, .8)), head=((0, 66, -6), (0, 0, 0)), r=("t", 9.5, 20, 7), l=(-3.0, 24.0, -13.5), stretch=6, left_leg=((40, -12, -6), (0, .6, -1)), right_leg=((-34, -16, 10), (0, 1.0, 1)))
FULL = GUARD.but(root=((0, 10, 0), (0, -3.8, -5.0)), body=((30, 62, 6), (0, 0, -2.4)), head=((-20, -66, -4), (0, 0, 0)), r=(-.6, 21.6, -29), l=FREE_L, stretch=9, left_leg=((56, 0, -5), (0, 1.0, -1)), right_leg=((-52, 24, 8), (0, 1.6, 1.4)))


def barrage(n, first, step, end, length):
    keys = [(0, GUARD), (.17, recoil(1), "o")]
    for i in range(n):
        at = first + i * step
        keys += [(at - .0167, piston(i), "i" if i == 0 else "o"), (at + .05, shift(piston(i), up=(0, 0, -.3), body=(1, 3 if i % 2 else -3, 0)))]
        if i < n - 1:
            keys.append((at + step - .0667, recoil(i), "l"))
    return keys + [(end - .20, HAUL, "s"), (end - .07, shift(HAUL, up=(0, -.5, .4), body=(0, -6, 1))), (end - .0167, FULL, "i"), (end + .24, shift(FULL, up=(0, -.2, -.6), body=(2, 5, 0), r=(-.4, 0, -.5))),
                   (end + .44, GUARD.but(root=((0, 0, 0), (0, -2.4, -1.6)), body=((18, 4, 0), (0, 0, 0))), "s"), (length, GUARD, "b")]


clip("skill2", 2.2, barrage(7, .25, .15, 1.50, 2.2))
clip("skill2_awake", 2.2, barrage(7, .25, .15, 1.50, 2.2))

# ---------------------------------------------------------------- 3: pega a cabeca e joelhada
# As maos fecham em 0.25 (GRAB_AT), puxam para baixo, e o joelho direito sobe em 0.55 (KNEE_AT). Desperta: outro joelho em 0.80 e a Palma de Fogo em 1.25.
REACH = GUARD.but(root=((0, 0, 0), (0, -1.2, -2.6)), body=((22, 0, 0), (0, 0, 0)), head=((-16, 0, 0), (0, 0, 0)), r=(4.2, 27.4, -16), l=(-4.2, 27.4, -16), stretch=7, **legs(34, -30, 5, 0))
GATHERED = GUARD.but(root=((0, 0, 0), (0, -1.6, 2)), body=((-8, 0, 0), (0, 0, 0)), head=((6, 0, 0), (0, 0, 0)), r=("t", 9, 25, -4), l=("t", -9, 25, -4), **legs(16, -24, 5, 0))
CLINCH = GUARD.but(root=((0, 0, 0), (0, -2.6, -1)), body=((26, 0, 0), (0, 0, 0)), head=((-14, 0, 0), (0, 0, 0)), r=(3.6, 23.6, -13.6), l=(-3.6, 23.6, -13.6), stretch=6, left_leg=((26, 0, -4), (0, 0, 0)), right_leg=((-44, 0, 6), (0, .8, 2)))
# As luvas puxam para os lados da coxa e o tronco vai para tras: quem aparece e o joelho.
KNEE = P(root=((-10, 16, 0), (0, 2.2, -3.0)), body=((-6, 14, -6), (0, 0, 0)), head=((20, -18, 4), (0, 0, 0)), r=(9, 15.6, -.5), l=(-9, 16, -.5), sword=(0, .2, -1), stretch=6, right_leg=((118, 6, 6), (-1.0, 7.0, -4.8)), left_leg=((-20, 0, -3), (0, -.4, 1)))
DROP = GUARD.but(root=((0, 0, 0), (0, -2.4, .4)), body=((18, 10, 0), (0, 0, 0)), head=((-10, -8, 0), (0, 0, 0)), r=(5.5, 20, -11), l=(-5.5, 20, -11), stretch=5, **legs(18, -18, 5, 0))
KNEE2 = P(root=((-10, -16, 0), (0, 2.4, -3.2)), body=((-8, -14, 7), (0, 0, 0)), head=((20, 18, -4), (0, 0, 0)), r=(9, 16, -.5), l=(-9, 15.6, -.5), sword=(0, .2, -1), stretch=6, left_leg=((120, -6, -6), (1.0, 7.2, -4.8)), right_leg=((-22, 0, 3), (0, -.4, 1)))
clip("skill3", 1.4, [(0, GUARD), (.11, GATHERED, "o"), (.24, REACH, "i"), (.34, CLINCH, "s"), (.46, shift(CLINCH, up=(0, -.8, .6), body=(4, 0, 0), r=(0, -.8, .5), l=(0, -.8, .5))), (.54, KNEE, "i"), (.80, shift(KNEE, up=(0, .5, -.3), body=(-5, 2, -1))), (1.06, DROP, "s"), (1.4, GUARD, "b")])
# A palma: a mao direita aberta encosta no peito do alvo (1.05), o corpo para, e o fogo sai (1.25).
PALMA0 = GUARD.but(root=((0, -10, 0), (0, -4.0, 2.4)), body=((6, -56, 6), (0, 0, .6)), head=((0, 60, -4), (0, 0, 0)), r=("t", 9, 17, 6), l=(-2, 23, -13), stretch=6, left_leg=((38, -12, -6), (0, .6, -1)), right_leg=((-34, -16, 10), (0, 1.0, 1)))
PALMA1 = GUARD.but(root=((0, 0, 0), (0, -3.4, -1.0)), body=((18, 26, 3), (0, 0, -.6)), head=((-12, -24, -2), (0, 0, 0)), r=(.6, 21.0, -16.5), l=(-6, 14.5, -5), stretch=7, left_leg=((44, -4, -5), (0, .8, -1)), right_leg=((-42, 14, 8), (0, 1.0, 1)))
PALMA = GUARD.but(root=((0, 8, 0), (0, -4.2, -5.0)), body=((26, 58, 4), (0, 0, -2.2)), head=((-17, -62, -3), (0, 0, 0)), r=(-.4, 21.2, -28), l=FREE_L, stretch=9, left_leg=((58, 0, -5), (0, 1.2, -1)), right_leg=((-54, 22, 8), (0, 1.8, 1.4)))
clip("skill3_awake", 2.1, [(0, GUARD), (.11, GATHERED, "o"), (.24, REACH, "i"), (.34, CLINCH, "s"), (.46, shift(CLINCH, up=(0, -.8, .6), body=(4, 0, 0), r=(0, -.8, .5), l=(0, -.8, .5))), (.54, KNEE, "i"), (.62, shift(KNEE, up=(0, .4, 0), body=(-3, 0, 0))), (.71, CLINCH.but(right_leg=((20, 0, 6), (0, .4, 0)), left_leg=((-30, 0, -6), (0, .6, 1))), "s"),
                           (.79, KNEE2, "i"), (.90, shift(KNEE2, up=(0, .4, 0), body=(-4, -2, 1))), (1.02, PALMA0, "s"), (1.10, PALMA1, "o"), (1.19, shift(PALMA1, up=(0, -.4, .3), body=(3, -4, 0))), (1.2333, PALMA, "i"), (1.60, shift(PALMA, up=(0, -.1, -.7), body=(2, 4, 0))), (1.82, GUARD.but(root=((0, 0, 0), (0, -2.4, -1.6)), body=((18, 4, 0), (0, 0, 0))), "s"), (2.1, GUARD, "b")])

# ---------------------------------------------------------------- 4: a investida. leap = a corrida em oito, dive = o soco que fecha, dive_land = o gancho saltado (clique durante a corrida)
def weave(t):
    """O corpo escreve um oito deitado: some por baixo do soco do outro de um lado e reaparece do outro. As pernas empurram o chao."""
    w = t * math.tau / .5
    side_, deep = math.sin(w), .5 - .5 * math.cos(2 * w)
    return P(root=((16, side_ * 10, side_ * 9), (side_ * 3.4, -4.2 - 1.6 * deep, -1)), body=((30 + 8 * deep, -side_ * 26, side_ * 16), (0, 0, 0)), head=((-34 - 6 * deep, side_ * 18, -side_ * 16), (0, 0, 0)),
             r=("t", 3.8, 24.8, -7.8), l=("t", -3.8, 24.8, -7.8), sword=(0, .5, -1), stretch=5, right_leg=((62 * math.sin(w + .5) + 8, 0, 4), (0, 1.8 + .8 * math.cos(w), -1)), left_leg=((-62 * math.sin(w + .5) + 8, 0, -4), (0, 1.8 - .8 * math.cos(w), -1)))


CROUCH = GUARD.but(root=((10, 0, 0), (0, -6.0, 2)), body=((40, -20, 0), (0, 0, 0)), head=((-38, 18, 0), (0, 0, 0)), r=CHIN_R, l=CHIN_L, stretch=5, left_leg=((72, 0, -6), (0, 2.0, -1)), right_leg=((-46, 0, 7), (0, 2.0, 3)))
clip("leap", 1.0, [(0, GUARD), (.08, CROUCH, "o")] + [(round(.10 + .04 * i, 3), weave(.04 * i), "l") for i in range(1, 23)] + [(1.0, weave(.88))])
SMASH0 = GUARD.but(root=((6, -14, 6), (1.6, -5.6, 1)), body=((28, -56, 12), (0, 0, 0)), head=((-24, 64, -8), (0, 0, 0)), r=("t", 9.5, 18, 6), l=CHIN_L, stretch=6, left_leg=((66, -6, -6), (0, 1.8, -1)), right_leg=((-36, -10, 9), (0, 1.8, 2)))
SMASH = GUARD.but(root=((4, 12, 0), (0, -4.0, -6)), body=((32, 64, 8), (0, 0, -2.6)), head=((-24, -70, -6), (0, 0, 0)), r=(-.8, 21.0, -30.5), l=FREE_L, stretch=9, left_leg=((64, 0, -5), (0, 1.4, -2)), right_leg=((-58, 26, 8), (0, 2.0, 2)))
clip("dive", .95, [(0, SMASH0), (.045, shift(SMASH0, body=(0, -4, 1))), (.0833, SMASH, "i"), (.34, shift(SMASH, up=(0, -.2, -.8), body=(2, 4, 0))), (.60, GUARD.but(root=((0, 0, 0), (0, -2.8, -2)), body=((20, 4, 0), (0, 0, 0))), "s"), (.95, GUARD, "b")])
SPRING = P(root=((-8, 16, 0), (0, 3, 0)), body=((4, 46, -10), (0, 0, 0)), head=((0, -56, 8), (0, 0, 0)), r=CHIN_R, l=("t", -12.5, 20.5, 5), sword=(-.3, .3, -1), stretch=7, left_leg=((56, 0, -8), (0, 2.8, -1)), right_leg=((-44, 0, 6), (0, 1.0, 2)))
HOOK = P(root=((6, -22, 0), (0, 3.4, -4)), body=((12, -72, 14), (0, 0, -1)), head=((-8, 88, -12), (0, 0, 0)), r=CHIN_R, l=(2.6, 25.4, -17.5), sword=(.6, .2, -1), stretch=8, left_leg=((-22, 0, -6), (0, .8, 1)), right_leg=((64, 0, 8), (0, 3.0, -2)))
clip("dive_land", 1.05, [(0, CROUCH), (.10, SPRING, "o"), (.19, shift(SPRING, body=(0, 6, -2), up=(0, .8, 0))), (.2333, HOOK, "i"), (.44, shift(HOOK, body=(2, -12, 2), up=(0, -.6, -.6), l=(2.6, 0, 1.6))), (.60, SQUASH.but(r=CHIN_R, l=("t", -6, 20, -8), body=((38, -20, 0), (0, 0, 0))), "i"), (.72, LOW), (1.05, GUARD, "b")])

# ---------------------------------------------------------------- 5: Hadouken
# As duas maos se fecham em concha no quadril direito, o corpo torce em volta da bola, e as palmas saem juntas em 0.75 (WAVE_AT).
SCOOP = P(root=((0, -10, 0), (0, -2.4, .6)), body=((10, -20, 0), (0, 0, 0)), head=((-4, 28, 0), (0, 0, 0)), r=(8, 20, -10), l=(-3, 21.5, -12.5), sword=(0, 0, -1), stretch=6, **legs(34, -32, 7, -16))
CUP = P(root=((0, -28, 0), (0, -5.2, 2.0)), body=((20, -52, 8), (0, 0, .8)), head=((-8, 76, -6), (0, 0, 0)), r=("t", 7.4, 14.0, 1.8), l=("t", 3.6, 15.2, -4.4), sword=(.3, .1, -1), stretch=8, left_leg=((60, -18, -8), (0, 1.6, -2)), right_leg=((-36, -24, 12), (0, 1.8, 2)))
WAVE = P(root=((0, 0, 0), (0, -4.4, -4.6)), body=((26, 6, 0), (0, 0, -2)), head=((-20, -6, 0), (0, 0, 0)), r=(1.8, 22.6, -25), l=(-1.8, 20.4, -25), sword=(0, 0, -1), stretch=9, left_leg=((60, 0, -6), (0, 1.4, -2)), right_leg=((-56, 10, 8), (0, 1.8, 2)))
clip("skill5", 1.75, [(0, GUARD), (.14, SCOOP, "o"), (.36, CUP, "s"), (.50, shift(CUP, body=(2, -3, 1), up=(0, -.4, .2))), (.56, shift(CUP, body=(1, -2, -1))), (.62, shift(CUP, body=(3, -5, 1), up=(0, -.6, .4))), (.68, shift(CUP, body=(4, -8, 1), up=(0, -.8, .8))), (.7333, WAVE, "i"),
                      (.84, shift(WAVE, up=(0, .2, .9), body=(-5, 0, 0), r=(0, .6, .6), l=(0, .6, .6)), "o"), (1.24, shift(WAVE, up=(0, -.2, -.3), body=(1, 0, 0))), (1.48, GUARD.but(root=((0, 0, 0), (0, -2.4, -1)), body=((16, -12, 0), (0, 0, 0))), "s"), (1.75, GUARD, "b")])

# ---------------------------------------------------------------- 6: soco que quebra o ar
# Torce o corpo inteiro (ate 0.64), o punho bate no nada em 0.70 (CRACK_AT) e PARA: o ar rachou. Ele empurra a rachadura e ela estoura em 1.00 (BREAK_AT).
TWIST = P(root=((0, -34, 0), (0, -5.0, 3.0)), body=((2, -70, 12), (0, 0, 1)), head=((2, 96, -8), (0, 0, 0)), r=("t", 9.5, 23, 7.5), l=(-2.0, 22, -12), sword=(0, .2, -1), stretch=7, left_leg=((54, -24, -6), (0, 1.0, -2)), right_leg=((-32, -28, 13), (0, 1.6, 1)))
STRIKE = P(root=((0, 6, 0), (0, -3.6, -3.6)), body=((22, 52, 5), (0, 0, -1.6)), head=((-14, -56, -4), (0, 0, 0)), r=(0, 22.2, -25.5), l=("t", -9.5, 15.5, 3), sword=(0, 0, -1), stretch=8.5, left_leg=((50, 0, -6), (0, .8, -1)), right_leg=((-50, 22, 9), (0, 1.4, 1.4)))
SHAKEN = shift(STRIKE, up=(.3, .2, .8), body=(-3, -3, 1), r=(.5, .5, .8))
SHATTER = P(root=((0, 16, 0), (0, -5.0, -7)), body=((32, 72, 8), (0, 0, -3)), head=((-22, -82, -6), (0, 0, 0)), r=(-.6, 21.0, -32), l=("t", -13, 20, 7), sword=(0, 0, -1), stretch=10, left_leg=((70, 0, -6), (0, 1.8, -2)), right_leg=((-62, 26, 9), (0, 2.2, 2)))
clip("skill6", 2.0, [(0, GUARD), (.20, TWIST, "s"), (.46, shift(TWIST, up=(0, -.6, .5), body=(2, -5, 1))), (.62, shift(TWIST, up=(0, -1.0, 1.0), body=(3, -10, 2)), "s"), (.6833, STRIKE, "i"), (.75, SHAKEN, "o"), (.80, shift(STRIKE, up=(-.3, 0, .2), r=(-.4, -.3, .2))), (.85, SHAKEN), (.92, shift(STRIKE, up=(0, .2, 1.4), body=(-4, -8, 0), r=(0, 0, 2.0))), (.9833, SHATTER, "i"),
                      (1.44, shift(SHATTER, up=(0, -.2, -.6), body=(1, 4, 0))), (1.70, GUARD.but(root=((0, 0, 0), (0, -2.8, -2)), body=((20, 4, 0), (0, 0, 0))), "s"), (2.0, GUARD, "b")])

# ---------------------------------------------------------------- 7: a Fenix
# Ajoelha com o punho no chao e o fogo sobe nele. Levanta abrindo os bracos como asas (1.05), fecha, e o soco solta a ave em 1.50 (BIRD_AT).
# O punho aponta para o ceu e ela sobe com quem pegou (2.20); ele puxa o punho para baixo e ela despenca em 2.80 (CRASH_AT).
KNEEL = P(root=((0, 0, 0), (0, -6.6, 0)), body=((48, 0, 0), (0, 0, 0)), head=((20, 0, 0), (0, 0, 0)), r=(3.5, 1.8, -9), l=(-5.4, 12, -8), sword=(0, -1, -.1), stretch=8, left_leg=((84, 0, -6), (0, 3.6, -2)), right_leg=((-50, 0, 8), (0, 3.2, 1)))
WINGS = P(root=((0, 0, 0), (0, 1.6, 0)), body=((-16, 0, 0), (0, 0, 0)), head=((-14, 0, 0), (0, 0, 0)), r=("t", 15.5, 29.5, 2), l=("t", -15.5, 29.5, 2), sword=(.5, .7, .1), stretch=7, left_leg=((16, 0, -6), (0, .4, 0)), right_leg=((-14, 0, 6), (0, 0, 0)))
FOLDED = P(root=((0, -30, 0), (0, -4.6, 3)), body=((12, -62, 10), (0, 0, .8)), head=((-4, 84, -7), (0, 0, 0)), r=("t", 9, 21, 7.5), l=(-3, 22, -12), sword=(0, .2, -1), stretch=7, left_leg=((54, -24, -6), (0, 1.0, -2)), right_leg=((-32, -28, 13), (0, 1.6, 1)))
CALL = P(root=((0, 10, 0), (0, -.4, -1)), body=((-14, 26, -6), (0, 0, 0)), head=((-22, -28, 4), (0, 0, 0)), r=("t", 3.6, 36.8, -2), l=("t", -9, 15, 2), sword=(0, 1, -.1), stretch=7, left_leg=((22, 0, -5), (0, 0, 0)), right_leg=((-24, 14, 6), (0, .2, 0)))
PULL = P(root=((0, 6, 0), (0, -5.8, -1)), body=((42, 22, 0), (0, 0, -1)), head=((-32, -24, 0), (0, 0, 0)), r=(3.0, 11, -11.5), l=("t", -12, 24, 6), sword=(0, -.6, -1), stretch=7, left_leg=((66, 0, -7), (0, 2.2, -2)), right_leg=((-44, 10, 9), (0, 2.0, 2)))
clip("skill7", 3.3, [(0, GUARD), (.20, shift(GUARD, up=(0, 1.4, 0), body=(-10, 0, 0), r=(1, 6, 2), l=(-1, 6, 2)), "o"), (.36, KNEEL, "i"), (.56, shift(KNEEL, up=(0, -.4, 0), body=(3, 1, 1))), (.76, shift(KNEEL, up=(0, -.2, 0), body=(2, -1, -1))), (.90, shift(KNEEL, up=(0, -.7, 0), body=(5, 0, 0))), (1.05, WINGS, "o"), (1.22, shift(WINGS, up=(0, .5, 0), body=(-3, 0, 0), r=(0, -1, .6), l=(0, -1, .6))),
                     (1.38, FOLDED, "s"), (1.43, shift(FOLDED, up=(0, -.5, .5), body=(0, -5, 1))), (1.4833, SHATTER, "i"), (1.86, shift(SHATTER, up=(0, -.1, -.6), body=(1, 3, 0))), (2.20, CALL, "s"), (2.58, shift(CALL, up=(0, .5, 0), body=(-4, 2, 0), r=(0, .5, 0))), (2.70, shift(CALL, up=(0, 1.0, 0), body=(-6, 4, 0))), (2.7833, PULL, "i"), (2.98, shift(PULL, up=(0, -.3, 0), body=(2, 0, 0))), (3.3, GUARD, "b")])

# ---------------------------------------------------------------- entradas (F simples, X comum, V despertar) e saidas
# F: bate uma luva na outra, duas vezes, e sobe a guarda.
MEET = STAND.but(root=((0, 0, 0), (0, -.8, 0)), body=((8, 0, 0), (0, 0, 0)), head=((14, 0, 0), (0, 0, 0)), r=("t", 1.9, 19.6, -7.6), l=("t", -1.9, 19.6, -7.6), stretch=6, **legs(8, -8, 4))
APART = MEET.but(root=((0, 0, 0), (0, .2, 0)), body=((-4, 0, 0), (0, 0, 0)), head=((10, 0, 0), (0, 0, 0)), r=("t", 8.4, 20.6, -6), l=("t", -8.4, 20.6, -6))
clip("enter_mode_simple", .9, [(0, STAND), (.16, APART, "o"), (.24, MEET, "i"), (.36, shift(APART, r=(-1.5, 0, 0), l=(1.5, 0, 0)), "o"), (.45, MEET, "i"), (.54, shift(MEET, up=(0, -.3, 0))), (.9, GUARD, "b")])
# X: olha para as maos e puxa a fita do punho direito com a esquerda, gira o pescoco, bate as luvas em 1.15 (draw) e solta um, dois, no ar.
WRAP = STAND.but(body=((6, 8, 0), (0, 0, 0)), head=((24, 6, 6), (0, 0, 0)), r=("t", 3.8, 19.4, -7.2), l=("t", -.6, 17.6, -6.6), stretch=6, **legs(6, -6, 3))
TUG = WRAP.but(body=((0, -6, 3), (0, 0, 0)), head=((20, 12, 8), (0, 0, 0)), l=("t", -8.4, 21.0, -5.2))
NECK = STAND.but(body=((-4, 0, -3), (0, 0, 0)), head=((-4, 10, 24), (0, 0, 0)), r=("t", 6.5, 14, -3), l=("t", -6.5, 14, -3), **legs(7, -7, 4))
NECK2 = NECK.but(body=((-4, 0, 3), (0, 0, 0)), head=((-4, -10, -24), (0, 0, 0)))
clip("enter_mode_common", 2.5, [(0, STAND), (.22, WRAP, "s"), (.34, TUG, "o"), (.48, WRAP, "s"), (.58, shift(TUG, l=(-.8, .8, 0)), "o"), (.72, NECK, "s"), (.90, NECK2, "s"), (1.04, APART, "o"), (1.15, MEET, "i"), (1.28, shift(MEET, up=(0, -.6, 0), body=(3, 0, 0))), (1.44, JAB0, "s"), (1.50, JAB, "i"), (1.60, CROSS0, "s"), (1.6667, CROSS, "i"),
                                (1.82, shift(CROSS, body=(2, 4, 0))), (1.94, DIP, "s"), (2.02, UPPERCUT, "i"), (2.20, shift(UPPERCUT, body=(-3, 4, 0), up=(0, .4, 0))), (2.5, GUARD, "b")])
clip("enter_mode_common2", 1.4, [(0, GUARD), (.14, APART, "o"), (.24, MEET, "i"), (.36, shift(MEET, up=(0, -.6, 0), body=(3, 0, 0))), (.48, JAB0, "s"), (.55, JAB, "i"), (.66, CROSS0, "s"), (.7333, CROSS, "i"), (.90, shift(CROSS, body=(2, 4, 0))), (1.4, GUARD, "b")])
# V: ajoelha, cabeca baixa, apagado. Bate as luvas uma vez (1.20) e sai faisca; duas (1.70) e elas pegam fogo. Cruza os bracos, encolhe, e abre de uma vez em 2.95: asas.
ASH = P(root=((0, 0, 0), (0, -6.6, 0)), body=((38, 0, 0), (0, 0, 0)), head=((34, 0, 0), (0, 0, 0)), r=(7, 8.5, -6), l=(-7, 9.5, -8), sword=(0, -.6, -1), stretch=6, left_leg=((84, 0, -6), (0, 3.6, -2)), right_leg=((-50, 0, 8), (0, 3.2, 1)))
ASH_WIDE = ASH.but(body=((20, 0, 0), (0, 0, 0)), head=((20, 0, 0), (0, 0, 0)), r=("t", 10.5, 19.5, -5), l=("t", -10.5, 19.5, -5))
ASH_MEET = ASH.but(body=((32, 0, 0), (0, 0, 0)), head=((16, 0, 0), (0, 0, 0)), r=("t", 1.9, 18.6, -7.8), l=("t", -1.9, 18.6, -7.8))
CROSSED = P(root=((0, 0, 0), (0, -4.6, .6)), body=((34, 0, 0), (0, 0, 0)), head=((22, 0, 0), (0, 0, 0)), r=("t", -2.8, 21.4, -7.6), l=("t", 2.8, 20.2, -8.4), sword=(-.4, .6, -.6), stretch=6, **legs(44, -38, 7, 0))
BORN = P(root=((-4, 0, 0), (0, 4.6, 0)), body=((-24, 0, 0), (0, 0, 0)), head=((-24, 0, 0), (0, 0, 0)), r=("t", 15.8, 28.0, 3), l=("t", -15.8, 28.0, 3), sword=(.6, .6, .1), stretch=8, left_leg=((26, 0, -7), (0, 1.6, -1)), right_leg=((-18, 0, 6), (0, 0, 1)))
clip("enter_mode_full", 4.4, [(0, GUARD), (.34, ASH, "s"), (.80, shift(ASH, up=(0, -.3, 0), body=(3, 0, 0), head=(3, 0, 0))), (1.06, ASH_WIDE, "s"), (1.20, ASH_MEET, "i"), (1.32, shift(ASH_MEET, body=(3, 0, 0))), (1.56, shift(ASH_WIDE, body=(-4, 0, 0), up=(0, .5, 0), r=(1, .6, 0), l=(-1, .6, 0)), "s"), (1.70, ASH_MEET, "i"), (1.84, shift(ASH_MEET, body=(4, 0, 0))),
                              (2.20, CROSSED, "s"), (2.42, shift(CROSSED, up=(0, -.4, 0), body=(2, 2, 1))), (2.60, shift(CROSSED, up=(0, -.6, 0), body=(4, -2, -1))), (2.80, shift(CROSSED, up=(0, -1.2, 0), body=(8, 0, 0))), (2.90, shift(CROSSED, up=(0, -1.4, 0), body=(9, 0, 0))), (2.95, BORN, "i"), (3.30, shift(BORN, up=(0, 1.6, 0), body=(-3, 0, 0), r=(0, 1.6, .6), l=(0, 1.6, .6)), "o"),
                              (3.64, shift(BORN, up=(0, .6, 0), body=(4, 0, 0), r=(0, -1.5, -.6), l=(0, -1.5, -.6))), (3.88, SQUASH.but(r=CHIN_R, l=CHIN_L, body=((34, -14, 0), (0, 0, 0))), "i"), (4.04, LOW), (4.4, GUARD, "b")])
# Guardar: toca as luvas uma vez, em respeito, baixa a cabeca e solta os ombros.
NOD = MEET.but(body=((16, 0, 0), (0, 0, 0)), head=((26, 0, 0), (0, 0, 0)))
LOOSE = STAND.but(body=((-3, 0, 2), (0, 0, 0)), head=((2, 0, -5), (0, 0, 0)), r=("t", 8.4, 14.0, 1), l=("t", -8.4, 14.0, 1), **legs(4, -4, 2.5))
clip("exit_mode_simple", .9, [(0, GUARD), (.20, APART, "s"), (.32, MEET, "i"), (.46, shift(MEET, up=(0, -.2, 0))), (.68, LOOSE, "s"), (.9, STAND)])
clip("exit_mode", 1.5, [(0, GUARD), (.12, CROSS0, "o"), (.19, CROSS, "i"), (.36, shift(CROSS, body=(2, 4, 0))), (.58, APART, "s"), (.70, MEET, "i"), (.94, NOD, "s"), (1.04, NOD), (1.26, LOOSE, "s"), (1.5, STAND)])

# Segundos que o codigo usa. length = duracao, draw = as luvas aparecem com uma lingua de fogo, sheath = elas apagam, impact = o estouro do despertar.
TIMING = {
    "enter_mode_simple": dict(length=.9, draw=.24), "enter_mode_common": dict(length=2.5, draw=1.15), "enter_mode_common2": dict(length=1.4),
    "enter_mode_full": dict(length=4.4, impact=2.95), "exit_mode_simple": dict(length=.9, sheath=.34), "exit_mode": dict(length=1.5, sheath=1.0),
}
for _nome in "hit1 hit2 hit3 skill1 skill1_awake skill1_land skill2 skill2_awake skill3 skill3_awake skill5 skill6 skill7 leap dive dive_land".split():
    TIMING.setdefault(_nome, dict(length=SAMPLES[_nome][0]))

# ---------------------------------------------------------------- primeira pessoa: um clipe fp_ para cada um dos de cima, com os MESMOS segundos
# F(mao direita, mao esquerda): x para a direita, y para cima, z para LONGE do olho. A tela vai mais ou menos de x -12 a 12 e y -9 a 9 em z 12.
# As luvas sao grandes: perto do olho elas tapavam a tela. away afasta quem esta perto, sem tirar do lugar na tela.
def away(h):
    push = 6.4 * min(1, max(0, (22 - h[2]) / 11))
    grow = 1 + push * .052
    return (h[0] * grow, h[1] * grow, h[2] + push)


def F(r, l, **k):
    r, l = away(r), away(l)
    return P(body=((0, 0, 0), (0, -6.5, 4)), r=(r[0], 28 + r[1], 3 - r[2]), sword=((0, .4, -1), k.get("edge", UP)), l=(l[0], 28 + l[1], 3 - l[2]), stretch=k.get("far", 9), junto=0)


def fp(name, length, keys, loop=False):
    clip("fp_" + name, length, keys, loop)


def slip(p, y=-.5, z=-.3):
    """Segura a pose escorregando um pouco."""
    return p.but(r=tuple(np.array(p["r"], float) + (0, y, -z)), l=tuple(np.array(p["l"], float) + (0, y, -z)))


# As duas luvas na parte de baixo da tela, a esquerda mais longe. O centro fica livre para a mira.
FI = F((7.4, -7.0, 11.4), (-6.6, -6.2, 14.0))
fp("idle", 2.56, [(0, FI), (.26, F((7.6, -7.9, 11.2), (-6.5, -7.1, 14.2))), (.48, F((7.3, -6.6, 11.5), (-6.7, -5.7, 14.0)), "o"), (.64, FI, "i"), (.90, F((7.1, -7.6, 11.8), (-6.9, -7.3, 13.4))), (1.12, F((7.5, -6.5, 11.2), (-6.4, -5.9, 14.4)), "o"), (1.28, FI, "i"), (1.56, F((7.7, -7.9, 11.0), (-6.5, -7.2, 14.4))), (1.80, F((7.3, -6.6, 11.5), (-6.7, -5.7, 14.0)), "o"), (1.94, FI, "i"), (2.16, F((7.2, -7.5, 11.6), (-6.2, -6.9, 14.9))), (2.36, F((7.4, -6.6, 11.4), (-6.6, -5.8, 14.0)), "o"), (2.56, FI, "i")], True)
fp("walk", .8333, [(0, FI), (.21, F((7.8, -7.9, 10.8), (-6.2, -6.0, 14.8))), (.42, FI), (.62, F((7.0, -6.6, 12.2), (-7.0, -7.3, 13.2))), (.8333, FI)], True)
FR = F((7.8, -7.6, 11), (-7.8, -7.6, 11))
fp("run", .5833, [(0, FR), (.15, F((7.0, -5.6, 14), (-8.6, -10.0, 8))), (.29, FR), (.44, F((8.6, -10.0, 8), (-7.0, -5.6, 14))), (.5833, FR)], True)
FA = F((9.4, -6.2, 11), (-9.4, -5.6, 11.6))
FA2 = F((10, -5.4, 11), (-10, -4.8, 11.6))
fp("jump", .6, [(0, FI), (.2, FA, "o"), (.6, FA)])
fp("fall", .6, [(0, FA), (.6, FA2)])
fp("fall_loop", 1.6, [(0, FA2), (.8, F((10.5, -4.9, 11), (-10.5, -5.4, 11.6))), (1.6, FA2)], True)
FB = F((4.4, -4.6, 10.6), (-4.4, -4.3, 10.9))
fp("defend_start", .25, [(0, FI), (.17, F((3.8, -3.8, 10), (-3.8, -3.5, 10.3)), "o"), (.25, FB)])
fp("defend_loop", 3, [(0, FB), (.75, F((4.8, -4.9, 10.6), (-4.1, -4.4, 10.9))), (1.5, F((4.4, -4.9, 10.6), (-4.4, -4.6, 10.9))), (2.25, F((4.1, -4.7, 10.6), (-4.8, -4.8, 10.9))), (3, FB)], True)

L0, R0 = (-7.6, -8.4, 8.4), (8.6, -8.8, 7.6)               # recolhidos
LG, RG = (-7.4, -7.4, 10.4), (7.4, -7.4, 10.4)             # a mao que nao bate, na guarda
LJ, RJ = (-1.6, -3.4, 23), (1.8, -3.6, 24)                 # esticados, quase na mira
VJ0, VJ = F((7.0, -7.0, 11.8), L0), F(RG, LJ, far=14)
VC0, VC = F(R0, LG), F(RJ, LG, far=14)
VU0, VU1 = F((7.6, -14.5, 9), LG), F((2.2, 2.6, 13.5), (-10, -12, 9), far=12)
fp("hit1", .55, [(0, FI), (.08, VJ0, "o"), (.1333, VJ, "i"), (.25, slip(VJ, 0, .5)), (.55, FI, "b")])
fp("hit2", .68, [(0, FI), (.08, VC0, "o"), (.1333, VC, "i"), (.30, slip(VC, -.2, .5)), (.68, FI, "b")])
fp("hit3", .95, [(0, FI), (.14, VU0, "o"), (.19, slip(VU0, -.8)), (.24, VU1, "i"), (.46, slip(VU1, 1.2)), (.95, FI, "s")])
VR = F((6.6, .2, 13.5), (-10.5, -12, 9), far=12)
VRS = F((10.6, -2.6, 13.5), (-10.5, -10.5, 11), far=12)            # Fenix: o punho puxa pelo lado, o passaro fica a vista
VO = F((11.5, -4.0, 11), (-11.5, -6.0, 11))
VS = F((6.5, -12.5, 12), (-11.5, -8, 10))
RISEN = [(0, FI), (.15, VU0, "o"), (.21, slip(VU0, -1.4)), (.27, VU1, "i"), (.45, VR, "s")]
fp("skill1", 2.0, RISEN + [(.84, slip(VR, .8)), (1.06, VR), (1.30, VO, "s"), (2.0, slip(VO, 1))])
fp("skill1_awake", 2.4, RISEN + [(1.02, slip(VR, .8)), (1.26, VR), (1.54, VO, "s"), (2.4, slip(VO, 1))])
fp("skill1_land", .7, [(0, VO), (.06, VS, "o"), (.22, slip(VS)), (.7, FI, "b")])


def volley(n, first, step, end, length, last):
    keys = [(0, FI), (.17, F((7.4, -7.4, 11), L0), "o")]
    for i in range(n):
        at, right = first + i * step, i % 2 == 1
        high, across = ((0, .8), (-1.2, -.6), (1.4, .6), (-.4, .4), (-1.6, -.8), (1.2, -.4), (.2, .6))[i % 7]
        hit = ((1.8 if right else -1.6) + across, -3.6 + high, 23)
        keys += [(at - .0167, F(hit, LG, far=14) if right else F(RG, hit, far=14), "i" if i == 0 else "o"), (at + .05, slip(F(hit, LG, far=14) if right else F(RG, hit, far=14), 0, .4))]
        if i < n - 1:
            keys.append((at + step - .0667, F(R0, LG) if not right else F(RG, L0), "l"))
    return keys + last(end) + [(length, FI, "b")]


VH0 = F((10.4, -7.6, 4.5), (-5, -5.4, 15))
VH = F((.9, -3.8, 27), (-11.5, -12, 8), far=17)
straight = lambda end: [(end - .20, VH0, "s"), (end - .07, slip(VH0, -.3, -1)), (end - .0167, VH, "i"), (end + .24, slip(VH, -.1, .6))]
fp("skill2", 2.2, volley(7, .25, .15, 1.50, 2.2, straight))
fp("skill2_awake", 2.2, volley(7, .25, .15, 1.50, 2.2, straight))
VG0 = F((11, -5.5, 8), (-11, -5.5, 8))
VG = F((4.2, -2.0, 18), (-4.2, -2.0, 18), far=12)
VP = F((4.0, -6.5, 14.5), (-4.0, -6.5, 14.5), far=12)
VK = F((5.0, -11.0, 12), (-5.0, -11.0, 12), far=12)
GRABBED = [(0, FI), (.11, VG0, "o"), (.24, VG, "i"), (.34, VP, "s"), (.46, slip(VP, -.8)), (.54, VK, "i")]
fp("skill3", 1.4, GRABBED + [(.80, slip(VK, -.6)), (1.06, FI, "s"), (1.4, FI)])
fp("skill3_awake", 2.1, GRABBED + [(.62, slip(VK)), (.71, VP, "s"), (.79, VK, "i"), (.90, slip(VK)), (1.02, VH0, "s"), (1.10, F((1.6, -4.2, 17), (-9, -11, 9), far=12), "o"), (1.19, F((1.8, -4.5, 16.4), (-9, -11, 9), far=12)), (1.2333, VH, "i"), (1.60, slip(VH, -.1, .6)), (2.1, FI, "b")])
fp("leap", 1.0, [(0, FI), (.08, F((6, -9.5, 11), (-6, -9, 11.5)), "o")] + [(round(.10 + .05 * i, 3), F((5.4 + 2.4 * math.sin(.05 * i * math.tau / .5), -6.8 - 1.6 * abs(math.sin(.05 * i * math.tau / .5)), 11), (-5.4 + 2.4 * math.sin(.05 * i * math.tau / .5), -6.8 - 1.2 * abs(math.cos(.05 * i * math.tau / .5)), 11.5)), "l") for i in range(1, 19)])
fp("dive", .95, [(0, VH0), (.045, slip(VH0, 0, -.6)), (.0833, VH, "i"), (.34, slip(VH, -.1, .7)), (.95, FI, "b")])
VL0 = F(RG, (-13.5, -5.5, 8))
VL = F(RG, (2.0, -3.2, 17), far=14)
fp("dive_land", 1.05, [(0, FI), (.10, VL0, "o"), (.19, slip(VL0, .3)), (.2333, VL, "i"), (.44, F(RG, (6.0, -4.5, 14), far=14), "o"), (.72, slip(FI, -1.5)), (1.05, FI, "b")])
VQ0 = F((9.5, -4.5, 12), (-3.5, -4, 14))
VQ = F((10.6, -7.8, 8.2), (6.0, -6.6, 11.5), far=14)
VW = F((1.9, -2.9, 25), (-1.9, -5.0, 25), far=16)
fp("skill5", 1.75, [(0, FI), (.14, VQ0, "o"), (.36, VQ, "s"), (.50, slip(VQ, -.3)), (.56, VQ), (.62, slip(VQ, -.5)), (.68, slip(VQ, -.4, -1.2)), (.7333, VW, "i"), (.84, slip(VW, .7, -1), "o"), (1.24, slip(VW, -.2, .3)), (1.75, FI, "b")])
VX0 = F((11.2, -5.8, 4), (-4.4, -5, 15))
VX = F((1.0, -3.2, 23), (-10.5, -10.5, 9), far=15)
VX2 = F((.6, -3.4, 29), (-12, -12, 8), far=19)
fp("skill6", 2.0, [(0, FI), (.20, VX0, "s"), (.62, slip(VX0, -.6, -1.2)), (.6833, VX, "i"), (.75, slip(VX, .6, -.9), "o"), (.80, slip(VX, -.3)), (.85, slip(VX, .4, -.6)), (.92, slip(VX, 0, -2.4)), (.9833, VX2, "i"), (1.44, slip(VX2, -.1, .6)), (2.0, FI, "b")])
fp("skill7", 3.3, [(0, FI), (.20, F((7, -1, 12), (-7, -1, 12)), "o"), (.36, F((4.5, -11, 13), (-8, -9.5, 11)), "i"), (.90, slip(F((4.5, -11, 13), (-8, -9.5, 11)), -.8)), (1.05, F((12, -1.5, 13), (-12, -1.5, 13)), "o"), (1.22, slip(F((12, -1.5, 13), (-12, -1.5, 13)), -.8)), (1.38, VX0, "s"), (1.43, slip(VX0, -.3, -.8)), (1.4833, VX2, "i"), (1.86, slip(VX2, -.1, .6)), (2.20, VRS, "s"), (2.70, slip(VRS, 1.0)), (2.7833, VS, "i"), (2.98, slip(VS)), (3.3, FI, "b")])
AWAY = F((10, -18, 8), (-10, -18, 8))
VM0, VM = F((7.5, -5.5, 12), (-7.5, -5.5, 12)), F((2.2, -5.4, 12), (-2.2, -5.4, 12), far=12)
fp("enter_mode_simple", .9, [(0, AWAY), (.16, VM0, "o"), (.24, VM, "i"), (.36, VM0, "o"), (.45, VM, "i"), (.54, slip(VM)), (.9, FI, "b")])
fp("exit_mode_simple", .9, [(0, FI), (.20, VM0, "s"), (.32, VM, "i"), (.46, slip(VM)), (.68, AWAY, "s"), (.9, AWAY)])
fp("exit_mode", 1.5, [(0, FI), (.12, VC0, "o"), (.19, VC, "i"), (.36, slip(VC)), (.58, VM0, "s"), (.70, VM, "i"), (1.04, slip(VM)), (1.26, AWAY, "s"), (1.5, AWAY)])
