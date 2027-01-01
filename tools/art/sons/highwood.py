"""Highwood: corda, madeira, penas e os seis elementos."""
import numpy as np

from base import flesh, stones
from enxada import caw, creak
from kungfu import flow
from materia import zap
from som import *


def string(v, semi=0, dur=.7): return hp(src('koto', 0, dur, -9 + semi + v.near(.6)), 90)


def arrow_take(v): return mix((v.scatter([v.snap(700, 5000, .02, .006), src('madeira2', 0, .03, 2)], .12, 7, 1, 4, .2), 0), (v.air(.14, 900, 6500, .5, 2), -6))


def bow_draw(v):
    """O arco verga: a madeira range e a corda sobe de tom."""
    groan = env(creak(v, .75, -3, 5, 8), (0, .2), (.5, 1), (.75, 0))
    tense = env(norm(hp(long('arco_g', .75, -8, 0), 200)), (0, 0), (.6, 1), (.75, 0))
    return mix((groan, 0), (tense, -13), (src('madeira2', 0, .05, -6), -8))


def bow_shot(v):
    """Solta: a corda bate, a madeira responde e a flecha vai embora."""
    return v.room(mix((punch(string(v, 0)), 0), (src('koto_bate', 0, .3, 0), -4), (hp(src('tapa', 0, .1, -3), 600), -5), (v.air(.38, 1200, 9000, .08, 1.8), -2, .01), (env(v.ring([(1900, .2, 1), (2600, .15, .6)], .35, .03), (0, 0), (.06, 1), (.3, 0)), -22)), .3, -18)


def bow_fan(v):
    shots = [(mix((string(v, i, .5), 0), (v.air(.34, 1100, 9000, .1, 1.8), -2)), -1.5 - .5 * i, .018 * i) for i in range(4)]
    return v.room(mix(*shots, (hp(src('tapa', 0, .1, -5), 500), -3)), .35, -17)


def rope_shot(v): return v.room(mix((string(v, -3), -2), (v.air(.5, 500, 4200, .1, 1.5), -1), (env(norm(src('catraca', 0, .55, 4)), (0, 1), (.5, .2), (.55, 0)), -9)), .25, -19)
def rope_pin(v): return v.room(mix((src('madeira2', 0, .2, -7), 0), (src('tronco2', 0, .3, -2), -2), (env(src('koto_bate', 0, .6, -3), (0, 1), (.5, 0)), -6), (creak(v, .25, 2, 6), -9, .04)), .3, -17)
def rope_ride(v): return v.room(mix((v.air(.45, 300, 3400, .4, 1.5), 0), (creak(v, .3, 0, 5), -6), (v.snap(300, 2200, .05, .015), -4)), .2, -20)


def arrow_fire(v): return v.room(mix((env(norm(bp(long('fogo', .8, 5), 150, 6000)), (0, 0), (.03, 1), (.8, 0)), 0), (src('brasas', 1, .8, 0), -7, .05), (v.air(.4, 250, 3000, .1, 1.5), -4)), .3, -18)
def arrow_ice(v): return v.room(mix((src('vidro3', 0, .7, 4), 0), (v.scatter([src('vidro', .1, .06, 9), src('vidro2', .2, .06, 8)], .5, 20, 1.4, 5), -4), (v.air(.5, 1500, 9000, .15), -8)), .5, -14)
def arrow_gust(v): return v.room(mix((v.air(.9, 180, 4200, .15, 1.2), 0), (env(norm(bp(long('vento2', .9, 3, -5), 200, 6000)), (0, .2), (.1, 1), (.9, 0)), -1)), .5, -16)
def arrow_bolt(v): return v.room(mix((fade(src('estalo_raio', 0, 1.2, 0), .7), 0), (v.snap(1500, 14000, .07, .015), -2), (v.sub(125, 42, .35, .09, 3), -6)), .7, -14)
def arrow_web(v): return v.room(mix((v.scatter([v.snap(800, 5200, .03, .01), v.snap(300, 1800, .05, .018)], .35, 22, 1.3, 5), 0), (env(creak(v, .35, 8, 2), (0, 1), (.35, 0)), -8), (src('bolhas', .3, .3, 4), -7)), .2, -19)


def steam(v): return v.room(env(norm(bp(v.noise(.9), 1800, 12000)), (0, 0), (.03, 1), (.9, 0)), .3, -16)


def storm_call(v):
    """As flechas sobem e o ceu escurece."""
    up = [(v.air(.6, 900, 8000, .2, 1.5), -3 - i, .05 * i) for i in range(5)]
    return v.room(mix((string(v, -4), 0), *up, (env(src('trovao', 0, 3, -5), (0, 0), (.8, 1), (2.6, 0)), -3, .5), (env(long('vento', 2.4, -3, 3), (0, 0), (1.6, 1), (2.4, .1)), -6, .4)), .9, -13)


def arrow_rain(v):
    """A chuva de flechas: dezenas de assobios e batidas na madeira."""
    thud = [src('madeira2', 0, .08, -6), src('tronco2', 0, .07, -2), mix((v.snap(300, 2600, .05, .014), 0), (src('madeira', 0, .06, -8), -2))]
    hiss = [v.air(.2, 1500, 9500, .75, 2), v.air(.24, 1100, 8000, .8, 2)]
    d = 2.6
    shape = lambda x: env(fit(x, n_(d)), (0, .4), (.15, 1), (d - .5, 1), (d, 0))
    return v.room(mix((shape(v.scatter(hiss, d, 58, 1, 5, 0)), 0), (shape(v.scatter(thud, d, 62, 1, 6, 0)), 0)), .4, -18)


def hawk_mark(v):
    """A marca: um assobio de gaviao e a mira fecha."""
    t = t_(.5)
    f = np.interp(t, [0, .08, .3, .5], [2100, 3300, 2900, 1900])
    cry = env(np.tanh(2 * np.sin(2 * np.pi * np.cumsum(f * (1 + .01 * np.sin(2 * np.pi * 31 * t))) / SR)), (0, 0), (.03, 1), (.35, .7), (.5, 0))
    return v.room(mix((lp(cry, 6000), -4), (lp(src('abafado', 0, .4, -4), 900), 0, .42), (v.snap(2500, 9000, .02, .005), -8, .42)), 1.1, -7, 3600)


def gale_charge(v):
    """O vendaval entra inteiro na flecha. Tres segundos."""
    d = 2.95
    up = lambda x, a=.1: env(fit(x, n_(d)), (0, 0), (.3, a), (d - .05, 1), (d, 0))
    return v.room(mix((up(norm(bp(long('vento2', d, -9, 7), 150, 9000)), .2), 0), (up(creak(v, d, -8, 6)), -5), (up(norm(hp(long('arco_g', d, -12, 3), 180))), -8), (up(norm(lp(long('trovao', d, -8, 0), 600)), .3), -1), (up(fit(src('prato_sobe', 0, 3, 0), n_(d)), 0), -14)), .5, -16)


def gale_shot(v):
    """O tiro que leva o morro junto."""
    roarwind = norm(bp(long('vento2', 2.4, 6, -9), 120, 8000))
    return v.room(mix((punch(string(v, -7, 1.5)), -1), (v.snap(1200, 14000, .1, .02), -2), (fade(src('estouro', 0, 1.2, -4), .6), 0), (env(roarwind, (0, .6), (.1, 1), (2.3, 0)), -1), (fade(src('trovao2', 0, 2.4, -3), 1.2), -3), (v.sub(110, 32, 1.3, .36, 3), 0)), 1.5, -11)


def aftershock(v): return v.room(mix((fade(src('estouro', .02, .9, -5 + v.near(1.5)), .5), 0), (drive(src('rojao', 0, .7, -5), 2), -3), (stones(v, .7, 26, -2), -7, .04), (v.sub(115, 36, .6, .17, 3), -3)), .8, -13)
def leaves(v): return v.room(mix((v.scatter([v.snap(1500, 8000, .03, .009), v.snap(900, 5000, .04, .012)], .8, 60, .9, 5, .4), 0), (v.air(.8, 500, 4600, .45), -2), (src('koto_sobe', .2, .9, 0), -11)), .7, -14)


def bird_hit(v):
    """Ele acerta o passaro la no alto."""
    return v.room(mix((src('madeira2', 0, .1, -5), 0), (caw(v, 3), -1, .02), (bp(src('sopro2', 0, .2, -4), 200, 4000), -4, .1), (bp(src('sopro2', 0, .2, -2), 200, 4000), -6, .2)), 1.2, -7, 3000)


def charge(v):
    d = 2.0
    up = lambda x: env(fit(x, n_(d)), (0, 0), (d - .05, 1), (d, 0))
    return v.room(mix((up(norm(long('vento', d, -4, 5))), 0), (up(creak(v, d, -5, 6)), -8)), .6, -15)


def awaken(v):
    """O passaro cai, e a floresta inteira responde."""
    return v.room(mix((fade(src('estouro', 0, 1.2, -5), .6), 0), (env(src('trovao', 0, 4, -2), (0, 1), (3.4, 0)), -1), (env(norm(bp(long('vento2', 3, 2, -6), 150, 7000)), (0, .3), (.3, 1), (3, 0)), -3), (env(src('corvos', 0, 2.6, 2), (0, 0), (.2, 1), (2.5, 0)), -7, .15), (dec(src('koto', 0, 3, -12), 1), -2), (dec(src('koto', 0, 3, -5), 1), -4, .03), (v.sub(95, 32, 1.4, .38, 3), -1)), 1.8, -11)


SOUNDS = {
    'arrow_take': (arrow_take, 2, -26), 'bow_draw': (bow_draw, 2, -23), 'bow_shot': (bow_shot, 3, -16.5), 'bow_fan': (bow_fan, 1, -15), 'rope_shot': (rope_shot, 1, -18), 'rope_pin': (rope_pin, 1, -17), 'rope_ride': (rope_ride, 1, -21),
    'arrow_fire': (arrow_fire, 2, -17), 'arrow_ice': (arrow_ice, 2, -17), 'arrow_gust': (arrow_gust, 1, -16), 'arrow_bolt': (arrow_bolt, 2, -14.5), 'arrow_web': (arrow_web, 1, -19), 'steam': (steam, 1, -20),
    'storm_call': (storm_call, 1, -14.5), 'arrow_rain': (arrow_rain, 1, -17), 'hawk_mark': (hawk_mark, 1, -18), 'gale_charge': (gale_charge, 1, -15), 'gale_shot': (gale_shot, 1, -10), 'aftershock': (aftershock, 2, -14),
    'leaves': (leaves, 1, -20), 'bird_hit': (bird_hit, 1, -17), 'highwood_awaken': (awaken, 1, -9.5), 'highwood_charge': (charge, 1, -18),
}
