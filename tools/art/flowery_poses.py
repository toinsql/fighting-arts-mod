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

pendurar((-5.2, 13.2, -2.6), (.10, -.45, .89))
# Nestes clipes as pernas nao sao do golpe: ficam na guarda, andando ou correndo.
UPPER = set("hit1 hit2 skill2 skill2_awake skill3 skill3_awake skill5 skill6 conduct1 conduct2 conduct3".split())
# Os chutes do clique. Parado, as duas pernas sao do golpe. Andando, so a que chuta (FloweryAnimation.kicker), e a outra continua no ciclo dela.
KICKS = {"hit1": "right_leg", "hit2": "left_leg"}


def legs(front, back, spread=3, turn=0):
    return dict(right_leg=((front, turn, spread), (0, 0, 0)), left_leg=((back, turn, -spread), (0, 0, 0)))


# ---------------------------------------------------------------- poses paradas
# A guarda e de quem luta so com os pes: de lado, leve, pulando na ponta do pe. As maos ficam baixas e abertas, e so equilibram.
GUARD = P(root=((0, 0, 0), (0, -.5, 0)), body=((6, -34, -2), (0, 0, 0)), head=((-4, 31, 3), (0, 0, 0)),
          r=(8.6, 14.6, 1.6), sword=(.1, -.2, -1), l=(-6.4, 18.0, -8.2), **legs(-20, 20, 4, -14))
LOW = GUARD.but(root=((0, 0, 0), (0, -2.4, 1)), body=((20, -34, 0), (0, 0, 0)), head=((-16, 31, 3), (0, 0, 0)),
                right_leg=((-42, -12, 5), (0, 0, 2)), left_leg=((42, -12, -5), (0, 0, -2)))
STAND = P(root=((0, 0, 0), (0, 0, 0)), body=((0, 0, 0), (0, 0, 0)), head=((0, 0, 0), (0, 0, 0)), r=(6.4, 12.7, -.8), l=(-6.4, 12.7, -.8), sword=(-.1, -.6, -1), **legs(0, 0, 1.5))
FREE = ("t", -12, 20, 5)                       # mao esquerda solta, equilibrando um chute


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


def bounce(p, up=.9):
    """O quique da guarda: sobe na ponta do pe, as maos chegam um pouco depois."""
    q = p.but(root=(p["root"][0], tuple(np.array(p["root"][1]) + (0, up, 0))), r=down(p["r"], up * .9, 0), l=down(p["l"], up * 1.1, 0))
    q["body"] = (tuple(np.array(p["body"][0], float) + (-2.4, 2, 0)), p["body"][1])
    return q


# Dois quiques e uma pausa mais funda: ritmo de quem espera a hora.
def sway(p):
    sink = p.but(root=(p["root"][0], tuple(np.array(p["root"][1]) + (0, -.7, 0))))
    return [(0, p), (.20, bounce(p)), (.40, p), (.60, bounce(p)), (.80, sink), (1.20, sink.but(r=down(p["r"], .5, .2))), (1.6, p)]


clip("idle", 1.6, sway(GUARD), loop=True)
clip("idle2", 1.6, [(t, other(p)) for t, p in sway(GUARD)], loop=True)
clip("idle_crouch", 3.2, [(0, LOW), (1.6, breathe(LOW, .25)), (3.2, LOW)], loop=True)
clip("idle_crouch2", 3.2, [(0, other(LOW)), (1.6, other(breathe(LOW, .25))), (3.2, other(LOW))], loop=True)

# ---------------------------------------------------------------- andar, correr, pular: as pernas sao as do mod, voce so diz onde vao os bracos
ARMS = dict(r=("t", 9.6, 14.5, 1.5), sword=(.1, -.2, -1), l=("t", -9.0, 17, -5), junto=0)
moving("walk", ARMS, sway=(.3, 1.0, 1.2), lean=(4, -14, 0), keep=.7)
moving("walk_left", ARMS, sway=(0, .4, .5), lean=(3, -18, 0), keep=.7)
moving("walk_right", ARMS, sway=(0, .4, .5), lean=(3, -10, 0), keep=.7)
moving("walk_back", ARMS, sway=(0, .5, .6), lean=(0, -16, 0), keep=.7)
moving("walk_crouch", ARMS, sway=(0, .2, .4), lean=(8, -18, 0))
# Corre baixo, com os dois bracos largados para tras como fitas.
moving("run", dict(r=("t", 8.5, 15.5, 11), sword=((.1, -.12, 1), (0, 1, .1)), l=("t", -8.5, 15.5, 11)), sway=(.3, .9, 1.2), lean=(20, 0, 0))
AIR = dict(r=("t", 12.5, 22, 2), sword=(.25, .5, -1), l=("t", -11.5, 25, -3))
moving("jump", AIR)
moving("fall", AIR)
moving("fall_loop", dict(AIR, l=("t", -12, 28, 1), r=("t", 12, 26, 1)), sway=(.4, .5, .4))
LAND = dict(r=("t", 8.5, 13.0, 3), sword=(-.1, .1, -1), l=("t", -9, 14, -5))
moving("fall_ground", LAND)
moving("fall_ground_walk_transition", LAND)

# Defesa: os antebracos sobem como folhas na frente do rosto.
BLOCK = GUARD.but(body=((8, -12, 0), (0, 0, 0)), head=((6, 10, 0), (0, 0, 0)), r=(2.0, 24.6, -9.4), sword=((.20, .95, -.12), (0, .2, -1)), l=(-2.6, 23.4, -9.0), root=((0, 0, 0), (0, -1.7, 1)), stretch=4.5)
clip("defend_start", .25, [(0, GUARD), (.25, BLOCK, "o")])
clip("defend_loop", 3, [(0, BLOCK), (1.5, BLOCK.but(r=(2.0, 24.1, -9.4), l=(-2.6, 23.0, -9.0))), (3, BLOCK)], loop=True)


def after(p, d=.8, turn=3):
    """A mesma pose um pouco mais adiante. Use para segurar o fim de um golpe: nada fica congelado."""
    (x, y, z), at = p["body"]
    return p.but(body=((x + 2, y + (turn if y > 0 else -turn), z), at), r=down(p["r"], d, .5))


turn = lambda a, b, way=1, full=360, axis=0: (lambda t, s: s.__setitem__("root", (s["root"][0] + np.array([way * full * ease(max(0, min(1, (t - a) / (b - a))), "s") if i == axis else 0 for i in range(3)]), s["root"][1])))
both = lambda *f: (lambda t, s: [g(t, s) for g in f])

# ---------------------------------------------------------------- os tres golpes do clique. Acertam em 0.15, 0.15 e 0.25 (BLOW_AT 3, 3, 5)
# Quem joga em terceira pessoa ve tudo por tras: a perna abre para fora do corpo, senao o proprio tronco esconde o chute.
# 1: o joelho sobe, a perna direita estica alta e para fora, o tronco cai para tras e para a esquerda.
KNEE = GUARD.but(body=((10, -20, 6), (0, 0, 0)), head=((-8, 18, -4), (0, 0, 0)), r=("t", 9, 19, -5), l=("t", -10, 17, 4), right_leg=((74, -24, 2), (0, 2.4, -1)), left_leg=((-4, -10, -3), (0, 0, 0)))
FRONT = GUARD.but(body=((-24, 20, 16), (-1.2, 0, 1.4)), head=((18, -18, -8), (0, 0, 0)), r=("t", -1.5, 14.5, 6.6), sword=((.1, -.3, 1), UP), l=("t", -12, 23, -2), right_leg=((112, -46, 0), (.6, 1.2, -.5)), left_leg=((-10, -8, -6), (0, 0, .4)), stretch=4)
clip("hit1", .62, [(0, GUARD), (.08, KNEE, "o"), (.14, FRONT, "i"), (.27, after(FRONT, .5)), (.40, KNEE, "s"), (.62, GUARD, "b")])
# 2: gira nas costas e a esquerda varre de fora, alta, ate cruzar a frente.
COIL = GUARD.but(body=((6, 48, 3), (0, 0, 0)), head=((-4, -40, 0), (0, 0, 0)), r=("t", 9, 20, -6), l=("t", -9, 18, 6), right_leg=((6, 20, 4), (0, 0, 0)), left_leg=((20, 60, -20), (0, .8, .4)))
WIDE = GUARD.but(body=((-4, -10, -14), (1.0, 0, .6)), head=((4, 8, 8), (0, 0, 0)), r=("t", 11, 18, 2), sword=((.5, -.3, 1), UP), l=("t", -11, 20, 4), right_leg=((-4, -6, 6), (0, 0, 0)), left_leg=((96, 72, 0), (-.5, 1.4, -.4)), stretch=4)
ROUND = GUARD.but(body=((-6, -40, -18), (1.4, 0, .6)), head=((4, 35, 10), (0, 0, 0)), r=("t", 13, 21, 5), sword=((.5, -.3, 1), UP), l=("t", -12.5, 21, 6), right_leg=((-4, -30, 8), (0, 0, 0)), left_leg=((104, 44, 0), (-.4, 1.4, -.6)), stretch=4)
OVER = ROUND.but(body=((-4, -60, -12), (1.2, 0, .6)), head=((3, 53, 7), (0, 0, 0)), left_leg=((90, -16, 0), (.2, 1.4, -.8)))
clip("hit2", .70, [(0, GUARD), (.08, COIL, "o"), (.13, WIDE, "i"), (.18, ROUND, "l"), (.24, ROUND.but(left_leg=((103, 34, 0), (-.3, 1.4, -.6)))), (.36, OVER, "s"), (.48, KNEE.but(body=((8, -26, 0), (0, 0, 0)), head=((-6, 24, 0), (0, 0, 0)), right_leg=((-6, -10, 3), (0, 0, 0)), left_leg=((40, 0, -8), (0, 1.4, 0))), "s"), (.70, GUARD, "b")])
# 3: voadora curta, os dois pes saem do chao.
CROUCH = P(root=((10, 0, 0), (0, -4.8, 3)), body=((34, -22, 0), (0, 0, 0)), head=((-32, 20, 0), (0, 0, 0)), r=("t", 8.5, 14, 10), sword=((.2, -.4, 1), UP), l=("t", -8, 12, -7), stretch=4, right_leg=((66, 0, 5), (0, 2.8, -2)), left_leg=((-38, 0, -5), (0, 1, 1)))
FLY = P(root=((44, 0, 0), (0, 2, 0)), body=((-34, -16, 0), (0, 0, 0)), head=((16, 14, 0), (0, 0, 0)), r=("t", 9.5, 18, 11), sword=((.3, .0, 1), UP), l=("t", -9, 16, 10), stretch=4, right_leg=((49, 0, 1), (0, .2, -1.4)), left_leg=((-14, 0, -4), (0, 3.4, -1)))
FLY2 = FLY.but(root=((47, 0, 3), (0, 2.3, 0)), r=("t", 10, 19, 11.6), l=("t", -9.4, 17, 10.6))
LANDED = LOW.but(root=((0, 0, 0), (0, -3.6, 0)), body=((26, 6, 0), (0, 0, 0)), head=((-18, -4, 0), (0, 0, 0)), r=("t", 12, 19, 5), l=("t", -12, 20, 3), right_leg=((50, 0, 7), (0, .6, -2)), left_leg=((-36, 0, -7), (0, .6, 1)))
clip("hit3", .95, [(0, GUARD), (.12, CROUCH, "o"), (.24, FLY, "i"), (.38, FLY2), (.52, LANDED, "i"), (.66, after(LANDED, .4)), (.95, GUARD, "b")])

# ---------------------------------------------------------------- 1: a Jarona
# Os tempos sao os de WHITE_AT e TAKEOFF em Flowery.java. Azul agachado, branco encolhido ate o limite, e o corpo sai reto.
COILED = CROUCH.but(root=((16, 0, 0), (0, -6.2, 4.4)), body=((46, -10, 0), (0, 0, 0)), head=((-44, 9, 0), (0, 0, 0)), r=("t", 7.5, 11, 9), l=("t", -7.5, 11, 9), right_leg=((84, 0, 6), (0, 3.4, -2)), left_leg=((-30, 0, -6), (0, 2.2, 2)))
TIGHT = COILED.but(root=((18, 0, 0), (0, -6.9, 5.2)), body=((50, -8, 0), (0, 0, 0)))
# As criaturas despertas pedem skill1_awake: e o mesmo.
for _n in ("skill1", "skill1_awake"):
    clip(_n, 1.1, [(0, GUARD), (.14, CROUCH, "o"), (.25, COILED, "s"), (.52, TIGHT), (.57, FLY, "o"), (.85, FLY2), (1.1, FLY)])
# As seguintes: quica no alvo, mortal para tras encolhido, pisa no ar e sai.
SQUASH = FLY.but(root=((24, 0, 0), (0, 0, 2.5)), right_leg=((66, 0, 1), (0, 3.6, 1.5)), body=((-2, -14, 0), (0, 0, 0)), head=((-14, 12, 0), (0, 0, 0)))
BALL = P(root=((0, 0, 0), (0, 2, 0)), body=((38, 0, 0), (0, 0, 0)), head=((20, 0, 0), (0, 0, 0)), r=("t", 6, 12, -8), sword=((.1, .2, -1), UP), l=("t", -6, 12, -8), right_leg=((92, 0, 3), (0, 3, -2)), left_leg=((84, 0, -3), (0, 3, -2)))
clip("skill1_next", .95, [(0, SQUASH), (.06, BALL, "o"), (.24, BALL), (.33, COILED, "o"), (.38, TIGHT), (.42, FLY, "o"), (.70, FLY2), (.95, FLY)], over=turn(.02, .31, 1))
# Depois da finta: o ombro vai, o corpo nao vai. Volta o peso e agacha de novo.
FAKE = GUARD.but(root=((14, 0, 0), (0, -2.4, -4)), body=((28, 34, 0), (0, 0, -1)), head=((-26, -28, 0), (0, 0, 0)), r=(2, 20, -15), sword=((-.1, .1, -1), UP), l=("t", -10, 15, 8), stretch=5, right_leg=((48, 0, 3), (0, .8, -2)), left_leg=((-46, 0, -3), (0, 0, 2)))
clip("skill1_feint", 1.15, [(0, CROUCH), (.07, FAKE, "o"), (.15, after(FAKE, .3)), (.30, COILED, "s"), (.57, TIGHT), (.62, FLY, "o"), (.90, FLY2), (1.15, FLY)])
# Acertou e acabou: quica, mortal para tras, e pousa deslizando com uma mao no chao.
SLIDE = LOW.but(root=((0, 0, 0), (0, -5.4, 1)), body=((40, -30, 0), (0, 0, 0)), head=((-34, 27, 0), (0, 0, 0)), r=("t", 12.5, 24, 8), sword=((.4, .6, .8), UP), l=(-7.5, 3.0, -8), stretch=6, right_leg=((58, 0, 10), (0, 1.6, -2)), left_leg=((-58, 0, -12), (0, .6, 3)))
clip("skill1_hit", 1.0, [(0, FLY), (.05, SQUASH, "o"), (.13, BALL, "s"), (.38, BALL), (.50, SLIDE, "i"), (.70, SLIDE.but(root=((0, 0, 0), (0, -5.0, 2.4)))), (1.0, GUARD, "b")], over=turn(.07, .46, 1))
clip("skill1_miss", .8, [(0, FLY), (.16, BALL.but(body=((20, 0, 0), (0, 0, 0))), "s"), (.32, SLIDE, "i"), (.50, SLIDE.but(root=((0, 0, 0), (0, -5.1, 1.8)))), (.8, GUARD)])
# Defenderam no branco: gira de costas, bate no chao, quica uma vez e levanta num pulo so.
WHAM = P(root=((-58, 0, 6), (0, 3, 2)), body=((-10, 0, 0), (0, 0, 0)), head=((-18, 0, 8), (0, 0, 0)), r=("t", 12, 29, -2), sword=((.3, .8, -.3), UP), l=("t", -12, 27, -4), stretch=4, right_leg=((34, 0, 8), (0, 0, 0)), left_leg=((16, 0, -8), (0, .6, 0)))
FLAT = P(root=((-88, 0, 0), (0, -9.4, 10)), body=((-3, 0, 0), (0, 0, 0)), head=((6, 0, 0), (0, 0, 0)), r=("t", 13.5, 21, 0), sword=((1, .2, 0), UP), l=("t", -13.5, 21, 0), right_leg=((10, 0, 9), (0, 0, 0)), left_leg=((16, 0, -9), (0, .5, 0)))
KIP = FLAT.but(root=((-64, 0, 0), (0, -1.0, 6)), body=((40, 0, 0), (0, 0, 0)), right_leg=((104, 0, 4), (0, 2, -1)), left_leg=((98, 0, -4), (0, 2, -1)), r=("t", 6, 28, 4), l=("t", -6, 28, 4))
clip("fall", 1.5, [(0, FLY), (.10, WHAM, "o"), (.34, WHAM.but(root=((-76, 0, -4), (0, 3, 6)))), (.44, FLAT, "i"), (.52, FLAT.but(root=((-84, 0, 0), (0, -7.2, 10)), right_leg=((24, 0, 10), (0, 0, 0)), left_leg=((30, 0, -10), (0, .5, 0))), "o"), (.62, FLAT, "i"), (.98, FLAT), (1.12, KIP, "s"), (1.26, LANDED, "o"), (1.34, after(LANDED, .4)), (1.5, GUARD)])

# ---------------------------------------------------------------- o que ele planta
# 2: as duas maos afundam e sobem de uma vez, como quem puxa o bambu do chao. Sobe em 0.30.
PULL = GUARD.but(body=((34, 0, 0), (0, 0, -1)), head=((-26, 0, 0), (0, 0, 0)), r=(5, 9, -11), sword=((.1, -.6, -1), UP), l=(-5, 9, -11), stretch=5)
LIFT = GUARD.but(body=((-16, 0, 0), (0, 0, 1)), head=((6, 0, 0), (0, 0, 0)), r=(5, 34, -7), sword=((.0, 1, -.3), (0, 0, 1)), l=(-5, 34, -7), stretch=5)
clip("skill2", .95, [(0, GUARD), (.17, PULL, "o"), (.22, after(PULL, .6)), (.31, LIFT, "o"), (.50, after(LIFT, .8)), (.95, GUARD, "b")])
# Desperto: os bracos abrem para os lados e fecham, e os dois bambuzais fecham junto.
WIDE = GUARD.but(body=((-12, 0, 0), (0, 0, 1)), head=((4, 0, 0), (0, 0, 0)), r=("t", 15, 22, -1), sword=((1, .2, -.2), UP), l=("t", -15, 22, -1), stretch=5)
SHUT = GUARD.but(body=((14, 0, 0), (0, 0, -1)), head=((-10, 0, 0), (0, 0, 0)), r=(1.2, 20, -12.5), sword=((-.2, .9, -.6), UP), l=(-1.2, 20, -12.5), stretch=5)
clip("skill2_awake", 1.05, [(0, GUARD), (.17, WIDE, "o"), (.24, after(WIDE, -.4)), (.32, SHUT, "i"), (.58, after(SHUT, .3)), (1.05, GUARD, "b")])
# 3: a mao vai longe, fecha e puxa a parede para perto.
GRAB = GUARD.but(body=((18, 38, 0), (0, 0, -1.4)), head=((-14, -32, 0), (0, 0, 0)), r=(0, 22, -17.5), sword=((-.1, .3, -1), UP), l=("t", -10, 16, 7), stretch=6)
HAUL = GUARD.but(body=((-20, -46, 2), (0, 0, 1.6)), head=((12, 42, 0), (0, 0, 0)), r=("t", 10, 16, 8), sword=((.3, .3, .9), UP), l=(-3, 21, -12), stretch=5)
clip("skill3", 1.2, [(0, GUARD), (.20, GRAB, "o"), (.30, after(GRAB, -.3, 2)), (.46, HAUL, "o"), (.84, after(HAUL, .6, 4)), (1.2, GUARD)])
# Desperto: a mao gira desenhando a espiral e sobe.
TWIST = [GUARD.but(body=((6 - 8 * i, 22 * math.cos(i * 1.6), 0), (0, 0, 0)), head=((-4, -18 * math.cos(i * 1.6), 0), (0, 0, 0)), r=(6 + 4 * math.cos(i * 1.6), 15 + 4.2 * i, -9 + 4 * math.sin(i * 1.6)), sword=((.1, 1, -.3), (0, 0, 1)), l=("t", -11, 14 + i, 5), stretch=5) for i in range(5)]
clip("skill3_awake", 1.2, [(0, GUARD), (.10, TWIST[0], "o")] + [(.10 + .11 * i, TWIST[i], "l") for i in range(1, 5)] + [(.80, after(TWIST[4], -.6)), (1.2, GUARD)])

# ---------------------------------------------------------------- 4: impulso, mortal, queda aberta. Com a folha: afunda, e ela joga ele girando. O clique vira o chute.
TUCK = BALL.but(root=((0, 0, 0), (0, 0, 0)))
SPREAD = P(root=((0, 0, 0), (0, 0, 0)), body=((-10, 10, 0), (0, 0, 0)), head=((6, -8, 0), (0, 0, 0)), r=("t", 13.5, 26, -1), sword=((.8, .4, -.5), UP), l=("t", -13.5, 28, 1), right_leg=((40, 0, 6), (0, 2.2, 0)), left_leg=((-28, 0, -6), (0, 0, 0)))
clip("leap", 1.4, [(0, LOW), (.10, SPREAD.but(r=("t", 7, 33, -2), sword=((.1, 1, -.2), (0, 0, 1)), l=("t", -7, 33, -2)), "o"), (.28, TUCK), (.62, TUCK), (.82, SPREAD, "o"), (1.4, SPREAD.but(body=((-4, 14, 0), (0, 0, 0))))], over=turn(.14, .78, -1))
STEP = P(root=((8, 0, 0), (0, -3.4, 0)), body=((28, 0, 0), (0, 0, 0)), head=((-16, 0, 0), (0, 0, 0)), r=("t", 10, 14, 9), sword=((.2, -.4, 1), UP), l=("t", -10, 14, 9), right_leg=((62, 0, 6), (0, 3.6, -2)), left_leg=((54, 0, -6), (0, 3.4, -2)))
REACH = SPREAD.but(root=((0, 0, 0), (0, 1.8, 0)), body=((-16, 0, 0), (0, 0, 0)), head=((-14, 0, 0), (0, 0, 0)), r=("t", 4, 36, -1), sword=((.1, 1, -.2), (0, 0, 1)), l=("t", -4, 36, -1), right_leg=((-16, 0, 2), (0, 0, 0)), left_leg=((-8, 0, -2), (0, 0, 0)), stretch=5)
clip("leap_pad", 1.4, [(0, SPREAD), (.06, STEP, "o"), (.11, STEP.but(root=((10, 0, 0), (0, -4.4, 0)))), (.19, REACH, "o"), (.55, REACH), (.85, SPREAD, "s"), (1.4, SPREAD.but(body=((-4, 14, 0), (0, 0, 0))))], over=turn(.12, .66, 1, 360, 1))
clip("leap_pad2", 1.4, [(0, SPREAD), (.06, STEP, "o"), (.11, STEP.but(root=((10, 0, 0), (0, -4.4, 0)))), (.19, REACH, "o"), (.30, TUCK, "s"), (.66, TUCK), (.88, SPREAD, "o"), (1.4, SPREAD.but(body=((-4, 14, 0), (0, 0, 0))))], over=turn(.20, .84, 1, 720))
DIVE = P(root=((20, 0, 0), (0, 0, 0)), body=((-34, 14, 0), (0, 0, 0)), head=((40, -12, 0), (0, 0, 0)), r=("t", 9, 32, 5), sword=((.3, 1, .2), (0, 0, 1)), l=("t", -9, 32, 5), stretch=4, right_leg=((6, 0, 1), (0, -.6, -2)), left_leg=((62, 0, -4), (0, 3.6, -1)))
clip("dive", .6, [(0, SPREAD), (.14, DIVE, "s"), (.6, DIVE)])
clip("dive_land", .7, [(0, SLIDE), (.25, after(SLIDE, .4)), (.7, GUARD)])

# ---------------------------------------------------------------- 5 e 6: ele so chama. Quem luta sao os outros.
HUG = GUARD.but(body=((22, 0, 0), (0, 0, -.6)), head=((18, 0, 0), (0, 0, 0)), r=(-2.5, 17, -8), sword=((-.6, .2, -1), UP), l=(2.5, 15.5, -8.6), stretch=4.5)
OPEN = GUARD.but(body=((-16, 0, 0), (0, 0, 1)), head=((-6, 0, 0), (0, 0, 0)), r=("t", 13.5, 32, -2), sword=((.4, 1, 0), (0, 0, 1)), l=("t", -13.5, 32, -2), stretch=4.5)
SEND = GUARD.but(body=((12, 34, 0), (0, 0, -1)), head=((-9, -29, 0), (0, 0, 0)), r=(.5, 24, -17), sword=((-.1, .1, -1), UP), l=("t", -11, 18, 6), stretch=6)
clip("skill5", 1.1, [(0, GUARD), (.16, HUG, "o"), (.30, OPEN, "b"), (.50, after(OPEN, .5)), (.62, SEND, "o"), (.80, after(SEND, .4)), (1.1, GUARD)])
CROSS = GUARD.but(body=((10, -24, 0), (0, 0, 0)), head=((-6, 21, 0), (0, 0, 0)), r=(-3.4, 21, -9), sword=((-.8, .4, -.5), UP), l=(3.4, 20, -9.8), stretch=4.5)
clip("skill6", 1.1, [(0, GUARD), (.18, CROSS, "o"), (.26, after(CROSS, .2, 3)), (.38, WIDE, "b"), (.62, after(WIDE, .4)), (.74, SEND, "o"), (.88, after(SEND, .4)), (1.1, GUARD)])
# 7: agacha devagar ate virar so uma sombra, e some. O resto sao as passagens.
clip("skill7", 1.2, [(0, GUARD), (.20, OPEN, "o"), (.42, COILED, "s"), (.90, TIGHT), (1.0, FLY, "o"), (1.2, FLY2)])
# A volta: cai em pe de costas para o estouro, e so depois levanta a cabeca.
DONE = LANDED.but(root=((0, 0, 0), (0, -6.0, 0)), body=((40, 0, 0), (0, 0, 0)), head=((26, 0, 0), (0, 0, 0)), right_leg=((74, 0, 8), (0, 2.2, -2)), left_leg=((-44, 0, -8), (0, 1.6, 2)), l=(-6, 3.4, -7), stretch=6)
clip("return", 1.2, [(0, DONE), (.42, DONE.but(body=((43, 0, 0), (0, 0, 0)))), (.66, OPEN.but(body=((-8, 0, 0), (0, 0, 0)), head=((-4, 0, 0), (0, 0, 0)), r=("t", 12.5, 15, 3), l=("t", -12.5, 15, 3)), "b"), (.86, OPEN.but(body=((-6, 0, 0), (0, 0, 0)), r=("t", 12.5, 14.4, 3), l=("t", -12.5, 14.4, 3))), (1.2, GUARD)])

# ---------------------------------------------------------------- a Fonte Escura
# V de novo: agacha com a faca, sobe com ela em cima da cabeca, desce e crava em 1.20 (PLUNGE_AT 24). A fonte nasce e o vento empurra ele.
HOIST = P(root=((-10, 0, 0), (0, 24, 0)), body=((-26, 0, 0), (0, 0, 0)), head=((-4, 0, 0), (0, 0, 0)), r=(2.2, 33, -4), sword=((-.2, 1, -.2), (0, 0, 1)), l=(-2.2, 33, -4), stretch=6, right_leg=((34, 0, 6), (0, 1.6, 0)), left_leg=((-30, 0, -6), (0, 1.2, 1)))
STAB = P(root=((6, 0, 0), (0, -5.6, 0)), body=((62, 0, 0), (0, 0, -1)), head=((-40, 0, 0), (0, 0, 0)), r=(1.8, 8, -18), sword=((-.1, -1, -.3), (0, 0, -1)), l=(-1.8, 8, -18), stretch=6, right_leg=((76, 0, 9), (0, 2.6, -2)), left_leg=((-40, 0, -9), (0, 1.6, 2)))
THROWN = P(root=((-16, 0, 0), (0, 4, 0)), body=((-20, 0, 0), (0, 0, 0)), head=((22, 0, 0), (0, 0, 0)), r=("t", 13, 24, -9), sword=((.5, .3, -1), UP), l=("t", -13, 25, -9), right_leg=((38, 0, 8), (0, 1, 0)), left_leg=((20, 0, -8), (0, .4, 0)))
clip("plunge", 2.6, [(0, GUARD), (.20, COILED.but(r=(2, 15, -9), l=(-2, 15, -9), stretch=5), "o"), (.34, COILED.but(root=((18, 0, 0), (0, -6.8, 4.4)), r=(2, 14, -9), l=(-2, 14, -9), stretch=5)), (.66, HOIST, "o"), (.94, HOIST.but(root=((-16, 0, 0), (0, 25, 0)), body=((-34, 0, 0), (0, 0, 0)))), (1.20, STAB, "i"), (1.50, STAB.but(body=((66, 0, 2), (0, 0, -1)), root=((6, 0, 0), (0, -6.0, 0)))), (1.62, THROWN, "o"), (1.86, THROWN.but(root=((-10, 0, 0), (0, 3, 0)))), (2.02, LANDED, "i"), (2.20, after(LANDED, .4)), (2.6, GUARD)])
# O chefe rege a caixa: um corte com a mao, as duas maos sobem, as duas descem com peso.
CUT0 = GUARD.but(body=((4, 44, 0), (0, 0, .6)), head=((-4, -38, 0), (0, 0, 0)), r=(-6, 23, -8), sword=((-1, .3, -.3), UP), l=("t", -11, 17, 5), stretch=5)
CUT1 = GUARD.but(body=((6, -44, 0), (0, 0, -1)), head=((-4, 40, 0), (0, 0, 0)), r=("t", 15, 23, -6), sword=((1, .1, -.5), UP), l=("t", -10, 16, 6), stretch=6)
clip("conduct1", .62, [(0, GUARD), (.09, CUT0, "o"), (.20, CUT1, "i"), (.36, after(CUT1, .4)), (.62, GUARD, "b")])
clip("conduct2", .62, [(0, GUARD), (.09, PULL, "o"), (.22, OPEN, "i"), (.38, after(OPEN, .5)), (.62, GUARD, "b")])
PRESS = GUARD.but(body=((30, 0, 0), (0, 0, -1)), head=((-20, 0, 0), (0, 0, 0)), r=(6, 15, -15), sword=((0, -.5, -1), UP), l=(-6, 15, -15), stretch=5)
clip("conduct3", .62, [(0, GUARD), (.12, OPEN.but(r=("t", 5, 35, -1), l=("t", -5, 35, -1)), "o"), (.23, PRESS, "i"), (.38, after(PRESS, .3)), (.62, GUARD, "b")])

# ---------------------------------------------------------------- o skate do modo Simples: de lado, joelho mole, um pe empurra de vez em quando
SKATE = P(root=((0, -62, 0), (0, 1.2, 0)), body=((16, 6, 0), (0, 0, 0)), head=((-8, 54, 6), (0, 0, 0)), r=("t", 11.5, 18, 2), sword=((.5, -.1, -1), UP), l=("t", -11.5, 19, -2), right_leg=((16, 0, 15), (0, 1.0, 0)), left_leg=((14, 0, -17), (0, 1.0, 0)))
SKATE2 = SKATE.but(root=((0, -60, 3), (0, .3, 0)), body=((20, 8, -3), (0, 0, 0)), r=("t", 11.5, 16.6, 3), l=("t", -12, 20.6, -2), right_leg=((22, 0, 15), (0, 1.9, 0)), left_leg=((20, 0, -17), (0, 1.9, 0)))
KICKOFF = SKATE.but(root=((6, -48, 0), (0, .2, 0)), body=((24, 20, 0), (0, 0, 0)), head=((-14, 30, 4), (0, 0, 0)), r=("t", 11, 20, 8), l=("t", -9, 16, -7), right_leg=((-40, 0, 8), (0, -.6, 2)), left_leg=((24, 0, -14), (0, 1.9, -1)))
clip("skate", 2.4, [(0, SKATE), (.22, KICKOFF.but(right_leg=((20, 0, 8), (0, -.9, -1))), "s"), (.48, KICKOFF, "o"), (.72, SKATE, "s"), (1.3, SKATE2), (1.9, SKATE), (2.4, SKATE)], loop=True)
OLLIE = SKATE.but(root=((-8, -62, 0), (0, 2.6, 0)), body=((26, 6, 0), (0, 0, 0)), r=("t", 13, 29, 0), l=("t", -13, 28, -2), right_leg=((64, 0, 14), (0, 3.6, 0)), left_leg=((58, 0, -14), (0, 3.6, 0)))
clip("skate_flip", 1.2, [(0, SKATE2.but(root=((0, -60, 0), (0, -1.2, 0)))), (.10, OLLIE, "o"), (.55, OLLIE), (.80, SKATE.but(r=("t", 13, 24, 0), l=("t", -13, 24, -2)), "s"), (1.2, SKATE)])

# ---------------------------------------------------------------- entradas (F simples, X comum, V despertar) e saidas
# F: bate a ponta do pe duas vezes e quica para a guarda.
TAP = STAND.but(body=((4, -10, 0), (0, 0, 0)), head=((14, 9, 0), (0, 0, 0)), r=(7.5, 13.5, 1), l=(-7.5, 13.5, 1), right_leg=((-24, 0, 3), (0, 2.0, 1)), left_leg=((2, 0, -2), (0, 0, 0)))
clip("enter_mode_simple", .9, [(0, STAND), (.14, TAP, "o"), (.22, TAP.but(right_leg=((-24, 0, 3), (0, .6, 1)))), (.30, TAP, "o"), (.38, TAP.but(right_leg=((-24, 0, 3), (0, .6, 1)))), (.52, bounce(GUARD, 2.4), "o"), (.66, GUARD.but(root=((0, 0, 0), (0, -1.9, 0))), "i"), (.9, GUARD)])
# X: cabeca baixa, parado. O peso cai, a faixa da luta abre embaixo dele em 1.00 e ele ja esta na guarda.
BOWED = STAND.but(body=((12, 0, 0), (0, 0, 0)), head=((26, 0, 0), (0, 0, 0)))
clip("enter_mode_common", 2.3, [(0, STAND), (.35, BOWED, "s"), (.66, BOWED.but(head=((30, 0, 0), (0, 0, 0)))), (.86, COILED.but(root=((6, 0, 0), (0, -5.6, 2)), right_leg=((62, 0, 6), (0, 2.6, -2)), left_leg=((50, 0, -6), (0, 2.4, -1))), "s"), (.95, TIGHT.but(root=((8, 0, 0), (0, -6.2, 2)), right_leg=((66, 0, 6), (0, 2.8, -2)), left_leg=((54, 0, -6), (0, 2.6, -1)))),
                                (1.04, REACH.but(root=((0, 0, 0), (0, 5, 0))), "o"), (1.24, BALL.but(root=((0, 0, 0), (0, 7, 0))), "s"), (1.46, LANDED, "i"), (1.60, after(LANDED, .4)), (1.84, bounce(GUARD, 1.4), "o"), (2.0, GUARD.but(root=((0, 0, 0), (0, -1.4, 0)))), (2.3, GUARD)], over=turn(1.08, 1.44, -1))
clip("enter_mode_common2", 1.4, [(0, GUARD), (.16, CROUCH, "o"), (.24, CROUCH), (.34, REACH.but(root=((0, 0, 0), (0, 4, 0))), "o"), (.50, BALL.but(root=((0, 0, 0), (0, 5, 0))), "s"), (.70, LANDED, "i"), (.84, after(LANDED, .4)), (1.06, bounce(GUARD, 1.2), "o"), (1.4, GUARD)], over=turn(.36, .68, -1))
# V: as seis flores giram em volta. Ele sobe de olhos fechados, encolhe, tudo fica branco em 1.75 e so resta a sombra agachada. Em 2.60 abre em sete cores.
FLOAT = OPEN.but(root=((0, 0, 0), (0, 5, 0)), body=((-14, 0, 0), (0, 0, 0)), head=((-20, 0, 0), (0, 0, 0)), r=("t", 12, 15, 2), l=("t", -12, 15, 2), right_leg=((-4, 0, 3), (0, 0, 0)), left_leg=((-14, 0, -3), (0, 0, 0)))
# A sombra tem que se ler de frente: bracos soltos longe do corpo, pernas abertas, cabeca caida para um lado.
SHADE = STAND.but(root=((0, 0, 0), (0, -2.6, 0)), body=((22, 0, 5), (0, 0, 0)), head=((20, 0, 16), (0, 0, 0)), r=(12.5, 12, -3), l=(-12.5, 11, -3), right_leg=((-12, 0, 20), (0, 0, 0)), left_leg=((-12, 0, -20), (0, 0, 0)))
BURST = OPEN.but(root=((0, 0, 0), (0, 5.4, 0)), body=((-26, 0, 0), (0, 0, 0)), head=((-16, 0, 0), (0, 0, 0)), r=("t", 15, 29, -1), l=("t", -15, 29, -1), right_leg=((10, 0, 12), (0, .6, 0)), left_leg=((-16, 0, -12), (0, 0, 0)))
clip("enter_mode_full", 4.1, [(0, GUARD), (.35, HUG, "s"), (.70, OPEN, "b"), (1.25, FLOAT, "s"), (1.55, FLOAT.but(root=((0, 0, 0), (0, 6.2, 0)))), (1.75, SHADE, "i"), (2.45, SHADE.but(root=((0, 0, 0), (0, -3.6, 0)), body=((30, 0, -3), (0, 0, 0)), head=((26, 0, -10), (0, 0, 0)), r=(11, 11, -6), l=(-11, 12, -6))), (2.58, BURST, "o"),
                              (2.95, BURST.but(root=((0, 0, 0), (0, 6.2, 0)))), (3.15, LANDED, "i"), (3.34, after(LANDED, .4)), (3.60, bounce(GUARD, 1.6), "o"), (3.78, GUARD.but(root=((0, 0, 0), (0, -1.6, 0)))), (4.1, GUARD)])
# Guardar: relaxa, uma mao no quadril, e volta a andar normal.
EASE = STAND.but(body=((-6, 10, 0), (0, 0, 0)), head=((2, -8, 6), (0, 0, 0)), r=(7.6, 15, 1), l=(-8, 14, 2), **legs(6, -6, 3))
clip("exit_mode_simple", .9, [(0, GUARD), (.28, EASE, "s"), (.52, EASE.but(body=((-4, 9, 0), (0, 0, 0)))), (.9, STAND)])
clip("exit_mode", 1.4, [(0, GUARD), (.18, bounce(GUARD, 2.4), "o"), (.34, LANDED, "i"), (.48, after(LANDED, .3)), (.80, EASE, "s"), (1.05, EASE.but(body=((-4, 9, 0), (0, 0, 0)))), (1.4, STAND)])

# Segundos que o codigo usa. length = duracao, draw = o estalo da entrada, impact = o estouro do despertar.
TIMING = {
    "enter_mode_simple": dict(length=.9, draw=.50), "enter_mode_common": dict(length=2.3, draw=1.0), "enter_mode_common2": dict(length=1.4, draw=.55),
    "enter_mode_full": dict(length=4.1, impact=2.6), "exit_mode_simple": dict(length=.9), "exit_mode": dict(length=1.4),
}
for _nome in sorted(UPPER) + "hit3 leap leap_pad leap_pad2 dive dive_land skill1 skill1_next skill1_feint skill1_hit skill1_miss fall skill7 return skate skate_flip plunge".split():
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


# Maos vazias na tela: as duas baixas e abertas, balancando no ritmo do quique.
OFF = (-9.6, -10.4, 11.5)
FI = F((9.8, -9.6, 11.5), (-.30, .70, .6), OFF)
fp("idle", 1.6, [(0, FI), (.2, F((9.8, -9.0, 11.5), (-.30, .70, .6), (-9.6, -9.8, 11.5))), (.4, FI), (.6, F((9.8, -9.0, 11.5), (-.30, .70, .6), (-9.6, -9.8, 11.5))), (.8, F((9.8, -10.0, 11.5), (-.30, .70, .6), (-9.6, -10.9, 11.5))), (1.6, FI)], True)
fp("walk", .8333, [(0, FI), (.21, F((10.2, -10.4, 11.2), (-.30, .70, .6), (-9.2, -9.8, 12))), (.42, FI), (.62, F((9.4, -9.2, 12), (-.30, .70, .6), (-10, -11.2, 11.2))), (.8333, FI)], True)
FR = F((11.4, -11.6, 8), (-.40, .70, .5), (-11.4, -11.6, 8))
fp("run", .5833, [(0, FR), (.15, F((11.8, -12.4, 7), (-.40, .70, .5), (-11.0, -10.8, 9))), (.29, FR), (.44, F((11.0, -10.8, 9), (-.40, .70, .5), (-11.8, -12.4, 7))), (.5833, FR)], True)
FA = F((11.5, -6.6, 11), (-.20, .95, .45), (-11.5, -5.8, 11))
FA2 = F((11.5, -5.8, 11), (-.20, .97, .42), (-11.5, -5.0, 11))
fp("jump", .6, [(0, FI), (.2, FA, "o"), (.6, FA)])
fp("fall", .6, [(0, FA), (.6, FA2)])
fp("fall_loop", 1.6, [(0, FA2), (.8, F((11.9, -5.2, 11), (-.20, .98, .40), (-11.9, -5.8, 11))), (1.6, FA2)], True)
FB = F((3.6, -4.2, 12), (-.15, .98, .12), (-4.4, -5.2, 11), edge=(0, .2, -1))
fp("defend_start", .25, [(0, FI), (.25, FB, "o")])
fp("defend_loop", 3, [(0, FB), (1.5, F((3.6, -4.6, 12), (-.15, .98, .12), (-4.4, -5.6, 11), edge=(0, .2, -1))), (3, FB)], True)

# As mesmas pecas dos golpes, vistas pelos olhos. O pe entra na tela por FloweryAnimation.foot.
VO = F((12.6, -7.5, 8), (.4, .6, .2), (-12.2, -6.5, 9))
VT = F((13.2, -9.5, 7), (.5, .5, .2), (-9.5, -6.0, 12))
VG = F((3.4, -9.6, 13), (-.5, .5, .7), (-3.4, -9.6, 13))
VK = F((11, -12.5, 6), (.2, -.3, 1), (-11, -12.5, 6))
VF = F((12.5, -9.5, 7), (.3, .5, .2), (-12.5, -9.5, 7))
VU = F((8.5, -1.5, 13.5), (.05, 1, .1), (-8.5, -1.5, 13.5), edge=(0, 0, -1))
VW = F((13.5, -4.0, 12), (.8, .6, .2), (-13.5, -4.0, 12))
VC = F((2.0, -6.0, 15), (-.2, .9, .4), (-2.0, -6.0, 15))
VP = F((2.6, -4.4, 19), (-.05, .2, 1), (-11, -11, 8))
VH = F((12.5, -9, 5), (.1, .3, .6), (-4.5, -7, 14))
VDOWN = F((6, -11.5, 13), (.1, -.5, 1), (-6, -11.5, 13))


def slip(p, y=-.5):
    """Segura a pose escorregando um pouco."""
    return p.but(r=tuple(np.array(p["r"], float) + (0, y, .3)))


fp("hit1", .62, [(0, FI), (.08, VG, "o"), (.14, VO, "i"), (.28, slip(VO)), (.62, FI)])
fp("hit2", .70, [(0, FI), (.08, VT.but(r=VO["r"]), "o"), (.15, VT, "i"), (.32, slip(VT)), (.70, FI)])
fp("hit3", .95, [(0, FI), (.12, VK, "o"), (.24, VF, "i"), (.40, slip(VF, .5)), (.54, VDOWN, "i"), (.95, FI)])
for _n in ("skill1", "skill1_awake"):
    fp(_n, 1.1, [(0, FI), (.14, VK, "o"), (.52, slip(VK, -.6)), (.57, VF, "o"), (.85, slip(VF, .5)), (1.1, VF)])
fp("skill1_next", .95, [(0, VF), (.06, VG, "o"), (.24, VG), (.33, VK, "o"), (.38, VK), (.42, VF, "o"), (.95, slip(VF, .5))])
fp("skill1_feint", 1.15, [(0, VK), (.07, VP, "o"), (.15, slip(VP)), (.30, VK, "s"), (.57, VK), (.62, VF, "o"), (1.15, VF)])
fp("skill1_hit", 1.0, [(0, VF), (.06, VG, "o"), (.38, slip(VG, -1)), (.50, VDOWN, "i"), (.72, VDOWN), (1.0, FI)])
fp("skill1_miss", .8, [(0, VF), (.16, VG, "s"), (.32, VDOWN, "i"), (.50, VDOWN), (.8, FI)])
fp("fall", 1.5, [(0, VF), (.10, VW, "o"), (.44, VW), (.98, VW), (1.12, VG, "s"), (1.26, VDOWN, "o"), (1.5, FI)])
fp("skill2", .95, [(0, FI), (.17, VDOWN, "o"), (.22, slip(VDOWN)), (.31, VU, "o"), (.52, slip(VU)), (.95, FI)])
fp("skill2_awake", 1.05, [(0, FI), (.17, VW, "o"), (.24, VW), (.32, VC, "i"), (.58, slip(VC)), (1.05, FI)])
fp("skill3", 1.2, [(0, FI), (.20, VP, "o"), (.30, slip(VP, .3)), (.46, VH, "o"), (.84, slip(VH)), (1.2, FI)])
fp("skill3_awake", 1.2, [(0, FI), (.10, VDOWN, "o")] + [(.10 + .11 * i, F((6 + 4 * math.cos(i * 1.6), -10 + 2.4 * i, 14 - 2 * math.sin(i * 1.6)), (.0, 1, .2), OFF, edge=(0, 0, -1)), "l") for i in range(1, 5)] + [(.80, F((5, 1, 14), (.0, 1, .2), OFF, edge=(0, 0, -1))), (1.2, FI)])
fp("leap", 1.4, [(0, VDOWN), (.10, VU, "o"), (.28, VG), (.62, VG), (.82, FA, "o"), (1.4, FA)])
for _n in ("leap_pad", "leap_pad2"):
    fp(_n, 1.4, [(0, FA), (.06, VDOWN, "o"), (.11, VDOWN), (.19, VU, "o"), (.55, slip(VU)), (.85, FA, "s"), (1.4, FA)])
fp("dive", .6, [(0, FA), (.14, VF, "s"), (.6, VF)])
fp("dive_land", .7, [(0, VDOWN), (.25, VDOWN), (.7, FI)])
fp("skill5", 1.1, [(0, FI), (.16, VG, "o"), (.30, VU, "b"), (.50, slip(VU)), (.62, VP, "o"), (.80, slip(VP)), (1.1, FI)])
fp("skill6", 1.1, [(0, FI), (.18, VC, "o"), (.26, VC), (.38, VW, "b"), (.62, slip(VW)), (.74, VP, "o"), (.88, slip(VP)), (1.1, FI)])
fp("skill7", 1.2, [(0, FI), (.20, VU, "o"), (.42, VK, "s"), (.90, slip(VK, -.6)), (1.0, VF, "o"), (1.2, VF)])
fp("plunge", 2.6, [(0, FI), (.20, VG, "o"), (.34, slip(VG, -1)), (.66, VU.but(r=(3, 2, 13), l=(-3, 2, 13)), "o"), (.94, VU.but(r=(3, 3, 12), l=(-3, 3, 12))), (1.20, VDOWN.but(r=(3, -9, 17), l=(-3, -9, 17)), "i"), (1.50, VDOWN.but(r=(3, -9.6, 17), l=(-3, -9.6, 17))), (1.62, VW, "o"), (1.86, VW), (2.6, FI)])
fp("conduct1", .62, [(0, FI), (.09, VH.but(r=(-5, -4, 14)), "o"), (.20, VW, "i"), (.36, slip(VW)), (.62, FI)])
fp("conduct2", .62, [(0, FI), (.09, VDOWN, "o"), (.22, VU, "i"), (.38, slip(VU)), (.62, FI)])
fp("conduct3", .62, [(0, FI), (.12, VU, "o"), (.23, VDOWN, "i"), (.38, slip(VDOWN)), (.62, FI)])
fp("return", 1.2, [(0, VDOWN), (.42, VDOWN), (.66, VW, "b"), (.86, slip(VW)), (1.2, FI)])
AWAY = F((10, -17, 9), (-.2, .6, .6), (-10, -17, 9))
fp("enter_mode_simple", .9, [(0, AWAY), (.38, AWAY), (.52, FA, "o"), (.9, FI)])
fp("exit_mode_simple", .9, [(0, FI), (.52, AWAY, "s"), (.9, AWAY)])
fp("exit_mode", 1.4, [(0, FI), (.18, FA, "o"), (.34, VDOWN, "i"), (.80, AWAY, "s"), (1.4, AWAY)])
