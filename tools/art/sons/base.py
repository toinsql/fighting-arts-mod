"""Os sons que todo estilo usa: passagem da arma, contato, peso, chao, parede e defesa.

O que os de antes tinham de errado, medido: quase tudo ficava abaixo de 150 Hz, entao soava como bumbo abafado e sumia na
caixinha do notebook. Aqui o contato fica entre 1 e 4 kHz, e o grave so acompanha."""
from som import *


def metal(v, semi=0, dur=.5, tau=.16):
    return dec(bell(src(v.pick('bigorna', 'bigorna2', 'bigorna3'), 0, dur, semi + v.near(.8)), 5200, -5, 1), tau)


def steel(v, semi=0, dur=.42):
    """O deslizar de uma lamina: raspa no ferro e canta."""
    s = bp(src('serra', v.pick(.08, .66, 1.2), .24, -2 + semi + v.near(1)), 1800, 11000)
    return mix((env(norm(fit(s, n_(dur))), (0, 0), (.02, 1), (.16, .4), (.3, 0)), 0), (env(norm(src('prato_raspa', .2, dur, 5 + semi)), (0, 0), (.06, 1), (dur, 0)), -5),
               (env(metal(v, 9 + semi, dur, .2), (0, .2), (.08, 1)), -12))


def flesh(v, semi=0):
    """Corpo que recebe: couro, osso e pano."""
    return mix((bell(punch(src(v.pick('abafado', 'abafado2'), 0, .3, 2 + semi + v.near(.8)), .02, 1.5), 90, -6, .7), 0), (hp(src(v.pick('tapa', 'tapa2', 'tapa3'), 0, .13, -7 + semi + v.near(1)), 500), -2),
               (src(v.pick('estalo', 'estalo2'), 0, .09, -6 + semi), -9), (v.sub(210, 84, .13, .035), -11))


def swing_blade(v): return mix((v.air(v.about(.25), 900, 7600, .42, 2), 0), (env(steel(v, 3, .3), (0, 0), (.08, 1), (.24, 0)), -12), (bp(src('sopro2', 0, .32, 9 + v.near(1)), 500, 9000), -5))
def swing_heavy(v): return mix((v.air(v.about(.38), 260, 2600, .5, 1.9), 0), (v.air(.28, 1200, 6000, .55, 3), -9, .05), (bp(src('sopro2', 0, .32, 1 + v.near(1)), 150, 5000), -2, .05), (src('rangido', .2, .16, 4), -22, .04))
def swing_kick(v): return mix((v.air(v.about(.21), 380, 4200, .5, 1.9), 0), (bp(src('sopro2', .03, .29, 6 + v.near(1)), 250, 8000), -2), (hp(src('palma', 0, .07, -5), 900), -14, .09))
def swing_light(v): return mix((v.air(v.about(.16), 1800, 9800, .4, 2.4, 2), 0), (v.ring([(5200, .05, 1), (7900, .035, .6)], .16, .02), -16, .03), (v.air(.11, 800, 4000, .5), -9))
def swing_paper(v):
    flap = v.scatter([v.snap(900, 7000, .018, .005), v.snap(500, 3200, .025, .007)], .16, 11, 1, 3, .3)
    return mix((v.air(v.about(.24), 420, 3200, .45), 0), (flap, -4, .03), (bp(src('abafado', 0, .1, 14), 300, 4000), -12, .05))


def hit_blade(v):
    rip = env(norm(bp(src('serra', v.pick(.08, .66), .2, -7), 1100, 9000)), (0, 1), (.03, .7), (.14, 0))
    return v.room(mix((rip, 0), (flesh(v, 1), -1, .003), (metal(v, -2, .4, .09), -12), (v.snap(2600, 12000, .03, .005), -5)), .22, -19)
def hit_fist(v): return v.room(mix((flesh(v, 2), 0), (hp(src('palma', 0, .2, -4 + v.near(1)), 400), -3), (bell(src('chute', 0, .2, 7), 220, 4), -13)), .18, -20)
def hit_kick(v): return v.room(mix((flesh(v, -1), 0), (hp(src(v.pick('tapa', 'tapa3'), 0, .3, -5 + v.near(.8)), 450), -1), (drive(src('chute', 0, .25, 5), 3), -12), (v.snap(300, 1600, .09, .025), -9)), .22, -18)
def hit_wood(v): return v.room(mix((punch(src('tronco', 0, .4, 5 + v.near(1))), -2), (flesh(v, -2), 0), (src('madeira', 0, .2, -10 + v.near(1)), -4), (v.scatter([v.snap(300, 2600, .03, .008), v.snap(1200, 5200, .015, .004)], .22, 16), -8, .02)), .22, -19)
def hit_crystal(v): return v.room(mix((hp(src(v.pick('vidro', 'vidro3'), 0, .4, 3 + v.near(1)), 1200), -5), (v.ring([(2093, .22, 1), (3136, .2, .8), (4699, .12, .5), (6272, .07, .3)], .6), -9), (flesh(v, 1), 0), (metal(v, 5, .4, .1), -12)), .3, -16)
def hit_arrow(v):
    shake = src('koto_bate', 0, .35, 7 + v.near(1))
    return v.room(mix((src('madeira2', 0, .2, -5 + v.near(1)), 0), (flesh(v, 4), -2), (v.snap(1800, 9000, .025, .005), -4), (env(hp(shake, 200), (0, 1), (.3, 0)), -9, .01)), .16, -20)
def hit_paper(v): return v.room(mix((bp(src('palma', 0, .2, -7 + v.near(1)), 250, 6500), 0), (src('tronco2', 0, .18, 3 + v.near(1)), -6), (v.scatter([v.snap(900, 7000, .018, .005), v.snap(500, 3000, .025, .007)], .2, 18), -5, .006), (src('abafado', 0, .2, 7), -5)), .16, -20)
def hit_bamboo(v): return v.room(mix((punch(src(v.pick('balafon', 'balafon5'), 0, .25, -9 + v.near(1.5))), -3), (src('madeira', 0, .2, -7 + v.near(1)), -1), (flesh(v, 0), -1), (hp(src('tapa', 0, .1, -2), 900), -7)), .2, -19)
def hit_fire(v):
    whoof = env(norm(bp(src('fogo', v.r.uniform(0, 2.5), .5, 7), 140, 5200)), (0, 0), (.02, 1), (.42, 0))
    return v.room(mix((hit_kick(v), 0), (whoof, -5, .008), (v.air(.35, 250, 2400, .12, 1.6), -7), (hp(src('brasas', v.r.uniform(0, 3.5), .45, 1), 1500), -6, .03)), .22, -19)
def hit_heavy(v): return v.room(mix((punch(src(v.pick('tapa', 'tapa3'), 0, .3, -9 + v.near(.6)), .02, 1.5), 0), (punch(src('impacto', 0, .6, 1 + v.near(1))), -2), (v.sub(150, 52, .34, .09, 3), -3), (bell(src('impacto2', 0, .5, -3), 1800, 4), -7)), .3, -17)
def knock(v): return v.room(mix((flesh(v, -4), 0), (v.air(.32, 300, 2600, .2, 1.7), -4, .01), (v.sub(150, 60, .22, .06), -6)), .22, -18)


def stones(v, dur, count, semi=0):
    return v.scatter([src('porta', .15, .08, 5 + semi), src('madeira', 0, .05, -11 + semi), src('impacto2', 0, .06, 2 + semi), src('tronco2', 0, .05, -6 + semi)], dur, count, 1.7, 7)


def slam(v): return v.room(mix((punch(src('impacto', 0, .8, 0 + v.near(.6))), 0), (drive(src('bumbo', 0, .8, 1), 2.4), -6), (v.sub(130, 46, .4, .1, 3), -7), (hp(src('tapa2', 0, .3, -9), 300), -1), (stones(v, .55, 30), -3, .03)), .4, -16)
def blast(v): return v.room(mix((fade(src('estouro', 0, 1.1, -2 + v.near(.8)), .5), 0), (drive(src('rojao', 0, .7, -3), 2), -1), (v.sub(120, 38, .7, .2, 3), -3), (v.air(.7, 200, 3600, .1, 1.5), -9), (stones(v, .8, 18, 2), -14, .08)), .7, -15)
def wall(v): return v.room(mix((punch(src('impacto', 0, .8, -1)), 0), (punch(src('tronco', 0, .4, -4)), -4), (src('porta', .1, .6, -1), -3), (hp(src('tapa3', 0, .3, -9), 400), -5), (stones(v, 1, 46, 1), -4, .02), (v.sub(125, 46, .35, .1), -6)), .45, -16)
def guard(v): return v.room(mix((dec(src(v.pick('ferro', 'ferro2'), 0, .6, -3 + v.near(1)), .12), 0), (src('tronco2', 0, .2, 0), -5), (flesh(v, 0), -4), (v.snap(2400, 10000, .02, .004), -7)), .2, -18)
def parry(v): return v.room(mix((dec(src('bigorna2', 0, 1.3, 1 + v.near(.5)), .32), 0), (dec(src('bigorna3', 0, 1, 6), .2), -6), (hp(src('prato_curto', 0, .5, 3), 2500), -8), (v.snap(3000, 14000, .03, .005), -4), (v.sub(180, 70, .16, .05), -8)), .5, -14)
def dash(v): return mix((v.air(v.about(.3), 320, 3400, .25, 1.6), 0), (bp(src('sopro', 0, .3, -1 + v.near(1)), 200, 8000), -6), (v.snap(200, 1100, .07, .02), -11))
def leap(v): return mix((v.air(.42, 260, 2800, .22, 1.5), 0), (bp(src('sopro2', 0, .32, -2), 120, 4000), -3), (src('abafado', 0, .2, 4), -9), (v.scatter([v.snap(200, 1400, .03, .009)], .2, 10), -12, .02))
def dive(v): return mix((env(v.air(.75, 500, 5200, .8, 1.7), (0, .3), (.6, 1)), 0), (env(norm(bp(bend(src('vento2', 1, .7), 2, 12), 400, 9000)), (0, 0), (.55, 1), (.68, 0)), -7))
def land(v): return v.room(mix((src('abafado', 0, .3, 0), 0), (src('abafado2', 0, .2, 5), -4, .045), (v.scatter([v.snap(250, 2200, .03, .008)], .16, 12), -8)), .16, -20)


def final(v):
    """O ultimo inimigo cai: um baque, e o ar volta devagar."""
    back = env(lp(src('cine_sobe', 0, 1.1), 2600), (0, 0), (1, 1), (1.1, 0))
    return v.room(mix((hit_heavy(v), 0), (v.sub(118, 34, 1, .28, 3), -2), (dec(src('cine', .3, 1.4, 1), .4), -3), (dec(src('gongo', 0, 2, -3), .6), -11), (back, -16, .1)), 1.0, -13)


SOUNDS = {
    'swing_blade': (swing_blade, 3, -23), 'swing_heavy': (swing_heavy, 3, -21.5), 'swing_kick': (swing_kick, 3, -22), 'swing_light': (swing_light, 3, -24), 'swing_paper': (swing_paper, 3, -23),
    'hit_blade': (hit_blade, 4, -17), 'hit_fist': (hit_fist, 4, -16.5), 'hit_kick': (hit_kick, 4, -16), 'hit_wood': (hit_wood, 3, -16.5), 'hit_crystal': (hit_crystal, 3, -17), 'hit_arrow': (hit_arrow, 3, -17),
    'hit_paper': (hit_paper, 3, -17), 'hit_bamboo': (hit_bamboo, 3, -16.5), 'hit_fire': (hit_fire, 3, -15.5), 'hit_heavy': (hit_heavy, 3, -14.5), 'knock': (knock, 2, -17),
    'slam': (slam, 2, -13.5), 'blast': (blast, 2, -13), 'wall': (wall, 2, -13.5), 'guard': (guard, 3, -17.5), 'parry': (parry, 2, -15), 'dash': (dash, 2, -22),
    'leap': (leap, 2, -20), 'dive': (dive, 1, -21), 'land': (land, 2, -21), 'final': (final, 1, -12),
}
