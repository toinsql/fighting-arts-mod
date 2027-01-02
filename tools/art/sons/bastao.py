"""Bastao: metal oco que estica, pedra que levanta e uma serra inteira que acorda.

O bastao e um tubo: quando abre, cinco gomos correm e travam, um tique para cada um, e o tubo canta. A terra tem tres
tamanhos: o torrao (um anel da Crosta), o bloco (Pedreira, colunas) e a serra (paredao, torre, coluna gigante)."""
import numpy as np

from base import flesh, metal, stones
from enxada import dirt
from som import *


def tick(v, semi=0, dur=.05): return hp(dec(src(v.pick('bigorna3', 'ferro2'), 0, dur, 7 + semi + v.near(.7)), .014), 900)
def tube(v, semi=0, dur=.5, tau=.12):
    """O tubo oco vibrando: poucas notas, um pouco fora do tom, com madeira por dentro."""
    f = 2 ** (semi / 12)
    return mix((v.ring([(392 * f, tau, 1), (1058 * f, tau * .7, .8), (2070 * f, tau * .45, .5), (3420 * f, tau * .3, .3)], dur), 0), (bp(src('balafon', 0, dur, -5 + semi), 150, 3500), -4))
def crack(v, lo=300, hi=6000, tau=.02): return v.snap(lo, hi, .12, tau)
def rock(v, semi=0, dur=.5): return mix((punch(src('impacto2', 0, dur, 2 + semi + v.near(.7))), 0), (hp(src(v.pick('tapa2', 'tapa3'), 0, .2, -9 + semi), 300), -3), (src('madeira', 0, .1, -12 + semi), -6), (crack(v, 500, 7000, .012), -7))
def rumble(v, d, semi=0): return norm(bp(drive(mix((long('trovao', d, -2 + semi), 0), (long('porta', d, -7 + semi, -4 + semi), -3)), 2), 60, 2600))
def scrape(v, d, a, b): return norm(bp(long('serra', d, a, b), 160, 4200))


# ---------------------------------------------------------------- o bastao
def staff_swing(v): return mix((v.air(v.about(.27), 320, 3600, .48, 1.9), 0), (env(tube(v, 7, .3, .2), (0, 0), (.12, 1), (.3, 0)), -15), (bp(src('sopro2', 0, .3, 3 + v.near(1)), 200, 6000), -3))
def staff_spin(v):
    """Ele gira na mao: quatro passadas de ar, cada vez mais juntas."""
    out, at = [], 0
    for i in range(5):
        out.append((v.air(.15, 420, 3800, .5, 1.9), -4 + i * .9, at))
        at += .098 - i * .010
    return mix(*out, (env(tube(v, 12, .45, .3), (0, 0), (.2, 1), (.45, 0)), -20))
def staff_open(v):
    """Cinco gomos correm para fora e travam, e o tubo fica cantando."""
    run = [(tick(v, i * 2.2), -5 + i * .8, .012 + i * .021) for i in range(5)]
    slide = env(norm(bp(bend(src('serra', .08, .22, 2), -3, 9), 1200, 9500)), (0, .2), (.09, 1), (.16, 0))
    return v.room(mix((slide, -6), *run, (tube(v, 5, .6, .16), -4, .115), (metal(v, 3, .4, .10), -7, .115), (v.air(.18, 500, 6000, .7, 1.8), -5), (v.snap(1500, 9000, .03, .006), -5, .115)), .3, -17)
def staff_close(v):
    run = [(tick(v, 9 - i * 2.2), -6 + i * .5, i * .019) for i in range(5)]
    return v.room(mix((env(norm(bp(bend(src('serra', .08, .2, 4), 7, -4), 1000, 9000)), (0, 1), (.13, 0)), -7), *run, (src('ferro', 0, .14, 3), -3, .10), (src('tapa2', 0, .07, 3), -5, .10), (tube(v, 12, .2, .05), -8, .10)), .2, -19)
def staff_click(v): return v.room(mix((tick(v, 3), 0), (tick(v, 8, .03), -5, .045), (tube(v, 14, .2, .05), -9, .045)), .15, -20)
def staff_toss(v): return mix((v.air(.3, 700, 5200, .35, 1.8), 0), (env(tube(v, 16, .5, .2), (0, .3), (.1, 1), (.5, 0)), -15), (tick(v, 6), -9))
def staff_tap(v): return v.room(mix((tube(v, 0, .5, .11), 0), (rock(v, 2, .3), 0), (v.sub(170, 64, .18, .05), -8), (dirt(v, .2, 9), -9, .01)), .35, -17)
def staff_slam(v):
    """A ponta inteira no chao: pedra, tubo e o torrao que pula."""
    return v.room(mix((rock(v, -2, .7), 0), (punch(src('impacto', 0, .8, 1 + v.near(.6))), 0), (tube(v, -5, .7, .16), -4), (v.sub(135, 46, .36, .09, 3), -4), (crack(v, 400, 8000, .02), -2), (stones(v, .5, 24), -4, .03)), .45, -15)
def staff_throw(v): return v.room(mix((v.air(.34, 380, 4800, .3, 1.7), 0), *[(v.air(.1, 700, 5200, .5, 2), -5, .05 + i * .07) for i in range(4)], (tube(v, 9, .4, .14), -11), (src('palma', 0, .06, -3), -8)), .25, -19)
def staff_bounce(v): return v.room(mix((tube(v, 4, .5, .14), 0), (rock(v, 4, .25), -1), (v.snap(900, 8000, .02, .005), -4), (v.air(.2, 900, 6500, .2, 1.8), -7, .02)), .35, -17)
def staff_catch(v): return v.room(mix((hp(src('palma', 0, .14, -4), 300), 0), (src('tapa2', 0, .1, 1), -2), (tube(v, 7, .35, .07), -5, .004), (tick(v, 2), -7)), .16, -20)
def hit_staff(v):
    """Bastao no corpo: o osso recebe e o tubo responde oco."""
    return v.room(mix((flesh(v, 0), 0), (tube(v, v.pick(0, 2, 3), .35, .07), -3), (src('madeira', 0, .18, -6 + v.near(1)), -4), (v.snap(900, 6500, .02, .006), -6)), .2, -19)


# ---------------------------------------------------------------- a Crosta
def crust_take(v):
    """Um pedaco do chao se solta, sobe e encaixa."""
    return v.room(mix((dirt(v, .22, 16), -3), (crack(v, 300, 4500, .02), -2), (v.air(.28, 300, 2600, .7, 1.8), -7), (rock(v, 5, .25), 0, .30), (tube(v, 9, .25, .06), -7, .30), (tick(v, -2), -5, .305)), .25, -18)
def crust_lock(v):
    """O terceiro: pedra com pedra, e uma nota funda que fica."""
    return v.room(mix((rock(v, 1, .4), 0), (rock(v, 6, .2), -3, .05), (v.ring([(196, .8, 1), (294, .7, .8), (588, .5, .5), (882, .35, .35)], 1.2, .01), -3, .03), (v.sub(120, 60, .4, .12), -7)), .6, -14)
def crust_break(v): return v.room(mix((rock(v, 3, .5), 0), (crack(v, 700, 9000, .02), -1), (stones(v, .5, 28, 3), -1, .01), (flesh(v, -2), -5), (dirt(v, .4, 20), -4, .02)), .3, -17)
def crust_heavy(v):
    """Os tres aneis viram forca: tudo puxa para dentro e solta."""
    d = .34
    return v.room(mix((whoosh_rev(mix((v.air(.4, 200, 4000, .1, 1.4), 0), (stones(v, .4, 30), -3)), d), -3), (v.ring([(147, .8, 1), (220, .7, .8), (441, .5, .5), (660, .3, .3)], 1.1, .006), 0, d - .04), (rock(v, -3, .5), 0, d - .04), (v.sub(120, 42, .5, .14, 3), -2, d - .04)), .6, -15)


# ---------------------------------------------------------------- 1 e 2
def pole_plant(v): return v.room(mix((staff_slam(v), 0), (tube(v, -7, 1.0, .34), -3)), .4, -18)
def pole_kick(v): return v.room(mix((v.air(.26, 300, 4200, .42, 1.8), 0), (v.air(.18, 900, 6500, .5, 2.2), -7, .03), (env(creaking(v, .24), (0, 0), (.1, 1), (.24, 0)), -17)), .2, -20)
def creaking(v, d): return norm(hp(long('rangido2', d, 3, 7), 300))
def stone_rise(v):
    """Colunas saindo do chao, uma depois da outra."""
    return v.room(mix((env(rumble(v, .75), (0, .2), (.12, 1), (.75, 0)), -2), (env(scrape(v, .6, -12, -4), (0, 1), (.6, 0)), -7), *[(rock(v, -2 + i, .3), -4 - i * .5, .03 + i * .045) for i in range(4)], (stones(v, .7, 30), -7, .1)), .45, -15)
def stone_sink(v): return v.room(mix((env(rumble(v, .8, -3), (0, 1), (.8, 0)), 0), (env(scrape(v, .7, -6, -16), (0, .6), (.1, 1), (.7, 0)), -6), (stones(v, .8, 40, -3), -4), (env(v.air(.8, 200, 2200, .3, 1.3), (0, 1), (.8, 0)), -8)), .5, -15)
def earth_grab(v): return v.room(mix((dirt(v, .35, 30, -2), 0), (env(scrape(v, .3, -10, -2), (0, .3), (.15, 1), (.3, 0)), -6), (rock(v, 0, .3), 0, .12), (flesh(v, -5), -5, .12), (v.sub(140, 60, .2, .06), -8, .12)), .3, -17)
def earth_crush(v):
    """As duas metades fecham."""
    return v.room(mix((whoosh_rev(v.air(.25, 250, 4000, .1, 1.5), .10), -7), (rock(v, -4, .7), 0, .09), (punch(src('impacto', 0, .9, -3)), 0, .09), (crack(v, 300, 8000, .03), 0, .092), (v.sub(118, 38, .6, .16, 3), -1, .09), (stones(v, .9, 52, -1), -3, .11), (flesh(v, -3), -5, .09)), .6, -14)


# ---------------------------------------------------------------- 3 e 4
def pile_hit(v):
    """Ele abre de uma vez contra o chao: gomos, um cano batendo e a terra."""
    return v.room(mix((staff_open(v), -7), (punch(src('impacto', 0, .9, -2)), 1), (rock(v, -4, .7), 0), (tube(v, -9, 1.0, .26), -2), (fade(src('rojao', 0, .7, -4), .5), -4), (v.sub(125, 38, .6, .16, 3.2), -1), (crack(v, 300, 9000, .025), 0), (stones(v, .8, 40), -5, .04)), .6, -14)
def pile_under(v): return v.room(mix((env(rumble(v, .68, -4), (0, .2), (.66, 1), (.68, 0)), 0), (env(scrape(v, .68, -18, -6), (0, .1), (.66, 1), (.68, 0)), -6), (env(stones(v, .68, 44, -2), (0, .3), (.66, 1)), -8)), .3, -18)
def erupt(v):
    """A terra devolve: explosao de baixo para cima e pedra chovendo depois."""
    return v.room(mix((fade(src('estouro', 0, 1.2, -4), .5), 0), (punch(src('impacto', 0, .9, -4)), 0), (env(rumble(v, 1.1), (0, 1), (1.1, 0)), -2), (v.sub(115, 32, .9, .24, 3.2), 0), (crack(v, 250, 9000, .04), 0), (env(v.air(.8, 200, 5200, .2, 1.4), (0, 1), (.8, .2)), -3), (stones(v, 1.5, 70), -4, .18)), .9, -13)
def vault(v):
    """A vara enverga, range e joga ele."""
    bow = env(norm(hp(bend(src('rangido2', 0, .3), -4, 6), 200)), (0, .2), (.2, 1), (.28, 0))
    return v.room(mix((bow, -5), (tube(v, -3, .7, .22), -1, .17), (bp(src('koto_bate', 0, .5, -8), 80, 2500), -4, .17), (v.air(.55, 260, 3800, .3, 1.5), 0, .15), (rock(v, 3, .2), -5), (dirt(v, .2, 12), -8, .16)), .35, -17)
def helix(v):
    """Helice: passadas iguais e macias, pensadas para tocar uma atras da outra."""
    d = .5
    return env(mix(*[(v.air(.17, 240, 2000, .5, 1.6), -1, i * .083) for i in range(6)], (v.air(d, 300, 1800, .5, .6), -8)), (0, .5), (.1, 1), (.4, 1), (.64, 0))


# ---------------------------------------------------------------- 5, Pedreira
def block_pop(v): return v.room(mix((dirt(v, .2, 18), 0), (crack(v, 250, 3800, .025), 0), (src('abafado', 0, .2, 5), -3), (bend(v.air(.2, 260, 2000, .6), 0, 6), -8)), .2, -19)
def boulder_pop(v): return v.room(mix((env(rumble(v, .5, -2), (0, .3), (.15, 1), (.5, 0)), 0), (rock(v, -5, .5), 0), (dirt(v, .4, 34, -3), -2), (v.sub(120, 48, .3, .08, 3), -4), (stones(v, .5, 24), -6, .05)), .4, -16)
def block_bat(v):
    """A rebatida: madeira de taco, pedra e o tubo."""
    return v.room(mix((punch(src('tronco', 0, .35, 5 + v.near(1)), .02, 1.6), 0), (rock(v, 4, .3), 0), (tube(v, 2, .4, .09), -3), (v.snap(900, 9000, .025, .006), -1), (v.air(.3, 500, 5600, .25, 1.6), -5, .01), (v.sub(180, 70, .16, .05), -8)), .3, -17)
def block_burst(v): return v.room(mix((rock(v, 0, .5), 0), (crack(v, 400, 8000, .025), 0), (stones(v, .5, 34, 2), -2, .01), (dirt(v, .4, 22), -4), (v.sub(135, 54, .24, .07, 3), -6)), .35, -16)
def boulder_burst(v): return v.room(mix((fade(src('estouro', 0, 1.1, -2), .5), 0), (rock(v, -5, .7), 1), (punch(src('impacto', 0, .9, -3)), 0), (v.sub(118, 36, .7, .18, 3.2), -1), (crack(v, 300, 9000, .035), 0), (stones(v, 1.3, 76), -2, .04)), .8, -13)


# ---------------------------------------------------------------- 6, Obra
def wall_rise(v):
    """O paredao sobe raspando e para com um baque."""
    return v.room(mix((env(rumble(v, .55), (0, .5), (.3, 1), (.55, 0)), 0), (env(scrape(v, .4, -14, 0), (0, .3), (.33, 1), (.4, 0)), -4), (rock(v, -3, .5), 0), (punch(src('impacto', 0, .8, -2)), 1, .34), (src('porta', .1, .5, -5), -2, .34), (v.sub(120, 42, .45, .12, 3), -3, .34), (stones(v, .8, 40), -5, .36)), .6, -14)
def tower_rise(v):
    """Um andar atras do outro, cada um mais agudo, ate o topo travar."""
    d = .84
    return v.room(mix((env(rumble(v, d + .2, -1), (0, .6), (d, 1), (d + .2, 0)), 0), *[(rock(v, -6 + i * .9, .2), -3, .02 + i * .1) for i in range(8)], (env(scrape(v, d, -14, 3), (0, .3), (d, 1)), -6), (rock(v, 0, .5), 1, d), (punch(src('tronco', 0, .4, -4)), -2, d), (stones(v, .8, 30), -8, d)), .7, -14)
def shield_up(v):
    """Seis placas se soltam do chao e entram na roda."""
    return v.room(mix(*[(rock(v, 1 + i * 1.2, .2), -3, i * .045) for i in range(6)], (v.air(.55, 240, 2600, .5, 1.5), -2), (v.ring([(220, .7, 1), (330, .6, .7), (660, .4, .4)], 1, .03), -5, .2), (dirt(v, .4, 24), -6)), .45, -15)
def shield_fire(v): return v.room(mix(*[(rock(v, 2 + v.near(2), .2), -2, i * .03) for i in range(6)], *[(v.air(.3, 500, 6000, .25, 1.7), -3, i * .03) for i in range(4)], (v.sub(160, 60, .2, .06), -6), (crack(v, 600, 8000, .02), -3)), .35, -16)


# ---------------------------------------------------------------- 7, Coluna do Mundo
def column_grow(v):
    """O bastao engorda num tranco e depois estica sem parar: gomos do tamanho de portoes."""
    d = 1.1
    locks = [(mix((metal(v, -12 + i * 2, .7, .2), 0), (punch(src('impacto', 0, .5, -2 + i)), 0), (src('ferro', 0, .4, -12 + i * 2), -3)), -3 + i * .5, .06 + i * .21) for i in range(5)]
    return v.room(mix((punch(src('impacto', 0, .9, -4)), 1), (v.sub(110, 34, .8, .22, 3.2), 0), (env(rumble(v, d + .3, -2), (0, .7), (d, 1), (d + .3, 0)), -1), (env(norm(bp(bend(long('serra', d, -14), 0, 12), 200, 6000)), (0, .2), (d, 1)), -7), *locks, (env(v.air(d, 250, 6500, .9, 1.4), (0, .2), (d, 1)), -4), (stones(v, 1, 40), -7)), .9, -13)
def column_fall(v):
    """O ar sendo empurrado por uma coisa do tamanho de uma arvore, cada vez mais perto."""
    d = .6
    return v.room(mix((env(v.air(d, 130, 3200, .93, 1.3), (0, .15), (d - .02, 1), (d, .6)), 0), (env(norm(hp(long('rangido2', d, -14, -8), 70)), (0, 1), (.3, .5), (d, .2)), -5), (env(norm(lp(long('vento2', d, -4, 6, start=1), 3000)), (0, .1), (d, 1)), -2)), .5, -17)
def column_hit(v):
    """O tombo. A maior batida do estilo: metal, chao, grave longo e a serra inteira respondendo."""
    return v.room(mix((fade(src('estouro', 0, 1.3, -7), .7), 1), (punch(src('impacto', 0, .9, -6)), 1), (rock(v, -8, .8), 0), (metal(v, -14, 1.4, .5), -3), (src('gongo', 0, 1.8, -9), -7), (fade(src('rojao', 0, .9, -7), .5), 0), (v.sub(98, 27, 1.6, .44, 3.4), 2), (crack(v, 250, 9000, .05), 1), (env(rumble(v, 1.9, -5), (0, 1), (1.9, 0)), -3, .05), (stones(v, 2.0, 120, -2), -3, .1)), 1.7, -11)


# ---------------------------------------------------------------- despertar
def bastao_charge(v):
    """O chao escuta: batidas que chegam mais perto, pedrinhas subindo e a serra roncando."""
    d, beats, at = 2.9, [], 0
    for i in range(11):
        beats.append((mix((v.sub(96, 48, .3, .09, 3), 0), (hp(drive(src('tambor2', 0, .4, -2), 3), 180), 1), (rock(v, -4 + i * .6, .2), -2)), -9 + i * .8, at))
        at += .40 - i * .022
        if at > d - .25: break
    return v.room(mix(*beats, (env(rumble(v, d, -4), (0, .05), (1.5, .35), (d - .03, 1), (d, 0)), -1), (env(stones(v, d, 90, 4)[:n_(d)], (0, .5), (d, 1)), -4), (env(v.ring([(110, 9, 1), (165, 9, .7), (220, 9, .5), (441, 9, .5), (662, 9, .3)], d, .4), (0, 0), (1.2, .25), (d, 1)), -3)), .6, -15)
def bastao_awaken(v):
    """A serra levanta: a batida, o canto fundo da pedra e tudo caindo em volta."""
    song = env(v.ring([(110, 1.6, 1), (165, 1.5, .8), (220, 1.3, .6), (330, 1.1, .5), (660, .8, .25)], 2.6, .02), (0, 1), (2.6, 0))
    return v.room(mix((fade(src('estouro', 0, 1.3, -5), .6), 1), (punch(src('impacto', 0, .9, -5)), 1), (v.sub(106, 30, 1.4, .36, 3.4), 1), (crack(v, 250, 10000, .04), 0), (env(rumble(v, 1.9, -2), (0, 1), (1.9, 0)), -2, .04), (song, -4, .03), (env(src('coral', 0, 1.8, -5), (0, 0), (.15, 1), (1.8, 0)), -12, .05), (tube(v, -7, 1.3, .4), -6), (stones(v, 2.0, 100), -5, .15)), 1.5, -12)


SOUNDS = {
    'staff_swing': (staff_swing, 3, -22), 'staff_spin': (staff_spin, 2, -24), 'staff_open': (staff_open, 2, -17.5), 'staff_close': (staff_close, 2, -19), 'staff_click': (staff_click, 1, -21),
    'staff_toss': (staff_toss, 1, -23), 'staff_tap': (staff_tap, 2, -17), 'staff_slam': (staff_slam, 2, -13.5), 'staff_throw': (staff_throw, 2, -19), 'staff_bounce': (staff_bounce, 3, -16),
    'staff_catch': (staff_catch, 2, -18), 'hit_staff': (hit_staff, 4, -16.5), 'crust_take': (crust_take, 2, -18), 'crust_lock': (crust_lock, 1, -15.5), 'crust_break': (crust_break, 2, -15),
    'crust_heavy': (crust_heavy, 1, -14.5), 'pole_plant': (pole_plant, 1, -14), 'pole_kick': (pole_kick, 3, -20), 'stone_rise': (stone_rise, 2, -15), 'stone_sink': (stone_sink, 1, -18),
    'earth_grab': (earth_grab, 2, -16), 'earth_crush': (earth_crush, 1, -12), 'pile_hit': (pile_hit, 1, -11), 'pile_under': (pile_under, 1, -17), 'erupt': (erupt, 1, -10.5), 'vault': (vault, 1, -17),
    'helix': (helix, 1, -25), 'block_pop': (block_pop, 2, -19), 'boulder_pop': (boulder_pop, 1, -15.5), 'block_bat': (block_bat, 3, -14.5), 'block_burst': (block_burst, 3, -14), 'boulder_burst': (boulder_burst, 1, -10),
    'wall_rise': (wall_rise, 1, -12), 'tower_rise': (tower_rise, 1, -14), 'shield_up': (shield_up, 1, -16), 'shield_fire': (shield_fire, 1, -14), 'column_grow': (column_grow, 1, -11), 'column_fall': (column_fall, 1, -15),
    'column_hit': (column_hit, 1, -8), 'bastao_charge': (bastao_charge, 1, -16), 'bastao_awaken': (bastao_awaken, 1, -9),
}
