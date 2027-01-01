"""Kung Fu: punho fechado, agua viva e os dragoes de agua."""
import numpy as np

from base import flesh, slam, stones
from santoryu import roar
from som import *


def splash(v, semi=0, dur=.9): return fade(src(v.pick('agua', 'agua2'), 0, dur, semi + v.near(1.2)), dur * .5)
def drops(v, dur, count, semi=0): return v.scatter([src('gotas', s, .16, 3 + semi) for s in (.2, 1.1, 1.9)], dur, count, 1.2, 7)
def flow(v, dur, *semi): return norm(bp(long('jorro', dur, *(semi or (-3,)), start=v.r.uniform(0, 1)), 160, 7000))


def water_blow(v):
    """Um golpe com agua em volta da mao: curto, molhado, com estalo."""
    return v.room(mix((v.air(v.about(.2), 400, 4600, .4, 1.9), -2), (splash(v, 4, .35), 0), (hp(src('palma', 0, .1, -4), 700), -7, .03)), .22, -19)


def iron_palm(v):
    """A palma: o ar segura, a mao encosta, e o corpo inteiro vai embora."""
    return v.room(mix((punch(src('tapa3', 0, .4, -6)), 0), (flesh(v, -4), 1), (drive(src('bumbo', 0, .9, 2), 2.5), -3), (dec(src('gongo', 0, 2, -2), .5), -7), (v.air(.6, 200, 3600, .1, 1.4), -4, .02), (v.sub(135, 44, .5, .14, 3), -4)), .8, -14)


def palm_drag(v): return v.room(mix((env(norm(bp(long('mar_tambor', .6, 2), 200, 3600)), (0, 0), (.1, 1), (.6, 0)), 0), (stones(v, .6, 24), -5)), .2, -19)


def heel(v):
    """O calcanhar desce de cima."""
    return v.room(mix((v.air(.26, 300, 5600, .75, 2), 0), (punch(src('tapa', 0, .4, -7)), -1, .2), (flesh(v, -4), 0, .2), (drive(src('chute', 0, .27, 1), 3), -8, .2)), .35, -16)


def water_wave(v):
    """A onda sai da mao, cheia."""
    return v.room(mix((env(src('onda', 1.0, 1.1, 2), (0, .1), (.15, 1), (1, 0)), 0), (splash(v, -3), 0), (flow(v, .7, 2, -4), -7), (v.air(.5, 250, 3200, .15, 1.4), -5)), .4, -16)


def water_burst(v): return v.room(mix((splash(v, -5), 0), (splash(v, 2, .5), -3, .03), (hp(src('tapa2', 0, .2, -6), 500), -4), (drops(v, .7, 22), -8, .1), (v.sub(140, 55, .25, .07), -6)), .4, -16)
def water_bullet(v): return v.room(mix((v.snap(700, 5200, .05, .014), 0), (src('gotas', v.pick(.2, 1.1, 1.9), .2, 6 + v.near(3)), -1), (v.air(.12, 700, 5600, .3, 2), -3)), .15, -20)


def grab_throw(v):
    """Agarra, da a volta por cima e joga de cabeca."""
    cloth = v.scatter([v.snap(300, 2400, .05, .016)], .2, 9)
    return v.room(mix((flesh(v, 2), -1), (cloth, -3), (v.air(.95, 180, 2600, .72, 1.6), 0, .1)), .25, -19)


def head_slam(v):
    return v.room(mix((slam(v), 0), (flesh(v, -6), 0), (dec(src('gongo', 0, 1.6, -6), .35), -12), (stones(v, .9, 40, -1), -4, .03)), .5, -16)


def water_pin(v): return v.room(mix((head_slam(v), 0), (splash(v, -7), -1, .02), (flow(v, 1.8, -5, -8), -10, .2), (src('bolhas', 0, 1.8, -6), -10, .2)), .6, -15)


def drown(v):
    """A agua fecha em volta da cabeca: o mundo fica abafado e so sobram as bolhas."""
    under = lp(mix((src('bolhas', 0, 2, -8), 0), (long('mare', 2.4, -10), -2)), 900)
    return v.room(mix((splash(v, -4), 0), (env(under, (0, 0), (.2, 1), (2.4, 0)), 2, .15), (env(src('pouso', 0, 2.2, -6), (0, 0), (.2, 1), (2, 0)), -9)), .9, -14, 1600)


def pool(v):
    """O poco do dragao: a agua sobe do chao e algo ronca la embaixo."""
    growl = env(drive(long('fera', 2, -9, -6, -12), 2), (0, 0), (.4, 1), (2, 0))
    return v.room(mix((env(flow(v, 2, -9, -3), (0, 0), (.5, 1), (2, 0)), 0), (env(src('bolhas', 0, 2, -5), (0, 0), (.5, 1), (2, 0)), -4), (growl, -4, .1), (splash(v, -6), -1)), .8, -14, 2800)


def pool_bite(v):
    """A cabeca sai da agua e morde."""
    return v.room(mix((splash(v, -5), 0), (roar(v, 1.1, 3, (-3, 3, 1, -8), 1.3), 0, .02), (punch(src('tronco', 0, .3, -5)), -2, .14), (src('madeira', 0, .2, -12), -3, .14), (drops(v, .7, 20), -9, .2)), .7, -13)


def water_dragons(v):
    """Dois dragoes de agua nascem, rugem um pro outro e mergulham."""
    first, second = roar(v, 2.2, 1, (-6, 1, 3, 1, -7)), roar(v, 1.9, 6, (-5, 3, 4, 0, -9), 1.3)
    bubble = lambda x: mix((x, 0), (x * (.5 + .5 * np.sin(2 * np.pi * 19 * np.arange(len(x)) / SR)), -4))
    sea = mix((env(src('onda', 0, 3.2, -4), (0, .3), (1, 1), (3, 0)), 0), (splash(v, -7), 0), (flow(v, 2.6, -6, 2), -4))
    return v.room(mix((sea, 0), (bubble(first), 1, .25), (v.room(bubble(second), 1, -5, 3000), -5, .95)), 1.0, -13)


def dragon_lift(v):
    """O alvo sobe dentro da coluna de agua."""
    return v.room(mix((env(flow(v, 1.6, -8, 6), (0, .2), (.9, 1), (1.6, 0)), 0), (splash(v, -4), -1), (env(v.air(1.3, 200, 4600, .75, 1.3), (0, 1)), -4), (roar(v, 1.2, 4, (0, 3, 1, -6)), -6, .05)), .7, -14)


def water_leap(v): return v.room(mix((v.air(.5, 240, 3200, .2, 1.5), 0), (splash(v, 2, .5), -3), (drops(v, .5, 12, 3), -8, .1)), .35, -17)
def kata(v): return v.room(mix((v.air(.24, 500, 5200, .5, 2), -2), (hp(src('palma', 0, .2, -5), 400), 0, .13), (src('tronco', 0, .4, 0), -5, .13)), .35, -16)


def charge(v):
    d = 2.35
    rise = lambda x: env(fit(x, n_(d)), (0, 0), (.5, .3), (d - .1, 1), (d, 0))
    drum = sum(fit(np.pad(drive(src('tambor', 0, 1.2, -3), 2) * (.4 + .12 * i), (n_(at), 0)), n_(d)) for i, at in enumerate((.1, .7, 1.15, 1.52, 1.8, 2.0, 2.14, 2.25)))
    return v.room(mix((norm(drum), 0), (rise(flow(v, d, -9, 2)), -3), (rise(norm(long('vento2', d, -6, 4))), -8)), .7, -14)


def awaken(v):
    """A mare inteira, um gongo e o dragao."""
    return v.room(mix((dec(src('gongo', 0, 6, -3), 1.7), 0), (src('onda', .8, 3.4, -5), 0), (splash(v, -9), 0), (roar(v, 2.4, 0, fury=1.2), -1, .15), (drive(src('bumbo', 0, 2, -3), 2.5), -2), (v.sub(95, 32, 1.4, .38, 3), -2)), 1.8, -12)


SOUNDS = {
    'water_blow': (water_blow, 3, -20), 'iron_palm': (iron_palm, 1, -12.5), 'palm_drag': (palm_drag, 1, -20), 'heel': (heel, 1, -15), 'water_wave': (water_wave, 1, -16.5), 'water_burst': (water_burst, 2, -15.5),
    'water_bullet': (water_bullet, 3, -22), 'grab_throw': (grab_throw, 1, -18), 'head_slam': (head_slam, 1, -12.5), 'water_pin': (water_pin, 1, -12.5), 'drown': (drown, 1, -15), 'pool': (pool, 1, -15),
    'pool_bite': (pool_bite, 2, -14), 'water_dragons': (water_dragons, 1, -11), 'dragon_lift': (dragon_lift, 1, -13), 'water_leap': (water_leap, 1, -18.5), 'kata': (kata, 1, -20),
    'kungfu_awaken': (awaken, 1, -9.5), 'kungfu_charge': (charge, 1, -15.5),
}
