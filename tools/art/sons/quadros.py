"""O som dos fotogramas de impacto. Cada serie de desenhos do ImpactFrames.java tem o seu, com os mesmos tempos:
o golpe bate quando a cena para, o som corta nos desenhos pretos, volta nos claros, e o peso solta quando o alvo voa."""
import numpy as np

from som import *

# Os tempos sao os mesmos do ImpactFrames.java, em milissegundos. Mudou la, muda aqui.
SERIES = {
    'light_a': [('NEGATIVE', 35), ('BLACK', 20), ('CROWN', 45)],
    'light_b': [('BODIES', 35), ('BLACK', 20), ('RAYS', 45)],
    'medium_a': [('BODIES', 40), ('BLACK', 25), ('BURST', 50), ('NEGATIVE', 55), ('FLARE', 35)],
    'medium_b': [('RAYS', 50), ('BLACK', 25), ('STREAKS', 45), ('CROWN', 50), ('FLARE', 35)],
    'medium_c': [('TONES', 40), ('BLACK', 25), ('RAYS', 50), ('BURST', 50), ('FLARE', 35)],
    'heavy_a': [('SCENE', 45), ('WHITE', 35), ('BODIES', 45), ('BLACK', 45), ('RAYS', 60), ('BLACK', 45), ('BURST', 65), ('SKETCH', 35), ('NEGATIVE', 65), ('FLARE', 45)],
    'heavy_b': [('SCENE', 45), ('BODIES', 60), ('BLACK', 50), ('CROWN', 60), ('BLACK', 50), ('STREAKS', 55), ('WHITE', 40), ('NEGATIVE', 70), ('FLARE', 45)],
    'cut': [('SCENE', 40), ('STAR', 50), ('BODIES', 45), ('BLACK', 45), ('BURST', 65), ('WHITE', 35), ('CROWN', 60), ('BLACK', 35), ('NEGATIVE', 65), ('FLARE', 45)],
    'silence': [('SCENE', 35), ('WHITE', 30), ('CUT', 60), ('BLACK', 40), ('BODIES', 50), ('BLACK', 40), ('GLASS', 65), ('WHITE', 30), ('NEGATIVE', 65), ('FLARE', 40)],
}


def times(name):
    at, out = 0, []
    for plate, ms in SERIES[name]:
        out.append((plate, at / 1000, ms / 1000))
        at += ms
    return out, at / 1000


def chop(x, plates, dark=-26, start=0):
    """A mesma tesoura da imagem: no preto o som some."""
    g = np.ones(len(x))
    for plate, at, dur in plates:
        if plate == 'BLACK' and at >= start: g[n_(at):n_(at + dur)] = db(dark)
    k = n_(.0025)
    return x * np.convolve(np.pad(g, k, 'edge'), np.ones(k) / k, 'same')[k:-k]


def wide(v, x, size, wet, dark=5000):
    """Dos dois lados: o grave fica no meio, a cauda abre."""
    a, b = (v.room(x, size, wet, dark) for _ in range(2))
    n = max(len(a), len(b))
    return np.stack([fit(a, n), fit(b, n)])


def crack(v, weight):
    """O contato: seco, curto, perto do ouvido."""
    return mix((punch(src(v.pick('tapa', 'tapa2', 'tapa3'), 0, .22, -3 - 3 * weight + v.near(.6))), 0), (v.snap(900, 13000, .05, .006), -5),
               (punch(bend(src('abafado', 0, .5), -5 - 2 * weight)), 0), (drive(src('chute'), 3), -2), (bell(src('impacto2', 0, .4, -4), 1800, 4), -6))


def clear(x):
    """Menos lama embaixo dos 300 Hz e mais corte onde o ouvido acha o golpe."""
    return bell(bell(bell(x, 260, -3, .9), 2600, 5, .7), 6500, 4, .8)


def light(v, name):
    p, end = times(name)
    body = mix((crack(v, 0), 0), (v.sub(170, 58, .32, .09), -1), (fade(src('rojao', 0, .3, v.near(1)), .12), -5))
    snap = mix((v.snap(1800, 12000, .04, .006), 0), (v.snap(400, 2600, .05, .012), -2))
    return wide(v, clear(mix((chop(body, p), 0), (snap, -7, p[2][1]))), .4, -19)


def medium(v, name):
    p, end = times(name)
    hit = mix((crack(v, .5), 1), (v.sub(150, 44, .6, .15, 2.8), 1), (drive(fade(src('bumbo', 0, .7, -2), .4), 2.5), -3), (fade(src('estouro', 0, .9, -3 + v.near(1)), .4), -4))
    ink = [(mix((v.snap(700, 9000, .07, .013), 0), (src('tapa2', .02, .1, -6), -2)), -8 + 3 * (q in ('BURST', 'NEGATIVE')), at) for q, at, d in p[1:-1] if q != 'BLACK']
    loose = mix((v.air(.45, 250, 3800, .22, 1.7), -7), (v.sub(98, 36, .7, .2), -4), (fade(src('impacto', 0, .8, -5), .3), -5))
    return wide(v, clear(mix((chop(hit, p), 0), *ink, (loose, -7, end - .02))), .8, -17)


def heavy(v, name):
    p, end = times(name)
    white = p[1][1]
    first = crack(v, 1)
    hit = mix((v.sub(140, 33, 1.5, .42, 3.4, .11), 3), (drive(src('bumbo3', 0, 2, -5), 3), 1), (fade(src('estouro', 0, 1.15, -7), .5), 0), (fade(src('trovao2', 0, 1.6, -4), .8), -5),
              (fade(src('impacto', 0, 1, -7), .4), -2))
    ink = [(mix((v.snap(500, 10000, .09, .016), 0), (src('tapa', 0, .12, -8), -1), (v.sub(210, 70, .1, .03), -4)), -4 + 5 * (q in ('BURST', 'NEGATIVE')), at)
           for q, at, d in p[2:-1] if q != 'BLACK']
    loose = mix((v.sub(92, 27, 1.3, .32, 3.2, .16), -1), (dec(src('cine', .30, 1.8, -1), .5), -2), (v.air(.6, 200, 4600, .16, 1.5), -4),
                (v.scatter([src('porta', .15, .09), src('impacto2', 0, .07), src('madeira', 0, .05, -12)], 1.0, 26, 1.5, 7), -13, .06), (fade(src('rojao2', 0, .9, -8), .5), -6))
    return wide(v, clear(mix((first, 5), (chop(hit, [(q, at - white, d) for q, at, d in p[1:]]), 0, white), *ink, (loose, -4, end - .03))), 1.5, -15, 4600)


def cut(v, name):
    """Um brilho na lamina, um instante sem nada, e o mundo abre ao meio."""
    p, end = times(name)
    glint = mix((env(src('bigorna', 0, 1, 7), (0, 1), (.13, .8), (.2, .06), (1, 0)), 0), (env(src('arco_ferro', 1, .5, 12), (0, 0), (.1, 1), (.14, 0)), -4), (v.ring([(7300, .09, 1), (9100, .06, .6)], .2, .004), -12))
    burst = p[4][1]
    slash = mix((crack(v, 1), 0), (env(src('serra', .05, .5, -5), (0, 1), (.05, .7), (.35, 0)), -5), (v.air(.34, 500, 9500, .12, 1.6, 2), 0), (src('vidro3', 0, .6, -9), -7),
                (v.sub(170, 30, 1.6, .45, 3.2, .1), 3), (drive(src('bumbo3', 0, 2, -7), 3), 0), (fade(src('trovao', 0, 1.6, -5), .9), -3))
    loose = mix((v.sub(84, 24, 1.8, .45, 3.4, .2), 0), (dec(src('cine', .28, 2.4, -3), .7), -1), (dec(src('trovao2', .0, 2.2, -7), .7), -4), (env(src('rangido2', 0, 2.2, -19), (0, 1), (1.2, .6), (2.2, 0)), -7),
                (v.scatter([src('porta', .15, .1), src('impacto2', 0, .09, -6), src('tronco', 0, .07, -9)], 1.9, 40, 1.3, 8), -13, .1))
    return wide(v, clear(mix((glint, -3), (chop(slash, [(q, at - burst, d) for q, at, d in p if at >= burst]), 2, burst), (loose, -4, end - .03))), 2.0, -14, 4400)


def silence(v, name):
    """O silencio acaba: uma linha fina, nada, e tudo quebra de uma vez."""
    p, end = times(name)
    line = mix((v.air(.09, 3000, 12000, .3, 2, 3), -4), (src('bigorna2', 0, .5, 12), -10), (src('arco_curto', 0, .5, 7), -8))
    glass = next(at for q, at, d in p if q == 'GLASS')
    shatter = mix((crack(v, .8), 0), (src('vidro', 0, .7, -2), 1), (src('vidro2', 0, 2.2, -5), -1), (v.sub(165, 34, 1.3, .36, 3), 3), (drive(src('bumbo', 0, 1.6, -4), 2.6), 0))
    loose = mix((dec(src('sino', 0, 3, -12), .9), -3), (v.sub(88, 27, 1.5, .38, 3, .18), -1), (dec(src('cine', .3, 2), .5), -4), (fade(src('coral', 0, 1.5, -5), .9, .1), -12),
                (v.scatter([src('vidro', 0, .05), src('vidro3', .05, .05), src('vidro2', .3, .06)], 1.4, 34, 1.4, 9), -14, .05))
    return wide(v, clear(mix((crack(v, 0), -5), (line, 2, p[2][1]), (chop(shatter, [(q, at - glass, d) for q, at, d in p if at >= glass]), 0, glass), (loose, -4, end - .03))), 1.9, -14)


SOUNDS = {
    'frame_light_a': (lambda v: light(v, 'light_a'), 2, -14), 'frame_light_b': (lambda v: light(v, 'light_b'), 2, -14),
    'frame_medium_a': (lambda v: medium(v, 'medium_a'), 2, -10.5), 'frame_medium_b': (lambda v: medium(v, 'medium_b'), 2, -10.5), 'frame_medium_c': (lambda v: medium(v, 'medium_c'), 2, -10.5),
    'frame_heavy_a': (lambda v: heavy(v, 'heavy_a'), 1, -7.5), 'frame_heavy_b': (lambda v: heavy(v, 'heavy_b'), 1, -7.5),
    'frame_cut': (lambda v: cut(v, 'cut'), 1, -7), 'frame_silence': (lambda v: silence(v, 'silence'), 1, -7.5),
}
