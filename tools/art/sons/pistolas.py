"""Pistolas: polvora, latao e cobra.

O tiro e gravacao de arma de verdade: pistola .45 e 9 mm nos cliques, submetralhadora na mini uzi, calibre 12 nos pesados. A cobra e sopro agudo com a lingua batendo, e o chocalho e madeira seca muito rapida."""
import numpy as np

from base import flesh, metal, stones
from som import *


def crack(v, lo=900, hi=12000, tau=.011): return v.snap(lo, hi, .09, tau)
def click(v, semi=0, dur=.05): return hp(dec(src(v.pick('bigorna3', 'ferro2'), 0, dur, 9 + semi + v.near(1)), .014), 900)
def body(v, semi=0, dur=.5): return norm(bell(bell(punch(bp(fade(src(v.pick('rojao', 'rojao2'), 0, dur, semi + v.near(.6)), dur * .6), 190, 9000), .02, 1.6), 2300, 9, .6), 220, -5, .8))


def slide(v, semi=0):
    """O ferrolho: vai e volta."""
    return mix((click(v, semi), 0), (click(v, semi + 4), -3, .052), (env(norm(bp(v.noise(.06), 2500, 9000)), (0, 0), (.03, 1), (.06, 0)), -15, .006))


# ---------------------------------------------------------------- tiro
# O tiro e gravacao de arma de verdade (fontes/tiro*.flac). Gravado de perto ele e so um estalo: `fire` levanta o corpo e a
# cauda que ja estao na gravacao, como faz a mesa de som de um filme, e `eco` e o mesmo tiro gravado de longe.
def fire(name, semi=0, dur=.9, lift=.4, k=2, air=1.6):
    x = norm(src(name, 0, dur, semi))
    x = norm(bell(x, 900, -4, .8) + air * hp(x, 3200, 1))
    e = np.maximum(np.abs(x), norm(signal.lfilter([1], [1, -np.exp(-1 / (SR * .012))], np.abs(x)))) + 1e-5
    return fade(norm(np.tanh(x * np.minimum(e ** -lift, 9) * k)), dur * .35)


def eco(v, semi=0, dur=1.1, dark=5200): return fade(lp(fire(v.pick('tiro_eco', 'tiro_eco2'), semi, dur, .3, 1.5), dark), dur * .5)


def shot(v, near=None, semi=0, tail=-9):
    """Uma pistola: o estalo do ouvido de quem atira, o estouro na boca do cano, o soco no peito, o eco no morro e o ferrolho."""
    semi += v.near(.3)
    return mix((fire(v.pick('tiro9', 'tiro9b'), semi), 0), (fire(near or v.pick('tiro45', 'tiro45b'), semi), -2), (v.sub(170, 58, .12, .03, 2.5), -17), (eco(v, semi), tail, .012), (slide(v), -21, .05))


def gun_shot(v): return shot(v)
def gun_both(v): return mix((shot(v, 'tiro45', -1), 0), (shot(v, 'tiro38', 1), -1, .021), (v.sub(140, 46, .24, .06, 3), -16))
def gun_fang(v): return mix((hiss(v, .34, .12), 0), (v.ring([(1480, .12, 1), (2960, .07, .4)], .3), -12), (v.air(.3, 900, 8000, .2, 1.5), -4))
def gun_uzi(v): return mix((fire(v.pick('tiro_rajada', 'tiro_rajada2', 'tiro_rajada3', 'tiro_rajada4'), v.near(.4), .28, .36), 0), (v.sub(190, 80, .07, .02, 2.5), -19), (eco(v, 3, .35), -15, .01), (click(v, 2), -18, .03))
def gun_heavy(v): return mix((fire('tiro12', -2, 1.25, .46), 0), (fire('tiro9', -4, .9), 0, .001), (fire('tiro45', -5, .9), -3), (v.sub(125, 36, .4, .08, 3), -19), (eco(v, -3, 1.7), -10, .015), (slide(v, -4), -19, .16))
def gun_recoil(v): return mix((fire('tiro12', 1, 1, .44), 0), (fire('tiro9b', -1), 0, .001), (v.sub(145, 44, .28, .06, 3), -20), (eco(v, -1, 1.3), -10, .012), (v.air(.45, 300, 5200, .3, 1.5), -14, .04))
def gun_charge(v):
    d = .46
    return mix((env(v.air(d, 300, 7000, .93, 1.8), (0, .2), (d, 1)), 0), (env(v.ring([(620, 2, 1), (931, 2, .6), (1864, 2, .3)], d, .2), (0, .1), (d, 1)), -12), (slide(v, -3), -4, .02), (slide(v, -1), -6, .11))


def gun_beam(v):
    """O feixe: um estouro que nao acaba, com a cobra assoprando dentro."""
    d = 1.05
    roar = norm(bp(drive(long('fogo', d, 2, 6), 3), 120, 6000))
    hum = drive(v.ring([(98, 9, 1), (147, 9, .8), (196, 9, .6), (392, 9, .3)], d, .03), 3) * (.75 + .25 * np.sin(2 * np.pi * 10 * t_(d)))
    return v.room(mix((fire('tiro12', -4, 1.2, .46), 3), (fire('tiro9', -4, .9), 2, .001), (env(hp(roar, 300), (0, 1), (.9, .9), (d, 0)), 2), (env(hum, (0, .6), (.1, 1), (.95, 1), (d, 0)), -8), (env(hiss(v, d, .5), (0, .5), (.9, 1), (d, 0)), -7)), .7, -14)


def gun_burst(v): return v.room(mix((fade(src('estouro', 0, 1.1, 0 + v.near(.6)), .6), 0), (crack(v, 400, 9000, .02), -3), (v.sub(125, 38, .6, .18, 3), -2), (v.air(.6, 200, 4500, .08, 1.3), -6), (stones(v, .7, 20, 3), -10, .06)), .7, -14)


def gun_ricochet(v):
    """A bala no ferro: uma nota que escorrega."""
    d, t = .42, t_(.42)
    f = v.about(3400, .12) * (1 - .45 * (t / d) ** .7)
    whine = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t / .13)
    return v.room(mix((click(v, 4), 0), (crack(v, 2500, 13000, .004), -3), (whine * (1 + .3 * np.sin(2 * np.pi * 38 * t)), -6), (v.air(.3, 1500, 8000, .15, 1.6), -7)), .4, -15, 7000)


def gun_empty(v): return mix((click(v, 2), 0), (src('tronco2', 0, .03, 12), -8), (click(v, 7, .03), -8, .03))


def gun_spin(v):
    """A arma girando no dedo: o anel do gatilho canta e cada volta passa no ar."""
    d, parts = .46, []
    for i in range(4): parts.append((v.air(.13, 700, 5200, .5, 1.8), -2 - i * .6, i * .105))
    for i in range(7): parts.append((click(v, 6 + i * .5, .03), -15, .02 + i * .06))
    return mix(*parts, (env(v.ring([(2480, .5, 1), (5230, .4, .4)], d, .05), (0, .2), (.3, 1), (d, 0)), -24))


def gun_cool(v): return mix((env(norm(bp(v.noise(.9), 2200, 12000)), (0, 0), (.05, 1), (.3, .45), (.9, 0)), 0), (env(src('sopro', 0, .6, 4), (0, 0), (.1, 1), (.6, 0)), -6), (slide(v, -2), -5, .02))
def holster(v): return mix((env(norm(bp(src('serra', .66, .14, 2), 1200, 8000)), (0, 0), (.05, 1), (.14, 0)), -5), (src('tapa2', 0, .09, 2), -6), (click(v, 1), -2, .07), (src('abafado2', 0, .15, 7), -6, .05))
def slide_rack(v): return v.room(mix((env(norm(bp(src('serra', .08, .12, 4), 1500, 9000)), (0, .3), (.08, 1), (.12, 0)), -6), (click(v, -4, .08), -1, .02), (click(v, -1, .08), 0, .15), (metal(v, 4, .3, .05), -9, .15), (src('ferro', 0, .09, 2), -5, .15)), .25, -18)
def mag_out(v): return mix((click(v, 0), 0), (env(norm(bp(src('serra', .66, .1, 6), 1800, 9000)), (0, 0), (.04, 1), (.1, 0)), -8, .02), (src('ferro2', 0, .14, 5), -8, .33), (src('ferro', 0, .14, 8), -10, .37), (click(v, 5), -12, .46))
def mag_in(v): return v.room(mix((src('tapa2', 0, .08, 3), -4), (click(v, -5, .09), 0), (src('ferro', 0, .12, -1), -3), (click(v, 1), -3, .09), (slide(v), -4, .13)), .2, -19)
def reload_cue(v): return v.ring([(2637, .09, 1), (5274, .05, .35)], .2)


def reload_perfect(v):
    """No ritmo: o pente entra, uma nota sobe e a cobra responde."""
    return v.room(mix((mag_in(v), 0), (v.ring([(1318, .3, 1), (2637, .2, .5)], .5), -9, .02), (v.ring([(1976, .35, 1), (3951, .2, .5)], .6), -8, .09), (hiss(v, .5, .15), -5, .06), (v.air(.35, 600, 9000, .2, 1.5), -6)), .5, -14)


def uzi_turn(v): return v.room(mix(*[(click(v, -4 + i * 2, .07), -1 - i * .3, i * .045) for i in range(4)], (env(norm(bp(bend(src('serra', .08, .2), -2, 7), 900, 8000)), (0, 0), (.15, 1), (.2, 0)), -4), (slide_rack(v), 0, .2)), .2, -19)
def coin_toss(v): return v.room(mix(*[(v.ring([(f, .35, 1), (f * 2.76, .2, .5), (f * 5.4, .08, .25)], .7), -3, i * .05) for i, f in enumerate((2980, 3320, 3710))], (v.air(.3, 900, 6000, .3), -10)), .5, -15, 8000)
def coin_hit(v): return v.room(mix((crack(v, 2500, 14000, .004), -2), (v.ring([(3320, .5, 1), (4430, .4, .6), (9160, .2, .4), (12400, .1, .2)], 1), 0), (click(v, 6), -4)), .7, -12, 9000)


# ---------------------------------------------------------------- cobra
def hiss(v, d, peak=.3):
    x = norm(hp(v.noise(d), 3800) * .7 + bp(v.noise(d), 5200, 9800))
    flick = .78 + .22 * np.sin(2 * np.pi * np.cumsum(np.linspace(34, 22, n_(d))) / SR)
    return env(x * flick, (0, 0), (d * peak, 1), (d * .8, .6), (d, 0))


def rattle(v, d, first=26, last=46):
    """O chocalho, cada vez mais rapido."""
    out, at = np.zeros(n_(d) + 4000), 0
    while at < d - .02:
        g = hp(bend(v.snap(1800, 9000, .016, .004), v.near(2)), 1500) * v.r.uniform(.6, 1)
        i = n_(at)
        out[i:i + len(g)] += g[:len(out) - i]
        at += 1 / (first + (last - first) * at / d)
    return norm(out[:n_(d)])


def growl(v, d, semi=0): return norm(bp(drive(long('fera', d, -6 + semi, -2 + semi, -8 + semi), 3), 90, 3800))


def snake_mark(v): return mix((hiss(v, .22, .2), 0), (v.ring([(1245, .09, 1), (1865, .07, .6)], .2), -9), (rattle(v, .14, 50, 60), -10))
def snake_hiss(v): return v.room(mix((hiss(v, .85, .18), 0), (rattle(v, .8), -10), (env(norm(bp(long('sopro', .85, 2, 6), 400, 5000)), (0, 0), (.15, 1), (.85, 0)), -6)), .4, -16, 8000)
def snake_rush(v): return v.room(mix((hiss(v, .6, .3), 0), (v.air(.6, 350, 6000, .3, 1.5), 0), (rattle(v, .5, 40, 60), -9), (env(norm(bp(src('porta', .1, .5, 7), 600, 6000)), (0, 0), (.1, 1), (.5, 0)), -12)), .4, -16)
def snake_bite(v): return v.room(mix((flesh(v, 3), 0), (src('madeira2', 0, .09, -1), -1), (crack(v, 1800, 11000, .006), -5), (hiss(v, .3, .1), -7)), .2, -19)
def snake_coil(v): return v.room(mix((env(norm(bp(long('serra', 1.1, -14, -9), 200, 4500)), (0, 0), (.3, 1), (1.1, 0)), -4), (stones(v, 1, 30, -2), -8), (hiss(v, 1.1, .4), -4), (rattle(v, 1, 20, 44), -9)), .5, -16)
def snake_squeeze(v): return v.room(mix((env(norm(bp(bend(src('rangido2', 0, .35), -3, 5), 200, 5000)), (0, 0), (.25, 1), (.35, 0)), -5), (flesh(v, -1), 0, .1), (v.scatter([src('estalo2', 0, .03, -3), src('madeira', 0, .03, -4)], .16, 9), 1, .08), (v.sub(140, 50, .3, .08, 3), -9, .1)), .35, -17)
def viper_shot(v): return mix((shot(v, semi=1), 0), (hiss(v, .4, .3), -14, .05), (v.air(.38, 700, 8000, .35, 1.7), -17, .04))
def viper_stick(v): return mix((flesh(v, 5), -2), (click(v, 2), 0, .01), (v.ring([(1760, .05, 1)], .09), -9, .05), (v.ring([(1760, .05, 1)], .09), -11, .15))


def boiuna_rise(v):
    """O chao abre e ela sobe: pedra, escama e uma garganta do tamanho de um barco."""
    d = 1.9
    return v.room(mix((env(stones(v, d, 90, -5), (0, 1), (d, .2)), -3), (env(norm(lp(long('trovao', d, -3), 900)), (0, 0), (.2, 1), (d, .2)), 0), (env(norm(bp(long('serra', d, -18, -12), 120, 3800)), (0, 0), (.7, 1), (d, .2)), -5),
                      (env(growl(v, 1.5, -4), (0, 0), (.6, 1), (1.5, 0)), -2, .35), (hiss(v, 1.2, .3), -5, .7), (rattle(v, 1.5, 14, 40), -8, .3)), .9, -13)


def boiuna_charge(v):
    d = 1.08
    return v.room(mix((env(v.air(d, 200, 9000, .96, 1.5), (0, .1), (d, 1)), 0), (env(drive(v.ring([(110, 9, 1), (165, 9, .7), (220, 9, .5)], d, .1), 3) * (.6 + .4 * np.sin(2 * np.pi * np.cumsum(np.linspace(6, 26, n_(d))) / SR)), (0, .1), (d, 1)), -3),
                      (env(hiss(v, d, .9), (0, .2), (d, 1)), -3), (env(norm(long('vidro_canta', d, -12, 7)), (0, 0), (d, 1)), -13), (rattle(v, d, 24, 80), -8)), .4, -17)


def boiuna_fire(v):
    """O canhao, e ela rugindo enquanto atravessa."""
    return v.room(mix((fire('tiro12', -7, 1.3, .46), 3), (fire('tiro9', -6, .9), 1, .002), (fade(src('estouro', 0, 1.2, -6), .5), 0), (fade(src('rojao', 0, .9, -8), .5), 0), (v.sub(105, 30, 1.3, .36, 3.2), 0), (env(growl(v, 1.5, 1), (0, 0), (.08, 1), (1.5, 0)), -1, .05), (v.air(1.3, 200, 6500, .15, 1.2), -2),
                      (hiss(v, 1.3, .1), -6, .05), (stones(v, 1.3, 40, -2), -10, .1)), 1.4, -12)


def boiuna_bite(v):
    """Duas paredes de dente fecham."""
    jaw = mix((punch(src('impacto', 0, .8, -4)), 0), (src('porta', 0, .5, -7), -2), (src('madeira2', 0, .2, -12), -1), (punch(src('tronco', 0, .4, -9)), -3))
    return v.room(mix((whoosh_rev(v.air(.3, 250, 5000, .1, 1.5), .12), -6), (jaw, 0, .1), (fade(src('estouro', 0, 1.3, -7), .7), 1, .105), (v.sub(100, 28, 1.5, .42, 3.4), 1, .1), (growl(v, 1.1, -3), -5, .12), (stones(v, 1.5, 80, -3), -6, .15), (hiss(v, 1.0, .2), -9, .2)), 1.6, -11)


def hit_bullet(v): return v.room(mix((flesh(v, 4), 0), (crack(v, 1500, 9000, .005), -4), (src('palma', 0, .05, -6), -5), (v.sub(230, 95, .1, .03), -8)), .15, -21)


def pistolas_charge(v):
    """A pele aperta: um chocalho que acelera e a cobra assoprando cada vez mais perto."""
    d = 2.9
    return v.room(mix((rattle(v, d, 9, 62) * np.linspace(.3, 1, n_(d)) ** 1.3, 0), (env(hiss(v, d, .93), (0, .1), (1.4, .35), (d - .03, 1), (d, 0)), 0), (env(norm(bp(long('serra', d, -16, -4), 150, 4200)), (0, 0), (1.5, .4), (d, 1)), -7), (env(growl(v, d, -5), (0, 0), (2.3, .6), (d, 1)), -6),
                      *[(v.sub(90, 50, .22, .06, 3), -7 + i * .6, i * .34 - i * i * .009) for i in range(10)]), .5, -16)


def pistolas_awaken(v):
    """A casca estoura, o olho abre e as duas armas engatilham."""
    return v.room(mix((crack(v, 400, 12000, .03), 0), (fade(src('estouro', 0, 1.2, -3), .5), 0), (fade(src('rojao', 0, .9, -5), .5), 0), (v.sub(110, 32, 1.1, .3, 3.2), 0), (v.scatter([src('madeira', 0, .05, -2), src('palma', 0, .05, -4), v.snap(1200, 8000, .02, .005)], .7, 46), -3, .02),
                      (env(growl(v, 1.3, 2), (0, 0), (.1, 1), (1.3, 0)), -3, .04), (hiss(v, 1.7, .12), -2, .06), (slide_rack(v), -4, .62)), 1.2, -12)


SOUNDS = {
    'gun_shot': (gun_shot, 3, -14.5), 'gun_both': (gun_both, 2, -12.5), 'gun_fang': (gun_fang, 1, -19), 'gun_uzi': (gun_uzi, 4, -17.5), 'gun_heavy': (gun_heavy, 1, -10), 'gun_recoil': (gun_recoil, 1, -12),
    'gun_charge': (gun_charge, 1, -19), 'gun_beam': (gun_beam, 1, -11), 'gun_burst': (gun_burst, 2, -12), 'gun_ricochet': (gun_ricochet, 3, -17), 'gun_empty': (gun_empty, 1, -23), 'gun_spin': (gun_spin, 2, -21),
    'gun_cool': (gun_cool, 1, -22), 'holster': (holster, 1, -19), 'slide_rack': (slide_rack, 1, -17), 'mag_out': (mag_out, 1, -20), 'mag_in': (mag_in, 1, -17.5), 'reload_cue': (reload_cue, 1, -23),
    'reload_perfect': (reload_perfect, 1, -14.5), 'uzi_turn': (uzi_turn, 1, -18), 'coin_toss': (coin_toss, 1, -19), 'coin_hit': (coin_hit, 2, -15), 'snake_mark': (snake_mark, 2, -22), 'snake_hiss': (snake_hiss, 2, -17),
    'snake_rush': (snake_rush, 1, -15), 'snake_bite': (snake_bite, 2, -16), 'snake_coil': (snake_coil, 1, -17), 'snake_squeeze': (snake_squeeze, 2, -14), 'viper_shot': (viper_shot, 2, -14.5), 'viper_stick': (viper_stick, 2, -19),
    'boiuna_rise': (boiuna_rise, 1, -12), 'boiuna_charge': (boiuna_charge, 1, -14), 'boiuna_fire': (boiuna_fire, 1, -9), 'boiuna_bite': (boiuna_bite, 1, -8.5), 'hit_bullet': (hit_bullet, 3, -17),
    'pistolas_charge': (pistolas_charge, 1, -16), 'pistolas_awaken': (pistolas_awaken, 1, -9.5),
}
