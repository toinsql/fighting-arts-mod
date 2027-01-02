#!/usr/bin/env python3
"""A musica dos duelos com os mestres, toda sintetizada aqui: taiko, shamisen, flauta e um coro grave.

    python3 tools/art/musica_mestre.py

music_duel e o primeiro duelo, music_full a forca total e music_final a segunda vida dela. As tres fecham o laco sem emenda: toda nota que passa do fim
volta pelo comeco.
"""
import subprocess
from pathlib import Path

import numpy as np

SR = 44100
OUT = Path(__file__).resolve().parents[2] / 'src/main/resources/assets/fightingarts/sounds/music'
# Miyako-bushi: a escala com o semitom que aperta.
SCALE = [0, 1, 5, 7, 8]


def note(step, root=38):
    return 440 * 2 ** ((root + 12 * (step // 5) + SCALE[step % 5] - 69) / 12)


class Loop:
    def __init__(self, bpm, bars, seed):
        self.beat = 60 / bpm
        self.n = round(SR * self.beat * 4 * bars)
        self.out = np.zeros((2, self.n))
        self.r = np.random.default_rng(seed)

    def put(self, beat, x, gain=1., pan=0.):
        at = (round(beat * self.beat * SR) + np.arange(len(x))) % self.n
        for c, g in enumerate((np.cos((pan + 1) * np.pi / 4), np.sin((pan + 1) * np.pi / 4))):
            np.add.at(self.out[c], at, x * gain * g)

    def taiko(self, low=58, long=.9, hit=1.):
        t = np.arange(round(SR * long)) / SR
        f = low * (1 + 1.3 * np.exp(-t * 38))
        body = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * 5.2 / long)
        ring = np.sin(2 * np.pi * np.cumsum(f * 1.59) / SR) * np.exp(-t * 11 / long) * .35
        skin = self.r.normal(size=len(t)) * np.exp(-t * 95) * .5 * hit
        return np.tanh((body + ring + skin) * 1.5)

    def rim(self):
        t = np.arange(round(SR * .09)) / SR
        return (np.sin(2 * np.pi * 870 * t) + .6 * np.sin(2 * np.pi * 1420 * t) + self.r.normal(size=len(t)) * .5) * np.exp(-t * 75)

    def pluck(self, f, long=1.1, bright=.5):
        """Corda de Karplus-Strong com o zumbido do shamisen."""
        p = max(2, round(SR / f))
        n = round(SR * long)
        x = np.zeros(n + p)
        x[:p] = self.r.uniform(-1, 1, p)
        for k in range(1, n // p + 1):
            prev = x[(k - 1) * p:k * p]
            part = (prev * (.5 + bright * .45) + np.roll(prev, 1) * (.5 - bright * .45)) * .985
            x[k * p:k * p + len(part)] = part[:len(x) - k * p]
        x = x[:n] * np.exp(-np.arange(n) / SR * 2.6)
        return np.tanh(x * 2.2) * np.minimum(1, (n - np.arange(n)) / 600)

    def flute(self, f, beats, bend=-.5):
        n = round(SR * beats * self.beat)
        t = np.arange(n) / SR
        slide = f * 2 ** (bend / 12 * np.exp(-t * 9)) * (1 + .006 * np.sin(2 * np.pi * 5.1 * t) * np.clip(t * 2 - .5, 0, 1))
        ph = 2 * np.pi * np.cumsum(slide) / SR
        breath = np.convolve(self.r.normal(size=n), np.ones(9) / 9, 'same')
        env = np.minimum(1, t / .09) * np.minimum(1, (n - np.arange(n)) / (SR * .22))
        return (np.sin(ph) + .28 * np.sin(2 * ph) + .1 * np.sin(3 * ph) + breath * .32) * env

    def choir(self, f, beats):
        n = round(SR * beats * self.beat * 1.15)
        t = np.arange(n) / SR
        x = sum(np.sin(2 * np.pi * f * h * (1 + d) * t + p) / h ** 1.25 * (1.7 if 3 <= h <= 5 else 1)
                for h in range(1, 9) for d, p in ((-.004, .3), (.0, 1.7), (.005, 4.)))
        env = np.sin(np.pi * np.clip(np.arange(n) / n, 0, 1)) ** .6
        return x / 5 * env

    def save(self, name, room=.3):
        # Sala: tres ecos em roda e um rastro de ruido, tambem dobrado no laco.
        tail = self.r.normal(size=(2, round(SR * 1.7))) * np.exp(-np.arange(round(SR * 1.7)) / SR * 3.6)
        wet = np.zeros_like(self.out)
        for c in range(2):
            k = np.zeros(self.n)
            k[:tail.shape[1]] = tail[c]
            wet[c] = np.fft.irfft(np.fft.rfft(self.out[c]) * np.fft.rfft(k), self.n)
        x = self.out + wet * room * self.out.std() / wet.std()
        x = np.tanh(x / np.percentile(np.abs(x), 99.7) * .95) * .72
        OUT.mkdir(parents=True, exist_ok=True)
        subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'f32le', '-ar', str(SR), '-ac', '2', '-i', '-', '-map_metadata', '-1', '-fflags', '+bitexact',
                        '-flags:a', '+bitexact', '-c:a', 'libvorbis', '-q:a', '3', str(OUT / f'{name}.ogg')], input=x.T.astype('f4').tobytes(), check=True)
        print(name, f'{self.n / SR:.1f} s', f'rms {20 * np.log10(x.std()):.1f} dB', (OUT / f'{name}.ogg').stat().st_size // 1024, 'KB')


# Uma frase por compasso: (tempo, grau).
LINES = [[(0, 5), (1.5, 6), (2, 7), (3, 5)], [(0, 8), (.75, 7), (1.5, 6), (2.5, 5)], [(0, 5), (.5, 5), (1.5, 8), (2, 9), (3, 8)], [(0, 7), (1, 6), (1.5, 5), (2.5, 3)]]


def duel():
    m = Loop(96, 16, 7)
    for bar in range(16):
        b, second = bar * 4, bar >= 8
        for at, g in ((0, 1.), (1.5, .55), (2, .8), (3.5, .5)) + (((2.75, .45), (3.25, .4)) if bar % 4 == 3 else ()): m.put(b + at, m.taiko(56), g * .9, -.1)
        for at in np.arange(0, 4, .5) if second else (1, 3): m.put(b + at, m.taiko(112, .35, 1.4), .26 + .12 * (at % 1 == 0), .35)
        for at in (.5, 2.5, 3.75) if bar % 2 else (1.5, 3): m.put(b + at, m.rim(), .17, -.5)
        if bar >= 2:
            for at, step in LINES[bar % 4]: m.put(b + at, m.pluck(note(step + (5 if bar % 8 == 6 else 0))), .34, -.3)
        for at in np.arange(0, 4, .5): m.put(b + at, m.pluck(note(0 if bar % 4 < 3 else 1), .5, .2), .2, .15)
        if bar % 4 == 0: m.put(b, m.choir(note(0), 16), .10)
    for at, step, long in ((16, 12, 3), (19.5, 11, 1), (20.5, 10, 3.5), (24, 13, 2), (26, 12, 1.5), (27.5, 10, 4), (48, 15, 3), (51.5, 13, 1), (52.5, 12, 3), (56, 11, 2), (58, 10, 5)):
        m.put(at, m.flute(note(step), long), .15, .25)
    m.save('music_duel')


def full():
    m = Loop(132, 24, 21)
    for bar in range(24):
        b, high = bar * 4, bar >= 8
        for at, g in ((0, 1.), (.75, .6), (1.5, .75), (2, .9), (2.75, .6), (3.5, .7)): m.put(b + at, m.taiko(50, 1.), g, -.08)
        for at in np.arange(0, 4, .25): m.put(b + at, m.taiko(128, .22, 1.5), .13 + .15 * (at % 1 == .5) + (.16 * at / 4 if bar % 8 == 7 else 0), .4 * (-1) ** int(at * 4))
        for at in (1, 3): m.put(b + at, m.rim(), .26, -.45)
        for at in np.arange(0, 4, .5): m.put(b + at, m.pluck(note([0, 0, 1, 0, 2, 0, 1, 3][int(at * 2)] + (0 if bar % 8 < 6 else 1)), .4, .3), .28, .12)
        if high:
            for at, step in LINES[(bar + bar // 8) % 4]:
                m.put(b + at, m.pluck(note(step + 5)), .30, -.35)
                m.put(b + at + .25, m.pluck(note(step + 5), .5), .14, .5)
        if bar % 2 == 0: m.put(b, m.choir(note([0, 1, 3, 1][bar // 2 % 4]), 8), .15, -.2)
        if high and bar % 2 == 0: m.put(b, m.choir(note([5, 6, 8, 7][bar // 2 % 4]), 8), .11, .3)
    for at, step, long in ((64, 15, 4), (68, 16, 2), (70, 13, 2), (72, 12, 6), (80, 17, 4), (84, 16, 1.5), (85.5, 15, 2), (88, 13, 7)):
        m.put(at, m.flute(note(step), long), .16, .2)
    m.save('music_full', .26)


def final():
    """A segunda vida: mais depressa, um tom e meio acima, com o coro cantando a frase da flauta."""
    m, up = Loop(152, 32, 33), 41
    chords = [0, 3, 1, 4]
    for bar in range(32):
        b, top = bar * 4, bar >= 16
        for at, g in ((0, 1.), (.5, .55), (1, .7), (1.75, .5), (2, 1.), (2.5, .6), (3, .75), (3.5, .7)): m.put(b + at, m.taiko(46 if at % 2 == 0 else 62, .8, 1.3), g, -.06)
        for at in np.arange(0, 4, .25): m.put(b + at, m.taiko(140, .18, 1.7), .15 + .16 * (at % 1 == .5) + (.2 * at / 4 if bar % 4 == 3 else 0), .45 * (-1) ** int(at * 4))
        for at in (1, 3, 3.75): m.put(b + at, m.rim(), .3, -.45)
        root = chords[bar // 2 % 4]
        for at in np.arange(0, 4, .5): m.put(b + at, m.pluck(note(root + [0, 0, 5, 0, 3, 0, 5, 2][int(at * 2)], up), .35, .45), .3, .12)
        for at, step in LINES[(bar + bar // 4) % 4]:
            m.put(b + at, m.pluck(note(step + 5, up)), .3, -.35)
            if top: m.put(b + at + .25, m.pluck(note(step + 10, up), .5), .16, .5)
        if bar % 2 == 0:
            for add, g, pan in ((0, .17, -.3), (2, .12, .3), (5, .14, 0)): m.put(b, m.choir(note(root + add, up), 8), g, pan)
        if bar % 8 == 0: m.put(b, m.taiko(34, 2.6, .6), 1.1)
    for start in (32, 64, 96):
        for at, step, long in ((0, 10, 3), (3, 12, 1), (4, 13, 4), (8, 12, 2), (10, 11, 2), (12, 10, 4), (16, 13, 3), (19, 14, 1), (20, 15, 5), (26, 13, 2), (28, 12, 4)):
            m.put(start + at, m.choir(note(step, up), long * 1.1), .2, -.1)
            if start > 32: m.put(start + at, m.flute(note(step + 5, up), long), .12, .25)
    m.save('music_final', .26)


if __name__ == '__main__':
    duel()
    full()
    final()
