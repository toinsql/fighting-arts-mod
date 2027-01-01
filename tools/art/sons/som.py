"""A oficina dos sons: cortar, afinar, somar e medir. Precisa de numpy, scipy e ffmpeg."""
import subprocess
import zlib
from functools import lru_cache
from pathlib import Path

import numpy as np
from scipy import signal

SR = 44100
FONTES = Path(__file__).resolve().parent / 'fontes'


def decode(path, ch=1, sr=SR):
    raw = subprocess.run(['ffmpeg', '-v', 'error', '-i', str(path), '-f', 'f32le', '-ac', str(ch), '-ar', str(sr), '-'], capture_output=True, check=True).stdout
    x = np.frombuffer(raw, 'f4').astype('f8')
    return x if ch == 1 else x.reshape(-1, ch).T


@lru_cache(maxsize=None)
def _src(name):
    x = decode(FONTES / f'{name}.flac')
    return x / (np.max(np.abs(x)) + 1e-9)


def n_(s): return int(round(s * SR))
def t_(s): return np.arange(n_(s)) / SR
def db(x): return 10 ** (x / 20)
def fit(x, n): return x[:n] if len(x) >= n else np.pad(x, (0, n - len(x)))


def src(name, start=0, dur=None, semi=0, rev=False):
    """Um pedaco de gravacao, tocado mais grave ou mais agudo (semitons)."""
    x = _src(name)[n_(start):None if dur is None else n_(start + dur)]
    if rev: x = x[::-1]
    return bend(x, semi) if semi else x.copy()


def long(name, dur, *semis, start=0):
    """Uma gravacao esticada em volta de si mesma ate encher esse tempo, com o tom andando pelos semitons."""
    semis = semis or (0,)
    x = _src(name)[n_(start):]
    need = n_(dur * max(2 ** (s / 12) for s in semis)) + 400
    lap = min(n_(.08), len(x) // 3)
    out = x.copy()
    while len(out) < need:
        up = np.sqrt(np.linspace(0, 1, lap))
        out = np.concatenate([out[:-lap], out[-lap:] * up[::-1] + x[:lap] * up, x[lap:]])
    return fit(bend(out[:need], *semis), n_(dur))


def bend(x, *semis):
    """Toca com o tom andando por esses semitons, do comeco ao fim. Um so valor e um tom fixo."""
    rate = 2 ** (np.interp(np.linspace(0, 1, max(2, len(x))), np.linspace(0, 1, max(2, len(semis))), semis if len(semis) > 1 else semis * 2) / 12)
    lowest = rate.max()
    if lowest > 1: x = lp(x, SR * .46 / lowest)
    when = np.cumsum(1 / rate)
    at = np.arange(0, when[-1])
    pos = np.interp(at, when, np.arange(len(x)))
    i = np.clip(pos.astype(int), 1, max(1, len(x) - 3))
    f = pos - i
    a, b, c, d = (x[np.clip(i + k, 0, len(x) - 1)] for k in (-1, 0, 1, 2))
    return b + .5 * f * (c - a + f * (2 * a - 5 * b + 4 * c - d + f * (3 * (b - c) + d - a)))


def _filt(x, cut, kind, order): return signal.sosfilt(signal.butter(order, np.clip(cut, 15, SR * .48), kind, fs=SR, output='sos'), x)
def lp(x, cut, order=3): return _filt(x, cut, 'low', order)
def hp(x, cut, order=3): return _filt(x, cut, 'high', order)
def bp(x, lo, hi, order=2): return hp(lp(x, hi, order), lo, order)


def bell(x, f, gain, q=1.0):
    """Sobe ou desce uma regiao do som (em dB)."""
    a, w = 10 ** (gain / 40), 2 * np.pi * f / SR
    al = np.sin(w) / (2 * q)
    return signal.lfilter([1 + al * a, -2 * np.cos(w), 1 - al * a], [1 + al / a, -2 * np.cos(w), 1 - al / a], x)


def env(x, *points):
    """Volume por pontos (segundo, ganho)."""
    at, g = zip(*points)
    return x * np.interp(np.arange(len(x)) / SR, at, g)


def fade(x, out, into=0):
    x = x.copy()
    if out: k = min(len(x), n_(out)); x[-k:] *= np.cos(np.linspace(0, np.pi / 2, k)) ** 2
    if into: k = min(len(x), n_(into)); x[:k] *= np.linspace(0, 1, k)
    return x


def dec(x, tau): return x * np.exp(-np.arange(len(x)) / SR / tau)
def norm(x, top=1.0): return x * top / (np.max(np.abs(x)) + 1e-9)


def drive(x, k):
    """Satura: da corpo e faz o grave aparecer na caixinha do notebook."""
    return np.tanh(norm(x) * k) / np.tanh(k)


def punch(x, tau=.03, more=1.0):
    """Realca o ataque."""
    e = np.abs(x)
    fast, slow = (signal.lfilter([1 - np.exp(-1 / (SR * s))], [1, -np.exp(-1 / (SR * s))], e) for s in (.001, tau))
    return x * (1 + more * np.clip((fast - slow) / (slow + 1e-3 * (e.max() + 1e-9)), 0, 3) / 3)


def mix(*layers):
    """Camadas (som, ganho em dB, atraso em segundos)."""
    parts = []
    for x, g, *d in layers: parts.append(np.pad(x * db(g), (n_(d[0]) if d else 0, 0)))
    n = max(map(len, parts))
    return sum(fit(p, n) for p in parts)


class Voice:
    """O acaso de cada som, sempre o mesmo para o mesmo nome."""
    def __init__(self, name): self.r = np.random.default_rng(zlib.crc32(name.encode()))
    def about(self, v, by=.06): return v * (1 + by * self.r.uniform(-1, 1))
    def near(self, semis): return self.r.uniform(-semis, semis)
    def pick(self, *names): return names[self.r.integers(len(names))]
    def noise(self, dur): return self.r.normal(0, 1, n_(dur))

    def sub(self, f0, f1, dur, tau=None, k=2.2, glide=.09):
        """O soco grave: um tom que cai."""
        t = t_(dur)
        f = f1 + (self.about(f0, .03) - f1) * np.exp(-t / glide)
        x = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t / (tau or dur * .3)) * np.minimum(1, t / .0012)
        return fade(np.tanh(x * k) / np.tanh(k), .03)

    def air(self, dur, lo, hi, peak=.45, sharp=2.0, q=1.2):
        """Algo passando no ar: ruido cujo centro sobe e desce."""
        t = np.linspace(0, 1, n_(dur))
        peak = self.about(peak, .08)
        b = np.where(t < peak, t / peak, (1 - t) / (1 - peak)) ** sharp
        bands = np.geomspace(lo, hi, 7)
        noise, where = self.noise(dur), b ** .8 * 6
        out = np.zeros(len(t))
        for i, c in enumerate(bands):
            w = np.clip(1 - np.abs(where - i), 0, 1)
            y = bp(noise, c / (1 + .5 / q), min(c * (1 + .5 / q), 18000))
            out += y / (np.std(y) + 1e-9) * w
        return norm(out * b)

    def snap(self, lo, hi, dur, tau=None):
        x = bp(self.noise(dur), lo, hi) * np.exp(-t_(dur) / (tau or dur * .22)) * np.minimum(1, t_(dur) / .0004)
        return norm(x)

    def ring(self, modes, dur, attack=.0008):
        t, out = t_(dur), 0
        for f, tau, g in modes: out = out + g * np.exp(-t / tau) * np.sin(2 * np.pi * self.about(f, .012) * t + self.r.uniform(0, 6.28))
        return fade(norm(out * np.minimum(1, t / attack)), .03)

    def scatter(self, grains, dur, count, late=1.6, semis=5, fall=.7):
        """Espalha pedacinhos de outros sons: cacos, terra, folhas, gotas."""
        out = np.zeros(n_(dur) + max(map(len, grains)) * 2 + 8)
        for _ in range(count):
            at = self.r.uniform() ** late * dur
            g = bend(grains[self.r.integers(len(grains))], self.near(semis)) * self.r.uniform(.25, 1) * (1 - fall * at / dur)
            i = n_(at)
            g = g[:len(out) - i]
            out[i:i + len(g)] += g
        return norm(out)

    def room(self, x, size, wet, dark=4500, pre=.008):
        """Um lugar em volta: a cauda do som, com esse tamanho em segundos."""
        t = t_(size)
        tail = lp(hp(self.r.normal(0, 1, len(t)), 120), dark) * np.exp(-t / (size * .22)) * np.minimum(1, t / .004)
        rev = signal.fftconvolve(x, tail)
        rev = np.pad(rev, (n_(pre), 0))
        return mix((x, 0), (norm(rev, np.max(np.abs(x))), wet))


def whoosh_rev(x, dur):
    """O som de tras pra frente, puxando pro impacto."""
    return fade(norm(x[:n_(dur)])[::-1], .004)


# ---------------------------------------------------------------- medir

def _k():
    # BS.1770 a 44,1 kHz: a curva do ouvido usada no radio.
    f0, g, q = 1681.974450955533, 3.999843853973347, .7071752369554196
    k = np.tan(np.pi * f0 / SR); vh = 10 ** (g / 20); vb = vh ** .4996667741545416; a0 = 1 + k / q + k * k
    b = np.array([vh + vb * k / q + k * k, 2 * (k * k - vh), vh - vb * k / q + k * k]) / a0
    a = np.array([1, 2 * (k * k - 1) / a0, (1 - k / q + k * k) / a0])
    f0, q = 38.13547087602444, .5003270373238773
    k = np.tan(np.pi * f0 / SR); d = 1 + k / q + k * k
    return (b, a), (np.array([1., -2, 1]), np.array([1, 2 * (k * k - 1) / d, (1 - k / q + k * k) / d]))


def loud(x, window=.1):
    """O volume que o ouvido sente no trecho mais forte, em dB (LUFS de janela curta)."""
    y = np.atleast_2d(x)
    w = max(1, n_(window))
    p = 0
    for c in y:
        for b, a in _k(): c = signal.lfilter(b, a, c)
        p = p + signal.fftconvolve(c ** 2, np.ones(w) / w)
    return -.691 + 10 * np.log10(np.max(p) + 1e-12)


def limit(x, top=.89):
    """Nada passa do teto, sem estalar: o ganho desce um pouco antes do pico."""
    y = np.atleast_2d(x)
    need = np.minimum(1, top / (np.max(np.abs(y), 0) + 1e-9))
    hold = n_(.004)
    from scipy.ndimage import minimum_filter1d, uniform_filter1d
    g = uniform_filter1d(minimum_filter1d(need, hold * 2 + 1), hold)
    out = np.clip(y * g, -top, top)
    return out if np.ndim(x) > 1 else out[0]


def finish(x, loudness, window=.1, top=.89):
    """Mesmo volume sentido pedido, sem passar do teto."""
    y = np.atleast_2d(x)
    y = np.stack([hp(c, 24, 2) for c in y])
    for _ in range(3): y = limit(y * db(np.clip(loudness - loud(y, window), -60, 30)), top)
    end = np.where(np.max(np.abs(y), 0) > db(-62))[0]
    y = y[:, :min(y.shape[1], end[-1] + n_(.02))] if len(end) else y
    y = np.stack([fade(c, min(.05, y.shape[1] / SR / 4)) for c in y])
    return y if np.ndim(x) > 1 else y[0]


def measure(x):
    m = x if np.ndim(x) == 1 else x.mean(0)
    s = np.abs(np.fft.rfft(m * np.hanning(len(m)))) ** 2 + 1e-15
    f = np.fft.rfftfreq(len(m), 1 / SR)
    e = np.sqrt(signal.fftconvolve(m ** 2, np.ones(221) / 221, 'same').clip(0))
    top = int(e.argmax())
    start = int(np.argmax(e > e[top] * .1))
    share = lambda lo, hi: float(s[(f >= lo) & (f < hi)].sum() / s.sum())
    return dict(seg=round(len(m) / SR, 2), lufs=round(loud(x), 1), pico=round(float(20 * np.log10(np.max(np.abs(x)) + 1e-9)), 1),
                ataque_ms=round((top - start) / SR * 1000), grave=round(share(0, 150), 2), caixinha=round(loud(hp(m, 250, 4)) - loud(m), 1),
                brilho=round(share(4000, 20000), 2), centro=int((s * f).sum() / s.sum()))
