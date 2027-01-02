"""Boxe: couro, osso, fogo e uma Fenix."""
import numpy as np

from base import flesh, slam, stones
from som import *


def flame(v, dur, semi=5, lo=130, hi=6000): return norm(bp(long('fogo', dur, *(semi if isinstance(semi, tuple) else (semi,)), start=v.r.uniform(0, 1.5)), lo, hi))
def whump(v, dur=.5): return mix((v.sub(110, 42, dur, .12, 3), 0), (env(flame(v, dur, (2, 9), 90, 3000), (0, 0), (.03, 1), (dur, 0)), 0))


# ---------------------------------------------------------------- luvas
def glove_swing(v): return mix((v.air(v.about(.22), 240, 2600, .48, 1.9), 0), (bp(src('sopro2', .03, .29, 1 + v.near(1)), 180, 5200), -2), (hp(src('palma', 0, .06, -7), 600), -17, .10))
def glove_heavy(v): return mix((v.air(v.about(.36), 170, 2100, .6, 1.8), 0), (bp(src('sopro2', 0, .32, -3 + v.near(1)), 110, 4200), -1, .05), (v.air(.2, 900, 5200, .6, 2.6), -10, .10))
def glove_tap(v): return v.room(mix((punch(bp(src('abafado2', 0, .2, 4 + v.near(1)), 160, 5200)), 0), (hp(src('palma', 0, .14, -7), 300), -3), (v.scatter([v.snap(1800, 9000, .014, .004)], .18, 9), -13, .02)), .2, -17)
def hit_glove(v):
    """Couro cheio na carne: grave e seco, sem estalo de chicote."""
    return v.room(mix((flesh(v, -2), 0), (punch(bp(src('abafado', 0, .25, 3 + v.near(1)), 110, 3600), .02, 1.4), -1), (bell(src('chute', 0, .2, 2), 180, 5), -8), (hp(src('palma', 0, .12, -8 + v.near(1)), 500), -9)), .2, -19)
def glove_boom(v): return v.room(mix((punch(src('tapa3', 0, .4, -11 + v.near(.5)), .02, 1.5), 0), (punch(src('impacto', 0, .6, -1)), -3), (drive(src('bumbo', 0, .5, 3), 2), -6), (v.sub(140, 44, .4, .11, 3), -2), (v.air(.4, 200, 3600, .08, 1.4), -7)), .4, -16)


# ---------------------------------------------------------------- 1, 2, 3, 4
def boxe_rise(v): return v.room(mix((slam(v), -5), (env(v.air(.75, 260, 5200, .5, 1.5), (0, .4), (.3, 1), (.75, 0)), 0), (env(norm(bp(long('vento2', .7, -4, 9), 200, 6500)), (0, 0), (.25, 1), (.7, 0)), -2)), .35, -16)
def rise_fire(v): return v.room(mix((boxe_rise(v), -3), (whump(v, .6), -1), (env(flame(v, 1.3, (-1, 9)), (0, .2), (.12, 1), (1.3, 0)), 0), (fade(src('rojao', 0, .8, -5), .5), -5)), .6, -14)
def fire_bolt(v): return v.room(mix((punch(bp(src('rojao', 0, .3, 2 + v.near(1)), 180, 5000)), -3), (env(flame(v, .42, (9, 2)), (0, 0), (.02, 1), (.42, 0)), 0), (v.air(.34, 400, 5200, .12, 1.5), -3)), .25, -18)
def head_grab(v): return v.room(mix((hp(src('palma', 0, .2, -6), 250), 0), (bp(src('fita', 0, .2, -4), 250, 5000), -8), (src('abafado2', 0, .2, 2), -2, .03)), .15, -20)
def knee_crack(v): return v.room(mix((punch(src('tapa3', 0, .4, -7)), 0), (punch(src('tronco', 0, .35, 2)), -5), (src('madeira', 0, .16, -5), -6, .006), (v.scatter([v.snap(700, 5200, .016, .004)], .12, 9), -8, .004), (v.sub(170, 52, .3, .09, 3), -3)), .35, -16)
def palm_touch(v): return v.room(mix((src('abafado2', 0, .2, 6), 0), (env(v.air(.34, 300, 5200, .92, 1.7), (0, 0), (.3, 1)), -1), (env(flame(v, .34, (-2, 10)), (0, 0), (.3, 1), (.34, 0)), -5)), .2, -19)
def palm_fire(v): return v.room(mix((fade(src('estouro', 0, .9, -1), .4), 0), (whump(v, .7), -1), (env(flame(v, 1.6, (8, -3)), (0, .3), (.04, 1), (1.6, 0)), 0), (v.air(.9, 220, 6200, .08, 1.3), -3), (punch(src('tapa3', 0, .4, -8)), -3)), .8, -14)
def dash_low(v): return v.room(mix((slam(v), -9), (v.air(.5, 220, 3200, .25, 1.5), 0), (bp(src('sopro', 0, .4, -3), 140, 6000), -4), (src('abafado', 0, .2, 2), -6)), .2, -19)
def dash_fire(v): return v.room(mix((dash_low(v), -1), (env(flame(v, .9, (7, 1)), (0, 0), (.06, 1), (.9, 0)), 0), (whump(v, .4), -5)), .3, -17)


# ---------------------------------------------------------------- 5 e 6
def hadou_charge(v):
    """Tres pulsos que sobem de tom enquanto a bola cresce."""
    d = .78
    parts = [(env(norm(bp(long('vidro_canta', .24, -14 + 4 * i), 180, 5200)), (0, 0), (.16, 1), (.24, 0)), -9, .2 * i) for i in range(3)]
    return v.room(mix(*parts, (env(v.air(d, 180, 6400, .96, 1.5), (0, .2), (d - .02, 1), (d, 0)), -1), (env(flame(v, d, (-6, 9)), (0, .1), (d - .02, 1), (d, 0)), 0)), .3, -17)
def hadou(v): return v.room(mix((fade(src('estouro', 0, .8, 1), .4), -1), (whump(v, .7), 0), (env(flame(v, 1.5, (6, -2)), (0, .3), (.05, 1), (1.5, 0)), 0), (v.air(1.0, 240, 5200, .1, 1.2), -2), (env(norm(bp(long('vento2', 1.2, 4, -4), 200, 5000)), (0, 0), (.08, 1), (1.2, 0)), -5)), .7, -14)
def hadou_boom(v): return v.room(mix((fade(src('estouro', 0, 1.2, -4), .6), 0), (fade(src('rojao', 0, .9, -5), .5), -1), (env(flame(v, 2, (7, -4)), (0, .4), (.03, 1), (2, 0)), -1), (v.sub(115, 34, .9, .24, 3), 0), (stones(v, .8, 22), -13, .07)), 1, -13)
def heat_rise(v): return v.room(mix((env(v.air(.72, 150, 5600, .97, 1.5), (0, .1), (.7, 1), (.72, 0)), 0), (env(norm(whoosh_rev(bp(src('prato', 0, .7, -4), 300, 8000), .72)), (0, 0), (.7, 1), (.72, 0)), -7), (env(flame(v, .72, (-8, 4)), (0, .2), (.7, 1), (.72, 0)), -3)), .2, -18)
def air_crack(v):
    """O ar racha como vidro grosso, e tudo para por um instante."""
    return v.room(mix((punch(src('vidro', 0, .5, -7)), 0), (punch(src('vidro3', 0, .5, -11)), -2, .03), (fade(src('estalo_raio', 0, .6, 3), .3), -4), (punch(src('tapa3', 0, .4, -10)), -2), (v.scatter([v.snap(1500, 9000, .02, .005)], .25, 18), -9, .03), (v.sub(95, 40, .4, .12, 3), -3)), .5, -15)
def air_break(v): return v.room(mix((fade(src('estouro', 0, 1.2, -6), .6), 0), (punch(src('vidro', 0, .5, -10)), -5), (src('vidro3', 0, .5, -5), -8, .05), (fade(src('estalo_raio', 0, 1.4, -4), .9), -3), (env(flame(v, 2.4, (9, -5)), (0, .3), (.04, 1), (2.4, 0)), 0), (v.air(1.4, 180, 7000, .07, 1.2), -2), (v.sub(100, 30, 1.2, .34, 3), 0)), 1.2, -12)
def cinder_pop(v): return v.room(mix((punch(bp(src('rojao', 0, .25, 5 + v.near(2)), 200, 6000)), 0), (env(flame(v, .4, (10, 3)), (0, 0), (.02, 1), (.4, 0)), -1)), .25, -18)


# ---------------------------------------------------------------- brasa
def ember_full(v): return v.room(mix((env(flame(v, .7, (-2, 10)), (0, 0), (.10, 1), (.7, 0)), 0), (v.ring([(523, .35, 1), (784, .3, .7), (1568, .16, .3)], .8, .01), -9), (punch(bp(src('rojao', 0, .3, 1), 150, 4000)), -4)), .35, -17)
def glove_kindle(v): return v.room(mix((glove_tap(v), -2), (whump(v, .6), 0), (env(flame(v, 1.0, (-1, 8)), (0, .1), (.08, 1), (1.0, 0)), 0)), .4, -16)


# ---------------------------------------------------------------- a Fenix
def cry(v, dur, f0, f1, f2):
    """O grito: um tom que sobe, segura e cai, com a garganta tremendo."""
    n = n_(dur)
    u = np.linspace(0, 1, n)
    f = np.interp(u, [0, .12, .45, 1], [f0, f1, f1 * .97, f2]) * (1 + .018 * np.sin(2 * np.pi * 27 * u * dur) + .01 * np.sin(2 * np.pi * 11 * u * dur))
    w = 2 * np.pi * np.cumsum(f) / SR
    tone = sum(a * np.sin(k * w + .6 * np.sin(w * .5)) for k, a in ((1, 1), (2, .62), (3, .38), (4, .2), (5, .12)))
    breath = norm(bp(v.noise(dur), f1 * .8, f1 * 3.2)) * .22
    return env(norm(tone * (.8 + .2 * np.sin(2 * np.pi * 41 * u * dur)) + breath), (0, 0), (.04, 1), (dur * .5, .8), (dur, 0))


def wingbeat(v): return env(v.air(.34, 110, 1500, .35, 1.5), (0, 0), (.12, 1), (.34, 0))
def phoenix_kindle(v): return v.room(mix((env(flame(v, .95, (-9, 5)), (0, .1), (.85, 1), (.95, .3)), 0), (env(v.air(.95, 120, 4200, .95, 1.4), (0, 0), (.9, 1)), -2), (v.ring([(196, .6, 1), (294, .5, .8), (392, .4, .5)], .95, .2), -9), (slam(v), -6)), .4, -16)
def phoenix_cry(v): return v.room(mix((cry(v, 1.15, 900, 1750, 1050), -3), (cry(v, 1.0, 1350, 2620, 1500), -11, .03), (whump(v, .8), -2), (wingbeat(v), -1), (wingbeat(v), -3, .32), (env(flame(v, 1.5, (2, 7)), (0, .2), (.1, 1), (1.5, 0)), -2)), 1.4, -11, 7000)
def phoenix_fly(v): return v.room(mix((cry(v, .9, 1100, 1980, 1250), -8, .05), (fade(src('estouro', 0, .8, 0), .4), -3), *[(wingbeat(v), -2 - .6 * i, .30 * i) for i in range(4)], (env(flame(v, 2.0, (8, 1)), (0, .3), (.06, 1), (1.3, .6), (2.0, 0)), 0), (env(v.air(1.6, 200, 6000, .2, 1.2), (0, 1), (1.6, 0)), -3)), .9, -13)
def phoenix_crash(v): return v.room(mix((fade(src('estouro', 0, 1.3, -8), .7), 0), (fade(src('rojao', 0, 1, -8), .6), 0), (punch(src('tapa3', 0, .5, -11)), -2), (cry(v, 1.3, 1500, 1750, 620), -11, .08), (env(flame(v, 3, (9, -6)), (0, .4), (.04, 1), (3, 0)), 0), (v.air(1.6, 160, 7000, .05, 1.2), -2), (v.sub(92, 27, 1.5, .42, 3), 1), (stones(v, 1.2, 30), -12, .1)), 1.6, -11)
def phoenix_rebirth(v): return v.room(mix((env(flame(v, .5, (-8, 8)), (0, 0), (.36, 1), (.5, 0)), -3), (cry(v, 1.4, 1000, 2100, 1400), -6, .30), (fade(src('estouro', 0, 1.2, -3), .6), -1, .35), (v.ring([(392, 1, 1), (588, .9, .7), (784, .8, .6), (1176, .5, .3)], 1.8, .05), -9, .35), (env(flame(v, 2.4, (8, -2)), (0, .3), (.05, 1), (2.4, 0)), -1, .33), (v.sub(100, 34, 1, .28, 3), -1, .35)), 1.5, -11, 7000)


def boxe_charge(v):
    """O calor sobe do chao, um coracao bate cada vez mais perto, e o grito dela vem de longe."""
    d, parts, at, gap = 2.9, [], .1, .62
    while at < d - .15:
        parts += [(punch(bp(src('bumbo', 0, .4, 2), 40, 900)), -5 + 4 * at / d, at), (bp(src('bumbo2', 0, .3, 4), 40, 900), -11 + 4 * at / d, at + .13)]
        at += gap
        gap = max(.26, gap * .86)
    return v.room(mix(*parts, (env(flame(v, d, (-9, 7)), (0, .05), (1.2, .25), (d - .05, 1), (d, 0)), 0), (env(v.air(d, 130, 6500, .97, 1.4), (0, 1)), -4), (env(cry(v, 1.2, 700, 1300, 900), (0, 0), (.6, 1), (1.2, 0)), -17, 1.5)), .5, -16)
def boxe_awaken(v): return v.room(mix((fade(src('estouro', 0, 1.3, -6), .7), 0), (fade(src('rojao', 0, 1, -8), .6), 0), (cry(v, 1.7, 950, 1900, 900), -6, .06), (cry(v, 1.5, 1420, 2850, 1350), -14, .1), (env(flame(v, 3.2, (9, -6)), (0, .4), (.05, 1), (3.2, 0)), 0), *[(wingbeat(v), -4, .3 + .42 * i) for i in range(4)], (v.sub(96, 29, 1.5, .4, 3), 1), (v.air(1.5, 180, 7000, .05, 1.2), -3)), 1.8, -11, 7000)


SOUNDS = {
    'glove_swing': (glove_swing, 3, -21), 'glove_heavy': (glove_heavy, 2, -18), 'glove_boom': (glove_boom, 2, -13), 'glove_tap': (glove_tap, 2, -18), 'hit_glove': (hit_glove, 4, -16),
    'boxe_rise': (boxe_rise, 1, -14), 'rise_fire': (rise_fire, 1, -12), 'fire_bolt': (fire_bolt, 3, -17.5), 'head_grab': (head_grab, 1, -18), 'knee_crack': (knee_crack, 2, -12.5), 'palm_touch': (palm_touch, 1, -19), 'palm_fire': (palm_fire, 1, -11),
    'dash_low': (dash_low, 1, -17), 'dash_fire': (dash_fire, 1, -15.5), 'hadou_charge': (hadou_charge, 1, -16), 'hadou': (hadou, 1, -12), 'hadou_boom': (hadou_boom, 1, -11), 'heat_rise': (heat_rise, 1, -17), 'air_crack': (air_crack, 1, -12.5),
    'air_break': (air_break, 1, -9.5), 'cinder_pop': (cinder_pop, 3, -18.5), 'ember_full': (ember_full, 1, -17), 'glove_kindle': (glove_kindle, 1, -14), 'phoenix_kindle': (phoenix_kindle, 1, -15.5), 'phoenix_cry': (phoenix_cry, 1, -11.5),
    'phoenix_fly': (phoenix_fly, 1, -12), 'phoenix_crash': (phoenix_crash, 1, -8.5), 'phoenix_rebirth': (phoenix_rebirth, 1, -10), 'boxe_awaken': (boxe_awaken, 1, -9), 'boxe_charge': (boxe_charge, 1, -15.5),
}
