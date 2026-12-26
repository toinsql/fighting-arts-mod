# Poses and clips of Esgrima. Read by esgrima_anim.py.
HIP = ("t", -6.2, 13.6, -4.2)                     # left hand on the mouth of the sheath
CURL = ("t", -8.5, 26.5, 7.5)                     # free hand high behind, as fencers do


def legs(front, back, spread=3, turn=0):
    return dict(right_leg=((front, turn, spread), (0, 0, 0)), left_leg=((back, turn, -spread), (0, 0, 0)))


GUARD = P(root=((0, 0, 0), (0, -.5, 0)), body=((3, 32, 0), (0, 0, 0)), head=((-2, -30, 0), (0, 0, 0)),
          r=(4.5, 17.5, -10.5), sword=(-.16, .22, -1), l=HIP, **legs(15, -19, 4, 14))
LOW = GUARD.but(root=((0, 0, 0), (0, -2.2, 1)), body=((16, 34, 0), (0, 0, 0)), head=((-12, -30, 0), (0, 0, 0)), r=(5.5, 14, -11), sword=(-.12, .1, -1),
                right_leg=((38, 10, 4), (0, 0, -2)), left_leg=((-38, 10, -4), (0, 0, 2)))
READY = GUARD.but(body=((-13, 50, 3), (0, 0, 1.2)), head=((9, -46, -3), (0, 0, 0)), r=(8, 22, 3.5), sword=(-.1, .06, -1), l=CURL,
                  root=((0, 0, 0), (0, -.8, 2.2)), right_leg=((30, 12, 3), (0, 1.6, -1)), left_leg=((-8, 12, -3), (0, 0, 0)))
LUNGE = GUARD.but(root=((0, 0, 0), (0, 0, 0)), body=((21, 47, -3), (0, 0, -1.8)), head=((-15, -42, 3), (0, 0, 0)),
                  r=(.8, 21.2, -20.5), sword=(-.02, .02, -1), l=("t", -11.5, 22, 9.5), stretch=6,
                  right_leg=((52, 8, 3), (0, 0, -1.5)), left_leg=((-54, 12, -3), (0, 0, 1)))
STAND = P(root=((0, 0, 0), (0, 0, 0)), body=((0, 0, 0), (0, 0, 0)), head=((0, 0, 0), (0, 0, 0)), r=(6.4, 12.7, -.8), l=(-6.4, 12.7, -.8), sword=(-.1, -.6, -1), **legs(0, 0, 1.5))


def breathe(p, d=.35):
    q = p.but(root=(p["root"][0], tuple(np.array(p["root"][1]) + (0, -d, 0))))
    q["body"] = (tuple(np.array(p["body"][0], float) + (1.6, 1.2, 0)), p["body"][1])
    r = np.array(p["r"], float)
    q["r"] = tuple(r + (0, -d * 1.4, .2))
    s = p["sword"]
    q["sword"] = (s[0] - .03, s[1] - .07, s[2])
    return q


clip("idle", 3.2, [(0, GUARD), (1.6, breathe(GUARD)), (3.2, GUARD)], loop=True)
# The side that leads when the steps stop stays ahead: a second pair of stances with the legs exchanged.
def other(p):
    (a, x), (b, y) = p["right_leg"], p["left_leg"]
    return p.but(right_leg=((b[0], a[1], a[2]), y), left_leg=((a[0], b[1], b[2]), x))


clip("idle2", 3.2, [(0, other(GUARD)), (1.6, other(breathe(GUARD))), (3.2, other(GUARD))], loop=True)
clip("idle_crouch2", 3.2, [(0, other(LOW)), (1.6, other(breathe(LOW, .25))), (3.2, other(LOW))], loop=True)
clip("idle_crouch", 3.2, [(0, LOW), (1.6, breathe(LOW, .25)), (3.2, LOW)], loop=True)

ARMS = dict(r=("t", 7.2, 13.4, -6), sword=(-.12, .12, -1), l=HIP)
moving("walk", ARMS, sway=(0, .4, .8), lean=(2, 12, 0), keep=.7)
moving("walk_left", ARMS, sway=(0, .3, .5), lean=(2, 14, 0), keep=.7)
moving("walk_right", ARMS, sway=(0, .3, .5), lean=(2, 14, 0), keep=.7)
moving("walk_back", ARMS, sway=(0, .3, .6), lean=(-2, 14, 0), keep=.7)
moving("walk_crouch", ARMS, sway=(0, .2, .4), lean=(4, 14, 0))
# The runner leans in, the blade trails low behind and the free hand flies.
moving("run", dict(r=("t", 9, 13.5, 6.5), sword=((.25, -.12, 1), (0, 1, .1)), l=("t", -9.5, 17, 7)), sway=(.3, .6, 1.2), lean=(8, 0, 0))
AIR = dict(r=("t", 9.5, 19, -5), sword=(.25, .5, -1), l=("t", -9.5, 24, 3))
moving("jump", AIR)
moving("fall", AIR)
moving("fall_loop", dict(AIR, l=("t", -10, 26, 1)), sway=(.4, .5, .4))
LAND = dict(r=("t", 7.5, 13.5, -7), sword=(-.1, .1, -1), l=("t", -9, 14, 4))
moving("fall_ground", LAND)
moving("fall_ground_walk_transition", LAND)

# Guard: the flat of the blade across the face, two fingers behind it.
BLOCK = GUARD.but(body=((-4, 40, 0), (0, 0, 0)), head=((2, -36, 0), (0, 0, 0)), r=(7.5, 17.5, -8.5), sword=((-.72, .7, -.12), (0, .2, -1)), l=(-3.2, 25.2, -8.2),
                  root=((0, 0, 0), (0, -1.2, 1)))
clip("defend_start", .25, [(0, GUARD), (.25, BLOCK, "o")])
clip("defend_loop", 3, [(0, BLOCK), (1.5, BLOCK.but(r=(7.3, 17.1, -8.5), l=(-3.2, 24.8, -8.2))), (3, BLOCK)], loop=True)

# ---------------------------------------------------------------- blows
clip("hit1", .75, [(0, GUARD), (.07, READY, "o"), (.14, LUNGE, "o"), (.30, LUNGE.but(r=(.6, 20.4, -21), body=((23, 49, -3), (0, 0, -2)))), (.75, GUARD)])
SIDE = GUARD.but(body=((-6, 56, -8), (0, 0, .6)), head=((3, -50, 6), (0, 0, 0)), r=(-7, 24.5, -7), sword=((-.75, .45, .55), (0, 1, 0)), l=("t", -8, 15, 7), root=((0, 0, 0), (0, -1, -.5)))
OPEN = GUARD.but(body=((15, -36, 9), (.4, 0, -1.2)), head=((-10, 32, -5), (0, 0, 0)), r=(15.5, 15.5, -3), sword=((.95, -.18, -.35), (0, 1, 0)), l=CURL, root=((0, 0, 0), (0, -2, -2.5)),
                 right_leg=((34, -6, 5), (0, 0, 0)), left_leg=((-30, -6, -5), (0, 0, 0)))
ACROSS = GUARD.but(body=((6, 24, 0), (0, 0, 0)), head=((-3, -20, 0), (0, 0, 0)), r=(3, 20.5, -14.5), sword=((-.15, .1, -1), (0, 1, 0)), l=("t", -9, 20, 6), root=((0, 0, 0), (0, -1.6, -1.8)),
                   right_leg=((30, 4, 5), (0, 0, 0)), left_leg=((-26, 4, -5), (0, 0, 0)))
clip("hit2", .8, [(0, GUARD), (.09, SIDE, "o"), (.15, ACROSS, "l"), (.21, OPEN, "o"), (.36, OPEN.but(r=(15.8, 14, -.5), sword=((.85, -.4, .3), UP), body=((17, -40, 10), (.4, 0, -1.2)))), (.8, GUARD)])


def jab(x, y, back=False):
    p = LUNGE.but(r=(x, y, -19.5), sword=(-.02 - x * .012, .02 + (y - 20) * .02, -1), body=((19, 46, (y - 20) * -1.6), (0, 0, -1.6)))
    return p.but(r=(x + 5, y - .4, -4.5), body=((1, 38, 0), (0, 0, .3)), head=((0, -34, 0), (0, 0, 0))) if back else p


# The blade goes home behind the back of the hand, in one turn, and the guard clicks.
TURN = GUARD.but(body=((2, -6, 0), (0, 0, 0)), head=((-2, 8, 0), (0, 0, 0)), r=(9.5, 20, -10), sword=((.35, 1, -.1), (0, 0, 1)), l=HIP)
HOME = GUARD.but(body=((8, -30, 0), (0, 0, 0)), head=((6, 26, 0), (0, 0, 0)), r=("t", -4.2, 16.4, -10.4), sword=((-.16, -.42, .9), (0, 1, .4)), l=HIP, root=((0, 0, 0), (0, -.8, 0)), stretch=5, line=True)
SHUT = HOME.but(r=("t", -4.6, 13.9, -5.0), head=((13, 24, 0), (0, 0, 0)))
clip("hit3", 1.25, [(0, GUARD), (.08, jab(4, 20, True), "o"), (.14, jab(1, 23), "o"), (.20, jab(4, 20, True), "l"), (.26, jab(3.4, 18.6), "o"), (.32, jab(4, 20, True), "l"), (.39, jab(1.6, 20.6), "o"),
                    (.50, TURN, "s"), (.60, HOME, "s"), (.66, SHUT, "i"), (.90, SHUT.but(head=((15, 22, 0), (0, 0, 0)))), (1.25, GUARD)])

# ---------------------------------------------------------------- skills
# 1: the free hand draws the sheath from the belt and throws it like a spear.
clip("throw", .9, [(0, GUARD.but(sheath=(-.1, -.3, 1))),
                   (.12, GUARD.but(body=((-15, -46, -6), (0, 0, 1.2)), head=((8, 42, 4), (0, 0, 0)), l=(-14, 26.5, 8.5), sheath=(.12, .06, -1), r=(8.5, 17, -8), sword=(.2, .1, -1), root=((0, 0, 0), (0, -.6, 2)),
                                   right_leg=((-24, 0, 4), (0, 0, 0)), left_leg=((34, 0, -4), (0, 1.5, 0))), "o"),
                   (.25, GUARD.but(body=((30, 52, 7), (0, 0, -1.8)), head=((-20, -46, -4), (0, 0, 0)), l=(-3, 19.5, -18), sheath=(0, 0, -1), r=("t", 8, 14, 6), sword=((.3, -.1, 1), UP), root=((0, 0, 0), (0, -2, -4)),
                                   right_leg=((-36, 0, 4), (0, 0, 0)), left_leg=((40, 0, -4), (0, 0, 0))), "i"),
                   (.45, GUARD.but(body=((34, 58, 8), (0, 0, -1.8)), head=((-24, -52, -4), (0, 0, 0)), l=(-1, 11, -14), r=("t", 8, 14, 6), sword=((.3, -.1, 1), UP), root=((0, 0, 0), (0, -2, -4)),
                                   right_leg=((-34, 0, 4), (0, 0, 0)), left_leg=((38, 0, -4), (0, 0, 0)))), (.9, GUARD)])
clip("catch", .8, [(0, GUARD), (.12, GUARD.but(body=((24, 40, 0), (0, 0, 0)), head=((-6, -30, 0), (0, 0, 0)), l=(-7, 10, -9), sheath=(.2, .1, -1), root=((0, 0, 0), (0, -2.4, -2))), "o"),
                   (.30, HOME, "o"), (.38, SHUT, "i"), (.55, SHUT), (.8, GUARD)])
# 2: the tip writes the circle, then goes through it.
CIRC = GUARD.but(body=((-6, 50, 0), (0, 0, 0)), head=((2, -46, 0), (0, 0, 0)), l=CURL, root=((0, 0, 0), (0, -.4, 1)), right_leg=((24, 12, 3), (0, 0, 0)), left_leg=((-16, 12, -3), (0, 0, 0)))


def ring(k):
    a = math.tau * k + math.pi / 2
    return CIRC.but(r=(4 + 3.2 * math.cos(a), 20 + 3.2 * math.sin(a), -13), sword=(.30 * math.cos(a), .32 * math.sin(a), -1))


HOLD = READY.but(r=(9, 22.5, 6), body=((-19, 58, 5), (0, 0, 1.8)), head=((13, -53, -4), (0, 0, 0)), root=((0, 0, 0), (0, -1.4, 4)), l=(-7, 21, -11), right_leg=((44, 12, 3), (0, 3.4, -2)), left_leg=((-6, 12, -3), (0, 0, 0)))
DEEP = LUNGE.but(root=((0, 0, 0), (0, -4.2, -9)), r=(.4, 19.4, -24.5), body=((28, 52, -4), (0, 0, -2.6)), head=((-24, -46, 4), (0, 0, 0)), stretch=7)
clip("pierce", 1.35, [(0, GUARD)] + [(.08 + .28 * k / 8, ring(k / 8), "l") for k in range(9)] + [(.52, HOLD, "s"), (.57, DEEP, "o"), (.85, DEEP.but(r=(.4, 18.8, -25), body=((31, 54, -4), (0, 0, -2.8)))), (1.35, GUARD)])
# 3: from the hip, a draw across the whole body.
COIL = GUARD.but(body=((22, 60, -8), (0, 0, .8)), head=((-14, -52, 6), (0, 0, 0)), r=(-8, 14, -4.5), sword=((-.5, -.2, .85), UP), l=HIP, root=((0, 0, 0), (0, -3, 1.5)),
                 right_leg=((46, 8, 4), (0, 0, 0)), left_leg=((-44, 8, -4), (0, 0, 0)))
FLARE = OPEN.but(body=((-12, -56, 9), (.4, 0, -.6)), head=((8, 50, -5), (0, 0, 0)), r=(16, 25, -1), sword=((1, .5, .25), UP), root=((0, 0, 0), (0, -2.6, -4)), l=("t", -9, 16, 8),
                 right_leg=((42, -8, 6), (0, 0, 0)), left_leg=((-40, -8, -6), (0, 0, 0)))
clip("cut", 1.0, [(0, GUARD), (.16, COIL, "o"), (.27, COIL.but(body=((25, 67, -10), (0, 0, 1.2)), r=(-8.8, 13.4, -2.5))), (.32, ACROSS.but(r=(2, 20, -16)), "i"), (.37, FLARE, "o"), (.60, FLARE.but(r=(15, 26.5, 2.5), body=((-15, -62, 10), (.4, 0, -.4)))), (1.0, GUARD)])
# Awakened: three turns of the waltz, one cut each.
clip("cut_awake", 1.35, [(0, GUARD), (.16, COIL, "o"), (.27, COIL), (.32, ACROSS.but(r=(2, 20, -16)), "i"), (.36, FLARE, "o"),
                         (.42, SIDE, "s"), (.47, ACROSS, "i"), (.51, OPEN, "o"), (.58, COIL.but(r=(-7, 25, -5), sword=((-.6, .5, .6), UP)), "s"), (.63, ACROSS.but(r=(2, 19, -16)), "i"),
                         (.68, FLARE.but(r=(15, 13, -3), sword=((1, -.4, .1), UP)), "o"), (.95, FLARE.but(r=(15, 13, -3), sword=((1, -.4, .1), UP))), (1.35, GUARD)])
# 4: one turn in the air, coat tails and all; then the dive with both hands on the grip.
TUCK = P(root=((0, 0, 0), (0, 0, 0)), body=((22, 0, 0), (0, 0, 0)), head=((14, 0, 0), (0, 0, 0)), r=("t", 7, 15, -8), sword=((.1, .2, -1), UP), l=("t", -7, 15, -8), right_leg=((78, 0, 3), (0, 3, -2)), left_leg=((60, 0, -3), (0, 2, -1)))
SPREAD = P(root=((0, 0, 0), (0, 0, 0)), body=((-8, 14, 0), (0, 0, 0)), head=((4, -10, 0), (0, 0, 0)), r=("t", 13, 24, -3), sword=((.8, .4, -.5), UP), l=("t", -13, 25, 0), right_leg=((34, 0, 5), (0, 2, 0)), left_leg=((-26, 0, -5), (0, 0, 0)))
spin = lambda a, b: (lambda t, s: s.__setitem__("root", (s["root"][0] + np.array([-360 * ease(max(0, min(1, (t - a) / (b - a))), "s"), 0, 0]), s["root"][1])))
clip("leap", 1.4, [(0, LOW), (.10, SPREAD.but(r=("t", 8, 30, -4), sword=((.1, 1, -.2), (0, 0, 1)), l=("t", -8, 30, -4)), "o"), (.28, TUCK), (.62, TUCK), (.82, SPREAD, "o"), (1.4, SPREAD.but(body=((-4, 18, 0), (0, 0, 0))))],
     over=spin(.14, .78))
DIVE = P(root=((-150, 0, 0), (0, 0, 0)), body=((0, 0, 0), (0, 0, 0)), head=((-28, 0, 0), (0, 0, 0)), r=("t", 1.4, 33, -3), sword=(0, -.95, -.32), l=("t", -1.4, 30.5, -3), stretch=5, right_leg=((-8, 0, 2), (0, 0, 0)), left_leg=((10, 0, -2), (0, 0, 0)))
clip("dive", .6, [(0, SPREAD), (.14, DIVE, "s"), (.6, DIVE)], over=lambda t, s: s.__setitem__("root", (s["root"][0] + np.array([0, 720 * max(0, t - .1), 0]) * 0, s["root"][1])))
clip("dive_land", .7, [(0, LOW.but(r=(3, 8, -13), sword=(0, -1, -.3), l=(-1, 10, -12), body=((44, 10, 0), (0, 0, 0)), root=((0, 0, 0), (0, -4, 0)))), (.25, LOW.but(r=(3, 8, -13), sword=(0, -1, -.3), l=(-1, 10, -12), body=((44, 10, 0), (0, 0, 0)), root=((0, 0, 0), (0, -4, 0)))), (.7, GUARD)])
# 5: through the ranks, then a stroll while the blade goes home. The cuts open at the click.
PASS = LUNGE.but(root=((-8, 0, 0), (0, -3, -4)), right_leg=((66, 6, 3), (0, 0, -1)), left_leg=((-66, 10, -3), (0, 0, 1)))
AFTER = GUARD.but(root=((0, 0, 0), (0, -.2, 0)), body=((0, -12, 0), (0, 0, 0)), head=((8, 14, 0), (0, 0, 0)), r=(11, 21.5, -8), sword=((.45, .9, -.15), (0, 0, 1)), l=HIP, **legs(6, -8, 2, 0))
clip("waltz", 1.7, [(0, GUARD), (.12, COIL, "o"), (.17, PASS, "o"), (.42, PASS), (.62, AFTER, "o"), (.86, HOME.but(root=((0, 0, 0), (0, 0, 0)), **legs(4, -6, 2, 0))),
                    (1.16, SHUT.but(r=("t", -4.4, 14.6, -6.6), root=((0, 0, 0), (0, 0, 0)), **legs(4, -6, 2, 0))), (1.20, SHUT.but(root=((0, 0, 0), (0, -.4, 0)), **legs(4, -6, 2, 0)), "i"), (1.45, SHUT.but(root=((0, 0, 0), (0, -.4, 0)), **legs(4, -6, 2, 0))), (1.7, GUARD)])
# 6: the sheath under the chin is the violin and the blade is the bow.
VIOLIN = P(root=((0, 0, 0), (0, -.2, 0)), body=((-3, 14, 3), (0, 0, 0)), head=((10, 24, -12), (0, 0, 0)), l=(-10, 22.5, -11), sheath=((.72, .10, .68), UP), **legs(8, -10, 3, 8))
bow = lambda k: VIOLIN.but(r=(6.5 + 5 * k, 20.5 - 1.6 * k, -10 + 1.2 * k), sword=((-.90, .26, -.36), UP), body=((-3 + 7 * k, 14 + 11 * k, 3 - 5 * k), (0, 0, 0)), head=((10 + 4 * k, 24 - 6 * k, -12 - 4 * k), (0, 0, 0)))
clip("lullaby", 2.3, [(0, GUARD.but(sheath=(-.1, -.3, 1))), (.22, bow(-.7), "o"), (.62, bow(1)), (1.0, bow(-.8)), (1.32, bow(.9)), (1.55, bow(-.6)), (1.95, bow(1.1)), (2.3, GUARD.but(sheath=(-.1, -.3, 1)))])
# 7: the blade goes up like a baton and the time stops. The end is one slow sheathing.
BATON = GUARD.but(body=((-15, 10, 3), (0, 0, .8)), head=((-10, -8, 0), (0, 0, 0)), r=(8, 31, -5), sword=((-.05, 1, -.12), (0, 0, 1)), l=("t", -8.5, 13, 7), root=((0, 0, 0), (0, .2, 0)), **legs(4, -6, 2, 4))
clip("hush", .95, [(0, GUARD), (.30, BATON, "s"), (.46, BATON.but(r=(8, 32, -5))), (.54, BATON.but(r=(9, 13, -9), sword=((.3, -.8, -.7), UP), body=((24, 4, 0), (0, 0, -1))), "i"), (.70, BATON.but(r=(9, 11.5, -8), sword=((.3, -.85, -.5), UP), body=((27, 4, 0), (0, 0, -1)))), (.95, GUARD)])
FIN = P(line=True, root=((0, 0, 0), (0, 0, 0)), body=((6, 8, 0), (0, 0, 0)), head=((14, -6, 0), (0, 0, 0)), l=(-6.5, 14.8, -10.5), sheath=((-.80, -.20, -.02), UP), **legs(5, -7, 2, 4))


def slide(k):
    """k: how far the blade is in. The hand stays on the axis of the sheath."""
    axis = unit((-.80, -.20, -.02))
    mouth = np.array((-6.5, 14.8, -10.5)) - axis * 4.2
    return FIN.but(r=tuple(mouth - axis * 13.5 * (1 - k)), sword=(tuple(axis), UP), stretch=6)


clip("finale", 2.5, [(0, GUARD.but(sheath=(-.1, -.3, 1))), (.34, BATON.but(l=FIN["l"], sheath=FIN["sheath"], r=(12, 25, -9), sword=((.2, 1, -.1), (0, 0, 1))), "s"), (.62, slide(.06), "s"), (1.42, slide(.72), "s"), (1.60, slide(.90), "o"), (1.72, slide(.90)),
                     (1.76, slide(1), "i"), (2.05, slide(1).but(head=((4, 0, 0), (0, 0, 0)))), (2.5, GUARD.but(sheath=(-.1, -.3, 1)))])

# ---------------------------------------------------------------- in and out
GRIP = STAND.but(body=((4, 24, 0), (0, 0, 0)), head=((0, -22, 0), (0, 0, 0)), l=HIP, r=("t", -4.6, 13.9, -5.0), sword=((-.16, -.42, .9), UP), stretch=5, root=((0, 0, 0), (0, -1, 0)), **legs(14, -14, 3, 8))
clip("enter_mode_simple", .9, [(0, STAND), (.28, GRIP, "o"), (.40, GRIP.but(r=("t", -2, 14, -9))), (.52, OPEN, "o"), (.66, OPEN), (.9, GUARD)])
# A bow with the cane, a twirl, the draw and a salute.
CANE = STAND.but(l=(-6.8, 13, -9), sheath=((0, -1, -.05), (0, 0, -1)), r=(6.6, 13, 0), body=((0, 6, 0), (0, 0, 0)))
BOW = CANE.but(body=((58, 0, 0), (0, 0, 0)), head=((14, 0, 0), (0, 0, 0)), l=(-13, 17, 9), sheath=((-.4, .25, 1), UP), r=(2.5, 14.5, -13), root=((0, 0, 0), (0, -.4, 2.6)), right_leg=((14, 0, 2), (0, 0, 0)), left_leg=((-6, 0, -2), (0, 0, 0)))
FRONT = STAND.but(body=((0, 10, 0), (0, 0, 0)), l=(-6, 19, -10), sheath=((-.85, -.12, -.2), UP), r=(3, 20.5, -10.5), sword=((-.85, -.12, -.2), UP), head=((4, -8, 0), (0, 0, 0)), stretch=5)
SALUTE = STAND.but(body=((-2, 12, 0), (0, 0, 0)), head=((-3, -10, 0), (0, 0, 0)), r=(3.4, 22, -8.5), sword=((0, 1, -.1), (0, 0, 1)), l=("t", -7.5, 13, 5), **legs(4, -5, 2, 4))


def twirl(t0, t1, turns, at):
    n = 14
    return [(t0 + (t1 - t0) * k / n, CANE.but(l=at, sheath=((math.sin(-math.tau * turns * k / n), -math.cos(math.tau * turns * k / n), -.12), (0, 0, -1)), head=((-4, 14, 0), (0, 0, 0)), body=((-3, -8, 0), (0, 0, 0))), "l") for k in range(n + 1)]


clip("enter_mode_common", 3.1, [(0, CANE), (.12, CANE), (.42, BOW, "s"), (.78, BOW.but(head=((20, 0, 0), (0, 0, 0)))), (1.05, CANE.but(l=(-9, 22, -8)), "s")] + twirl(1.12, 1.72, 1, (-9, 22, -9)) +
     [(1.92, FRONT, "o"), (2.05, FRONT), (2.14, FRONT.but(r=(10, 21.5, -10), body=((0, -6, 0), (0, 0, 0))), "o"), (2.24, OPEN.but(l=(-12, 17, -4), sheath=((-.8, -.2, .3), UP), r=(15, 25, -5), sword=((.9, .6, -.1), UP)), "o"),
      (2.42, OPEN.but(l=(-12, 17, -4), sheath=((-.8, -.2, .3), UP), r=(15, 25, -5), sword=((.9, .6, -.1), UP))), (2.66, SALUTE.but(sheath=(-.1, -.3, 1)), "s"), (2.86, SALUTE.but(sheath=(-.1, -.3, 1))), (3.1, GUARD.but(r=(8, 14, -9), sword=(.2, -.5, -1), sheath=(-.1, -.3, 1)), "o")])
clip("enter_mode_common2", 1.5, [(0, GUARD), (.24, BATON, "s"), (.52, OPEN.but(r=(14, 14, -6), sword=((.7, -.7, -.3), UP)), "o"), (.62, OPEN.but(r=(14, 14, -6), sword=((.7, -.7, -.3), UP))), (.95, SALUTE, "s"), (1.2, SALUTE), (1.5, GUARD.but(r=(8, 14, -9), sword=(.2, -.5, -1)), "o")])
# The blade goes home, the head falls and the body hangs; the soul comes back like a hammer and the blade comes out white.
LIMP = P(root=((0, 0, 0), (0, -1.6, 1)), body=((30, 0, 5), (0, 0, 0)), head=((38, 6, 8), (0, 0, 0)), r=(7.5, 11.5, -6), l=(-8, 11, -5), right_leg=((12, 0, 3), (0, 0, 0)), left_leg=((-10, 0, -4), (0, 0, 0)))
JOLT = P(root=((6, 0, 0), (0, 1.2, 0)), body=((-26, 0, 0), (0, 0, 0)), head=((-32, 0, 0), (0, 0, 0)), r=(14, 17, 5), l=(-14, 17, 5), right_leg=((-6, 0, 4), (0, 0, 0)), left_leg=((-14, 0, -4), (0, 0, 0)))
FROST = P(root=((0, 0, 0), (0, -2.6, 0)), body=((10, 40, 0), (0, 0, 0)), head=((-6, -34, 0), (0, 0, 0)), l=(-9, 14, -5), sheath=((-.3, -.4, .9), UP), r=(9, 12, -15), sword=((.35, -.55, -.8), UP), right_leg=((42, 6, 5), (0, 0, 0)), left_leg=((-42, 6, -5), (0, 0, 0)))
END = FROST.but(root=((0, 0, 0), (0, -.6, 0)), body=((-2, 26, 0), (0, 0, 0)), head=((-6, -22, 0), (0, 0, 0)), r=(12.5, 27, -7), sword=((.45, .9, -.3), UP), l=("t", -8.5, 14, 6), sheath=(-.1, -.3, 1), **legs(12, -16, 4, 10))
S = dict(sword=((-.16, -.42, .9), UP))
clip("enter_mode_full", 4.6, [(0, GUARD), (.22, TURN, "s"), (.44, HOME, "s"), (.60, SHUT, "i"), (.80, SHUT.but(head=((26, 6, 0), (0, 0, 0)))), (1.15, LIMP, "s"), (1.8, LIMP.but(body=((33, 0, -4), (0, 0, 0)), head=((42, -4, -8), (0, 0, 0)), root=((0, 0, 0), (0, -2, 1.2)))), (2.42, LIMP),
                              (2.50, JOLT, "o"), (2.66, JOLT), (2.80, GRIP.but(root=((0, 0, 0), (0, -2.6, 1))), "o"), (2.88, GRIP.but(root=((0, 0, 0), (0, -2.8, 1)))), (2.96, FROST, "o"), (3.35, FROST), (3.85, END, "s"), (4.3, END), (4.6, GUARD.but(r=(8, 14, -9), sword=(.2, -.5, -1)), "o")])
clip("exit_mode_simple", 1.1, [(0, GUARD), (.22, TURN, "s"), (.42, HOME, "s"), (.70, SHUT, "s"), (.84, SHUT), (1.1, STAND)])
clip("exit_mode", 1.8, [(0, GUARD), (.26, BATON.but(r=(11, 24, -8), sword=((.5, .9, -.1), (0, 0, 1))), "s"), (.50, HOME, "s"), (1.10, HOME.but(r=("t", -4.4, 14.4, -6.2), head=((14, 24, 0), (0, 0, 0)))), (1.18, SHUT, "i"), (1.45, SHUT), (1.8, STAND)])

# draw: the blade is in the hand from then on. sheath: until then. hand: the sheath is held in this span.
TIMING = {
    "enter_mode_simple": dict(length=.9, draw=.36), "enter_mode_common": dict(length=3.1, draw=2.05, hand=[0, 2.66]), "enter_mode_common2": dict(length=1.5),
    "enter_mode_full": dict(length=4.6, sheath=.60, draw=2.88, impact=2.96), "exit_mode_simple": dict(length=1.1, sheath=.70), "exit_mode": dict(length=1.8, sheath=1.18),
    "hit3": dict(length=1.25, sheath=.66, draw=.92), "catch": dict(length=.8, hand=[.10, .26], sheath=.38, draw=.56), "throw": dict(length=.9, hand=[.05, .25]),
    "waltz": dict(length=1.7, sheath=1.20, draw=1.47), "lullaby": dict(length=2.3, hand=[.10, 2.15]), "finale": dict(length=2.5, hand=[.2, 2.3], sheath=1.76, draw=2.07),
}

# ---------------------------------------------------------------- first person
# Hands seen by the eyes: x to the right, y up and z ahead of the eye, in the same units.
def F(r, sword, l=(-13, -13, 7), sheath=None, **k):
    q = P(body=((0, 0, 0), (0, -6.5, 4)), r=(r[0], 28 + r[1], 3 - r[2]), sword=((sword[0], sword[1], -sword[2]), k.get("edge", UP)), l=(l[0], 28 + l[1], 3 - l[2]), stretch=9)
    if sheath:
        q["sheath"] = ((sheath[0], sheath[1], -sheath[2]), UP)
    return q


def fp(name, length, keys, loop=False):
    clip("fp_" + name, length, keys, loop)


FI = F((8, -8, 13), (-.30, .34, 1))
fp("idle", 3.2, [(0, FI), (1.6, F((8, -8.4, 13), (-.31, .30, 1))), (3.2, FI)], True)
fp("walk", .8333, [(0, FI), (.21, F((8.4, -8.7, 13), (-.29, .33, 1))), (.42, FI), (.62, F((7.6, -8.7, 13), (-.32, .33, 1))), (.8333, FI)], True)
FR = F((10.5, -9.5, 11), (-.55, .75, .6))
fp("run", .5833, [(0, FR), (.15, F((11, -10.4, 10), (-.55, .7, .6))), (.29, FR), (.44, F((9.8, -10.4, 12), (-.58, .75, .6))), (.5833, FR)], True)
FA = F((10, -6.5, 12), (-.35, .8, .8), (-11, -8, 11))
fp("jump", .6, [(0, FI), (.2, FA, "o"), (.6, FA)])
fp("fall", .6, [(0, FA), (.6, F((10, -5.8, 12), (-.35, .85, .8), (-11, -6.5, 11)))])
fp("fall_loop", 1.6, [(0, F((10, -5.8, 12), (-.35, .85, .8), (-11, -6.5, 11))), (.8, F((10.3, -5.3, 12), (-.35, .87, .8), (-11.4, -6, 11))), (1.6, F((10, -5.8, 12), (-.35, .85, .8), (-11, -6.5, 11)))], True)
FB = F((8.5, -6.5, 12), (-.95, .52, .12), (-7, -2.5, 13), edge=(0, .2, -1))
fp("defend_start", .25, [(0, FI), (.25, FB, "o")])
fp("defend_loop", 3, [(0, FB), (1.5, F((8.5, -6.8, 12), (-.95, .52, .12), (-7, -2.8, 13), edge=(0, .2, -1))), (3, FB)], True)
fp("hit1", .75, [(0, FI), (.07, F((9, -5.5, 6), (-.10, .10, 1)), "o"), (.14, F((3.2, -4.6, 22), (-.04, .10, 1)), "o"), (.30, F((3.6, -4.8, 21), (-.04, .10, 1))), (.75, FI)])
fp("hit2", .8, [(0, FI), (.09, F((-5, -3.5, 12), (-.9, .5, .3)), "o"), (.15, F((2, -4, 16), (-.1, .25, 1)), "l"), (.21, F((12, -6.5, 12), (.85, -.15, .6)), "o"), (.36, F((12.5, -7.4, 11), (.88, -.2, .5))), (.8, FI)])


def fj(x, y, back=False):
    return F((x + 4, y - 1.4, 10), (-.12, .10, 1)) if back else F((x, y, 21), (-.04, .08, 1))


FT = F((9, -4.5, 12), (.25, 1, .1), (-6, -9, 10), edge=(0, 0, -1))
FH = F((6.5, -5.2, 10.5), (-.93, -.34, .05), (-6.5, -9.4, 11), (-.93, -.34, .05))
FS = F((-2.6, -8.4, 10.9), (-.93, -.34, .05), (-6.5, -9.8, 11), (-.93, -.34, .05))
fp("hit3", 1.25, [(0, FI), (.08, fj(4, -4, True), "o"), (.14, fj(3, -2.6), "o"), (.20, fj(4, -4, True), "l"), (.26, fj(5, -6), "o"), (.32, fj(4, -4, True), "l"), (.39, fj(2.6, -4.6), "o"), (.50, FT), (.60, FH), (.66, FS, "i"), (.90, FS), (1.25, FI)])
fp("throw", .9, [(0, FI), (.12, F((10, -9, 10), (-.2, .3, 1), (-14.5, -4, 11), (.12, .05, 1)), "o"), (.25, F((11, -11, 7), (-.2, .3, 1), (-3.5, -4, 20), (.1, .05, 1)), "i"), (.45, F((11, -11, 7), (-.2, .3, 1), (-5, -8, 17), (.1, 0, 1))), (.9, FI)])
fp("catch", .8, [(0, FI), (.12, F((9, -8, 11), (-.3, .4, 1), (-5, -6, 15), (.3, .1, 1)), "o"), (.30, FH, "o"), (.38, FS, "i"), (.55, FS), (.8, FI)])


def fr(k):
    a = math.tau * k + math.pi / 2
    return F((4.5 + 2.6 * math.cos(a), -4.8 + 2.4 * math.sin(a), 15), (.24 * math.cos(a) - .06, .26 * math.sin(a) + .08, 1))


fp("pierce", 1.35, [(0, FI)] + [(.08 + .28 * k / 8, fr(k / 8), "l") for k in range(9)] + [(.52, F((9.5, -5, 4), (-.10, .08, 1), (-6, -6, 14)), "s"), (.57, F((2.4, -4.2, 25), (-.03, .07, 1)), "o"), (.85, F((2.8, -4.5, 23), (-.03, .07, 1))), (1.35, FI)])
FC = F((-6, -8, 11), (-.9, -.1, .3), (-8, -10, 10))
FL = F((13, -2.5, 11), (.8, .55, .5))
fp("cut", 1.0, [(0, FI), (.16, FC, "o"), (.27, FC), (.32, F((2, -4.5, 17), (-.1, .15, 1)), "i"), (.37, FL, "o"), (.60, FL), (1.0, FI)])
fp("cut_awake", 1.35, [(0, FI), (.16, FC, "o"), (.27, FC), (.32, F((2, -4.5, 17), (-.1, .15, 1)), "i"), (.36, FL, "o"), (.42, F((-6, -2, 11), (-.8, .6, .3)), "s"), (.47, F((2, -4, 17), (-.1, .1, 1)), "i"), (.51, F((12, -8, 12), (.85, -.3, .5)), "o"),
                       (.58, F((-5, 1, 11), (-.6, .8, .3)), "s"), (.63, F((2, -4, 17), (-.1, .1, 1)), "i"), (.68, F((11, -10, 12), (.8, -.5, .5)), "o"), (.95, F((11, -10, 12), (.8, -.5, .5))), (1.35, FI)])
fp("leap", 1.4, [(0, F((9, -11, 11), (-.2, .2, 1))), (.10, F((8, -1, 11), (-.1, 1, .3), (-8, -1, 11), edge=(0, 0, -1)), "o"), (.28, F((8, -10, 12), (-.2, .4, 1), (-8, -10, 12))), (.62, F((8, -10, 12), (-.2, .4, 1), (-8, -10, 12))), (.82, FA, "o"), (1.4, FA)])
fp("dive", .6, [(0, FA), (.14, F((2, -5.5, 14), (-.02, -.55, 1), (-1, -7, 13)), "s"), (.6, F((2, -5.5, 14), (-.02, -.55, 1), (-1, -7, 13)))])
fp("dive_land", .7, [(0, F((3, -10, 14), (-.02, -.8, 1), (-1, -11, 13))), (.25, F((3, -10, 14), (-.02, -.8, 1), (-1, -11, 13))), (.7, FI)])
fp("waltz", 1.7, [(0, FI), (.12, FC, "o"), (.17, F((3, -4.6, 21), (-.04, .08, 1)), "o"), (.42, F((3, -4.8, 20), (-.04, .08, 1))), (.62, FT, "o"), (.86, FH), (1.16, F((.4, -7.4, 10.8), (-.93, -.34, .05), (-6.5, -9.6, 11), (-.93, -.34, .05))), (1.20, FS, "i"), (1.45, FS), (1.7, FI)])
fb = lambda k: F((7 + 3 * k, -5.5 - 1.2 * k, 13), (-.92, .30, .22), (-8.5, -4.5, 14), (.80, .12, -.35))
fp("lullaby", 2.3, [(0, FI.but(sheath=((.8, .1, .3), UP))), (.22, fb(-.7), "o"), (.62, fb(1)), (1.0, fb(-.8)), (1.32, fb(.9)), (1.55, fb(-.6)), (1.95, fb(1.1)), (2.3, FI.but(sheath=((.8, .1, .3), UP)))])
fp("hush", .95, [(0, FI), (.30, F((5.5, -3, 12), (-.05, 1, .2), edge=(0, 0, -1)), "s"), (.46, F((5.5, -2, 12), (-.05, 1, .2), edge=(0, 0, -1))), (.54, F((8, -9, 13), (.1, -.35, 1)), "i"), (.70, F((8, -9, 13), (.1, -.35, 1))), (.95, FI)])


def fs(k):
    axis = unit((-.97, -.16, .10))
    m = np.array((-6.5, -6.4, 15.5)) - axis * 4.2
    return F(tuple(m - axis * 13.5 * (1 - k)), tuple(axis), (-6.5, -6.4, 15.5), tuple(axis))


fp("finale", 2.5, [(0, FI.but(sheath=((-.9, -.1, -.1), UP))), (.34, F((8, -3, 12), (.05, 1, .1), (-6.5, -7, 15), (-.97, -.16, .10), edge=(0, 0, -1)), "s"), (.62, fs(.06)), (1.42, fs(.72)), (1.60, fs(.90), "o"), (1.72, fs(.90)), (1.76, fs(1), "i"), (2.05, fs(1)), (2.5, FI.but(sheath=((-.9, -.1, -.1), UP)))])
fp("enter_mode_simple", .9, [(0, F((-3, -20, 12), (-.93, -.34, .05), (-6.5, -20, 11))), (.28, FS, "o"), (.40, FH), (.52, F((12, -6.5, 12), (.85, .1, .6)), "o"), (.66, F((12, -6.5, 12), (.85, .1, .6))), (.9, FI)])
fp("exit_mode_simple", 1.1, [(0, FI), (.22, FT), (.42, FH), (.70, FS), (.84, FS), (1.1, F((-3, -20, 12), (-.93, -.34, .05), (-6.5, -20, 11)))])
fp("exit_mode", 1.8, [(0, FI), (.26, FT), (.50, FH), (1.10, F((-.6, -7.7, 10.8), (-.93, -.34, .05), (-6.5, -9.6, 11))), (1.18, FS, "i"), (1.45, FS), (1.8, F((-3, -20, 12), (-.93, -.34, .05), (-6.5, -20, 11)))])

# see: when the eyes meet the sheath in the other hand.
for name, span in {"hit3": [.53, .95], "catch": [0, .6], "throw": [.04, .25], "waltz": [.68, 1.5], "lullaby": [.08, 2.18], "finale": [.2, 2.3], "enter_mode_simple": [0, .5],
                   "exit_mode_simple": [.3, 1.1], "exit_mode": [.38, 1.8]}.items():
    TIMING[name]["see"] = span
