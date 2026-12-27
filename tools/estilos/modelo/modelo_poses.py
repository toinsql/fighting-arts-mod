# Poses do estilo Modelo. Quem le: tools/estilos/animar.py. Depois de mudar qualquer coisa aqui, rode:
#     python tools/estilos/animar.py modelo
#     python tools/estilos/ver_poses.py modelo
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
#   O golpe acontece no segundo = tick / 20 dos numeros de Modelo.java. Se mudar um, mude o outro.

# ---------------------------------------------------------------- escolhas do estilo
BAINHA = __BAINHA_PY__        # True so para espada: aparece uma bainha na cintura e a lamina entra nela. Igual a SHEATH em ModeloModel.java.
DUAS_MAOS = __DUAS_MAOS__     # True: na guarda e nos golpes as duas maos seguram a arma.
COSTAS = __COSTAS__        # True: sem bainha, a arma guardada fica nas costas. False: fica na cintura.
SEGUNDA_MAO[0] = 7.0      # onde a esquerda segura: 7 = na frente da direita (lanca, martelo), -3 = atras (espada grande)

if not BAINHA:
    if COSTAS:
        pendurar((6.2, 29.0, 4.4), (-.50, -.86, .04), (0, 0, 1))
    else:
        pendurar((-5.2, 13.2, -2.6), (.10, -.45, .89))
J = 1 if DUAS_MAOS else 0
# Nestes clipes as pernas nao sao do golpe: ficam na guarda, andando ou correndo. Nunca tire os golpes e as skills daqui.
UPPER = set("hit1 hit2 hit3 skill1 skill1_awake skill2 skill2_awake skill3 skill3_awake skill5 skill6 skill7".split())


def legs(front, back, spread=3, turn=0):
    return dict(right_leg=((front, turn, spread), (0, 0, 0)), left_leg=((back, turn, -spread), (0, 0, 0)))


# ---------------------------------------------------------------- poses paradas
HIP = ("t", -6.2, 13.6, -4.2) if BAINHA else ("t", -8.4, 14.6, -4.6)      # mao esquerda quando nao segura nada
FREE = ("t", -9.5, 19, 6)                                                 # mao esquerda solta, equilibrando um golpe

# TROCAR: a guarda. E a pose mais vista do estilo, e todo golpe comeca e acaba nela.
GUARD = P(root=((0, 0, 0), (0, -.5, 0)), body=((4, 28, 0), (0, 0, 0)), head=((-3, -26, 0), (0, 0, 0)),
          r=(6.2, 14.9, -8.2), sword=(-.20, .40, -1), l=HIP, **legs(15, -19, 4, 14))
if DUAS_MAOS:             # de lado, com o ombro esquerdo na frente: a esquerda guia a arma e a direita empurra do quadril
    GUARD = GUARD.but(body=((6, -24, 0), (0, 0, 0)), head=((-4, 22, 0), (0, 0, 0)), r=(6.2, 14.0, 1.0), sword=(-.52, .34, -1), junto=1, **legs(-19, 15, 4, -12))
LOW = GUARD.but(root=((0, 0, 0), (0, -2.2, 1)), body=((16, 30, 0), (0, 0, 0)), head=((-12, -26, 0), (0, 0, 0)), r=(6.2, 12, -8.6),
                right_leg=((38, 10, 4), (0, 0, -2)), left_leg=((-38, 10, -4), (0, 0, 2)))
if DUAS_MAOS:
    LOW = LOW.but(body=((14, -24, 0), (0, 0, 0)), head=((-10, 22, 0), (0, 0, 0)), r=(6.2, 11.6, .4), right_leg=((-38, -10, 4), (0, 0, 2)), left_leg=((38, -10, -4), (0, 0, -2)))
STAND = P(root=((0, 0, 0), (0, 0, 0)), body=((0, 0, 0), (0, 0, 0)), head=((0, 0, 0), (0, 0, 0)), r=(6.4, 12.7, -.8), l=(-6.4, 12.7, -.8), sword=(-.1, -.6, -1), **legs(0, 0, 1.5))


def breathe(p, d=.35):
    q = p.but(root=(p["root"][0], tuple(np.array(p["root"][1]) + (0, -d, 0))), r=tuple(np.array(p["r"], float) + (0, -d * 1.4, .2)))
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
ARMS = dict(r=("t", 5.6, 13.2, -2.4) if DUAS_MAOS else ("t", 7.4, 13.0, -5), sword=(-.52, .32, -1) if DUAS_MAOS else (-.12, .34, -1), l=HIP, junto=J)
GIRO = -1 if DUAS_MAOS else 1          # com duas maos o tronco anda virado para o outro lado
moving("walk", ARMS, sway=(.2, .5, 1.7), lean=(2, 12 * GIRO, 0), keep=.7)
moving("walk_left", ARMS, sway=(0, .3, .5), lean=(2, 14 * GIRO, 0), keep=.7)
moving("walk_right", ARMS, sway=(0, .3, .5), lean=(2, 14 * GIRO, 0), keep=.7)
moving("walk_back", ARMS, sway=(0, .3, .6), lean=(-2, 14 * GIRO, 0), keep=.7)
moving("walk_crouch", ARMS, sway=(0, .2, .4), lean=(4, 14 * GIRO, 0))
# TROCAR se quiser: correndo a arma vai baixa e para tras.
moving("run", dict(r=("t", 9, 13.5, 6.5), sword=((.25, -.12, 1), (0, 1, .1)), l=("t", -9.5, 17, 7)), sway=(.3, .8, 2.4), lean=(8, 0, 0))
AIR = dict(r=("t", 9.5, 19, -5), sword=(.25, .5, -1), l=("t", -9.5, 24, 3))
moving("jump", AIR)
moving("fall", AIR)
moving("fall_loop", dict(AIR, l=("t", -10, 26, 1)), sway=(.4, .5, .4))
LAND = dict(r=("t", 7.5, 13.5, -7), sword=(-.1, .1, -1), l=("t", -9, 14, 4))
moving("fall_ground", LAND)
moving("fall_ground_walk_transition", LAND)

# Defesa: a arma atravessada na frente do rosto.
BLOCK = GUARD.but(body=((-4, 24, 0), (0, 0, 0)), head=((2, -20, 0), (0, 0, 0)), r=(7.0, 17.5, -8.5), sword=((-.80, .60, -.12), (0, .2, -1)), l=(-3.2, 25.2, -8.2), junto=0, root=((0, 0, 0), (0, -1.2, 1)))
clip("defend_start", .25, [(0, GUARD), (.25, BLOCK, "o")])
clip("defend_loop", 3, [(0, BLOCK), (1.5, BLOCK.but(r=(6.8, 17.1, -8.5), l=(-3.2, 24.8, -8.2))), (3, BLOCK)], loop=True)

# ---------------------------------------------------------------- pecas dos golpes
# TROCAR: estas poses fazem todos os golpes. Mude aqui e o estilo inteiro muda junto.
RIGHT = GUARD.but(body=((-8, -38, 5), (0, 0, .8)), head=((6, 34, -3), (0, 0, 0)), r=(14, 21, 3), sword=((.72, .55, .60), UP), l=("t", -7, 18, -8))            # arma puxada para a direita
LEFT = GUARD.but(body=((-6, 54, -8), (0, 0, .6)), head=((3, -48, 6), (0, 0, 0)), r=(-6.5, 22, -7), sword=((-.75, .40, .60), UP), l=("t", -9, 15, 6))              # arma puxada para a esquerda
MIDDLE = GUARD.but(body=((8, 14, 0), (0, 0, -.6)), head=((-4, -12, 0), (0, 0, 0)), r=(3, 19.5, -15), sword=((-.10, .06, -1), UP), l=FREE, stretch=5)               # passando pela frente, braco esticado
TO_RIGHT = GUARD.but(body=((15, -40, 8), (.4, 0, -1.2)), head=((-10, 36, -5), (0, 0, 0)), r=(15.5, 15.5, -3), sword=((.95, -.20, -.10), UP), l=FREE)               # acabou na direita
TO_LEFT = GUARD.but(body=((16, 56, -6), (0, 0, -1.2)), head=((-10, -48, 4), (0, 0, 0)), r=(-6.5, 15.5, -8), sword=((-.95, -.22, .15), UP), l=("t", -10, 18, 7))    # acabou na esquerda
ABOVE = GUARD.but(body=((-22, 10, 0), (0, 0, 1.4)), head=((10, -8, 0), (0, 0, 0)), r=(5, 33, 1), sword=((-.10, .60, .90), UP), l=("t", -9, 25, -4))                # arma atras da cabeca
BELOW = GUARD.but(body=((32, 20, 0), (0, 0, -2.0)), head=((-22, -16, 0), (0, 0, 0)), r=(3, 13.5, -16), sword=((0, -.38, -1), UP), l=("t", -11, 20, 8), stretch=6)  # bateu no chao
PULLED = GUARD.but(body=((-10, 52, 4), (0, 0, 1.6)), head=((8, -47, -4), (0, 0, 0)), r=(9, 19, 6), sword=((-.10, .04, -1), UP), l=("t", -3, 20, -11))              # estocada armada
THRUST = GUARD.but(body=((24, 46, -4), (0, 0, -2.4)), head=((-20, -40, 4), (0, 0, 0)), r=(.8, 19.6, -22.5), sword=((-.02, .02, -1), UP), l=("t", -11.5, 21, 9), stretch=7)  # estocada
RAISED = GUARD.but(body=((-14, 10, 2), (0, 0, .8)), head=((-10, -8, 0), (0, 0, 0)), r=(6, 30, -5), sword=((-.05, 1, -.12), (0, 0, 1)), l=("t", -9, 14, 6))         # arma erguida para o ceu
if DUAS_MAOS:
    # Com as duas maos os alvos ficam mais perto do peito, senao a esquerda nao alcanca.
    RIGHT = RIGHT.but(r=(8.6, 18.6, -3.4), sword=((.60, .75, -.20), UP), body=((-6, -50, 5), (0, 0, .8)), head=((4, 46, -3), (0, 0, 0)), stretch=4.5, junto=1)
    LEFT = LEFT.but(r=(0, 19.5, -8), sword=((-.70, .60, -.15), UP), junto=1)
    MIDDLE = MIDDLE.but(r=(3, 17.5, -11.5), junto=1)
    TO_RIGHT = TO_RIGHT.but(r=(7.4, 14.8, -7.5), stretch=4.5, sword=((.55, -.20, -.80), UP), junto=1)
    TO_LEFT = TO_LEFT.but(r=(1, 14.5, -9.5), sword=((-.90, -.22, -.35), UP), junto=1)
    ABOVE = ABOVE.but(r=(2.6, 29.4, -5), stretch=4.5, sword=((-.10, 1, .25), (0, 0, 1)), junto=1)
    BELOW = BELOW.but(r=(3, 12.5, -11), junto=1)
    PULLED = PULLED.but(body=((-4, -56, 3), (0, 0, 1.6)), head=((3, 52, -3), (0, 0, 0)), r=(7.0, 16.5, 5.5), sword=((-.22, .05, -1), UP), junto=1)
    THRUST = THRUST.but(body=((22, 6, -2), (0, 0, -2.4)), head=((-18, -4, 2), (0, 0, 0)), r=(2.4, 17.4, -11.5), sword=((-.08, .02, -1), UP), stretch=5, junto=1)
    RAISED = RAISED.but(r=(2.6, 25.5, -7), stretch=4.5, junto=1)


def after(p, down=.8, turn=3):
    """A mesma pose um pouco mais adiante. Use para segurar o fim de um golpe: nada fica congelado."""
    (x, y, z), at = p["body"]
    q = np.array(p["r"], float) + (0, -down, .6)
    return p.but(body=((x + 2, y + (turn if y > 0 else -turn), z), at), r=tuple(q))


# ---------------------------------------------------------------- os tres golpes do clique. Acertam em 0.15, 0.15 e 0.25 (BLOW_AT 3, 3, 5)
clip("hit1", .75, [(0, GUARD), (.08, RIGHT, "o"), (.12, MIDDLE, "l"), (.17, TO_LEFT, "o"), (.32, after(TO_LEFT)), (.75, GUARD)])
clip("hit2", .80, [(0, GUARD), (.08, LEFT, "o"), (.12, MIDDLE, "l"), (.18, TO_RIGHT, "o"), (.34, after(TO_RIGHT)), (.80, GUARD)])
clip("hit3", 1.05, [(0, GUARD), (.15, ABOVE, "o"), (.19, ABOVE), (.25, BELOW, "i"), (.50, after(BELOW)), (1.05, GUARD)])

# ---------------------------------------------------------------- skills
# TROCAR: 1 a 3 tem versao desperta. 5, 6 e 7 so existem despertas. 4 e leap + dive + dive_land.
# 1: um corte largo que solta a onda em 0.30. Desperta: tres cortes em 0.30, 0.50 e 0.70.
clip("skill1", .95, [(0, GUARD), (.16, RIGHT, "o"), (.25, after(RIGHT, -.6)), (.28, MIDDLE, "i"), (.33, TO_LEFT, "o"), (.55, after(TO_LEFT)), (.95, GUARD)])
clip("skill1_awake", 1.4, [(0, GUARD), (.16, RIGHT, "o"), (.25, after(RIGHT, -.6)), (.28, MIDDLE, "i"), (.33, TO_LEFT, "o"), (.42, LEFT, "s"), (.47, MIDDLE, "i"), (.53, TO_RIGHT, "o"),
                           (.61, ABOVE, "s"), (.65, ABOVE), (.70, BELOW, "i"), (1.0, after(BELOW)), (1.4, GUARD)])
# 2: puxa, segura, e a ponta sai em 0.55.
clip("skill2", 1.25, [(0, GUARD), (.22, PULLED, "o"), (.50, after(PULLED, -.4, 4)), (.55, THRUST, "o"), (.80, after(THRUST)), (1.25, GUARD)])
clip("skill2_awake", 1.25, [(0, GUARD), (.22, PULLED, "o"), (.50, after(PULLED, -.4, 6)), (.55, THRUST, "o"), (.86, after(THRUST)), (1.25, GUARD)])
# 3: ergue e bate no chao em 0.50.
clip("skill3", 1.2, [(0, GUARD), (.26, ABOVE, "o"), (.44, after(ABOVE, -1.2)), (.50, BELOW, "i"), (.82, after(BELOW)), (1.2, GUARD)])
clip("skill3_awake", 1.4, [(0, GUARD), (.26, RAISED, "o"), (.44, ABOVE, "s"), (.50, BELOW, "i"), (.95, after(BELOW)), (1.4, GUARD)])
# 4: impulso, giro no ar, queda aberta. O clique no ar vira o mergulho de ponta para baixo.
TUCK = P(root=((0, 0, 0), (0, 0, 0)), body=((22, 0, 0), (0, 0, 0)), head=((14, 0, 0), (0, 0, 0)), r=("t", 7, 15, -8), sword=((.1, .2, -1), UP), l=("t", -7, 15, -8), right_leg=((78, 0, 3), (0, 3, -2)), left_leg=((60, 0, -3), (0, 2, -1)))
SPREAD = P(root=((0, 0, 0), (0, 0, 0)), body=((-8, 14, 0), (0, 0, 0)), head=((4, -10, 0), (0, 0, 0)), r=("t", 13, 24, -3), sword=((.8, .4, -.5), UP), l=("t", -13, 25, 0), right_leg=((34, 0, 5), (0, 2, 0)), left_leg=((-26, 0, -5), (0, 0, 0)))
spin = lambda a, b: (lambda t, s: s.__setitem__("root", (s["root"][0] + np.array([-360 * ease(max(0, min(1, (t - a) / (b - a))), "s"), 0, 0]), s["root"][1])))
clip("leap", 1.4, [(0, LOW), (.10, SPREAD.but(r=("t", 8, 30, -4), sword=((.1, 1, -.2), (0, 0, 1)), l=("t", -8, 30, -4)), "o"), (.28, TUCK), (.62, TUCK), (.82, SPREAD, "o"), (1.4, SPREAD.but(body=((-4, 18, 0), (0, 0, 0))))], over=spin(.14, .78))
DIVE = P(root=((-150, 0, 0), (0, 0, 0)), body=((0, 0, 0), (0, 0, 0)), head=((-28, 0, 0), (0, 0, 0)), r=("t", 1.4, 33, -3), sword=(0, -.95, -.32), l=("t", -1.4, 30.5, -3), stretch=5, right_leg=((-8, 0, 2), (0, 0, 0)), left_leg=((10, 0, -2), (0, 0, 0)))
clip("dive", .6, [(0, SPREAD), (.14, DIVE, "s"), (.6, DIVE)])
STUCK = LOW.but(r=(3, 9, -12), sword=(0, -1, -.3), l=(-1, 11, -11), body=((44, 10, 0), (0, 0, 0)), root=((0, 0, 0), (0, -4, 0)), junto=0, stretch=5)
clip("dive_land", .7, [(0, STUCK), (.25, STUCK), (.7, GUARD)])
# 5: quatro golpes em 0.40, 0.70, 1.00 e 1.40. O ultimo e o pesado: tem mais espera antes e depois.
clip("skill5", 2.1, [(0, GUARD), (.24, RIGHT, "o"), (.34, after(RIGHT, -.6)), (.38, MIDDLE, "i"), (.43, TO_LEFT, "o"), (.60, LEFT, "s"), (.67, MIDDLE, "i"), (.73, TO_RIGHT, "o"), (.90, RIGHT, "s"), (.97, MIDDLE, "i"), (1.03, TO_LEFT, "o"),
                     (1.24, ABOVE, "s"), (1.33, after(ABOVE, -1.2)), (1.40, BELOW, "i"), (1.72, after(BELOW)), (2.1, GUARD)])
# 6: a arma erguida pulsa em 0.60, 1.10 e 1.60.
PULSE = RAISED.but(r=tuple(np.array(RAISED["r"], float) + (0, 2.2, 0)), body=((-18, 10, 2), (0, 0, 1)))
clip("skill6", 2.3, [(0, GUARD), (.40, RAISED, "s"), (.60, PULSE, "o"), (.85, RAISED), (1.10, PULSE, "o"), (1.35, RAISED), (1.60, PULSE, "o"), (1.85, after(PULSE)), (2.3, GUARD)])
# 7: junta forca ate 1.18 e estoura em 1.30.
clip("skill7", 2.3, [(0, GUARD), (.45, RAISED, "s"), (.95, after(RAISED, -1.4)), (1.18, ABOVE, "s"), (1.30, BELOW, "i"), (1.85, after(BELOW)), (2.3, GUARD)])

# ---------------------------------------------------------------- guardar e sacar
if BAINHA:
    # A bainha vem ao encontro da lamina, a ponta acha a boca e a mao empurra. k: 0 = ponta na boca, 1 = fechada.
    SHEATH = tuple(unit((-.90, -.26, .30)))
    TURN = GUARD.but(body=((2, -2, 0), (0, 0, 0)), head=((2, 8, 0), (0, 0, 0)), r=(10.5, 21, -9), sword=((.35, .9, -.35), (.9, -.3, .3)), l=(-7.5, 14.4, -7), sheath=(SHEATH, UP), line=True, junto=0)

    def guardar(k, **more):
        at = np.array((-6.6, 14.6, -7.6)) + np.array(SHEATH) * 2.0 * (1 - k)
        return P(root=((0, 0, 0), (0, 0, 0)), body=((3 + 3 * k, 6 + 16 * k, 0), (0, 0, 0)), head=((13, 2, 0), (0, 0, 0)), l=tuple(at), sheath=(SHEATH, UP), within=k, stretch=6, line=True, **legs(15, -19, 4, 14)).but(**more)
else:
    # A mao vai ate o cabo pendurado. k: 1 = no lugar, 0 = acabou de sair dele.
    _r, _o = world({})["waist"]
    CABO, PONTA, CIMA = np.array(_o), tuple(-_r[:, 2]), tuple(_r[:, 1])
    TURN = GUARD.but(body=((2, 4, 0), (0, 0, 0)), head=((2, 0, 0), (0, 0, 0)), r=(12, 27, -4) if COSTAS else (8, 20, -9), sword=((.35, .95, .10), UP) if COSTAS else ((-.40, .85, -.45), UP), l=("t", -8.5, 14, -3), junto=0)

    def guardar(k, **more):
        puxa = CABO - np.array(PONTA) * 5.0 * (1 - k) + ((0, 0, 0) if COSTAS else np.array((.6, .6, -1.5)) * (1 - k))
        return P(root=((0, 0, 0), (0, 0, 0)), body=((0, 0, 0), (0, 0, 0)), head=((8, 8, 0), (0, 0, 0)), r=tuple(puxa), sword=(PONTA, CIMA), l=("t", -8, 13.5, -3), stretch=7, line=True, **legs(15, -19, 4, 14)).but(**more)

GRIPPED = guardar(1).but(root=((0, 0, 0), (0, -1, 0)), **legs(14, -14, 3, 8))
OUT = guardar(0).but(root=((0, 0, 0), (0, -1.4, 0)), **legs(14, -14, 3, 8))
SHOWN = TO_RIGHT.but(r=(14, 24, -5), sword=((.75, .75, -.2), UP), body=((-4, -20, 4), (0, 0, 0)), head=((2, 18, 0), (0, 0, 0)), junto=0)       # arma aberta para o lado, depois de sacar

# ---------------------------------------------------------------- entradas (F simples, X comum, V despertar) e saidas
clip("enter_mode_simple", .9, [(0, STAND), (.28, GRIPPED, "o"), (.34, GRIPPED), (.44, OUT, "o"), (.54, SHOWN, "o"), (.66, after(SHOWN)), (.9, GUARD)])
# TROCAR: a apresentacao do estilo. Olha para baixo, acha a arma, saca em 1.40, gira e fica pronto.
BOWED = STAND.but(body=((16, 0, 0), (0, 0, 0)), head=((22, 0, 0), (0, 0, 0)))
clip("enter_mode_common", 2.6, [(0, STAND), (.35, BOWED, "s"), (.70, BOWED.but(head=((26, 0, 0), (0, 0, 0)))), (1.05, GRIPPED.but(**legs(0, 0, 1.5)), "s"), (1.30, GRIPPED.but(head=((2, 0, 0), (0, 0, 0)), **legs(0, 0, 1.5))), (1.44, OUT, "o"), (1.54, SHOWN, "o"), (1.80, after(SHOWN)),
                                (1.95, LEFT, "s"), (2.03, MIDDLE, "i"), (2.10, TO_RIGHT, "o"), (2.28, after(TO_RIGHT)), (2.6, GUARD)])
# Do simples para o comum: a arma ja esta na mao.
clip("enter_mode_common2", 1.5, [(0, GUARD), (.30, RAISED, "s"), (.52, after(RAISED, -.8)), (.60, BELOW, "i"), (.85, after(BELOW)), (1.2, RAISED, "s"), (1.5, GUARD, "o")])
# TROCAR: o despertar. Encolhe, treme, ergue e bate no chao em 3.0 (impact em TIMING).
SHRUNK = GUARD.but(body=((34, 0, 0), (0, 0, 0)), head=((30, 0, 0), (0, 0, 0)), r=(6, 9.5, -9), sword=((-.10, -1, -.35), (0, 0, -1)), l=(-5, 11, -9), junto=0, root=((0, 0, 0), (0, -3.4, 1)), stretch=5, right_leg=((40, 0, 4), (0, 0, -2)), left_leg=((-36, 0, -4), (0, 0, 2)))
JOLT = SHRUNK.but(body=((-24, 0, 0), (0, 0, 0)), head=((-30, 0, 0), (0, 0, 0)), r=(14, 18, 4), l=(-14, 18, 4), sword=((.7, .3, -.4), UP), root=((4, 0, 0), (0, .6, 0)), **legs(4, -14, 5))
clip("enter_mode_full", 4.4, [(0, GUARD), (.45, SHRUNK, "s"), (.90, SHRUNK.but(body=((37, 3, 2), (0, 0, 0)))), (1.35, SHRUNK.but(body=((35, -3, -2), (0, 0, 0)))), (1.75, SHRUNK.but(body=((38, 0, 0), (0, 0, 0)))), (1.86, JOLT, "o"), (2.10, after(JOLT)),
                              (2.55, RAISED.but(root=((0, 0, 0), (0, .4, 0))), "s"), (2.80, ABOVE, "s"), (3.0, BELOW.but(root=((0, 0, 0), (0, -3, -1)), right_leg=((44, 6, 5), (0, 0, -1)), left_leg=((-42, 6, -5), (0, 0, 1))), "i"),
                              (3.50, after(BELOW).but(root=((0, 0, 0), (0, -3, -1)), right_leg=((44, 6, 5), (0, 0, -1)), left_leg=((-42, 6, -5), (0, 0, 1)))), (4.0, RAISED, "s"), (4.4, GUARD, "o")])
clip("exit_mode_simple", 1.1, [(0, GUARD), (.20, TURN, "s"), (.38, guardar(0), "s"), (.68, guardar(1), "s"), (.84, guardar(1)), (1.1, STAND)])
clip("exit_mode", 1.6, [(0, GUARD), (.22, LEFT, "s"), (.28, MIDDLE, "i"), (.34, TO_RIGHT, "o"), (.52, after(TO_RIGHT)), (.70, TURN, "s"), (.86, guardar(0), "s"), (1.14, guardar(1), "i"), (1.32, guardar(1)), (1.6, STAND)])

# Segundos em que a arma troca de lugar. length = duracao do clipe.
#   draw  = daqui em diante a arma esta na mao. sheath = ate aqui. impact = o estouro do despertar.
#   So com bainha: hand = a mao esquerda segura a bainha, see = o mesmo em primeira pessoa, slide = quando a ponta passa pela boca (volta, saida).
TIMING = {
    "enter_mode_simple": dict(length=.9, draw=.34), "enter_mode_common": dict(length=2.6, draw=1.32), "enter_mode_common2": dict(length=1.5),
    "enter_mode_full": dict(length=4.4, impact=3.0), "exit_mode_simple": dict(length=1.1, sheath=.70), "exit_mode": dict(length=1.6, sheath=1.16),
}
if BAINHA:
    TIMING["enter_mode_simple"].update(hand=[.12, .56], see=[0, .60], slide=[-1, .44])
    TIMING["enter_mode_common"].update(hand=[.90, 1.60], slide=[-1, 1.44])
    TIMING["exit_mode_simple"].update(hand=[.14, .98], see=[.12, 1.1], slide=[.38, -1])
    TIMING["exit_mode"].update(hand=[.60, 1.50], see=[.58, 1.6], slide=[.86, -1])
for _nome in sorted(UPPER) + ["leap", "dive", "dive_land"]:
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


# A mao fica baixa, na direita e perto. A arma sobe dela e pende para o meio, como toda espada do jogo.
FI = F((9.6, -6.6, 12.4), (-.36, .92, .14))
fp("idle", 3.2, [(0, FI), (1.6, F((9.6, -6.9, 12.4), (-.36, .92, .14))), (3.2, FI)], True)
fp("walk", .8333, [(0, FI), (.21, F((10, -7.3, 12.2), (-.36, .92, .14))), (.42, FI), (.62, F((9.2, -7.3, 12.6), (-.36, .92, .14))), (.8333, FI)], True)
FR = F((10.6, -7.8, 12), (-.50, .84, .10))
fp("run", .5833, [(0, FR), (.15, F((11, -8.7, 11.4), (-.50, .82, .36))), (.29, FR), (.44, F((10.1, -8.7, 12.6), (-.53, .84, .34))), (.5833, FR)], True)
FA = F((11, -8.6, 11), (-.30, .95, .45), (-11, -9, 11))
FA2 = F((11, -8, 11), (-.30, .97, .42), (-11, -7.5, 11))
fp("jump", .6, [(0, FI), (.2, FA, "o"), (.6, FA)])
fp("fall", .6, [(0, FA), (.6, FA2)])
fp("fall_loop", 1.6, [(0, FA2), (.8, F((11.3, -7.6, 11), (-.30, .98, .40), (-11.4, -7, 11))), (1.6, FA2)], True)
FB = F((8.5, -7.2, 11), (-.95, .52, .12), (-7, -3.5, 12), edge=(0, .2, -1))
fp("defend_start", .25, [(0, FI), (.25, FB, "o")])
fp("defend_loop", 3, [(0, FB), (1.5, F((8.5, -7.5, 11), (-.95, .52, .12), (-7, -3.8, 12), edge=(0, .2, -1))), (3, FB)], True)

# As mesmas pecas dos golpes, vistas pelos olhos.
VR = F((13, -5.5, 9), (.62, .75, .10), (-10, -9, 11))
VL = F((-4.4, -5, 10.5), (-.76, .62, .30))
VM = F((4, -6.6, 13), (-.10, .38, 1))
VTR = F((12.4, -8.4, 10.5), (.82, .18, .50))
VTL = F((-4.6, -9, 11), (-.86, .14, .42), (-10, -11, 9))
VA = F((8.4, -1.4, 8.5), (-.10, .92, -.42), (-10, -5, 12))
VB = F((5.2, -9.6, 13.6), (-.12, .04, 1))
VP = F((11, -7.6, 5.5), (-.16, .20, 1), (-6, -7, 13))
VT = F((5.6, -6.6, 18), (-.16, .19, 1))
VU = F((6.4, -4.6, 12), (-.06, 1, .14), (-11, -11, 10), edge=(0, 0, -1))
if DUAS_MAOS:
    VR, VL, VM, VTR, VTL, VB, VP, VT, VU = (p.but(junto=1) for p in (VR, VL, VM, VTR, VTL, VB, VP, VT, VU))


def slip(p, y=-.5):
    """Segura a pose escorregando um pouco."""
    return p.but(r=tuple(np.array(p["r"], float) + (0, y, .3)))


fp("hit1", .75, [(0, FI), (.08, VR, "o"), (.12, VM, "l"), (.17, VTL, "o"), (.32, slip(VTL)), (.75, FI)])
fp("hit2", .80, [(0, FI), (.08, VL, "o"), (.12, VM, "l"), (.18, VTR, "o"), (.34, slip(VTR)), (.80, FI)])
fp("hit3", 1.05, [(0, FI), (.15, VA, "o"), (.19, VA), (.25, VB, "i"), (.50, slip(VB)), (1.05, FI)])
fp("skill1", .95, [(0, FI), (.16, VR, "o"), (.25, slip(VR, .5)), (.28, VM, "i"), (.33, VTL, "o"), (.55, slip(VTL)), (.95, FI)])
fp("skill1_awake", 1.4, [(0, FI), (.16, VR, "o"), (.25, slip(VR, .5)), (.28, VM, "i"), (.33, VTL, "o"), (.42, VL, "s"), (.47, VM, "i"), (.53, VTR, "o"), (.61, VA, "s"), (.65, VA), (.70, VB, "i"), (1.0, slip(VB)), (1.4, FI)])
fp("skill2", 1.25, [(0, FI), (.22, VP, "o"), (.50, slip(VP)), (.55, VT, "o"), (.80, slip(VT)), (1.25, FI)])
fp("skill2_awake", 1.25, [(0, FI), (.22, VP, "o"), (.50, slip(VP)), (.55, VT, "o"), (.86, slip(VT)), (1.25, FI)])
fp("skill3", 1.2, [(0, FI), (.26, VA, "o"), (.44, slip(VA, .6)), (.50, VB, "i"), (.82, slip(VB)), (1.2, FI)])
fp("skill3_awake", 1.4, [(0, FI), (.26, VU, "o"), (.44, VA, "s"), (.50, VB, "i"), (.95, slip(VB)), (1.4, FI)])
fp("leap", 1.4, [(0, F((10.5, -12, 10), (-.2, .7, .7))), (.10, F((10, -4, 10.5), (-.12, 1, .3), (-9, -4, 10.5), edge=(0, 0, -1)), "o"), (.28, F((10.4, -11, 11), (-.3, .85, .6), (-9, -11, 11))), (.62, F((10.4, -11, 11), (-.3, .85, .6), (-9, -11, 11))), (.82, FA, "o"), (1.4, FA)])
VD = F((3.5, -6.5, 13), (-.05, -.55, 1), (-.5, -7.6, 12.5))
fp("dive", .6, [(0, FA), (.14, VD, "s"), (.6, VD)])
VS = F((4, -10.5, 13), (-.05, -.8, 1), (0, -11.4, 12.5))
fp("dive_land", .7, [(0, VS), (.25, VS), (.7, FI)])
fp("skill5", 2.1, [(0, FI), (.24, VR, "o"), (.34, slip(VR, .5)), (.38, VM, "i"), (.43, VTL, "o"), (.60, VL, "s"), (.67, VM, "i"), (.73, VTR, "o"), (.90, VR, "s"), (.97, VM, "i"), (1.03, VTL, "o"), (1.24, VA, "s"), (1.33, slip(VA, .6)), (1.40, VB, "i"), (1.72, slip(VB)), (2.1, FI)])
fp("skill6", 2.3, [(0, FI), (.40, VU, "s"), (.60, slip(VU, 1.4), "o"), (.85, VU), (1.10, slip(VU, 1.4), "o"), (1.35, VU), (1.60, slip(VU, 1.4), "o"), (1.85, VU), (2.3, FI)])
fp("skill7", 2.3, [(0, FI), (.45, VU, "s"), (.95, slip(VU, 1.2)), (1.18, VA, "s"), (1.30, VB, "i"), (1.85, slip(VB)), (2.3, FI)])
if BAINHA:
    FAX = unit((-.93, -.20, .02))

    def fn(k, down=0):
        q = F((0, 0, 0), (0, 1, 0), tuple(np.array((-5.4, -3.8 - down, 14.5)) + FAX * (1, 1, -1) * 1.6 * (1 - k)), tuple(FAX))
        q["sheath"], q["within"] = (q["sheath"][0], (0, .35, 1)), k
        del q["junto"]
        return q

    FT = F((9.5, -5.0, 11), (.30, .95, .30), edge=(.6, -.2, .7))
    FT["l"], FT["sheath"] = fn(0)["l"], fn(0)["sheath"]
else:
    # Sem bainha a arma some para o lado em que ela mora: por cima do ombro ou para a cintura.
    def fn(k, down=0):
        if COSTAS:
            return F((12, 1 + 6 * k, 6 - 5 * k), (.2, .9, -.6))
        return F((-3 - 8 * k, -9 - 6 * k, 10 - 3 * k), (-.7, -.3, -.6))

    FT = F((10, -4, 11), (.30, .95, .10)) if COSTAS else F((6, -6, 12), (-.6, .8, .2))
fp("enter_mode_simple", .9, [(0, fn(1, 12)), (.28, fn(1), "o"), (.34, fn(1)), (.44, fn(0), "o"), (.54, VTR, "o"), (.66, slip(VTR)), (.9, FI)])
fp("exit_mode_simple", 1.1, [(0, FI), (.20, FT), (.38, fn(0)), (.68, fn(1), "s"), (.84, fn(1)), (1.1, fn(1, 12))])
fp("exit_mode", 1.6, [(0, FI), (.22, VL, "s"), (.28, VM, "i"), (.34, VTR, "o"), (.52, slip(VTR)), (.70, FT, "s"), (.86, fn(0), "s"), (1.14, fn(1), "i"), (1.32, fn(1)), (1.6, fn(1, 12))])
