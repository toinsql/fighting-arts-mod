"""Enxada: terra que abre, raiz que aperta, palha, e os corvos em volta."""
from base import flesh, metal, stones, swing_heavy
from som import *


def dirt(v, dur=.3, count=26, semi=0):
    """Terra solta: torroes pequenos e uma pa que entra."""
    clod = [v.snap(180, 1500, .05, .014), v.snap(500, 3400, .03, .008), src('abafado', 0, .08, 9 + semi), src('tronco2', 0, .04, -9 + semi)]
    return v.scatter(clod, dur, count, 1.5, 6)


def creak(v, dur, *semi, name='rangido2'):
    """Madeira viva torcendo."""
    return norm(hp(long(name, dur, *semi, start=v.r.uniform(0, .5)), 140))


def caw(v, semi=0): return src('corvo', 0, .7, semi + v.near(1.5))


def hoe_take(v): return v.room(mix((src('tronco', 0, .4, 2), 0), (metal(v, -4, .5, .12), -9, .07), (dirt(v, .3, 16), -5, .1)), .3, -18)


def hoe_cut(v):
    """A enxada rasga o ar e arranca um pedaco do chao."""
    return v.room(mix((swing_heavy(v), 0), (env(metal(v, -7, .5, .16), (0, 1), (.4, 0)), -9, .07), (dirt(v, .3, 24), -4, .1), (v.sub(140, 60, .2, .05), -8, .1)), .3, -18)


def harvest_wave(v):
    """A onda da colheita: o corte corre pelo campo e deita tudo."""
    straw = v.scatter([v.snap(1200, 7000, .03, .008), v.snap(700, 4200, .04, .012)], .9, 90, .9, 5, .4)
    return v.room(mix((v.air(.95, 300, 4200, .15, 1.3), 0), (env(straw, (0, .3), (.15, 1), (.9, .1)), -5), (env(dirt(v, .9, 46), (0, 1), (.9, .2)), -6)), .5, -16)


def hoe_rush(v): return v.room(mix((v.air(.55, 260, 3000, .3, 1.5), 0), (dirt(v, .5, 34), -2), (creak(v, .5, 3, 7), -14), (src('abafado', 0, .3, -2), -3)), .25, -19)


def hoe_hook(v):
    """O gancho pega, e ele gira o inimigo uma volta inteira."""
    turn = v.air(.62, 220, 3400, .7, 1.5)
    return v.room(mix((flesh(v, -3), 0), (src('tronco', 0, .4, 0), -3), (creak(v, .9, -2, 3), -9, .06), (turn, -2, .45), (v.air(.3, 500, 4200, .6, 2), -5, .78)), .35, -17)


def hoe_throw(v): return v.room(mix((v.air(.5, 260, 4200, .15, 1.5), 0), (flesh(v, -2), 0), (src('tronco', 0, .4, -4), -3), (creak(v, .3, 6, -3), -10)), .35, -17)


def hoe_chop(v):
    """De cima pra baixo: o cabo estala, a lamina entra e o chao responde."""
    return v.room(mix((punch(src('tronco', 0, .5, 1 + v.near(1))), 0), (flesh(v, -3), 0), (metal(v, -6 + v.near(1), .5, .14), -10), (dirt(v, .35, 30), -6, .02), (v.sub(140, 48, .32, .08, 3), -5)), .3, -18)


def thorns(v):
    """O espantalho de espinhos fecha em volta."""
    snaps = v.scatter([src('estalo', 0, .08, -4), src('madeira2', 0, .05, -9), v.snap(1500, 8000, .02, .005)], .6, 26, .8, 6, .2)
    return v.room(mix((env(creak(v, .8, -7, 2, 6), (0, .2), (.5, 1), (.8, 0)), 0), (snaps, -2), (src('tronco', 0, .4, -7), -2, .55)), .35, -17)


def roots(v):
    """As raizes correm por baixo da terra."""
    crawl = env(norm(lp(long('porta', 1.3, -6, -2), 2600)), (0, .2), (.3, 1), (1.25, .2), (1.3, 0))
    return v.room(mix((crawl, -3), (env(dirt(v, 1.25, 80), (0, .5), (1.2, 1)), -1), (env(creak(v, 1.3, -12, -5), (0, 0), (.5, 1), (1.3, 0)), -4), (lp(long('trovao', 1.3, -8), 220) * 1, -9)), .4, -17)


def root_grab(v): return v.room(mix((dirt(v, .35, 34), -1), (creak(v, .5, -4, 5), -2), (src('tronco', 0, .4, -2), 0), (src('estalo', 0, .2, -6), -5, .05), (flesh(v, -2), -4)), .3, -18)


def furrow(v):
    """O corpo escorrega e o arado vai junto."""
    shape = lambda x: env(x, (0, 0), (.06, 1), (.36, .9), (.5, 0))
    return mix((shape(norm(bp(long('mar_tambor', .5, v.near(1), start=v.r.uniform(0, 3)), 220, 4200))), 0), (shape(dirt(v, .46, 34, v.near(1))), -2), (shape(norm(bp(v.noise(.5), 300, 2200))), -9))


def bury(v):
    """A cova: o chao abre, engole e fecha."""
    return v.room(mix((fade(src('impacto', 0, .9, -4), .3), 0), (dirt(v, .9, 90), -1, .04), (env(lp(src('trovao2', 0, 1.1, -8), 900), (0, 1), (1, 0)), -3), (creak(v, .7, -10, -4), -10), (src('abafado', 0, .5, -7), -1, .55), (v.sub(110, 36, .7, .18, 3), -4)), .6, -16, 3200)


def unearth(v): return v.room(mix((dirt(v, .6, 70), 0), (fade(src('impacto', 0, .7, 1), .3), -2), (v.air(.4, 250, 2600, .2), -6), (stones(v, .7, 20, -2), -8, .1)), .4, -17)


def fog(v):
    """O nevoeiro cai: um vento baixo, e o bando levanta de uma vez."""
    flock = env(src('corvos', 0, 2.6, -2), (0, 0), (.2, 1), (1.8, .7), (2.7, 0))
    wings = v.scatter([bp(src('sopro2', 0, .2, -6), 150, 2600), bp(src('sopro2', 0, .2, -2), 200, 3800)], 1.8, 34, .9, 5, .5)
    return v.room(mix((env(lp(long('vento', 3, -7), 1800), (0, 0), (.4, 1), (3, 0)), -2), (flock, -3, .1), (wings, -6, .1), (env(src('assombro', 0, 3.2, -4), (0, 0), (.5, 1), (2.6, 0)), -8), (dec(src('sino_igreja', 0, 3, -9), 1.0), -7)), 1.4, -11, 3000)


def crow_call(v): return v.room(mix((caw(v, -2), 0), (caw(v, 1), -6, v.r.uniform(.25, .5))), 1.3, -6, 2600)


def crow_flutter(v):
    """Ele some num punhado de penas e aparece do outro lado."""
    flap = [bp(src('sopro2', 0, .16, -4 + v.near(2)), 200, 4000) for _ in range(3)]
    return v.room(mix((v.air(.3, 300, 3600, .3), -2), *[(f, -1 - i, .05 * i) for i, f in enumerate(flap)], (caw(v, 2), -7, .05)), .5, -14)


def fog_end(v): return v.room(mix((v.air(.9, 200, 2400, .15, 1.3), 0), (caw(v, -4), -5, .2)), 1.0, -11, 3000)


def scarecrow(v):
    """O espantalho finca no chao, e um corvo pousa."""
    straw = v.scatter([v.snap(1200, 7000, .03, .008), v.snap(700, 4200, .04, .012)], .5, 44, 1.2, 5)
    return v.room(mix((punch(src('tronco', 0, .5, -3)), 0), (dirt(v, .3, 22), -4), (straw, -5, .05), (caw(v), -3, .28)), .4, -16)


def scarecrow_guard(v):
    straw = v.scatter([v.snap(1200, 7000, .03, .008), v.snap(700, 4200, .04, .012)], .4, 50, 1.6, 5)
    return v.room(mix((punch(src('tronco', 0, .5, 0)), 0), (src('madeira', 0, .2, -8), -2), (straw, -3, .01), (src('estalo', 0, .2, -5), -7, .03)), .25, -18)


def bloom(v):
    """A terra responde e floresce."""
    buds = v.scatter([src('balafon5', 0, .3, 7), src('koto2', 0, .4, 12), src('balafon', 0, .3, 12)], .7, 11, .9, 5, .2)
    return v.room(mix((env(dirt(v, .5, 30), (0, .5), (.4, 1)), -4), (v.air(.8, 400, 4200, .5, 1.3), -4), (buds, -3, .1)), .8, -12)


def charge(v):
    d = 2.9
    rise = lambda x: env(fit(x, n_(d)), (0, 0), (.5, .3), (d - .1, 1), (d, 0))
    return v.room(mix((rise(lp(long('trovao', d, -9, -4), 700)), 0), (rise(creak(v, d, -10, 2)), -6), (rise(dirt(v, d, 150)), -4), (rise(env(src('corvos', 0, 2.6, -3), (0, 1))), -8)), .6, -16)


def awaken(v):
    """Os mortos da terra acordam: o chao racha, as raizes sobem e o bando inteiro grita."""
    return v.room(mix((fade(src('estouro', 0, 1.2, -6), .6), 0), (env(lp(src('trovao', 0, 3.4, -5), 1600), (0, 1), (3, 0)), -1), (creak(v, 1.6, -12, -2, 3), -3, .05), (dirt(v, 1.8, 130), -5), (env(src('corvos', 0, 2.6, 0), (0, 0), (.15, 1), (2.5, 0)), 0, .25),
                      (dec(src('sino_igreja', 0, 4, -12), 1.5), -3), (v.sub(95, 30, 1.5, .4, 3), -1)), 1.8, -11, 3600)


SOUNDS = {
    'hoe_take': (hoe_take, 1, -21), 'hoe_cut': (hoe_cut, 2, -17), 'harvest_wave': (harvest_wave, 1, -18), 'hoe_rush': (hoe_rush, 1, -18), 'hoe_hook': (hoe_hook, 1, -15.5), 'hoe_throw': (hoe_throw, 1, -15),
    'hoe_chop': (hoe_chop, 2, -15), 'thorns': (thorns, 1, -16), 'roots': (roots, 1, -16), 'root_grab': (root_grab, 2, -16), 'furrow': (furrow, 3, -21), 'bury': (bury, 1, -13), 'unearth': (unearth, 1, -16),
    'fog': (fog, 1, -14.5), 'crow_call': (crow_call, 2, -22), 'crow_flutter': (crow_flutter, 3, -17.5), 'fog_end': (fog_end, 1, -19), 'scarecrow': (scarecrow, 1, -17), 'scarecrow_guard': (scarecrow_guard, 2, -15.5),
    'bloom': (bloom, 1, -19), 'enxada_awaken': (awaken, 1, -9.5), 'enxada_charge': (charge, 1, -16),
}
