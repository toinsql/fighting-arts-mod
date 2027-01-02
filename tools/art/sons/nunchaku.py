"""Nunchaku: madeira que estala, corrente que chacoalha, e do outro lado os fantasmas e a minhoca."""
from base import flesh, slam, stones
from som import *


def links(v, dur, count, semi=0):
    """Elos pequenos batendo um no outro."""
    return v.scatter([dec(hp(src('ferro2', 0, .09, 11 + semi), 1800), .018), dec(hp(src('bigorna3', 0, .1, 14 + semi), 2400), .02), v.snap(3800, 13000, .012, .003)], dur, count, .8, 4, .5)


def stick(v, semi=0): return mix((punch(src('madeira', 0, .2, -3 + semi + v.near(.8)), .012, 1.6), 0), (dec(src('tronco2', 0, .2, 7 + semi), .05), -5), (v.snap(1500, 8000, .018, .004), -6))


def soul(v, dur, *semis):
    """Vozes que nao estao aqui."""
    a = env(norm(hp(lp(long('assombro', dur, *semis), 4200), 260)), (0, 0), (dur * .25, 1), (dur, 0))
    b = env(norm(hp(long('coral', dur, *[s + 7 for s in semis]), 300)), (0, 0), (dur * .35, 1), (dur, 0))
    return mix((a, 0), (b, -5), (env(v.air(dur, 900, 5200, .3, 1.5), (0, 0), (dur * .3, 1), (dur, 0)), -11))


def pop_up(v, lo, hi, dur=.16): return v.sub(lo, hi, dur, dur * .5)


def chuck_swing(v): return mix((v.air(v.about(.17), 1100, 7600, .45, 2.3), 0), (bp(src('sopro2', .02, .2, 11 + v.near(1)), 600, 9000), -3), (links(v, .12, 6), -9, .02))
def chuck_hit(v): return v.room(mix((stick(v, 2), 0), (flesh(v, 3), -2), (links(v, .14, 7), -10, .012)), .18, -19)
def chuck_rattle(v): return v.room(mix((links(v, .34, 22), 0), (stick(v, 5), -5), (stick(v, 3), -4, .15), (v.air(.3, 700, 4200, .3, 1.5), -10)), .22, -18)
def chuck_mill(v): return mix((v.air(.21, 420, 3800, .5, 2), 0), (bp(src('sopro2', 0, .22, 5 + v.near(1)), 260, 7000), -2), (links(v, .16, 7, -2), -11, .03))
def chuck_disc(v): return v.room(mix((v.air(.42, 700, 6400, .12, 1.8), 0), (env(v.ring([(1318, .3, 1), (1976, .22, .6), (2637, .16, .4)], .45, .01), (0, .3), (.1, 1), (.45, 0)), -10), (soul(v, .4, 5, -2), -9)), .4, -15)


def chuck_cyclone(v):
    d = 1.6
    turns = [(v.air(.24, 300 + 70 * i, 2600 + 420 * i, .5, 2), -5 + .6 * i, .05 + sum(.25 - .012 * k for k in range(i))) for i in range(7)]
    return v.room(mix((env(v.air(d, 200, 3600, .7, 1.4), (0, .2), (1.3, 1), (d, 0)), -2), *turns, (links(v, 1.4, 46), -14), (env(norm(bp(long('vento2', d, -2, 5), 250, 5000)), (0, 0), (1.3, 1), (d, 0)), -6)), .5, -16)


def chuck_throw(v): return v.room(mix((v.air(.4, 260, 6400, .12, 1.5), 0), (punch(src('impacto', 0, .5, 3)), -2), (stick(v, -2), -2), (v.sub(170, 60, .3, .08), -5), (links(v, .3, 14), -13, .03)), .4, -15)
def chuck_slam(v): return v.room(mix((stick(v, -4), 0), (punch(src('impacto', 0, .5, 2 + v.near(.6))), -1), (links(v, .22, 12, -2), -8, .01), (stones(v, .4, 20, 2), -6, .02), (v.sub(150, 62, .22, .06), -7)), .3, -17)
def chuck_stomp(v): return v.room(mix((slam(v), 0), (stones(v, .8, 40), -4, .03), (v.air(.5, 220, 2600, .1, 1.5), -5, .02), (v.sub(115, 42, .45, .12, 3), -4)), .5, -15)
def chuck_copter(v):
    d = .95
    chops = [(v.air(.11, 380, 2600, .5, 2.2), -3, .02 + i * .09) for i in range(10)]
    return mix((env(v.air(d, 260, 2200, .5, 1.3), (0, .3), (.3, 1), (d, 0)), -5), *chops, (links(v, .8, 20), -17))


def echo_store(v): return v.room(mix((v.ring([(880, .22, 1), (1320, .18, .7), (2640, .09, .3)], .4, .006), 0), (soul(v, .36, 9, 14), -7)), .6, -12, 7000)
def echo_strike(v): return v.room(mix((stick(v, 6), 0), (v.air(.22, 1400, 8000, .2, 2), -3), (soul(v, .34, 10, 2), -6), (v.ring([(1760, .12, 1), (2637, .08, .5)], .2, .002), -13)), .5, -13)
def ghost_out(v):
    """O corpo vira fumaca e sobram os outros."""
    return v.room(mix((v.air(.6, 300, 6400, .2, 1.4), 0), (soul(v, .9, -3, 9), -2), (pop_up(v, 90, 420), -5), (links(v, .3, 12), -14)), .9, -12)
def ghost_pop(v): return v.room(mix((v.air(.3, 600, 7200, .08, 1.6), 0), (v.snap(500, 4200, .05, .014), -2), (pop_up(v, 220, 760, .12), -5), (soul(v, .5, 8, -6), -6, .02)), .6, -13)


def portal_open(v):
    d = 1.3
    return v.room(mix((env(drive(norm(bp(long('assombro', d, -9, 2), 240, 3600)), 2), (0, 0), (.5, 1), (d, 0)), 0), (stones(v, 1, 40, 1), -6), (env(norm(bp(long('gongo_raspa', d, -5, 3), 300, 6000)), (0, 0), (.45, 1), (d, 0)), -7), (v.sub(80, 120, .8, .4, 3), -10)), .9, -13, 4200)


def worm_roar(v):
    """Um bicho grande demais cantando de dentro da terra."""
    d = 1.5
    throat = env(drive(norm(mix((long('fera', d, -9, -3, -12), 0), (long('mugido', d, -5, 2, -8), -3))), 2.2), (0, 0), (.16, 1), (1.0, .8), (d, 0))
    return v.room(mix((throat, 0), (soul(v, d, -5, 4, -9), -3), (stones(v, .9, 36, -1), -9)), 1.1, -12, 4200)


def worm_bite(v):
    jaws = mix((punch(src('tronco', 0, .4, -5)), 0), (stick(v, -9), 0), (hp(src('tapa', 0, .3, -8), 300), -1), (v.snap(900, 6400, .04, .008), -4))
    return v.room(mix((jaws, 0), (jaws, -4, .045), (v.sub(140, 56, .26, .07), -5), (soul(v, .5, -4, -12), -9, .03)), .4, -15)


def worm_crash(v):
    return v.room(mix((slam(v), 0), (fade(src('estouro', 0, 1, -5), .5), -2), (stones(v, 1.5, 84, -2), -3, .05), (v.sub(108, 32, .9, .24, 3), -1), (soul(v, 1.3, 2, -10), -7, .04)), .9, -13)


def giant_fall(v):
    d = .8
    return v.room(mix((env(v.air(d, 2600, 180, .9, 1.5), (0, .1), (.75, 1), (d, .3)), 0), (env(norm(lp(long('cine', d, 4, -12), 1400)), (0, .1), (.75, 1), (d, .4)), -3)), .5, -16)
def giant_stomp(v):
    return v.room(mix((fade(src('impacto', 0, 1.2, -7), .5), 0), (slam(v), -1), (fade(src('estouro', 0, 1.3, -8), .7), -1), (stones(v, 1.7, 110, -4), -3, .05), (v.sub(92, 26, 1.3, .34, 3), 1), (dec(src('gongo', 0, 3, -12), .9), -8)), 1.2, -12)


def link_join(v):
    clank = mix((dec(src('bigorna', 0, .9, -7), .25), 0), (dec(src('ferro', 0, .6, -5), .16), -2), (links(v, .5, 26, -5), -5))
    return v.room(mix((clank, 0), (clank, -3, .09), (soul(v, 1.1, -7, 5), -3), (v.sub(120, 52, .5, .14, 3), -4)), 1, -12)
def link_sweep(v): return v.room(mix((v.air(.75, 130, 2600, .45, 1.4), 0), (env(norm(bp(src('vento2', .6, .75, -7), 90, 2600)), (0, 0), (.35, 1), (.75, 0)), -2), (links(v, .6, 30, -7), -9), (soul(v, .8, -8, -2, -10), -6), (v.sub(74, 50, .5, .2, 3), -6)), .7, -13)
def link_crash(v):
    """A casa inteira cai: madeira, corrente, terra, e as almas saindo."""
    clank = mix((dec(src('bigorna', 0, 1.4, -11), .4), 0), (dec(src('ferro', 0, .6, -9), .2), -2), (links(v, .9, 60, -6), -4))
    return v.room(mix((fade(src('impacto', 0, 1.3, -8), .5), 0), (slam(v), 0), (fade(src('estouro', 0, 1.4, -8), .7), 0), (clank, -4), (stones(v, 2.2, 130, -4), -3, .06), (v.sub(90, 25, 1.6, .42, 3), 1), (soul(v, 2.2, -5, 7), -4, .12), (dec(src('gongo', 0, 4, -10), 1.2), -7)), 1.6, -12)


def nunchaku_charge(v):
    """O giro acelera ate virar um zumbido so, e as vozes chegam perto."""
    d, at, turns = 2.9, 0, []
    gap = .3
    while at < d - .16:
        turns.append((v.air(.18, 380 + 420 * at, 2600 + 1500 * at, .5, 2), -9 + 2.2 * at, at))
        at, gap = at + gap, max(.055, gap * .9)
    up = lambda x: env(fit(x, n_(d)), (0, 0), (.6, .3), (d - .08, 1), (d, 0))
    return v.room(mix(*turns, (up(norm(hp(lp(long('assombro', d, -12, 2), 2600), 120))), -3), (up(norm(hp(long('coral', d, -7, 5), 260))), -6), (up(v.air(d, 240, 7600, .95, 1.5)), -7), (links(v, 2.6, 80), -17)), .8, -14)


def nunchaku_awaken(v):
    """Todos os fantasmas entram no corpo de uma vez."""
    hits = [(stick(v, 5 - i * 2), -3, i * .035) for i in range(4)]
    return v.room(mix(*hits, (fade(src('estouro', 0, 1.3, -5), .6), 0, .1), (slam(v), 0, .1), (soul(v, 2.6, 7, -5), -1, .08), (dec(src('sino', 0, 3, -5), .9), -6, .1), (v.air(1.5, 180, 8600, .06, 1.2), -2, .1), (v.sub(96, 30, 1.5, .42, 3), 1, .1)), 1.7, -12)


SOUNDS = {
    'chuck_swing': (chuck_swing, 3, -21.5), 'chuck_hit': (chuck_hit, 4, -16.5), 'chuck_rattle': (chuck_rattle, 2, -20), 'chuck_mill': (chuck_mill, 3, -20), 'chuck_disc': (chuck_disc, 2, -19),
    'chuck_cyclone': (chuck_cyclone, 1, -15.5), 'chuck_throw': (chuck_throw, 1, -14), 'chuck_slam': (chuck_slam, 2, -14.5), 'chuck_stomp': (chuck_stomp, 2, -13), 'chuck_copter': (chuck_copter, 1, -20),
    'echo_store': (echo_store, 1, -23), 'echo_strike': (echo_strike, 3, -17.5), 'ghost_out': (ghost_out, 1, -16), 'ghost_pop': (ghost_pop, 2, -17),
    'portal_open': (portal_open, 1, -15.5), 'worm_roar': (worm_roar, 1, -13.5), 'worm_bite': (worm_bite, 2, -13.5), 'worm_crash': (worm_crash, 1, -11.5),
    'giant_fall': (giant_fall, 1, -17), 'giant_stomp': (giant_stomp, 1, -11), 'link_join': (link_join, 1, -13.5), 'link_sweep': (link_sweep, 1, -14), 'link_crash': (link_crash, 1, -9.5),
    'nunchaku_charge': (nunchaku_charge, 1, -15), 'nunchaku_awaken': (nunchaku_awaken, 1, -9.5),
}
