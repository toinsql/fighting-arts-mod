# Poses do estilo Diable. Quem le: tools/estilos/animar.py. Depois de mudar qualquer coisa aqui, rode:
#     python tools/estilos/animar.py diable
#     python tools/estilos/ver_poses.py diable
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
#   O golpe acontece no segundo = tick / 20 dos numeros de Diable.java. Se mudar um, mude o outro.
# ---------------------------------------------------------------- escolhas do estilo
BAINHA = False
DUAS_MAOS = False
COSTAS = False
SEGUNDA_MAO[0] = 7.0
pendurar((-5.2, 13.2, -2.6), (.10, -.45, .89))
# Nenhum clipe perde as pernas: aqui quem luta sao elas. Andando, DiableAnimation mistura a perna que chuta com o ciclo da outra.
UPPER = set()


def legs(front, back, spread=3, turn=0):
    return dict(right_leg=((front, turn, spread), (0, 0, 0)), left_leg=((back, turn, -spread), (0, 0, 0)))


# ---------------------------------------------------------------- poses paradas
# A assinatura dele: as duas maos no bolso, ombros soltos, o peso numa perna so. O cozinheiro nunca luta com as maos.
PR, PL = ("t", 6.4, 12.9, -2.5), ("t", -6.4, 12.9, -2.5)      # mao no bolso direito, mao no bolso esquerdo
BACK_R, BACK_L = ("t", 11.5, 15.5, 8), ("t", -11.5, 15.5, 8)  # braco jogado para tras, equilibrando um chute
OUT_R, OUT_L = ("t", 14, 21, 3), ("t", -14, 21, 3)            # bracos abertos
GUARD = P(root=((0, 0, 0), (0, -.5, 0)), body=((-3, -26, 2), (0, 0, 0)), head=((4, 24, 4), (0, 0, 0)), r=PR, l=PL, sword=(.1, -.2, -1),
          right_leg=((-15, -16, 5), (0, .3, 0)), left_leg=((14, -10, -4), (0, 0, 0)))
LOW = GUARD.but(root=((0, 0, 0), (0, -2.6, 1)), body=((16, -28, 0), (0, 0, 0)), head=((-13, 25, 3), (0, 0, 0)),
                right_leg=((-44, -12, 5), (0, 0, 2)), left_leg=((42, -12, -5), (0, 0, -2)))
STAND = P(root=((0, 0, 0), (0, 0, 0)), body=((0, 0, 0), (0, 0, 0)), head=((0, 0, 0), (0, 0, 0)), r=(6.4, 12.7, -.8), l=(-6.4, 12.7, -.8), sword=(-.1, -.6, -1), **legs(0, 0, 1.5))
# Desperto: a perna que pega fogo fica no alto, dobrada, e a outra segura o corpo. E a pose do caderno.
EMBER = GUARD.but(root=((0, 0, 0), (0, 0, 0)), body=((-9, -30, 4), (0, 0, .6)), head=((9, 28, 4), (0, 0, 0)), r=("t", 7.2, 13.6, -1.2),
                  right_leg=((58, -18, 8), (0, 2.8, -1.4)), left_leg=((-5, -12, -3), (0, 0, .4)))


def down(h, d, back=.2):
    """A mesma mao um pouco mais baixa, com ou sem o "t" na frente."""
    t = h[0] == "t"
    v = np.array(h[1:] if t else h, float) + (0, -d, back)
    return (("t",) if t else ()) + tuple(float(x) for x in v)


def breathe(p, d=.35):
    q = p.but(root=(p["root"][0], tuple(np.array(p["root"][1]) + (0, -d, 0))))
    q["body"] = (tuple(np.array(p["body"][0], float) + (1.6, 1.2, 0)), p["body"][1])
    return q


def other(p):
    """A mesma pose com a outra perna na frente. O jogo usa a que combina com o ultimo passo."""
    (a, x), (b, y) = p["right_leg"], p["left_leg"]
    return p.but(right_leg=((b[0], a[1], a[2]), y), left_leg=((a[0], b[1], b[2]), x))


def shift(p, root=(0, 0, 0), up=(0, 0, 0), body=(0, 0, 0), head=(0, 0, 0)):
    """A pose com o corpo inteiro, o tronco e a cabeca um pouco adiante."""
    add = lambda part, r, t=(0, 0, 0): (tuple(float(v) for v in np.array(p[part][0], float) + r), tuple(float(v) for v in np.array(p[part][1], float) + t))
    return p.but(root=add("root", root, up), body=add("body", body), head=add("head", head))


def after(p, d=.8, turn=3):
    """A mesma pose um pouco mais adiante. Segura o fim de um golpe: nada fica congelado."""
    (x, y, z), at = p["body"]
    return p.but(body=((x + 2, y + (turn if y > 0 else -turn), z), at), r=down(p["r"], d, .5), l=down(p["l"], d * .7, .3))


# Parado ele respira, o peso troca de perna, e a ponta do sapato bate duas vezes no chao, impaciente.
def wait(p):
    lift = p.but(right_leg=((p["right_leg"][0][0] + 9, *p["right_leg"][0][1:]), (0, 1.0, -.4)))
    return [(0, p), (1.1, breathe(p, .5)), (2.0, p), (2.12, lift, "o"), (2.22, p, "i"), (2.34, lift, "o"), (2.44, p, "i"), (3.2, breathe(p, .4)), (4.0, p)]


clip("idle", 4.0, wait(GUARD), loop=True)
clip("idle2", 4.0, [(t, other(breathe(GUARD, .5) if t in (1.1, 3.2) else GUARD), *k) for t, _, *k in wait(GUARD)], loop=True)
clip("idle_crouch", 3.2, [(0, LOW), (1.6, breathe(LOW, .25)), (3.2, LOW)], loop=True)
clip("idle_crouch2", 3.2, [(0, other(LOW)), (1.6, other(breathe(LOW, .25))), (3.2, other(LOW))], loop=True)
# Desperto: a perna em brasa balanca devagar, e o pe de apoio sobe na ponta junto.
EMBER2 = shift(EMBER.but(right_leg=((66, -18, 10), (0, 3.4, -1.8))), up=(0, .5, 0), body=(-2, 2, 0))
EMBER3 = shift(EMBER.but(right_leg=((49, -18, 7), (0, 2.2, -1))), up=(0, -.3, 0), body=(2, -1, 0))
clip("idle_awake", 2.4, [(0, EMBER), (.7, EMBER2), (1.5, EMBER3), (2.4, EMBER)], loop=True)

# ---------------------------------------------------------------- andar, correr, pular: as pernas sao as do mod, aqui vao os bracos
POCKETS = dict(r=PR, sword=(.1, -.2, -1), l=PL, junto=0)
moving("walk", POCKETS, sway=(.4, 1.0, 1.4), lean=(-3, -6, 0), keep=.7)
moving("walk_left", POCKETS, sway=(0, .4, .6), lean=(0, -14, 0), keep=.7)
moving("walk_right", POCKETS, sway=(0, .4, .6), lean=(0, 4, 0), keep=.7)
moving("walk_back", POCKETS, sway=(0, .5, .7), lean=(-5, -10, 0), keep=.7)
moving("walk_crouch", POCKETS, sway=(0, .2, .4), lean=(8, -12, 0))
# Corre inclinado, com os bracos largados para tras.
moving("run", dict(r=("t", 8.5, 14.6, 9.5), sword=((.1, -.12, 1), (0, 1, .1)), l=("t", -8.5, 14.6, 9.5)), sway=(.3, .9, 1.4), lean=(24, 0, 0))
AIR = dict(r=("t", 12, 17.5, 4), sword=(.25, .5, -1), l=("t", -12, 18.5, 3))
moving("jump", AIR)
moving("fall", AIR)
moving("fall_loop", dict(AIR, l=("t", -13, 24, 2), r=("t", 13, 23, 2)), sway=(.4, .5, .4))
LAND = dict(r=("t", 9.5, 13.5, 4), sword=(-.1, .1, -1), l=("t", -9.5, 13.5, 4))
moving("fall_ground", LAND)
moving("fall_ground_walk_transition", LAND)

# Defesa: a canela sobe na frente do corpo. As maos continuam no bolso.
BLOCK = GUARD.but(root=((0, 0, 0), (0, -.4, .8)), body=((-10, 16, -3), (0, 0, 1)), head=((12, -14, 2), (0, 0, 0)), right_leg=((84, 14, -6), (0, 5.4, -2.4)), left_leg=((-8, -14, -4), (0, 0, .6)))
clip("defend_start", .25, [(0, GUARD), (.25, BLOCK, "o")])
clip("defend_loop", 3, [(0, BLOCK), (1.5, shift(BLOCK, up=(0, -.3, 0), body=(1.5, 1, 0))), (3, BLOCK)], loop=True)

spin = lambda a, b, full, axis=1, way="s": (lambda t, s: s.__setitem__("root", (s["root"][0] + np.array([full * ease(max(0, min(1, (t - a) / (b - a))), way) if i == axis else 0 for i in range(3)]), s["root"][1])))
both = lambda *f: (lambda t, s: [g(t, s) for g in f])


# Chute de lado: o quadril vira todo, a perna sai reta do corpo e o tronco cai para o lado contrario, com as maos no bolso.
def side(yaw=82, high=90, lean=26, leg="right", up=0, near=0, r=PR, l=PL, sink=0):
    s = 1 if leg == "right" else -1
    hip = math.radians(lean)
    kick = ((0, 0, s * high), (-s * 2.0 * (1 - math.cos(hip)) - s * (1.0 if lean > 40 else 0), 2.0 + 1.2 * math.sin(hip), 0))
    post = ((0, 0, -s * 9), (0, 0, 0))
    k = dict(right_leg=kick, left_leg=post) if s > 0 else dict(left_leg=kick, right_leg=post)
    # Com o corpo virado, z do tronco (terceiro numero) e para longe do alvo.
    return P(root=((0, yaw, 0), (0, up, -near)), body=((4, 0, s * lean), (0, -sink, 0)), head=((0, -s * 62, -s * lean * .6), (0, 0, 0)), r=r, l=l, sword=(.1, -.2, -1), **k)


# ---------------------------------------------------------------- o clique. Acertam em 0.15, 0.15 e 0.25 (BLOW_AT 3, 3, 5)
# 1: o joelho direito sobe dobrado e a perna estala reta na altura da barriga.
CHAMBER = GUARD.but(root=((0, 34, 0), (0, .2, .6)), body=((8, 10, -5), (0, 0, 0)), head=((-4, -40, 0), (0, 0, 0)), right_leg=((74, 10, 16), (0, 3.4, -1)), left_leg=((-6, -30, -4), (0, 0, 0)))
KICK1 = side(84, 91, 24)
clip("hit1", .60, [(0, GUARD), (.08, CHAMBER, "o"), (.1333, KICK1, "i"), (.27, shift(KICK1, root=(0, 4, 0), body=(0, 0, 2))), (.38, CHAMBER, "s"), (.60, GUARD, "b")])
# 2: o pe nem volta ao chao. Recolhe e sobe na altura do queixo.
CHAMBER2 = CHAMBER.but(root=((0, 46, 0), (0, -.6, .4)), body=((12, 6, 8), (0, 0, 0)), right_leg=((86, 6, 24), (0, 3.6, -1)))
KICK2 = side(92, 124, 42, up=.5)
clip("hit2", .70, [(0, CHAMBER), (.08, CHAMBER2, "o"), (.1333, KICK2, "i"), (.31, shift(KICK2, root=(0, 5, 0), body=(0, 0, 3))), (.46, CHAMBER, "s"), (.70, GUARD, "b")])
# 3: o giro. Aproveita o embalo, mostra as costas e a esquerda vem de calcanhar.
WIND = GUARD.but(root=((0, 30, 0), (0, -2.6, 0)), body=((16, 34, 0), (0, 0, 0)), head=((-12, -44, 0), (0, 0, 0)), r=("t", 9, 15, -7), l=("t", -8, 14, 6), right_leg=((30, 0, 6), (0, 1.4, -1)), left_leg=((-34, 0, -6), (0, .6, 1)))
TURNED = GUARD.but(root=((0, 176, 0), (0, .6, 0)), body=((14, 26, 0), (0, 0, 0)), head=((-6, 60, 0), (0, 0, 0)), r=PR, l=BACK_L, right_leg=((-4, 0, 3), (0, 0, 0)), left_leg=((54, 0, -14), (0, 3, -1)))
KICK3 = side(282, 98, 34, "left", up=1.2, near=1.4, r=OUT_R, l=BACK_L)
HOOKED = side(330, 76, 20, "left", up=.4, r=OUT_R, l=BACK_L)
SET = shift(GUARD, root=(0, 360, 0), up=(0, -1.8, 0), body=(6, 0, 0), head=(-4, 0, 0))
clip("hit3", 1.0, [(0, GUARD), (.09, WIND, "o"), (.1667, TURNED, "l"), (.2333, KICK3, "i"), (.36, shift(KICK3, root=(0, 9, 0))), (.48, HOOKED, "s"), (.66, SET, "i"), (1.0, shift(GUARD, root=(0, 360, 0)), "b")])
# Andando, o quadril nao pode virar: a mesma perna sai para a frente.
RUN1 = GUARD.but(root=((0, 0, 0), (0, 0, 0)), body=((-18, 26, 6), (0, 0, 1)), head=((12, -22, 0), (0, 0, 0)), right_leg=((96, 0, 3), (0, 1.4, -3)))
RUN2 = GUARD.but(root=((0, 0, 0), (0, 0, 0)), body=((-30, 30, 12), (0, 0, 1.4)), head=((22, -25, -4), (0, 0, 0)), right_leg=((126, 0, 8), (0, 1.8, -2.6)))
FOLD = GUARD.but(body=((8, 8, 0), (0, 0, 0)), head=((-6, -6, 0), (0, 0, 0)), right_leg=((66, 0, 8), (0, 3.2, -1)))
clip("hit1_run", .60, [(0, GUARD), (.08, FOLD, "o"), (.1333, RUN1, "i"), (.27, after(RUN1, 0)), (.38, FOLD), (.60, GUARD, "b")])
clip("hit2_run", .70, [(0, FOLD), (.08, FOLD.but(body=((16, 4, 0), (0, 0, 0)))), (.1333, RUN2, "i"), (.31, after(RUN2, 0)), (.46, FOLD), (.70, GUARD, "b")])

# ---------------------------------------------------------------- 1: Collier, Cotelette, Mouton Shot
# Acertam em 0.25, 0.45 e 0.85 (MOUTON_AT). Direita no pescoco, esquerda nas costelas, costas, e o coice que manda embora.
LUNGE = GUARD.but(root=((18, 10, 0), (0, -2.4, -2)), body=((22, 10, 0), (0, 0, 0)), head=((-32, -12, 0), (0, 0, 0)), r=BACK_R, l=BACK_L, right_leg=((-46, 0, 4), (0, 0, 2)), left_leg=((52, 0, -4), (0, 1.4, -2)))
COLLIER = side(96, 128, 44, up=1.6, near=1)
SWITCH = GUARD.but(root=((0, 4, 0), (0, 1.0, 0)), body=((16, -6, 0), (0, 0, 0)), head=((-8, 0, 0), (0, 0, 0)), r=OUT_R, l=OUT_L, right_leg=((38, 0, 10), (0, 2, -1)), left_leg=((52, 0, -12), (0, 3, -1)))
COTELETTE = side(-84, 84, 28, "left", near=.8, r=OUT_R)
SCREW = GUARD.but(root=((0, -182, 0), (0, -3.8, 0)), body=((30, -24, 0), (0, 0, 0)), head=((-10, -56, 0), (0, 0, 0)), r=("t", 5, 14, -8), l=("t", -5, 14, -8), stretch=4, right_leg=((78, 0, 8), (0, 3.6, -1)), left_leg=((20, 0, -6), (0, .8, 1)))
MOUTON = side(-268, 92, 52, up=1.8, near=3.4, r=("t", 13.5, 25, 2), l=("t", -12, 14, 5))
MOUTON2 = shift(MOUTON, root=(0, -7, 0), up=(0, 0, -.6), body=(0, 0, 3))
DONE = shift(GUARD, root=(0, -360, 0), up=(0, -1.6, 0), body=(8, 0, 0), head=(-6, 0, 0))
HOME = shift(GUARD, root=(0, -360, 0))
clip("skill1", 1.5, [(0, GUARD), (.10, LUNGE, "o"), (.18, CHAMBER2), (.2333, COLLIER, "i"), (.31, shift(COLLIER, root=(0, 5, 0))), (.37, SWITCH, "s"), (.4333, COTELETTE, "i"), (.52, shift(COTELETTE, root=(0, -5, 0))),
                     (.68, SCREW, "s"), (.77, shift(SCREW, root=(0, -14, 0), up=(0, -.8, 0))), (.8333, MOUTON, "i"), (1.06, MOUTON2), (1.24, DONE, "s"), (1.5, HOME, "b")])
# Desperto, Flambage Shot: os mesmos dois chutes mais rapidos (0.20 e 0.40), um salto de costas, e a perna em brasa desce em diagonal (0.85).
OVER = P(root=((0, -190, 0), (0, 10, 0)), body=((20, -20, 0), (0, 0, 0)), head=((0, -50, 0), (0, 0, 0)), r=("t", 9, 22, -6), l=("t", -9, 22, -6), sword=(.1, .2, -1), right_leg=((70, 0, 26), (0, 3, -1)), left_leg=((56, 0, -6), (0, 3, -1)))
FLAMBE = P(root=((0, -270, -38), (0, 9, -3)), body=((6, 0, 36), (0, 0, 0)), head=((0, -56, -30), (0, 0, 0)), r=("t", 13.5, 30, 2), l=("t", -13, 18, 3), sword=(.1, .2, -1), right_leg=((0, 0, 104), (.2, 2, 0)), left_leg=((26, 0, -14), (0, 3, 0)))
FLAMBE2 = P(root=((0, -296, 8), (0, 7, -3)), body=((10, 0, 30), (0, 0, 0)), head=((0, -40, -20), (0, 0, 0)), r=("t", 13.5, 28, 4), l=("t", -13, 17, 5), sword=(.1, .2, -1), right_leg=((10, 0, 70), (2.4, 1, 0)), left_leg=((40, 0, -10), (0, 3, 0)))
clip("skill1_awake", 1.6, [(0, EMBER), (.08, LUNGE, "o"), (.14, CHAMBER2), (.20, COLLIER, "i"), (.27, shift(COLLIER, root=(0, 5, 0))), (.33, SWITCH, "s"), (.40, COTELETTE, "i"), (.47, shift(COTELETTE, root=(0, -5, 0))),
                           (.56, SCREW, "s"), (.70, OVER, "o"), (.77, shift(OVER, root=(0, -16, 14), up=(0, .8, 0))), (.8333, FLAMBE, "i"), (.93, FLAMBE2, "o"), (1.12, DONE, "i"), (1.30, after(DONE, 0)), (1.6, shift(EMBER, root=(0, -360, 0)), "b")])

# ---------------------------------------------------------------- 2: Concasse
# Sobe no tick 3, cai em mortais cada vez mais rapidos e desce o calcanhar como um machado. Quem manda no fim e o chao (skill2_land).
SQUAT = P(root=((6, 0, 0), (0, -5.4, 1)), body=((34, 0, 0), (0, 0, 0)), head=((-30, 0, 0), (0, 0, 0)), r=BACK_R, l=BACK_L, sword=(.1, -.2, 1), right_leg=((62, 0, 7), (0, 2.6, -2)), left_leg=((54, 0, -7), (0, 2.4, -1)))
SPRING = P(root=((0, 0, 0), (0, 2, 0)), body=((-12, 0, 0), (0, 0, 0)), head=((-8, 0, 0), (0, 0, 0)), r=("t", 6, 34, -2), l=("t", -6, 34, -2), sword=(.1, 1, -.2), stretch=5, right_leg=((-14, 0, 2), (0, 0, 0)), left_leg=((-22, 0, -2), (0, 0, 0)))
BALL = P(root=((0, 0, 0), (0, 2, 0)), body=((42, 0, 0), (0, 0, 0)), head=((20, 0, 0), (0, 0, 0)), r=("t", 6.5, 12, -8), l=("t", -6.5, 12, -8), sword=(.1, .2, -1), right_leg=((96, 0, 3), (0, 3, -2)), left_leg=((88, 0, -3), (0, 3, -2)))
# O machado: o calcanhar direito acima da cabeca, o corpo aberto.
AXE = P(root=((-14, 0, 0), (0, 2, 0)), body=((-26, 14, 0), (0, 0, 0)), head=((32, -12, 0), (0, 0, 0)), r=("t", 13, 20, 6), l=("t", -13, 22, 5), sword=(.1, .2, -1), right_leg=((164, 0, 4), (0, 2, -1)), left_leg=((-26, 0, -4), (0, .6, 1)))
AXE2 = shift(AXE, root=(-6, 0, 0), body=(-4, 0, 0))
clip("skill2", 1.4, [(0, GUARD), (.12, SQUAT, "o"), (.19, SPRING, "o"), (.27, BALL, "s"), (.56, BALL), (.66, AXE, "o"), (1.4, AXE2)], over=spin(.20, .62, -1080, 0, "i"))
clip("skill2_awake", 1.6, [(0, EMBER), (.12, SQUAT, "o"), (.19, SPRING, "o"), (.28, BALL, "s"), (.72, BALL), (.82, AXE, "o"), (1.6, AXE2)], over=spin(.20, .78, -1800, 0, "i"))
# O calcanhar entra no chao: o corpo inteiro dobra em cima dele, e so depois levanta.
STOMP = P(root=((8, 0, 0), (0, -4.6, 2)), body=((48, -12, 0), (0, 0, -1)), head=((-40, 10, 0), (0, 0, 0)), r=("t", 12.5, 27, 6), l=("t", -12.5, 27, 6), sword=(.1, .2, 1), stretch=4, right_leg=((66, 0, 2), (0, 0, -3)), left_leg=((-58, 0, -8), (0, 1.8, 3)))
clip("skill2_land", 1.0, [(0, AXE), (.05, STOMP, "o"), (.14, shift(STOMP, up=(0, -.9, 0), body=(6, 0, 0))), (.34, shift(STOMP, up=(0, -.5, 0), body=(2, 0, 0))), (.62, GUARD.but(root=((0, 0, 0), (0, -2, 0)), body=((14, -20, 0), (0, 0, 0)), head=((-8, 18, 0), (0, 0, 0)))), (1.0, GUARD, "b")])

# ---------------------------------------------------------------- 3: Extra Hachis
# Um chute a cada dois ticks a partir de 0.25 (HACHIS_AT), cada um num lugar. As outras pernas sao sombras, em DiableModel. O ultimo sai em 1.15.
def jab(i, n):
    """i-esimo chute: alto, baixo, de lado, sem repetir o anterior."""
    high = (88, 122, 70, 104, 132, 78, 112, 92, 126, 74)[i % 10]
    way = (-10, 14, 20, -20, 4, -16, 18, 0, -12, 12)[i % 10]
    return GUARD.but(root=((0, 8, 0), (0, -.4, .6)), body=((-20 - (high - 90) * .22, 14 + way * .5, way * .35), (0, 0, 1.2)), head=((18, -20 - way * .3, 0), (0, 0, 0)), right_leg=((high, way * .5, way), (0, 1.4, -3.2)), left_leg=((-7, -18, -4), (0, 0, .6)))


PULLED = GUARD.but(root=((0, 8, 0), (0, -.4, .4)), body=((-8, 10, 0), (0, 0, .6)), head=((8, -16, 0), (0, 0, 0)), right_leg=((82, 0, 10), (0, 4.2, .6)), left_leg=((-7, -18, -4), (0, 0, .6)))


def hachis(n, first, step, end, length, rest):
    keys = [(0, rest), (.16, PULLED.but(body=((10, 6, 0), (0, 0, 0))), "o")]
    for i in range(n):
        at = first + i * step
        keys += [(at - .0167, jab(i, n), "o"), (at + step * .5, PULLED, "l")]
    gather = PULLED.but(root=((0, 20, 0), (0, -1.6, 2)), body=((20, -16, 0), (0, 0, 1)), head=((-10, 4, 0), (0, 0, 0)), right_leg=((66, 0, 16), (0, 4, 1)))
    last = side(88, 96, 46, near=2.6, r=OUT_R, l=OUT_L)
    return keys + [(end - .10, gather, "s"), (end - .0167, last, "i"), (end + .18, shift(last, root=(0, 5, 0), body=(0, 0, 3))), (end + .32, CHAMBER, "s"), (length, rest, "b")]


clip("skill3", 1.7, hachis(8, .25, .10, 1.15, 1.7, GUARD))
clip("skill3_awake", 1.9, hachis(10, .25, .10, 1.35, 1.9, EMBER))

# ---------------------------------------------------------------- 4: o impulso e o Sky Walk
# Sai do chao com um joelho alto. Cada aperto no ar: o joelho recolhe ate o peito e o pe estala para baixo no proprio ar.
KNEE_UP = P(root=((6, 0, 0), (0, 0, 0)), body=((6, 10, 0), (0, 0, 0)), head=((-6, -8, 0), (0, 0, 0)), r=PR, l=BACK_L, sword=(.1, -.2, -1), right_leg=((84, 0, 6), (0, 3.2, -2)), left_leg=((-26, 0, -4), (0, 0, 0)))
GLIDE = P(root=((10, 0, 0), (0, 0, 0)), body=((4, -12, 0), (0, 0, 0)), head=((-10, 10, 0), (0, 0, 0)), r=PR, l=PL, sword=(.1, -.2, -1), right_leg=((38, 0, 5), (0, 2, -1)), left_leg=((-22, 0, -5), (0, .4, 0)))
clip("leap", 1.4, [(0, SQUAT), (.10, SPRING.but(r=BACK_R, l=BACK_L), "o"), (.26, KNEE_UP, "s"), (.70, shift(KNEE_UP, body=(3, 0, 0))), (1.4, GLIDE)])


def airstep(right):
    """O passo no ar: recolhe (antecipacao), pisa reto para baixo, o corpo estica com o tranco e volta a planar."""
    tuck = P(root=((12, 0, 0), (0, -2.6, 0)), body=((30, 8 if right else -8, 0), (0, 0, 0)), head=((-26, 0, 0), (0, 0, 0)), r=PR, l=PL, sword=(.1, -.2, -1), right_leg=((98, 0, 5), (0, 4.4, -2)), left_leg=((-34, 0, -5), (0, .6, 1)))
    stamp = P(root=((4, 0, 0), (0, 3.0, 0)), body=((-8, -10 if right else 10, 0), (0, -2, 0)), head=((-12, 6 if right else -6, 0), (0, 0, 0)), r=BACK_R, l=BACK_L, sword=(.1, -.2, -1), right_leg=((-4, 0, 2), (0, 0, 0)), left_leg=((74, 0, -6), (0, 3.4, -2)))
    fly = GLIDE.but(root=((16, 0, 0), (0, 1, 0)), body=((10, 0, 0), (0, 0, 0)), left_leg=((60, 0, -6), (0, 2.8, -1.4)), right_leg=((-18, 0, 4), (0, 0, 0)))
    keys = [(0, tuck), (.05, shift(tuck, up=(0, -.5, 0))), (.10, stamp, "o"), (.24, shift(stamp, up=(0, .8, 0))), (.46, fly, "s"), (1.2, GLIDE)]
    if right:
        return keys

    def flip(p):
        (a, x), (b, y) = p["right_leg"], p["left_leg"]
        return p.but(right_leg=((b[0], b[1], -b[2]), y), left_leg=((a[0], a[1], -a[2]), x))
    return [(t, flip(p), *k) for t, p, *k in keys]


clip("sky1", 1.2, airstep(True))
clip("sky2", 1.2, airstep(False))
# O clique no ar: o corpo deita e o pe direito vai na frente, em brasa.
FLY = P(root=((38, 0, 0), (0, 2, 0)), body=((-30, 16, 0), (0, 0, 0)), head=((20, -14, 0), (0, 0, 0)), r=BACK_R, l=BACK_L, sword=(.1, -.2, 1), stretch=4, right_leg=((30, 0, 1), (0, -.4, -2.4)), left_leg=((66, 0, -6), (0, 3.8, -1)))
clip("dive", .8, [(0, GLIDE), (.07, BALL.but(root=((-10, 0, 0), (0, 2, 0))), "o"), (.15, FLY, "o"), (.8, shift(FLY, root=(3, 0, 0)))])
SLIDE = P(root=((0, -50, 0), (0, -5.0, 1)), body=((34, 20, 0), (0, 0, 0)), head=((-28, 28, 0), (0, 0, 0)), r=("t", 13, 25, 6), l=(-7.5, 3.4, -6), sword=(.4, .6, .8), stretch=6, right_leg=((8, 0, 56), (0, 0, 0)), left_leg=((62, 0, -14), (0, 3, -1)))
clip("dive_land", .8, [(0, SLIDE), (.28, shift(SLIDE, up=(0, -.3, -1.6))), (.8, GUARD, "s")])

# ---------------------------------------------------------------- 5: Party Table Kick Course
# Planta as duas maos, vira de cabeca para baixo e as pernas abertas viram helice. Fecha as duas juntas para cima em 2.15 (PARTY_END).
PLANT = P(root=((-38, 0, 0), (0, -3, -2)), body=((58, 0, 0), (0, 0, 0)), head=((-30, 0, 0), (0, 0, 0)), r=("t", 6.5, 34, -7), l=("t", -6.5, 34, -7), sword=(.1, .5, -1), stretch=6, right_leg=((-30, 0, 6), (0, 0, 1)), left_leg=((26, 0, -6), (0, 1, 0)))
HELIX = P(root=((-180, 0, 0), (0, 10.5, 0)), body=((0, 0, 0), (0, 0, 0)), head=((-24, 0, 0), (0, 0, 0)), r=("t", 7.5, 33.8, 0), l=("t", -7.5, 33.8, 0), sword=(0, 1, 0), stretch=6, right_leg=((0, 0, 84), (.6, .4, 0)), left_leg=((0, 0, -84), (-.6, .4, 0)))
HELIX2 = HELIX.but(right_leg=((16, 0, 74), (.6, .4, 0)), left_leg=((-16, 0, -74), (-.6, .4, 0)), root=((-180, 0, 4), (0, 10.9, 0)))
SHUT = HELIX.but(root=((-180, 0, 0), (0, 8.4, 0)), right_leg=((62, 0, 6), (0, 3.6, -2)), left_leg=((62, 0, -6), (0, 3.6, -2)), body=((16, 0, 0), (0, 0, 0)))
BOUQUET = HELIX.but(root=((-180, 0, 0), (0, 16, 0)), right_leg=((-5, 0, 2), (0, 0, 0)), left_leg=((-5, 0, -2), (0, 0, 0)), r=("t", 6, 34.4, 0), l=("t", -6, 34.4, 0))
clip("skill5", 2.9, [(0, EMBER), (.16, PLANT, "s"), (.32, HELIX, "o"), (.75, HELIX2), (1.2, HELIX), (1.6, HELIX2), (1.94, HELIX), (2.05, SHUT, "s"), (2.1333, BOUQUET, "i"), (2.34, shift(BOUQUET, up=(0, .8, 0))),
                     (2.50, BALL.but(root=((-300, 0, 0), (0, 6, 0))), "s"), (2.62, SQUAT.but(root=((-354, 0, 0), (0, -5, 1))), "i"), (2.9, shift(GUARD, root=(-360, 0, 0)), "s")], over=spin(.30, 2.05, 2520, 1, "s"))

# ---------------------------------------------------------------- 6: Pedalada e Grill Shot
# Decola em 0.25 com o corpo deitado para tras, pedala seis chutes no peito do alvo (0.35 a 0.85), gira de costas e da o coice em 1.20.
def pedal(a):
    """a = angulo do pedal. As pernas fazem um circulo, uma em frente da outra, como numa bicicleta."""
    leg = lambda w: (58 + 40 * math.cos(w), 1.2 + 2.6 * max(0, math.sin(w)), -2.6 * max(0, math.cos(w)))
    (r, ry, rz), (l, ly, lz) = leg(a), leg(a + math.pi)
    return P(root=((26, 0, 3 * math.sin(a)), (0, 2.6 + .5 * math.cos(2 * a), 0)), body=((-22, 9 * math.cos(a), 0), (0, 0, 0)), head=((10, -7 * math.cos(a), 0), (0, 0, 0)), r=("t", 13, 17 + 2 * math.sin(a), 6), l=("t", -13, 17 - 2 * math.sin(a), 6), sword=(.1, .2, 1),
             right_leg=((r, 0, 3), (0, ry, rz)), left_leg=((l, 0, -3), (0, ly, lz)))


AWAYS = P(root=((0, 150, 0), (0, 3, 0)), body=((34, 20, 0), (0, 0, 0)), head=((-12, 46, 0), (0, 0, 0)), r=("t", 7, 14, -7), l=("t", -7, 14, -7), sword=(.1, .2, -1), right_leg=((88, 0, 6), (0, 4, -2)), left_leg=((46, 0, -6), (0, 2, 0)))
# O coice: de costas para o alvo, tronco quase deitado, a sola em brasa entra reta.
GRILL = P(root=((0, 184, 0), (0, 2.6, -2)), body=((72, 0, 0), (0, 0, 0)), head=((-30, 30, 0), (0, 0, 0)), r=("t", 12, 26, 2), l=("t", -12, 26, 2), sword=(.1, .2, -1), stretch=4, right_leg=((-94, 0, 2), (0, 1.0, 1.6)), left_leg=((20, 0, -4), (0, 1.4, 0)))
clip("skill6", 2.0, [(0, EMBER), (.14, SQUAT, "o"), (.22, SQUAT), (.30, pedal(-.6), "o")] + [(.35 + .05 * i, pedal(math.pi * .5 * i), "l") for i in range(1, 12)] + [(1.04, AWAYS, "s"), (1.10, shift(AWAYS, body=(8, 0, 0))), (1.1667, GRILL, "i"),
                     (1.40, shift(GRILL, body=(3, 0, 0), up=(0, .3, 0))), (1.60, SQUAT.but(root=((0, 250, 0), (0, -4.6, 0))), "i"), (2.0, shift(GUARD, root=(0, 360, 0)), "s")])

# ---------------------------------------------------------------- 7: Ifrit Jambe, Boeuf Burst
# Gira ate o fogo ficar azul, para na pose, agacha e some (1.20, IFRIT_OFF). O golpe e skill7_hit.
SWEEP = P(root=((0, 0, 0), (0, -5.2, 0)), body=((26, 0, 10), (0, 0, 0)), head=((-10, 0, 0), (0, 0, 0)), r=("t", 14, 22, 0), l=("t", -14, 20, 0), sword=(.1, .2, -1), right_leg=((0, 0, 74), (1.6, .4, 0)), left_leg=((58, 0, -6), (0, 2.8, -1)))
CREST = EMBER.but(root=((0, 0, 0), (0, 1, 0)), body=((-16, -24, 6), (0, 0, 1)), head=((20, 22, 0), (0, 0, 0)), r=("t", 9, 15, 1), right_leg=((88, -14, 8), (0, 4.4, -2)))
clip("skill7", 1.5, [(0, EMBER), (.16, SWEEP, "o"), (.56, shift(SWEEP, up=(0, 2.4, 0))), (.70, CREST, "b"), (.98, shift(CREST, up=(0, .6, 0))), (1.12, SQUAT, "o"), (1.22, SPRING, "i"), (1.5, SPRING)], over=spin(.10, .64, 1080, 1, "s"))
# Aparece ja com o joelho armado, e o chute entra em 0.15 (BURST_AT). Depois pousa de costas para o estouro, com a mao no bolso.
LOADED = P(root=((0, 20, 0), (0, 8, 4)), body=((30, 26, 0), (0, 0, 0)), head=((-22, -38, 0), (0, 0, 0)), r=("t", 9, 24, 7), l=("t", -8, 22, -8), sword=(.1, .2, -1), right_leg=((104, 0, 14), (0, 4.4, 1)), left_leg=((-30, 0, -6), (0, 1, 1)))
BOEUF = P(root=((16, 80, 0), (0, 6, -4)), body=((6, 0, 58), (0, 0, 0)), head=((0, -60, -36), (0, 0, 0)), r=("t", 14, 28, 2), l=("t", -13, 15, 5), sword=(.1, .2, -1), right_leg=((0, 0, 96), (-1.8, 3, 0)), left_leg=((40, 0, -8), (0, 3, 0)))
COOL = STAND.but(root=((0, 168, 0), (0, -.3, 0)), body=((-4, -8, -3), (0, 0, 0)), head=((14, 10, 0), (0, 0, 0)), r=PR, l=PL, right_leg=((-10, 0, 5), (0, .2, 0)), left_leg=((10, 0, -3), (0, 0, 0)))
clip("skill7_hit", 2.4, [(0, LOADED), (.08, shift(LOADED, root=(-4, -6, 0), body=(6, 0, 0))), (.1333, BOEUF, "i"), (.52, shift(BOEUF, root=(0, 5, 0), up=(0, .6, -.8), body=(0, 0, 3))), (.74, SQUAT.but(root=((0, 130, 0), (0, -5.2, 0))), "i"), (.98, COOL, "s"), (1.75, shift(COOL, up=(0, -.2, 0), body=(2, 0, 0))), (2.05, shift(GUARD, root=(0, 300, 0))), (2.4, shift(GUARD, root=(0, 360, 0)))])

# ---------------------------------------------------------------- entradas (F simples, X comum, V despertar) e saidas
# F: poe as maos no bolso e bate a ponta do sapato no chao duas vezes.
TAP = STAND.but(body=((-3, -14, 2), (0, 0, 0)), head=((8, 12, 4), (0, 0, 0)), r=PR, l=PL, right_leg=((-24, 0, 4), (0, 2.0, 1)), left_leg=((4, 0, -2), (0, 0, 0)))
TAP2 = TAP.but(right_leg=((-26, 0, 4), (0, .5, 1)), head=((11, 12, 4), (0, 0, 0)))
clip("enter_mode_simple", .9, [(0, STAND), (.18, TAP, "o"), (.27, TAP2, "i"), (.38, TAP, "o"), (.47, TAP2, "i"), (.9, GUARD, "s")])
# X: ajeita a gravata, maos no bolso, e sobe a perna reta ate passar da cabeca em 1.00. Ela desce devagar, de proposito.
TIE = STAND.but(body=((2, 6, 0), (0, 0, 0)), head=((10, -4, -6), (0, 0, 0)), r=(.6, 21.4, -6.2), l=PL, stretch=5)
SPLIT = P(root=((0, 74, 0), (0, .4, 0)), body=((0, 0, 40), (0, 0, 0)), head=((0, -64, -20), (0, 0, 0)), r=PR, l=PL, sword=(.1, -.2, -1), right_leg=((0, 0, 158), (0, 2.6, 0)), left_leg=((0, 0, -4), (0, 0, 0)))
clip("enter_mode_common", 2.3, [(0, STAND), (.22, TIE, "o"), (.36, TIE.but(head=((6, -4, 8), (0, 0, 0)), r=(1.4, 21.0, -6.2))), (.50, TIE), (.72, TAP, "s"), (.84, CHAMBER.but(root=((0, 14, 0), (0, -2.6, 0)), body=((18, 0, 0), (0, 0, 0))), "s"), (1.0, SPLIT, "i"), (1.40, shift(SPLIT, root=(0, 4, 0), body=(0, 0, 2))),
                                (1.80, CHAMBER, "s"), (1.98, GUARD.but(root=((0, 0, 0), (0, -1.4, 0))), "i"), (2.3, GUARD)])
clip("enter_mode_common2", 1.4, [(0, GUARD), (.22, CHAMBER.but(root=((0, 14, 0), (0, -2.6, 0)), body=((18, 0, 0), (0, 0, 0))), "o"), (.40, CHAMBER2), (.55, SPLIT, "i"), (.84, shift(SPLIT, root=(0, 4, 0), body=(0, 0, 2))), (1.10, CHAMBER, "s"), (1.22, GUARD.but(root=((0, 0, 0), (0, -1.4, 0))), "i"), (1.4, GUARD)])
# V: o pe direito risca o chao num giro baixo. O giro sobe e acelera ate virar tornado; a perna pega fogo e ele para de uma vez em 2.60.
TORNADO = P(root=((0, 0, 0), (0, 2.0, 0)), body=((-4, 0, 6), (0, 0, 0)), head=((4, 0, 0), (0, 0, 0)), r=("t", 6, 15, -7.6), l=("t", -6, 15, -7.6), sword=(.1, .2, -1), stretch=4, right_leg=((0, 0, 88), (1.8, .6, 0)), left_leg=((0, 0, -2), (0, -.4, 0)))
TORNADO2 = TORNADO.but(root=((0, 0, 0), (0, 5, 0)), r=("t", 3.4, 35, 0), l=("t", -3.4, 35, 0), stretch=6, right_leg=((0, 0, 62), (1.4, .6, 0)))
BRAKE = P(root=((0, 0, 0), (0, -4.6, 0)), body=((36, 34, 0), (0, 0, 0)), head=((-20, -30, 0), (0, 0, 0)), r=("t", 13, 24, 5), l=(-5, 4, -7), sword=(.1, .2, 1), stretch=6, right_leg=((72, 0, 10), (0, 1.0, -3)), left_leg=((-46, 0, -10), (0, 1.8, 2)))
# A perna sobe devagar na frente dele, ja em brasa, e ele olha para ela. Depois olha para o inimigo.
ADMIRE = EMBER.but(root=((0, -12, 0), (0, .4, 0)), body=((-10, -24, 4), (0, 0, .8)), head=((30, 14, 0), (0, 0, 0)), l=PL, r=("t", 7.4, 13.8, -1), right_leg=((98, -8, 8), (0, 3.6, -2)))
clip("enter_mode_full", 4.4, [(0, GUARD), (.28, SWEEP.but(root=((0, -60, 0), (0, -5.4, 0))), "s"), (.40, SWEEP.but(root=((0, -72, 0), (0, -5.7, 0)))), (.52, SWEEP, "l"), (1.15, shift(SWEEP, up=(0, .8, 0))), (1.50, TORNADO, "s"), (1.95, TORNADO), (2.25, TORNADO2, "s"), (2.48, TORNADO2), (2.58, BRAKE, "i"),
                              (2.86, shift(BRAKE, up=(0, -.5, 0), body=(3, 0, 0))), (3.30, ADMIRE, "s"), (3.66, shift(ADMIRE, up=(0, .3, 0))), (3.86, EMBER, "b"), (4.4, EMBER)], over=spin(.42, 2.56, 4320, 1, "i"))
# Guardar: bate a poeira do sapato, ajeita a gola e volta a andar.
EASE = STAND.but(body=((-4, 8, 0), (0, 0, 0)), head=((4, -6, 5), (0, 0, 0)), r=PR, l=PL, **legs(7, -7, 3))
clip("exit_mode_simple", .9, [(0, GUARD), (.30, TAP, "s"), (.38, TAP2, "i"), (.58, EASE, "s"), (.9, STAND)])
SHAKE = GUARD.but(body=((-4, -14, 0), (0, 0, 0)), head=((16, 12, 0), (0, 0, 0)), right_leg=((44, 0, 6), (0, 1.8, -2)))
clip("exit_mode", 1.4, [(0, GUARD), (.20, SHAKE, "o"), (.28, SHAKE.but(right_leg=((52, 0, -4), (0, 1.8, -2)))), (.36, SHAKE.but(right_leg=((44, 0, 12), (0, 1.8, -2)))), (.46, SHAKE), (.66, TAP2, "i"), (.96, TIE, "s"), (1.10, TIE), (1.4, STAND)])

# Hell Memories: ele se encolhe de raiva, abre de uma vez em X dentro das chamas, treme e volta a guarda.
CURL = P(root=((0, 0, 0), (0, -3.4, 0)), body=((34, 0, 0), (0, 0, 0)), head=((26, 0, 0), (0, 0, 0)), r=("t", 5, 15, -6), l=("t", -5, 15, -6), sword=(.1, .2, -1), stretch=4, right_leg=((-34, -10, 6), (0, .4, 1)), left_leg=((30, 10, -6), (0, .4, -1)))
RAGE = P(root=((0, 0, 0), (0, 1.4, 0)), body=((-17, 0, 0), (0, 0, 0)), head=((-16, 0, 0), (0, 0, 0)), r=("t", 15.5, 27, 2), l=("t", -15.5, 27, 2), sword=(.3, .5, 1), stretch=6, right_leg=((4, 14, 30), (0, 0, 0)), left_leg=((4, -14, -30), (0, 0, 0)))
GLARE = GUARD.but(root=((0, 0, 0), (0, -2.2, 0)), body=((20, -16, 0), (0, 0, 0)), head=((-14, 16, 6), (0, 0, 0)), r=BACK_R, l=BACK_L)
clip("hell", 1.1, [(0, GUARD), (.17, CURL, "o"), (.21, CURL.but(body=((38, 0, 0), (0, 0, 0)))), (.29, RAGE, "i"), (.37, shift(RAGE, body=(-3, 0, 2))), (.44, shift(RAGE, body=(0, 0, -2))), (.51, shift(RAGE, body=(-3, 0, 2))), (.60, shift(RAGE, up=(0, -.3, 0))), (.82, GLARE, "s"), (1.1, GUARD, "b")])

# Segundos que o codigo usa. length = duracao, draw = o estalo da entrada, impact = o estouro do despertar.
TIMING = {
    "enter_mode_simple": dict(length=.9, draw=.50), "enter_mode_common": dict(length=2.3, draw=1.0), "enter_mode_common2": dict(length=1.4, draw=.55),
    "enter_mode_full": dict(length=4.4, impact=2.6), "exit_mode_simple": dict(length=.9), "exit_mode": dict(length=1.4),
}
for _nome in "hit1 hit2 hit3 hit1_run hit2_run skill1 skill1_awake skill2 skill2_awake skill2_land skill3 skill3_awake leap sky1 sky2 dive dive_land skill5 skill6 skill7 skill7_hit idle_awake hell".split():
    TIMING.setdefault(_nome, dict(length=SAMPLES[_nome][0]))

# ---------------------------------------------------------------- primeira pessoa: um clipe fp_ para cada um dos de cima, com os MESMOS segundos
# F(mao direita, ponta, mao esquerda): x para a direita, y para cima, z para LONGE do olho. A tela vai mais ou menos de x -12 a 12 e y -9 a 9 em z 12.
def F(r, l, sword=(-.30, .70, .6), **k):
    return P(body=((0, 0, 0), (0, -6.5, 4)), r=(r[0], 28 + r[1], 3 - r[2]), sword=((sword[0], sword[1], -sword[2]), k.get("edge", UP)), l=(l[0], 28 + l[1], 3 - l[2]), stretch=9, junto=0)


def fp(name, length, keys, loop=False):
    clip("fp_" + name, length, keys, loop)


def slip(p, y=-.5):
    """Segura a pose escorregando um pouco."""
    return p.but(r=tuple(np.array(p["r"], float) + (0, y, .3)), l=tuple(np.array(p["l"], float) + (0, y, .3)))


# Maos no bolso: na tela so aparece um pedaco do antebraco, e as pernas fazem o resto (DiableAnimation.foot).
FI = F((11.6, -12.6, 9.5), (-11.6, -12.6, 9.5))
fp("idle", 4.0, [(0, FI), (1.1, slip(FI, -.5)), (2.0, FI), (3.2, slip(FI, -.4)), (4.0, FI)], True)
fp("walk", .8333, [(0, FI), (.21, F((12.0, -13.2, 9.2), (-11.2, -12.0, 10))), (.42, FI), (.62, F((11.2, -12.0, 10), (-12, -13.2, 9.2))), (.8333, FI)], True)
FR = F((11.8, -11.6, 7.4), (-11.8, -11.6, 7.4))
fp("run", .5833, [(0, FR), (.15, F((12.2, -12.6, 6.4), (-11.2, -10.6, 8.6))), (.29, FR), (.44, F((11.2, -10.6, 8.6), (-12.2, -12.6, 6.4))), (.5833, FR)], True)
FA = F((12.2, -7.4, 10.5), (-12.2, -6.8, 10.5))
FA2 = F((12.4, -6.4, 10.5), (-12.4, -5.8, 10.5))
fp("jump", .6, [(0, FI), (.2, FA, "o"), (.6, FA)])
fp("fall", .6, [(0, FA), (.6, FA2)])
fp("fall_loop", 1.6, [(0, FA2), (.8, F((12.8, -5.8, 10.5), (-12.8, -6.6, 10.5))), (1.6, FA2)], True)
fp("defend_start", .25, [(0, FI), (.25, F((12.4, -10.5, 9), (-12.4, -10.5, 9)), "o")])
fp("defend_loop", 3, [(0, F((12.4, -10.5, 9), (-12.4, -10.5, 9))), (1.5, F((12.4, -10.9, 9), (-12.4, -10.9, 9))), (3, F((12.4, -10.5, 9), (-12.4, -10.5, 9)))], True)
VO = F((13.2, -7.5, 8), (-12.8, -8, 8.5))           # bracos abertos, tronco para tras
VK = F((11.5, -13.5, 6), (-11.5, -13.5, 6))         # recolhido
VU = F((7.5, -2.5, 13.5), (-7.5, -2.5, 13.5), (.05, 1, .1), edge=(0, 0, -1))
VD = F((6.5, -8.6, 13.5), (-6.5, -8.6, 13.5), (.1, -.5, 1))
VW = F((13.5, -4.5, 11), (-13.5, -4.5, 11), (.8, .6, .2))
fp("hit1", .60, [(0, FI), (.08, VK, "o"), (.14, VO, "i"), (.28, slip(VO)), (.60, FI)])
fp("hit2", .70, [(0, VK), (.08, slip(VK, -1), "o"), (.15, VO, "i"), (.32, slip(VO)), (.70, FI)])
fp("hit3", 1.0, [(0, FI), (.09, VD, "o"), (.24, VW, "i"), (.38, slip(VW)), (.56, VK), (1.0, FI)])
for _n in ("hit1", "hit2"):
    CLIPS["fa_fp_" + _n + "_run"], SAMPLES["fp_" + _n + "_run"] = CLIPS["fa_fp_" + _n], SAMPLES["fp_" + _n]
fp("skill1", 1.5, [(0, FI), (.10, VK, "o"), (.24, VO, "i"), (.44, VW, "s"), (.68, VD, "s"), (.77, slip(VD)), (.84, VW, "i"), (1.06, slip(VW)), (1.5, FI)])
fp("skill1_awake", 1.6, [(0, FI), (.08, VK, "o"), (.20, VO, "i"), (.40, VW, "s"), (.58, VD, "s"), (.72, VU, "o"), (.85, VW, "i"), (1.0, slip(VW)), (1.6, FI)])
fp("skill2", 1.4, [(0, FI), (.12, VK, "o"), (.19, VU, "o"), (.28, VD), (.56, VD), (.66, VW, "o"), (1.4, slip(VW, 1))])
fp("skill2_awake", 1.6, [(0, FI), (.12, VK, "o"), (.19, VU, "o"), (.28, VD), (.72, VD), (.82, VW, "o"), (1.6, slip(VW, 1))])
fp("skill2_land", 1.0, [(0, VW), (.05, VD, "o"), (.30, slip(VD)), (1.0, FI)])
fp("skill3", 1.7, [(0, FI), (.16, VK, "o"), (.24, VO, "o"), (1.02, slip(VO)), (1.05, VK), (1.14, VW, "i"), (1.34, slip(VW)), (1.7, FI)])
fp("skill3_awake", 1.9, [(0, FI), (.16, VK, "o"), (.24, VO, "o"), (1.22, slip(VO)), (1.25, VK), (1.34, VW, "i"), (1.54, slip(VW)), (1.9, FI)])
fp("leap", 1.4, [(0, VK), (.10, VO, "o"), (.5, FI), (1.4, FI)])
for _n in ("sky1", "sky2"):
    fp(_n, 1.2, [(0, VK), (.05, VK), (.10, VW, "o"), (.24, slip(VW)), (.46, FA), (1.2, FI)])
fp("dive", .8, [(0, FA), (.07, VD, "o"), (.15, VW, "o"), (.8, slip(VW, 1))])
fp("dive_land", .8, [(0, VD), (.28, slip(VD)), (.8, FI)])
fp("skill5", 2.9, [(0, FI), (.16, VD, "s"), (.32, VU, "o"), (1.9, VU), (2.14, VD, "i"), (2.5, VK), (2.9, FI)])
fp("skill6", 2.0, [(0, FI), (.14, VK, "o"), (.30, VO, "o"), (.9, slip(VO)), (1.04, VD, "s"), (1.19, VW, "i"), (1.40, slip(VW)), (2.0, FI)])
fp("skill7", 1.5, [(0, FI), (.16, VW, "o"), (.60, VW), (.70, VO), (.98, slip(VO)), (1.12, VK, "o"), (1.22, VU, "i"), (1.5, VU)])
fp("skill7_hit", 2.4, [(0, VK), (.14, VW, "i"), (.55, slip(VW)), (.9, FI), (2.4, FI)])
fp("hell", 1.1, [(0, FI), (.17, F((5, -9, 11), (-5, -9, 11)), "o"), (.21, F((4.6, -9.6, 11), (-4.6, -9.6, 11))), (.29, VW, "i"), (.60, slip(VW)), (.82, VK, "s"), (1.1, FI)])
AWAY = F((11, -18, 8), (-11, -18, 8))
fp("enter_mode_simple", .9, [(0, AWAY), (.3, AWAY), (.9, FI, "s")])
fp("exit_mode_simple", .9, [(0, FI), (.58, AWAY, "s"), (.9, AWAY)])
fp("exit_mode", 1.4, [(0, FI), (.20, VO, "s"), (.46, VO), (.96, F((3, -7, 9), (-11, -18, 8)), "s"), (1.10, F((3, -7.4, 9), (-11, -18, 8))), (1.4, AWAY)])
