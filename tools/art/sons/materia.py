"""Materia: correntes, cristal, raio e, na outra forma, luz."""
import numpy as np

from base import metal, stones
from som import *


def links(v, dur, count=14, semi=0):
    """Elos correndo."""
    return v.scatter([dec(src('bigorna3', 0, .1, 12 + semi), .03), dec(src('ferro2', 0, .1, 10 + semi), .025), dec(src('bigorna2', 0, .1, 15 + semi), .03), src('catraca', .2, .06, 2 + semi)], dur, count, .9, 4, .3)


def glass(v, dur=1.0, top=0, tau=.25):
    """Cristal: notas de uma quinta, altas e limpas."""
    f = 1046.5 * 2 ** (top / 12)
    return v.ring([(f, tau, 1), (f * 1.5, tau * .9, .8), (f * 2.02, tau * .7, .5), (f * 3.01, tau * .5, .35), (f * 4.2, tau * .3, .2)], dur)


def zap(v, dur=.5, semi=0):
    """O raio de cristal: estala, e canta no fim."""
    x = mix((fade(src('estalo_raio', 0, dur, 4 + semi + v.near(1)), dur * .6), 0), (v.snap(1800, 14000, .06, .012), -2), (env(hp(src('vidro', 0, min(dur, .7), 3 + semi), 1500), (0, 1), (min(dur, .7), 0)), -8))
    return mix((x, 0), (glass(v, dur, semi + 2, .12), -14, .01))


def chain_throw(v): return v.room(mix((v.air(.28, 600, 6200, .35), 0), (links(v, .26, 12), -3), (metal(v, 2, .3, .08), -10)), .3, -19)
def chain_catch(v): return v.room(mix((dec(src('ferro', 0, .5, 4 + v.near(1)), .07), 0), (links(v, .1, 6), -6), (src('palma', 0, .1, -3), -5)), .2, -20)
def chain_pin(v): return v.room(mix((dec(src('bigorna', 0, .9, 2), .2), 0), (stones(v, .3, 10, 3), -6), (links(v, .35, 14), -5, .02), (v.snap(2000, 9000, .03, .006), -4)), .4, -16)


def chain_reel(v):
    """A corrente recolhe e ele sai voando."""
    return v.room(mix((env(norm(src('catraca', 0, .5, 6)), (0, .3), (.3, 1), (.5, 0)), -4), (links(v, .5, 30, 2), -3), (v.air(.6, 400, 5200, .5, 1.6), 0, .1)), .35, -18)


def chain_whirl(v):
    """Um giro das duas laminas na corrente."""
    turn = lambda: v.air(.3, 380, 4400, .5, 1.7)
    return v.room(mix((turn(), 0), (turn(), -2, .24), (links(v, .5, 18), -6), (env(metal(v, 5, .5, .3), (0, 0), (.15, 1), (.5, 0)), -16)), .3, -19)


def crystal_cut(v):
    """O corte que sai da lamina: vidro afiado e corda de ferro."""
    return v.room(mix((v.air(.36, 900, 8600, .16, 1.8), 0), (env(hp(src('prato_raspa', .2, .5, 8), 1500), (0, 0), (.03, 1), (.4, 0)), -5), (glass(v, .6, 4, .14), -11), (env(v.air(.5, 250, 2200, .12), (0, 1)), -6)), .4, -17)


def blade_clash(v):
    """As duas laminas se acham no meio do caminho."""
    return v.room(mix((dec(src('bigorna2', 0, 1.2, 0), .3), 0), (dec(src('bigorna3', 0, 1.2, 7), .25), -4, .012), (v.snap(2500, 14000, .04, .008), -3), (v.scatter([v.snap(5000, 15000, .012, .003)], .35, 22, 1.6, 4), -11), (v.sub(170, 70, .2, .05), -7)), .6, -14)


def matter_bolt(v): return v.room(mix((zap(v, .75, v.near(2)), 0), (v.sub(130, 46, .3, .07, 3), -6), (lp(src('trovao2', 0, .8, 0), 1800) * 1, -7)), .6, -14)


def cross_cut(v):
    """A cruz abre o chao, e a fenda sobe andando."""
    return v.room(mix((blade_clash(v), -2), (v.air(.5, 300, 6000, .12, 1.4), 0), (fade(src('rangido2', .9, .5, -14), .5), -3, .04), (stones(v, 1.0, 50, 0), -3, .05), (fade(src('trovao2', 0, 1.2, -2), .8), -3), (v.sub(120, 36, .8, .22, 3), -3)), .8, -14)


def deep_cut(v):
    """O corte que atravessa a parede: um silencio fino e a pedra que solta."""
    return v.room(mix((crystal_cut(v), 0), (env(steely(v), (0, 1), (.5, 0)), -4), (stones(v, .8, 30, -2), -7, .12), (v.sub(120, 48, .4, .1), -6, .02)), .6, -15)


def steely(v): return hp(src('serra', .08, .3, -5), 900)


def white_fire(v):
    """Fogo branco: sobe sem fumaca e chia como cristal."""
    return v.room(mix((env(norm(bp(long('fogo', .9, 9), 500, 9000)), (0, 0), (.05, 1), (.9, 0)), 0), (env(src('vidro_canta', 0, 1, 9), (0, 0), (.1, 1), (.9, 0)), -9), (v.snap(900, 6000, .1, .03), -6)), .5, -15)


def warp_out(v):
    """Ele some: o som inteiro e puxado pra dentro de um ponto."""
    return v.room(mix((whoosh_rev(glass(v, .7, 7, .3), .6), -5), (env(v.air(.62, 300, 7000, .88, 2.2), (0, 1)), 0), (v.snap(3000, 12000, .03, .006), -3, .6)), .3, -18)


def warp_in(v): return v.room(mix((fade(src('vidro', 0, .7, 5), .3), 0), (glass(v, .9, 7, .25), -7), (v.air(.5, 300, 6000, .08, 1.5), -2), (v.sub(150, 60, .25, .06), -7)), .6, -14)


def mark(v): return v.room(mix((glass(v, .7, 5, .18), 0), (glass(v, .6, 12, .12), -6, .09), (v.snap(4000, 14000, .015, .004), -9)), .6, -13)


def rebuild(v):
    """Tudo volta pro lugar: cacos de tras pra frente, pedra por pedra."""
    d = 2.0
    back = lambda x: norm(x)[::-1]
    return v.room(mix((env(back(stones(v, d, 90, 1)), (0, .2), (1.8, 1), (2, .5)), -1), (env(back(fit(src('vidro2', 0, d, 2), n_(d))), (0, .2), (1.7, 1)), -6), (env(v.air(d, 250, 4200, .85, 1.3), (0, 1)), -5), (glass(v, 1.2, 0, .35), -8, d - .05), (src('impacto', 0, .6, 2), -5, d - .05)), .9, -14)


def angel_charge(v):
    """Seis segundos: um coro que sobe com ele, e os raios no fim."""
    d = 5.8
    up = lambda x, a=.15: env(fit(x, n_(d)), (0, 0), (1, a), (d - .3, 1), (d, .1))
    choir = norm(long('coral', d, -12, -12, -7, -5, 0)) + .7 * norm(long('coral', d, -5, -5, 0, 2, 7))
    return v.room(mix((up(choir), 0), (up(norm(lp(long('orgao', d, 0, 0, 5, 7, 12), 1400))), -4), (up(norm(long('vidro_canta', d, 0, 0, 5, 7, 12))), -12), (up(v.air(d, 200, 5200, .95, 1.2), .05), -9), (up(fit(src('prato_sobe', 0, 4), n_(d)), 0), -14)), 1.6, -9, 5200)


def angel_rise(v):
    """As asas abrem."""
    wings = mix((env(bp(src('sopro2', 0, .32, -12), 60, 2400), (0, 0), (.08, 1)), 0), (v.air(.9, 180, 3600, .15, 1.3), -1))
    chord = sum(norm(env(long('coral', 3, s), (0, 0), (.05, 1), (1.6, .8), (3, 0))) for s in (-12, -5, 0, 4))
    return v.room(mix((wings, 0), (chord, -4), (dec(src('sino2', 0, 3.4, 0), 1.1), -6), (dec(src('sino2', 0, 3.4, 7), .9), -9, .06), (env(src('arvore', 0, 3, 5), (0, 1), (3, 0)), -14), (fade(src('estouro', 0, 1, -3), .6), -6), (v.sub(95, 34, 1.3, .35, 2.6), -3)), 2.0, -9, 6500)


def angel_ray(v):
    """Um raio de luz: reto, limpo, e pesado no fim."""
    beam = sum(g * np.sin(2 * np.pi * np.cumsum(np.interp(t_(.5), [0, .04, .5], [f * 2.4, f, f * .8])) / SR) for f, g in ((523, 1), (784, .8), (1568, .5), (3136, .3)))
    return v.room(mix((env(beam, (0, 0), (.004, 1), (.12, .6), (.5, 0)), -5), (v.snap(1500, 15000, .08, .018), 0), (fade(src('estouro', 0, .9, 0), .5), -2), (glass(v, .9, 0, .3), -7), (v.sub(125, 40, .5, .13, 3), -4)), .9, -12)


def angel_hum(v): return v.room(mix((env(long('coral', 1.0, 0), (0, 0), (.3, 1), (1, 0)), 0), (glass(v, 1, 0, .3), -10), (glass(v, 1, 7, .3), -14, .12)), 1.0, -9, 6000)


def domain_open(v):
    """O dominio: o mundo vira do avesso, e uma porta enorme se fecha."""
    return v.room(mix((env(whoosh_rev(src('gongo', 0, 1.3, -5), 1.2), (0, 1)), -1), (env(v.air(1.2, 120, 4200, .92, 2), (0, 1)), -3), (dec(src('gongo', 0, 4, -10), 1.3), -1, 1.18), (fade(src('impacto', 0, 1, -7), .4), -1, 1.18), (v.sub(90, 30, 1.2, .35, 3), 0, 1.18), (env(long('assombro', 2.4, -7), (0, 0), (.3, 1), (2.4, 0)), -7, 1.2)), 1.8, -10, 2800)


def domain_close(v): return v.room(mix((src('vidro2', 0, 1.6, -3), 0), (glass(v, 1.2, -5, .4), -7), (v.air(.8, 200, 5200, .1, 1.3), -2), (v.sub(110, 40, .6, .16), -5)), 1.2, -12)
def iron_entry(v): return v.room(mix((links(v, .7, 30, -2), 0), (dec(src('ferro', 0, .8, -2), .15), -2, .35), (dec(src('bigorna', 0, .9, -1), .2), -5, .62)), .4, -16)


def domain_hum(v):
    """La dentro nao tem vento: um orgao parado e cristal longe."""
    d = 5.0
    bed = lambda x: env(fit(norm(x), n_(d)), (0, 0), (1.2, 1), (3.6, 1), (d, 0))
    return v.room(mix((bed(lp(long('orgao', d, -12, -5), 900)), 0), (bed(lp(long('assombro', d, -7), 2400)), -5), (bed(long('vidro_canta', d, -12)), -11)), 1.8, -8, 3200)


def matter_rise(v):
    """As asas batem e levam o corpo para cima, ate as laminas chegarem."""
    d = 2.55
    up = lambda x: env(fit(norm(x), n_(d)), (0, .05), (1.2, .35), (d - .05, 1), (d, 0))
    beat = lambda k: bp(src('sopro2', 0, .32, -12 + k), 60, 2400)
    return v.room(mix((beat(0), 0), (beat(1), -1, .62), (beat(2), -1, 1.24), (beat(3), -2, 1.80), (up(long('coral', d, -12, -5, 0)), -3), (up(v.air(d, 250, 5200, .95, 1.3)), -7), (up(links(v, d, 130)[::-1]), -9)), 1.2, -9, 5600)


def matter_storm(v):
    """As laminas batem nas maos e o ceu inteiro descarrega em volta."""
    d = 3.3
    fall = lambda x: env(fit(norm(x), n_(d)), (0, 1), (1.7, .7), (d, 0))
    strokes = [(zap(v, .7, v.near(3)), -3 - 1.1 * i, .04 + .31 * i + v.near(.05)) for i in range(9)]
    return v.room(mix((dec(src('ferro', 0, .9, 0), .2), -2), (dec(src('bigorna', 0, 1, 2), .25), -4, .03), (fade(src('estalo_raio', 0, 1.5, -2), .8), 0), (fall(long('trovao', d, -4, 2)), -3), (fall(lp(long('trovao2', d, -2), 1800)), -5), (v.sub(95, 34, 1.1, .3, 2.6), -2), *strokes), 1.2, -10)


def matter_form(v):
    """O ferro vira materia: cristal crescendo devagar, e um coro que chega junto do estouro."""
    d = 5.4
    up = lambda x, a=.12: env(fit(norm(x), n_(d)), (0, 0), (1.2, a), (3.2, .45), (d - .06, 1), (d, 0))
    return v.room(mix((up(long('coral', d, -12, -5, 0, 4)), 0), (up(long('vidro_canta', d, 0, 4, 7)), -9), (up(lp(long('orgao', d, -12, 0), 1400)), -5), (up(v.air(d, 300, 6000, .96, 1.3), .03), -9), (up(long('estalo_raio', d, 7, 10), .05), -15)), 1.6, -9, 6000)


def charge(v):
    d = 2.9
    rise = lambda x: env(fit(x, n_(d)), (0, 0), (.5, .25), (d - .1, 1), (d, 0))
    hum = norm(long('arco_ferro', d, -12, -5)) + .6 * norm(long('vidro_canta', d, -5, 7))
    return v.room(mix((rise(hum), 0), (rise(links(v, d, 120)[::-1]), -8), (rise(norm(long('estalo_raio', d, 6, 10))), -13), (rise(lp(long('trovao', d, -6, 0), 500)), -3)), .7, -14)


def awaken(v):
    """Cristal e raio: tudo quebra pra fora."""
    return v.room(mix((fade(src('estalo_raio', 0, 1.7, -4), .9), 0), (fade(src('vidro', 0, .75, -5), .3), 0), (src('vidro2', 0, 2.4, -2), -5, .08), (env(src('trovao', 0, 3.4, -3), (0, 1), (3, 0)), -2), (glass(v, 2.5, -12, .8), -6), (v.sub(95, 32, 1.4, .38, 3), 0), (fade(src('rojao', 0, .9, -5), .5), -2)), 1.6, -11)


SOUNDS = {
    'chain_throw': (chain_throw, 2, -18.5), 'chain_catch': (chain_catch, 2, -22), 'chain_pin': (chain_pin, 2, -16.5), 'chain_reel': (chain_reel, 1, -18), 'chain_whirl': (chain_whirl, 2, -20), 'crystal_cut': (crystal_cut, 2, -17),
    'blade_clash': (blade_clash, 1, -14), 'matter_bolt': (matter_bolt, 3, -16), 'cross_cut': (cross_cut, 1, -12.5), 'deep_cut': (deep_cut, 1, -15), 'white_fire': (white_fire, 2, -18),
    'warp_out': (warp_out, 1, -18), 'warp_in': (warp_in, 1, -16), 'mark': (mark, 1, -21), 'rebuild': (rebuild, 1, -16), 'angel_charge': (angel_charge, 1, -14), 'angel_rise': (angel_rise, 1, -9.5),
    'angel_ray': (angel_ray, 2, -13), 'angel_hum': (angel_hum, 1, -24), 'domain_open': (domain_open, 1, -11), 'domain_close': (domain_close, 1, -14), 'iron_entry': (iron_entry, 1, -18),
    'domain_hum': (domain_hum, 2, -25), 'matter_rise': (matter_rise, 1, -15), 'matter_storm': (matter_storm, 1, -11), 'matter_form': (matter_form, 1, -14),
    'materia_awaken': (awaken, 1, -9.5), 'materia_charge': (charge, 1, -16),
}
