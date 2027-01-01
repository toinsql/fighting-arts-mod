"""Diable Jamble: pernas, atrito, fogo e uma cozinha."""
import numpy as np

from base import flesh, hit_kick, slam, stones, swing_kick
from som import *


def flame(v, dur, semi=5, lo=130, hi=6000): return norm(bp(long('fogo', dur, *(semi if isinstance(semi, tuple) else (semi,)), start=v.r.uniform(0, 1.5)), lo, hi))
def sizzle_(v, dur): return mix((norm(bp(v.noise(dur), 2600, 13000)) * (.6 + .4 * np.abs(np.sin(np.arange(n_(dur)) / SR * 47))), 0), (hp(long('brasas', dur, 4, start=v.r.uniform(0, 3)), 1500), 0))


def flame_kick(v):
    """A perna acende no meio do chute."""
    return v.room(mix((swing_kick(v), -1), (env(flame(v, .6, (9, 2)), (0, 0), (.05, 1), (.58, 0)), 0), (v.air(.4, 250, 3600, .2, 1.5), -4)), .25, -18)


def flame_slash(v):
    """O corte de fogo sai voando."""
    return v.room(mix((v.air(.8, 300, 5600, .1, 1.3), 0), (env(flame(v, 1.0, (8, -2)), (0, .3), (.05, 1), (1, 0)), 0), (v.snap(900, 8000, .06, .015), -3), (v.sub(140, 50, .35, .09), -6)), .5, -15)


def foot_scrape(v):
    """O sapato raspando no chao, cada vez mais rapido."""
    return mix((env(norm(bp(src('serra', v.pick(.08, .66, 1.2), .2, -3 + v.near(1)), 900, 9000)), (0, 0), (.04, 1), (.18, 0)), 0), (v.air(.18, 700, 5200, .5, 1.7), -3), (hp(src('brasas2', v.r.uniform(0, 2.5), .2, 5), 2000), -9))


def spin_up(v): return v.room(mix((env(v.air(.55, 260, 5200, .75, 1.7), (0, 1)), 0), (env(norm(bp(long('vento2', .55, -2, 8), 300, 7000)), (0, 0), (.5, 1), (.55, 0)), -4)), .2, -20)
def air_dive(v): return v.room(mix((env(v.air(.6, 400, 6400, .85, 2), (0, .3), (.55, 1)), 0), (env(flame(v, .6, (2, 9)), (0, 0), (.5, 1), (.6, 0)), -8)), .2, -20)


def stomp_fire(v): return v.room(mix((slam(v), 0), (fade(src('rojao', 0, .8, -4), .4), -3), (env(flame(v, 1.2, (4, -2)), (0, .2), (.04, 1), (1.2, 0)), -2), (stones(v, .7, 26), -6, .04)), .6, -15)


def whirl(v):
    """Uma volta do furacao de pernas, com fogo."""
    return v.room(mix((v.air(.42, 320, 5000, .5, 1.5), 0), (env(flame(v, .42, 6), (0, 0), (.2, 1), (.42, 0)), -3), (bp(src('sopro2', 0, .32, 3), 250, 7000), -4, .06)), .2, -20)


def party_end(v): return v.room(mix((fade(src('estouro', 0, 1.1, 0), .5), 0), (env(flame(v, 1.4, (7, -4)), (0, .3), (.03, 1), (1.4, 0)), -1), (v.air(.9, 250, 5600, .07, 1.3), -3), (v.sub(125, 40, .6, .16, 3), -3)), .7, -14)


def fire_wheel(v):
    """A roda de fogo rolando."""
    d = 1.3
    turn = .55 + .45 * np.sin(2 * np.pi * np.cumsum(np.linspace(5, 9, n_(d))) / SR)
    return v.room(mix((env(flame(v, d, (2, 8)), (0, 0), (.1, 1), (d, .1)) * turn, 0), (env(v.air(d, 250, 4200, .6, 1.2), (0, 1)) * turn, -1)), .3, -17)


def grill(v):
    """Carne na chapa: a pancada e depois o chiado."""
    return v.room(mix((hit_kick(v), 0), (punch(src('ferro', 0, .5, -5)), -6), (env(sizzle_(v, 1.6), (0, 0), (.04, 1), (1.6, 0)), -4, .02), (env(flame(v, .7, 3), (0, 0), (.04, 1), (.7, 0)), -5)), .35, -17)
def sizzle(v): return env(sizzle_(v, .6), (0, 0), (.03, 1), (.6, 0))


def order_up(v):
    """Campainha de balcao: pedido pronto."""
    ding = v.ring([(2349, .5, 1), (4710, .22, .5), (7100, .1, .3)], 1.1)
    return v.room(mix((ding, 0), (dec(src('bigorna3', 0, .2, 12), .03), -8), (env(sizzle_(v, .7), (0, .4), (.7, 0)), -12)), .6, -14, 8000)


def ifrit_ignite(v):
    """Ifrit: o fogo fica tao quente que muda de voz."""
    d = 1.5
    return v.room(mix((env(flame(v, d, (-4, 12)), (0, .2), (1.3, 1), (d, .2)), 0), (env(v.air(d, 250, 8000, .92, 1.6), (0, 1)), -2), (env(norm(long('vidro_canta', d, -5, 12)), (0, 0), (1.3, 1), (d, 0)), -10), (fade(src('rojao', 0, .8, -3), .4), -2)), .6, -14)
def ifrit_gone(v): return v.room(mix((fade(src('estalo_raio', 0, 1, 5), .5), 0), (v.air(.5, 400, 9000, .1, 1.5), 0), (env(flame(v, .7, 10), (0, 1), (.7, 0)), -4)), .6, -14)
def ifrit_pass(v): return v.room(mix((v.air(.45, 500, 9000, .35, 1.6), 0), (env(flame(v, .5, (12, 4)), (0, 0), (.15, 1), (.5, 0)), -2), (hit_kick(v), -2, .12)), .4, -16)


def ifrit_burst(v):
    """O ultimo chute abre o ceu."""
    return v.room(mix((punch(src('tapa3', 0, .5, -9)), 0), (fade(src('estouro', 0, 1.2, -5), .6), 0), (fade(src('estalo_raio', 0, 1.6, -3), 1), -3), (env(flame(v, 2.4, (10, -5)), (0, .3), (.05, 1), (2.4, 0)), -1), (v.air(1.3, 200, 8000, .06, 1.2), -2), (v.sub(105, 32, 1.2, .34, 3), 0)), 1.5, -12)


def hell_on(v):
    """Hell Memories: ele pega fogo inteiro."""
    return v.room(mix((env(flame(v, 1.8, (-3, 7), 260, 7000), (0, 0), (.08, 1), (1.8, .1)), 0), (fade(src('rojao', 0, .9, -6), .5), 0), (env(drive(long('fera', 1.1, -3, 3, -4), 2), (0, 0), (.15, 1), (1.1, 0)), -6), (v.sub(120, 42, .6, .16, 3), -4)), .7, -14)
def hell_off(v): return v.room(env(mix((norm(bp(v.noise(1.0), 1500, 9000)), 0), (flame(v, 1, 0), -4)), (0, 1), (1, 0)), .3, -17)
def hell_loop(v): return env(mix((flame(v, 1.9, 4, 320, 8000), 0), (hp(long('brasas', 1.9, 0), 900), -4)), (0, 0), (.3, 1), (1.6, 1), (1.9, 0))
def embers(v): return v.room(mix((env(flame(v, .7, 5, 320, 8000), (0, 0), (.05, 1), (.7, 0)), 0), (src('brasas', v.r.uniform(0, 3.5), .7, 0), -4)), .2, -20)


def sky_step(v):
    """Pisa no ar e o ar aguenta."""
    return v.room(mix((punch(bp(src('abafado', 0, .3, 6), 150, 4200)), 0), (v.air(.34, 400, 6000, .15, 1.5), 0), (v.snap(700, 5000, .06, .016), -4)), .35, -16)
def shoe_tap(v): return v.room(mix((src('madeira', 0, .12, -8 + v.near(1)), 0), (src('tronco2', 0, .2, 3), -4), (src('palma', 0, .05, -2), -8)), .2, -17)


def diable_charge(v):
    """O giro de atrito: cada raspada mais perto da outra, ate pegar fogo."""
    d, at, gap, parts = 2.55, 0, .27, []
    while at < d - .1:
        parts.append((foot_scrape(v), -7 + 7 * at / d, at))
        at += gap
        gap = max(.055, gap * .87)
    return v.room(mix(*parts, (env(flame(v, d, (-5, 8)), (0, 0), (1.3, .15), (d - .05, 1), (d, 0)), -3), (env(v.air(d, 200, 7000, .96, 1.4), (0, 1)), -6)), .4, -17)
def diable_awaken(v): return v.room(mix((fade(src('estouro', 0, 1.2, -4), .6), 0), (fade(src('rojao', 0, .9, -7), .5), 0), (env(flame(v, 3, (8, -6)), (0, .4), (.05, 1), (3, 0)), 0), (env(hp(long('brasas', 2.6, -2), 600), (0, 0), (.3, 1), (2.6, 0)), -7), (v.air(1.4, 200, 7000, .06, 1.2), -3), (v.sub(98, 32, 1.4, .38, 3), 0)), 1.5, -12)


SOUNDS = {
    'flame_kick': (flame_kick, 2, -17), 'flame_slash': (flame_slash, 1, -14.5), 'foot_scrape': (foot_scrape, 3, -22), 'spin_up': (spin_up, 2, -20), 'air_dive': (air_dive, 1, -18.5), 'stomp_fire': (stomp_fire, 1, -12.5), 'whirl': (whirl, 3, -18.5),
    'party_end': (party_end, 1, -12.5), 'fire_wheel': (fire_wheel, 1, -16.5), 'grill': (grill, 1, -13.5), 'sizzle': (sizzle, 2, -24), 'order_up': (order_up, 1, -18), 'ifrit_ignite': (ifrit_ignite, 1, -14), 'ifrit_gone': (ifrit_gone, 1, -15),
    'ifrit_pass': (ifrit_pass, 2, -15.5), 'ifrit_burst': (ifrit_burst, 1, -9.5), 'hell_on': (hell_on, 1, -13), 'hell_off': (hell_off, 1, -21), 'hell_loop': (hell_loop, 2, -25), 'embers': (embers, 2, -21), 'sky_step': (sky_step, 2, -18),
    'shoe_tap': (shoe_tap, 2, -22), 'diable_awaken': (diable_awaken, 1, -9.5), 'diable_charge': (diable_charge, 1, -16),
}
