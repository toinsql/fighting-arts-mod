"""Yo-yo: um disco que zune, uma linha que estala e vento, muito vento.

O zunido e o dono do estilo: um tom de madeira oca que sobe com a velocidade, com as duas metades batendo entre si. A pegada na mao
e sempre curta e seca, para o combo ter ritmo. O grifo tem garganta de aguia (um assobio rasgado que cai) em cima de peito de leao."""
import numpy as np

from base import flesh, hit_wood, stones
from som import *


def hum(v, dur, *semis, rough=.35):
    """O disco girando: madeira oca, com o batimento das duas metades."""
    t = t_(dur)
    f = v.about(212, .02) * 2 ** (np.interp(np.linspace(0, 1, len(t)), np.linspace(0, 1, max(2, len(semis))), semis if len(semis) > 1 else (semis or (0,)) * 2) / 12)
    ph = 2 * np.pi * np.cumsum(f) / SR
    x = np.sin(ph) + .55 * np.sin(2.01 * ph) + .32 * np.sin(3.98 * ph) + .2 * np.sin(6.03 * ph)
    beat = 1 - rough * (.5 + .5 * np.sin(ph / 9.5))
    wind = bp(v.noise(dur), 900, 5200)
    return norm(norm(drive(x, 1.6)) * beat + .30 * norm(wind) * beat)


def zip_(v, dur, up=True):
    """A linha correndo no dedo."""
    g = norm(bp(bend(src('serra', v.pick(.08, .66), dur, 6), *((-3, 9) if up else (9, -4))), 1800, 11000))
    return env(fit(g, n_(dur)), (0, 0), (dur * .25, 1), (dur, 0))


def tock(v, semi=0): return mix((dec(src(v.pick('madeira', 'madeira2'), 0, .12, 2 + semi + v.near(.8)), .03), 0), (dec(src('tronco2', 0, .1, 9 + semi), .025), -5))
def snap_(v, semi=0): return mix((src(v.pick('estalo', 'estalo2'), 0, .09, 2 + semi), 0), (hp(src('tapa2', 0, .09, 4 + semi), 900), -3), (v.snap(2200, 12000, .03, .005), -6))
def gust(v, dur, lo=260, hi=5200, peak=.35): return mix((v.air(dur, lo, hi, peak, 1.5), 0), (env(norm(bp(long('vento2', dur, -2, 6), lo, hi)), (0, 0), (dur * peak, 1), (dur, 0)), -3))


def yo_throw(v): return mix((v.air(v.about(.24), 700, 7200, .38, 2), 0), (env(hum(v, .26, -4, 9), (0, .2), (.10, 1), (.26, 0)), -7), (zip_(v, .18), -9))
def yo_catch(v): return v.room(mix((hp(src('palma', 0, .1, -3 + v.near(1)), 350), -3), (tock(v, -2), 0), (src('abafado', 0, .1, 9), -5)), .12, -22)
def yo_hum(v): return env(hum(v, .62, 5, 6), (0, 0), (.08, 1), (.45, 1), (.62, 0))
def yo_grind(v): return mix((env(norm(bp(src('serra', v.pick(.08, .66, 1.2), .2, 3 + v.near(2)), 1200, 9500)), (0, 1), (.2, 0)), 0), (env(hum(v, .2, 8, 4, rough=.8), (0, 1), (.2, 0)), -5), (flesh(v, 5), -7), (v.scatter([v.snap(2500, 11000, .014, .004)], .16, 9), -7))


def yo_whirl(v):
    """A helice: cada pa passa no ouvido, rapido demais para contar."""
    d = .62
    chop = .30 + .70 * np.abs(np.sin(np.pi * 19 * t_(d))) ** 1.6
    return env(mix((v.air(d, 420, 4200, .5, .4) * chop, 0), (norm(bp(long('sopro2', d, 4), 250, 6000)) * chop, -3), (hum(v, d, 2) * (.5 + .5 * chop), -9)), (0, 0), (.07, 1), (.5, 1), (d, 0))


def yo_deflect(v): return v.room(mix((tock(v, 5), 0), (dec(src('bigorna3', 0, .5, 9 + v.near(1)), .09), -5), (v.ring([(1760, .12, 1), (2637, .09, .6)], .3), -10), (v.air(.22, 1200, 9000, .15, 1.7), -5), (snap_(v, 3), -6)), .3, -17)


def tornado(v):
    d = 2.1
    turn = .55 + .45 * np.sin(2 * np.pi * np.cumsum(np.linspace(3.2, 5.5, n_(d))) / SR)
    return v.room(env(mix((gust(v, d, 160, 3000, .3) * turn, 0), (norm(bp(long('vento', d, -3, 2), 120, 2600)), -3), (env(norm(bp(long('assombro', d, -5, 3), 200, 4000)), (0, 0), (.6, 1), (d, 0)) * turn, -9), (stones(v, d, 26, 4), -14)), (0, 0), (.15, 1), (1.5, 1), (d, 0)), .5, -16)


def yo_roll(v):
    """Rodinha correndo no chao de pedra."""
    d = .82
    rattle = v.scatter([src('madeira', 0, .03, 4), src('tronco2', 0, .03, 7), v.snap(700, 4200, .016, .004)], d, 62, 1, 3, .2)
    return env(mix((rattle, 0), (norm(bp(long('porta', d, 5, 9, start=.1), 250, 4200)), -4), (hum(v, d, 0, 7, rough=.6), -6)), (0, .2), (.1, 1), (.66, 1), (d, 0))


def yo_up(v): return v.room(mix((snap_(v, -3), -2), (gust(v, .5, 320, 7600, .22), 0), (env(hum(v, .42, -3, 14), (0, 1), (.42, 0)), -6), (v.sub(170, 60, .2, .06), -7)), .35, -17)


def funnel(v):
    """O ar correndo para dentro do laco."""
    d = .72
    return v.room(mix((env(v.air(d, 220, 7600, .82, 1.6), (0, .2), (d, 1)), 0), (env(norm(bp(long('vento2', d, -6, 9), 200, 7000)), (0, 0), (.6, 1), (d, 0)), -2), (env(norm(long('vidro_canta', d, -12, 2)), (0, 0), (.6, 1), (d, 0)), -17)), .3, -18)


def lasso_throw(v): return mix((v.air(.34, 600, 8200, .3, 1.8), 0), (zip_(v, .32), -4), (env(hum(v, .34, 0, 11), (0, .4), (.1, 1), (.34, 0)), -9), (snap_(v, -5), -7))


def lasso_wrap(v):
    """Tres voltas de linha e o no aperta."""
    return v.room(mix(*[(v.air(.07, 1400, 8000, .5, 1.5), -4 + i, i * .045) for i in range(4)], (env(norm(bp(src('rangido2', 0, .2, 7), 400, 6000)), (0, 0), (.14, 1), (.2, 0)), -6, .08), (snap_(v, -1), 0, .17), (flesh(v, 4), -6, .17)), .18, -19)


def lasso_tug(v): return v.room(mix((snap_(v, -6), 0), (env(norm(bp(src('rangido2', 0, .3, 2), 250, 5000)), (0, 1), (.3, 0)), -5), (gust(v, .42, 220, 3600, .2), -1, .02), (v.sub(160, 62, .22, .06), -4)), .3, -18)
def lasso_hurl(v): return v.room(mix((gust(v, .55, 240, 5200, .28), 0), (snap_(v, -4), -2, .05), (env(hum(v, .4, -2, 7), (0, .3), (.12, 1), (.4, 0)), -9), (v.sub(150, 52, .3, .08), -4, .05)), .4, -17)


def swap_stick(v): return mix((v.air(.13, 900, 6000, .5, 1.8), -4), (tock(v, 3), 0, .07), (tock(v, 6), -3, .15), (hp(src('palma', 0, .06, -1), 700), -8, .2))
def bar_throw(v): return mix((v.air(.2, 800, 7600, .35, 2), 0), *[(v.air(.05, 1000, 5600, .5, 1.5), -5 - i, .05 + i * .05) for i in range(4)], (tock(v, 7), -12))


def bar_stick(v):
    """Crava e vibra, como uma flecha de madeira grossa."""
    wob = src('koto_bate', 0, .5, -3 + v.near(1))
    return v.room(mix((punch(src('tronco', 0, .35, 3 + v.near(1))), 0), (src('madeira2', 0, .2, -3), -1), (env(hp(wob, 120), (0, 1), (.45, 0)) * (.6 + .4 * np.sin(2 * np.pi * 26 * np.arange(len(wob)) / SR)), -6, .01), (v.snap(1500, 8000, .03, .006), -5), (stones(v, .25, 8, 5), -12)), .25, -17)


def bar_dud(v): return mix((tock(v, 1), 0), (tock(v, 4), -5, .11), (tock(v, 6), -9, .19), (tock(v, 7), -13, .24))


def hook_on(v):
    """A linha da duas voltas na barra, trava e estica."""
    return v.room(mix((tock(v, 4), -4), (tock(v, 7), -6, .035), (snap_(v, 0), 0, .07), (env(norm(bp(src('rangido2', 0, .22, 9), 500, 6500)), (0, 0), (.05, 1), (.22, 0)), -7, .07), (v.ring([(880, .08, 1), (1320, .06, .5)], .16), -12, .07)), .22, -18)


def hook_off(v): return mix((snap_(v, 4), -2), (gust(v, .42, 380, 6000, .22), 0), (zip_(v, .22, False), -7), (env(hum(v, .3, 9, 1), (0, 1), (.3, 0)), -12))


# ---------------------------------------------------------------- desperto
def gale_up(v):
    """A Ventania chega: o zunido vira assobio e o ar abre."""
    return v.room(mix((env(hum(v, .7, 0, 12), (0, .2), (.4, 1), (.7, 0)), -4), (gust(v, .75, 300, 9000, .5), 0), (v.ring([(1175, .3, 1), (1760, .35, .7), (2349, .3, .4)], .8), -11, .22)), .5, -15)


def moon_up(v):
    d = .95
    return v.room(mix((snap_(v, -5), -2), (v.air(d, 300, 11000, .25, 1.5), 0), (env(hum(v, d, -5, 24), (0, 1), (.5, .5), (d, 0)), -5), (v.ring([(2093, .6, 1), (3136, .5, .5)], 1), -16, .35)), .9, -13)


def moon_fall(v):
    """O ceu descendo: tudo cai de tom e cresce."""
    d = .52
    return v.room(mix((env(norm(bp(bend(long('vento2', d + .3), 10, -8), 120, 7000)), (0, .1), (.5, 1), (d, .6)), 0), (env(v.air(d, 200, 5200, .9, 1.4), (0, .2), (d, 1)), 0), (env(hum(v, d, 10, -12), (0, .2), (d, 1)), -6)), .4, -18)


def moon_land(v): return v.room(mix((punch(src('impacto', 0, .9, -5)), 0), (fade(src('estouro', 0, 1.3, -6), .6), 0), (v.sub(105, 29, 1.2, .34, 3.2), 1), (dec(src('sino_igreja', 0, 1.6, -5), .5), -9), (stones(v, 1.3, 70, -3), -4, .03), (v.air(.9, 180, 4200, .08, 1.3), -4)), 1.3, -12)
def moon_grind(v): return mix((env(norm(bp(src('serra', v.pick(.08, .66, 1.2), .26, -8 + v.near(1)), 260, 7000)), (0, 1), (.26, 0)), 0), (env(hum(v, .28, -10, -6, rough=.8), (0, 1), (.28, 0)), -2), (stones(v, .22, 16, 1), -4), (v.scatter([v.snap(2400, 11000, .016, .004)], .2, 14), -7))


def moon_burst(v): return v.room(mix((fade(src('estouro', 0, 1.3, -3), .6), 0), (fade(src('rojao', 0, .9, -6), .5), 0), (v.sub(112, 31, 1.1, .3, 3.2), 0), (gust(v, 1.5, 180, 7000, .07), 1), (v.ring([(587, 1.1, 1), (880, .9, .7), (1319, .8, .5), (2349, .5, .3)], 1.8), -11, .02), (stones(v, 1.2, 46, 1), -7, .05)), 1.4, -11)


def storm_spin(v):
    """Dois segundos de furacao: cada volta passa mais depressa que a outra."""
    d = 2.5
    turn = .35 + .65 * (.5 + .5 * np.sin(2 * np.pi * np.cumsum(np.interp(np.linspace(0, 1, n_(d)), (0, .35, 1), (1.4, 4.6, 6.4))) / SR)) ** 1.4
    return v.room(env(mix((norm(bp(v.noise(d), 260, 3800)) * turn, -3), (norm(bp(long('vento', d, -4, 7), 160, 4200)), 0), (hum(v, d, -6, 10) * turn, -9), (norm(bp(long('assombro', d, -3, 7), 250, 4200)) * turn, -9)), (0, .15), (.4, .8), (2.25, 1), (d, 0)), .5, -15)


def storm_end(v): return v.room(mix((fade(src('estouro', 0, 1.1, -1), .5), 0), (gust(v, 1.4, 240, 10000, .12), 1), (v.sub(125, 36, .8, .2, 3), -1), (env(hum(v, .9, 0, 22), (0, 1), (.9, 0)), -9), (dec(src('prato', 0, 1.2, -3), .5), -12)), 1.1, -12)


def griffin_call(v):
    """O assobio de dois dedos: duas notas, e o eco da montanha."""
    d = .62
    f = np.interp(np.linspace(0, 1, n_(d)), (0, .12, .42, .5, .72, 1), (1900, 2450, 2380, 2050, 3150, 2980))
    g = np.interp(np.linspace(0, 1, n_(d)), (0, .05, .40, .46, .52, .9, 1), (0, 1, .9, .15, 1, .8, 0))
    x = np.sin(2 * np.pi * np.cumsum(f * (1 + .006 * np.sin(2 * np.pi * 28 * t_(d)))) / SR)
    breath = bp(v.noise(d), 2200, 9000)
    call = norm((x + .12 * norm(breath)) * g)
    return mix((v.room(call, 1.4, -9, 6000), 0), (call, -14, .34), (call, -20, .62))


def screech(v, dur, semi=0):
    """A aguia: um grito rasgado que comeca alto e escorrega."""
    t = np.linspace(0, 1, n_(dur))
    f = np.interp(t, (0, .06, .30, .62, 1), (1500, 2720, 2900, 2350, 1480)) * 2 ** (semi / 12)
    f = f * (1 + .022 * np.sin(2 * np.pi * 31 * t_(dur)) + .012 * v.r.normal(0, 1, len(t)).cumsum() / len(t) ** .5)
    ph = 2 * np.pi * np.cumsum(f) / SR
    x = drive(np.sin(ph) + .6 * np.sin(2 * ph) + .45 * np.sin(3 * ph) + .8 * norm(bp(v.noise(dur), 1800, 8000)) * (.5 + .5 * np.sin(ph / 2)), 2.2)
    return env(x, (0, 0), (dur * .05, 1), (dur * .6, .8), (dur, 0))


def griffin_cry(v):
    lion = env(norm(bp(drive(long('fera', 1.1, -3, 1, -6), 3), 90, 3200)), (0, 0), (.12, 1), (1.1, 0))
    return v.room(mix((screech(v, 1.0), 0), (env(bend(src('grito', 0, .9), 2), (0, 0), (.1, 1), (.9, 0)), -9), (screech(v, .8, -7), -8, .03), (lion, -3, .02), (env(norm(bp(src('urro', 0, .9, -2), 100, 3000)), (0, 0), (.1, 1), (.9, 0)), -6)), 1.6, -10, 6000)


def cub_cry(v): return v.room(mix((screech(v, .34, 9), 0), (screech(v, .22, 12), -4, .22), (env(hum(v, .4, 9, 14), (0, .5), (.4, 0)), -14)), .4, -15)


def wing_beat(v):
    """Uma batida de asa: pano grosso, e o ar empurrado para baixo."""
    return v.room(mix((env(norm(lp(long('vento', .5, -3, -8), 900)), (0, 0), (.12, 1), (.5, 0)), 0), (v.air(.42, 110, 1500, .3, 1.6), 0), (bp(src('abafado', 0, .3, -5), 60, 2400), -3, .05), (v.scatter([v.snap(700, 5200, .02, .006)], .2, 14, 1, 3, .4), -13, .04)), .5, -17)


def feather_shot(v): return mix(*[(v.air(.13, 1100, 9800, .3, 2.2), -i, i * .028) for i in range(4)], (v.ring([(3136, .06, 1), (4699, .05, .5)], .14), -15, .02), (bp(src('sopro2', 0, .25, 9), 700, 9500), -6))


def griffin_dive(v):
    """Um segundo e pouco caindo do ceu: o grito, e o vento que nao para de crescer."""
    d = 1.5
    return v.room(mix((screech(v, .8, 1), -3), (env(norm(bp(long('vento2', d, 0, 12), 250, 9500)), (0, .1), (1.3, 1), (d, 0)), 0), (env(v.air(d, 300, 9000, .86, 1.5), (0, .2), (d, 1)), 0), (env(hum(v, d, 0, 16), (0, .1), (1.3, 1), (d, 0)), -11)), .5, -16)


def griffin_crash(v):
    """As garras abrem o chao. O som mais forte do estilo."""
    claws = mix(*[(env(norm(bp(src('serra', s, .3, -11), 300, 7000)), (0, 1), (.3, 0)), -5, i * .03) for i, s in enumerate((.08, .66, 1.2))])
    return v.room(mix((punch(src('impacto', 0, 1, -6)), 0), (fade(src('estouro', 0, 1.4, -7), .6), 1), (fade(src('trovao', 0, 2.2, -2), 1), -2), (v.sub(98, 26, 1.6, .45, 3.4), 1), (claws, -2, .02), (gust(v, 1.8, 150, 8000, .06), -1), (screech(v, 1.1, -3), -8, .18), (stones(v, 1.6, 90, -3), -5, .04)), 1.7, -11)


def yoyo_charge(v):
    """A linha da voltas nele, cada vez mais rapido, e o ar e sugado para dentro do casulo."""
    d = 2.95
    laps, at, parts = 0, .12, []
    while at < d - .1:
        parts.append((v.air(max(.09, .26 - .17 * at / d), 600, 6200, .5, 1.7), -10 + 7 * at / d, at))
        laps, at = laps + 1, at + .34 - .27 * (at / d) ** .8
    return v.room(mix((env(hum(v, d, -7, 2, 19), (0, .1), (2.2, .6), (d - .04, 1), (d, 0)), -2), (env(norm(bp(long('vento2', d, -8, 8), 160, 7000)), (0, .05), (1.6, .3), (d, 1)), 0), (env(v.air(d, 220, 9000, .95, 1.8), (0, .1), (d, 1)), -2), *parts), .5, -17)


def yoyo_awaken(v):
    """O Sopro do Grifo: o casulo rasga, duas asas abrem e ele grita por cima."""
    return v.room(mix((v.snap(400, 12000, .12, .03), 0), (fade(src('estouro', 0, 1.3, -4), .6), 0), (v.sub(110, 32, 1.1, .3, 3.2), 0), (gust(v, 1.9, 180, 9500, .08), 2), (wing_beat(v), 0, .02), (wing_beat(v), -2, .42), (v.ring([(587, 1.4, 1), (880, 1.3, .8), (1175, 1.2, .6), (1760, .8, .4)], 2), -12, .04)), 1.4, -11)


def hit_yoyo(v): return v.room(mix((hit_wood(v), -1), (tock(v, 1), 0), (env(hum(v, .14, 7, 2, rough=.7), (0, 1), (.14, 0)), -9), (hp(src('tapa3', 0, .12, 1), 700), -5)), .16, -21)


SOUNDS = {
    'yo_throw': (yo_throw, 3, -21), 'yo_catch': (yo_catch, 3, -20), 'yo_hum': (yo_hum, 1, -25), 'yo_grind': (yo_grind, 3, -19), 'yo_whirl': (yo_whirl, 1, -19.5), 'yo_deflect': (yo_deflect, 2, -15.5), 'yo_roll': (yo_roll, 1, -18.5),
    'yo_up': (yo_up, 1, -15), 'tornado': (tornado, 1, -15.5), 'funnel': (funnel, 1, -17.5), 'lasso_throw': (lasso_throw, 1, -19), 'lasso_wrap': (lasso_wrap, 2, -16.5), 'lasso_tug': (lasso_tug, 1, -16), 'lasso_hurl': (lasso_hurl, 1, -15.5),
    'swap_stick': (swap_stick, 1, -22), 'bar_throw': (bar_throw, 2, -22), 'bar_stick': (bar_stick, 2, -16), 'bar_dud': (bar_dud, 1, -21), 'hook_on': (hook_on, 1, -17), 'hook_off': (hook_off, 1, -19), 'gale_up': (gale_up, 1, -17),
    'moon_up': (moon_up, 1, -15), 'moon_fall': (moon_fall, 1, -15), 'moon_land': (moon_land, 1, -9.5), 'moon_grind': (moon_grind, 2, -15.5), 'moon_burst': (moon_burst, 1, -9.5), 'storm_spin': (storm_spin, 1, -14.5), 'storm_end': (storm_end, 1, -10.5),
    'griffin_call': (griffin_call, 1, -17), 'griffin_cry': (griffin_cry, 1, -13), 'cub_cry': (cub_cry, 1, -18), 'wing_beat': (wing_beat, 2, -18), 'feather_shot': (feather_shot, 2, -19), 'griffin_dive': (griffin_dive, 1, -13.5),
    'griffin_crash': (griffin_crash, 1, -8.5), 'yoyo_charge': (yoyo_charge, 1, -16), 'yoyo_awaken': (yoyo_awaken, 1, -10), 'hit_yoyo': (hit_yoyo, 3, -17),
}
