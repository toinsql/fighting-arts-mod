# Poses do estilo Pistolas. Quem le: tools/estilos/animar.py. Depois de mudar qualquer coisa aqui, rode:
#     python tools/estilos/animar.py pistolas
#     python tools/estilos/ver_poses.py pistolas
#
# Uma arma em cada mao. sword = para onde aponta o cano da direita, sheath = o da esquerda (o nome vem do motor, aqui nao ha bainha).
# Medidas em unidades: 16 = um bloco. O lutador olha para -z, x positivo e a direita dele, y e a altura (pe 0, cintura 12, ombro 22, olhos 28).
# G(mao direita, cano direito, mao esquerda, cano esquerdo). Com "t" na frente o ponto gira junto com o tronco.
# body/head = ((inclina para frente, gira, tomba), (anda x, y, z)). Girar positivo leva o ombro DIREITO para frente.
#
# OS PRINCIPIOS AQUI
#   Antecipacao: a arma vai para tras ou para o lado antes de apontar. Tiro: o cano sobe num quadro (exagero) e volta devagar (peso).
#   Acao sobreposta: uma arma atira e a outra ja esta indo. Acao secundaria: giro no dedo, sopro na fumaca, cabeca que vira antes do corpo.
#   Arcos: as maos andam em curva em volta do peito. Silhueta: cada tecla tem uma pose que nenhuma outra tem.

UPPER = set("hit1 hit2 hit3 skill1 skill1_awake skill2 skill2_awake skill2b skill2b_awake skill3 skill3_awake skill3_end skill3_end_awake skill5 skill6 skill7 reload reload_perfect flair".split())
pendurar((6.3, 12.9, .6), (.06, -1, .16), (.05, .16, 1))

# ---------------------------------------------------------------- o motor so conhece uma arma: a esquerda entra aqui
_solve1, _stretched1, _gripped1 = solve, stretched, gripped


def solve(p, last):
    out = _solve1(p, last)
    # O cabo atravessa o punho e o cano fica em cima dele, entao nenhuma das duas escorrega para fora da mao.
    for item in ("right_item", "left_item"):
        if item in out:
            out[item] = (out[item][0], np.array([0, -.6, 0.0]))
    return out


def gripped(samples, at=0):
    _gripped1(samples, at)
    if all("left_item" in s for _, s in samples):
        for _, s in samples:
            s["left_item"] = samples[at][1]["left_item"]


def stretched(samples):
    """Os dois bracos esticam quando andam rapido."""
    for arm, s1 in (("right_arm", 1), ("left_arm", -1)):
        hands = []
        for _, s in samples:
            w = world({k: v for k, v in s.items() if ":" not in k})
            r, p = w[arm]
            tr, tp = w["torso"]
            hands.append(tr.T @ (p + r @ np.array([s1, -9, 0.0]) - tp))
        for i, (_, s) in enumerate(samples):
            fast = np.linalg.norm(hands[i] - hands[i - 1]) * FPS if i else 0
            y = 1 + .15 * min(1, max(0, fast - 90) / 330)
            s["scale:" + arm] = np.array([y ** -.5, y, y ** -.5])


def G(r, rd, l, ld, rup=UP, lup=UP, **k):
    return P(r=r, sword=(rd, rup), l=l, sheath=(ld, lup), **k)


def arms(p, r=None, rd=None, l=None, ld=None, rup=UP, lup=UP, **k):
    q = p.but(**k)
    if r is not None:
        q["r"] = r
    if rd is not None:
        q["sword"] = (rd, rup)
    if l is not None:
        q["l"] = l
    if ld is not None:
        q["sheath"] = (ld, lup)
    return q


def legs(front, back, spread=3, turn=0):
    return dict(right_leg=((front, turn, spread), (0, 0, 0)), left_leg=((back, turn, -spread), (0, 0, 0)))


def twirl(*spins):
    """Gira a arma no dedo. (mao, de, ate, voltas). Positivo = o cano desce primeiro. Acaba sempre no lugar."""
    def over(t, s):
        for hand, a, b, turns in spins:
            if a < t < b:
                item = "right_item" if hand == "r" else "left_item"
                r, x = s[item]
                s[item] = (np.array(r, float) + (-360 * turns * ease((t - a) / (b - a), "s"), 0, 0), x)
    return over


def shake(a, b, size, also=None):
    """Tremor que cresce: a forca que mal cabe no braco."""
    def over(t, s):
        if also:
            also(t, s)
        if a < t < b:
            k = size * (.35 + .65 * (t - a) / (b - a))
            for i, bone in enumerate(("right_arm", "left_arm", "body")):
                r, x = s[bone]
                w = math.sin(t * 97 + i * 2.1) * k * (.35 if bone == "body" else 1)
                s[bone] = (np.array(r, float) + (w, -w * .6, w * .4), x)
    return over


# ---------------------------------------------------------------- poses paradas. A guarda e a do caderno: uma arma erguida ao lado do rosto, a outra solta embaixo.
GUARD = G((9.6, 26.2, -6.2), (-.12, 1, -.16), (-9.2, 13.2, -3.2), (-.10, -.62, -1), rup=(0, .1, 1),
          root=((0, 0, 0), (0, -.4, 0)), body=((-3, 20, 2), (0, 0, .3)), head=((3, -17, -5), (0, 0, 0)), **legs(13, -17, 4, 12))
LOW = GUARD.but(root=((0, 0, 0), (0, -2.2, 1)), body=((14, 24, 0), (0, 0, 0)), head=((-10, -20, -4), (0, 0, 0)), r=(9.4, 23.6, -8), l=(-9.0, 11.6, -5),
                right_leg=((38, 10, 4), (0, 0, -2)), left_leg=((-38, 10, -4), (0, 0, 2)))
STAND = G((6.3, 12.9, .6), (.06, -1, .16), (-6.3, 12.9, .6), (-.06, -1, .16), rup=(.05, .16, 1), lup=(-.05, .16, 1),
          root=((0, 0, 0), (0, 0, 0)), body=((0, 0, 0), (0, 0, 0)), head=((0, 0, 0), (0, 0, 0)), **legs(0, 0, 1.5))


def breathe(p, d=.35):
    q = p.but(root=(p["root"][0], tuple(np.array(p["root"][1]) + (0, -d, 0))), r=tuple(np.array(p["r"], float) + (.2, -d * 1.8, .1)), l=tuple(np.array(p["l"], float) + (-.2, -d * 1.2, .2)))
    q["body"] = (tuple(np.array(p["body"][0], float) + (1.8, 1.4, 0)), p["body"][1])
    a, up = p["sword"]
    q["sword"] = ((a[0] - .05, a[1], a[2] - .10), up)
    return q


def other(p):
    (a, x), (b, y) = p["right_leg"], p["left_leg"]
    return p.but(right_leg=((b[0], a[1], a[2]), y), left_leg=((a[0], b[1], b[2]), x))


clip("idle", 3.2, [(0, GUARD), (1.6, breathe(GUARD)), (3.2, GUARD)], loop=True)
clip("idle2", 3.2, [(0, other(GUARD)), (1.6, other(breathe(GUARD))), (3.2, other(GUARD))], loop=True)
clip("idle_crouch", 3.2, [(0, LOW), (1.6, breathe(LOW, .25)), (3.2, LOW)], loop=True)
clip("idle_crouch2", 3.2, [(0, other(LOW)), (1.6, other(breathe(LOW, .25))), (3.2, other(LOW))], loop=True)

# ---------------------------------------------------------------- andar, correr, pular
ARMS = G(("t", 9.8, 23.4, -6.6), (-.10, 1, -.34), ("t", -9.4, 13.4, -2.4), (-.06, -.55, -1), rup=(0, .2, 1))
moving("walk", ARMS, sway=(.2, .6, 1.7), lean=(1, 8, 0), keep=.7)
moving("walk_left", ARMS, sway=(0, .4, .5), lean=(2, 12, 0), keep=.7)
moving("walk_right", ARMS, sway=(0, .4, .5), lean=(2, 12, 0), keep=.7)
moving("walk_back", ARMS, sway=(0, .4, .6), lean=(-3, 12, 0), keep=.7)
moving("walk_crouch", ARMS, sway=(0, .2, .4), lean=(4, 14, 0))
# Correndo as duas vao para tras e para baixo, como asas fechadas.
moving("run", G(("t", 9.6, 14.6, 6.2), (.34, -.62, .9), ("t", -9.6, 14.6, 6.2), (-.34, -.62, .9), rup=(0, 1, .4), lup=(0, 1, .4)), sway=(.3, .8, 2.0), lean=(11, 0, 0))
AIR = G(("t", 11.5, 23, -3), (.55, .45, -1), ("t", -11.5, 23, -3), (-.55, .45, -1))
moving("jump", AIR)
moving("fall", AIR)
moving("fall_loop", G(("t", 12, 25, -1), (.75, .55, -.8), ("t", -12, 25, -1), (-.75, .55, -.8)), sway=(.4, .6, .4))
LAND = G(("t", 9, 14, -6), (.15, -.3, -1), ("t", -9, 14, -4), (-.15, -.3, -1))
moving("fall_ground", LAND)
moving("fall_ground_walk_transition", LAND)

# Defesa: as duas cruzadas em X na frente do rosto, dorso do ferrolho para fora.
BLOCK = GUARD.but(body=((-4, 4, 0), (0, 0, 0)), head=((6, -2, 0), (0, 0, 0)), r=(-1.6, 22.6, -9.6), sword=((-.62, .78, -.05), (-.3, .2, -1)), l=(1.6, 22.4, -8.2), sheath=((.62, .78, -.05), (.3, .2, -1)), root=((0, 0, 0), (0, -1.2, 1)), stretch=5)
clip("defend_start", .25, [(0, GUARD), (.25, BLOCK, "o")])
clip("defend_loop", 3, [(0, BLOCK), (1.5, BLOCK.but(r=(-1.5, 22.2, -9.6), l=(1.5, 22.0, -8.2))), (3, BLOCK)], loop=True)

# ---------------------------------------------------------------- pecas dos tiros
CHEST = ("t", -4.6, 18.2, -6.4)          # a mao que espera, colada no peito, cano para cima
CHESTR = ("t", 4.6, 18.2, -6.4)
# direita apontada, esquerda esperando / o contrario
AR = G((3.0, 23.2, -15.2), (-.02, .02, -1), CHEST, (-.15, .95, -.5), root=((0, 0, 0), (0, -.4, 0)), body=((3, 46, 0), (0, 0, -.4)), head=((-2, -43, 0), (0, 0, 0)), stretch=5, **legs(13, -17, 4, 12))
AL = G(CHESTR, (.15, .95, -.5), (-3.0, 23.2, -15.2), (.02, .02, -1), root=((0, 0, 0), (0, -.4, 0)), body=((3, -46, 0), (0, 0, -.4)), head=((-2, 43, 0), (0, 0, 0)), stretch=5, **legs(13, -17, 4, 12))
KR = AR.but(r=(3.6, 27.4, -11.6), sword=((-.04, .78, -1), UP), body=((-7, 38, 2), (0, 0, .5)), head=((6, -35, 0), (0, 0, 0)))
KL = AL.but(l=(-3.6, 27.4, -11.6), sheath=((.04, .78, -1), UP), body=((-7, -38, -2), (0, 0, .5)), head=((6, 35, 0), (0, 0, 0)))
# As duas juntas, deitadas de lado: dorso com dorso.
AB = G((3.2, 22.4, -14.2), (-.06, .02, -1), (-3.2, 22.4, -14.2), (.06, .02, -1), rup=(-1, .35, 0), lup=(1, .35, 0), root=((0, 0, 0), (0, -.6, 0)), body=((8, 0, 0), (0, 0, -.9)), head=((-6, 0, 0), (0, 0, 0)), stretch=5, **legs(13, -17, 4, 12))
KB = AB.but(r=(7.6, 28.6, -9.4), sword=((.32, .95, -.75), (-.6, .6, .3)), l=(-7.6, 28.6, -9.4), sheath=((-.32, .95, -.75), (.6, .6, .3)), body=((-15, 0, 0), (0, 0, 1.2)), head=((11, 0, 0), (0, 0, 0)))
# Encolhidas antes do golpe grande, as duas no quadril direito.
COIL = G(("t", 8.4, 14.6, 1.2), (-.10, .10, -1), ("t", 2.8, 14.2, -6.2), (.15, .12, -1), root=((0, 0, 0), (0, -1.4, 0)), body=((12, -42, 4), (0, 0, .8)), head=((-6, 39, -2), (0, 0, 0)), stretch=6, **legs(13, -17, 4, 12))
# Uma em cima da outra, bracos esticados: um cano so.
JOIN = G((1.0, 24.6, -14.8), (-.01, .0, -1), (-1.0, 20.2, -14.2), (.01, .0, -1), lup=(1, .1, 0), root=((0, 0, 0), (0, -1.0, 0)), body=((11, 8, 0), (0, 0, -1.2)), head=((-9, -7, 0), (0, 0, 0)), stretch=6.5, **legs(13, -17, 4, 12))
BLOWN = G((6.6, 30.6, -4.6), (.16, 1, -.34), (-8.8, 25.4, -7.0), (-.40, .9, -.7), rup=(0, .3, 1), root=((0, 0, 0), (0, .2, 2.2)), body=((-24, 10, 3), (0, 0, 2.2)), head=((18, -8, 0), (0, 0, 0)), stretch=5, **legs(13, -17, 4, 12))
CROSS = G((-3.2, 20.6, -9.8), (-.78, .62, -.2), (3.2, 21.0, -8.6), (.78, .62, -.2), rup=(-.3, .2, -1), lup=(.3, .2, -1), root=((0, 0, 0), (0, -.8, 0)), body=((7, 0, 0), (0, 0, .2)), head=((9, 0, 0), (0, 0, 0)), stretch=5, **legs(13, -17, 4, 12))
WIDE = G((15.0, 24.6, -1.4), (1, .30, -.15), (-15.0, 24.6, -1.4), (-1, .30, -.15), root=((0, 0, 0), (0, .2, 0)), body=((-13, 0, 0), (0, 0, 1)), head=((9, 0, 0), (0, 0, 0)), stretch=4, **legs(13, -17, 4, 12))


def soft(p, dy=-.7, pitch=1.5):
    """A mesma pose escorregando um pouco: nada congela."""
    (x, y, z), at = p["body"]
    mv = lambda v: (v[0], v[1], v[2] + dy, v[3] + .3) if v[0] == "t" else (v[0], v[1] + dy, v[2] + .3)
    return p.but(body=((x + pitch, y + (1.5 if y > 0 else -1.5 if y < 0 else 0), z), at), r=mv(p["r"]), l=mv(p["l"]))


# ---------------------------------------------------------------- o clique: 1 direita, 2 esquerda, 3 as duas. Tiro em 0.10, 0.10 e 0.15 (BLOW_AT 2, 2, 3)
clip("hit1", .80, [(0, GUARD), (.05, arms(AR, r=(7, 24, -7), rd=(-.05, .5, -1)), "o"), (.10, AR, "o"), (.14, KR, "o"), (.30, AR, "s"), (.50, soft(AR)), (.80, GUARD)])
clip("hit2", .80, [(0, AR), (.05, arms(AL, l=(-7, 22, -8), ld=(.05, .4, -1)), "o"), (.10, AL, "o"), (.14, KL, "o"), (.30, AL, "s"), (.50, soft(AL)), (.80, GUARD)])
clip("hit3", 1.0, [(0, AL), (.09, CROSS, "o"), (.15, AB, "o"), (.20, KB, "o"), (.42, soft(KB, -2.4, 6), "s"), (.58, soft(AB, -3, 2), "s"), (1.0, GUARD)], over=twirl(("r", .46, .86, 1), ("l", .50, .88, 1)))

# ---------------------------------------------------------------- skills
# 1 Tiro duplo: encolhe no quadril, junta os canos, e o coice joga os bracos para cima. Tiro em 0.45.
clip("skill1", 1.35, [(0, GUARD), (.20, COIL, "o"), (.30, soft(COIL)), (.38, JOIN, "o"), (.45, soft(JOIN, -.3)), (.50, BLOWN, "o"), (.78, soft(BLOWN, -2, 5)), (1.05, arms(GUARD, l=(-9.6, 17, -6), ld=(-.1, .1, -1)), "s"), (1.35, GUARD)],
     over=shake(.38, .45, 4, twirl(("r", .80, 1.16, 2), ("l", .86, 1.20, 1))))
# Desperta: segura o feixe de 0.70 a 1.50 brigando com o coice, e a explosao o arremessa em 1.60.
HOLD = JOIN.but(body=((16, 8, 0), (0, 0, -1.8)), head=((-13, -7, 0), (0, 0, 0)), root=((0, 0, 0), (0, -1.6, 0)))
PUSHED = JOIN.but(r=(1.0, 24.8, -12.4), l=(-1.0, 19.8, -11.8), body=((5, 10, 0), (0, 0, .6)), head=((-3, -9, 0), (0, 0, 0)), root=((0, 0, 0), (0, -1.6, 1)))
clip("skill1_awake", 2.5, [(0, GUARD), (.24, COIL, "o"), (.46, soft(COIL, -1)), (.56, JOIN, "o"), (.68, HOLD), (.74, PUSHED, "o"), (1.05, HOLD), (1.35, PUSHED), (1.56, HOLD), (1.62, BLOWN, "o"), (1.95, soft(BLOWN, -2, 6)), (2.25, arms(GUARD, l=(-9.6, 17, -6), ld=(-.1, .1, -1)), "s"), (2.5, GUARD)],
     over=shake(.56, 1.60, 5, twirl(("r", 2.0, 2.36, 2), ("l", 2.04, 2.40, 2))))
# 2 Ricochete: a direita varre da direita para a esquerda soltando cinco balas (0.20 a 0.60), a esquerda espera nas costas.
FAR_R = AR.but(r=(14.6, 22.8, -6.4), sword=((.72, .02, -1), UP), body=((2, -14, 3), (0, 0, .4)), head=((-2, 10, 0), (0, 0, 0)), l=("t", -5, 15, 5.5), sheath=((-.2, -.9, .3), UP))
FAR_L = AR.but(r=(-6.6, 22.4, -11.4), sword=((-.80, .02, -1), UP), body=((7, 62, -5), (0, 0, -.6)), head=((-4, -56, 3), (0, 0, 0)), l=("t", -5, 15, 5.5), sheath=((-.2, -.9, .3), UP))
MID = AR.but(r=(4.4, 23.0, -15.0), l=("t", -5, 15, 5.5), sheath=((-.2, -.9, .3), UP))


def rattle(at, hand="r", size=15):
    """Um coice curto em cada tiro de uma serie."""
    def over(t, s):
        for a in at:
            k = max(0, 1 - (t - a) / .09) if t >= a - 1e-6 else 0
            for h in hand if k > 0 else "":
                item, arm = ("right_item", "right_arm") if h == "r" else ("left_item", "left_arm")
                r, x = s[item]
                s[item] = (np.array(r, float) + (size * k, 0, 0), x)
                r, x = s[arm]
                s[arm] = (np.array(r, float) + (size * .28 * k, 0, 0), x + np.array((0, 0, .9 * k)))
    return over


FAN = (.20, .30, .40, .50, .60)
clip("skill2", 1.15, [(0, GUARD), (.17, FAR_R, "o"), (.38, MID, "l"), (.62, FAR_L, "l"), (.80, soft(FAR_L)), (1.15, GUARD)], over=rattle(FAN))
# Segundo aperto: a esquerda sai por baixo do braco direito, e ele nem olha. Tiro em 0.20.
NOLOOK = G((6.5, 27.2, -7.5), (-.3, 1, -.1), (3.4, 19.6, -12.2), (.02, .03, -1), rup=(0, .1, 1), lup=(1, .1, 0), root=((0, 0, 0), (0, -.8, 0)), body=((5, 34, -4), (0, 0, 0)), head=((8, 42, 6), (0, 0, 0)), stretch=6, **legs(13, -17, 4, 12))
clip("skill2b", 1.0, [(0, GUARD), (.13, arms(NOLOOK, l=(-3, 17, -7), ld=(.2, -.2, -1)), "o"), (.20, NOLOOK, "o"), (.25, arms(NOLOOK, l=(3.6, 23.6, -9.4), ld=(.05, .7, -1), lup=(1, .1, 0)), "o"), (.52, soft(NOLOOK)), (1.0, GUARD)], over=twirl(("l", .55, .92, 2)))
# Desperta: tres camadas, direita, esquerda e as duas abrindo do meio. As moedas sobem no primeiro gesto.
MFAR_L = AL.but(l=(-14.6, 23.4, -6.4), sheath=((-.72, .05, -1), UP), body=((1, 16, -3), (0, 0, .4)), head=((-2, -12, 0), (0, 0, 0)))
MFAR_R = AL.but(l=(6.6, 23.4, -11.4), sheath=((.80, .05, -1), UP), body=((5, -60, 5), (0, 0, -.6)), head=((-4, 54, -3), (0, 0, 0)))
OPEN = WIDE.but(r=(12.2, 22.8, -9.0), sword=((.72, .0, -1), UP), l=(-12.2, 22.8, -9.0), sheath=((-.72, .0, -1), UP), body=((6, 0, 0), (0, 0, -.6)), head=((-4, 0, 0), (0, 0, 0)))
clip("skill2_awake", 1.5, [(0, GUARD), (.12, arms(FAR_R, l=("t", -7, 29, -7), ld=(-.1, 1, -.1)), "o"), (.19, FAR_R, "o"), (.42, FAR_L, "l"), (.46, MFAR_L, "o"), (.67, MFAR_R, "l"), (.70, CROSS, "o"), (.92, OPEN, "l"), (1.10, soft(OPEN)), (1.5, GUARD)],
     over=lambda t, s: (rattle((.20, .25, .30, .35, .40, .70, .75, .80, .85, .90))(t, s), rattle((.45, .50, .55, .60, .65, .70, .75, .80, .85, .90), "l")(t, s)))
# Nas moedas: direita, esquerda e as duas cruzadas, tudo para o alto. Tiros em 0.15, 0.30 e 0.45.
UPR = G((6.5, 32.0, -6.4), (.05, 1, -.75), CHEST, (-.15, .95, -.5), rup=(0, .6, 1), root=((0, 0, 0), (0, -.4, 0)), body=((-14, 26, 0), (0, 0, .8)), head=((-8, -20, 0), (0, 0, 0)), stretch=5, **legs(13, -17, 4, 12))
UPL = G(CHESTR, (.15, .95, -.5), (-6.5, 32.0, -6.4), (-.05, 1, -.75), lup=(0, .6, 1), root=((0, 0, 0), (0, -.4, 0)), body=((-14, -26, 0), (0, 0, .8)), head=((-8, 20, 0), (0, 0, 0)), stretch=5, **legs(13, -17, 4, 12))
UPB = G((-2.4, 32.4, -6.4), (-.42, 1, -.6), (2.4, 32.0, -5.0), (.42, 1, -.6), rup=(0, .6, 1), lup=(0, .6, 1), root=((0, 0, 0), (0, .2, 0)), body=((-17, 0, 0), (0, 0, 1)), head=((-12, 0, 0), (0, 0, 0)), stretch=6, **legs(13, -17, 4, 12))
clip("skill2b_awake", 1.25, [(0, GUARD), (.13, UPR, "o"), (.20, soft(UPR, -2, -3), "o"), (.28, UPL, "o"), (.35, soft(UPL, -2, -3), "o"), (.43, UPB, "o"), (.50, soft(UPB, -2.5, -5), "o"), (.85, CROSS.but(head=((20, 0, 0), (0, 0, 0))), "s"), (1.25, GUARD)],
     over=lambda t, s: (rattle((.15, .45), "r", 26)(t, s), rattle((.30, .45), "l", 26)(t, s)))

# 3 Mini uzi: a direita gira, cresce, e ele varre de um lado para o outro. Uma bala a cada 0.10 a partir de 0.30. A esquerda segura o pulso.
UZI = G((3.4, 20.6, -12.6), (0, 0, -1), (-.2, 18.4, -12.0), (-.9, .5, -.4), root=((0, 0, 0), (0, -1.2, 0)), body=((13, 24, 0), (0, 0, -.8)), head=((-10, -22, 0), (0, 0, 0)), stretch=6, **legs(13, -17, 4, 12))
UZI_L = UZI.but(r=(1.6, 20.8, -12.8), body=((12, 34, -2), (0, 0, -.8)), head=((-9, -31, 3), (0, 0, 0)))
UZI_R = UZI.but(r=(5.2, 20.5, -12.2), body=((12, 14, 3), (0, 0, -.8)), head=((-9, -13, -3), (0, 0, 0)))
SHOTS = tuple(.30 + i * .1 for i in range(31))
sweep = [(.28 + i * .5, (UZI_L, UZI_R)[i % 2]) for i in range(7)]
clip("skill3", 3.6, [(0, GUARD), (.14, arms(GUARD, r=(9, 20, -9), rd=(0, .5, -1)), "s"), (.24, UZI, "o")] + sweep + [(3.6, UZI)], over=lambda t, s: (twirl(("r", .04, .24, 1))(t, s), rattle(SHOTS, "r", 7)(t, s)))
# Acabou: ergue o cano e sopra a fumaca.
BLOW = G((4.2, 27.6, -8.6), (-.12, 1, -.25), (-9.2, 13.2, -3.2), (-.10, -.62, -1), rup=(0, .2, 1), root=((0, 0, 0), (0, -.2, 0)), body=((-2, 12, 3), (0, 0, 0)), head=((9, -14, -8), (0, 0, 0)), **legs(13, -17, 4, 12))
clip("skill3_end", 1.0, [(0, UZI), (.16, BLOW, "o"), (.34, BLOW.but(head=((15, -15, -10), (0, 0, -.6))), "s"), (.56, BLOW), (1.0, GUARD)], over=twirl(("r", .60, .92, 2)))
# Desperta: uma uzi em cada mao, abrindo e cruzando.
TWO = G((6.2, 20.8, -12.4), (.06, 0, -1), (-6.2, 20.8, -12.4), (-.06, 0, -1), root=((0, 0, 0), (0, -1.4, 0)), body=((14, 0, 0), (0, 0, -1)), head=((-11, 0, 0), (0, 0, 0)), stretch=5, **legs(13, -17, 4, 12))
TWO_O = TWO.but(r=(10.2, 21.4, -11.0), sword=((.20, 0, -1), (.3, 1, 0)), l=(-10.2, 21.4, -11.0), sheath=((-.20, 0, -1), (-.3, 1, 0)), body=((10, 9, 0), (0, 0, -.6)), head=((-8, -8, 0), (0, 0, 0)))
TWO_X = TWO.but(r=(-1.8, 22.6, -12.2), sword=((-.06, 0, -1), (-1, .5, 0)), l=(1.8, 19.4, -12.2), sheath=((.06, 0, -1), (1, .5, 0)), body=((15, -9, 0), (0, 0, -1)), head=((-12, 8, 0), (0, 0, 0)))
clip("skill3_awake", 3.6, [(0, GUARD), (.14, CROSS, "o"), (.24, TWO, "o")] + [(.5 + i * .45, (TWO_O, TWO_X)[i % 2]) for i in range(7)] + [(3.6, TWO)], over=lambda t, s: (twirl(("r", .04, .24, 1), ("l", .04, .24, 1))(t, s), rattle(SHOTS, "r", 7)(t, s), rattle(tuple(a + .05 for a in SHOTS), "l", 7)(t, s)))
# O bafo: cruza no peito e abre de uma vez em 0.20.
clip("skill3_end_awake", 1.1, [(0, TWO), (.15, CROSS.but(body=((22, 0, 0), (0, 0, -.6)), head=((18, 0, 0), (0, 0, 0))), "o"), (.20, WIDE, "o"), (.55, soft(WIDE, -1.6, 4)), (1.1, GUARD)], over=twirl(("r", .60, .98, 2), ("l", .62, 1.0, 2)))

# 4 Coice: aponta, atira em 0.10 e vai para tras num mortal, abrindo os bracos na queda.
KICK = G((3.4, 20.2, -13.6), (-.04, -.16, -1), (-3.4, 20.2, -13.6), (.04, -.16, -1), root=((0, 0, 0), (0, -1.2, 0)), body=((20, 0, 0), (0, 0, -1)), head=((-12, 0, 0), (0, 0, 0)), stretch=6, **legs(24, -20, 4))
TUCK = G(("t", 7.4, 15.4, -7), (.1, .1, -1), ("t", -7.4, 15.4, -7), (-.1, .1, -1), root=((0, 0, 0), (0, 0, 0)), body=((24, 0, 0), (0, 0, 0)), head=((14, 0, 0), (0, 0, 0)), right_leg=((80, 0, 3), (0, 3, -2)), left_leg=((62, 0, -3), (0, 2, -1)))
GLIDE = G(("t", 13.4, 24.4, -3.4), (.72, .02, -.9), ("t", -13.4, 24.4, -3.4), (-.72, .02, -.9), root=((0, 0, 0), (0, 0, 0)), body=((-10, 10, 0), (0, 0, 0)), head=((9, -8, 0), (0, 0, 0)), right_leg=((38, 0, 6), (0, 2, 0)), left_leg=((-24, 0, -6), (0, 0, 0)))
spin = lambda a, b, turns=1: (lambda t, s: s.__setitem__("root", (s["root"][0] + np.array([360 * turns * ease(max(0, min(1, (t - a) / (b - a))), "s"), 0, 0]), s["root"][1])))
clip("leap", 1.6, [(0, GUARD), (.08, KICK, "o"), (.10, KICK), (.15, KICK.but(r=(6.5, 27, -8), sword=((.1, .9, -.8), UP), l=(-6.5, 27, -8), sheath=((-.1, .9, -.8), UP), body=((-16, 0, 0), (0, 0, 1))), "o"), (.28, TUCK, "s"), (.50, TUCK), (.70, GLIDE, "o"), (1.6, GLIDE.but(body=((-7, 14, 0), (0, 0, 0)), r=("t", 13.2, 25.4, -3), l=("t", -13.2, 25.4, -3)))], over=spin(.14, .66))
clip("dive", .6, [(0, GLIDE), (.2, GLIDE.but(body=((12, 0, 0), (0, 0, 0)))), (.6, GLIDE)])
# Pouso em tres pontos: um joelho, uma mao com a arma no chao e a outra aberta para tras.
HERO = G((3.5, 7.0, -11.0), (-.2, -.5, -1), (-13.0, 21.0, 2.4), (-1, .5, .5), root=((0, 0, 0), (0, -5.0, 0)), body=((30, 20, 0), (0, 0, -.6)), head=((-24, -17, 0), (0, 0, 0)), stretch=6, right_leg=((74, 8, 5), (0, 2.0, -2)), left_leg=((-50, 6, -6), (0, 0, .8)))
clip("dive_land", .7, [(0, HERO.but(root=((0, 0, 0), (0, -5.8, 0)))), (.10, HERO, "o"), (.28, soft(HERO, .3, -2)), (.7, GUARD)])

# 5 Seis viboras: seis tiros, seis poses. Em 0.40, 0.55, 0.70, 0.85, 1.00 e 1.15. Depois ele da as costas e as balas explodem em 2.10.
UNDER = G((3.0, 19.4, -12.6), (-.1, 0, -1), (-2.0, 24.8, -11.0), (.1, 0, -1), lup=(1, .2, 0), root=((0, 0, 0), (0, -.8, 0)), body=((8, 30, 0), (0, 0, -.4)), head=((-5, -28, 0), (0, 0, 0)), stretch=6, **legs(13, -17, 4, 12))
OVERHEAD = G((3.6, 30.8, -9.6), (-.1, .18, -1), (-7.4, 15.6, -9.4), (.1, .05, -1), rup=(1, .2, 0), root=((0, 0, 0), (0, -1.2, 0)), body=((4, -20, 6), (0, 0, 0)), head=((-4, 18, -5), (0, 0, 0)), stretch=6, **legs(13, -17, 4, 12))
BACK = G((8.8, 14.8, 2.4), (.16, -1, .1), (-7.2, 17.4, -7.6), (.34, 1, .1), rup=(0, .1, 1), lup=(0, .1, 1), root=((0, 0, 0), (0, 0, 0)), body=((3, 62, -3), (0, 0, .4)), head=((12, 24, 6), (0, 0, 0)), **legs(13, -17, 4, 12))
clip("skill5", 2.9, [(0, GUARD), (.20, CROSS, "o"), (.32, soft(CROSS)), (.39, AR, "o"), (.45, soft(KR), "o"), (.54, AL, "o"), (.60, soft(KL), "o"), (.69, UNDER, "o"), (.84, OVERHEAD, "o"), (.99, FAR_L.but(l=(-3.4, 22, -13), sheath=((.1, 0, -1), UP)), "o"), (1.14, AB, "o"), (1.20, KB, "o"),
                     (1.45, soft(KB, -2, 4)), (1.72, BACK, "s"), (2.02, BACK.but(head=((16, 26, 7), (0, 0, 0)))), (2.10, BACK.but(body=((8, 64, -3), (0, 0, -.4)), head=((20, 28, 8), (0, 0, 0))), "o"), (2.45, BACK), (2.9, GUARD)],
     over=lambda t, s: (rattle((.40, .70, 1.0, 1.15), "r", 30)(t, s), rattle((.55, .85, 1.15), "l", 30)(t, s), twirl(("r", 1.40, 1.78, 2), ("l", 1.46, 1.84, 2))(t, s)))

# 6 Ninhada: as duas armas viram a boca de uma cobra, que abre e morde o ar. Tiro em 0.70. O aperto em 1.90: ele torce as duas como quem espreme.
MAW = G((1.6, 29.6, -10.6), (-.04, .30, -1), (-1.6, 15.4, -10.8), (.04, -.26, -1), lup=(0, -1, -.2), root=((0, 0, 0), (0, -.4, 0)), body=((-8, 6, 0), (0, 0, 1.0)), head=((5, -5, 0), (0, 0, 0)), stretch=6, **legs(13, -17, 4, 12))
BITE = G((1.2, 23.6, -15.0), (-.02, -.02, -1), (-1.2, 19.8, -15.0), (.02, .02, -1), lup=(0, -1, 0), root=((0, 0, 0), (0, -1.6, 0)), body=((20, 8, 0), (0, 0, -2)), head=((-16, -7, 0), (0, 0, 0)), stretch=7, **legs(13, -17, 4, 12))
WRING = G((-2.0, 23.2, -12.6), (-.55, .1, -1), (2.0, 20.2, -12.6), (.55, -.1, -1), rup=(1, .2, 0), lup=(-1, -.2, 0), root=((0, 0, 0), (0, -1.4, 0)), body=((16, -12, 6), (0, 0, -1)), head=((-12, 10, -4), (0, 0, 0)), stretch=7, **legs(13, -17, 4, 12))
clip("skill6", 2.7, [(0, GUARD), (.26, MAW, "o"), (.58, soft(MAW, .6, -4)), (.70, BITE, "i"), (.76, soft(BITE, 2.5, -14), "o"), (1.10, BITE), (1.55, soft(MAW, -4, 10), "s"), (1.90, WRING, "i"), (2.20, soft(WRING)), (2.7, GUARD)],
     over=shake(1.55, 1.95, 5, lambda t, s: (rattle((.70,), "rl", 34)(t, s), twirl(("r", 2.26, 2.60, 2))(t, s))))

# 7 Boiuna: joga as duas para o alto em 0.35, rege a cobra que sobe, pega em 1.20, mira em 1.55, treme ate 2.30 e dispara. O bote cai em 3.70.
TOSS0 = G((7.5, 12.6, -6.0), (.1, .1, -1), (-7.5, 12.6, -6.0), (-.1, .1, -1), root=((0, 0, 0), (0, -2.2, 0)), body=((22, 0, 0), (0, 0, -.6)), head=((4, 0, 0), (0, 0, 0)), stretch=4, **legs(13, -17, 4, 12))
TOSS1 = G((7.5, 33.0, -3.6), (.1, 1, -.1), (-7.5, 33.0, -3.6), (-.1, 1, -.1), rup=(0, .1, 1), lup=(0, .1, 1), root=((0, 0, 0), (0, .6, 0)), body=((-16, 0, 0), (0, 0, 1)), head=((-14, 0, 0), (0, 0, 0)), stretch=4, **legs(13, -17, 4, 12))
LEAD = WIDE.but(r=(13.0, 26.0, -5.0), sword=((.6, .9, -.2), UP), l=(-13.0, 26.0, -5.0), sheath=((-.6, .9, -.2), UP), body=((-10, 0, 0), (0, 0, .6)), head=((-6, 0, 0), (0, 0, 0)))
LEAD2 = LEAD.but(r=(12.0, 30.0, -4.0), l=(-12.0, 30.0, -4.0), body=((-15, 0, 0), (0, 0, 1)), head=((-12, 0, 0), (0, 0, 0)))
CATCH = CROSS.but(r=(-3.0, 27.0, -7.4), l=(3.0, 27.4, -6.2), body=((-4, 0, 0), (0, 0, .4)), head=((6, 0, 0), (0, 0, 0)))
LOCK = AB.but(r=(4.2, 21.6, -13.0), l=(-4.2, 21.6, -13.0), body=((14, 0, 0), (0, 0, -1.4)), head=((-10, 0, 0), (0, 0, 0)), root=((0, 0, 0), (0, -2.0, 0)), rup=UP, lup=UP)
clip("skill7", 4.3, [(0, GUARD), (.20, TOSS0, "s"), (.34, TOSS1, "o"), (.55, LEAD, "s"), (.95, LEAD2, "s"), (1.16, CATCH, "o"), (1.30, soft(CATCH)), (1.55, LOCK, "s"), (2.24, soft(LOCK, -.6, 3)), (2.30, LOCK), (2.36, KB.but(body=((-26, 0, 0), (0, 0, 2.4)), head=((20, 0, 0), (0, 0, 0))), "o"), (2.85, soft(KB, -3, 8)),
                     (3.25, CROSS, "s"), (3.62, CROSS.but(body=((-6, 0, 0), (0, 0, .6)))), (3.70, CROSS.but(body=((18, 0, 0), (0, 0, -1)), head=((16, 0, 0), (0, 0, 0)), r=(8.5, 13.0, -6), sword=((.2, -.9, -.6), UP), l=(-8.5, 13.0, -6), sheath=((-.2, -.9, -.6), UP)), "i"), (3.95, GUARD.but(r=(8.5, 14.0, -6), sword=((.1, -.7, -.9), UP))), (4.3, GUARD)],
     over=shake(1.55, 2.30, 6))

# Recarga: os pentes caem, as armas giram no dedo e batem na coxa. O brilho e de 0.50 a 0.75 (GLINT em Pistolas.java).
TIP = G((7.8, 21.0, -9.6), (-.35, .55, -1), (-7.8, 21.0, -9.6), (.35, .55, -1), rup=(-.9, .5, 0), lup=(.9, .5, 0), root=((0, 0, 0), (0, -.4, 0)), body=((0, 0, 0), (0, 0, 0)), head=((9, 0, 0), (0, 0, 0)), **legs(13, -17, 4, 12))
SPUN = G((9.4, 20.0, -8.6), (0, .2, -1), (-9.4, 20.0, -8.6), (0, .2, -1), root=((0, 0, 0), (0, -.2, 0)), body=((-4, 0, 0), (0, 0, .2)), head=((7, 0, 0), (0, 0, 0)), **legs(13, -17, 4, 12))
SLAP = G((7.6, 12.8, -4.4), (.0, .28, -1), (-7.6, 12.8, -4.4), (.0, .28, -1), root=((0, 0, 0), (0, -1.0, 0)), body=((9, 0, 0), (0, 0, -.3)), head=((-2, 0, 0), (0, 0, 0)), **legs(13, -17, 4, 12))
clip("reload", 1.3, [(0, AB), (.15, TIP, "o"), (.28, soft(TIP)), (.42, SPUN, "s"), (.78, soft(SPUN, .8)), (.90, SLAP, "i"), (.98, soft(SLAP, 1)), (1.3, GUARD, "o")], over=twirl(("r", .30, .80, 3), ("l", .34, .84, 3)))
# No ritmo: fecha em X na hora e abre apontando, com as balas ja dentro.
clip("reload_perfect", .75, [(0, SPUN), (.08, CROSS, "o"), (.20, soft(CROSS)), (.27, WIDE.but(r=(12, 25, -7), sword=((.5, .5, -1), UP), l=(-12, 25, -7), sheath=((-.5, .5, -1), UP)), "o"), (.45, soft(WIDE, -1)), (.75, GUARD)], over=twirl(("r", .28, .60, 2), ("l", .28, .60, 2)))
# Parado um tempo: gira a direita no dedo, joga de leve e pega.
clip("flair", 1.7, [(0, GUARD), (.25, arms(GUARD, r=(9.8, 20.0, -9.2), rd=(0, .1, -1), head=((9, -24, -8), (0, 0, 0))), "s"), (1.05, arms(GUARD, r=(9.6, 21.4, -9.0), rd=(0, .2, -1), head=((8, -22, -6), (0, 0, 0))), "s"), (1.30, arms(GUARD, r=(9.8, 27.4, -6.0), rd=(-.1, 1, -.1), rup=(0, .1, 1)), "b"), (1.7, GUARD)], over=twirl(("r", .22, 1.12, 5)))

# ---------------------------------------------------------------- entradas (F simples, X comum, V despertar) e saidas
HIPS = STAND.but(**legs(6, -8, 3, 6))
READY = STAND.but(r=(8.6, 15.0, -.6), l=(-8.6, 15.0, -.6), body=((6, 0, 0), (0, 0, 0)), head=((6, 0, 0), (0, 0, 0)), root=((0, 0, 0), (0, -.8, 0)), **legs(10, -12, 5, 6))        # as maos pairando sobre os coldres
PULL = G((7.8, 16.4, -3.4), (.05, -.5, -1), (-7.8, 16.4, -3.4), (-.05, -.5, -1), root=((0, 0, 0), (0, -.8, 0)), body=((4, 0, 0), (0, 0, 0)), head=((0, 0, 0), (0, 0, 0)), **legs(12, -14, 4, 8))
clip("enter_mode_simple", .9, [(0, STAND), (.22, HIPS, "o"), (.30, HIPS), (.38, PULL, "o"), (.60, SPUN, "s"), (.9, GUARD, "o")], over=twirl(("r", .36, .72, 2), ("l", .40, .76, 2)))
# Faroeste: cabeca baixa, as maos pairam, os dedos esperam. Saca em 1.32, gira, cruza, abre e fica pronto.
BOWED = STAND.but(body=((10, 0, 0), (0, 0, 0)), head=((26, 0, 0), (0, 0, 0)))
clip("enter_mode_common", 2.9, [(0, STAND), (.35, BOWED, "s"), (.60, BOWED), (.85, READY.but(head=((22, 0, 0), (0, 0, 0))), "s"), (1.10, READY.but(r=(8.9, 15.6, -.8), l=(-8.9, 15.6, -.8))), (1.22, READY.but(head=((-3, 0, 0), (0, 0, 0))), "o"), (1.30, HIPS.but(body=((8, 0, 0), (0, 0, 0))), "o"), (1.38, PULL, "o"), (1.50, AB, "o"), (1.66, soft(AB)),
                                (1.85, SPUN, "s"), (2.15, soft(SPUN)), (2.28, CROSS, "o"), (2.46, soft(CROSS)), (2.54, WIDE, "o"), (2.66, soft(WIDE)), (2.9, GUARD)], over=twirl(("r", 1.68, 2.20, 3), ("l", 1.72, 2.24, 3)))
clip("enter_mode_common2", 1.5, [(0, GUARD), (.22, SPUN, "s"), (.66, soft(SPUN)), (.80, CROSS, "o"), (1.00, soft(CROSS)), (1.08, WIDE, "o"), (1.25, soft(WIDE)), (1.5, GUARD)], over=twirl(("r", .20, .70, 3), ("l", .24, .74, 3)))
# Despertar: cruza as armas no peito e abaixa a cabeca; a cobra sobe enrolada nele; ele treme e abre tudo em 3.0. Termina com uma arma para a frente e a outra por cima da cabeca.
CALM = CROSS.but(r=(-3.4, 18.4, -8.0), l=(3.4, 18.8, -6.8), body=((10, 0, 0), (0, 0, 0)), head=((28, 0, 0), (0, 0, 0)), root=((0, 0, 0), (0, -1.0, 0)), **legs(5, -7, 3))
TIGHT = CALM.but(body=((24, 0, 0), (0, 0, -.4)), head=((34, 0, 0), (0, 0, 0)), root=((0, 0, 0), (0, -3.0, 0)), r=(-3.6, 16.6, -8.0), l=(3.6, 17.0, -6.8), right_leg=((34, 0, 4), (0, 0, -2)), left_leg=((-30, 0, -4), (0, 0, 2)))
BURST = WIDE.but(r=(14.6, 29.0, -1), sword=((.8, .8, -.2), UP), l=(-14.6, 29.0, -1), sheath=((-.8, .8, -.2), UP), body=((-26, 0, 0), (0, 0, 1)), head=((-24, 0, 0), (0, 0, 0)), root=((3, 0, 0), (0, .8, 0)), **legs(6, -16, 6))
VIPER = G((4.0, 31.0, -6.4), (-.35, -.10, -1), (-3.4, 21.6, -14.0), (.02, 0, -1), rup=(-.3, 1, 0), root=((0, 0, 0), (0, -1.6, 0)), body=((6, -24, 4), (0, 0, -.6)), head=((-2, 22, -3), (0, 0, 0)), stretch=6, right_leg=((-30, -8, 6), (0, 0, 1)), left_leg=((34, -8, -6), (0, 0, -1)))
clip("enter_mode_full", 4.5, [(0, GUARD), (.45, CALM, "s"), (1.10, soft(CALM, -.4)), (1.45, TIGHT, "s"), (2.80, TIGHT.but(body=((29, 0, 0), (0, 0, -.8)), root=((0, 0, 0), (0, -3.6, 0)))), (2.92, TIGHT.but(body=((33, 0, 0), (0, 0, -1)), root=((0, 0, 0), (0, -4.0, 0))), "i"), (3.0, BURST, "o"), (3.42, soft(BURST, -1.4, 5)), (3.62, VIPER, "o"), (4.10, soft(VIPER)), (4.5, GUARD)],
     over=shake(1.45, 2.95, 7, twirl(("l", 3.43, 3.58, 1))))
clip("exit_mode_simple", 1.1, [(0, GUARD), (.20, SPUN, "s"), (.52, soft(SPUN)), (.70, PULL, "s"), (.84, HIPS, "o"), (.94, HIPS), (1.1, STAND)], over=twirl(("r", .18, .58, 3), ("l", .22, .62, 3)))
# Sopra a fumaca das duas, gira e guarda.
PUFF = G((3.4, 26.8, -8.8), (-.10, 1, -.2), (-3.4, 26.8, -8.8), (.10, 1, -.2), rup=(0, .2, 1), lup=(0, .2, 1), root=((0, 0, 0), (0, 0, 0)), body=((2, 0, 0), (0, 0, 0)), head=((12, 0, 0), (0, 0, -.5)), **legs(9, -12, 3, 6))
clip("exit_mode", 1.9, [(0, GUARD), (.24, PUFF, "s"), (.52, PUFF.but(head=((17, 0, 0), (0, 0, -1)))), (.72, SPUN, "s"), (1.16, soft(SPUN)), (1.36, PULL, "s"), (1.50, HIPS, "o"), (1.62, HIPS), (1.9, STAND)], over=twirl(("r", .70, 1.24, 4), ("l", .74, 1.28, 4)))

# draw = daqui em diante as armas estao na mao. sheath = ate aqui. impact = o estouro do despertar.
TIMING = {
    "enter_mode_simple": dict(length=.9, draw=.30), "enter_mode_common": dict(length=2.9, draw=1.30), "enter_mode_common2": dict(length=1.5),
    "enter_mode_full": dict(length=4.5, impact=3.0), "exit_mode_simple": dict(length=1.1, sheath=.84), "exit_mode": dict(length=1.9, sheath=1.50),
}
for _nome in sorted(UPPER) + ["leap", "dive", "dive_land"]:
    TIMING.setdefault(_nome, dict(length=SAMPLES[_nome][0]))


# ---------------------------------------------------------------- primeira pessoa: x para a direita, y para cima, z para LONGE do olho
def F(r, rd, l, ld, rup=UP, lup=UP):
    fl = lambda v: (v[0], v[1], -v[2])
    return P(body=((0, 0, 0), (0, -6.5, 4)), r=(r[0], 28 + r[1], 3 - r[2]), sword=(fl(rd), fl(rup)), l=(l[0], 28 + l[1], 3 - l[2]), sheath=(fl(ld), fl(lup)), stretch=9)


def fp(name, length, keys, loop=False, over=None):
    clip("fp_" + name, length, keys, loop, over)


def M(r, rd, rup=UP):
    """As duas maos iguais, em espelho."""
    m = lambda v: (-v[0], v[1], v[2])
    return F(r, rd, m(r), m(rd), rup, m(rup))


def mv(p, dr=(0, 0, 0), dl=(0, 0, 0)):
    a = lambda v, d: (v[0] + d[0], v[1] + d[1], v[2] - d[2])
    return p.but(r=a(p["r"], dr), l=a(p["l"], dl))


def hands(a, b):
    """A direita de uma pose com a esquerda de outra."""
    return a.but(l=b["l"], sheath=b["sheath"])


# Parado: as duas baixas nos cantos, canos para a frente e um pouco para dentro.
FI = M((9.0, -8.4, 14.4), (-.16, .24, 1))
fp("idle", 3.2, [(0, FI), (1.6, mv(FI, (0, -.35, 0), (0, -.25, 0))), (3.2, FI)], True)
fp("walk", .8333, [(0, FI), (.21, mv(FI, (.4, -.7, -.2), (.4, -.2, .2))), (.42, FI), (.62, mv(FI, (-.4, -.2, .2), (-.4, -.7, -.2))), (.8333, FI)], True)
FR = M((10.2, -8.2, 11.6), (-.34, .78, .9), (-.5, .5, -1))
fp("run", .5833, [(0, FR), (.15, mv(FR, (.4, -1, -.6), (.4, .2, .5))), (.29, FR), (.44, mv(FR, (-.4, .2, .5), (-.4, -1, -.6))), (.5833, FR)], True)
FA = M((10.6, -6.6, 12), (-.06, .42, 1))
FA2 = mv(FA, (.3, .6, 0), (-.3, .6, 0))
fp("jump", .6, [(0, FI), (.2, FA, "o"), (.6, FA)])
fp("fall", .6, [(0, FA), (.6, FA2)])
fp("fall_loop", 1.6, [(0, FA2), (.8, mv(FA2, (.3, .5, 0), (-.3, .5, 0))), (1.6, FA2)], True)
FB = F((-3.0, -5.6, 12.5), (-.72, .74, .1), (3.0, -5.9, 11.2), (.72, .74, .1), (-.3, .2, 1), (.3, .2, 1))
fp("defend_start", .25, [(0, FI), (.25, FB, "o")])
fp("defend_loop", 3, [(0, FB), (1.5, mv(FB, (0, -.3, 0), (0, -.3, 0))), (3, FB)], True)

# Apontadas: o cano logo abaixo da mira, sem tapar o alvo.
VR = F((4.6, -5.6, 16.5), (-.10, .05, 1), (-9.0, -8.6, 10.5), (.1, .7, .8))
VRK = F((5.0, -2.6, 12.6), (-.08, .68, 1), (-9.2, -9.0, 10.3), (.1, .7, .8))
VL = F((9.0, -8.6, 10.5), (-.1, .7, .8), (-4.6, -5.6, 16.5), (.10, .05, 1))
VLK = F((9.2, -9.0, 10.3), (-.1, .7, .8), (-5.0, -2.6, 12.6), (.08, .68, 1))
VB = M((4.2, -5.6, 15.6), (-.07, .04, 1), (-1, .5, 0))
VBK = M((7.6, -1.6, 11.0), (.16, .95, .9), (-.6, .6, -.3))
VC = F((-2.6, -5.8, 13.0), (-.66, .74, .2), (2.6, -6.1, 11.8), (.66, .74, .2), (-.3, .2, 1), (.3, .2, 1))
VW = M((12.2, -5.6, 11.4), (.55, .42, 1))
VCOIL = F((10.6, -9.2, 7.6), (-.12, .12, 1), (4.6, -9.4, 11.0), (.05, .12, 1))
VJ = F((1.8, -5.3, 16.0), (-.05, .03, 1), (-.2, -8.4, 15.6), (.0, .06, 1), UP, (1, .1, 0))
VJK = F((7.4, .2, 10.0), (.12, 1, .5), (-7.0, -4.2, 12.0), (-.2, .85, .9), (0, .3, -1))


fp("hit1", .80, [(0, FI), (.05, mv(VR, (1.6, -1, -4)), "o"), (.10, VR, "o"), (.14, VRK, "o"), (.30, VR, "s"), (.50, mv(VR, (.2, -.5, 0))), (.80, FI)])
fp("hit2", .80, [(0, VR), (.05, mv(VL, (0, 0, 0), (-1.6, -1, -4)), "o"), (.10, VL, "o"), (.14, VLK, "o"), (.30, VL, "s"), (.50, mv(VL, (0, 0, 0), (-.2, -.5, 0))), (.80, FI)])
fp("hit3", 1.0, [(0, VL), (.09, VC, "o"), (.15, VB, "o"), (.20, VBK, "o"), (.42, mv(VBK, (0, -2, .6), (0, -2, .6))), (.58, mv(FI, (0, 1, 1), (0, 1, 1)), "s"), (1.0, FI)], over=twirl(("r", .46, .86, 1), ("l", .50, .88, 1)))
fp("skill1", 1.35, [(0, FI), (.20, VCOIL, "o"), (.30, mv(VCOIL, (0, -.4, 0), (0, -.4, 0))), (.38, VJ, "o"), (.45, mv(VJ, (0, 0, .5), (0, 0, .5))), (.50, VJK, "o"), (.78, mv(VJK, (.3, -2, 0), (-.3, -1.6, 0))), (1.05, mv(FI, (0, 1, 0), (0, 1, 0)), "s"), (1.35, FI)], over=shake(.38, .45, 3, twirl(("r", .80, 1.16, 2), ("l", .86, 1.20, 1))))
fp("skill1_awake", 2.5, [(0, FI), (.24, VCOIL, "o"), (.46, mv(VCOIL, (0, -.6, 0), (0, -.6, 0))), (.56, VJ, "o"), (.68, mv(VJ, (0, 0, .6), (0, 0, .6))), (.74, mv(VJ, (.2, .5, -2), (.2, .5, -2)), "o"), (1.05, VJ), (1.35, mv(VJ, (.1, .4, -1.8), (.1, .4, -1.8))), (1.56, VJ), (1.62, VJK, "o"), (1.95, mv(VJK, (.3, -2, 0), (-.3, -1.6, 0))), (2.25, mv(FI, (0, 1, 0), (0, 1, 0)), "s"), (2.5, FI)],
   over=shake(.56, 1.60, 3.4, twirl(("r", 2.0, 2.36, 2), ("l", 2.04, 2.40, 2))))
VFR = F((11.0, -5.8, 12.6), (.52, .05, 1), (-10, -11, 9), (.1, .7, .8))
VFL = F((-3.6, -5.8, 14.0), (-.62, .05, 1), (-11, -12, 8), (.1, .7, .8))
VFM = F((4.2, -5.7, 16.4), (-.05, .05, 1), (-10.5, -11.5, 8.5), (.1, .7, .8))
fp("skill2", 1.15, [(0, FI), (.17, VFR, "o"), (.38, VFM, "l"), (.62, VFL, "l"), (.80, mv(VFL, (-.3, -.5, 0))), (1.15, FI)], over=rattle(FAN, "r", 12))
VN = F((11.6, -7.2, 14.0), (-.2, 1, .1), (-2.6, -6.6, 15.8), (.05, .05, 1), (0, .2, -1), (1, .15, 0))
fp("skill2b", 1.0, [(0, FI), (.13, mv(VN, (0, 0, 0), (-4, -1.4, -5)), "o"), (.20, VN, "o"), (.25, VN.but(l=(-3.0, 24.0, -9.4), sheath=((0, .55, -1), (1, .15, 0))), "o"), (.52, mv(VN, (0, -.4, 0), (0, -.4, 0))), (1.0, FI)], over=twirl(("l", .55, .92, 2)))
WFL = F((10, -11, 9), (-.1, .7, .8), (-11.0, -5.8, 12.6), (-.52, .05, 1))
WFR = F((11, -12, 8), (-.1, .7, .8), (3.6, -5.8, 14.0), (.62, .05, 1))
VO = M((10.4, -5.8, 13.6), (.50, .05, 1))
fp("skill2_awake", 1.5, [(0, FI), (.12, hands(VFR, F((0, 0, 9), (0, 0, 1), (-7, -1.5, 12), (.1, 1, .2))), "o"), (.19, VFR, "o"), (.42, VFL, "l"), (.46, WFL, "o"), (.67, WFR, "l"), (.70, VC, "o"), (.92, VO, "l"), (1.10, mv(VO, (.3, -.6, 0), (-.3, -.6, 0))), (1.5, FI)],
   over=lambda t, s: (rattle((.20, .25, .30, .35, .40, .70, .75, .80, .85, .90), "r", 10)(t, s), rattle((.45, .50, .55, .60, .65, .70, .75, .80, .85, .90), "l", 10)(t, s)))
VUR = F((5.0, .2, 12.5), (-.08, .8, 1), (-9.0, -8.6, 10.5), (.1, .7, .8))
VUL = F((9.0, -8.6, 10.5), (-.1, .7, .8), (-5.0, .2, 12.5), (.08, .8, 1))
VUB = F((6.4, .2, 12.5), (-.3, .9, 1), (-6.4, .2, 12.5), (.3, .9, 1))
fp("skill2b_awake", 1.25, [(0, FI), (.13, VUR, "o"), (.20, mv(VUR, (0, -.8, -1.6)), "o"), (.28, VUL, "o"), (.35, mv(VUL, (0, 0, 0), (0, -.8, -1.6)), "o"), (.43, VUB, "o"), (.50, mv(VUB, (0, -1, -1.6), (0, -1, -1.6)), "o"), (.85, mv(VC, (0, -1, 0), (0, -1, 0)), "s"), (1.25, FI)],
   over=lambda t, s: (rattle((.15, .45), "r", 24)(t, s), rattle((.30, .45), "l", 24)(t, s)))
VZ = F((4.8, -6.6, 15.4), (-.10, .06, 1), (-1.2, -9.0, 14.6), (-.8, .5, .5))
fp("skill3", 3.6, [(0, FI), (.14, mv(FI, (0, 1.4, 1.5), (0, 0, 0)), "s"), (.24, VZ, "o")] + [(.5 + i * .5, mv(VZ, ((-.5, .5)[i % 2], (.2, -.1)[i % 2], 0), ((-.5, .5)[i % 2], 0, 0))) for i in range(6)] + [(3.6, VZ)], over=lambda t, s: (twirl(("r", .04, .24, 1))(t, s), rattle(SHOTS, "r", 5)(t, s)))
VPUFF = F((6.8, -7.4, 14.4), (-.14, 1, .30), (-9.6, -9.6, 11), (.12, .2, 1), (0, .2, -1))
fp("skill3_end", 1.0, [(0, VZ), (.16, VPUFF, "o"), (.34, mv(VPUFF, (-.6, .5, -.6))), (.56, VPUFF), (1.0, FI)], over=twirl(("r", .60, .92, 2)))
VT = M((6.4, -6.4, 15.0), (-.12, .05, 1))
fp("skill3_awake", 3.6, [(0, FI), (.14, VC, "o"), (.24, VT, "o")] + [(.5 + i * .45, M((8.0, -6.3, 14.4), (-.06, .05, 1), (.3, 1, 0)) if i % 2 == 0 else M((4.8, -6.5, 15.4), (-.12, .05, 1), (-.5, 1, 0))) for i in range(7)] + [(3.6, VT)],
   over=lambda t, s: (twirl(("r", .04, .24, 1), ("l", .04, .24, 1))(t, s), rattle(SHOTS, "r", 5)(t, s), rattle(tuple(a + .05 for a in SHOTS), "l", 5)(t, s)))
fp("skill3_end_awake", 1.1, [(0, VT), (.15, VC, "o"), (.20, VW, "o"), (.55, mv(VW, (.2, -1.2, 0), (-.2, -1.2, 0))), (1.1, FI)], over=twirl(("r", .60, .98, 2), ("l", .62, 1.0, 2)))
fp("leap", 1.6, [(0, FI), (.08, VB, "o"), (.10, VB), (.15, VBK, "o"), (.28, M((9.4, -10.5, 11.5), (-.1, .6, 1))), (.50, M((9.4, -10.5, 11.5), (-.1, .6, 1))), (.70, FA, "o"), (1.6, FA2)])
fp("dive", .6, [(0, FA), (.2, FA2), (.6, FA)])
fp("dive_land", .7, [(0, F((3.5, -11, 13), (-.1, -.3, 1), (-12, -8, 8), (-.6, .4, .6))), (.28, F((3.6, -10.4, 13), (-.1, -.2, 1), (-12, -7.6, 8), (-.6, .4, .6))), (.7, FI)])
VUN = F((3.2, -7.8, 15.0), (-.08, .05, 1), (-1.6, -4.4, 13.6), (.02, .05, 1), UP, (1, .2, 0))
VOV = F((4.0, -2.6, 13.5), (-.06, -.02, 1), (-6.8, -8.6, 14), (.1, .08, 1), (1, .2, 0))
VBACK = F((9.8, -10.0, 9.0), (.1, -.6, .6), (-7.6, -6.4, 11.4), (.3, 1, .2), (0, .5, 1), (0, .2, -1))
fp("skill5", 2.9, [(0, FI), (.20, VC, "o"), (.32, mv(VC, (0, -.4, 0), (0, -.4, 0))), (.39, VR, "o"), (.54, VL, "o"), (.69, VUN, "o"), (.84, VOV, "o"), (.99, hands(VFL, VL), "o"), (1.14, VB, "o"), (1.20, VBK, "o"), (1.45, mv(VBK, (0, -2.4, 0), (0, -2.4, 0))), (1.72, VBACK, "s"), (2.10, mv(VBACK, (0, -.5, 0), (0, -.6, 0))), (2.45, VBACK), (2.9, FI)],
   over=lambda t, s: (rattle((.40, .70, 1.0, 1.15), "r", 30)(t, s), rattle((.55, .85, 1.15), "l", 30)(t, s), twirl(("r", 1.40, 1.78, 2), ("l", 1.46, 1.84, 2))(t, s)))
VMAW = F((3.6, -3.0, 13.5), (-.10, .36, 1), (-1.6, -11.0, 13.0), (.03, -.16, 1), UP, (0, -1, .2))
VBITE = F((2.4, -5.8, 16.4), (-.04, .03, 1), (-.6, -8.4, 16.0), (.02, .07, 1), UP, (0, -1, 0))
VWR = F((-1.4, -5.4, 14.6), (-.48, .12, 1), (2.0, -8.0, 14.0), (.46, .02, 1), (1, .2, 0), (-1, -.2, 0))
fp("skill6", 2.7, [(0, FI), (.26, VMAW, "o"), (.58, mv(VMAW, (0, .5, -.5), (0, -.4, -.5))), (.70, VBITE, "i"), (.76, mv(VBITE, (.6, 2.6, -4), (-.4, 1.4, -3)), "o"), (1.10, VBITE), (1.55, mv(VMAW, (0, -3, 0), (0, 1, 0)), "s"), (1.90, VWR, "i"), (2.20, mv(VWR, (0, -.5, 0), (0, -.5, 0))), (2.7, FI)],
   over=shake(1.55, 1.95, 3.5, lambda t, s: (rattle((.70,), "rl", 34)(t, s), twirl(("r", 2.26, 2.60, 2))(t, s))))
VTOSS = M((7.6, -11.0, 12.0), (-.1, .1, 1))
VTOSS1 = M((7.6, 1.4, 11.5), (-.05, 1, .1), (0, .1, -1))
VLEAD = M((10.6, -2.6, 12.0), (.3, .9, .5))
fp("skill7", 4.3, [(0, FI), (.20, VTOSS, "s"), (.34, VTOSS1, "o"), (.55, VLEAD, "s"), (.95, mv(VLEAD, (-.4, 1.6, 0), (.4, 1.6, 0)), "s"), (1.16, mv(VC, (0, 2.4, 0), (0, 2.4, 0)), "o"), (1.30, mv(VC, (0, 2, 0), (0, 2, 0))), (1.55, M((5.4, -6.4, 15.0), (-.10, .05, 1)), "s"), (2.24, M((5.3, -6.8, 15.2), (-.10, .05, 1))), (2.30, M((5.4, -6.4, 15.2), (-.10, .05, 1))), (2.36, VBK, "o"), (2.85, mv(VBK, (0, -2.6, 0), (0, -2.6, 0))),
                   (3.25, VC, "s"), (3.62, mv(VC, (0, .5, 0), (0, .5, 0))), (3.70, M((8.8, -11.0, 12), (.05, -.3, 1)), "i"), (3.95, M((8.8, -10.0, 12), (0, .0, 1))), (4.3, FI)], over=shake(1.55, 2.30, 4))
VTIP = M((6.6, -5.8, 13.0), (-.36, .5, 1), (-.9, .5, 0))
VSPUN = M((7.8, -6.2, 13.4), (-.04, .2, 1))
VSLAP = M((7.6, -11.2, 12.0), (-.06, .3, 1))
fp("reload", 1.3, [(0, VB), (.15, VTIP, "o"), (.28, mv(VTIP, (0, -.5, 0), (0, -.5, 0))), (.42, VSPUN, "s"), (.78, mv(VSPUN, (0, .6, 0), (0, .6, 0))), (.90, VSLAP, "i"), (.98, mv(VSLAP, (0, .7, 0), (0, .7, 0))), (1.3, FI, "o")], over=twirl(("r", .30, .80, 3), ("l", .34, .84, 3)))
fp("reload_perfect", .75, [(0, VSPUN), (.08, VC, "o"), (.20, mv(VC, (0, -.4, 0), (0, -.4, 0))), (.27, VW, "o"), (.45, mv(VW, (0, -.8, 0), (0, -.8, 0))), (.75, FI)], over=twirl(("r", .28, .60, 2), ("l", .28, .60, 2)))
fp("flair", 1.7, [(0, FI), (.25, mv(FI, (-.8, 1.8, .6)), "s"), (1.05, mv(FI, (-.8, 2.2, .6)), "s"), (1.30, mv(FI, (-.4, 2.6, 0)), "b"), (1.7, FI)], over=twirl(("r", .22, 1.12, 5)))
VDOWN = M((9.6, -15.0, 8.5), (.05, -.9, .5))
VPULL = M((9.0, -10.5, 11.0), (-.05, -.35, 1))
fp("enter_mode_simple", .9, [(0, M((9.6, -19, 8), (.05, -.9, .5))), (.22, VDOWN, "o"), (.30, VDOWN), (.38, VPULL, "o"), (.60, VSPUN, "s"), (.9, FI, "o")], over=twirl(("r", .36, .72, 2), ("l", .40, .76, 2)))
fp("exit_mode_simple", 1.1, [(0, FI), (.20, VSPUN, "s"), (.52, mv(VSPUN, (0, -.5, 0), (0, -.5, 0))), (.70, VPULL, "s"), (.84, VDOWN, "o"), (.94, VDOWN), (1.1, M((9.6, -19, 8), (.05, -.9, .5)))], over=twirl(("r", .18, .58, 3), ("l", .22, .62, 3)))
VPUF2 = M((6.2, -6.6, 13.8), (-.10, 1, .25), (0, .2, -1))
fp("exit_mode", 1.9, [(0, FI), (.24, VPUF2, "s"), (.52, mv(VPUF2, (-.3, .4, -.5), (.3, .4, -.5))), (.72, VSPUN, "s"), (1.16, mv(VSPUN, (0, -.5, 0), (0, -.5, 0))), (1.36, VPULL, "s"), (1.50, VDOWN, "o"), (1.62, VDOWN), (1.9, M((9.6, -19, 8), (.05, -.9, .5)))], over=twirl(("r", .70, 1.24, 4), ("l", .74, 1.28, 4)))
