"""Esgrima: lamina fina, gelo, cordas friccionadas e almas."""
import numpy as np

from base import flesh, slam, steel, stones, swing_light
from materia import glass
from som import *


def note(name, semi, dur, tau): return dec(src(name, 0, dur, semi), tau)


def ghost(v, dur, *semi):
    """Uma voz que nao tem corpo."""
    breath = norm(bp(long('coral', dur, *(semi or (0,))), 200, 3600))
    t = np.arange(len(breath)) / SR
    return breath * (.8 + .2 * np.sin(2 * np.pi * 5.5 * t))


def cane_click(v):
    """O clique da bainha: seco, pequeno, e todo mundo escuta."""
    return v.room(mix((dec(src('madeira2', 0, .12, 4), .03), 0), (dec(src('bigorna3', 0, .3, 14), .05), -7), (v.snap(3500, 14000, .012, .003), -4), (glass(v, .7, 19, .12), -17)), .6, -14)


def cane_draw(v): return v.room(mix((env(steel(v, 6, .4), (0, 0), (.1, 1), (.36, 0)), 0), (v.air(.25, 1600, 9000, .6, 2), -6, .05)), .4, -15)
def circle(v): return v.room(mix((env(src('vidro_canta', 0, 1.0, 12), (0, 0), (.2, 1), (.9, 0)), 0), (env(src('arco', 0, .9, 7), (0, 0), (.3, 1), (.85, 0)), -9)), .9, -11, 7000)


def pierce(v):
    """A estocada: o ar fecha atras dela."""
    return v.room(mix((v.air(.22, 1400, 9800, .3, 2), 0), (steel(v, 4, .35), -3), (env(ghost(v, .8, 5, -2), (0, 0), (.06, 1), (.75, 0)), -9), (v.snap(2500, 14000, .04, .008), -5), (v.sub(170, 64, .25, .06), -8), (v.air(.5, 500, 5200, .1), -4, .04)), .7, -13)


def ghost_wave(v): return v.room(mix((swing_light(v), -2), (v.air(.5, 900, 7400, .2, 1.5), 0), (env(ghost(v, .6, 9, 3), (0, 0), (.1, 1), (.6, 0)), -10), (glass(v, .5, 14, .08), -18)), .6, -14)
def ghost_dash(v): return v.room(mix((v.air(.28, 900, 8400, .25, 1.8), 0), (env(ghost(v, .45, 12, 0), (0, 0), (.05, 1), (.4, 0)), -8)), .5, -13)
def ghost_leap(v): return v.room(mix((v.air(.5, 400, 5200, .25, 1.5), 0), (env(ghost(v, .8, -5, 4), (0, 0), (.1, 1), (.7, 0)), -6)), .7, -12)


def soul_rise(v):
    """A alma grande levanta atras dele."""
    return v.room(mix((env(ghost(v, 1.8, -17, -12), (0, 0), (1.0, 1), (1.8, 0)), 0), (env(ghost(v, 1.8, -10, -5), (0, 0), (1.1, 1), (1.8, 0)), -3), (env(lp(long('assombro', 1.8, -5), 1200), (0, 0), (.6, 1), (1.8, 0)), -4), (env(v.air(1.6, 200, 2600, .7, 1.4), (0, 1)), -6), (lp(src('abafado', 0, .4, -9), 400), 2, .2), (lp(src('abafado', 0, .4, -9), 400), 1, .9)), 1.4, -10, 3000)


def soul_swing(v): return v.room(mix((v.air(.6, 180, 3000, .55, 1.7), 0), (env(ghost(v, .6, -12, -7), (0, 0), (.3, 1), (.6, 0)), -5)), .8, -12)


def soul_cut(v):
    """A espada da alma passa: nada de metal, so o corte e o frio."""
    return v.room(mix((v.air(.45, 300, 7600, .1, 1.4), 0), (env(hp(src('serra', .66, .35, -8), 700), (0, 1), (.33, 0)), -5), (src('vidro3', 0, .6, -3), -8, .02), (v.sub(130, 44, .5, .13, 3), -4), (env(ghost(v, 1.0, 0, -12), (0, .5), (.05, 1), (1, 0)), -6)), 1.1, -12)


def soul_slam(v): return v.room(mix((slam(v), 0), (src('vidro', 0, .75, -8), -3, .01), (stones(v, 1.1, 44, -2), -6, .05), (dec(src('sino', 0, 3, -12), .9), -5), (v.sub(105, 32, 1, .28, 3), -2), (env(ghost(v, 1.6, -5, -17), (0, 1), (1.6, 0)), -5)), 1.5, -11)


def violin_note(v):
    """Uma nota so, pra musica sair do jogo: o tom vem da skill."""
    bow = env(src('arco', .05, 1.0, 0), (0, 0), (.05, 1), (.3, .7), (.95, 0))
    return v.room(mix((bow, 0), (env(src('arco_g', .05, 1.0, 12), (0, 0), (.07, 1), (.8, 0)), -7), (note('harpa', 0, .8, .25), -6)), 1.1, -11, 6500)


VIOLIN = (('violino_g', 67), ('violino_la', 69), ('violino_do', 72), ('violino_mi', 76))
PLUCK = (('pizz_la', 57), ('pizz_mi', 64), ('pizz_do', 72))


def out_of_tune(x, midi):
    """Quantos semitons a media da nota esta fora."""
    s = np.abs(np.fft.rfft(x * np.hanning(len(x)), 1 << 17)) ** 2
    f = np.fft.rfftfreq(1 << 17, 1 / SR)
    right = 440 * 2 ** ((midi - 69) / 12)
    off, weight = 0, 0
    for h in (1, 2, 3, 4):
        m = (f > right * h * .955) & (f < right * h * 1.047)
        e = s[m].sum()
        off += e * 12 * np.log2((f[m] * s[m]).sum() / e / right / h)
        weight += e
    return off / weight


def bowed(v, tune):
    """Um violino de verdade: cada nota vem da gravacao mais perto, e as ligadas entram sem ataque, dentro do mesmo arco.

    tune: (quando, quanto dura, nota midi, arco novo, forca)
    """
    end = max(at + dur for at, dur, *_ in tune)
    out = np.zeros(n_(end + .6))
    before = None
    for i, (at, dur, midi, fresh, force) in enumerate(tune):
        name, base = min(VIOLIN, key=lambda s: abs(s[1] - midi))
        after = tune[i + 1] if i + 1 < len(tune) else None
        slurred = after is not None and not after[3]
        over = .05 if slurred else .07 if after else .30
        n = n_(dur + over)
        t = np.arange(n) / SR
        pitch = np.full(n, midi - base + v.near(.04))
        if not fresh and before is not None:
            # O dedo escorrega ate a nota.
            pitch += np.clip(before - midi, -1.2, 1.2) * .8 * np.exp(-t / .022)
        if slurred and abs(after[2] - midi) > 4: pitch += np.sign(after[2] - midi) * 1.6 * np.clip((t - dur + .07) / .09, 0, 1) ** 2
        x = src(name)
        first = n_(0 if fresh else .42 + v.near(.08))
        play = lambda: np.interp(first + np.cumsum(2 ** (pitch / 12)), np.arange(len(x)), x)
        # O vibrato puxa cada pedaco um pouco pra cima ou pra baixo: mede e devolve pro tom.
        pitch -= .5 * out_of_tune(play()[n // 6:], midi)
        note_ = play()
        # As gravacoes tem forcas diferentes: nivela pelo miolo da nota.
        note_ /= np.sqrt(np.mean(note_[n // 4:max(n // 4 + 1, 3 * n // 4)] ** 2)) + 1e-9
        into, away = (.012 if fresh else .045), over
        shape = np.minimum(1, t / into) * np.clip((dur + away - t) / away, 0, 1) ** (1 if after else 1.6)
        swell = np.interp(t / (dur + over), [0, .45, 1], [.80, 1, .78 if after else .45])
        k = n_(at)
        out[k:k + n] += note_ * shape * swell * db(force)
        before = midi
    return norm(out)


def plucked(v, notes):
    """O acompanhamento, no dedo."""
    layers = []
    for at, midi, force in notes:
        name, base = min(PLUCK, key=lambda s: abs(s[1] - midi))
        layers.append((src(name, 0, None, midi - base + v.near(.03)), force + v.near(.6), max(0, at + v.near(.006))))
    return mix(*layers)


def violin_song(v):
    """A cantiga: uma valsa em la menor para violino solo, com outro violino no pizzicato. Composta para o mod.

    Um tempo vale meio segundo. Os tempos 2, 3 e 4 caem nas tres ondas do feitico, e a ultima nota acaba quando eles acordam.
    """
    b = .5
    solo = [(0, 1, 69, True, -1), (1, 1.5, 76, False, 1), (2.5, .5, 74, False, -1),
            (3, 1, 72, True, 0), (4, .5, 71, False, -1), (4.5, .5, 72, False, -1), (5, 1, 69, False, -1),
            (6, 1.5, 77, True, 2), (7.5, .5, 76, False, 0), (8, .5, 74, False, 0), (8.5, .5, 72, False, -1),
            (9, 1, 71, True, 1), (10, .5, 74, False, 0), (10.5, .5, 68, False, 0), (11, 3.2, 69, True, 0)]
    second = [(5, 1, 65, True, 0), (6, 3, 65, True, 0), (9, 2, 64, True, 0), (11, 3.2, 64, True, 0)]
    chords = ((0, 57, (64, 72)), (3, 57, (65, 72)), (6, 62, (65, 69)), (9, 56, (64, 71)))
    dance = [n for at, low, high in chords for n in [(at * b, low, 0)] + [((at + k) * b + .012 * j, h, -5) for k in (1, 2) for j, h in enumerate(high)]]
    dance += [(11 * b + .07 * j, h, -2 - j) for j, h in enumerate((57, 64, 69, 72, 76))]
    beat = lambda part: [(at * b + (v.near(.008) if at else 0), dur * b, m, fresh, f) for at, dur, m, fresh, f in part]
    return v.room(lp(hp(mix((bowed(v, beat(solo)), 0), (bowed(v, beat(second)), -13), (norm(plucked(v, dance)), -8)), 150), 8500, 1), 1.9, -11, 6800)


def soul_note(v): return v.room(mix((note('harpa', 12, .8, .18), 0), (glass(v, .6, 0, .12), -8)), .9, -11, 7000)


def hush_ready(v):
    """A lamina sai devagar e o mundo vai ficando quieto."""
    d = 1.15
    return v.room(mix((env(norm(hp(long('serra', d, -12, -6), 900)), (0, 0), (.8, 1), (d, 0)), -4), (env(long('vidro_canta', d, 0, 7), (0, 0), (1, 1), (d, .2)), -4), (env(v.air(d, 2500, 300, .8, 1.3), (0, 1)), -3)), .7, -14)


def hush_open(v):
    """Tudo abafa. Uma nota de sino debaixo da agua, e o relogio do coracao."""
    return v.room(mix((lp(dec(src('sino_igreja', 0, 4, -7), 1.5), 1400), 0), (env(lp(src('pouso', 0, 2.6, -3), 2600), (0, 1), (2.2, 0)), 0), (env(whoosh_rev(src('prato', 0, .8, 3), .7), (0, .5)), -12), (lp(src('abafado', 0, .4, -8), 320), 4, 1.0), (lp(src('abafado2', 0, .4, -8), 320), 2, 1.22), (env(long('vidro_canta', 3, -5), (0, 0), (.6, 1), (3, 0)), -12)), 1.8, -10, 2400)


def hush_cuts(v):
    """A bainha fecha: os cortes que estavam guardados acontecem todos."""
    cuts = [(env(steel(v, v.near(4), .3), (0, 1), (.28, 0)), -2 - .5 * i, .034 * i + v.r.uniform(0, .012)) for i in range(7)]
    return v.room(mix((cane_click(v), 0), *[(c, g, d + .09) for c, g, d in cuts], (src('vidro', 0, .75, -2), -4, .09), (v.air(.8, 400, 9000, .08, 1.3), -3, .09), (v.sub(140, 44, .6, .15, 3), -4, .09)), 1.3, -11)


def sheath_throw(v): return v.room(mix((v.air(.4, 600, 5000, .25, 1.7), 0), (norm(sum(np.pad(v.air(.09, 700, 3600, .5, 2), (n_(.1 * i), n_(.1 * (4 - i)))) for i in range(4))), -3)), .3, -18)
def sheath_stick(v): return v.room(mix((src('madeira2', 0, .2, -4), 0), (src('tronco2', 0, .3, 0), -3), (env(src('koto_bate', 0, .6, 2), (0, 1), (.5, 0)), -7)), .3, -16)
def sheath_catch(v): return v.room(mix((src('palma', 0, .15, -3), 0), (src('madeira2', 0, .1, 2), -3), (v.air(.2, 900, 6000, .7, 2), -9)), .25, -18)


def frost(v):
    """O gelo corre pelo chao."""
    return v.room(mix((v.scatter([src('vidro', .05, .07, 7), src('vidro2', .2, .07, 7), v.snap(3000, 14000, .015, .004)], 1.0, 70, .9, 6, .3), 0), (v.air(1.1, 1200, 9800, .2, 1.3), -3), (env(norm(hp(long('rangido', .9, 12, 17), 900)), (0, .5), (.9, 0)), -9)), .8, -13)


def esgrima_charge(v):
    d = 2.9
    up = lambda x: env(fit(x, n_(d)), (0, 0), (.6, .3), (d - .1, 1), (d, 0))
    lead = norm(long('arco', d, 0, 0, 3, 7, 12)) + .6 * norm(long('arco_g', d, 0, 0, -2, -5, 0))
    return v.room(mix((up(lead), -3), (up(ghost(v, d, -12, -5)), 0), (up(norm(hp(long('vidro_canta', d, 0, 12), 600))), -12), (up(v.air(d, 300, 7000, .95, 1.3)), -7)), 1.2, -10)


def esgrima_awaken(v):
    """A alma aparece inteira, e o salao congela."""
    chord = norm(sum(norm(env(long('arco', 2.6, s), (0, 0), (.04, 1), (2.5, 0))) for s in (-12, -5, 0, 3)))
    return v.room(mix((fade(src('estouro', 0, 1.1, -3), .6), -1), (frost(v), 0, .02), (chord, -5), (env(ghost(v, 2.4, -12, -10), (0, .3), (.2, 1), (2.4, 0)), -2), (dec(src('sino', 0, 4, -5), 1.3), -6), (src('vidro2', 0, 2.2, 0), -5, .03), (v.sub(95, 32, 1.3, .36, 3), 0)), 2.0, -10, 6000)


SOUNDS = {
    'cane_click': (cane_click, 1, -18), 'cane_draw': (cane_draw, 1, -20), 'circle': (circle, 1, -20), 'pierce': (pierce, 1, -14), 'ghost_wave': (ghost_wave, 2, -17), 'ghost_dash': (ghost_dash, 2, -19), 'ghost_leap': (ghost_leap, 1, -18),
    'soul_rise': (soul_rise, 1, -14), 'soul_swing': (soul_swing, 1, -18), 'soul_cut': (soul_cut, 1, -13), 'soul_slam': (soul_slam, 1, -10.5), 'violin_note': (violin_note, 1, -17), 'violin_song': (violin_song, 1, -15), 'soul_note': (soul_note, 1, -22),
    'hush_ready': (hush_ready, 1, -19), 'hush_open': (hush_open, 1, -13), 'hush_cuts': (hush_cuts, 1, -10.5), 'sheath_throw': (sheath_throw, 1, -19), 'sheath_stick': (sheath_stick, 1, -17), 'sheath_catch': (sheath_catch, 1, -20),
    'esgrima_awaken': (esgrima_awaken, 1, -9.5), 'esgrima_charge': (esgrima_charge, 1, -15.5),
}
