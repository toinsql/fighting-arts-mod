"""Flowery: bambu, petala, espinho e as sete cores. Sinos proprios, nenhuma melodia de jogo."""
import numpy as np

from base import flesh, hit_bamboo, slam, stones, swing_kick
from enxada import creak, dirt
from materia import glass
from som import *


def petals(v, dur=.6, count=26): return v.scatter([v.snap(2200, 9000, .025, .008), v.snap(1400, 6000, .03, .01)], dur, count, .9, 5, .5)
def boo(v, semi=0): return mix((src('balafon', 0, .7, semi + v.near(.5)), 0), (src('madeira', 0, .2, -9 + semi), -6), (src('tronco2', 0, .3, semi), -6))


def petal_bell(v):
    """Uma cor acende. Uma nota: a escala vem da skill."""
    return v.room(mix((v.ring([(1046.5, .6, 1), (2093, .35, .5), (3139, .2, .35), (5232, .1, .2)], 1.2), 0), (src('balafon5', 0, .5, 0), -7), (petals(v, .35, 9), -14)), .9, -12, 7000)


def white_cue(v): return v.room(mix((v.ring([(2637, .1, 1), (3951, .07, .6)], .25), 0), (v.snap(3000, 12000, .01, .003), -6)), .3, -16, 9000)


def jarona(v):
    """Ele dispara de pe na frente, com as petalas atras."""
    return v.room(mix((v.air(.42, 320, 6400, .2, 1.5), 0), (bp(src('sopro2', 0, .32, 4), 250, 7000), -2), (petals(v, .5, 30), -5, .03), (src('abafado', 0, .3, 1), -5)), .3, -17)
def jarona_hit(v): return v.room(mix((hit_bamboo(v), 0), (boo(v, -5), -1), (v.sub(150, 56, .3, .08, 3), -5), (petals(v, .5, 24), -7, .02), (v.air(.3, 400, 4200, .1), -6)), .4, -16)
def jarona_fall(v): return v.room(mix((boo(v, -7), 0), (src('estalo', 0, .25, -6), -3, .03), (dirt(v, .3, 18), -4, .06), (env(bend(src('flexa', 0, .5), 2, -7), (0, 1), (.5, 0)), -18)), .3, -17)
def petal_skip(v): return v.room(mix((v.air(.26, 600, 6400, .3, 1.7), 0), (petals(v, .3, 16), -5)), .25, -18)


def bamboo_grow(v):
    """O bambu rasga o chao e estica."""
    up = env(norm(hp(long('rangido', .5, -2, 11), 300)), (0, .4), (.35, 1), (.5, 0))
    return v.room(mix((dirt(v, .25, 24), -3), (up, -7), (boo(v, 0), 0, .03), (boo(v, 5), -4, .11), (boo(v, 9), -7, .18), (v.air(.35, 300, 4200, .4), -6)), .35, -16)
def bamboo_break(v): return v.room(mix((punch(src('estalo', 0, .3, -9)), 0), (src('estalo2', 0, .17, -3), -2, .02), (boo(v, 3), -1), (boo(v, -4), -4, .05), (src('madeira2', 0, .1, -6), -3, .03), (v.scatter([src('madeira2', 0, .05, 0), src('balafon5', 0, .08, 4)], .5, 16, 1.5, 7), -6, .03)), .35, -16)


def thorns_bloom(v):
    """Os espinhos correm pelo chao em zigue-zague."""
    run = v.scatter([src('estalo', 0, .08, 0), src('estalo2', 0, .06, 2), v.snap(1800, 9000, .02, .005)], .8, 34, .9, 5, .1)
    return v.room(mix((env(dirt(v, .8, 50), (0, .6), (.7, 1)), -1), (run, -2), (env(creak(v, .8, -2, 7), (0, .2), (.7, 1), (.8, 0)), -6)), .35, -16)
def thorn_snap(v): return v.room(mix((src('estalo', 0, .12, 2 + v.near(2)), 0), (v.snap(2000, 9000, .02, .005), -2), (flesh(v, 4), -5)), .2, -19)
def vine_grow(v): return v.room(mix((env(creak(v, .7, -9, 3), (0, .3), (.5, 1), (.7, 0)), -1), (dirt(v, .6, 46), -2), (boo(v, -9), -3, .08), (v.sub(120, 50, .4, .1), -6)), .5, -15)
def lily_boing(v): return v.room(mix((env(bend(src('balafon', 0, .7), -5, 2, 5), (0, 1), (.6, 0)), 0), (env(v.air(.4, 300, 4600, .25), (0, 1)), -3), (src('gotas', .2, .2, -2), -5)), .4, -16)


def friend_word(v): return v.room(mix((punch(src('tronco', 0, .4, -1)), 0), (bp(src('palma', 0, .3, -10), 150, 4000), -1), (slam(v), -7)), .3, -17)
def friend_knife(v): return v.room(mix((v.air(.14, 2000, 9800, .4, 2.2), 0), (env(hp(src('serra', 1.2, .18, 3), 1800), (0, 1), (.16, 0)), -2), (flesh(v, 5), -4, .03)), .2, -18)
def friend_fire(v): return v.room(mix((env(norm(bp(long('fogo', .8, 6), 150, 6000)), (0, 0), (.03, 1), (.8, 0)), 0), (fade(src('rojao', 0, .6, 0), .3), -3)), .4, -16)
def friend_shot(v): return v.room(mix((fade(src('rojao2', 0, .6, 3), .4), 0), (v.snap(900, 9000, .05, .01), 0), (v.sub(160, 60, .2, .05), -6)), .5, -14)
def friend_wings(v): return v.room(mix((v.scatter([bp(src('sopro2', 0, .12, s), 400, 7000) for s in (6, 9, 12)], .7, 24, .8, 3, .2), 0), (v.scatter([v.ring([(f, .12, 1), (f * 2, .06, .4)], .3) for f in (1568, 2093, 2637, 3136)], .7, 14, .8, 0, .3), -7)), .8, -13, 7000)


def copies(v):
    """Ele se divide."""
    return v.room(mix((env(whoosh_rev(glass(v, .5, 5, .2), .4), (0, 1)), -6), *[(mix((v.air(.25, 500, 6400, .2, 1.6), 0), (petals(v, .2, 8), -5)), -i, .3 + .07 * i) for i in range(4)]), .5, -14)
def copy_go(v): return v.room(mix((v.air(.26, 500, 6400, .25, 1.7), 0), (bp(src('sopro2', 0, .3, 7), 400, 8000), -4)), .25, -18)
def petal_fan(v): return v.room(mix((v.air(.6, 300, 7000, .25, 1.3), 0), (petals(v, .8, 70), -2, .05), (src('koto_sobe', .3, .8, 5), -10)), .6, -14)


def fountain_open(v):
    """A fonte escura abre: a luz vai embora e sobe um coro do chao."""
    low = norm(env(long('coral', 3.2, -17), (0, 0), (.8, 1), (3.2, 0))) + .8 * norm(env(long('coral', 3.2, -10), (0, 0), (1, 1), (3.2, 0)))
    return v.room(mix((env(whoosh_rev(src('gongo', 0, .9, -2), .8), (0, .8)), -3), (norm(low), 0, .5), (env(lp(src('onda', 0, 3.4, -12), 1300), (0, 0), (.6, 1), (3.2, 0)), -2, .4), (dec(src('gongo', 0, 4, -12), 1.2), -5, .8), (v.sub(82, 30, 1.2, .34, 3), 0, .8)), 1.7, -10, 3000)


def fountain_close(v): return v.room(mix((env(long('coral', 1.6, -5, -12), (0, 1), (1.5, 0)), 0), (v.air(1.2, 200, 5200, .1, 1.2), -3), (dec(src('gongo', 0, 3, -7), .8), -7)), 1.4, -11)
def turn_box(v): return v.room(mix((dec(src('ferro2', 0, .5, -4), .08), 0), (src('tronco', 0, .4, -2), 0), (glass(v, .7, -5, .18), -7)), .5, -15)
def turn_box_open(v): return v.room(mix((dec(src('ferro2', 0, .5, 1), .06), 0), (v.air(.35, 400, 5200, .2), -2), (glass(v, .6, 2, .15), -9)), .5, -15)
def seal_crack(v): return v.room(mix((src('vidro', 0, .7, -2), 0), (src('estalo', 0, .25, -8), -2), (dec(src('sino2', 0, 1.5, -7), .3), -7), (v.sub(140, 52, .3, .08), -6)), .7, -13)
def seal_end(v): return v.room(mix((src('vidro2', 0, 2.2, -4), 0), (src('vidro', 0, .7, -7), -1), (slam(v), -1), (dec(src('sino', 0, 3, -5), .8), -6)), 1.2, -12)
def friend_made(v): return v.room(mix((v.ring([(1046, .4, 1), (2093, .2, .4)], .8), 0), (v.ring([(1318, .4, 1), (2637, .2, .4)], .8), 0, .1), (v.ring([(1568, .5, 1), (3136, .2, .4)], .9), 0, .2), (petals(v, .6, 18), -9)), .9, -12, 7000)


def once_more(v):
    """Ele levanta de novo."""
    return v.room(mix((env(long('coral', 2, -5, 0), (0, 0), (.5, 1), (2, 0)), -2), (env(src('arvore', 0, 3, 7), (0, 1), (3, 0)), -9), (v.air(.9, 300, 7000, .4, 1.3), -4), *[(v.ring([(f, .5, 1), (2 * f, .25, .4)], 1), -5, .1 * i) for i, f in enumerate((784, 1046, 1318, 1568))]), 1.4, -10, 7000)


def dark_full(v): return v.room(mix((dec(src('sino', 0, 3, -5), .9), 0), (env(long('coral', 1.8, -12), (0, 0), (.3, 1), (1.8, 0)), -3), (dec(src('sino', 0, 3, 1), .7), -5, .14)), 1.3, -10, 4000)
def plunge(v): return v.room(mix((env(v.air(.6, 300, 6400, .9, 2), (0, .2), (.55, 1)), 0), (env(norm(bp(long('vento2', .6, -2, 9), 300, 8000)), (0, 0), (.55, 1), (.6, 0)), -4)), .2, -20)
def omega(v): return v.room(mix((glass(v, .9, 0, .25), -3), (glass(v, .9, 7, .25), -5, .05), (env(v.air(.45, 400, 7400, .6, 1.7), (0, 1)), 0), (petals(v, .5, 16), -9)), .7, -13)


def last_charge(v):
    d = 1.6
    up = lambda x: env(fit(x, n_(d)), (0, 0), (d - .05, 1), (d, 0))
    run = [(v.ring([(f, .3, 1), (2 * f, .15, .4)], .6), -6, .18 * i) for i, f in enumerate((523, 587, 659, 698, 784, 880, 988))]
    return v.room(mix((up(norm(long('coral', d, -12, 0))), 0), (up(v.air(d, 250, 8000, .96, 1.5)), -2), *run), .9, -12)
def last_end(v): return v.room(mix((slam(v), 0), (fade(src('estouro', 0, 1.2, -4), .6), -1), (glass(v, 2, -12, .6), -5), (norm(sum(env(long('coral', 2.2, s), (0, 0), (.04, 1), (2.2, 0)) for s in (-12, -5, 0, 4))), -4), (petals(v, 1.6, 90), -9, .1), (v.sub(100, 32, 1.2, .34, 3), 0)), 1.6, -11)


def flowery_charge(v):
    d = 2.55
    up = lambda x: env(fit(x, n_(d)), (0, 0), (.5, .3), (d - .05, 1), (d, 0))
    return v.room(mix((up(creak(v, d, -9, 5)), -7), (up(dirt(v, d, 90)), -7), (up(norm(long('coral', d, -12, -5, 0))), 0), (up(v.air(d, 250, 7000, .96, 1.4)), -6)), .9, -12)
def flowery_awaken(v):
    """Tudo floresce de uma vez, nas sete cores."""
    run = [(v.ring([(f, .9, 1), (2 * f, .4, .5), (3 * f, .2, .3)], 2), -8, .045 * i) for i, f in enumerate((523, 587, 659, 698, 784, 880, 988))]
    return v.room(mix((fade(src('estouro', 0, 1.1, -2), .6), -1), (boo(v, -12), 0), (bamboo_break(v), -5, .02), (norm(sum(env(long('coral', 2.8, s), (0, 0), (.05, 1), (2.8, 0)) for s in (-12, -5, 0, 4, 7))), -2), *run, (petals(v, 2, 130), -7, .1), (v.sub(98, 34, 1.3, .36, 3), 0)), 1.9, -11, 6500)


SOUNDS = {
    'petal_bell': (petal_bell, 1, -18), 'white_cue': (white_cue, 1, -22), 'jarona': (jarona, 2, -17), 'jarona_hit': (jarona_hit, 2, -14), 'jarona_fall': (jarona_fall, 1, -17), 'petal_skip': (petal_skip, 2, -20),
    'bamboo_grow': (bamboo_grow, 2, -16.5), 'bamboo_break': (bamboo_break, 2, -16), 'thorns_bloom': (thorns_bloom, 1, -17), 'thorn_snap': (thorn_snap, 3, -20), 'vine_grow': (vine_grow, 1, -16), 'lily_boing': (lily_boing, 2, -18),
    'friend_word': (friend_word, 1, -16), 'friend_knife': (friend_knife, 2, -18), 'friend_fire': (friend_fire, 1, -16), 'friend_shot': (friend_shot, 1, -15), 'friend_wings': (friend_wings, 1, -18),
    'copies': (copies, 1, -17), 'copy_go': (copy_go, 2, -19), 'petal_fan': (petal_fan, 1, -17), 'fountain_open': (fountain_open, 1, -11), 'fountain_close': (fountain_close, 1, -15), 'turn_box': (turn_box, 1, -17), 'turn_box_open': (turn_box_open, 1, -18),
    'seal_crack': (seal_crack, 2, -15), 'seal_end': (seal_end, 1, -12), 'friend_made': (friend_made, 1, -19), 'once_more': (once_more, 1, -15), 'dark_full': (dark_full, 1, -17), 'plunge': (plunge, 1, -18), 'omega': (omega, 1, -18),
    'last_charge': (last_charge, 1, -15), 'last_end': (last_end, 1, -9.5), 'flowery_awaken': (flowery_awaken, 1, -9.5), 'flowery_charge': (flowery_charge, 1, -16),
}
