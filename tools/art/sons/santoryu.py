"""Santoryu: tres espadas, fera, demonio, tempestade e os dragoes."""
import numpy as np

from base import metal, steel, stones, swing_blade
from som import *


def roar(v, dur=2.4, deep=0, arc=(-5, 1.5, 3, 2, -2, -8), fury=1.0):
    """Um dragao ruge: o ronco do peito, o grito rasgado por cima e o ar que sai. Bichos de verdade, tocados bem mais graves.
    O tom sobe na abertura da boca, segura e despenca no fim, e o bicho inteiro anda junto."""
    def voice(name, base, start=0, take=None):
        # Gasta so o pedaco da gravacao que cabe no rugido, para a curva do tom terminar junto com ele.
        semis = [base + deep + a for a in arc]
        need = dur * float(np.mean([2 ** (s / 12) for s in semis]))
        x = src(name, start, take)
        while len(x) < n_(need): x = np.concatenate([x[:-300], x[len(x) // 5:]])
        return fit(bend(x[:n_(need)], *semis), n_(dur))
    shape = lambda x, lag=0: env(x, (0, 0), (.05 + lag, .8), (dur * .3, 1), (dur * .62, .8), (dur * .85, .35), (dur, 0))
    rasp = .55 + .45 * np.sin(2 * np.pi * np.cumsum(np.interp(t_(dur), [0, dur * .35, dur], [27, 41, 17])) / SR)
    chest = drive(voice('fera', -5, .12), 2)
    scream = norm(voice('grito', -14, .15))
    horn = drive(voice('mugido', -8, .25, 1.5), 1.5)
    tear = norm(hp(voice('urro', -9), 260))
    breath = norm(bp(fit(np.tile(src('onda', .5, 2.6, -4), 3), n_(dur)), 500, 6500))
    body = mix((shape(chest), 0), (shape(scream * (.55 + .45 * rasp), .03), 0), (shape(horn), -4), (shape(tear * rasp, .06), -7 + 3 * fury), (shape(breath, .1), -17))
    # A boca abre e fecha: duas ressonancias que sobem e descem.
    k = np.interp(np.arange(len(body)) / SR, [0, dur * .28, dur * .6, dur], [0, 1, .8, 0])
    shut, wide = bell(bell(body, 380, 7, 1.3), 900, -3, 1), bell(bell(body, 820, 8, 1.3), 2300, 8, 1.1)
    return norm(norm(shut) * (1 - k) + norm(wide) * k)


def dragon_wake(v):
    """Dois segundos de preparo: o bicho acorda no fundo, puxa o ar e sobe ate a hora de sair."""
    growl = env(drive(bend(np.tile(src('fera', .1, 1.5), 2), -10, -8, -4)[:n_(2.0)], 2.2), (0, 0), (.5, .5), (1.75, 1), (2.0, .15))
    inhale = env(norm(bend(src('onda', 0, 3.4), 0, 7, 12)[:n_(1.1)]), (0, 0), (1.0, 1), (1.08, 0))
    wind = env(src('vento', 0, 2, -3), (0, 0), (1.8, 1), (2, 0))
    return v.room(mix((growl, 0), (bp(inhale, 300, 7000), -7, .9), (wind, -9), (env(dec(src('gongo_raspa', 0, 2, -5), 2), (0, 0), (1.5, 1), (2, 0)), -12), (v.scatter([src('trovao', .0, .12, 3)], 1.9, 5, .7, 4, 0), -14)), .9, -13)


def dragon_roar(v):
    """Tres Mares, tres dragoes: um na frente, inteiro, e dois que respondem de longe."""
    first, second, third = roar(v, 2.3, 0), roar(v, 2.2, -5, (-4, 0, 2, 1, -3, -8)), roar(v, 1.7, 5, (-6, 2, 4, 2, -9), 1.4)
    far = lambda x: v.room(lp(x, 2600), 1.2, -5, 2600)
    water = mix((src('agua', 0, .9, -6), 0), (env(src('mare', .2, 1.9, -3), (0, 1), (1.6, 0)), -3), (v.sub(95, 38, .7, .18, 3), 1))
    return v.room(mix((first, 1), (far(second), -7, .62), (far(third), -8, 1.05), (water, -10)), 1.1, -19, 3800, .03)


def dragon_pass(v):
    """O corpo dele passando: vento, agua e um ronco."""
    return v.room(mix((v.air(1.1, 180, 2400, .4, 1.4), 0), (env(src('mare', 0, 1.3, 1), (0, 0), (.4, 1), (1.2, 0)), -4), (env(drive(src('fera', .2, 1.1, -7), 2), (0, 0), (.3, 1), (1.1, 0)), -5)), .8, -15)


def dragon_bite(v):
    """A cabeca acerta: dentes que fecham e um rugido curto na cara do alvo."""
    jaws = mix((punch(src('tronco', 0, .3, -7)), 0), (src('madeira', 0, .2, -14), 0), (src('bigorna', 0, .3, -10), -12), (hp(src('tapa3', 0, .3, -9), 300), -1))
    return v.room(mix((jaws, 0), (jaws, -4, .055), (roar(v, 1.0, 2, (-2, 3, 1, -7), 1.4), -2, .03), (src('agua2', 0, .9, -5), -5, .02), (v.sub(135, 42, .5, .15, 3), -1)), .8, -14)


def dragon_crash(v):
    return v.room(mix((fade(src('estouro', 0, 1.1, -6), .5), 0), (src('onda', 1, 2.2, -4) * 1, -7), (roar(v, 1.6, -3, (1, 2, -1, -9), .8), -3, .05), (stones(v, 1.4, 50, -2), -6, .05), (v.sub(105, 32, 1.1, .32, 3), -1), (src('agua', 0, .9, -8), -5)), 1.5, -12)


def snarl(v, dur, semi):
    return env(drive(bend(src('urro', v.pick(0, 1.05), dur), semi, semi + 3, semi - 3), 2), (0, 0), (.04, 1), (dur * 1.6, 0))


def fang(v):
    """As tres presas recuam: as laminas raspam e a fera rosna baixo."""
    return v.room(mix((steel(v, -2), -3), (steel(v, 1), -6, .09), (steel(v, 4), -8, .17), (env(drive(src('fera', 0, .9, -2), 2), (0, 0), (.5, 1), (.75, 0)), -3)), .3, -19)


def fang_go(v):
    """O bote: tres cortes quase juntos."""
    cuts = [(swing_blade(v), -1 - i, .028 * i) for i in range(3)]
    return v.room(mix(*cuts, (steel(v, -4), -4), (snarl(v, .55, -8), -3), (v.air(.36, 260, 5200, .2, 1.6), -1), (metal(v, -4, .8, .22), -11, .05)), .5, -16)


def blade_wave(v):
    """A onda de corte indo embora."""
    return v.room(mix((v.air(.8, 420, 5200, .12, 1.5), 0), (env(bp(src('vento2', 0, 1.0, 5), 700, 9000), (0, .2), (.15, 1), (.9, 0)), -5), (env(steel(v, -6, .5), (0, 1), (.5, 0)), -8), (env(src('arco_ferro', .6, .9, 3), (0, 0), (.1, 1), (.8, 0)), -16)), .6, -15)


def moon_cut(v):
    """Fenda da Lua Sombria: um corte fundo e uma nota escura que fica."""
    return v.room(mix((env(steel(v, -9, .6), (0, 1), (.5, 0)), 0), (v.air(.3, 200, 4200, .3, 1.7), -1), (dec(src('sino', 0, 2.2, -17), .7), -5, .03), (v.sub(120, 46, .6, .18, 2.6), -2, .03), (hp(src('vidro', 0, .5, -10), 300), -12, .04)), 1.1, -13, 3000)


def moon_echo(v):
    """O eco rasga o chao."""
    return v.room(mix((fade(src('rangido2', .9, .55, -17), .6), -1), (dec(src('trovao2', 0, 1.1, -3), .4), -1), (stones(v, .9, 40, -3), -4, .03), (v.sub(95, 36, .8, .24, 3), -2), (hp(src('tapa2', 0, .3, -12), 200), -2)), .7, -15, 3200)


def demon_wind(v):
    """O giro do demonio: o vento acelera por um segundo e meio, com um rugido por baixo."""
    d = 1.62
    t = t_(d)
    turn = .5 + .5 * np.sin(2 * np.pi * np.cumsum(np.interp(t, [0, d], [2.2, 9])) / SR - 1.2)
    gale = norm(bp(bend(np.tile(src('vento2', .5, 2), 2), -7, 0, 8)[:n_(d)], 200, 9000)) * (.25 + .75 * turn)
    beast = drive(bend(np.tile(src('urro', 0, 2), 2), -18, -15, -10)[:n_(d)], 2)
    up = lambda x, a=.1: env(x, (0, a * .4), (.2, a), (d - .06, 1), (d, 0))
    return v.room(mix((up(gale, .25), 0), (up(beast), -5), (up(hp(src('prato_sobe', 0, d), 1500)), -12), (up(env(src('rufo', 0, d, -2), (0, 1)), .2), -8)), .5, -17)


def demon_cut(v):
    """A hora do corte: tres laminas, o vento estoura e o demonio grita."""
    return v.room(mix((steel(v, -5), 0), (steel(v, -1), -3, .03), (swing_blade(v), -2, .05), (fade(src('estouro', 0, 1, -5), .5), -2), (roar(v, 1.3, 1, (-2, 3, 0, -8), 1.5), -4, .02), (v.air(.9, 200, 6000, .1, 1.4), -2)), 1.1, -13)


def demon_thunder(v): return v.room(mix((v.snap(1500, 14000, .09, .02), 0), (fade(src('estalo_raio', 0, 1.4, 2), .8), 0), (hp(src('tapa', 0, .2, 0), 900), -4)), .8, -14)


def crane(v):
    """Salto da Garca: duas batidas de asa e o ar que se abre."""
    flap = lambda s: mix((env(bp(src('sopro2', 0, .32, -7 + s), 90, 2600), (0, 0), (.05, 1)), 0), (v.air(.2, 260, 1700, .35, 1.7), -2))
    return v.room(mix((flap(0), 0), (flap(2), -3, .17), (v.air(.6, 420, 4600, .3, 1.5), -4), (env(src('grito', .4, .5, 3), (0, 0), (.1, 1), (.38, 0)), -24, .1)), .5, -17)


def storm_run(v): return v.room(mix((fade(src('trovao2', 0, 1.6, 0), .9), 0), (v.air(.8, 250, 4800, .2, 1.5), -1), (env(drive(src('fera', .1, 1, 0), 2), (0, 0), (.2, 1), (.9, 0)), -7), (steel(v, 0), -10)), .7, -15)
def storm_step(v): return v.room(mix((drive(src('abafado', 0, .3, -3 + v.near(1)), 2), 0), (fade(src('estalo_raio', .0, .35, 5 + v.near(2)), .25), -3), (v.air(.2, 500, 5200, .4), -6)), .25, -19)
def storm_cut(v): return v.room(mix((swing_blade(v), 0), (steel(v, 2, .3), -5), (fade(src('estalo_raio', 0, .4, 7), .3), -5), (v.snap(2500, 13000, .05, .012), -9)), .3, -17)


def eye_open(v):
    """O mundo some e so fica o coracao."""
    beat = lambda: mix((lp(src('abafado', 0, .3, -9), 400), 0), (lp(src('abafado2', 0, .3, -7), 400), -4, .24))
    return v.room(mix((env(lp(bend(src('pouso', 0, 2.4), 5, -12), 5000), (0, 1), (1.3, 0)), -3), (env(src('assombro', 0, 2.4, -5), (0, 0), (.9, 1), (2.3, 0)), -7), (beat(), 3, .55), (beat(), 2, 1.4), (env(src('vidro_canta', 0, 2, 7), (0, 0), (.3, 1), (1.5, 0)), -18)), 1.2, -13, 2600)


def eye_close(v): return v.room(mix((env(whoosh_rev(src('pouso', 0, .8, 4), .7), (0, .3)), -2), (v.air(.5, 300, 5200, .7, 1.6), 0), (steel(v, 5, .3), -10, .4)), .6, -16)


def three_swords(v): return v.room(mix((steel(v, 2), 0), (steel(v, 5), -2, .13), (steel(v, 8), -4, .24), (metal(v, 7, .9, .3), -11, .28)), .4, -18)


def awaken(v):
    """O demonio de tres espadas chega."""
    return v.room(mix((roar(v, 2.6, -2, fury=1.3), 0), (fade(src('trovao', 0, 3, -2), 1.6), -2), (dec(src('gongo', 0, 4, -8), 1.3), -9), (v.sub(92, 30, 1.6, .45, 3), 0), (three_swords(v), -8, .1)), 2.0, -12)


def awaken_charge(v):
    d = 2.9
    rise = lambda x: env(fit(x, n_(d)), (0, 0), (.6, .3), (d - .1, 1), (d, 0))
    return v.room(mix((rise(bp(bend(np.tile(src('fogo'), 2), -2, 8), 60, 5000)), -2), (rise(drive(bend(np.tile(src('fera', .1, 1.5), 3), -9, -2), 2)), -2), (rise(np.tile(src('vento'), 2)), -6), (rise(src('rufo', 0, 3, -4)), -6)), .6, -17)


SOUNDS = {
    'dragon_wake': (dragon_wake, 1, -16), 'dragon_roar': (dragon_roar, 1, -10), 'dragon_pass': (dragon_pass, 2, -17), 'dragon_bite': (dragon_bite, 2, -12.5), 'dragon_crash': (dragon_crash, 1, -11.5),
    'fang': (fang, 1, -20), 'fang_go': (fang_go, 2, -15), 'blade_wave': (blade_wave, 2, -18), 'moon_cut': (moon_cut, 2, -14.5), 'moon_echo': (moon_echo, 1, -14),
    'demon_wind': (demon_wind, 1, -15.5), 'demon_cut': (demon_cut, 1, -12), 'demon_thunder': (demon_thunder, 2, -18), 'crane': (crane, 1, -18),
    'storm_run': (storm_run, 1, -15), 'storm_step': (storm_step, 3, -21), 'storm_cut': (storm_cut, 2, -17), 'eye_open': (eye_open, 1, -16), 'eye_close': (eye_close, 1, -19),
    'three_swords': (three_swords, 1, -20), 'santoryu_awaken': (awaken, 1, -9.5), 'santoryu_charge': (awaken_charge, 1, -16),
}
