# Poses do estilo Saque. Quem le: tools/estilos/animar.py. Depois de mudar qualquer coisa aqui, rode:
#     python tools/estilos/animar.py saque
#     python tools/estilos/ver_poses.py saque
#
# A ESPADA MORA NA BAINHA. A mao esquerda segura a bainha o tempo todo e a direita segura o cabo.
#   guardada(...) = pose com a espada dentro da bainha. within: 1 = fechada, 0 = a ponta esta saindo pela boca.
#   sacada(...)   = pose com a lamina fora. A bainha continua na mao esquerda.
# Os tempos em que a lamina esta fora, encostada na boca ou guardada saem sozinhos das poses (relogio()), entao mudar um
# clipe nunca desencontra a espada da bainha.
#
# Medidas: 16 = um bloco. O lutador olha para -z. x positivo = direita dele. y = altura (pe 0, cintura 12, ombro 22).
# O golpe acontece no segundo = tick / 20 dos numeros de Saque.java. Se mudar um, mude o outro.

BAINHA = True
SEGUNDA_MAO[0] = 7.0
# Nestes clipes as pernas nao sao do golpe: ficam na guarda, andando ou correndo.
UPPER = set("hit1 hit2 hit3 skill1 skill1_awake".split())


def legs(front, back, spread=3, turn=0):
    return dict(right_leg=((front, turn, spread), (0, 0, 0)), left_leg=((back, turn, -spread), (0, 0, 0)))


# ---------------------------------------------------------------- relogio: quando a lamina sai, encosta e volta
TIMING = {}
_clip = clip


def relogio(name, length, keys, **mais):
    k = [q[1].get("within") for q in keys]
    t = [q[0] for q in keys]
    fora, guia, mao = [], [], []

    def soma(lista, a, b):
        if b <= a:
            return
        if lista and a <= lista[-1] + 1e-6:
            lista[-1] = max(lista[-1], b)
        else:
            lista += [a, b]

    for i in range(len(keys) - 1):
        a, b = k[i], k[i + 1]
        fechada = a is not None and b is not None and a >= .999 and b >= .999
        if not fechada:
            soma(fora, t[i], t[i + 1])
            if a is not None and b is not None:
                soma(guia, t[i], t[i + 1])
        if "sheath" in keys[i][1] and "sheath" in keys[i + 1][1]:
            soma(mao, t[i], t[i + 1])
    # Na ponta do clipe a mao ja estava e continua na bainha.
    if mao and mao[0] <= 0:
        mao[0] = -9
    if mao and mao[-1] >= length:
        mao[-1] = 99
    arredonda = lambda v: [round(float(x), 4) for x in v]
    d = TIMING.setdefault(name, {})
    d.update(length=length, out=arredonda(fora), lead=arredonda(guia), hand=arredonda(mao), **mais)
    return d


def clip(name, length, keys, loop=False, over=None, impact=None):
    if name.startswith("fp_"):
        d = relogio(name, length, keys)
        TIMING.setdefault(name[3:], {})["see"] = d["hand"]
        del TIMING[name]
    else:
        see = TIMING.get(name, {}).get("see")
        d = relogio(name, length, keys)
        if see is not None:
            d["see"] = see
        if impact is not None:
            d["impact"] = impact
    _clip(name, length, keys, loop, over)


# ---------------------------------------------------------------- pecas
EIXO = (-.52, -.34, .80)       # para onde a ponta da bainha aponta na guarda: tras, esquerda e baixo
CINTO = (-4.6, 13.2, -5.4)     # punho esquerdo, logo abaixo da boca


def guardada(k=1, l=CINTO, eixo=EIXO, cima=UP, **mais):
    return P(root=((0, 0, 0), (0, 0, 0)), body=((17, 34, 0), (0, 0, 0)), head=((-13, -31, 0), (0, 0, 0)), l=l, sheath=(eixo, cima), within=k, stretch=4.5, line=True, **legs(30, -32, 6, 17)).but(**mais)


def sacada(r, sword, l=CINTO, eixo=EIXO, cima=UP, **mais):
    q = guardada(1, l, eixo, cima, **mais)
    del q["within"]
    del q["line"]
    return q.but(r=r, sword=sword, stretch=mais.get("stretch", 5))


# A guarda: joelhos dobrados, pe direito na frente, quadril para tras, a mao direita fechada no cabo.
GUARD = guardada(root=((0, 0, 0), (0, -1.7, 1)))
LOW = GUARD.but(root=((0, 0, 0), (0, -3.6, 1.2)), body=((24, 34, 0), (0, 0, 0)), head=((-20, -30, 0), (0, 0, 0)), l=(-4.6, 11.4, -6.0),
                right_leg=((52, 12, 5), (0, 0, -2.2)), left_leg=((-48, 14, -6), (0, 0, 2.2)))
STAND = P(root=((0, 0, 0), (0, 0, 0)), body=((0, 0, 0), (0, 0, 0)), head=((0, 0, 0), (0, 0, 0)), r=(6.4, 12.7, -.8), l=(-6.4, 12.7, -.8), sword=(-.1, -.6, -1), **legs(0, 0, 1.5))


def breathe(p, d=.32):
    """O peso desce, o tronco dobra um pouco e a mao aperta o cabo."""
    q = p.but(root=(p["root"][0], tuple(np.array(p["root"][1]) + (0, -d, 0))), l=tuple(np.array(p["l"], float) + (0, -d * 1.5, .15)))
    q["body"] = (tuple(np.array(p["body"][0], float) + (1.8, 1.4, 0)), p["body"][1])
    return q


def other(p):
    (a, x), (b, y) = p["right_leg"], p["left_leg"]
    return p.but(right_leg=((b[0], a[1], a[2]), y), left_leg=((a[0], b[1], b[2]), x))


# O relogio olha a pose, entao os clipes parados tambem dizem que a espada esta guardada e na mao.
clip("idle", 3.2, [(0, GUARD), (1.6, breathe(GUARD)), (3.2, GUARD)], loop=True)
clip("idle2", 3.2, [(0, other(GUARD)), (1.6, other(breathe(GUARD))), (3.2, other(GUARD))], loop=True)
clip("idle_crouch", 3.2, [(0, LOW), (1.6, breathe(LOW, .25)), (3.2, LOW)], loop=True)
clip("idle_crouch2", 3.2, [(0, other(LOW)), (1.6, other(breathe(LOW, .25))), (3.2, other(LOW))], loop=True)

# ---------------------------------------------------------------- andar, correr, pular: as pernas do mod, os bracos do estilo
IAI = dict(l=("t", -5.6, 13.6, -4.0), sheath=((-.42, -.34, .84), UP), within=1, line=True, stretch=5)
moving("walk", IAI, sway=(.15, .35, .5), lean=(8, 26, 0), keep=.6)
moving("walk_left", IAI, sway=(0, .3, .3), lean=(8, 28, 0), keep=.6)
moving("walk_right", IAI, sway=(0, .3, .3), lean=(8, 28, 0), keep=.6)
moving("walk_back", IAI, sway=(0, .3, .3), lean=(4, 28, 0), keep=.6)
moving("walk_crouch", IAI, sway=(0, .2, .2), lean=(8, 28, 0))
# Correndo o corpo vai deitado para a frente e a bainha fica quase de pe atras, como um rabo.
moving("run", dict(l=("t", -5.8, 13.2, -3.4), sheath=((-.26, .10, .96), UP), within=1, line=True, stretch=5), sway=(.2, .5, .7), lean=(20, 24, 0), keep=.7)
AR = dict(l=("t", -5.8, 14.6, -4.2), sheath=((-.46, .22, .86), UP), within=1, line=True, stretch=5)
moving("jump", AR, lean=(4, 22, 0))
moving("fall", AR, lean=(4, 22, 0))
moving("fall_loop", dict(AR, sheath=((-.42, .46, .78), UP)), sway=(.2, .5, .3), lean=(4, 22, 0))
moving("fall_ground", IAI, lean=(8, 22, 0))
moving("fall_ground_walk_transition", IAI, lean=(8, 22, 0))

# Defesa: a bainha fechada, atravessada na frente do rosto, segura nas duas pontas.
BLOCK = guardada(1, (-5.4, 21.6, -8.6), (-.90, .38, .12), body=((-2, 16, 0), (0, 0, 0)), head=((2, -12, 0), (0, 0, 0)), root=((0, 0, 0), (0, -1.6, 1.2)))
clip("defend_start", .25, [(0, GUARD), (.25, BLOCK, "o")])
clip("defend_loop", 3, [(0, BLOCK), (1.5, BLOCK.but(l=(-5.4, 21.2, -8.5))), (3, BLOCK)], loop=True)

# ---------------------------------------------------------------- pecas dos golpes
ATRAS = ("t", -7.4, 14.6, 2.6)      # a bainha puxada para tras no saque: abre o quadril
PUXA = (-.30, -.30, .90)
# Encolhido antes do golpe: quase some atras do proprio ombro.
COIL = guardada(1, (-5.6, 13.0, -2.8), (-.42, -.30, .86), body=((20, 52, 0), (0, 0, 0)), head=((-14, -48, 0), (0, 0, 0)), root=((0, 0, 0), (0, -2.6, 1.4)), **legs(38, -34, 5, 18))
SAI = guardada(.15, (-6.4, 13.8, -2.6), (-.40, -.34, .85), body=((14, 44, 0), (0, 0, 0)), head=((-10, -40, 0), (0, 0, 0)))
A1 = sacada((-6.4, 24.5, -9.5), ((-.80, .52, -.30), (.5, .8, 0)), ATRAS, PUXA, body=((-4, 44, -6), (0, 0, .5)), head=((2, -40, 4), (0, 0, 0)))
M1 = sacada((2.5, 23.0, -15.5), ((-.10, .16, -1), (1, .1, 0)), ATRAS, PUXA, body=((8, 6, 0), (0, 0, -.8)), head=((-6, -4, 0), (0, 0, 0)))
B1 = sacada((14.6, 13.6, -4.6), ((.88, -.42, -.22), (.4, -.9, .2)), ATRAS, PUXA, body=((16, -34, 8), (.4, 0, -1.4)), head=((-12, 30, -5), (0, 0, 0)), stretch=6)
A2 = sacada((-5.6, 12.4, -9.8), ((-.84, -.46, -.28), (.3, -.9, 0)), ATRAS, PUXA, body=((16, 48, 4), (0, 0, .3)), head=((-10, -44, -2), (0, 0, 0)))
M2 = sacada((3.5, 17.8, -16), ((0, -.02, -1), (1, .5, 0)), ATRAS, PUXA, body=((8, 6, 0), (0, 0, -.8)), head=((-6, -4, 0), (0, 0, 0)))
B2 = sacada((12.6, 28.4, -5.4), ((.62, .76, -.18), (.7, .6, .3)), ATRAS, PUXA, body=((-8, -36, -6), (.4, 0, -1.0)), head=((8, 32, 4), (0, 0, 0)), stretch=6)
ABOVE = sacada((3.6, 33, -1.5), ((-.06, .66, .75), (0, .7, -.7)), ATRAS, PUXA, body=((-20, 8, 0), (0, 0, 1.2)), head=((12, -6, 0), (0, 0, 0)))
BELOW = sacada((2.4, 12.2, -15.5), ((0, -.44, -1), (0, -1, .4)), ATRAS, PUXA, body=((34, 16, 0), (0, 0, -2.2)), head=((-24, -12, 0), (0, 0, 0)), stretch=6)
ENTRA = guardada(0, (-7.2, 14.4, -5.4), (-.62, -.30, .72), body=((6, 10, 0), (0, 0, 0)), head=((8, 0, 0), (0, 0, 0)))
FECHA = guardada(1, (-5.6, 13.8, -5.0), (-.56, -.34, .76), body=((14, 30, 0), (0, 0, 0)), head=((-6, -26, 0), (0, 0, 0)), root=((0, 0, 0), (0, -2.2, .8)))


def after(p, down=.7, turn=3):
    """A mesma pose um pouco mais adiante: nada fica congelado."""
    (x, y, z), at = p["body"]
    if "r" not in p:
        q = np.array(p["l"], float) + (0, -down * .6, .2)
        return p.but(body=((x + 2, y + (turn if y > 0 else -turn), z), at), l=tuple(q))
    q = np.array(p["r"], float) + (0, -down, .6)
    return p.but(body=((x + 2, y + (turn if y > 0 else -turn), z), at), r=tuple(q))


# ---------------------------------------------------------------- o combo do desenho: arco que cai para a direita, diagonal que sobe, cruz
# Acertam nos ticks 2, 2 e (4, 7). O clique da bainha vem logo depois.
clip("hit1", .72, [(0, GUARD), (.045, SAI, "o"), (.075, A1, "l"), (.10, M1, "l"), (.13, B1, "o"), (.21, after(B1)), (.28, ENTRA, "s"), (.35, FECHA, "i"), (.45, after(FECHA)), (.72, GUARD)])
clip("hit2", .72, [(0, GUARD), (.045, SAI, "o"), (.075, A2, "l"), (.10, M2, "l"), (.13, B2, "o"), (.21, after(B2, -.5)), (.28, ENTRA, "s"), (.35, FECHA, "i"), (.45, after(FECHA)), (.72, GUARD)])
clip("hit3", 1.15, [(0, GUARD), (.06, SAI, "o"), (.13, ABOVE, "o"), (.17, ABOVE), (.21, BELOW, "i"), (.27, after(BELOW)), (.315, A1.but(r=(-8, 17.6, -7), sword=((-.94, -.05, .10), (0, 0, -1))), "s"), (.35, M2, "l"), (.39, B1.but(r=(15, 18, -3), sword=((.96, .02, .05), (.1, 0, 1))), "o"),
                    (.52, after(B1.but(r=(15, 18, -3), sword=((.96, .02, .05), (.1, 0, 1))))), (.62, ENTRA, "s"), (.74, FECHA, "i"), (.88, after(FECHA)), (1.15, GUARD)])

# ---------------------------------------------------------------- skills
# 1: encolhe, some no tick 4 e reaparece com o corte ja dado. O clique vem no tick 12 (desperta: e ele que explode a fenda).
FUNDO = dict(root=((0, 0, 0), (0, -3.2, -1.5)))
clip("skill1", 1.0, [(0, GUARD), (.13, COIL, "o"), (.17, after(COIL)), (.19, A2, "l"), (.215, M2, "l"), (.25, B2, "o"), (.42, after(B2, -.6)), (.51, ENTRA, "s"), (.60, FECHA, "i"), (.72, after(FECHA)), (1.0, GUARD)])
clip("skill1_awake", 1.25, [(0, GUARD), (.13, COIL, "o"), (.17, after(COIL)), (.19, A2, "l"), (.215, M2, "l"), (.25, B2, "o"), (.44, after(B2, -.8)), (.53, ENTRA, "s"), (.60, FECHA, "i"), (.86, after(FECHA, 1.2)), (1.25, GUARD)])

# 2: corta na frente (tick 3), some para tras de costas arqueadas (tick 4), gira e corta atras (tick 8), clica (tick 16).
gira = lambda t, s: s.__setitem__("root", (s["root"][0] + np.array([0, 180 * ease(max(0, min(1, (t - .24) / .13)), "s") + 180 * ease(max(0, min(1, (t - .56) / .20)), "s"), 0]), s["root"][1]))
SALTO = guardada(1, (-6, 17, -4), (-.40, .10, .90), body=((-26, 20, 0), (0, 0, 1)), head=((16, -18, 0), (0, 0, 0)), root=((0, 0, 0), (0, 2.5, 0)), right_leg=((66, 0, 5), (0, 2.5, -1.5)), left_leg=((28, 0, -5), (0, 1, 0)))
POUSO = B1.but(root=((0, 0, 0), (0, -3.4, 0)), right_leg=((54, 10, 8), (0, 0, -2)), left_leg=((-46, 12, -8), (0, 0, 2)))
ESPERA = FECHA.but(root=((0, 0, 0), (0, -3.6, 1)), body=((26, 34, 0), (0, 0, 0)), head=((-18, -30, 0), (0, 0, 0)), l=(-5.4, 11.6, -6), right_leg=((52, 12, 5), (0, 0, -2.2)), left_leg=((-46, 14, -6), (0, 0, 2.2)))
_dois = [(0, GUARD), (.08, COIL, "o"), (.10, SAI, "l"), (.12, A1, "l"), (.14, M1, "l"), (.17, B1, "o"), (.22, SALTO, "o"), (.33, after(SALTO)), (.37, A1, "o"), (.40, M1, "l"), (.44, POUSO, "o"), (.58, after(POUSO)), (.68, ENTRA.but(root=((0, 0, 0), (0, -3, 1))), "s"), (.80, ESPERA, "i")]
clip("skill2", 1.2, _dois + [(.92, after(ESPERA)), (1.2, GUARD)], over=gira)
clip("skill2_awake", 1.5, _dois + [(1.12, after(ESPERA, 1.2)), (1.5, GUARD)], over=gira)

# 3: some para o alto (tick 4), paira encolhido, e desce de pe na frente (tick 12). A espada nem sai da bainha.
ALTO = guardada(1, (-6.4, 21.5, -3.5), (-.30, -.62, .72), body=((12, 18, 0), (0, 0, 0)), head=((14, -14, 0), (0, 0, 0)), right_leg=((86, 0, 4), (0, 4, -3)), left_leg=((40, 0, -4), (0, 2, 0)))
DESCE = ALTO.but(l=(-6.8, 23.5, -1.5), body=((-14, 14, 0), (0, 0, 0)), head=((26, -12, 0), (0, 0, 0)), right_leg=((12, 0, 2), (0, -1, -1)), left_leg=((64, 0, -4), (0, 3, -2)))
PISA = guardada(1, (-7.0, 10.8, -6.2), (-.62, -.10, .76), body=((42, 24, 0), (0, 0, 0)), head=((-30, -20, 0), (0, 0, 0)), root=((0, 0, 0), (0, -5.0, 0)), right_leg=((56, 8, 8), (0, .4, -2)), left_leg=((-56, 14, -10), (0, .4, 3)))
clip("skill3", 1.3, [(0, GUARD), (.15, LOW, "o"), (.19, LOW), (.21, ALTO.but(left_leg=((-20, 0, -4), (0, 0, 0))), "l"), (.42, ALTO), (.53, DESCE, "s"), (.57, DESCE), (.60, PISA, "l"), (.90, after(PISA, .8)), (1.3, GUARD)])
_pisa = lambda a, forte: [(a - .20, ALTO, "o"), (a - .07, DESCE, "s"), (a - .03, DESCE), (a, PISA, "l"), (a + forte, after(PISA, .8))]
clip("skill3_awake", 2.3, [(0, GUARD), (.15, LOW, "o"), (.19, LOW), (.21, ALTO.but(left_leg=((-20, 0, -4), (0, 0, 0))), "l")] + _pisa(.60, .12)[1:] + _pisa(1.05, .12) + _pisa(1.55, .40) + [(2.3, GUARD)])

# 4: a viagem. O corpo aparece em pontos diferentes a cada 4 ticks, e em cada um numa pose. leap = o passeio, dive = o corte de saida.
FLUTUA = [
    guardada(1, (-6.2, 14.6, -4.6), (-.30, .16, .94), body=((38, 26, 0), (0, 0, 0)), head=((-32, -22, 0), (0, 0, 0)), root=((0, 0, 0), (0, 1, 0)), right_leg=((58, 0, 4), (0, 1.5, -2)), left_leg=((-44, 0, -4), (0, 0, 2))),
    guardada(1, (-6.0, 13.4, -4.8), (-.66, -.26, .70), body=((30, 44, 8), (0, 0, 0)), head=((-22, -38, -6), (0, 0, 0)), root=((0, 0, 8), (0, -1.5, 0)), right_leg=((74, 10, 10), (0, 1, -2)), left_leg=((-30, 10, -22), (0, 0, 2))),
    guardada(1, (-6.4, 17.0, -4.2), (-.24, .52, .82), body=((22, 14, -8), (0, 0, 0)), head=((-14, -12, 6), (0, 0, 0)), root=((0, 0, -8), (0, 2.5, 0)), right_leg=((30, 0, 6), (0, 1, 0)), left_leg=((82, 0, -6), (0, 3.5, -3))),
]
_viagem = [(0, COIL)]
for i in range(12):
    _viagem += [(.10 + i * .2 if i else .06, FLUTUA[i % 3], "l"), (.28 + i * .2, after(FLUTUA[i % 3], .9, 4), "s")]
clip("leap", 2.5, _viagem + [(2.5, after(FLUTUA[2], .9, 4))])
clip("dive", .95, [(0, COIL), (.05, SAI, "l"), (.075, A2, "l"), (.10, M2, "l"), (.14, B2.but(root=((0, 0, 0), (0, -2.6, -1)), right_leg=((46, 8, 6), (0, 0, -1)), left_leg=((-44, 10, -6), (0, 0, 2))), "o"), (.34, after(B2, -.5)), (.44, ENTRA, "s"), (.54, FECHA, "i"), (.66, after(FECHA)), (.95, GUARD)])
clip("dive_land", .7, [(0, LOW.but(root=((0, 0, 0), (0, -4.6, 1)))), (.22, after(LOW)), (.7, GUARD)])

# 5: cinco cortes em 0.30, 0.40, 0.50, 0.60, 0.70, um para cada lado. Para em 0.80 de costas para o estrago e fecha a espada devagar: clique no tick 23.
ZIG = lambda p: p.but(root=((0, 0, -10), (0, -2.8, -1)), right_leg=((58, 10, 10), (0, 0, -2)), left_leg=((-40, 10, -18), (0, 0, 2)))
ZAG = lambda p: p.but(root=((0, 0, 10), (0, -2.4, -1)), right_leg=((-34, 6, 16), (0, 0, 1)), left_leg=((60, 6, -8), (0, .5, -2)))
_zigs = []
for i in range(5):
    a, m, b, lado = (A2, M2, B2, ZIG) if i % 2 == 0 else (A1, M1, B1, ZAG)
    _zigs += [(.275 + i * .1, lado(a), "l"), (.30 + i * .1, lado(m), "l"), (.335 + i * .1, lado(b), "o")]
FREIA = B1.but(root=((0, 0, 0), (0, -4.4, 1)), body=((26, -40, 6), (0, 0, 0)), head=((-6, 10, -4), (0, 0, 0)), right_leg=((60, 14, 12), (0, 0, -2)), left_leg=((-52, 18, -14), (0, 0, 3)))
LENTA0 = guardada(0, (-7.4, 13.4, -7.0), (-.86, -.18, .48), body=((16, 0, 0), (0, 0, 0)), head=((16, 6, 0), (0, 0, 0)), root=((0, 0, 0), (0, -4.0, 1)), right_leg=((56, 12, 6), (0, 0, -2)), left_leg=((-48, 16, -8), (0, 0, 2.4)))
LENTA1 = LENTA0.but(within=1, body=((22, 14, 0), (0, 0, 0)), head=((20, 0, 0), (0, 0, 0)))
clip("skill5", 2.0, [(0, GUARD), (.12, COIL, "o"), (.25, after(COIL, 1.2))] + _zigs + [(.80, FREIA, "o"), (.92, after(FREIA)), (1.00, LENTA0, "s"), (1.12, LENTA0.but(within=.88), "s"), (1.15, LENTA1, "i"), (1.50, after(LENTA1)), (2.0, GUARD)])

# 6: ergue espada e bainha juntas e crava a ponta no chao (tick 6). Gira o punho para fechar a boca (tick 16).
ERGUE = guardada(1, (-1.6, 24.5, -7.5), (.06, -1, -.10), (0, 0, -1), body=((-12, 12, 0), (0, 0, .8)), head=((10, -10, 0), (0, 0, 0)), stretch=6)
CRAVA = guardada(1, (-1.4, 14.2, -9.6), (.04, -1, -.04), (0, 0, -1), body=((30, 14, 0), (0, 0, 0)), head=((-24, -12, 0), (0, 0, 0)), root=((0, 0, 0), (0, -4.0, .5)), stretch=6, right_leg=((56, 8, 8), (0, 0, -2)), left_leg=((-46, 12, -10), (0, 0, 2.4)))
TORCE = CRAVA.but(l=(-1.4, 12.8, -9.8), sheath=((.22, -1, -.04), (.8, 0, -1)), body=((38, 28, 0), (0, 0, 0)), head=((-30, -26, 0), (0, 0, 0)))
clip("skill6", 1.6, [(0, GUARD), (.16, ERGUE, "o"), (.24, after(ERGUE, -.8)), (.30, CRAVA, "i"), (.66, after(CRAVA, .5)), (.76, CRAVA.but(l=(-1.4, 15.0, -9.4)), "s"), (.80, TORCE, "l"), (1.12, after(TORCE, .5)), (1.6, GUARD)])

# 7: flutua em camera lenta enquanto risca (aim), e solta tudo num corte so (skill7). O clique vem no tick 30, e e ele que derruba o que foi cortado.
MIRA = guardada(1, (-6.6, 17.4, -8.6), (-.74, -.12, .66), body=((-8, 34, 0), (0, 0, 0)), head=((4, -30, 0), (0, 0, 0)), root=((0, 0, 0), (0, 0, 0)), stretch=5.5, right_leg=((72, 4, 6), (0, 3, -2.5)), left_leg=((14, 6, -8), (0, 0, 0)))
MIRA2 = MIRA.but(l=(-6.6, 18.2, -8.4), sheath=((-.74, -.06, .66), UP), body=((-11, 38, 0), (0, 0, 0)), head=((6, -34, 0), (0, 0, 0)), right_leg=((64, 4, 8), (0, 2.5, -2.5)), left_leg=((22, 6, -10), (0, .5, 0)))
clip("aim", 4.0, [(0, MIRA), (2.0, MIRA2), (4.0, MIRA)], loop=True)
SOLTA = B1.but(r=(15.4, 19.5, -2.2), sword=((.98, .06, .14), (.1, 0, 1)), body=((10, -46, 4), (.4, 0, -1.4)), head=((-6, 42, -3), (0, 0, 0)), stretch=6.5, right_leg=((34, 0, 10), (0, 1, -1)), left_leg=((-34, 0, -14), (0, 0, 1)))
FIM0 = LENTA0.but(root=((0, 0, 0), (0, -1.0, 0)), right_leg=((30, 8, 5), (0, 0, -1)), left_leg=((-26, 10, -6), (0, 0, 1)))
clip("skill7", 2.4, [(0, MIRA), (.04, COIL.but(right_leg=((60, 0, 6), (0, 2, -2)), left_leg=((-10, 0, -8), (0, 0, 0))), "o"), (.07, A1.but(r=(-9, 20, -7), sword=((-.95, .10, .05), (0, 0, -1))), "l"), (.10, M1.but(r=(2.5, 20, -16)), "l"), (.14, SOLTA, "o"), (.90, after(SOLTA, 1.6, 5)),
                     (1.12, FIM0, "s"), (1.42, FIM0.but(within=.86), "s"), (1.50, FIM0.but(within=1, body=((22, 18, 0), (0, 0, 0))), "i"), (1.90, after(FIM0.but(within=1, body=((22, 18, 0), (0, 0, 0))))), (2.4, GUARD)])

# ---------------------------------------------------------------- entradas e saidas
PEGA = guardada(1, (-6.4, 13.4, -3.6), (-.34, -.62, .70), body=((4, 12, 0), (0, 0, 0)), head=((10, -4, 0), (0, 0, 0)), stretch=6, **legs(8, -10, 2.5, 6))
SO_BAINHA = PEGA.but(body=((2, 4, 0), (0, 0, 0)), head=((14, 6, 0), (0, 0, 0)))
# Simples: as duas maos chegam juntas e o polegar solta a guarda: a lamina salta um dedo e volta.
clip("enter_mode_simple", .8, [(0, STAND), (.24, PEGA, "o"), (.30, PEGA), (.38, PEGA.but(within=.80), "o"), (.46, PEGA.but(within=.80)), (.52, PEGA, "i"), (.80, GUARD)])
# Comum: cabeca baixa, a bainha sobe atravessada na frente do rosto, a lamina mostra so um palmo e o olho aparece nela. Fecha com forca,
# e entao vem um corte que quase nao se ve.
MOSTRA = guardada(1, (-6.4, 23.4, -9.0), (-.96, .02, .26), (0, .3, -1), body=((-2, 10, 0), (0, 0, 0)), head=((12, -6, 0), (0, 0, 0)), stretch=6, **legs(10, -12, 3, 6))
clip("enter_mode_common", 2.6, [(0, STAND), (.30, STAND.but(body=((10, 0, 0), (0, 0, 0)), head=((24, 0, 0), (0, 0, 0))), "s"), (.62, PEGA.but(head=((24, 0, 0), (0, 0, 0))), "s"), (.95, MOSTRA.but(head=((20, -4, 0), (0, 0, 0))), "s"), (1.05, MOSTRA), (1.30, MOSTRA.but(within=.48, head=((4, -6, 0), (0, 0, 0))), "s"),
                                (1.62, MOSTRA.but(within=.40, head=((2, -6, 0), (0, 0, 0)))), (1.70, MOSTRA.but(l=(-6.0, 22.6, -8.8)), "i"), (1.84, COIL, "o"), (1.94, after(COIL)), (1.96, A2, "l"), (1.985, M2, "l"), (2.02, B2, "o"), (2.16, after(B2, -.4)), (2.24, ENTRA, "s"), (2.32, FECHA, "i"), (2.6, GUARD)])
clip("enter_mode_common2", 1.5, [(0, GUARD), (.22, MOSTRA, "o"), (.42, MOSTRA.but(within=.44, head=((2, -6, 0), (0, 0, 0))), "s"), (.62, MOSTRA.but(within=.38, head=((2, -6, 0), (0, 0, 0)))), (.70, MOSTRA, "i"), (.80, COIL, "o"), (.86, SAI, "l"), (.88, A2, "l"), (.905, M2, "l"), (.94, B2, "o"), (1.06, after(B2, -.4)), (1.14, ENTRA, "s"), (1.22, FECHA, "i"), (1.5, GUARD)])
# Despertar: de joelhos, a lamina sai devagar enquanto tudo em volta escurece. O estouro e o CLIQUE dela voltando para a bainha.
JOELHO = guardada(1, (-6.0, 15.0, -9.4), (-.94, -.06, .34), (0, .4, -1), body=((22, 14, 0), (0, 0, 0)), head=((24, -8, 0), (0, 0, 0)), root=((0, 0, 0), (0, -5.6, 1)), stretch=6, right_leg=((61, 4, 7), (0, .3, -2)), left_leg=((-60, 10, -7), (0, .3, 3)))
JOELHO2 = JOELHO.but(body=((8, 10, 0), (0, 0, 0)), head=((0, -8, 0), (0, 0, 0)), l=(-6.4, 18.6, -9.8))
clip("enter_mode_full", 4.4, [(0, GUARD), (.45, JOELHO, "s"), (1.00, after(JOELHO, .5)), (1.15, JOELHO.but(within=.94), "o"), (1.80, JOELHO2.but(within=.66), "s"), (2.60, JOELHO2.but(within=.34, l=(-6.4, 19.4, -9.8)), "s"), (2.88, JOELHO2.but(within=.30, l=(-6.4, 19.8, -9.8))),
                              (3.00, JOELHO2.but(within=1, l=(-5.6, 16.6, -9.6), body=((26, 16, 0), (0, 0, 0)), head=((-14, -12, 0), (0, 0, 0))), "i"), (3.45, after(JOELHO2.but(within=1, l=(-5.6, 16.6, -9.6), body=((26, 16, 0), (0, 0, 0)), head=((-14, -12, 0), (0, 0, 0))))), (3.95, COIL.but(root=((0, 0, 0), (0, -1, 0))), "s"), (4.4, GUARD, "o")], impact=3.0)
clip("exit_mode_simple", .9, [(0, GUARD), (.30, PEGA, "s"), (.48, SO_BAINHA, "s"), (.9, STAND)])
clip("exit_mode", 1.5, [(0, GUARD), (.06, SAI, "o"), (.09, A1, "l"), (.115, M1, "l"), (.15, B1, "o"), (.34, after(B1)), (.52, ENTRA, "s"), (.74, ENTRA.but(within=.85), "s"), (.80, FECHA, "i"), (.98, PEGA, "s"), (1.15, SO_BAINHA, "s"), (1.5, STAND)])

# ---------------------------------------------------------------- primeira pessoa: x para a direita, y para cima, z para LONGE do olho
FEIXE = (-.80, -.34, -.18)


def F(r, sword, l=(-8.5, -11.5, 9.5), eixo=(-.62, -.50, -.40), **k):
    """Lamina fora. A bainha fica embaixo, na esquerda, fora do caminho."""
    return P(body=((0, 0, 0), (0, -6.5, 4)), r=(r[0], 28 + r[1], 3 - r[2]), sword=((sword[0], sword[1], -sword[2]), k.get("edge", UP)), l=(l[0], 28 + l[1], 3 - l[2]), sheath=((eixo[0], eixo[1], -eixo[2]), UP), stretch=9)


def V(k=1, l=(-5.2, -7.0, 11.4), eixo=FEIXE, cima=(0, 1, .35)):
    """Espada na bainha. A mao direita vai sozinha para o cabo."""
    return P(body=((0, 0, 0), (0, -6.5, 4)), l=(l[0], 28 + l[1], 3 - l[2]), sheath=((eixo[0], eixo[1], -eixo[2]), cima), within=k, stretch=9, line=True)


def fp(name, length, keys, loop=False):
    clip("fp_" + name, length, keys, loop)


# Em primeira pessoa a mao direita pega o cabo mais perto do pomo, para a guarda e o cabo aparecerem entre os dois punhos.
PEGADA = .78
VIX, VIY, VIZ = -7.6, -5.4, 12.0
PARADA = (-.84, -.46, -.16)
VI = V(PEGADA, (VIX, VIY, VIZ), PARADA)
fp("idle", 3.2, [(0, VI), (1.6, V(PEGADA, (VIX, VIY - .3, VIZ), PARADA)), (3.2, VI)], True)
fp("walk", .8333, [(0, VI), (.21, V(PEGADA, (VIX + .3, VIY - .6, VIZ - .1), PARADA)), (.42, VI), (.62, V(PEGADA, (VIX - .3, VIY - .6, VIZ + .1), PARADA)), (.8333, VI)], True)
VRUN = V(PEGADA, (-6.0, -8.2, 11.0), (-.72, -.58, -.24))
fp("run", .5833, [(0, VRUN), (.15, V(PEGADA, (-5.6, -9.0, 10.7), (-.72, -.60, -.24))), (.29, VRUN), (.44, V(PEGADA, (-6.4, -9.0, 11.3), (-.72, -.56, -.24))), (.5833, VRUN)], True)
VAR = V(PEGADA, (-6.0, -7.6, 11.0), (-.80, -.10, -.26))
fp("jump", .6, [(0, VI), (.2, VAR, "o"), (.6, VAR)])
fp("fall", .6, [(0, VAR), (.6, V(PEGADA, (-6.0, -7.0, 11.0), (-.80, .02, -.26)))])
fp("fall_loop", 1.6, [(0, V(PEGADA, (-6.0, -7.0, 11.0), (-.80, .02, -.26))), (.8, V(PEGADA, (-6.2, -6.6, 11.0), (-.80, .06, -.26))), (1.6, V(PEGADA, (-6.0, -7.0, 11.0), (-.80, .02, -.26)))], True)
VB = V(PEGADA, (-6.6, -2.6, 12.0), (-.93, .30, .06))
fp("defend_start", .25, [(0, VI), (.25, VB, "o")])
fp("defend_loop", 3, [(0, VB), (1.5, V(PEGADA, (-6.6, -2.9, 12.0), (-.93, .30, .06))), (3, VB)], True)

VC = V(PEGADA, (-7.4, -9.6, 9.4), (-.70, -.44, -.42))              # encolhido
VS = V(.15, (-6.6, -8.2, 10.6), (-.76, -.30, -.30))            # saindo
VA1 = F((-5.4, -1.2, 11), (-.70, .68, .25), edge=(1, .6, 0))
VM1 = F((3.0, -3.4, 13.5), (-.10, .42, 1), edge=(1, 0, 0))
VB1 = F((9.2, -6.4, 12), (.74, .06, .62), edge=(.3, -1, 0))
VA2 = F((-5.0, -9.4, 11), (-.82, -.14, .40), edge=(.2, -1, 0))
VM2 = F((4.0, -6.4, 13.5), (0, .28, 1), edge=(1, .4, 0))
VB2 = F((9.6, -2.6, 12), (.46, .82, .30), edge=(.8, .5, 0))
VU = F((5.4, -.4, 10), (-.08, 1, -.12), edge=(0, 0, -1))
VD = F((4.6, -9.6, 13.4), (-.06, .02, 1), edge=(0, -1, 0))
VE = V(0, (-7.4, -6.8, 12.4), (-.93, -.20, .02))               # a ponta acha a boca
VF = V(1, (-5.0, -7.4, 12.2), (-.88, -.26, -.06))              # clique


def slip(p, y=-.5):
    if "r" not in p:
        return p.but(l=tuple(np.array(p["l"], float) + (0, y, 0)))
    return p.but(r=tuple(np.array(p["r"], float) + (0, y, .3)))


fp("hit1", .72, [(0, VI), (.045, VS, "o"), (.075, VA1, "l"), (.10, VM1, "l"), (.13, VB1, "o"), (.21, slip(VB1)), (.28, VE, "s"), (.35, VF, "i"), (.45, slip(VF)), (.72, VI)])
fp("hit2", .72, [(0, VI), (.045, VS, "o"), (.075, VA2, "l"), (.10, VM2, "l"), (.13, VB2, "o"), (.21, slip(VB2, .4)), (.28, VE, "s"), (.35, VF, "i"), (.45, slip(VF)), (.72, VI)])
VA3, VB3 = F((-5.6, -5.4, 11), (-.92, .22, .30), edge=(0, 0, 1)), F((9.8, -4.8, 12), (.84, .24, .46), edge=(0, 0, 1))
fp("hit3", 1.15, [(0, VI), (.06, VS, "o"), (.13, VU, "o"), (.17, VU), (.21, VD, "i"), (.27, slip(VD)), (.315, VA3, "s"), (.35, VM2, "l"), (.39, VB3, "o"), (.52, slip(VB3)), (.62, VE, "s"), (.74, VF, "i"), (.88, slip(VF)), (1.15, VI)])
fp("skill1", 1.0, [(0, VI), (.13, VC, "o"), (.17, slip(VC)), (.19, VA2, "l"), (.215, VM2, "l"), (.25, VB2, "o"), (.42, slip(VB2, .6)), (.51, VE, "s"), (.60, VF, "i"), (.72, slip(VF)), (1.0, VI)])
fp("skill1_awake", 1.25, [(0, VI), (.13, VC, "o"), (.17, slip(VC)), (.19, VA2, "l"), (.215, VM2, "l"), (.25, VB2, "o"), (.44, slip(VB2, .8)), (.53, VE, "s"), (.60, VF, "i"), (.86, slip(VF, -.8)), (1.25, VI)])
_f2 = [(0, VI), (.08, VC, "o"), (.10, VS, "l"), (.12, VA1, "l"), (.14, VM1, "l"), (.17, VB1, "o"), (.22, VAR, "o"), (.33, slip(VAR)), (.37, VA1, "o"), (.40, VM1, "l"), (.44, VB1, "o"), (.58, slip(VB1)), (.68, VE, "s"), (.80, VF, "i")]
fp("skill2", 1.2, _f2 + [(.92, slip(VF)), (1.2, VI)])
fp("skill2_awake", 1.5, _f2 + [(1.12, slip(VF, -.8)), (1.5, VI)])
VT = V(PEGADA, (-6.4, -5.0, 11.4), (-.80, .30, -.20))
VP = V(PEGADA, (-5.6, -10.8, 11.0), (-.84, -.20, -.20))
fp("skill3", 1.3, [(0, VI), (.15, VC, "o"), (.19, VC), (.21, VAR, "l"), (.42, slip(VAR, .4)), (.53, VT, "s"), (.57, VT), (.60, VP, "l"), (.90, slip(VP, .5)), (1.3, VI)])
_fp3 = lambda a, forte: [(a - .20, VAR, "o"), (a - .07, VT, "s"), (a - .03, VT), (a, VP, "l"), (a + forte, slip(VP, .5))]
fp("skill3_awake", 2.3, [(0, VI), (.15, VC, "o"), (.19, VC), (.21, VAR, "l")] + _fp3(.60, .12)[1:] + _fp3(1.05, .12) + _fp3(1.55, .40) + [(2.3, VI)])
fp("leap", 2.5, [(0, VC), (.10, VAR, "o"), (1.2, slip(VAR, .8)), (2.5, VAR)])
fp("dive", .95, [(0, VC), (.05, VS, "l"), (.075, VA2, "l"), (.10, VM2, "l"), (.14, VB2, "o"), (.34, slip(VB2, .5)), (.44, VE, "s"), (.54, VF, "i"), (.66, slip(VF)), (.95, VI)])
fp("dive_land", .7, [(0, VP), (.22, slip(VP, .4)), (.7, VI)])
_fz = []
for i in range(5):
    a, m, b = (VA2, VM2, VB2) if i % 2 == 0 else (VA1, VM1, VB1)
    _fz += [(.275 + i * .1, a, "l"), (.30 + i * .1, m, "l"), (.335 + i * .1, b, "o")]
VL0, VL1 = V(0, (-7.6, -5.2, 13.0), (-.95, -.12, .10)), V(1, (-5.6, -6.2, 12.6), (-.92, -.18, .04))
fp("skill5", 2.0, [(0, VI), (.12, VC, "o"), (.25, slip(VC))] + _fz + [(.80, VB1, "o"), (.92, slip(VB1)), (1.00, VL0, "s"), (1.12, VL0.but(within=.88), "s"), (1.15, VL1, "i"), (1.50, slip(VL1)), (2.0, VI)])
VERG, VCRA = V(1, (1.2, -1.6, 12.6), (.02, -1, .10), (0, 0, 1)), V(1, (1.4, -8.8, 13.0), (.02, -1, .10), (0, 0, 1))
fp("skill6", 1.6, [(0, VI), (.16, VERG, "o"), (.24, slip(VERG, .6)), (.30, VCRA, "i"), (.66, slip(VCRA)), (.76, slip(VCRA, .8), "s"), (.80, V(1, (1.4, -10.2, 13.0), (.24, -1, .10), (.8, 0, 1)), "l"), (1.12, slip(V(1, (1.4, -10.2, 13.0), (.24, -1, .10), (.8, 0, 1)))), (1.6, VI)])
VMI = V(PEGADA, (-6.8, -5.8, 12.0), (-.90, -.10, -.10))
fp("aim", 4.0, [(0, VMI), (2.0, V(PEGADA, (-6.8, -5.3, 12.0), (-.90, -.06, -.10))), (4.0, VMI)], True)
fp("skill7", 2.4, [(0, VMI), (.04, VS, "o"), (.07, VA3, "l"), (.10, VM2, "l"), (.14, VB3, "o"), (.90, slip(VB3, -1.0)), (1.12, VL0, "s"), (1.42, VL0.but(within=.86), "s"), (1.50, VL1, "i"), (1.90, slip(VL1)), (2.4, VI)])
FORA = V(PEGADA, (-6.4, -20, 10), (-.80, -.40, -.18))
fp("enter_mode_simple", .8, [(0, FORA), (.24, VF, "o"), (.30, VF), (.38, VF.but(within=.80), "o"), (.46, VF.but(within=.80)), (.52, VF, "i"), (.80, VI)])
fp("exit_mode_simple", .9, [(0, VI), (.30, slip(VI, -1)), (.60, FORA, "i"), (.9, FORA)])
fp("exit_mode", 1.5, [(0, VI), (.06, VS, "o"), (.09, VA1, "l"), (.115, VM1, "l"), (.15, VB1, "o"), (.34, slip(VB1)), (.52, VE, "s"), (.74, VE.but(within=.85), "s"), (.80, VF, "i"), (.98, VI, "s"), (1.25, FORA, "i"), (1.5, FORA)])
