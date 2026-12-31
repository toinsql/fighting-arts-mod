"""Draws the effect atlas, the noise sheet and the colour ramps of the combat effects.

    python3 tools/art/fx_art.py

Atlas channels: R shade (position on the ramp), G light (how much of the pixel glows), B order in which it dissolves,
A coverage. Colour comes from ramps.png at draw time, so one drawing serves every style.
"""
import math, os
import numpy as np
from PIL import Image
from scipy.ndimage import gaussian_filter, binary_erosion, distance_transform_edt, map_coordinates

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, '../../src/main/resources/assets/fightingarts/textures/fx/')
JAVA = os.path.join(HERE, '../../src/main/java/fightingarts/client/fx/Cell.java')
RAMP = os.path.join(HERE, '../../src/main/java/fightingarts/client/fx/Ramp.java')
os.makedirs(OUT, exist_ok=True)
os.makedirs(os.path.dirname(JAVA), exist_ok=True)
TAU = math.tau


def noise(n, scale, seed, octaves=4):
    r = np.random.default_rng(seed)
    out = np.zeros((n, n))
    amp = 1
    for o in range(octaves):
        s = scale / 2 ** o
        if s < .3:
            break
        f = gaussian_filter(r.standard_normal((n, n)), s, mode='wrap')
        out += amp * f / f.std()
        amp *= .55
    # Rank based, so that every threshold keeps the same share of pixels.
    order = out.ravel().argsort().argsort().reshape(n, n)
    return order / (n * n - 1)


def grid(n, m=None):
    m = m or n
    y, x = np.mgrid[0:m, 0:n]
    return (x + .5) / n * 2 - 1, (y + .5) / m * 2 - 1


def sstep(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def cell(shade, cover, light=0., order=None, seed=0, n=None):
    h, w = cover.shape
    if order is None:
        order = noise(max(h, w), 2.6, 900 + seed, 3)[:h, :w]
    a = np.zeros((h, w, 4))
    a[..., 0] = np.clip(shade, 0, 1)
    a[..., 1] = np.clip(light, 0, 1) * np.ones((h, w))
    a[..., 2] = np.clip(order * .94 + .03, 0, 1)
    a[..., 3] = np.clip(cover, 0, 1)
    a[cover <= .02] = 0
    return a


# ---------------------------------------------------------------- smoke and dust
def puff(n, t, seed, blobs=9, flat=False, rise=.0):
    """A cartoon puff: overlapping lit balls that swell, drift apart and open up from the inside."""
    r = np.random.default_rng(seed)
    x, y = grid(n)
    x = x * 1.06
    y = y * 1.06
    grow = 1 - (1 - t) ** 2.4
    height = np.full((n, n), -9.)
    shade = np.zeros((n, n))
    for i in range(blobs):
        a = i * 2.39996 + r.uniform(-.4, .4)
        d = (0 if i == 0 else math.sqrt(i / blobs)) * (.20 + .46 * grow)
        rad = (.50 if i == 0 else r.uniform(.24, .40)) * (.62 + .55 * grow) * (1 - .55 * max(0, t - .45) / .55)
        cx, cy = math.cos(a) * d, math.sin(a) * d * (.42 if flat else .92) - rise * t
        if flat:
            cx *= 1.25
            cy = cy * .8 + .40 - rad * .45
        q = 1 - ((x - cx) ** 2 + (y - cy) ** 2) / rad ** 2
        z = np.sqrt(np.clip(q, 0, 1)) * rad + r.uniform(0, .10)
        nx, ny = (x - cx) / rad, (y - cy) / rad
        lam = np.clip(.52 - .42 * nx * .7 - .62 * ny + .10 * np.sqrt(np.clip(q, 0, 1)), 0, 1)
        m = (q > 0) & (z > height)
        height[m] = z[m]
        shade[m] = lam[m]
    cover = height > -5
    if flat:
        cover &= y < .86
    nz = noise(n, 2.4, seed + 77, 3)
    hole = sstep(.42, 1.0, t)
    dist = distance_transform_edt(np.pad(cover, 1))[1:-1, 1:-1] / (n / 2)
    edge = nz * .75 + np.clip(dist * .9, 0, .5)
    cover &= edge > hole * 1.12
    rim = cover & ~binary_erosion(cover, iterations=1)
    s = .22 + .62 * shade
    s[rim & (y > -.1)] -= .14
    return cell(np.round(s * 7) / 7, cover.astype(float), 0, nz * .7 + .3 * np.clip(dist, 0, 1), seed)


# ---------------------------------------------------------------- fire
def flame(n, t, seed):
    x, y = grid(n)
    v = 1 - (y * .5 + .5)  # 0 at the foot
    nz = np.tile(noise(n, 3.2, seed, 3), (2, 1))
    fine = np.tile(noise(n, 1.4, seed + 5, 2), (2, 1))
    s = int(t * n)
    a = nz[s:s + n]
    b = fine[(2 * s) % n:(2 * s) % n + n]
    sway = .16 * np.sin(v * 4.2 - t * TAU) * v
    w = (.86 * np.sqrt(np.clip(v * 3.6, 0, 1)) * (1 - v) ** .80 + .02)
    d = 1 - np.abs(x - sway) / np.maximum(w, .03)
    f = d + (a - .5) * (.45 + 1.35 * v) + (b - .5) * .30
    cover = (f > .10) & (v < .97) & (v > .015)
    heat = np.clip(f * .72 + .12 - v * .42, 0, 1)
    return cell(.32 + np.round(heat * 6) / 6 * .68, cover.astype(float), .75, a, seed)


# ---------------------------------------------------------------- hits
def burst(n, k, seed, points=7, heavy=False):
    """A star for two frames, then a broken ring with a glint, then dashes."""
    r = np.random.default_rng(seed)
    x, y = grid(n)
    rad = np.hypot(x, y)
    ang = np.arctan2(y, x)
    out = np.zeros((n, n))
    shade = np.zeros((n, n))
    spikes = np.sort(r.uniform(0, TAU, points) * .25 + np.arange(points) * TAU / points)
    reach = r.uniform(.62, 1, points)
    if k < 2:
        for p, q in zip(spikes, reach):
            d = np.abs((ang - p + math.pi) % TAU - math.pi)
            tip = q * (.80 if k == 0 else .98)
            wide = .34 if k == 0 else .22
            out = np.maximum(out, (rad < tip * np.clip(1 - d / wide, 0, 1)).astype(float))
        out = np.maximum(out, (rad < (.40 if k == 0 else .34)).astype(float))
        dist = distance_transform_edt(np.pad(out, 1))[1:-1, 1:-1] / n
        shade = .55 + np.clip(dist * 11, 0, .45)
    else:
        q = (k - 2) / 5
        R = .44 + .44 * (1 - (1 - q) ** 2)
        w = .105 * (1 - q) ** .8 + .022
        ring = np.abs(rad - R - .03 * np.sin(ang * 9 + seed)) < w
        gate = np.zeros((n, n))
        for p, l in zip(spikes, r.uniform(.5, 1, points)):
            d = np.abs((ang - p + math.pi) % TAU - math.pi)
            gate = np.maximum(gate, (d < (.60 - .52 * q) * l).astype(float))
        out = ring * gate
        shade = .70 - .26 * q + .22 * (rad > R) * (1 - q)
        # Straight flecks that keep flying out.
        for p, l in zip(spikes + .4, r.uniform(.4, 1, points)):
            d = np.abs((ang - p + math.pi) % TAU - math.pi) * rad
            seg = (d < .045 * (1 - q) + .012) & (rad > R * .74 + .20 * l) & (rad < R * .74 + .20 * l + .30 * (1 - q))
            out = np.maximum(out, seg)
        if k < 4:
            # A thin glint that shrinks. Thick arms would read as a plus sign.
            t = spikes[0]
            u, v = x * math.cos(t) + y * math.sin(t), y * math.cos(t) - x * math.sin(t)
            q = (.74 if heavy else .62) if k == 2 else .34
            c = np.abs(u) ** .45 + np.abs(v) ** .45 < q ** .45
            out = np.maximum(out, c)
            shade = np.where(c, 1, shade)
    return cell(shade, out, 1, None, seed)


def twinkle(n, k):
    x, y = grid(n)
    q = [.45, .8, 1, .8, .5, .25][k]
    a = np.abs(x) ** .52 + np.abs(y) ** .52 < q ** .52 * .97
    d = (np.abs(x) + np.abs(y)) < .30 * q
    return cell(np.where(d, 1, .74), (a | d).astype(float), 1, None, 3)


# ---------------------------------------------------------------- water
def splash(n, k, seed):
    r = np.random.default_rng(seed)
    x, y = grid(n)
    t = (k + .5) / 8
    rise = math.sin(min(1, t * 1.15) * math.pi) * .95 + .05
    cover = np.zeros((n, n), bool)
    shade = np.zeros((n, n))
    for i in range(6):
        a = (i + .5) / 6 * 2 - 1 + r.uniform(-.06, .06)
        h = rise * (1.36 - .60 * abs(a)) * r.uniform(.66, 1.05)
        bx = a * (.40 + .46 * t)
        w = .27 * (1 - t * .50)
        v = (.92 - y) / max(.08, h)
        vv = np.clip(v, 0, 1)
        cx = bx + a * .34 * vv ** 2
        m = (v > 0) & (v < 1) & (np.abs(x - cx) < w * (1 - vv ** 1.3) ** .8 + .012)
        s = .40 + .34 * vv + .26 * ((x - cx) * np.sign(a) > w * (1 - vv) * .35)
        new = m & (s > shade)
        shade[new] = s[new]
        cover |= m
        ty = .92 - h * 1.02 - .05
        drop = (x - bx - a * .42) ** 2 + (y - ty - .5 * t * t) ** 2 < (.085 * (1 - t * .5)) ** 2
        cover |= drop
        shade[drop] = 1
    base = (np.abs(y - .88) < .09 * (1 - t) + .02) & (np.abs(x) < .48 + .46 * t)
    cover |= base
    shade[base] = np.maximum(shade[base], .82)
    nz = noise(n, 2.2, seed + 3, 3)
    cover &= nz > sstep(.55, 1.05, t)
    rim = cover & ~binary_erosion(cover)
    shade[rim] = np.minimum(1, shade[rim] + .22)
    return cell(np.round(shade * 6) / 6, cover.astype(float), .25, nz, seed)


def drop(n, k):
    x, y = grid(n)
    s = [1, .86, .92, .78][k]
    yy = y / s + .1
    w = np.where(yy < .1, .52 * np.clip((yy + .95) / 1.05, 0, 1) ** 1.25, .52 * np.sqrt(np.clip(1 - ((yy - .1) / .66) ** 2, 0, 1)))
    m = np.abs(x) < w
    hi = (x + .17) ** 2 + (yy - .12) ** 2 < .035
    lo = m & (x * .7 + yy > .48)
    return cell(np.where(hi, 1, np.where(lo, .34, .62)), m.astype(float), .3, None, 5)


# ---------------------------------------------------------------- small solids
def rot(x, y, a):
    c, s = math.cos(a), math.sin(a)
    return x * c + y * s, y * c - x * s


def leaf(n, k):
    x, y = grid(n)
    x, y = rot(x, y, .6 + k * TAU / 8)
    sq = [1, .72, .34, .72, 1, .72, .34, .72][k]
    y = y / sq
    w = .46 * np.clip(1 - x * x / .86, 0, 1) ** 1.15 * (1 - .22 * x)
    m = np.abs(y) < w
    vein = np.abs(y) < .07 / sq
    side = (np.abs((np.abs(y) * 1.4 - x * 1.0) % .42 - .21) < .045) & m
    s = np.where(vein, .95, np.where(y < 0, .70, .48)) - .12 * side
    return cell(s, m.astype(float), 0, None, 7)


def petal(n, k):
    x, y = grid(n)
    x, y = rot(x, y, k * TAU / 8)
    sq = [1, .7, .32, .7, 1, .7, .32, .7][k]
    y = y / sq
    m = (x * x / .62 + y * y / .30 < 1) & ~((x > .56) & (np.abs(y) < (x - .56) * 1.6))
    s = .92 - .46 * np.clip((x + .8) / 1.6, 0, 1) - .10 * (y > .12)
    return cell(np.round(s * 7) / 7, m.astype(float), 0, None, 8)


def feather(n, k):
    x, y = grid(n)
    x, y = rot(x, y, .5 + k * TAU / 8)
    c = .18 * np.sin((x + .2) * 1.7)
    d = y - c
    sq = [1, .8, .45, .8, 1, .8, .45, .8][k]
    w = .30 * sq * np.clip(1 - ((x - .05) / .88) ** 2, 0, 1) ** .7
    m = (np.abs(d) < w) & ~((np.abs((x * 3.1 + np.abs(d) * 2.4) % 1 - .5) < .07) & (np.abs(d) > w * .45))
    quill = (np.abs(d) < .045) & (x > -.96) & (x < .84)
    s = np.where(quill, .55, np.where(d < 0, .98, .80))
    return cell(s, (m | quill).astype(float), .25, None, 9)


def shard(n, k):
    r = np.random.default_rng(40 + k)
    x, y = grid(n)
    pts = [(math.cos(a) * q, math.sin(a) * q) for a, q in zip(np.sort(r.uniform(0, TAU, 3)) * .3 + np.array([0, 2.2, 4.1]) + k, (.95, .62, .78))]
    m = np.ones((n, n), bool)
    for i in range(3):
        (ax, ay), (bx, by) = pts[i], pts[(i + 1) % 3]
        m &= (bx - ax) * (y - ay) - (by - ay) * (x - ax) > 0
    gx, gy = sum(p[0] for p in pts) / 3, sum(p[1] for p in pts) / 3
    e = distance_transform_edt(np.pad(m, 1))[1:-1, 1:-1]
    s = np.where((x - gx) * .6 - (y - gy) > 0, .82, .50)
    return cell(np.where(e <= 1, 1, s), m.astype(float), .6, None, 10 + k)


def rock(n, k):
    r = np.random.default_rng(60 + k)
    x, y = grid(n)
    a = np.arctan2(y, x)
    c = np.sort(r.uniform(0, TAU, 7))
    R = np.interp(a % TAU, np.r_[c[-1] - TAU, c, c[0] + TAU], (lambda q: np.r_[q[-1], q, q[0]])(r.uniform(.55, .88, 7)))
    m = np.hypot(x, y) < R
    s = np.select([(y < -.12) & (x < .3 - y * .4), (x > .22)], [.80, .34], .56)
    g = noise(n, 1.1, 60 + k, 2)
    return cell(s + (g - .5) * .16, m.astype(float), 0, None, 11 + k)


def thorn(n, k):
    x, y = grid(n)
    x, y = rot(x, y, k * TAU / 4)
    w = .30 * np.clip((x + .92) / 1.8, 0, 1) ** 1.3
    d = y - .30 * (x * x) + .12
    m = (np.abs(d) < w) & (x < .88)
    return cell(np.where(d < 0, .78, .42), m.astype(float), 0, None, 13)


# ---------------------------------------------------------------- ground
def line(acc, a, b, w0, w1, n):
    x, y = grid(n)
    ax, ay = a
    dx, dy = b[0] - ax, b[1] - ay
    L = dx * dx + dy * dy + 1e-9
    t = np.clip(((x - ax) * dx + (y - ay) * dy) / L, 0, 1)
    d = np.hypot(x - ax - t * dx, y - ay - t * dy)
    np.maximum(acc, np.clip(1 - d / (w0 + (w1 - w0) * t), 0, 1), out=acc)


def cracks(n, seed, arms):
    r = np.random.default_rng(seed)
    acc = np.zeros((n, n))
    order = np.zeros((n, n))
    for i in range(arms):
        a = i * TAU / arms + r.uniform(-.25, .25)
        p = (math.cos(a) * .04, math.sin(a) * .04)
        w = r.uniform(.050, .075)
        steps = r.integers(5, 8)
        for s in range(steps):
            a += r.uniform(-.55, .55)
            l = r.uniform(.10, .19)
            q = (p[0] + math.cos(a) * l, p[1] + math.sin(a) * l)
            line(acc, p, q, w, w * .78, n)
            if r.random() < .55:
                b = a + r.choice([-1, 1]) * r.uniform(.6, 1.1)
                e = (q[0] + math.cos(b) * l * .9, q[1] + math.sin(b) * l * .9)
                line(acc, q, e, w * .55, .012, n)
            p = q
            w *= .78
    x, y = grid(n)
    rad = np.hypot(x, y)
    m = (acc > .12) & (rad < .98)
    lip = np.roll(np.roll(m, 1, 0), 1, 1) & ~m
    chips = (noise(n, 1.6, seed + 9, 2) > .93) & (rad < .8)
    s = np.where(acc > .55, .02, .16)
    s = np.where(lip, .72, np.where(m, s, .5))
    return cell(s, (m * 1. + lip * .55 + chips * .6 * ~m).clip(0, 1), np.where(acc > .5, 1, 0) * m, 1 - rad * .75 - .2 * noise(n, 3, seed, 2), seed)


def splat(n, seed):
    """Ink or blood: a blob with thrown arms and drops."""
    r = np.random.default_rng(seed)
    x, y = grid(n)
    f = np.zeros((n, n))
    for i in range(34):
        a = r.uniform(0, TAU)
        d = abs(r.normal(0, .26))
        q = r.uniform(.05, .22) * (1 - d)
        f += np.clip(1 - ((x - math.cos(a) * d) ** 2 + (y - math.sin(a) * d) ** 2) / max(q, .02) ** 2, 0, 1) ** 2
    for i in range(11):
        a = r.uniform(0, TAU)
        l = r.uniform(.5, .92)
        for s in np.linspace(.2, 1, 14):
            q = .055 * (1 - s) + .014 + (.04 if s == 1 else 0)
            f += np.clip(1 - ((x - math.cos(a) * l * s) ** 2 + (y - math.sin(a) * l * s) ** 2) / q ** 2, 0, 1)
    m = f > .22
    d = distance_transform_edt(m) / n
    rad = np.hypot(x, y)
    return cell(np.where(d < .014, .22, np.where(f > 1.6, .62, .42)), m.astype(float), 0, 1 - rad, seed)


def ring_marks(acc, r0, r1, count, phase, wide, x, y):
    ang = np.arctan2(y, x)
    rad = np.hypot(x, y)
    d = np.abs(((ang + phase) * count / TAU) % 1 - .5) * TAU / count * rad
    return np.maximum(acc, ((d < wide) & (rad > r0) & (rad < r1)).astype(float))


def circle(acc, r, w, x, y):
    return np.maximum(acc, (np.abs(np.hypot(x, y) - r) < w).astype(float))


def seal(kind, n=128):
    x, y = grid(n)
    rad = np.hypot(x, y)
    ang = np.arctan2(y, x)
    a = np.zeros((n, n))
    p = 1.35 / n
    if kind == 'blades':          # three crescents turning around a tsuba
        a = circle(a, .95, p, x, y)
        a = circle(a, .88, p * .8, x, y)
        a = ring_marks(a, .88, .95, 36, 0, .010, x, y)
        for i in range(3):
            q = i * TAU / 3
            cx, cy = math.cos(q) * .30, math.sin(q) * .30
            c1 = np.hypot(x - cx, y - cy) < .50
            c2 = np.hypot(x - cx * .55 - math.cos(q + 1.2) * .13, y - cy * .55 - math.sin(q + 1.2) * .13) < .49
            a = np.maximum(a, (c1 & ~c2).astype(float))
        a = np.maximum(a, (rad < .10).astype(float) - (rad < .055))
        a = circle(a, .19, p, x, y)
    elif kind == 'roots':         # tangled roots around a hollow
        r = np.random.default_rng(3)
        for i in range(9):
            q = i * TAU / 9
            prev = None
            for s in np.linspace(.22, .96, 16):
                w = q + .55 * math.sin(s * 7 + i * 1.7) * s
                c = (math.cos(w) * s, math.sin(w) * s)
                if prev:
                    line(a, prev, c, .078 * (1.12 - s), .072 * (1.07 - s) + .010, n)
                    if r.random() < .38:
                        v = w + r.choice([-1, 1]) * .42
                        line(a, c, (c[0] + math.cos(v) * .11, c[1] + math.sin(v) * .13), .034, .008, n)
                prev = c
        a = (a > .2).astype(float)
        a = circle(a, .24, p * 1.2, x, y)
    elif kind == 'eye':           # a winged eye inside a double halo
        a = circle(a, .95, p, x, y)
        a = circle(a, .80, p, x, y)
        a = ring_marks(a, .80, .87, 24, 0, .012, x, y)
        a = ring_marks(a, .87, .95, 12, .13, .016, x, y)
        lid = (np.abs(y) < .30 * np.clip(1 - (x / .56) ** 2, 0, 1)) & ~(np.abs(y) < .245 * np.clip(1 - (x / .52) ** 2, 0, 1))
        a = np.maximum(a, lid)
        a = np.maximum(a, ((rad < .17) & (rad > .10)) | (rad < .05))
        for i in range(8):
            q = i * TAU / 8 + TAU / 16
            u, v = rot(x, y, q)
            a = np.maximum(a, (np.abs(v) < .028 * np.clip(1 - np.abs(u - .60) / .16, 0, 1)).astype(float))
    elif kind == 'tide':          # eight trigrams around two waves
        a = circle(a, .95, p, x, y)
        a = circle(a, .62, p * 1.3, x, y)
        bits = [7, 3, 5, 1, 6, 2, 4, 0]
        for i in range(8):
            u, v = rot(x, y, i * TAU / 8)
            for b in range(3):
                bar = (np.abs(u - .69 - b * .085) < .024) & (np.abs(v) < .155)
                if not bits[i] >> b & 1:
                    bar &= np.abs(v) > .030
                a = np.maximum(a, bar)
        th = ang - rad * 0
        s = np.where(y > 0, (x + .28) ** 2 + y ** 2 > .28 ** 2, (x - .28) ** 2 + y ** 2 < .28 ** 2)
        side = np.where(y > 0, ~((x - .28) ** 2 + y ** 2 < .28 ** 2) & (x < 9), 0).astype(bool)
        yin = ((y > 0) | ((x - .28) ** 2 + y ** 2 < .28 ** 2)) & ~((x + .28) ** 2 + y ** 2 < .28 ** 2)
        yin &= rad < .57
        yin &= ~((x - .28) ** 2 + y ** 2 < .075 ** 2)
        a = np.maximum(a, yin | ((x + .28) ** 2 + y ** 2 < .075 ** 2))
    elif kind == 'compass':       # leaves on a compass rose
        a = circle(a, .95, p, x, y)
        a = circle(a, .60, p, x, y)
        a = ring_marks(a, .90, .95, 48, 0, .008, x, y)
        for i in range(8):
            u, v = rot(x, y, i * TAU / 8)
            big = i % 2 == 0
            c, l, w = (.52, .36, .115) if big else (.68, .18, .070)
            m = np.abs(v) < w * np.clip(1 - ((u - c) / l) ** 2, 0, 1)
            m &= ~((np.abs(v) < .012) & (u > c - l * .7))
            a = np.maximum(a, m)
        a = circle(a, .13, p, x, y)
        a = np.maximum(a, (np.abs(x) + np.abs(y) < .07).astype(float))
    elif kind == 'stave':         # five lines bent into a circle, with notes that walk on them
        for i in range(5):
            a = circle(a, .52 + i * .095, p * .62, x, y)
        a = circle(a, .97, p * 1.1, x, y)
        a = ring_marks(a, .52, .90, 4, 0, .010, x, y)
        for i, step in enumerate((1, 3, 0, 4, 2, 3, 1, 2)):
            q = (i + .5) * TAU / 8
            r0 = .52 + step * .095
            u, v = rot(x, y, q)
            head = ((u - r0) / .048) ** 2 + (v / .062) ** 2 < 1
            stem = (np.abs(v - .054) < .010) & (u > r0) & (u < r0 + .22)
            flag = (np.abs(v - .054 - (r0 + .22 - u) * .9) < .018) & (u > r0 + .12) & (u < r0 + .22)
            a = np.maximum(a, head | stem | flag)
        for i in range(12):           # a small rose of blades in the middle
            u, v = rot(x, y, i * TAU / 12)
            c, l, w = (.36, .06, .016) if i % 3 else (.36, .11, .024)
            a = np.maximum(a, np.abs(v) < w * np.clip(1 - ((u - c) / l) ** 2, 0, 1))
    elif kind == 'draw':          # the shapes that cut: a triangle, a square and a hexagon around a blade, with strokes of ink
        a = circle(a, .965, p, x, y)
        a = circle(a, .925, p * 2.6, x, y)
        a = circle(a, .735, p * 1.2, x, y)
        a = ring_marks(a, .895, .925, 72, 0, .005, x, y)
        r = np.random.default_rng(21)
        for i in range(16):           # letters nobody can read, four strokes to each
            u, v = rot(x, y, i * TAU / 16)
            u = u - .815
            for _ in range(4):
                h = r.random() < .5
                c0, c1, half = r.uniform(-.045, .045), r.uniform(-.055, .055), r.uniform(.03, .062)
                bar = (np.abs(u - c0) < .0085) & (np.abs(v - c1 * .4) < half) if h else (np.abs(v - c1) < .0085) & (np.abs(u - c0 * .4) < half * .8)
                a = np.maximum(a, bar)
        for sides, big, turn_ in ((3, .72, .5), (4, .72, .25), (6, .60, 0)):
            for i in range(sides):
                q = (i + turn_) * TAU / sides
                u, v = rot(x, y, q)
                ap = big * math.cos(math.pi / sides)
                a = np.maximum(a, (np.abs(u - ap) < p * 1.25) & (np.abs(v) < big * math.sin(math.pi / sides)))
        a = circle(a, .30, p * 2, x, y)
        u, v = rot(x, y, -math.pi / 4)
        a = np.maximum(a, np.abs(v) < .026 * np.clip(1 - (u / .72) ** 4, 0, 1))
        a = np.maximum(a, np.abs(u) < .016 * np.clip(1 - np.abs(v) / .24, 0, 1))
    a = (a > .3).astype(float)
    order = (ang + math.pi) / TAU * .8 + .2 * noise(n, 3, 12, 2)
    return cell(.80 + .2 * (rad < .3), a, 1, order, 1)


def moon(n):
    x, y = grid(n)
    d = np.hypot(x, y)
    g = noise(n, 6, 21, 4)
    s = .70 + (g - .5) * .5
    for i, (cx, cy, q) in enumerate([(-.3, -.35, .2), (.35, -.1, .26), (-.12, .36, .17), (.42, .5, .12), (-.58, .1, .11), (.05, -.62, .1)]):
        e = np.hypot(x - cx, y - cy)
        s = np.where(e < q, s - .20, s)
        s = np.where((np.abs(e - q) < .03) & (x - cx + y - cy < 0), s + .18, s)
    return cell(np.round(s * 7) / 7, (d < .95).astype(float), .6, None, 1)


def glow(n):
    x, y = grid(n)
    r = np.hypot(x, y)
    a = np.clip(1 - r, 0, 1) ** 2
    lv = np.floor(a * 7 + .35) / 7
    return cell(.35 + .65 * lv, lv, 1, None, 1)


def slashmark(n, seed):
    """One cut across the body: a bright spindle with a rough underside."""
    x, y = grid(n)
    u, v = rot(x, y, -.72)
    g = noise(n, 2, seed, 3)
    w = .135 * np.clip(1 - u * u, 0, 1) ** 1.2
    m = (v < w * .55) & (v > -w - (g - .4) * .10 * np.clip(1 - u * u, 0, 1))
    core = np.abs(v) < w * .42
    return cell(np.where(core, 1, .55), m.astype(float), 1, np.abs(u) * .7 + .3 * g, seed)


def snow(n, k):
    x, y = grid(n)
    rad = np.hypot(x, y)
    a = np.zeros((n, n), bool)
    for i in range(3):
        u, v = rot(x, y, i * math.pi / 3 + k * .2)
        a |= (np.abs(v) < .07) & (np.abs(u) < .9)
        for s in (-1, 1):
            for q in (.42, .66):
                uu, vv = u - s * q, v
                a |= (np.abs(np.abs(vv) - np.maximum(0, s * uu)) < .06) & (s * uu > 0) & (s * uu < .2)
    a |= rad < .14
    return cell(np.where(rad < .3, 1, .8), a.astype(float), .8, None, 1)


def note(k, n=32):
    """Quaver, two beamed quavers, crotchet and a sharp, drawn in whole pixels."""
    a = np.zeros((n, n))
    y, x = np.mgrid[0:n, 0:n]

    def head(cx, cy):
        return ((x - cx) * .92 + (y - cy) * .38) ** 2 / 20 + ((y - cy) * .92 - (x - cx) * .38) ** 2 / 9.5 < 1

    if k == 0:
        a[head(11, 25) | ((x >= 14) & (x <= 15) & (y > 3) & (y < 25))] = 1
        a[(x >= 16) & (x < 24) & (np.abs(y - 5 - (x - 16) * .95) < 2.4) & (y > 3)] = 1
        a[(x >= 21) & (x < 24) & (y > 10) & (y < 17)] = 1
    elif k == 1:
        for cx in (7, 21):
            a[head(cx, 25) | ((x >= cx + 3) & (x <= cx + 4) & (y > 5) & (y < 25))] = 1
        a[(x >= 10) & (x <= 25) & (y >= 4) & (y < 9)] = 1
    elif k == 2:
        a[head(13, 24) | ((x >= 16) & (x <= 17) & (y > 3) & (y < 24))] = 1
    else:
        for c in (11, 19):
            a[(np.abs(x - c) < 1.2) & (y > 4) & (y < 28)] = 1
            a[(np.abs(y - c - 1 + (x - 15) * .22) < 1.9) & (x > 5) & (x < 26)] = 1
    core = binary_erosion(a > 0, iterations=1)
    shell = np.pad(a, 1)
    wide = np.maximum.reduce([shell[1:-1, 1:-1], shell[:-2, 1:-1], shell[2:, 1:-1], shell[1:-1, :-2], shell[1:-1, 2:]])
    return cell(np.where(core, 1.0, np.where(a > 0, .82, .22)), wide, np.where(a > 0, 1., .2), None, 20 + k)


# ---------------------------------------------------------------- packing
SHEET = 1024
sheet = np.zeros((SHEET, SHEET, 4))
cells = []
cur = [0, 0, 0]


def put(name, frames, loop=False):
    n = frames[0].shape[0]
    if cur[0] + n * len(frames) > SHEET:
        cur[0] = 0
        cur[1] += cur[2]
        cur[2] = 0
    x, y = cur[0], cur[1]
    for i, f in enumerate(frames):
        sheet[y:y + n, x + i * n:x + i * n + n] = f
    cells.append((name, x, y, n, len(frames)))
    cur[0] += n * len(frames)
    cur[2] = max(cur[2], n)


def build():
    for v in range(4):
        put('PUFF_%d' % v, [puff(48, (i + .35) / 8, 11 + v * 7) for i in range(8)])
    for v in range(2):
        put('DUST_%d' % v, [puff(48, (i + .35) / 8, 51 + v * 7, 10, True) for i in range(8)])
    put('FLAME_0', [flame(48, i / 8, 5) for i in range(8)])
    put('FLAME_1', [flame(48, i / 8, 9) for i in range(8)])
    put('SPLASH_0', [splash(48, i, 4) for i in range(8)])
    put('SPLASH_1', [splash(48, i, 8) for i in range(8)])
    put('BURST_0', [burst(64, i, 2, 7) for i in range(8)])
    put('BURST_1', [burst(64, i, 5, 9) for i in range(8)])
    put('BURST_BIG', [burst(96, i, 8, 11, True) for i in range(8)])
    put('LEAF', [leaf(16, i) for i in range(8)])
    put('PETAL', [petal(16, i) for i in range(8)])
    put('FEATHER', [feather(32, i) for i in range(8)])
    put('SHARD', [shard(16, i) for i in range(4)])
    put('ROCK', [rock(16, i) for i in range(4)])
    put('THORN', [thorn(16, i) for i in range(4)])
    put('DROP', [drop(16, i) for i in range(4)])
    put('TWINKLE', [twinkle(32, i) for i in range(6)])
    put('SNOW', [snow(16, i) for i in range(2)])
    put('GLOW', [glow(32)])
    put('CUT', [slashmark(64, s) for s in (3, 4)])
    put('SPLAT', [splat(64, s) for s in (2, 6, 9)])
    put('CRACK_0', [cracks(128, 5, 7)])
    put('CRACK_1', [cracks(128, 14, 9)])
    put('MOON', [moon(128)])
    for k in ('blades', 'roots', 'eye', 'tide', 'compass'):
        put('SEAL_' + k.upper(), [seal(k)])
    put('SEAL_STAVE', [seal('stave')])
    put('NOTE', [note(i) for i in range(4)])
    put('SEAL_DRAW', [seal('draw', 256)])


def noises(n=256):
    a = noise(n, 14, 1, 5)
    # Cell borders, for foam, bark and cracked light.
    r = np.random.default_rng(8)
    pts = r.uniform(0, n, (120, 2))
    all_ = np.concatenate([pts + (dx * n, dy * n) for dx in (-1, 0, 1) for dy in (-1, 0, 1)])
    y, x = np.mgrid[0:n, 0:n]
    wx = (noise(n, 10, 31, 3) - .5) * 26
    wy = (noise(n, 10, 32, 3) - .5) * 26
    from scipy.spatial import cKDTree
    d, _ = cKDTree(all_).query(np.stack([x + wx, y + wy], -1), k=2)
    e = d[..., 1] - d[..., 0]
    b = 1 - np.clip(e / 11, 0, 1)
    # Long bristles, for the wake of a blade.
    c = r.standard_normal((n, n))
    c = gaussian_filter(c, (.55, 30), mode='wrap')
    c = c / c.std() + .6 * (lambda q: q / q.std())(gaussian_filter(r.standard_normal((n, n)), (2.4, 46), mode='wrap'))
    c = c.ravel().argsort().argsort().reshape(n, n) / (n * n - 1)
    f = noise(n, 3, 17, 3)
    return np.stack([a, b, c, f], -1)


# Dark outline, deep, body, light, heart. The bands are hard, as in a painted cel.
RAMPS = dict(
    WIND='04261c 0b6b46 2fcf7c a6ff9a f7fff0',
    LIME='14290a 3f7a17 8fdc3f dcff8a fbffe6',
    MOON='12082e 3b1f7d 8a54e0 d9b6ff ffffff',
    DRAGON='3a0508 8f1218 e22b2b ff7d62 fff0dc',
    STORM='031f2a 0d5f6e 31d0b4 b8ffe0 ffffff',
    RUST='1c0b08 6a2415 c4552c ffb273 fff1d6',
    BLOOD='1a0306 5a0a14 a5162a ef4a4e ffd0c0',
    MOSS='10160a 33431c 6f8a3a b7cf74 f1ffd0',
    ROT='11130f 2f3a27 5b6b48 93a27a d6dcc0',
    SOUL='06221e 12695c 47cfae b0ffe2 ffffff',
    BARK='160d08 3c2516 6d4627 a87a46 e0bd84',
    PEARL='1b1a33 5a5c92 a9b0e6 e3e8ff ffffff',
    INK='05050a 14131f 2d2b44 6b68a0 f2f0ff',
    VOLT='14184a 3a4fd0 7fa8ff d6e8ff ffffff',
    HOLY='4a3a5e 9a86c8 dcd2ff fff6e0 ffffff',
    WATER='0a1c4a 1452ae 2aa6ea 9beaff ffffff',
    FOAM='1c4f8c 4aa0dc a5e2fb e4fbff ffffff',
    AIR='7f97a8 b7c9d3 dfeaee f6fbfb ffffff',
    JADE='05303a 0c7f86 2fd6c4 a9fff0 ffffff',
    LEAFY='0d2a18 2a7a3f 7cd35a d3f58a ffffe6',
    GOLD='3a1c06 a35a12 f2a92c ffe27a fffbe2',
    FIRE='3a0a06 b52a0c ff7a1c ffd04a fffbe0',
    ICE='0d2b66 2f7fd6 7fd0ff d5f6ff ffffff',
    BREEZE='1f5a4c 58b896 a8f0cc e4ffee ffffff',
    THUNDER='220a4a 6a2bd0 b17bff ead2ff ffffff',
    BLAST='2b1712 8a3a1c f5873a ffd98a ffffff',
    WEB='4a4238 8c8272 cbbfa8 f0e8d6 ffffff',
    SMOKE='2f2d33 55525c 86838e b8b6be e6e5ea',
    DUSTY='4a3b2c 7a6550 a8937a d0c0a6 f0e6d2',
    SOOT='0c0b0e 1e1c22 37343d 5a5662 8c8894',
    STEAM='8a97a6 b4c0cb d8e1e8 f1f5f8 ffffff',
    STEEL='2a3040 5a667c 9fb0c6 e0ebf6 ffffff',
    SPARK='7a3208 f0901c ffd45a fff6c4 ffffff',
    GUARD='0e2a66 2f74dc 86c4ff dcf2ff ffffff',
    PARRY='5a2a04 d98a18 ffd65a fff7cc ffffff',
    FLESH='2c0508 86101c e03038 ff9a72 fff2e0',
    WHITE='9a9aa6 cfcfd8 f2f2f6 ffffff ffffff',
    CRIMSON='1c0207 8c0716 ee1230 ff5a4c fff1e8',
    VOID='010002 0a0308 230812 d3142c ff9a86',
)


def ramps():
    w = 64
    img = np.zeros((64, w, 4), np.uint8)
    names = list(RAMPS)
    pos = [0, .25, .5, .75, 1]
    for i, k in enumerate(names):
        c = np.array([[int(h[j:j + 2], 16) for j in (0, 2, 4)] for h in RAMPS[k].split()], float)
        for x in range(w):
            v = x / (w - 1)
            q = round(v * 10) / 10          # eleven bands
            q = .72 * q + .28 * v           # a hint of the slope between them
            col = [np.interp(q, pos, c[:, ch]) for ch in range(3)]
            img[i, x] = [int(round(z)) for z in col] + [255]
    Image.fromarray(img, 'RGBA').save(OUT + 'ramps.png', optimize=True)
    java = ['package fightingarts.client.fx;', '', '/** Colour ramps of ramps.png, from outline to heart. Written by tools/art/fx_art.py. */', 'public enum Ramp {']
    java += ['    %s(0x%s, 0x%s, 0x%s)%s' % (k, *[RAMPS[k].split()[j] for j in (1, 2, 3)], ';' if i == len(names) - 1 else ',') for i, k in enumerate(names)]
    java += ['', '    public final int deep, body, light;', '', '    Ramp(int deep, int body, int light) {', '        this.deep = deep;', '        this.body = body;', '        this.light = light;', '    }', '}', '']
    open(RAMP, 'w').write('\n'.join(java))


def main():
    build()
    h = cur[1] + cur[2]
    size = 1
    while size < h:
        size *= 2
    img = Image.fromarray((sheet[:size] * 255 + .5).astype(np.uint8), 'RGBA')
    img.save(OUT + 'shapes.png', optimize=True)
    Image.fromarray((noises() * 255 + .5).astype(np.uint8), 'RGBA').save(OUT + 'noise.png', optimize=True)
    ramps()
    java = ['package fightingarts.client.fx;', '', '/** Drawings of shapes.png. Written by tools/art/fx_art.py. */', 'public enum Cell {']
    java += ['    %s(%d, %d, %d, %d)%s' % (*c, ';' if i == len(cells) - 1 else ',') for i, c in enumerate(cells)]
    java += ['', '    static final float WIDTH = %d, HEIGHT = %d;' % (SHEET, size), '    final int x, y, size;', '    public final int frames;', '',
             '    Cell(int x, int y, int size, int frames) {', '        this.x = x;', '        this.y = y;', '        this.size = size;', '        this.frames = frames;', '    }', '}', '']
    open(JAVA, 'w').write('\n'.join(java))
    print('atlas', SHEET, size, len(cells), 'cells')


if __name__ == '__main__':
    main()
