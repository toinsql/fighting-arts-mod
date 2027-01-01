"""Saque Rubro: o som de nao estar la, o corte que chega depois e o clique da bainha."""
import numpy as np

from base import metal, slam, steel, stones, swing_blade
from santoryu import roar
from som import *


def heart(v, semi=0, again=.21):
    """Um coracao perto do ouvido."""
    thump = lambda s, g: mix((drive(lp(src('abafado', 0, .4, -4 + s), 700), 4), -3), (v.sub(104, 62, .2, .05, 5), -4), (bp(src('abafado2', 0, .2, -2 + s), 260, 1300), -1))
    return v.room(mix((thump(semi, 0), 0), (thump(semi + 1, 0), -4, again)), .5, -16, 1400)


def blink_out(v):
    """Ele some: o ar preenche o lugar dele."""
    return mix((env(v.air(.16, 500, 7000, .85, 2.4), (0, 1)), 0), (v.snap(1500, 9000, .025, .005), -3, .15), (v.sub(210, 90, .1, .03), -8, .15))
def blink_in(v): return v.room(mix((v.snap(900, 8000, .04, .01), 0), (v.air(.22, 400, 5600, .08, 1.6), -1), (env(steel(v, 7, .25), (0, 1), (.2, 0)), -12)), .25, -17)


def sheath_snap(v):
    """O clique. Depois dele e que o corte acontece."""
    return v.room(mix((dec(src('bigorna3', 0, .4, 5), .05), 0), (dec(src('ferro2', 0, .2, 7), .03), -3), (src('madeira', 0, .06, -3), -3), (v.snap(2500, 13000, .012, .003), -3), (env(metal(v, 12, .7, .2), (0, 0), (.02, 1), (.7, 0)), -16)), .5, -15)


def coil(v):
    """A mao fecha no cabo e o corpo arma o bote."""
    return v.room(mix((env(src('rangido', .1, .35, 2), (0, 0), (.15, 1), (.32, 0)), -5), (v.scatter([v.snap(500, 3000, .03, .01)], .16, 7), -4), (dec(src('ferro2', 0, .2, 10), .025), -6, .1), (env(v.air(.3, 1800, 400, .5, 1.5), (0, 1)), -8)), .2, -18)


def rift(v):
    """A linha vermelha que ele deixa: um corte so, atravessando tudo."""
    return v.room(mix((v.air(.3, 700, 9000, .12, 1.8), 0), (env(hp(src('serra', 1.2, .3, -4), 1100), (0, 1), (.28, 0)), -2), (steel(v, -3, .5), -4), (v.sub(190, 60, .25, .06), -7), (v.snap(2500, 14000, .04, .008), -3)), .6, -14)


def late_boom(v):
    """A explosao que chega atrasada."""
    return v.room(mix((env(whoosh_rev(src('prato_curto', 0, .3, 2), .2), (0, 1)), -10), (fade(src('estouro', 0, 1, 0), .5), 0, .05), (env(hp(src('serra', .08, .3, -8), 800), (0, 1), (.28, 0)), -5, .05), (v.sub(125, 38, .6, .17, 3), -2, .05)), .8, -13)


def red_thunder(v): return v.room(mix((fade(src('estalo_raio', 0, 1.3, -3), .8), 0), (rift(v), -1), (v.sub(125, 42, .5, .13, 3), -4)), .8, -13)


def crater(v):
    """O chao afunda debaixo dele."""
    return v.room(mix((slam(v), 0), (fade(src('estouro', 0, .9, -5), .5), -3, .01), (stones(v, 1.1, 48, -3), -4, .04)), .7, -14)


def maw_open(v):
    """A boca abre no chao: terra, e uma garganta la embaixo."""
    throat = env(drive(long('fera', 1.2, -8, -4, -1), 2), (0, 0), (.5, .7), (1.1, 1), (1.2, 0))
    return v.room(mix((throat, 0), (stones(v, 1.1, 50, -2), -3), (env(long('rangido2', 1.1, -14, -8), (0, 0), (.6, 1), (1.1, 0)), -6), (v.sub(70, 42, .9, .4, 3), -6)), .7, -14, 3000)


def maw_bite(v):
    """Fecha de uma vez."""
    jaws = mix((punch(src('tronco', 0, .4, -8)), 0), (src('madeira', 0, .3, -15), 0), (hp(src('tapa', 0, .4, -11), 250), 0), (dec(src('bigorna', 0, .5, -9), .1), -10))
    return v.room(mix((jaws, 0), (jaws, -3, .05), (roar(v, 1.0, -2, (2, 0, -3, -10), 1.5), -4, .02), (crater(v), -3, .03)), .9, -13)


def world_open(v):
    """O mundo para pra ele escolher o corte."""
    return v.room(mix((env(lp(src('pouso', 0, 2.6, -2), 3200), (0, 1), (2, 0)), 0), (env(whoosh_rev(src('gongo', 0, .9, 0), .8), (0, .6)), -5), (heart(v), 2, .55), (env(lp(long('assombro', 2.6, -9), 900), (0, 0), (.7, 1), (2.6, 0)), -5)), 1.4, -12, 2200)


def world_cut(v):
    """Um traco no mundo. Primeiro o fio, depois o ar inteiro rasgando de ponta a ponta."""
    tear = norm(bp(bend(src('serra', .08, 1.3), -4, -14), 500, 11000))
    return v.room(mix((v.snap(3000, 15000, .05, .01), 0), (steel(v, -7, .7), 0), (env(tear, (0, 1), (.9, .3), (1.3, 0)), 0, .02), (v.air(1.2, 180, 9800, .07, 1.2), 0, .01), (fade(src('estalo_raio', 0, 1.7, -7), 1), -3), (v.sub(115, 30, 1.3, .36, 3), 0), (dec(src('gongo', 0, 4, -12), 1.2), -8)), 1.8, -12)


def world_fall(v):
    """O que foi cortado escorrega e cai."""
    slide = env(norm(lp(long('porta', 1.5, -12, -7), 3000)), (0, 0), (.9, 1), (1.3, .6), (1.5, 0))
    return v.room(mix((slide, -1), (stones(v, 2.2, 120, -4), -2, .3), (fade(src('impacto', 0, 1.1, -8), .4), 0, 1.15), (fade(src('estouro', 0, 1.2, -9), .6), 0, 1.17), (env(lp(src('trovao', 0, 3, -8), 700), (0, 1), (2.8, 0)), -2, .9), (v.sub(80, 28, 1.4, .4, 3), 0, 1.16)), 1.6, -12, 3200)


def voyage(v):
    """Riscando o ceu, de um lugar pro outro."""
    hops = [(blink_in(v), -1, .13 * i) for i in range(4)]
    return v.room(mix((v.air(.7, 400, 6400, .5, 1.4), 0), *hops), .4, -16)


def glint(v): return v.room(mix((v.ring([(3520, .25, 1), (5274, .2, .7), (7040, .12, .5)], .7, .004), 0), (env(steel(v, 9, .3), (0, 0), (.05, 1), (.25, 0)), -4)), .8, -13, 8000)


def saque_charge(v):
    d = 2.9
    up = lambda x: env(fit(x, n_(d)), (0, 0), (.5, .3), (d - .1, 1), (d, 0))
    beats = sum(fit(np.pad(norm(heart(v, i * .6, .14)) * (.5 + .07 * i), (n_(at), 0)), n_(d)) for i, at in enumerate((.1, .75, 1.3, 1.75, 2.12, 2.42, 2.66)))
    return v.room(mix((norm(beats), 0), (up(norm(lp(long('assombro', d, -12, -3), 1600))), -4), (up(norm(hp(long('arco_ferro', d, -5, 9), 500))), -10), (up(v.air(d, 200, 7400, .96, 1.5)), -5)), .8, -14)


def saque_awaken(v):
    """A lamina sai meio palmo, e tudo em volta ja foi cortado."""
    return v.room(mix((sheath_snap(v), 0), (rift(v), 0, .06), (fade(src('estalo_raio', 0, 1.7, -5), 1), 0, .06), (fade(src('estouro', 0, 1.2, -6), .6), 0, .07), (v.air(1.4, 180, 8800, .06, 1.2), -1, .06), (dec(src('gongo', 0, 5, -7), 1.4), -5, .06), (v.sub(95, 30, 1.5, .42, 3), 1, .06)), 1.8, -12)


SOUNDS = {
    'heart': (heart, 2, -19), 'blink_out': (blink_out, 2, -22), 'blink_in': (blink_in, 3, -20), 'sheath_snap': (sheath_snap, 2, -16), 'coil': (coil, 2, -23), 'rift': (rift, 2, -14), 'late_boom': (late_boom, 1, -12.5),
    'red_thunder': (red_thunder, 1, -12.5), 'crater': (crater, 2, -12.5), 'maw_open': (maw_open, 1, -15), 'maw_bite': (maw_bite, 1, -11), 'world_open': (world_open, 1, -15), 'world_cut': (world_cut, 1, -9), 'world_fall': (world_fall, 1, -11.5),
    'voyage': (voyage, 1, -18), 'glint': (glint, 1, -20), 'saque_awaken': (saque_awaken, 1, -9.5), 'saque_charge': (saque_charge, 1, -15),
}
