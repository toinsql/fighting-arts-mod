# Poses do estilo Yoyo. Quem le: tools/estilos/animar.py. Depois de mudar qualquer coisa aqui, rode:
#     python tools/estilos/animar.py yoyo
#     python tools/estilos/ver_poses.py yoyo
#
# COMO LER UMA POSE
#   Medidas em unidades: 16 = um bloco. O lutador olha para -z. x positivo = direita dele. y = altura (pe 0, cintura 12, ombro 22, olhos 28).
#   r / l   = onde fica a mao direita / esquerda: (x, y, z). Com "t" na frente, ("t", x, y, z), o ponto gira junto com o tronco.
#   sword   = para onde aponta o bastao, quando ele esta na mao: (0,0,-1) frente, (0,1,0) cima, (1,0,0) direita. O yo-yo nao usa.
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
#   O golpe acontece no segundo = tick / 20 dos numeros de Yoyo.java. Se mudar um, mude o outro.

# O YO-YO
#   A mao nunca vai junto com ele. Ela sai antes, puxa a linha, e o yo-yo chega dois ou tres ticks depois: e esse atraso que da o peso.
#   Onde ele esta em cada tick quem diz e YoyoModel.flight. Aqui mora so o corpo.

pendurar((-5.2, 12.6, -1.6), (.10, -.45, .89))
# Nestes clipes as pernas nao sao do golpe: ficam na guarda, andando ou correndo. Nunca tire os golpes daqui.
# skill5, skill6, skill7, swing, flip, ride, plunge e crash mexem o corpo inteiro: neles ele esta parado, pendurado ou montado.
UPPER = set("""hit1 hit2 hit3 sleep return skill1 skill1_awake gust gust_awake skill2 skill2_awake up up_awake skill3 skill3_awake held tug hurl
plant swap hook""".split())


def legs(front, back, spread=3, turn=0):
    return dict(right_leg=((front, turn, spread), (0, 0, 0)), left_leg=((back, turn, -spread), (0, 0, 0)))


# ---------------------------------------------------------------- a guarda do caderno: folgado, cotovelo alto, o yo-yo pendurado, a outra mao na cintura
POCKET = ("t", -7.4, 13.4, -1.2)                  # mao esquerda na cintura
FREE = ("t", -11, 20, 6)                          # mao esquerda solta, equilibrando
STICK = (-.35, .82, -.45)
GUARD = P(root=((0, 0, 0), (0, -.4, 0)), body=((-3, 24, 3), (0, 0, .5)), head=((1, -21, -4), (0, 0, 0)), r=(8.4, 21.2, -7.6), sword=STICK, l=POCKET, **legs(13, -15, 4, 12))
LOW = GUARD.but(root=((0, 0, 0), (0, -2.2, 1)), body=((14, 26, 2), (0, 0, 0)), head=((-10, -22, -2), (0, 0, 0)), r=(8.6, 18.2, -8.4), l=("t", -8, 14, -4),
                right_leg=((38, 10, 4), (0, 0, -2)), left_leg=((-38, 10, -4), (0, 0, 2)))
STAND = P(root=((0, 0, 0), (0, 0, 0)), body=((0, 0, 0), (0, 0, 0)), head=((0, 0, 0), (0, 0, 0)), r=(6.4, 12.7, -.8), l=(-6.4, 12.7, -.8), sword=(-.1, -.6, -1), **legs(0, 0, 1.5))


def at(p, x=0, y=0, z=0, **k):
    """A mesma pose com a mao direita um pouco mais para la."""
    r = p["r"]
    q = (r[0], r[1] + x, r[2] + y, r[3] + z) if r[0] == "t" else (r[0] + x, r[1] + y, r[2] + z)
    return p.but(r=q, **k)


def tilt(p, lean=0, turn=0, roll=0, drop=0):
    """O tronco acompanha: a mao nunca se mexe sozinha."""
    (a, b, c), o = p["body"]
    (h, i, j), q = p["head"]
    x, y = p["root"]
    return p.but(body=((a + lean, b + turn, c + roll), o), head=((h - lean * .7, i - turn * .8, j - roll * .6), q), root=(x, (y[0], y[1] - drop, y[2])))


def other(p):
    """A mesma pose com a outra perna na frente. O jogo usa a que combina com o ultimo passo."""
    (a, x), (b, y) = p["right_leg"], p["left_leg"]
    return p.but(right_leg=((b[0], a[1], a[2]), y), left_leg=((a[0], b[1], b[2]), x))


def play(p, flip=lambda q: q, k=1.0):
    """Parado ele brinca: a mao sobe um tiquinho, solta o yo-yo, espera ele dormir e puxa. As horas sao as de slack() em YoyoModel."""
    return [(0, flip(p)), (.55, flip(tilt(at(p, 0, .5 * k), -1, 1))), (.84, flip(tilt(at(p, .2, 2.6 * k, .6), -3, 3))), (.99, flip(tilt(at(p, 0, -3.0 * k, -.8), 4, -3, 0, .3)), "o"), (1.34, flip(tilt(at(p, 0, -1.4 * k), 2, -1, 0, .2))),
            (1.95, flip(tilt(at(p, 0, -2.0 * k), 3, -1, 0, .3))), (2.16, flip(tilt(at(p, .2, 3.0 * k, .8), -4, 4)), "o"), (2.62, flip(tilt(at(p, 0, .4 * k), 0, 1))), (2.74, flip(tilt(at(p, 0, -1.0 * k), 1.5, 0, 0, .15)), "o"), (3.2, flip(p))]


clip("idle", 3.2, play(GUARD), loop=True)
clip("idle2", 3.2, play(GUARD, other), loop=True)
clip("idle_crouch", 3.2, play(LOW, k=.6), loop=True)
clip("idle_crouch2", 3.2, play(LOW, other, .6), loop=True)

# ---------------------------------------------------------------- andar, correr, pular: as pernas sao as do mod
ARMS = dict(r=("t", 8.6, 16.8, -5.4), sword=STICK, l=("t", -8.2, 13.2, -1.0))
moving("walk", ARMS, sway=(.4, 1.1, 2.0), lean=(1, 10, 1), keep=.7)
moving("walk_left", ARMS, sway=(0, .6, .7), lean=(1, 12, 2), keep=.7)
moving("walk_right", ARMS, sway=(0, .6, .7), lean=(1, 12, -2), keep=.7)
moving("walk_back", ARMS, sway=(0, .6, .8), lean=(-4, 12, 0), keep=.7)
moving("walk_crouch", dict(ARMS, r=("t", 8.4, 15.6, -6)), sway=(0, .3, .4), lean=(4, 14, 0))
# Correndo o braco vai para tras e o yo-yo voa atras dele.
moving("run", dict(r=("t", 11.0, 15.5, 6.5), sword=((.35, .1, 1), (0, 1, .1)), l=("t", -9.5, 17, -5)), sway=(.4, 1.0, 2.4), lean=(11, 2, 0))
AIR = dict(r=("t", 10.5, 27, -4), sword=(.2, .9, -.4), l=("t", -12, 23, 2))
moving("jump", AIR)
moving("fall", AIR)
moving("fall_loop", dict(AIR, l=("t", -12.5, 26, 1)), sway=(.5, .8, .5))
LAND = dict(r=("t", 9, 14.5, -6), sword=(-.1, .5, -1), l=("t", -10, 15, 4))
moving("fall_ground", LAND)
moving("fall_ground_walk_transition", LAND)

# Defesa: a linha esticada entre as duas maos, na frente do rosto.
BLOCK = GUARD.but(body=((-6, 14, 0), (0, 0, .6)), head=((5, -12, 0), (0, 0, 0)), r=(7.6, 26.0, -9), l=(-6.6, 19.0, -9.4), sword=((-.90, -.42, -.05), (0, .2, -1)), root=((0, 0, 0), (0, -1.3, 1)))
clip("defend_start", .25, [(0, GUARD), (.25, BLOCK, "o")])
clip("defend_loop", 3, [(0, BLOCK), (1.5, BLOCK.but(r=(7.4, 25.5, -9.2), l=(-6.4, 18.6, -9.4))), (3, BLOCK)], loop=True)

# ---------------------------------------------------------------- pecas
WIDE_R = GUARD.but(body=((-7, -46, 7), (0, 0, 1.0)), head=((5, 40, -5), (0, 0, 0)), r=(15.5, 21, 4.5), sword=((.8, .5, .3), UP), l=("t", -6, 20, -9))                 # puxou a linha para tras, na direita
WIDE_L = GUARD.but(body=((-5, 60, -8), (0, 0, .8)), head=((2, -53, 6), (0, 0, 0)), r=(-7.5, 22.5, -6.5), sword=((-.8, .4, .5), UP), l=("t", -10, 16, 6))               # cruzou o peito, na esquerda
CROSS = GUARD.but(body=((8, 12, 0), (0, 0, -.8)), head=((-4, -10, 0), (0, 0, 0)), r=(4, 20.5, -15.5), sword=((-.1, .1, -1), UP), l=FREE, stretch=5.5)
OUT_L = GUARD.but(body=((14, 62, -9), (-.3, 0, -1.2)), head=((-8, -54, 6), (0, 0, 0)), r=(-9.5, 18.5, -7.5), sword=((-.95, -.1, .2), UP), l=("t", -11, 20, 8), stretch=4.5)   # o braco ja acabou e o yo-yo ainda vem
OUT_R = GUARD.but(body=((12, -50, 9), (.4, 0, -1.2)), head=((-7, 45, -6), (0, 0, 0)), r=(16.8, 19.0, -2), sword=((.95, -.05, -.1), UP), l=("t", -10, 20, -4), stretch=4.5)
SNATCH = GUARD.but(body=((-10, 34, 5), (0, 0, 1.0)), head=((7, -30, -5), (0, 0, 0)), r=(10.5, 18.5, 2.5), sword=STICK, l=("t", -11, 17, -5))                            # o tranco que traz ele de volta
CATCH = GUARD.but(body=((4, 20, 1), (0, 0, 0)), head=((-3, -18, -2), (0, 0, 0)), r=(7.8, 19.4, -8.6))                                                                  # a mao cede com o peso da chegada
OVER = GUARD.but(body=((-20, -12, 5), (0, 0, 1.6)), head=((11, 10, -3), (0, 0, 0)), r=(8.5, 33.5, 2.5), sword=((0, .8, .6), UP), l=("t", -9, 24, -8), stretch=4)
SHOOT = GUARD.but(body=((22, 44, -5), (0, 0, -2.6)), head=((-18, -38, 5), (0, 0, 0)), r=(1.5, 21.0, -22.5), sword=((0, .02, -1), UP), l=("t", -12, 21, 9), stretch=7)
YANK = GUARD.but(body=((-16, -24, 7), (0, 0, 2.0)), head=((11, 21, -5), (0, 0, 0)), r=(12.5, 17.0, 7.0), sword=STICK, l=("t", -8, 21, -11), stretch=4)                    # cotovelo la atras


def after(p, x=0, y=-.8, z=.6, lean=2, turn=3):
    """Um pouco mais adiante na mesma pose. Use para segurar o fim de um golpe: nada fica congelado."""
    return tilt(at(p, x, y, z), lean, turn if p["body"][0][1] > 0 else -turn)


# ---------------------------------------------------------------- o clique. Acertam em 0.15, 0.15 e 0.25, e o terceiro de novo em 0.50
clip("hit1", .75, [(0, GUARD), (.06, WIDE_R, "o"), (.10, CROSS, "l"), (.15, OUT_L, "o"), (.28, after(OUT_L, -.6)), (.36, SNATCH, "o"), (.45, CATCH, "s"), (.75, GUARD)])
clip("hit2", .80, [(0, GUARD), (.06, WIDE_L, "o"), (.10, CROSS, "l"), (.15, OUT_R, "o"), (.28, after(OUT_R, .6)), (.36, SNATCH, "o"), (.45, CATCH, "s"), (.80, GUARD)])
clip("hit3", 1.05, [(0, GUARD), (.05, tilt(at(GUARD, 2, -6, 3), 10, -14, 0, .6), "o"), (.11, OVER, "o"), (.15, OVER), (.20, SHOOT, "o"), (.42, after(SHOOT, 0, .4, .8, -2)), (.50, YANK, "o"), (.60, after(YANK, -1, .6, -1)), (.68, CATCH, "s"), (1.05, GUARD)])

# Botao apertado: ele dorme girando la na ponta. O braco segura, o corpo pende para tras e treme com o giro.
SPOOL = GUARD.but(body=((-6, 38, 4), (0, 0, 1.0)), head=((5, -33, -4), (0, 0, 0)), r=(4.0, 21.0, -16.5), sword=((0, .3, -1), UP), l=("t", -11, 18, 7), stretch=5)
hum = [(0, CROSS), (.16, SPOOL, "o")] + [(.16 + .1 * i, tilt(at(SPOOL, .35 * (-1) ** i, .25 * (i % 3 - 1), .4 * (i % 2)), -.5 * (i % 2), 1.2 * (-1) ** i)) for i in range(1, 29)] + [(3.05, SPOOL)]
clip("sleep", 3.05, hum)
clip("return", .70, [(0, SPOOL), (.05, after(SPOOL, 0, .4, -1.6, 6), "o"), (.14, YANK.but(body=((-22, -36, 9), (0, 0, 2.2)), head=((14, 32, -6), (0, 0, 0)), r=(14, 19, 8)), "o"), (.28, after(YANK, -1, .8)), (.38, CATCH, "o"), (.70, GUARD)])

# ---------------------------------------------------------------- 1: a helice. Um braco na frente, a outra mao firma o pulso
PROP = GUARD.but(body=((10, 26, -2), (0, 0, -.8)), head=((-7, -23, 2), (0, 0, 0)), r=(2.6, 21.5, -16), sword=((0, .1, -1), UP), l=(.2, 19.6, -12.0), stretch=5.5)
WIND = GUARD.but(body=((-10, 50, 4), (0, 0, 1.2)), head=((8, -44, -4), (0, 0, 0)), r=(9, 20, 5), sword=STICK, l=("t", -6, 21, -10))


def whirl(p, to, step=.10, force=1.0):
    out, i, t = [], 0, .25
    while t < to - 1e-6:
        w = i * 2.1
        out.append((round(t, 4), tilt(at(p, .9 * force * math.cos(w), .9 * force * math.sin(w), .3 * math.sin(w * 1.7)), .8 * math.sin(w), 1.6 * force * math.cos(w))))
        i, t = i + 1, t + step
    return out


clip("skill1", 3.0, [(0, GUARD), (.12, WIND, "o")] + whirl(PROP, 2.95) + [(3.0, PROP)])
BRACE = PROP.but(body=((17, 20, -2), (0, 0, -1.6)), head=((-13, -18, 2), (0, 0, 0)), r=(2.4, 20.6, -17), l=(-.8, 18.8, -14.5), root=((0, 0, 0), (0, -1, 0)), stretch=6)
clip("skill1_awake", 3.0, [(0, GUARD), (.12, WIND, "o")] + whirl(BRACE, 2.95, .10, 1.5) + [(3.0, BRACE)])
SPREAD_R = GUARD.but(body=((-8, -34, 8), (0, 0, .6)), head=((5, 30, -6), (0, 0, 0)), r=(16, 25, -3), sword=((.6, .8, 0), UP), l=("t", -12, 19, 2))
clip("gust", .60, [(0, PROP), (.10, after(PROP, -1.5, .5, 1.5, -3), "s"), (.20, SPREAD_R, "o"), (.32, after(SPREAD_R)), (.60, GUARD)])
PUSH = GUARD.but(body=((28, 6, 0), (0, 0, -3.0)), head=((-24, -5, 0), (0, 0, 0)), r=(4.6, 20.5, -20), sword=((0, .4, -1), UP), l=(-4.6, 20.5, -20), stretch=7)
clip("gust_awake", .90, [(0, BRACE), (.12, BRACE.but(body=((-14, 16, 0), (0, 0, 2.2)), head=((9, -14, 0), (0, 0, 0)), r=(5, 20, -4), l=(-5, 20, -4)), "s"), (.20, PUSH, "o"), (.48, after(PUSH, 0, .6, 1.2, -4)), (.90, GUARD)])

# ---------------------------------------------------------------- 2: o passeio. Joga para baixo e e arrastado como dono de cachorro grande. Depois o puxao para o ceu
DOWN = GUARD.but(body=((26, 16, -3), (0, 0, -1.4)), head=((-16, -14, 2), (0, 0, 0)), r=(7.0, 11.5, -13), sword=((0, -.5, -1), UP), l=FREE, stretch=5)
LEASH = GUARD.but(body=((-15, 30, 3), (0, 0, 2.2)), head=((12, -26, -3), (0, 0, 0)), r=(5.0, 17.5, -16), sword=((0, -.2, -1), UP), l=("t", -12, 21, 7), stretch=5.5)
BOTH = LEASH.but(body=((-19, 12, 0), (0, 0, 2.8)), head=((15, -10, 0), (0, 0, 0)), r=(3.2, 17.5, -15.5), l=(-1.8, 17.0, -13.5))


def tug(p, to, force):
    out, i, t = [], 0, .36
    while t < to - 1e-6:
        k = i % 2
        out.append((round(t, 4), tilt(at(p, .6 * (-1) ** i, .5 * k, -1.8 * force * k), 5 * force * k, 2.5 * (-1) ** i, 2 * (-1) ** i), "o" if k else "s"))
        i, t = i + 1, t + .12
    return out


clip("skill2", 1.20, [(0, GUARD), (.11, tilt(at(OVER, -1, -4, -3), 4), "o"), (.19, DOWN, "i"), (.27, LEASH, "s")] + tug(LEASH, 1.15, .8) + [(1.20, LEASH)])
clip("skill2_awake", 1.20, [(0, GUARD), (.11, tilt(at(OVER, -1, -4, -3), 4), "o"), (.19, DOWN, "i"), (.27, BOTH, "s")] + tug(BOTH, 1.15, 1.5) + [(1.20, BOTH)])
HEAVE = GUARD.but(body=((34, 10, 0), (0, 0, -1.0)), head=((-20, -8, 0), (0, 0, 0)), r=(4.0, 11.0, -12), sword=((0, -.3, -1), UP), l=(-3, 10.5, -11), stretch=5)
SKY = GUARD.but(body=((-24, 8, 3), (0, 0, 1.6)), head=((-4, -6, -2), (0, 0, 0)), r=(4.5, 35.5, -3), sword=((0, 1, 0), (0, 0, 1)), l=("t", -10, 31, -3), stretch=5.5, root=((0, 0, 0), (0, .6, 0)))
clip("up", .85, [(0, LEASH), (.12, HEAVE, "s"), (.20, SKY, "o"), (.38, after(SKY, 0, .4, .4, -2)), (.58, tilt(at(GUARD, 1, 4, 1), -6, 2), "s"), (.70, CATCH, "o"), (.85, GUARD)])
SKY2 = SKY.but(body=((-32, 4, 0), (0, 0, 2.2)), l=(-4.0, 34.5, -3), root=((0, 0, 0), (0, 1.2, 0)))
clip("up_awake", .95, [(0, BOTH), (.12, HEAVE, "s"), (.20, SKY2, "o"), (.48, after(SKY2, 0, .4, .6, -3)), (.66, tilt(at(GUARD, 1, 4, 1), -6, 2), "s"), (.78, CATCH, "o"), (.95, GUARD)])

# ---------------------------------------------------------------- 3: o laco. Roda em cima da cabeca, sai em 0.30, e quem foi pego e puxado ou jogado em 0.15
ROPE = GUARD.but(body=((-9, 6, 4), (0, 0, .6)), head=((4, -5, -4), (0, 0, 0)), r=(7.5, 33.5, -1), sword=((.2, .9, 0), UP), l=("t", -11, 19, -4), stretch=4)


def loops(p, to, big=1.0):
    return [(round(.07 + .045 * i, 4), tilt(at(p, 3.0 * big * math.cos(i * 1.6), .7 * math.sin(i * 3.2), 3.0 * big * math.sin(i * 1.6)), 2 * math.sin(i * 1.6), 5 * math.cos(i * 1.6), 3 * math.sin(i * 1.6)), "l") for i in range(5) if .07 + .045 * i < to]


CAST = SHOOT.but(body=((26, 36, -3), (0, 0, -2.8)), r=(2.5, 23.5, -21.5))
clip("skill3", 1.10, [(0, GUARD)] + loops(ROPE, .26) + [(.27, OVER, "s"), (.33, CAST, "o"), (.66, after(CAST, 0, -.4, 1.2, -3)), (.80, SNATCH, "o"), (1.10, GUARD)])
clip("skill3_awake", 1.10, [(0, GUARD)] + loops(tilt(ROPE, -3), .26, 1.5) + [(.27, tilt(OVER, -6), "s"), (.33, CAST, "o"), (.66, after(CAST, 0, -.4, 1.2, -3)), (.80, SNATCH, "o"), (1.10, GUARD)])
TAUT = GUARD.but(body=((-22, 18, 2), (0, 0, 2.6)), head=((17, -15, -2), (0, 0, 0)), r=(4.0, 20.5, -14.5), sword=((0, .1, -1), UP), l=(.6, 18.0, -9.0), stretch=5)
clip("held", 1.2, [(0, TAUT), (.2, tilt(at(TAUT, .5, .5, -1.0), 4, 3, 2), "o"), (.42, TAUT), (.62, tilt(at(TAUT, -.6, -.3, -1.4), 6, -3, -2), "o"), (.86, tilt(TAUT, -2)), (1.2, TAUT)], loop=True)
HAUL = GUARD.but(body=((-18, -64, 10), (0, 0, 2.4)), head=((12, 56, -7), (0, 0, 0)), r=(14, 17, 9), sword=STICK, l=(9, 16.5, 3), stretch=5.5)
clip("tug", .85, [(0, TAUT), (.09, tilt(at(TAUT, 0, .5, -3), 16, 8), "s"), (.16, HAUL, "o"), (.40, after(HAUL, -.5, .6, -.5)), (.60, tilt(GUARD, -4, -12), "s"), (.85, GUARD)])
FLING = GUARD.but(body=((36, 28, -4), (0, 0, -3.0)), head=((-28, -24, 4), (0, 0, 0)), r=(2.0, 17.0, -21), sword=((0, -.3, -1), UP), l=(-5, 15.5, -17), stretch=7)
clip("hurl", .90, [(0, TAUT), (.09, OVER.but(l=(0, 32, 1)), "s"), (.15, FLING, "o"), (.42, after(FLING, 0, -.6, 1)), (.64, CATCH, "s"), (.90, GUARD)])

# ---------------------------------------------------------------- 4: bastoes, linha, balanco e salto
DART = GUARD.but(body=((16, 42, -4), (0, 0, -2.0)), head=((-12, -37, 4), (0, 0, 0)), r=(2.0, 22.5, -21), sword=((0, .05, -1), UP), l=FREE, stretch=7)
EAR = GUARD.but(body=((-10, -26, 4), (0, 0, 1.2)), head=((6, 23, -3), (0, 0, 0)), r=(10.5, 27.5, 1.5), sword=((-.1, .05, -1), UP), l=("t", -5, 22, -11))
clip("plant", .55, [(0, GUARD), (.055, EAR, "o"), (.10, DART, "o"), (.20, after(DART)), (.32, tilt(at(GUARD, 2, -5, 5), 0, -8), "s"), (.55, GUARD)])
clip("swap", .60, [(0, GUARD), (.10, GUARD.but(r=(-3.5, 14.5, -6.5), body=((8, 40, -2), (0, 0, 0)), head=((2, -30, 0), (0, 0, 0))), "o"), (.17, GUARD.but(r=(-3.2, 14.2, -6.3), body=((9, 41, -2), (0, 0, 0)), head=((2, -30, 0), (0, 0, 0)))), (.32, at(GUARD, 2, 5, -1), "o"), (.60, GUARD)])
REACH = GUARD.but(body=((-12, 30, 2), (0, 0, .8)), head=((-8, -26, 0), (0, 0, 0)), r=("t", 4, 36.5, -8), sword=((0, .8, -.6), UP), l=("t", -11, 18, 5), stretch=6)
clip("hook", .5, [(0, GUARD), (.06, SNATCH, "o"), (.13, REACH, "o"), (.5, after(REACH, 0, .3, .2, -2))])
# Pendurado. O corpo todo vira junto com a linha no Java; aqui ele so respira, abre uma mao e deixa as pernas para tras.
HANG = P(root=((0, 0, 0), (0, 0, 0)), body=((-9, 16, 4), (0, 0, 0)), head=((-4, -12, -4), (0, 0, 0)), r=("t", 2.2, 36.5, -2.5), sword=((0, 1, -.1), (0, 0, 1)), l=("t", -14, 22, 3), stretch=6, right_leg=((44, 0, 6), (0, 1.5, -1)), left_leg=((-22, 0, -5), (0, 0, 0)))
HANG2 = HANG.but(body=((5, 10, -3), (0, 0, 0)), head=((-10, -8, 3), (0, 0, 0)), l=("t", -13, 27, 0), right_leg=((58, 0, 7), (0, 2, -2)), left_leg=((-34, 0, -6), (0, 0, .5)))
clip("swing", 1.6, [(0, HANG), (.8, HANG2), (1.6, HANG)], loop=True)
TUCK = P(root=((0, 0, 0), (0, 0, 0)), body=((24, 0, 0), (0, 0, 0)), head=((16, 0, 0), (0, 0, 0)), r=("t", 7, 15, -9), sword=((.1, .2, -1), UP), l=("t", -7, 15, -9), right_leg=((84, 0, 3), (0, 3, -2)), left_leg=((66, 0, -3), (0, 2, -1)))
SPREAD = P(root=((0, 0, 0), (0, 0, 0)), body=((-10, 16, 0), (0, 0, 0)), head=((5, -12, 0), (0, 0, 0)), r=("t", 13, 28, -3), sword=((.5, .8, -.3), UP), l=("t", -14, 25, 0), right_leg=((36, 0, 6), (0, 2, 0)), left_leg=((-28, 0, -6), (0, 0, 0)))


def spin(a, b, turns=(-360, 0, 0)):
    """O corpo inteiro roda entre dois instantes."""
    return lambda t, s: s.__setitem__("root", (s["root"][0] + np.array(turns, float) * ease(max(0, min(1, (t - a) / (b - a))), "s"), s["root"][1]))


# Largou a barra: duas voltas com um parafuso no meio, e abre.
clip("flip", 1.3, [(0, HANG2), (.10, TUCK, "o"), (.62, TUCK), (.80, SPREAD, "o"), (1.3, SPREAD.but(body=((-5, 20, 0), (0, 0, 0))))], over=spin(.04, .78, (-720, 360, 0)))
clip("leap", 1.4, [(0, LOW), (.10, SPREAD.but(r=("t", 8, 33, -4), l=("t", -8, 32, -4)), "o"), (.28, TUCK), (.62, TUCK), (.82, SPREAD, "o"), (1.4, SPREAD.but(body=((-5, 20, 0), (0, 0, 0))))], over=spin(.14, .78))
# Mergulho: joelho na frente, o yo-yo erguido, e tudo desce junto.
DIVE = P(root=((-14, 0, 0), (0, 0, 0)), body=((-16, -20, 6), (0, 0, 0)), head=((20, 17, -4), (0, 0, 0)), r=("t", 8, 35, 2), sword=(0, .9, .4), l=("t", -11, 20, -9), stretch=5, right_leg=((70, 0, 4), (0, 2, -2)), left_leg=((-26, 0, -4), (0, 0, 1)))
clip("dive", .6, [(0, SPREAD), (.12, DIVE, "s"), (.6, DIVE.but(body=((-20, -24, 7), (0, 0, 0))))])
STUCK = LOW.but(r=(5, 6.5, -12.5), sword=(0, -.8, -.6), l=("t", -13, 24, 7), body=((42, 24, -4), (0, 0, 0)), head=((-26, -18, 3), (0, 0, 0)), root=((0, 0, 0), (0, -4.2, 0)), stretch=5.5)
clip("dive_land", .7, [(0, STUCK), (.12, tilt(STUCK, 3, 0, 0, .5), "o"), (.28, STUCK), (.52, at(GUARD, 1, 4, 0), "s"), (.7, GUARD)])

# ---------------------------------------------------------------- 5: a Lua de Linha. Joga para o ceu em 0.35, puxa o ceu para baixo em 1.30, segura a lua moendo e arranca em 2.30
DIP = GUARD.but(body=((36, 14, -3), (0, 0, -.6)), head=((-20, -11, 2), (0, 0, 0)), r=(6, 7.5, -8), sword=((0, -1, -.3), (0, 0, -1)), l=("t", -11, 20, 8), root=((0, 0, 0), (0, -3.4, 0)), stretch=5, right_leg=((42, 8, 5), (0, 0, -2)), left_leg=((-38, 8, -5), (0, 0, 2)))
TOSS = SKY.but(body=((-30, 6, 4), (0, 0, 2.0)), head=((-18, -4, -3), (0, 0, 0)), r=(5, 37.5, -4), root=((0, 0, 0), (0, 2.2, 0)), **legs(8, -22, 3, 8))
GAZE = GUARD.but(body=((-14, 10, 3), (0, 0, 1.0)), head=((-30, -6, -3), (0, 0, 0)), r=(5.5, 33, -6), sword=((0, 1, 0), (0, 0, 1)), l=("t", -12, 21, 3), stretch=5, **legs(16, -18, 5, 10))
GRAB = GAZE.but(body=((-22, 2, 0), (0, 0, 1.6)), head=((-26, -2, 0), (0, 0, 0)), r=(3.5, 37, -4), l=(-2.5, 35.5, -4), root=((0, 0, 0), (0, 1.4, 0)), stretch=6)
SLAM = GUARD.but(body=((48, 6, 0), (0, 0, -3.0)), head=((-34, -5, 0), (0, 0, 0)), r=(4.0, 9.5, -15), sword=((0, -.6, -1), UP), l=(-3.5, 9.0, -14), root=((0, 0, 0), (0, -4.4, 0)), stretch=7, right_leg=((52, 6, 8), (0, 0, -2)), left_leg=((-48, 6, -8), (0, 0, 2)))
HOLD = TAUT.but(body=((-30, 10, 0), (0, 0, 1.2)), head=((24, -8, 0), (0, 0, 0)), r=(3.2, 19.5, -14.5), l=(-2.6, 18.5, -13), root=((0, 0, 0), (0, -2.8, 2)), stretch=6, right_leg=((40, 6, 7), (0, .4, 0)), left_leg=((-4, 6, -7), (0, 0, .6)))
RIP = GUARD.but(body=((-26, -58, 10), (0, 0, 2.6)), head=((18, 50, -7), (0, 0, 0)), r=(17, 25, 6), sword=((.7, .7, .3), UP), l=("t", -14, 24, -4), root=((0, 0, 0), (0, -.6, 1)), stretch=5.5, **legs(24, -26, 7, 10))
grind = [(round(1.58 + .08 * i, 3), tilt(at(HOLD, .7 * (-1) ** i, .5 * (i % 3 - 1), -.9 * (i % 2)), 3 * (i % 2), 2.4 * (-1) ** i, 1.5 * (-1) ** i)) for i in range(8)]
clip("skill5", 3.0, [(0, GUARD), (.15, DIP, "s"), (.32, TOSS, "o"), (.50, GAZE, "s"), (.90, after(GAZE, .5, .6, 0, -2)), (1.10, GRAB, "s"), (1.20, after(GRAB, 0, .6, .5, -3)), (1.30, SLAM, "i"), (1.44, tilt(SLAM, 3, 0, 0, .5), "o"), (1.56, HOLD, "s")] + grind
     + [(2.22, tilt(at(HOLD, 0, 0, -2.4), 14, 6), "s"), (2.32, RIP, "o"), (2.62, after(RIP)), (2.80, CATCH, "s"), (3.0, GUARD)])
# 6: o pe vira o eixo. Quem gira o corpo e o Java (stormTurn): aqui os bracos abrem, um sobe a cada corte, e no fim tudo vai para o alto em 2.30.
TOP = P(root=((0, 0, 0), (0, .8, 0)), body=((4, 20, 8), (0, 0, 0)), head=((-4, -16, -7), (0, 0, 0)), r=("t", 17, 22.5, -4), sword=((1, .1, -.2), UP), l=("t", -13, 24.5, 4), stretch=6, right_leg=((62, 0, 16), (0, 3, -2)), left_leg=((-3, 0, -1), (0, 0, 0)))
CROUCH = LOW.but(body=((30, -38, 5), (0, 0, 0)), head=((-18, 32, -3), (0, 0, 0)), r=(13.5, 13, 5), l=(-2, 15, -11), root=((0, 0, 0), (0, -3, 0)))
CROWN = TOP.but(body=((-18, 0, 0), (0, 0, 0)), head=((-16, 0, 0), (0, 0, 0)), r=("t", 3, 38, -2), l=("t", -3.5, 37, -2), root=((0, 0, 0), (0, 2.6, 0)), right_leg=((10, 0, 4), (0, 0, 0)), left_leg=((-10, 0, -4), (0, 0, 0)))
rise = [(round(.50 + .30 * i, 3), TOP.but(r=("t", 17 - .5 * i, 20.5 + 1.8 * i, -4), l=("t", -13, 26 - 1.0 * i, 4), body=((4 - i, 20, 8 - 2 * i), (0, 0, 0)))) for i in range(6)]
clip("skill6", 2.9, [(0, GUARD), (.22, CROUCH, "s"), (.38, TOP, "o")] + rise + [(2.20, CROUCH.but(body=((24, 0, 0), (0, 0, 0)), r=(8, 12, -6), l=(-8, 12, -6)), "s"), (2.31, CROWN, "o"), (2.58, CROWN.but(r=("t", 9, 36, -2), l=("t", -9, 35, -2))), (2.9, GUARD)])
# 7: assobia com dois dedos, o yo-yo sobe, o braco chama, e ele salta na hora em que o grifo passa por baixo em 1.30.
WHISTLE = GUARD.but(body=((-8, 10, 0), (0, 0, .8)), head=((-14, -6, 4), (0, 0, 0)), r=(6.5, 36, -4), sword=((0, 1, 0), (0, 0, 1)), l=(-1.2, 25.6, -6.4), stretch=5, **legs(10, -12, 3, 8))
CALLING = WHISTLE.but(body=((-16, -14, 4), (0, 0, 1.2)), head=((-22, 14, 0), (0, 0, 0)), l=("t", -13, 30, -2), r=(8.5, 37, -3))
SPRING = LOW.but(body=((34, 6, 0), (0, 0, 0)), head=((-24, -5, 0), (0, 0, 0)), r=(10, 12, 7), l=(-10, 12, 7), root=((0, 0, 0), (0, -4, 0)))
VAULT = P(root=((0, 0, 0), (0, 7, 0)), body=((10, 0, 0), (0, 0, 0)), head=((-6, 0, 0), (0, 0, 0)), r=("t", 9, 30, -6), sword=((0, 1, 0), (0, 0, 1)), l=("t", -9, 30, -6), right_leg=((40, 0, 34), (0, 1, 0)), left_leg=((40, 0, -34), (0, 1, 0)))
clip("skill7", 1.45, [(0, GUARD), (.14, WHISTLE, "s"), (.48, after(WHISTLE, 0, .8, .4, -2)), (.60, CALLING, "o"), (.98, after(CALLING, .6, .4, 0, -2)), (1.14, SPRING, "s"), (1.28, VAULT, "o"), (1.45, VAULT)])
# Montado: joelhos abertos, uma mao na redea, a outra roda o yo-yo. Java inclina o corpo junto com o grifo.
SIT = P(root=((0, 0, 0), (0, 0, 0)), body=((16, 4, 0), (0, 0, 0)), head=((-10, -3, 0), (0, 0, 0)), r=("t", 9.5, 30, -4), sword=((0, 1, 0), (0, 0, 1)), l=(-3.2, 15.5, -11.5), stretch=5, right_leg=((56, -6, 42), (.6, .6, 0)), left_leg=((56, 6, -42), (-.6, .6, 0)))
clip("ride", 1.0, [(0, SIT), (.25, tilt(at(SIT, 2, .8, -2), 2, 4)), (.5, tilt(at(SIT, 0, 0, -3.4), 4)), (.75, tilt(at(SIT, -2, .8, -1), 2, -4)), (1.0, SIT)], loop=True)
FLAT = SIT.but(body=((46, 0, 0), (0, 0, -2)), head=((-36, 0, 0), (0, 0, 0)), r=(4.5, 17, -15), l=(-4.5, 17, -15), stretch=6, right_leg=((26, -4, 36), (.6, 0, 2)), left_leg=((26, 4, -36), (-.6, 0, 2)))
clip("plunge", .8, [(0, FLAT), (.4, tilt(at(FLAT, .3, .4), 2)), (.8, FLAT)], loop=True)
HERO = LOW.but(r=(7, 4.5, -11), sword=(0, -.8, -.6), l=("t", -14, 25, 7), body=((40, 30, -6), (0, 0, 0)), head=((-8, -24, 4), (0, 0, 0)), root=((0, 0, 0), (0, -5.4, 0)), stretch=6, right_leg=((74, 10, 6), (0, 1, -2)), left_leg=((-58, 10, -6), (0, 0, 2)))
clip("crash", 1.15, [(0, FLAT.but(root=((0, 0, 0), (0, 3, 0)))), (.05, HERO, "i"), (.14, tilt(HERO, 4, 0, 0, .5), "o"), (.50, HERO.but(head=((-30, -24, 4), (0, 0, 0)))), (.82, SPREAD_R.but(root=((0, 0, 0), (0, -.4, 0))), "s"), (1.15, GUARD)])

# ---------------------------------------------------------------- guardar e sacar
_r, _o = world({})["waist"]
CABO = np.array(_o)
REST = P(root=((0, 0, 0), (0, 0, 0)), body=((3, 18, 0), (0, 0, 0)), head=((16, -6, 0), (0, 0, 0)), r=tuple(CABO + (.8, .4, -1.2)), sword=(-.3, -.4, -.8), l=("t", -9, 13.5, 2), stretch=7, line=True, **legs(13, -15, 4, 12))
PULL = REST.but(r=tuple(CABO + (3, 2.5, -5)), head=((8, -8, 0), (0, 0, 0)))
SHOWN = SPREAD_R.but(r=(13, 27, -6), body=((-5, -16, 4), (0, 0, 0)), head=((3, 14, -3), (0, 0, 0)))
FALLEN = GUARD.but(body=((12, 14, -2), (0, 0, 0)), head=((16, -10, 0), (0, 0, 0)), r=(9, 17.5, -8.5), l=("t", -8, 13, -1))

# ---------------------------------------------------------------- entradas (F simples, X comum, V despertar) e saidas. As horas do yo-yo estao em trick(), em YoyoModel
clip("enter_mode_simple", .9, [(0, STAND), (.22, REST, "o"), (.28, REST), (.35, SHOWN, "o"), (.42, FALLEN, "o"), (.56, FALLEN), (.64, tilt(at(GUARD, 0, 3, 1), -5, 3), "o"), (.72, CATCH, "o"), (.9, GUARD)])
# A apresentacao: acha o yo-yo no cinto sem olhar, joga, embala o berco com as duas maos, da a volta ao mundo e pega la em cima.
CRADLE = GUARD.but(body=((8, 6, 0), (0, 0, 0)), head=((20, -4, 6), (0, 0, 0)), r=(5.5, 24.5, -9.5), l=(-4.5, 23.5, -9.5), **legs(5, -6, 2.5, 6))
WORLD_A = GUARD.but(body=((-12, -30, 6), (0, 0, 1)), head=((6, 26, -4), (0, 0, 0)), r=(13, 17, 5), l=("t", -12, 20, -3), **legs(18, -20, 4, 10))
WORLD_B = SKY.but(r=(8, 35, -3), body=((-14, 4, 4), (0, 0, 1)), **legs(18, -20, 4, 10))
WORLD_C = SHOOT.but(r=(5, 22, -20), body=((16, 30, -3), (0, 0, -1.6)), **legs(18, -20, 4, 10))
POSE = GUARD.but(body=((-10, 30, 5), (0, 0, 1)), head=((3, -26, -7), (0, 0, 0)), r=(8.5, 30.5, -7), **legs(44, -8, 5, 10))
clip("enter_mode_common", 2.8, [(0, STAND), (.30, STAND.but(head=((-8, 14, 6), (0, 0, 0)), body=((-3, 8, 0), (0, 0, 0))), "s"), (.58, REST.but(head=((-4, 12, 5), (0, 0, 0))), "s"), (.74, REST.but(head=((-4, 12, 5), (0, 0, 0)))), (.84, SHOWN, "o"), (.92, FALLEN, "o"), (1.10, CRADLE, "s"),
                                (1.32, tilt(at(CRADLE, .4, .6), 0, 5, 3)), (1.54, tilt(at(CRADLE, -.4, .4), 0, -5, -3)), (1.72, tilt(at(CRADLE, 0, -1.5), 5), "s"), (1.84, WORLD_A, "o"), (1.98, WORLD_B, "l"), (2.10, WORLD_C, "l"), (2.24, tilt(WORLD_A, 4), "l"), (2.38, POSE, "o"), (2.44, tilt(at(POSE, 0, -2), 3), "o"), (2.62, POSE), (2.8, GUARD)])
clip("enter_mode_common2", 1.5, [(0, GUARD), (.12, tilt(at(GUARD, 0, 5, 2), -6, 4), "o"), (.20, FALLEN, "o"), (.42, tilt(FALLEN, 2, 4)), (.62, WORLD_A, "s"), (.76, WORLD_B, "l"), (.88, WORLD_C, "l"), (1.0, tilt(WORLD_A, 4), "l"), (1.13, POSE, "o"), (1.20, tilt(at(POSE, 0, -2), 3), "o"), (1.5, GUARD)])
# O despertar: a linha da voltas nele, ele encolhe dentro do casulo, treme, e abre os bracos como asas em 3.0 (impact em TIMING).
TWIRL = SKY.but(body=((-8, 10, 2), (0, 0, .4)), head=((-10, -8, 0), (0, 0, 0)), r=(5, 34.5, -3), l=("t", -9, 15, -6), **legs(4, -5, 2, 4))
WRAPPED = GUARD.but(body=((30, 0, 0), (0, 0, 0)), head=((32, 0, 0), (0, 0, 0)), r=(-4.5, 17.5, -7), sword=STICK, l=(4.5, 16.0, -7.5), root=((0, 0, 0), (0, -3.6, 1)), stretch=5, right_leg=((38, 0, 2), (0, 0, -2)), left_leg=((-34, 0, -2), (0, 0, 2)))
WINGS = GUARD.but(body=((-30, 0, 0), (0, 0, 2.0)), head=((-26, 0, 0), (0, 0, 0)), r=(17, 31, 5), sword=((.7, .7, .2), UP), l=(-17, 31, 5), root=((0, 0, 0), (0, 4.2, 0)), stretch=6, right_leg=((16, 0, 5), (0, 1, 0)), left_leg=((-22, 0, -5), (0, 0, 0)))
shiver = [(round(1.35 + .11 * i, 3), tilt(WRAPPED, 1.5 * (i % 2) + i * .5, 2.2 * (-1) ** i * (1 + i * .08), 1.4 * (-1) ** i)) for i in range(13)]
clip("enter_mode_full", 4.6, [(0, GUARD), (.38, TWIRL, "o"), (.80, tilt(TWIRL, 2, 8)), (1.20, WRAPPED, "s")] + shiver + [(2.88, tilt(WRAPPED, 8, 0, 0, 1.2), "s"), (3.0, WINGS, "o"), (3.30, tilt(WINGS, -3)), (3.70, WINGS.but(root=((0, 0, 0), (0, 2.0, 0)), r=(16, 27, 4), l=(-16, 27, 4)), "s"), (3.95, HERO.but(root=((0, 0, 0), (0, -3, 0)), body=((20, 20, -3), (0, 0, 0)), r=(9, 14, -8), right_leg=((44, 8, 5), (0, 0, -1)), left_leg=((-36, 8, -5), (0, 0, 1))), "i"), (4.18, CATCH, "s"), (4.6, GUARD)])
clip("exit_mode_simple", 1.0, [(0, GUARD), (.16, CATCH, "s"), (.36, PULL, "s"), (.50, REST, "s"), (.66, REST), (1.0, STAND)])
clip("exit_mode", 1.6, [(0, GUARD), (.14, tilt(at(GUARD, 0, 4, 1), -5, 3), "o"), (.24, FALLEN, "o"), (.44, FALLEN), (.54, tilt(at(GUARD, 0, 4, 1), -5, 3), "o"), (.66, CATCH, "o"), (.90, PULL, "s"), (1.06, REST, "s"), (1.22, REST), (1.6, STAND)])

# Segundos em que a arma troca de lugar. length = duracao do clipe.
#   draw  = daqui em diante o yo-yo esta na mao. sheath = ate aqui. impact = o estouro do despertar.
TIMING = {
    "enter_mode_simple": dict(length=.9, draw=.25), "enter_mode_common": dict(length=2.8, draw=.66), "enter_mode_common2": dict(length=1.5),
    "enter_mode_full": dict(length=4.6, impact=3.0), "exit_mode_simple": dict(length=1.0, sheath=.56), "exit_mode": dict(length=1.6, sheath=1.12),
}
for _nome in sorted(UPPER) + "leap dive dive_land swing flip skill5 skill6 skill7 ride plunge crash".split():
    TIMING.setdefault(_nome, dict(length=SAMPLES[_nome][0]))

# ---------------------------------------------------------------- primeira pessoa: um clipe fp_ para cada um dos de cima, com os MESMOS segundos
# F(mao direita, bastao, mao esquerda): x para a direita, y para cima, z para LONGE do olho. A tela vai mais ou menos de x -12 a 12 e y -9 a 9 em z 12.
AWAY = (-13, -13, 7)


def F(r, l=AWAY, sword=(-.30, .90, .30), **k):
    return P(body=((0, 0, 0), (0, -6.5, 4)), r=(r[0], 28 + r[1], 3 - r[2]), sword=((sword[0], sword[1], -sword[2]), k.get("edge", UP)), l=(l[0], 28 + l[1], 3 - l[2]), stretch=9)


def fp(name, length, keys, loop=False):
    clip("fp_" + name, length, keys, loop)


def go(p, x=0, y=0, z=0):
    r = p["r"]
    return p.but(r=(r[0] + x, r[1] + y, r[2] - z))


# A mao fica na direita, na altura do peito: o yo-yo cai dela, some embaixo da tela e volta.
FI = F((8.6, -3.6, 13.0))
fp("idle", 3.2, [(0, FI), (.55, go(FI, 0, .3)), (.84, go(FI, .1, 1.5)), (.99, go(FI, 0, -2.0), "o"), (1.34, go(FI, 0, -.9)), (1.95, go(FI, 0, -1.3)), (2.16, go(FI, .1, 1.8), "o"), (2.62, go(FI, 0, .2)), (2.74, go(FI, 0, -.8), "o"), (3.2, FI)], True)
fp("walk", .8333, [(0, FI), (.21, go(FI, .4, -.8)), (.42, FI), (.62, go(FI, -.4, -.8)), (.8333, FI)], True)
FR = F((10.4, -6.0, 11.5))
fp("run", .5833, [(0, FR), (.15, go(FR, .5, -1.1, -.6)), (.29, FR), (.44, go(FR, -.5, -1.1, .6)), (.5833, FR)], True)
FA = F((10.2, -2.6, 12), (-11, -8, 11))
FA2 = go(FA, .2, .6)
fp("jump", .6, [(0, FI), (.2, FA, "o"), (.6, FA)])
fp("fall", .6, [(0, FA), (.6, FA2)])
fp("fall_loop", 1.6, [(0, FA2), (.8, go(FA2, .2, .7)), (1.6, FA2)], True)
FB = F((8.0, -.6, 12), (-7.5, -5.6, 12), (-.95, -.3, .1))
fp("defend_start", .25, [(0, FI), (.25, FB, "o")])
fp("defend_loop", 3, [(0, FB), (1.5, go(FB, -.2, -.4)), (3, FB)], True)

VR, VL, VM = F((13.5, -4.4, 8.5), (-10, -9, 11)), F((-4.6, -3.6, 11)), F((4.5, -4.8, 14))
VOL, VOR = F((-6.2, -6.0, 12), (-11, -11, 9)), F((13.6, -6.0, 11.5))
VS, VC = F((11, -5.5, 8)), go(FI, -.5, -1.4, .3)
VO, VT = F((9.5, 2.0, 8.5), (-10, -6, 12)), F((4.0, -4.2, 18.5))
VY = F((13.5, -6.0, 5.5), (-7, -6, 12.5))


def slip(p, x=0, y=-.5, z=-.3):
    """Segura a pose escorregando um pouco."""
    return go(p, x, y, z)


fp("hit1", .75, [(0, FI), (.06, VR, "o"), (.10, VM, "l"), (.15, VOL, "o"), (.28, slip(VOL, -.3)), (.36, VS, "o"), (.45, VC, "s"), (.75, FI)])
fp("hit2", .80, [(0, FI), (.06, VL, "o"), (.10, VM, "l"), (.15, VOR, "o"), (.28, slip(VOR, .3)), (.36, VS, "o"), (.45, VC, "s"), (.80, FI)])
fp("hit3", 1.05, [(0, FI), (.05, go(FI, 1, -4, -2), "o"), (.11, VO, "o"), (.15, VO), (.20, VT, "o"), (.42, slip(VT, 0, .3, -.8)), (.50, VY, "o"), (.60, slip(VY, -.5)), (.68, VC, "s"), (1.05, FI)])
VH = F((5.0, -4.4, 15))
fp("sleep", 3.05, [(0, VM), (.16, VH, "o")] + [(.16 + .1 * i, go(VH, .22 * (-1) ** i, .16 * (i % 3 - 1), .2 * (i % 2))) for i in range(1, 29)] + [(3.05, VH)])
fp("return", .70, [(0, VH), (.05, go(VH, 0, .2, 1.2), "o"), (.14, VY, "o"), (.28, slip(VY, -.5)), (.38, VC, "o"), (.70, FI)])
VP = F((4.2, -5.0, 15.5), (-1.0, -7.6, 12))
VW = F((11, -5.0, 6), (-7, -6, 12))


def vwhirl(p, to, force=1.0):
    return [(round(.25 + .10 * i, 4), go(p, .55 * force * math.cos(i * 2.1), .55 * force * math.sin(i * 2.1), .2 * math.sin(i * 3.6))) for i in range(int((to - .25) / .10 - 1e-6) + 1)]


fp("skill1", 3.0, [(0, FI), (.12, VW, "o")] + vwhirl(VP, 2.9) + [(3.0, VP)])
VB = F((4.0, -5.4, 16), (-3.0, -6.8, 14))
fp("skill1_awake", 3.0, [(0, FI), (.12, VW, "o")] + vwhirl(VB, 2.9, 1.5) + [(3.0, VB)])
fp("gust", .60, [(0, VP), (.10, slip(VP, -1, .4, -1.2), "s"), (.20, VOR, "o"), (.32, slip(VOR)), (.60, FI)])
VPU = F((5.0, -4.6, 18), (-5.0, -4.6, 18))
fp("gust_awake", .90, [(0, VB), (.12, F((5.5, -5.2, 8), (-5.5, -5.2, 8)), "s"), (.20, VPU, "o"), (.48, slip(VPU, 0, .4, -.9)), (.90, FI)])
VD = F((6.0, -9.0, 14))
VLE, VBO = F((5.4, -6.0, 15)), F((4.0, -6.0, 15), (-2.4, -7.0, 13.5))


def vtug(p, force):
    return [(round(.36 + .12 * i, 4), go(p, .4 * (-1) ** i, .3 * (i % 2), 1.4 * force * (i % 2)), "o" if i % 2 else "s") for i in range(7)]


fp("skill2", 1.20, [(0, FI), (.11, go(VO, -1, -2, 1), "o"), (.19, VD, "i"), (.27, VLE, "s")] + vtug(VLE, .8) + [(1.20, VLE)])
fp("skill2_awake", 1.20, [(0, FI), (.11, go(VO, -1, -2, 1), "o"), (.19, VD, "i"), (.27, VBO, "s")] + vtug(VBO, 1.4) + [(1.20, VBO)])
VHE, VSK = F((5.0, -10, 12.5), (-4, -10.4, 12)), F((6.0, 3.6, 12), (-9, 1, 12))
fp("up", .85, [(0, VLE), (.12, VHE, "s"), (.20, VSK, "o"), (.38, slip(VSK, 0, .5)), (.58, go(FI, .5, 2), "s"), (.70, VC, "o"), (.85, FI)])
VSK2 = F((5.0, 3.8, 12.5), (-4.6, 3.4, 12.5))
fp("up_awake", .95, [(0, VBO), (.12, VHE, "s"), (.20, VSK2, "o"), (.48, slip(VSK2, 0, .5)), (.66, go(FI, .5, 2), "s"), (.78, VC, "o"), (.95, FI)])
VRO = F((8.5, 3.0, 11.5), (-11, -9, 11))
vloops = [(round(.07 + .045 * i, 4), go(VRO, 2.2 * math.cos(i * 1.6), .8 * math.sin(i * 1.6), 1.5 * math.sin(i * 1.6)), "l") for i in range(5) if .07 + .045 * i < .26]
for _n in ("skill3", "skill3_awake"):
    fp(_n, 1.10, [(0, FI)] + vloops + [(.27, VO, "s"), (.33, VT, "o"), (.66, slip(VT, 0, -.3, -1)), (.80, VS, "o"), (1.10, FI)])
VTA = F((4.6, -4.8, 14.5), (.4, -7.2, 11))
fp("held", 1.2, [(0, VTA), (.2, go(VTA, .3, .3, .8), "o"), (.42, VTA), (.62, go(VTA, -.4, -.2, 1.1), "o"), (.86, VTA), (1.2, VTA)], True)
fp("tug", .85, [(0, VTA), (.09, go(VTA, 0, .4, 2.4), "s"), (.16, F((13.5, -6.5, 5), (7.5, -7.5, 8)), "o"), (.40, F((13.2, -6.2, 5.4), (7.3, -7.2, 8.4))), (.60, go(FI, 1, -1, -1), "s"), (.85, FI)])
fp("hurl", .90, [(0, VTA), (.09, VO, "s"), (.15, F((3.5, -6.5, 18), (-4, -8, 15)), "o"), (.42, F((3.5, -7.1, 17.2), (-4, -8.5, 14.5))), (.64, VC, "s"), (.90, FI)])
VDA, VEA = F((4.0, -3.0, 18), sword=(0, .05, 1)), F((11.5, .5, 8), (-7, -5, 12.5), sword=(-.1, .05, 1))
fp("plant", .55, [(0, FI), (.055, VEA, "o"), (.10, VDA, "o"), (.20, slip(VDA)), (.32, go(FI, 1.5, -5, -3), "s"), (.55, FI)])
fp("swap", .60, [(0, FI), (.10, F((1.0, -11, 9)), "o"), (.17, F((1.0, -11.2, 9))), (.32, go(FI, .5, 2), "o"), (.60, FI)])
VRE = F((6.5, 2.6, 15.5), (-11, -9, 11))
fp("hook", .5, [(0, FI), (.06, VS, "o"), (.13, VRE, "o"), (.5, slip(VRE, 0, .3))])
VHA = F((5.5, 4.6, 12.5), (-12, -6, 11))
fp("swing", 1.6, [(0, VHA), (.8, go(VHA, .4, .4, .3)), (1.6, VHA)], True)
VTU = F((9.5, -9.5, 11), (-9, -10, 11))
fp("flip", 1.3, [(0, VHA), (.10, VTU, "o"), (.62, VTU), (.80, FA, "o"), (1.3, FA)])
fp("leap", 1.4, [(0, go(FI, 0, -6, -2)), (.10, F((9.5, 1.5, 11.5), (-9, .5, 11.5)), "o"), (.28, VTU), (.62, VTU), (.82, FA, "o"), (1.4, FA)])
VDI, VSD = F((9.0, 3.0, 10), (-10, -7, 12)), F((5.0, -9.5, 14), (-12, -7, 9))
fp("dive", .6, [(0, FA), (.12, VDI, "s"), (.6, VDI)])
fp("dive_land", .7, [(0, VSD), (.12, slip(VSD)), (.28, VSD), (.52, go(FI, .5, 2), "s"), (.7, FI)])
VDP, VSL, VHO, VRI = F((6.0, -11, 12), (-11, -8, 9)), F((4.5, -8.6, 15), (-3.5, -9, 14)), F((4.0, -5.0, 15), (-2.8, -5.8, 13.8)), F((14, -.5, 8), (-13, -2, 9))
fp("skill5", 3.0, [(0, FI), (.15, VDP, "s"), (.32, F((5.5, 5.0, 12), (-11, -8, 11)), "o"), (.50, F((6.5, 2.2, 12), (-11, -8, 11)), "s"), (.90, F((6.8, 2.8, 12), (-11, -8, 11))), (1.10, VSK2, "s"), (1.20, slip(VSK2, 0, .6)), (1.30, VSL, "i"), (1.44, slip(VSL), "o"), (1.56, VHO, "s")]
   + [(round(1.58 + .08 * i, 3), go(VHO, .5 * (-1) ** i, .35 * (i % 3 - 1), .6 * (i % 2))) for i in range(8)] + [(2.22, go(VHO, 0, 0, 1.8), "s"), (2.32, VRI, "o"), (2.62, slip(VRI)), (2.80, VC, "s"), (3.0, FI)])
VTO = F((12.5, -3.0, 13), (-12.5, -3.0, 12))
fp("skill6", 2.9, [(0, FI), (.22, F((12, -8, 7), (-4, -8, 13)), "s"), (.38, VTO, "o")] + [(round(.50 + .30 * i, 3), F((12.5 - .3 * i, -3.0 + .8 * i, 13), (-12.5, -2.4 - .5 * i, 12))) for i in range(6)] + [(2.20, F((7.5, -9.5, 11), (-7.5, -9.5, 11)), "s"), (2.31, VSK2, "o"), (2.58, F((10, 3, 12), (-10, 3, 12))), (2.9, FI)])
VWH = F((7.5, 4.0, 12), (-2.5, -5.8, 9))
fp("skill7", 1.45, [(0, FI), (.14, VWH, "s"), (.48, slip(VWH, 0, .5)), (.60, F((8.5, 4.6, 12), (-11, 1, 11)), "o"), (.98, F((8.8, 5.0, 12), (-11.2, 1.3, 11))), (1.14, F((11, -9, 8), (-11, -9, 8)), "s"), (1.28, F((8.5, 1, 12), (-8.5, 1, 12)), "o"), (1.45, F((8.5, 1, 12), (-8.5, 1, 12)))])
VRD = F((9.5, .5, 12), (-5.0, -7.6, 13.5))
fp("ride", 1.0, [(0, VRD), (.25, go(VRD, 1.2, .5, 1)), (.5, go(VRD, 0, 0, 1.8)), (.75, go(VRD, -1.2, .5, .6)), (1.0, VRD)], True)
VPL = F((5.5, -6.4, 15.5), (-5.5, -6.4, 15.5))
fp("plunge", .8, [(0, VPL), (.4, go(VPL, .2, .3)), (.8, VPL)], True)
fp("crash", 1.15, [(0, VPL), (.05, VSD, "i"), (.14, slip(VSD), "o"), (.50, VSD), (.82, VOR, "s"), (1.15, FI)])


def fn(k, down=0):
    return F((-2 - 6 * k, -9 - 4 * k - down, 10 - 2 * k))


fp("enter_mode_simple", .9, [(0, fn(1, 8)), (.22, fn(1), "o"), (.28, fn(1)), (.35, VOR, "o"), (.42, go(FI, 0, -3), "o"), (.56, go(FI, 0, -2.6)), (.64, go(FI, 0, 2), "o"), (.72, VC, "o"), (.9, FI)])
fp("exit_mode_simple", 1.0, [(0, FI), (.16, VC, "s"), (.36, fn(0), "s"), (.50, fn(1), "s"), (.66, fn(1)), (1.0, fn(1, 10))])
fp("exit_mode", 1.6, [(0, FI), (.14, go(FI, 0, 2), "o"), (.24, go(FI, 0, -3), "o"), (.44, go(FI, 0, -2.6)), (.54, go(FI, 0, 2), "o"), (.66, VC, "o"), (.90, fn(0), "s"), (1.06, fn(1), "s"), (1.22, fn(1)), (1.6, fn(1, 10))])
