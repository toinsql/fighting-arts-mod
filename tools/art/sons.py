#!/usr/bin/env python3
"""Os sons proprios do combate, feitos do zero por conta (nenhuma gravacao, nenhum arquivo de fora).

    python3 tools/art/sons.py            escreve os .ogg e o sounds.json
    python3 tools/art/sons.py --folha x.png   desenha tambem os espectros, para conferir sem ouvir

Cada som e uma soma de camadas: ar (ruido filtrado), corpo (seno que cai), estalo (ruido curto) e material (modos que ressoam).
Precisa de numpy, pillow e ffmpeg. A semente e fixa: rodar de novo da o mesmo som.
"""
import json
import subprocess
import sys
import tempfile
import wave
import zlib
from pathlib import Path

import numpy as np

SR = 44100
ROOT = Path(__file__).resolve().parents[2] / 'src/main/resources/assets/fightingarts'


def t_(s): return np.arange(int(s * SR)) / SR


def fit(x, n):
    return x[:n] if len(x) >= n else np.pad(x, (0, n - len(x)))


def mix(*layers):
    """Camadas (som, ganho, atraso em segundos)."""
    parts = [(np.pad(x * g, (int(d * SR), 0))) for x, g, d in layers]
    n = max(map(len, parts))
    return sum(fit(p, n) for p in parts)


def sweep(noise, freq, q):
    """Filtro passa-banda com centro que anda no tempo."""
    f = 2 * np.sin(np.pi * np.minimum(freq, SR / 6.5) / SR)
    low = band = 0.0
    damp = 1 / q
    out = np.empty(len(noise))
    for i, (x, k) in enumerate(zip(noise.tolist(), f.tolist())):
        low += k * band
        high = x - low - damp * band
        band += k * high
        out[i] = band
    return out


def lowpass(x, cut, order=4):
    f = np.fft.rfftfreq(len(x) * 2, 1 / SR)
    return np.fft.irfft(np.fft.rfft(x, len(x) * 2) / np.sqrt(1 + (f / cut) ** (2 * order)), len(x) * 2)[:len(x)]


def highpass(x, cut, order=4): return x - lowpass(x, cut, order)


class Voice:
    def __init__(self, name): self.r = np.random.default_rng(zlib.crc32(name.encode()))

    def about(self, v, by=.06): return v * (1 + by * self.r.uniform(-1, 1))

    def air(self, dur, lo, hi, q=1.3, peak=.45, sharp=2.2):
        """Uma arma ou perna cortando o ar: sobe, passa e some."""
        t = t_(dur) / dur
        peak = self.about(peak, .1)
        bell = np.where(t < peak, t / peak, (1 - t) / (1 - peak)) ** sharp
        out = sweep(self.r.normal(0, 1, len(t)), lo + (hi - lo) * bell ** .8, q) * bell
        return out / np.max(np.abs(out))

    def body(self, f0, f1, dur, fall=.35, drive=1.6):
        """A pancada: um seno que cai."""
        t = t_(dur)
        f = f1 + (self.about(f0) - f1) * np.exp(-t / (dur * .16))
        x = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t / (dur * fall)) * np.minimum(1, t / .0015)
        return np.tanh(x * drive) / np.tanh(drive) * np.minimum(1, (dur - t) / .02)

    def snap(self, lo, hi, dur, fall=.22):
        """Ruido curto entre duas frequencias."""
        t = t_(dur)
        x = highpass(lowpass(self.r.normal(0, 1, len(t)), hi), lo) * np.exp(-t / (dur * fall)) * np.minimum(1, t / .0006)
        return x / np.max(np.abs(x))

    def ring(self, modes, dur, attack=.0008):
        """Material que ressoa: (frequencia, tempo de queda, forca)."""
        t = t_(dur)
        out = np.zeros(len(t))
        for f, fall, force in modes:
            f = self.about(f, .018)
            out += force * np.exp(-t / fall) * np.sin(2 * np.pi * f * t + self.r.uniform(0, 6.28))
        return out / np.max(np.abs(out)) * np.minimum(1, t / attack) * np.minimum(1, (dur - t) / .02)

    def grains(self, dur, count, lo, hi, size=.02, late=1.6):
        """Pedacos: pedra que cai, papel que amassa, brasa que estala."""
        out = np.zeros(int((dur + size * 2) * SR))
        for _ in range(count):
            at = self.r.uniform(0, 1) ** late * dur
            g = self.snap(self.about(lo, .3), self.about(hi, .3), size * self.r.uniform(.5, 1.6), .25) * self.r.uniform(.25, 1) * (1 - .7 * at / dur)
            i = int(at * SR)
            n = min(len(g), len(out) - i)
            out[i:i + n] += g[:n]
        return out / np.max(np.abs(out))

    def rumble(self, dur, cut0, cut1, fall=.35):
        """Explosao ou chama: ruido que escurece."""
        t = t_(dur)
        n = self.r.normal(0, 1, len(t))
        steps = [lowpass(n, c, 3) for c in np.geomspace(cut0, cut1, 6)]
        steps = [s / np.std(s) for s in steps]
        k = np.linspace(0, 4.999, len(t))
        i = k.astype(int)
        m = np.stack(steps)
        x = m[i, np.arange(len(t))] * (1 - (k - i)) + m[i + 1, np.arange(len(t))] * (k - i)
        x *= np.exp(-t / (dur * fall)) * np.minimum(1, t / .004) * np.minimum(1, (dur - t) / .03)
        return x / np.max(np.abs(x))

    def room(self, x, size, wet):
        """Um resto de ambiente, para nao soar seco."""
        t = t_(size)
        tail = lowpass(self.r.normal(0, 1, len(t)), 5200) * np.exp(-t / (size * .28)) * np.minimum(1, t / .006)
        n = len(x) + len(tail)
        rev = np.fft.irfft(np.fft.rfft(x, n) * np.fft.rfft(tail, n), n)
        return fit(x, n) + rev / (np.max(np.abs(rev)) + 1e-9) * np.max(np.abs(x)) * wet


def finish(x, loud):
    """Mesmo volume sentido em todos: o trecho mais forte de 50 ms fica em `loud` dB, sem passar do teto."""
    x = highpass(x, 28, 2)
    w = int(.05 * SR)
    # O ouvido (e a caixinha do notebook) quase nao ouve o grave: ele conta pouco na medida.
    power = np.convolve((lowpass(x, 180, 1) * .25 + highpass(x, 180, 1)) ** 2, np.ones(w) / w)
    x = x * min(10 ** (loud / 20) / np.sqrt(power.max()), 1.7 / np.max(np.abs(x)))
    top = .89
    x = np.where(np.abs(x) > .6, np.sign(x) * (.6 + (top - .6) * np.tanh((np.abs(x) - .6) / (top - .6))), x)
    fade = int(.012 * SR)
    x[-fade:] *= np.linspace(1, 0, fade)
    return x


# ---------------------------------------------------------------- o que cada som e

def swing_blade(v): return mix((v.air(v.about(.24), 700, 5600, 1.5, .40), 1, 0), (v.air(.17, 2600, 8800, 3.5, .42, 3), .35, .02),
                               (v.ring([(4150, .05, 1), (6230, .04, .6)], .14, .03), .05, .07))
def swing_heavy(v): return mix((v.air(v.about(.36), 180, 1500, 1.1, .50), 1, 0), (v.air(.26, 900, 3400, 1.6, .5, 3), .30, .06), (v.body(95, 52, .22, .5, 1), .25, .09))
def swing_kick(v): return mix((v.air(v.about(.21), 260, 2300, 1.0, .46), 1, 0), (v.snap(1400, 5200, .035), .30, .085))
def swing_light(v): return mix((v.air(v.about(.18), 900, 4200, 1.4, .42), 1, 0), (v.air(.12, 3000, 7800, 2.5, .4, 3), .25, .02))
def swing_paper(v): return mix((v.air(v.about(.22), 700, 3400, 1.1, .44), .8, 0), (v.grains(.17, 16, 1800, 6800, .012, 1), .55, .02))

def flesh(v): return mix((v.body(155, 62, .13, .34, 1.8), 1, 0), (v.snap(240, 1100, .07), .55, 0))
def hit_blade(v):
    cut = sweep(v.r.normal(0, 1, int(.13 * SR)), 2400 + 6000 * np.exp(-t_(.13) / .028), 1.2) * np.exp(-t_(.13) / .030)
    return v.room(mix((cut / np.max(np.abs(cut)), .95, 0), (flesh(v), .85, .004),
                      (v.ring([(2180, .060, 1), (3390, .075, .8), (4760, .055, .6), (6290, .035, .4)], .26), .20, .002)), .10, .10)
def hit_fist(v): return v.room(mix((v.body(205, 66, .15, .32, 2.4), 1, 0), (v.snap(900, 3600, .035), .75, 0), (v.snap(180, 900, .09), .45, .003)), .08, .10)
def hit_kick(v): return v.room(mix((v.body(170, 52, .20, .33, 2.6), 1, .004), (v.snap(1700, 7200, .022), .70, 0), (v.snap(150, 760, .12), .55, .004)), .10, .12)
def hit_wood(v): return v.room(mix((v.ring([(262, .050, 1), (588, .040, .8), (1120, .024, .5), (1910, .014, .35)], .20), .80, 0), (v.body(150, 58, .15, .32, 2), .8, 0),
                                   (v.grains(.13, 12, 260, 1500, .022, 1.8), .45, .012), (v.snap(1500, 4800, .02), .45, 0)), .10, .10)
def hit_crystal(v): return v.room(mix((v.ring([(1568, .16, .7), (2349, .22, 1), (3520, .17, .7), (4699, .11, .5), (7040, .06, .3)], .55), .38, 0),
                                      (v.snap(3200, 9800, .03), .55, 0), (flesh(v), .85, .002)), .18, .14)
def hit_arrow(v):
    shake = v.ring([(196, .09, 1), (402, .07, .5)], .26) * (.55 + .45 * np.sin(2 * np.pi * 31 * t_(.26)))
    return v.room(mix((v.body(220, 96, .09, .32, 2), 1, 0), (v.snap(1500, 5600, .018), .8, 0), (shake, .35, .012)), .07, .08)
def hit_paper(v): return v.room(mix((v.snap(700, 4200, .045), .8, 0), (v.grains(.15, 26, 1500, 7200, .011, 1.9), .7, .004), (v.body(190, 90, .10, .32, 1.6), .7, 0)), .06, .08)
def hit_bamboo(v): return v.room(mix((v.ring([(470, .055, 1), (1245, .045, .8), (2390, .022, .45)], .22), .70, 0), (v.body(180, 72, .13, .32, 2), .85, 0),
                                     (v.snap(1900, 6400, .02), .5, 0)), .10, .10)
def hit_fire(v): return v.room(mix((hit_kick(v), 1, 0), (v.rumble(.38, 2600, 320, .34), .60, .006), (v.grains(.30, 14, 1800, 7200, .008, 1.2), .22, .03)), .10, .08)
def hit_heavy(v): return v.room(mix((v.body(128, 38, .34, .30, 3.2), 1, .003), (v.snap(700, 6200, .05), .75, 0), (v.rumble(.30, 1300, 160, .30), .55, .004)), .20, .14)
def knock(v): return v.room(mix((v.body(150, 48, .24, .32, 2.4), 1, 0), (v.air(.26, 200, 1200, 1.1, .18, 1.6), .45, .01), (v.snap(500, 2600, .04), .45, 0)), .12, .12)

def slam(v): return v.room(mix((v.body(112, 34, .42, .30, 3), 1, 0), (v.rumble(.40, 1600, 120, .28), .75, 0), (v.grains(.42, 20, 240, 2200, .030, 1.9), .42, .03), (v.snap(500, 4200, .04), .55, 0)), .24, .16)
def blast(v): return v.room(mix((v.body(96, 28, .70, .30, 3), 1, 0), (v.rumble(.95, 4200, 90, .26), 1, 0), (v.grains(.60, 16, 500, 3600, .022, 1.6), .20, .08)), .34, .20)
def wall(v): return v.room(mix((v.body(118, 36, .40, .30, 3), 1, 0), (v.ring([(148, .09, 1), (231, .07, .7), (377, .045, .5)], .30), .50, 0),
                               (v.grains(.70, 44, 300, 3400, .026, 2.0), .75, .015), (v.snap(600, 5600, .045), .8, 0), (v.rumble(.5, 900, 130, .34), .45, .02)), .26, .16)

def guard(v): return v.room(mix((v.ring([(540, .07, 1), (1190, .09, .8), (2010, .075, .6), (3080, .05, .4)], .34), .65, 0), (v.body(170, 74, .14, .32, 2), .8, 0), (v.snap(1800, 7000, .02), .6, 0)), .12, .12)
def parry(v): return v.room(mix((v.ring([(1480, .30, 1), (1489, .30, .8), (2217, .38, .9), (3326, .30, .7), (4985, .18, .5), (6660, .10, .35)], .95), .70, 0),
                                (v.snap(2600, 11000, .03), .9, 0), (v.body(180, 60, .18, .3, 2), .6, 0)), .30, .16)
def dash(v): return mix((v.air(v.about(.27), 220, 1900, .9, .22, 1.6), 1, 0), (v.air(.16, 1200, 4200, 1.6, .25, 2), .30, .005), (v.snap(160, 700, .06), .35, 0))

def frame(v):
    """A cena para: um corte seco e o grave que fica."""
    return v.room(mix((v.snap(900, 12000, .016), 1, 0), (v.snap(300, 2600, .05), .7, .002), (v.body(118, 30, .55, .34, 2.6), .95, .004), (v.ring([(3136, .10, 1), (4704, .07, .6)], .25), .10, .002)), .16, .10)
def final(v):
    """O ultimo inimigo cai."""
    fall = sweep(v.r.normal(0, 1, int(1.1 * SR)), 180 + 3000 * np.exp(-t_(1.1) / .22), 1.1) * np.exp(-t_(1.1) / .30)
    return v.room(mix((v.body(104, 27, 1.15, .32, 2.8), 1, 0), (v.snap(500, 9000, .04), .85, 0), (fall / np.max(np.abs(fall)), .40, .01),
                      (v.ring([(196, .55, 1), (294, .50, .8), (392, .40, .6), (588, .30, .35)], 1.2, .09), .20, .05)), .45, .20)
def combo(v): return v.room(mix((v.ring([(1047, .16, 1), (2094, .09, .4), (3141, .05, .2)], .42), .8, 0), (v.ring([(1568, .22, 1), (3136, .10, .35)], .50), .8, .065)), .16, .10)


# nome: (funcao, quantas variacoes, volume sentido em dB, legenda)
SOUNDS = {
    'swing_blade': (swing_blade, 3, -19, 'swing'), 'swing_heavy': (swing_heavy, 2, -17, 'swing'), 'swing_kick': (swing_kick, 3, -18, 'swing'),
    'swing_light': (swing_light, 3, -19, 'swing'), 'swing_paper': (swing_paper, 2, -19, 'swing'),
    'hit_blade': (hit_blade, 3, -13, 'hit'), 'hit_fist': (hit_fist, 3, -12, 'hit'), 'hit_kick': (hit_kick, 3, -12, 'hit'), 'hit_wood': (hit_wood, 3, -13, 'hit'),
    'hit_crystal': (hit_crystal, 3, -14, 'hit'), 'hit_arrow': (hit_arrow, 2, -13, 'hit'), 'hit_paper': (hit_paper, 3, -14, 'hit'), 'hit_bamboo': (hit_bamboo, 3, -13, 'hit'),
    'hit_fire': (hit_fire, 3, -12, 'hit'), 'hit_heavy': (hit_heavy, 3, -11, 'heavy'), 'knock': (knock, 2, -13, 'heavy'),
    'slam': (slam, 2, -11, 'slam'), 'blast': (blast, 2, -11, 'blast'), 'wall': (wall, 2, -11, 'wall'),
    'guard': (guard, 2, -14, 'guard'), 'parry': (parry, 2, -13, 'parry'), 'dash': (dash, 2, -17, 'dash'),
    'frame': (frame, 2, -11, 'heavy'), 'final': (final, 1, -11, 'final'), 'combo': (combo, 1, -18, 'combo'),
}


def write(path, x):
    with tempfile.NamedTemporaryFile(suffix='.wav') as raw:
        with wave.open(raw.name, 'wb') as w:
            w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
            w.writeframes((np.clip(x, -1, 1) * 32767).astype('<i2').tobytes())
        subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', raw.name, '-map_metadata', '-1', '-fflags', '+bitexact', '-flags:a', '+bitexact',
                        '-c:a', 'libvorbis', '-q:a', '5', str(path)], check=True)


def sheet(path, made):
    from PIL import Image, ImageDraw
    cols, w, h = 8, 200, 150
    rows = -(-len(made) // cols)
    img = Image.new('RGB', (cols * w, rows * h), (16, 16, 22))
    d = ImageDraw.Draw(img)
    for n, (name, x) in enumerate(made.items()):
        size, hop = 1024, max(1, int(1.2 * SR) // (w - 10))
        x0 = np.pad(x, (size // 2, size))
        spec = np.array([np.abs(np.fft.rfft(x0[i:i + size] * np.hanning(size))) for i in range(0, len(x), hop)])[:w - 10]
        f = np.geomspace(40, 16000, h - 50)
        db = 20 * np.log10(spec[:, np.clip((f * size / SR).round().astype(int), 0, size // 2)] + 1e-4)
        k = np.clip((db + 30) / 70, 0, 1)
        rgb = np.stack([np.clip(k * 2, 0, 1), np.clip(k * 2 - .7, 0, 1), np.clip(.25 * k + np.clip(k * 3 - 2, 0, 1), 0, 1)], -1)
        tile = Image.fromarray((rgb.transpose(1, 0, 2)[::-1] * 255).astype('uint8'))
        ox, oy = n % cols * w, n // cols * h
        img.paste(tile, (ox + 4, oy + 16))
        d.text((ox + 4, oy + 2), f'{name} {len(x) / SR:.2f}s', fill=(230, 230, 230))
        wave_ = [np.max(np.abs(x[i:i + hop])) if i < len(x) else 0 for i in range(0, hop * (w - 10), hop)]
        for i, a in enumerate(wave_): d.line((ox + 4 + i, oy + h - 16 - a * 14, ox + 4 + i, oy + h - 16 + a * 14), fill=(120, 200, 255))
    img.save(path)


# Um pouco acima dos sons de luta do Minecraft, que e o que eles trocam. Quem toca por cima de outros entra mais baixo.
VOLUME = {'frame': .5, 'knock': .5, 'final': .7, 'combo': .8, 'parry': .8}


def main():
    out = ROOT / 'sounds'
    out.mkdir(parents=True, exist_ok=True)
    for old in out.glob('*.ogg'): old.unlink()
    made, index = {}, {}
    for name, (make, count, loud, caption) in SOUNDS.items():
        files = []
        for n in range(1, count + 1):
            x = finish(make(Voice(f'{name}{n}')), loud)
            write(out / f'{name}{n}.ogg', x)
            made[f'{name}{n}'] = x
            files.append(f'fightingarts:{name}{n}')
        index[name] = {'subtitle': f'subtitles.fightingarts.{caption}', 'sounds': [{'name': f, 'volume': VOLUME.get(name, .6)} for f in files]}
    (ROOT / 'sounds.json').write_text(json.dumps(index, indent=2) + '\n')
    if '--folha' in sys.argv: sheet(sys.argv[sys.argv.index('--folha') + 1], made)
    print(len(made), 'sons,', sum(f.stat().st_size for f in out.glob('*.ogg')) // 1024, 'KB')


if __name__ == '__main__': main()
