# Poses do estilo Flowery. Quem le: tools/estilos/animar.py. Depois de mudar qualquer coisa aqui, rode:
#     python tools/estilos/animar.py flowery
#     python tools/estilos/ver_poses.py flowery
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
#   O golpe acontece no segundo = tick / 20 dos numeros de Flowery.java. Se mudar um, mude o outro.

# ---------------------------------------------------------------- escolhas do estilo
BAINHA = False        # True so para espada: aparece uma bainha na cintura e a lamina entra nela. Igual a SHEATH em FloweryModel.java.
DUAS_MAOS = False     # True: na guarda e nos golpes as duas maos seguram a arma.
COSTAS = False        # True: sem bainha, a arma guardada fica nas costas. False: fica na cintura.
SEGUNDA_MAO[0] = 7.0      # onde a esquerda segura: 7 = na frente da direita (lanca, martelo), -3 = atras (espada grande)

if not BAINHA:
    if COSTAS:
        pendurar((6.2, 29.0, 4.4), (-.50, -.86, .04), (0, 0, 1))
    else:
        pendurar((-5.2, 13.2, -2.6), (.10, -.45, .89))
J = 1 if DUAS_MAOS else 0
# Nestes clipes as pernas nao sao do golpe: ficam na guarda, andando ou correndo. Nunca tire os golpes e as skills daqui.
UPPER = set("hit1 hit2 hit3 skill2 skill2_awake skill3 skill3_awake skill5 skill6 skill7".split())


def legs(front, back, spread=3, turn=0):
    return dict(right_leg=((front, turn, spread), (0, 0, 0)), left_leg=((back, turn, -spread), (0, 0, 0)))


# ---------------------------------------------------------------- poses paradas
HIP = ("t", -4.4, 13.4, 5.6)                   # a mao esquerda some atras das costas, como quem esconde um truque
FREE = ("t", -12, 20, 5)                       # mao esquerda solta, equilibrando um golpe

# A guarda e de mestre de cerimonias: peito aberto, uma mao apresenta o adversario e a outra fica atras das costas.
GUARD = P(root=((0, 0, 0), (0, -.3, 0)), body=((-4, 22, 2), (0, 0, 0)), head=((2, -20, -5), (0, 0, 0)),
          r=("t", 9.6, 17.2, -8.4), sword=(.25, .55, -1), l=HIP, **legs(14, -17, 3.5, 12))
LOW = GUARD.but(root=((0, 0, 0), (0, -2.2, 1)), body=((14, 26, 0), (0, 0, 0)), head=((-12, -24, -4), (0, 0, 0)),
                right_leg=((38, 10, 4), (0, 0, -2)), left_leg=((-38, 10, -4), (0, 0, 2)))
STAND = P(root=((0, 0, 0), (0, 0, 0)), body=((0, 0, 0), (0, 0, 0)), head=((0, 0, 0), (0, 0, 0)), r=(6.4, 12.7, -.8), l=(-6.4, 12.7, -.8), sword=(-.1, -.6, -1), **legs(0, 0, 1.5))


def down(h, d, back=.2):
    """A mesma mao um pouco mais baixa, com ou sem o "t" na frente."""
    t = h[0] == "t"
    v = np.array(h[1:] if t else h, float) + (0, -d, back)
    return (("t",) if t else ()) + tuple(float(x) for x in v)


def breathe(p, d=.35):
    q = p.but(root=(p["root"][0], tuple(np.array(p["root"][1]) + (0, -d, 0))), r=down(p["r"], d * 1.4))
    q["body"] = (tuple(np.array(p["body"][0], float) + (1.6, 1.2, 0)), p["body"][1])
    s = p["sword"]
    q["sword"] = (s[0] - .03, s[1] - .07, s[2])
    return q


def other(p):
    """A mesma pose com a outra perna na frente. O jogo usa a que combina com o ultimo passo."""
    (a, x), (b, y) = p["right_leg"], p["left_leg"]
    return p.but(right_leg=((b[0], a[1], a[2]), y), left_leg=((a[0], b[1], b[2]), x))


clip("idle", 3.2, [(0, GUARD), (1.6, breathe(GUARD)), (3.2, GUARD)], loop=True)
clip("idle2", 3.2, [(0, other(GUARD)), (1.6, other(breathe(GUARD))), (3.2, other(GUARD))], loop=True)
clip("idle_crouch", 3.2, [(0, LOW), (1.6, breathe(LOW, .25)), (3.2, LOW)], loop=True)
clip("idle_crouch2", 3.2, [(0, other(LOW)), (1.6, other(breathe(LOW, .25))), (3.2, other(LOW))], loop=True)

# ---------------------------------------------------------------- andar, correr, pular: as pernas sao as do mod, voce so diz onde vao os bracos
ARMS = dict(r=("t", 9.0, 15.0, -6), sword=(.1, .3, -1), l=HIP, junto=0)
moving("walk", ARMS, sway=(.2, .6, 1.9), lean=(-2, 10, 0), keep=.7)
moving("walk_left", ARMS, sway=(0, .3, .5), lean=(-1, 12, 0), keep=.7)
moving("walk_right", ARMS, sway=(0, .3, .5), lean=(-1, 12, 0), keep=.7)
moving("walk_back", ARMS, sway=(0, .3, .6), lean=(-4, 12, 0), keep=.7)
moving("walk_crouch", ARMS, sway=(0, .2, .4), lean=(4, 12, 0))
# Corre de bracos abertos para tras, peito na frente.
moving("run", dict(r=("t", 11, 17, 7.5), sword=((.25, -.12, 1), (0, 1, .1)), l=("t", -11, 17, 7.5)), sway=(.3, .8, 1.6), lean=(12, 0, 0))
AIR = dict(r=("t", 12.5, 24, -2), sword=(.25, .5, -1), l=("t", -12.5, 24, -2))
moving("jump", AIR)
moving("fall", AIR)
moving("fall_loop", dict(AIR, l=("t", -12, 27, 0), r=("t", 12, 27, 0)), sway=(.4, .5, .4))
LAND = dict(r=("t", 7.5, 13.5, -7), sword=(-.1, .1, -1), l=("t", -9, 14, 4))
moving("fall_ground", LAND)
moving("fall_ground_walk_transition", LAND)

# Defesa: os dois bracos cruzados na frente do rosto, espiando por cima.
BLOCK = GUARD.but(body=((6, 10, 0), (0, 0, 0)), head=((4, -8, 0), (0, 0, 0)), r=(-2.4, 24.6, -8.6), sword=((-.80, .60, -.12), (0, .2, -1)), l=(3.0, 22.0, -9.6), root=((0, 0, 0), (0, -1.6, 1)), stretch=4.5)
clip("defend_start", .25, [(0, GUARD), (.25, BLOCK, "o")])
clip("defend_loop", 3, [(0, BLOCK), (1.5, BLOCK.but(r=(-2.4, 24.1, -8.6), l=(3.0, 21.6, -9.6))), (3, BLOCK)], loop=True)

# ---------------------------------------------------------------- pecas dos golpes
RIGHT = GUARD.but(body=((-10, -46, 6), (0, 0, 1.0)), head=((8, 42, -4), (0, 0, 0)), r=(14, 22, 5), sword=((.55, .80, .55), UP), l=("t", -9, 19, -8))              # martelo puxado la para tras
LEFT = GUARD.but(body=((-8, 58, -8), (0, 0, .8)), head=((4, -52, 6), (0, 0, 0)), r=(-7.5, 22.5, -5), sword=((-.70, .55, .65), UP), l=("t", -11, 16, 6))           # espadona puxada para a esquerda
MIDDLE = GUARD.but(body=((8, 14, 0), (0, 0, -.6)), head=((-4, -12, 0), (0, 0, 0)), r=(3, 19.5, -15), sword=((-.10, .06, -1), UP), l=FREE, stretch=5)
TO_RIGHT = GUARD.but(body=((16, -44, 8), (.4, 0, -1.4)), head=((-10, 40, -5), (0, 0, 0)), r=(16, 16.5, -3), sword=((.95, -.12, .10), UP), l=FREE)
TO_LEFT = GUARD.but(body=((18, 60, -7), (0, 0, -1.4)), head=((-11, -52, 5), (0, 0, 0)), r=(-7, 14.5, -8), sword=((-.95, -.24, .20), UP), l=("t", -11, 19, 7))
ABOVE = GUARD.but(body=((-22, 10, 0), (0, 0, 1.4)), head=((10, -8, 0), (0, 0, 0)), r=(5, 33, 1), sword=((-.10, .60, .90), UP), l=("t", -9, 25, -4))
# O soco de verdade: o corpo inteiro recua, a mao sai da cintura de tras e o ombro passa da cabeca.
COCK = GUARD.but(body=((-12, -62, 3), (0, 0, 2.2)), head=((9, 56, -3), (0, 0, 0)), r=("t", 9.5, 17.5, 9), sword=((-.10, .04, -1), UP), l=(-3, 23, -12.5), stretch=5)
PUNCH = GUARD.but(body=((20, 58, -5), (0, 0, -3.0)), head=((-16, -52, 4), (0, 0, 0)), r=(.2, 21.8, -23), sword=((-.02, .02, -1), UP), l=("t", -10.5, 17, 8), stretch=7)
# As poses de palco.
TADA = GUARD.but(body=((-14, 0, 0), (0, 0, 1)), head=((-8, 0, 0), (0, 0, 0)), r=("t", 13.5, 33.5, -2), sword=((.4, 1, 0), (0, 0, 1)), l=("t", -13.5, 33.5, -2), stretch=4.5)
HUG = GUARD.but(body=((18, 0, 0), (0, 0, -.6)), head=((16, 0, 0), (0, 0, 0)), r=(-2.5, 16, -8), sword=((-.6, .2, -1), UP), l=(2.5, 14.5, -8.6), stretch=4.5)
POINT = GUARD.but(body=((-6, -34, 2), (0, 0, .6)), head=((4, 31, 0), (0, 0, 0)), r=("t", 8.5, 14, 6), sword=((.2, -.6, -1), UP), l=(-.6, 24.5, -16), stretch=5)
SNAP = GUARD.but(body=((-4, 30, 3), (0, 0, 0)), head=((2, -27, -7), (0, 0, 0)), r=(5.5, 28, -9.5), sword=((-.2, 1, -.2), (0, 0, 1)), l=HIP)


def after(p, d=.8, turn=3):
    """A mesma pose um pouco mais adiante. Use para segurar o fim de um golpe: nada fica congelado."""
    (x, y, z), at = p["body"]
    return p.but(body=((x + 2, y + (turn if y > 0 else -turn), z), at), r=down(p["r"], d, .5))


# ---------------------------------------------------------------- os tres golpes do clique. Acertam em 0.15, 0.15 e 0.25 (BLOW_AT 3, 3, 5)
clip("hit1", .72, [(0, GUARD), (.08, RIGHT, "o"), (.12, MIDDLE, "l"), (.17, TO_LEFT, "o"), (.32, after(TO_LEFT)), (.72, GUARD, "b")])
clip("hit2", .76, [(0, GUARD), (.08, LEFT, "o"), (.12, MIDDLE, "l"), (.18, TO_RIGHT, "o"), (.34, after(TO_RIGHT)), (.76, GUARD, "b")])
clip("hit3", 1.0, [(0, GUARD), (.14, COCK, "o"), (.20, after(COCK, .2, 5)), (.24, PUNCH, "i"), (.48, after(PUNCH, .5, 4)), (1.0, GUARD)])

# ---------------------------------------------------------------- skills
# 1: a voadora. Agacha e recua ate 0.20, estica o corpo inteiro em 0.30 e fica assim ate o servidor dizer que acertou.
CROUCH = P(root=((10, 0, 0), (0, -4.5, 3)), body=((26, -26, 0), (0, 0, 0)), head=((-26, 22, 0), (0, 0, 0)), r=("t", 10, 15, 9), sword=((.2, -.4, 1), UP), l=("t", -9, 18, -9), stretch=4, right_leg=((62, 0, 4), (0, 2.6, -2)), left_leg=((-34, 0, -4), (0, 1, 1)))
FLY = P(root=((38, 0, 0), (0, 2, 0)), body=((-30, -20, 0), (0, 0, 0)), head=((20, 18, 0), (0, 0, 0)), r=("t", 13.5, 21, 6), sword=((.5, .2, 1), UP), l=("t", -12, 20, -7), stretch=4, right_leg=((52, 0, 1), (0, .5, -1)), left_leg=((-6, 0, -5), (0, 3.2, -1)))
FLY2 = FLY.but(root=((41, 0, 3), (0, 2.3, 0)), r=("t", 14, 22.2, 6.5), l=("t", -12.4, 21, -6))
clip("skill1", .95, [(0, GUARD), (.18, CROUCH, "o"), (.23, CROUCH.but(root=((12, 0, 0), (0, -5.1, 3.4)))), (.31, FLY, "o"), (.6, FLY2), (.95, FLY)])
clip("skill1_awake", 1.35, [(0, GUARD), (.20, TADA, "o"), (.36, after(TADA, -.4)), (.50, CROUCH, "s"), (.58, CROUCH.but(root=((12, 0, 0), (0, -5.1, 3.4)))), (.66, FLY, "o"), (.95, FLY2), (1.35, FLY)])
clip("skill5_kick", .9, [(0, POINT), (.14, CROUCH, "o"), (.18, CROUCH), (.26, FLY, "o"), (.55, FLY2), (.9, FLY)])
# Acertou: o joelho dobra no impacto, ele quica, da um mortal para tras e pousa de bracos abertos.
SQUASH = FLY.but(root=((24, 0, 0), (0, 0, 2.5)), right_leg=((62, 0, 1), (0, 3.4, 1.5)), body=((-2, -14, 0), (0, 0, 0)), head=((-14, 12, 0), (0, 0, 0)))
BALL = P(root=((0, 0, 0), (0, 2, 0)), body=((34, 0, 0), (0, 0, 0)), head=((20, 0, 0), (0, 0, 0)), r=("t", 6.5, 14, -8), sword=((.1, .2, -1), UP), l=("t", -6.5, 14, -8), right_leg=((88, 0, 3), (0, 3, -2)), left_leg=((78, 0, -3), (0, 3, -2)))
turn = lambda a, b, way=1: (lambda t, s: s.__setitem__("root", (s["root"][0] + np.array([way * 360 * ease(max(0, min(1, (t - a) / (b - a))), "s"), 0, 0]), s["root"][1])))
TOUCH = LOW.but(root=((0, 0, 0), (0, -3.6, 0)), body=((24, 8, 0), (0, 0, 0)), head=((-16, -6, 0), (0, 0, 0)), r=("t", 13, 20, 3), l=("t", -13, 20, 3), right_leg=((48, 0, 7), (0, .6, -2)), left_leg=((40, 0, -7), (0, .6, 1)))
clip("skill1_hit", 1.05, [(0, FLY), (.05, SQUASH, "o"), (.14, BALL, "s"), (.44, BALL), (.56, TOUCH, "i"), (.68, after(TOUCH, .4)), (.82, TADA.but(body=((-8, 10, 0), (0, 0, 0))), "o"), (1.05, GUARD)], over=turn(.08, .54, 1))
clip("skill1_miss", .8, [(0, FLY), (.16, TUCKED := BALL.but(body=((20, 0, 0), (0, 0, 0))), "s"), (.34, TOUCH, "i"), (.48, after(TOUCH, .4)), (.8, GUARD)])
# 2: bate palma na frente do peito e some. O corpo que fica e o boneco.
CLAP = GUARD.but(body=((10, 0, 0), (0, 0, 0)), head=((-6, 0, 0), (0, 0, 0)), r=(1.4, 20, -11.5), sword=((-.4, .6, -1), UP), l=(-1.4, 20, -11.5), stretch=4.5)
clip("skill2", .8, [(0, GUARD), (.06, TADA.but(body=((-4, 0, 0), (0, 0, 0)))), (.12, CLAP, "i"), (.28, after(CLAP, .3)), (.8, GUARD)])
clip("skill2_awake", .8, [(0, GUARD), (.06, TADA.but(body=((-4, 0, 0), (0, 0, 0)))), (.12, CLAP, "i"), (.28, after(CLAP, .3)), (.8, GUARD)])
# 3: puxa a parede do chao com as duas maos. Ela sobe em 0.30.
PULL = GUARD.but(body=((36, 0, 0), (0, 0, -1)), head=((-26, 0, 0), (0, 0, 0)), r=(6, 9.5, -11), sword=((.1, -.6, -1), UP), l=(-6, 9.5, -11), stretch=5)
LIFT = GUARD.but(body=((-18, 0, 0), (0, 0, 1)), head=((6, 0, 0), (0, 0, 0)), r=(8, 33, -7), sword=((.1, 1, -.3), (0, 0, 1)), l=(-8, 33, -7), stretch=5)
clip("skill3", 1.0, [(0, GUARD), (.17, PULL, "o"), (.22, after(PULL, .6)), (.32, LIFT, "o"), (.52, after(LIFT, .8)), (1.0, GUARD)])
clip("skill3_awake", 1.15, [(0, GUARD), (.17, PULL, "o"), (.22, after(PULL, .6)), (.32, LIFT, "o"), (.66, after(LIFT, 1.2)), (1.15, GUARD)])
# 4: impulso, mortal para a frente, queda aberta. Com a nuvem: pisa, afunda e sai girando de lado. O clique vira o pisao.
TUCK = BALL.but(root=((0, 0, 0), (0, 0, 0)))
SPREAD = P(root=((0, 0, 0), (0, 0, 0)), body=((-10, 10, 0), (0, 0, 0)), head=((6, -8, 0), (0, 0, 0)), r=("t", 13.5, 27, -3), sword=((.8, .4, -.5), UP), l=("t", -13.5, 27, -1), right_leg=((40, 0, 6), (0, 2.2, 0)), left_leg=((-28, 0, -6), (0, 0, 0)))
spin = lambda a, b: turn(a, b, -1)
clip("leap", 1.4, [(0, LOW), (.10, SPREAD.but(r=("t", 8, 32, -4), sword=((.1, 1, -.2), (0, 0, 1)), l=("t", -8, 32, -4)), "o"), (.28, TUCK), (.62, TUCK), (.82, SPREAD, "o"), (1.4, SPREAD.but(body=((-4, 14, 0), (0, 0, 0))))], over=spin(.14, .78))
STEP = P(root=((8, 0, 0), (0, -3, 0)), body=((24, 0, 0), (0, 0, 0)), head=((-12, 0, 0), (0, 0, 0)), r=("t", 11, 15, 8), sword=((.2, -.4, 1), UP), l=("t", -11, 15, 8), right_leg=((58, 0, 5), (0, 3.4, -2)), left_leg=((46, 0, -5), (0, 3, -1)))
REACH = SPREAD.but(root=((0, 0, 0), (0, 1.6, 0)), body=((-16, 0, 0), (0, 0, 0)), head=((-14, 0, 0), (0, 0, 0)), r=("t", 6, 36, -2), sword=((.1, 1, -.2), (0, 0, 1)), l=("t", -12, 24, 4), right_leg=((-20, 0, 3), (0, 0, 0)), left_leg=((54, 0, -3), (0, 2.6, -1)), stretch=5)
pirouette = lambda t, s: s.__setitem__("root", (s["root"][0] + np.array([0, 360 * ease(max(0, min(1, (t - .12) / .5)), "s"), 0]), s["root"][1]))
clip("leap_cloud", 1.4, [(0, SPREAD), (.07, STEP, "o"), (.12, STEP.but(root=((10, 0, 0), (0, -3.8, 0)))), (.20, REACH, "o"), (.60, REACH), (.85, SPREAD, "s"), (1.4, SPREAD.but(body=((-4, 14, 0), (0, 0, 0))))], over=pirouette)
DIVE = P(root=((20, 0, 0), (0, 0, 0)), body=((-34, 14, 0), (0, 0, 0)), head=((40, -12, 0), (0, 0, 0)), r=("t", 12, 29, 3), sword=((.5, 1, .2), (0, 0, 1)), l=("t", -12, 29, 3), stretch=4, right_leg=((6, 0, 1), (0, -.6, -2)), left_leg=((62, 0, -4), (0, 3.6, -1)))
clip("dive", .6, [(0, SPREAD), (.14, DIVE, "s"), (.6, DIVE)])
STUCK = LOW.but(r=("t", 13, 22, 4), sword=(.3, .2, 1), l=("t", -13, 18, -4), body=((34, 16, 0), (0, 0, 0)), head=((-24, -12, 0), (0, 0, 0)), root=((0, 0, 0), (0, -4.4, 0)), right_leg=((56, 6, 6), (0, .8, -2)), left_leg=((-46, 6, -6), (0, 0, 2)))
clip("dive_land", .7, [(0, STUCK), (.25, after(STUCK, .4)), (.7, GUARD)])
# 5: aponta o alvo e rege o elenco: um gesto por figura, a cada 0.25 segundo desde 0.50. A voadora fecha.
BEAT_A = POINT.but(r=("t", 12, 30, -6), sword=((.3, 1, -.3), (0, 0, 1)), body=((-8, -26, 4), (0, 0, .6)), head=((4, 24, 0), (0, 0, 0)))
BEAT_B = POINT.but(r=(1.5, 18, -14), sword=((-.5, .1, -1), UP), body=((8, -18, -3), (0, 0, -.6)), head=((-6, 17, 0), (0, 0, 0)))
clip("skill5", 2.6, [(0, GUARD), (.22, TADA, "o"), (.40, POINT, "o")] + [(.44 + .25 * i + .06, (BEAT_B if i % 2 == 0 else BEAT_A), "o") for i in range(8)] + [(2.5, POINT, "s"), (2.6, POINT)])
# 6: a mao mergulha atras das costas e sai com a placa em cima da cabeca em 0.35.
HIDE = GUARD.but(body=((12, -40, 0), (0, 0, 0)), head=((-6, 34, 0), (0, 0, 0)), r=("t", 7, 13, 8), sword=((0, -.6, 1), UP), l=("t", -9, 18, -7), stretch=4.5)
HOIST = GUARD.but(body=((-10, 8, 0), (0, 0, .6)), head=((-14, -6, 0), (0, 0, 0)), r=(3, 34, -3), sword=((0, 1, -.05), (0, 0, 1)), l=("t", -13, 22, -4), stretch=5)
clip("skill6", 1.05, [(0, GUARD), (.18, HIDE, "o"), (.24, HIDE), (.35, HOIST, "b"), (.62, after(HOIST, .6)), (1.05, GUARD)])
# 7: abraca o peito, abre o cenario em 0.30, rege as luzes e salta para fora de cena em 2.0.
WAVE = TADA.but(body=((-10, 24, 0), (0, 0, .8)), head=((-4, -20, 0), (0, 0, 0)), r=("t", 13, 24, -7), l=("t", -12, 34, -1))
WAVE2 = TADA.but(body=((-10, -24, 0), (0, 0, .8)), head=((-4, 20, 0), (0, 0, 0)), r=("t", 12, 34, -1), l=("t", -13, 24, -7))
clip("skill7", 4.3, [(0, GUARD), (.18, HUG, "o"), (.26, HUG), (.38, TADA, "b"), (.75, after(TADA, .8)), (1.05, WAVE, "s"), (1.35, WAVE2, "s"), (1.62, TADA, "s"), (1.82, HUG.but(body=((28, 0, 0), (0, 0, 0))), "o"), (1.98, TADA.but(body=((-20, 0, 0), (0, 0, 1))), "o"), (4.3, TADA)])
# A reverencia: um braco varre o chao e o outro vai para tras.
BOW = P(root=((0, 0, 0), (0, -1.4, 1)), body=((62, 0, 0), (0, 0, 0)), head=((14, 0, 0), (0, 0, 0)), r=(5, 15, -9), sword=((-.5, -.3, -1), UP), l=("t", -13, 23, 7), stretch=5, right_leg=((-16, 0, 3), (0, 0, 1)), left_leg=((18, 0, -3), (0, 0, -1)))
clip("bow", 1.5, [(0, TADA), (.16, TADA), (.42, BOW, "s"), (.92, BOW.but(body=((65, 0, 0), (0, 0, 0)))), (1.18, TADA.but(body=((-6, 6, 0), (0, 0, 0))), "s"), (1.5, GUARD)])

# ---------------------------------------------------------------- entradas (F simples, X comum, V despertar) e saidas
DUST_A = STAND.but(body=((6, -14, 0), (0, 0, 0)), head=((16, 20, 0), (0, 0, 0)), r=(-3, 21, -6.5), sword=((-.8, 0, -.6), UP), l=(-7.5, 15, -3))
DUST_B = DUST_A.but(r=(-7.5, 19, -6.5), sword=((-.8, -.3, -.6), UP))
# F: espana o ombro duas vezes e entra na guarda.
clip("enter_mode_simple", .9, [(0, STAND), (.18, DUST_A, "o"), (.27, DUST_B, "o"), (.35, DUST_A), (.44, DUST_B, "o"), (.60, TADA.but(body=((-6, 14, 0), (0, 0, 0)), **legs(8, -10, 3)), "o"), (.9, GUARD)])
# X: cabeca baixa, abre os bracos devagar, e o cenario aparece atras dele em 1.30 quando estala os dedos.
BOWED = STAND.but(body=((14, 0, 0), (0, 0, 0)), head=((24, 0, 0), (0, 0, 0)))
clip("enter_mode_common", 2.6, [(0, STAND), (.35, BOWED, "s"), (.70, BOWED.but(head=((28, 0, 0), (0, 0, 0)))), (.98, HUG.but(**legs(0, 0, 1.5)), "s"), (1.18, HUG.but(body=((24, 0, 0), (0, 0, 0)), **legs(0, 0, 1.5))), (1.30, TADA.but(**legs(6, -6, 4)), "b"), (1.72, after(TADA, 1.0)),
                                (1.92, SNAP, "s"), (2.02, SNAP.but(r=(6, 29.5, -9)), "o"), (2.25, SNAP), (2.6, GUARD, "b")])
# Do simples para o comum: uma volta completa no calcanhar e os bracos abrem.
heel = lambda t, s: s.__setitem__("root", (s["root"][0] + np.array([0, -360 * ease(max(0, min(1, (t - .18) / .42)), "s"), 0]), s["root"][1]))
clip("enter_mode_common2", 1.5, [(0, GUARD), (.18, HUG, "o"), (.55, HUG.but(body=((6, 0, 0), (0, 0, 0)))), (.68, TADA, "b"), (1.05, after(TADA, 1.0)), (1.5, GUARD)], over=heel)
# V: o elenco pendurado gira em volta. Ele abre os bracos e deixa todo mundo entrar. Encolhe em 2.10 e estoura em 2.50 (impact em TIMING).
RISE = TADA.but(root=((0, 0, 0), (0, 5, 0)), body=((-18, 0, 0), (0, 0, 0)), head=((-22, 0, 0), (0, 0, 0)), right_leg=((-6, 0, 4), (0, 0, 0)), left_leg=((-16, 0, -4), (0, 0, 0)))
CURL = HUG.but(root=((0, 0, 0), (0, 6.5, 0)), body=((40, 0, 0), (0, 0, 0)), head=((26, 0, 0), (0, 0, 0)), right_leg=((74, 0, 3), (0, 3, -2)), left_leg=((60, 0, -3), (0, 2.4, -1)))
REAL = PUNCH.but(root=((0, 0, 0), (0, -1.2, 0)), body=((-8, 34, 0), (0, 0, -1)), head=((6, -32, 0), (0, 0, 0)), r=(.5, 23.5, -18), sword=((-.02, .1, -1), UP), l=("t", -6, 13.5, 6), stretch=6)
clip("enter_mode_full", 4.1, [(0, GUARD), (.35, HUG, "s"), (.60, TADA, "b"), (1.30, RISE, "s"), (1.75, RISE.but(root=((0, 0, 0), (0, 6.4, 0)))), (2.15, CURL, "s"), (2.42, CURL.but(root=((0, 0, 0), (0, 6.9, 0)), body=((44, 0, 0), (0, 0, 0)))), (2.50, RISE.but(root=((0, 0, 0), (0, 2, 0)), body=((-26, 0, 0), (0, 0, 0)), head=((-16, 0, 0), (0, 0, 0))), "o"),
                              (2.80, TOUCH, "i"), (3.00, after(TOUCH, .4)), (3.18, REAL, "b"), (3.72, after(REAL, .5)), (4.1, GUARD)])
# Guardar: a reverencia curta. Com o estilo completo, a longa.
SHORT = BOW.but(body=((34, 0, 0), (0, 0, 0)), head=((10, 0, 0), (0, 0, 0)), r=(2, 19, -8))
clip("exit_mode_simple", 1.1, [(0, GUARD), (.35, SHORT, "s"), (.62, SHORT.but(body=((36, 0, 0), (0, 0, 0)))), (1.1, STAND)])
clip("exit_mode", 1.6, [(0, GUARD), (.20, TADA, "o"), (.48, BOW, "s"), (.98, BOW.but(body=((65, 0, 0), (0, 0, 0)))), (1.6, STAND)])

# Segundos que o codigo usa. length = duracao, draw = o estalo da entrada, impact = o estouro do despertar.
TIMING = {
    "enter_mode_simple": dict(length=.9, draw=.60), "enter_mode_common": dict(length=2.6, draw=1.30), "enter_mode_common2": dict(length=1.5, draw=.68),
    "enter_mode_full": dict(length=4.1, impact=2.5), "exit_mode_simple": dict(length=1.1), "exit_mode": dict(length=1.6),
}
for _nome in sorted(UPPER) + ["leap", "leap_cloud", "dive", "dive_land", "skill1", "skill1_awake", "skill1_hit", "skill1_miss", "skill5_kick", "bow"]:
    TIMING.setdefault(_nome, dict(length=SAMPLES[_nome][0]))

# ---------------------------------------------------------------- primeira pessoa: um clipe fp_ para cada um dos de cima, com os MESMOS segundos
# F(mao direita, ponta, mao esquerda): x para a direita, y para cima, z para LONGE do olho. A tela vai mais ou menos de x -12 a 12 e y -9 a 9 em z 12.
def F(r, sword, l=(-13, -13, 7), sheath=None, junto=0, **k):
    q = P(body=((0, 0, 0), (0, -6.5, 4)), r=(r[0], 28 + r[1], 3 - r[2]), sword=((sword[0], sword[1], -sword[2]), k.get("edge", UP)), l=(l[0], 28 + l[1], 3 - l[2]), stretch=9, junto=junto)
    if sheath:
        q["sheath"] = ((sheath[0], sheath[1], -sheath[2]), UP)
    return q


def fp(name, length, keys, loop=False):
    clip("fp_" + name, length, keys, loop)


# Mao vazia na tela: a direita aberta e baixa, a esquerda escondida atras das costas.
OFF = (-13, -15, 6)
FI = F((9.2, -8.8, 12.6), (-.30, .80, .5), OFF)
fp("idle", 3.2, [(0, FI), (1.6, F((9.2, -9.2, 12.6), (-.30, .80, .5), OFF)), (3.2, FI)], True)
fp("walk", .8333, [(0, FI), (.21, F((9.7, -9.6, 12.4), (-.30, .80, .5), OFF)), (.42, FI), (.62, F((8.8, -9.6, 12.8), (-.30, .80, .5), OFF)), (.8333, FI)], True)
FR = F((11.0, -9.6, 11), (-.40, .70, .5), (-11.0, -9.6, 11))
fp("run", .5833, [(0, FR), (.15, F((11.4, -10.6, 10), (-.40, .70, .5), (-10.6, -8.8, 12))), (.29, FR), (.44, F((10.6, -8.8, 12), (-.40, .70, .5), (-11.4, -10.6, 10))), (.5833, FR)], True)
FA = F((11.5, -6.6, 11), (-.20, .95, .45), (-11.5, -6.6, 11))
FA2 = F((11.5, -5.8, 11), (-.20, .97, .42), (-11.5, -5.8, 11))
fp("jump", .6, [(0, FI), (.2, FA, "o"), (.6, FA)])
fp("fall", .6, [(0, FA), (.6, FA2)])
fp("fall_loop", 1.6, [(0, FA2), (.8, F((11.9, -5.2, 11), (-.20, .98, .40), (-11.9, -5.2, 11))), (1.6, FA2)], True)
FB = F((3.4, -3.6, 12), (-.95, .52, .12), (-4.6, -6.0, 11), edge=(0, .2, -1))
fp("defend_start", .25, [(0, FI), (.25, FB, "o")])
fp("defend_loop", 3, [(0, FB), (1.5, F((3.4, -3.9, 12), (-.95, .52, .12), (-4.6, -6.3, 11), edge=(0, .2, -1))), (3, FB)], True)

# As mesmas pecas dos golpes, vistas pelos olhos.
VR = F((13, -5.0, 9), (.55, .85, -.10), (-10, -9, 11))
VL = F((-4.8, -4.6, 10.5), (-.76, .66, .10))
VM = F((4, -6.6, 13), (-.10, .45, 1))
VTR = F((12.4, -8.0, 10.5), (.82, .22, .50))
VTL = F((-4.6, -8.8, 11), (-.86, .16, .42), (-10, -11, 9))
VC = F((13.5, -9, 3), (-.16, .10, 1), (-3.5, -5.5, 14))
VP = F((2.6, -4.2, 20), (-.05, .05, 1), (-10, -12, 7))
VU = F((11.5, -1.5, 13.5), (.10, 1, .1), (-11.5, -1.5, 13.5), edge=(0, 0, -1))
VG = F((3.0, -9.0, 14), (-.5, .5, .7), (-3.0, -9.6, 14))
VQ = F((11.5, -12, 6), (.1, -.4, .8), (-5.5, -6.6, 16))
VDOWN = F((6, -11.5, 13), (.1, -.5, 1), (-6, -11.5, 13))


def slip(p, y=-.5):
    """Segura a pose escorregando um pouco."""
    return p.but(r=tuple(np.array(p["r"], float) + (0, y, .3)))


fp("hit1", .72, [(0, FI), (.08, VR, "o"), (.12, VM, "l"), (.17, VTL, "o"), (.32, slip(VTL)), (.72, FI)])
fp("hit2", .76, [(0, FI), (.08, VL, "o"), (.12, VM, "l"), (.18, VTR, "o"), (.34, slip(VTR)), (.76, FI)])
fp("hit3", 1.0, [(0, FI), (.14, VC, "o"), (.20, slip(VC, -.3)), (.25, VP, "i"), (.48, slip(VP, -.4)), (1.0, FI)])
VF = F((12.5, -4.5, 9), (.4, .8, .2), (-12.5, -4.5, 9))
VK = F((12, -12, 6), (.2, -.3, 1), (-9, -7, 11))
fp("skill1", .95, [(0, FI), (.18, VK, "o"), (.23, VK), (.31, VF, "o"), (.6, slip(VF, .5)), (.95, VF)])
fp("skill1_awake", 1.35, [(0, FI), (.20, VU, "o"), (.36, slip(VU)), (.50, VK, "s"), (.58, VK), (.66, VF, "o"), (.95, slip(VF, .5)), (1.35, VF)])
fp("skill5_kick", .9, [(0, VQ), (.14, VK, "o"), (.18, VK), (.26, VF, "o"), (.55, slip(VF, .5)), (.9, VF)])
fp("skill1_hit", 1.05, [(0, VF), (.06, VG, "o"), (.44, slip(VG, -1)), (.56, VDOWN, "i"), (.82, VU, "o"), (1.05, FI)])
fp("skill1_miss", .8, [(0, VF), (.16, VG, "s"), (.34, VDOWN, "i"), (.48, VDOWN), (.8, FI)])
for _n in ("skill2", "skill2_awake"):
    fp(_n, .8, [(0, FI), (.06, VU.but(r=VU["r"])), (.12, VG, "i"), (.28, slip(VG)), (.8, FI)])
for _n, _t in (("skill3", 1.0), ("skill3_awake", 1.15)):
    fp(_n, _t, [(0, FI), (.17, VDOWN, "o"), (.22, slip(VDOWN)), (.32, VU, "o"), (.55, slip(VU)), (_t, FI)])
fp("leap", 1.4, [(0, VDOWN), (.10, VU, "o"), (.28, VG), (.62, VG), (.82, FA, "o"), (1.4, FA)])
fp("leap_cloud", 1.4, [(0, FA), (.07, VDOWN, "o"), (.12, VDOWN), (.20, VU, "o"), (.60, slip(VU)), (.85, FA, "s"), (1.4, FA)])
fp("dive", .6, [(0, FA), (.14, VF, "s"), (.6, VF)])
fp("dive_land", .7, [(0, VDOWN), (.25, VDOWN), (.7, FI)])
VQ2 = VQ.but(r=VR["r"], sword=VR["sword"])
fp("skill5", 2.6, [(0, FI), (.22, VU, "o"), (.40, VQ, "o")] + [(.50 + .25 * i, (VQ.but(r=VM["r"], sword=VM["sword"]) if i % 2 == 0 else VQ2), "o") for i in range(8)] + [(2.5, VQ, "s"), (2.6, VQ)])
fp("skill6", 1.05, [(0, FI), (.18, F((13, -14, 4), (.1, -.5, -.6)), "o"), (.24, F((13, -14, 4), (.1, -.5, -.6))), (.35, F((4.5, -6.0, 15), (-.10, 1, .05), (-12, -11, 9), edge=(0, 0, -1)), "b"), (.62, F((4.5, -6.6, 15), (-.10, 1, .05), (-12, -11, 9), edge=(0, 0, -1))), (1.05, FI)])
fp("skill7", 4.3, [(0, FI), (.18, VG, "o"), (.26, VG), (.38, VU, "b"), (1.62, slip(VU)), (1.82, VG, "o"), (1.98, VU, "o"), (4.3, VU)])
fp("bow", 1.5, [(0, VU), (.42, VG, "s"), (.92, slip(VG, -1)), (1.5, FI)])
AWAY = F((10, -16, 9), (-.2, .6, .6), OFF)
fp("enter_mode_simple", .9, [(0, AWAY), (.18, F((-2, -6, 11), (-.8, .2, .5)), "o"), (.27, F((-5, -8, 11), (-.8, .1, .5)), "o"), (.35, F((-2, -6, 11), (-.8, .2, .5))), (.44, F((-5, -8, 11), (-.8, .1, .5)), "o"), (.60, VU, "o"), (.9, FI)])
fp("exit_mode_simple", 1.1, [(0, FI), (.35, VG, "s"), (.62, slip(VG)), (1.1, AWAY)])
fp("exit_mode", 1.6, [(0, FI), (.20, VU, "o"), (.48, VG, "s"), (.98, slip(VG)), (1.6, AWAY)])
