#!/usr/bin/env python3
"""Writes the rig, the timing and every clip of the Esgrima style.

    python3 tools/art/esgrima_anim.py

A pose says where the hands are and where the blade points; the angles of the arms come from that. Legs and the sway of
walking, running and falling are the shared ones of the mod. Axes: x to the right of the fighter, y up, -z ahead,
16 units to a block. The blade of an item runs along -z of its bone and its grip sits on the pivot.
"""
import json
import math
from pathlib import Path
import numpy as np

ROOT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/fightingarts"
FPS = 30
RIG = [
    ("body", None, (0, 12, 0), (0, 0, 0)), ("torso", "body", (0, 12, 0), (0, 0, 0)), ("head", "torso", (0, 24, 0), (0, 0, 0)),
    ("right_arm", "torso", (5, 22, 0), (0, 0, 0)), ("right_item", "right_arm", (6, 13, 0), (0, 0, 0)),
    ("left_arm", "torso", (-5, 22, 0), (0, 0, 0)), ("left_item", "left_arm", (-6, 13, 0), (0, 0, 0)),
    ("waist", "torso", (-4.9, 12.6, -2.2), (204, -9, 0)),
    ("right_leg", "body", (2, 12, 0), (0, 0, 0)), ("left_leg", "body", (-2, 12, 0), (0, 0, 0)),
]
BIND = {n: (p, np.array(o, float), np.array(r, float)) for n, p, o, r in RIG}
TRACK = {"body": "root", "torso": "body"}


def rot(r):
    x, y, z = np.radians(r)
    cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    return np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]) @ np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]) @ np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])


def euler(m):
    y = math.asin(max(-1, min(1, -m[2, 0])))
    if abs(m[2, 0]) > .99999:
        return np.degrees([0, y, math.atan2(-m[0, 1], m[1, 1])])
    return np.degrees([math.atan2(m[2, 1], m[2, 2]), y, math.atan2(m[1, 0], m[0, 0])])


def world(pose):
    """Rotation and pivot of every bone."""
    out = {}
    for name, (parent, origin, base) in BIND.items():
        r, x = pose.get(TRACK.get(name, name), ((0, 0, 0), (0, 0, 0)))
        local, at = rot(base + np.array(r, float)), np.array(x, float)
        if parent is None:
            out[name] = (local, origin + at)
        else:
            pr, pp = out[parent]
            out[name] = (pr @ local, pp + pr @ (origin - BIND[parent][1] + at))
    return out


def unit(v):
    v = np.array(v, float)
    return v / max(1e-9, np.linalg.norm(v))


def frame(ahead, up):
    """Matrix whose -z runs ahead."""
    z = -unit(ahead)
    x = unit(np.cross(up, z)) if np.linalg.norm(np.cross(unit(up), z)) > 1e-3 else unit(np.cross((0, 0, 1), z))
    return np.column_stack([x, np.cross(z, x), z])


def near(e, last):
    """Same angles, on the turn next to the last key, so that a blend never takes the long way."""
    if last is None:
        return np.array(e, float)
    a = np.array(e, float)
    b = np.array([a[0] + 180, 180 - a[1], a[2] + 180])
    best = None
    for c in (a, b):
        c = c - 360 * np.round((c - last) / 360)
        if best is None or np.abs(c - last).sum() < np.abs(best - last).sum():
            best = c
    return best


class P(dict):
    """root, body, head: (rotation, offset). r / l: hand target, sword / sheath: direction. legs: rotation, offset."""

    def __init__(self, **k):
        super().__init__(**k)

    def but(self, **k):
        q = P(**self)
        q.update(k)
        return q


UP = (0, 1, 0)


# The cane sword in the hand: from the middle of the grip to where the blade leaves the guard, the blade, and how far
# the mouth of the sheath stands behind the fist that holds it.
GRIP, BLADE, MOUTH = 3.1, 12.2, 2.6
# How deep the grip sits in the fist: a blade across the arm goes through the middle of the hand, one that goes on in the
# line of the arm comes out of its end. WRIST: no blade bends back along the arm further than this.
PALM, DEPTH, WRIST = 2.3, 1.5, .5


def seated(p):
    """Hand and blade of a pose whose blade is on the way into the sheath. within: 0 the tip meets the mouth, 1 shut."""
    w = world({k: (np.array(p[k][0], float) * ((-1, 1, 1) if k in ("body", "head") and not p.get("solved") else 1), np.array(p[k][1] if len(p[k]) > 1 else (0, 0, 0), float)) for k in ("root", "body", "head") if k in p})
    tr, tp = w["torso"]
    l = p["l"]
    at = tp + tr @ (np.array(l[1:], float) - BIND["torso"][1]) if l[0] == "t" else np.array(l, float)
    v = p["sheath"]
    axis, up = (v[0], v[1]) if isinstance(v[0], (tuple, list, np.ndarray)) else (v, UP)
    axis = unit(axis)
    return at - axis * (MOUTH + GRIP + (1 - p["within"]) * BLADE), (tuple(axis), tuple(up))


def free(p):
    """The same pose with the place of the hand spelled out."""
    if "within" not in p:
        return p
    q = P(**p)
    at, blade = seated(p)
    q["r"], q["sword"] = tuple(at), blade
    del q["within"]
    return q


def solve(p, last):
    """From targets to angles. Targets are in the world, or in the frame of the torso with a leading 't'."""
    out = {}
    if "within" in p:
        p = P(**p)
        p["solved"] = True
        at, blade = seated(p)
        p["r"], p["sword"] = tuple(at), blade
    for name in ("root", "body", "head", "right_leg", "left_leg", "waist"):
        if name in p:
            v = p[name]
            out[name] = (np.array(v[0], float), np.array(v[1] if len(v) > 1 else (0, 0, 0), float))
    w = world(out)
    tr, tp = w["torso"]
    for side, arm, item, s in (("r", "right_arm", "right_item", 1), ("l", "left_arm", "left_item", -1)):
        if side not in p:
            continue
        target = p[side]
        if target[0] == "t":
            goal = tp + tr @ (np.array(target[1:], float) - BIND["torso"][1])
        else:
            goal = np.array(target, float)
        shoulder = tp + tr @ (BIND[arm][1] - BIND["torso"][1])
        local = tr.T @ (goal - shoulder)
        lean = 0
        if side == "r" and "sword" in p:
            # A blade that goes on in the line of the arm starts at the end of the fist and not inside of the wrist.
            v = p["sword"]
            blade = tr.T @ unit(v[0] if isinstance(v[0], (tuple, list, np.ndarray)) else v)
            along = float(unit(local) @ blade)
            if along < -WRIST and "within" not in p and "solved" not in p:
                side_ = blade - unit(local) * along
                blade = unit(side_) * math.sqrt(1 - WRIST ** 2) - unit(local) * WRIST
                up = v[1] if isinstance(v[0], (tuple, list, np.ndarray)) else UP
                p = P(**p)
                p["sword"] = (tuple(tr @ blade), up)
            lean = abs(along) ** 3 * (PALM + DEPTH) - DEPTH
            local = local - unit(local) * lean if "within" in p or p.get("exact") else local
        fist = np.array([s, -9, 0.0])
        # Turn the resting fist towards the goal, then move the shoulder for what is missing.
        a, b = unit(fist), unit(local)
        c = np.cross(a, b)
        d = float(a @ b)
        if np.linalg.norm(c) < 1e-6:
            m = np.eye(3) if d > 0 else np.diag([1, -1, -1.0])
        else:
            k = np.array([[0, -c[2], c[1]], [c[2], 0, -c[0]], [-c[1], c[0], 0]])
            m = np.eye(3) + k + k @ k / (1 + d) if d > -.9999 else np.diag([1, -1, -1.0])
        twist = p.get(side + "_roll", 0)
        m = m @ rot((0, twist, 0)) if twist else m
        off = local - m @ fist
        n = np.linalg.norm(off)
        limit = p.get("stretch", 3.2)
        off = off * min(1, limit / max(n, 1e-6))
        e = near(euler(m), last.get(arm))
        last[arm] = e
        out[arm] = (e, off)
        key = "sword" if side == "r" else "sheath"
        if key in p:
            v = p[key]
            ahead, up = (v[0], v[1]) if isinstance(v[0], (tuple, list, np.ndarray)) else (v, UP)
            wr = tr @ m
            rel = wr.T @ frame(ahead, up)
            e = near(euler(rel), last.get(item))
            last[item] = e
            out[item] = (e, np.array([0, -lean, 0.0]))
    return out


def mix(a, b, f):
    out = {}
    for k in set(a) | set(b):
        ra, xa = a.get(k, (np.zeros(3), np.zeros(3)))
        rb, xb = b.get(k, (np.zeros(3), np.zeros(3)))
        d = (rb - ra + 180) % 360 - 180 if np.abs(rb - ra).max() > 180 and k != "root" else rb - ra
        out[k] = (ra + d * f, xa + (xb - xa) * f)
    return out


def ease(f, kind):
    return {"s": lambda t: t * t * (3 - 2 * t), "o": lambda t: 1 - (1 - t) ** 3, "i": lambda t: t ** 3, "l": lambda t: t,
            "b": lambda t: 1 + 2.4 * (t - 1) ** 3 + 1.4 * (t - 1) ** 2}[kind](f)


def lerp_spec(a, b, f):
    """Blends two poses before the hands are solved, so that hands travel on lines and grips stay on the sheath."""
    out = P()
    if ("within" in a) != ("within" in b):
        a, b = free(a), free(b)
    for k in set(a) | set(b):
        if k == "line":
            out[k] = True
            continue
        u, v = a.get(k, b.get(k)), b.get(k, a.get(k))
        if k in ("r", "l"):
            if (u[0] == "t") != (v[0] == "t"):
                out[k] = u if f < .5 else v
                continue
            t = u[0] == "t"
            q = arc(np.array(u[1:] if t else u, float), np.array(v[1:] if t else v, float), f, 0 if a.get("line") or b.get("line") else 1)
            out[k] = ("t", *q) if t else tuple(q)
        elif k in ("sword", "sheath"):
            u2, v2 = [(x if isinstance(x[0], (tuple, list, np.ndarray)) else (x, UP)) for x in (u, v)]
            m = frame(*u2).T @ frame(*v2)
            ang = math.acos(max(-1, min(1, (np.trace(m) - 1) / 2)))
            if ang > 1e-4:
                if ang > math.pi - .02:
                    axis = np.array([1.0, 0, 0])
                else:
                    axis = np.array([m[2, 1] - m[1, 2], m[0, 2] - m[2, 0], m[1, 0] - m[0, 1]]) / (2 * math.sin(ang))
                kx = np.array([[0, -axis[2], axis[1]], [axis[2], 0, -axis[0]], [-axis[1], axis[0], 0]])
                a2 = ang * f
                m2 = np.eye(3) + math.sin(a2) * kx + (1 - math.cos(a2)) * kx @ kx
            else:
                m2 = np.eye(3)
            q = frame(*u2) @ m2
            out[k] = (tuple(-q[:, 2]), tuple(q[:, 1]))
        elif isinstance(u, (int, float)):
            out[k] = u * (1 - f) + v * f
        else:
            pa = [np.array(x, float) for x in (u if len(u) > 1 else (u[0], (0, 0, 0)))]
            pb = [np.array(x, float) for x in (v if len(v) > 1 else (v[0], (0, 0, 0)))]
            out[k] = (pa[0] * (1 - f) + pb[0] * f, pa[1] * (1 - f) + pb[1] * f)
    return out


def arc(a, b, f, bend):
    """Hands swing around the chest. A straight way between two far points looks like a machine."""
    hub = np.array([0, 19.0, 0])
    line = a * (1 - f) + b * f
    if not bend:
        return line
    u, v = a - hub, b - hub
    nu, nv = np.linalg.norm(u), np.linalg.norm(v)
    if nu < 1 or nv < 1:
        return line
    angle = math.acos(max(-1, min(1, float(u @ v) / (nu * nv))))
    if angle < .12 or angle > 2.6:
        return line
    d = (math.sin((1 - f) * angle) * u / nu + math.sin(f * angle) * v / nv) / math.sin(angle)
    return hub + d * (nu * (1 - f) + nv * f)


def spring(values, hertz, damping):
    """Weight: the part comes late, goes a little too far and settles."""
    w, dt, sub = math.tau * hertz, 1 / FPS, 12
    x, v = np.array(values[0], float), np.zeros(len(values[0]))
    out = [x.copy()]
    for a, b in zip(values, values[1:]):
        for i in range(sub):
            goal = a + (b - a) * (i + 1) / sub
            v += (w * w * (goal - x) - 2 * damping * w * v) * dt / sub
            x += v * dt / sub
        out.append(x.copy())
    return out


def alive(specs):
    """Overlap: the trunk leads, the head and the free hand follow one after the other and settle later."""
    for key, hertz, damping in (("body", 8.5, .55), ("head", 5.5, .50)):
        for part in (0, 1):
            done = spring([np.array(p[key][part], float) for p in specs], hertz, damping)
            for p, x in zip(specs, done):
                p[key] = (x, p[key][1]) if part == 0 else (p[key][0], x)
    # The hand on the sheath stays on it. Only a free hand trails.
    run = []
    for i, p in enumerate(specs + [None]):
        free = p is not None and "l" in p and p["l"][0] == "t" and "sheath" not in p and not p.get("line")
        if free:
            run.append(p)
            continue
        if len(run) > 3:
            for q, x in zip(run, spring([np.array(q["l"][1:], float) for q in run], 4.2, .48)):
                q["l"] = ("t", *x)
        run = []


def stretched(samples):
    """A fast hand pulls its arm long for a frame and the arm gets thin for it."""
    hands = []
    for _, s in samples:
        w = world(s)
        r, p = w["right_arm"]
        tr, tp = w["torso"]
        hands.append(tr.T @ (p + r @ np.array([1, -9, 0.0]) - tp))
    for i, (_, s) in enumerate(samples):
        fast = np.linalg.norm(hands[i] - hands[i - 1]) * FPS if i else 0
        y = 1 + .15 * min(1, max(0, fast - 90) / 330)
        s["scale:right_arm"] = np.array([y ** -.5, y, y ** -.5])


def gripped(samples, at=0):
    """While nobody strikes the fist holds the sword still, so the blade takes every turn of the arm."""
    if all("right_item" in s for _, s in samples):
        for _, s in samples:
            s["right_item"] = samples[at][1]["right_item"]


CLIPS, SAMPLES = {}, {}
UPPER = set("hit1 hit2 hit3 throw catch pierce cut cut_awake requiem lullaby hush finale".split())
# Blows of UPPER that are kicks, and the leg each one strikes with: their whole clip keeps the legs of the poses.
KICKS = {}


def clip(name, length, keys, loop=False, over=None):
    """keys: [(time, pose, easing into it)]. over(t, pose) may add to a solved sample."""
    n = max(1, round(length * FPS))
    last, samples, specs = {}, [], []
    for i in range(n + 1):
        t = length * i / n
        j = max(0, sum(1 for k in keys if k[0] <= t + 1e-9) - 1)
        if j + 1 < len(keys):
            a, b = keys[j], keys[j + 1]
            f = ease((t - a[0]) / (b[0] - a[0]), b[2] if len(b) > 2 else "s")
            spec = lerp_spec(a[1], b[1], f)
        else:
            spec = P(**keys[-1][1])
        # Blows are played by the trunk and the arms on legs that go their own way.
        if name in UPPER:
            spec = P(**spec)
            for key in ("root",) if name in KICKS else ("root", "right_leg", "left_leg"):
                spec[key] = GUARD[key] if key != "root" else ((0, 0, 0), (0, 0, 0))
        # Poses count a bend forward as positive, the rig counts it the other way.
        spec = P(**spec)
        for key in ("body", "head"):
            v = spec.get(key, ((0, 0, 0), (0, 0, 0)))
            spec[key] = (np.array(v[0], float) * (-1, 1, 1), v[1] if len(v) > 1 else (0, 0, 0))
        specs.append(spec)
    if not loop and not name.startswith("defend"):
        alive(specs)
        # A pose gives the lean of the trunk to where the fighter looks, whatever its turn.
        for spec in specs:
            x, y, z = spec["body"][0]
            spec["body"] = (euler(rot((x, 0, 0)) @ rot((0, y, z))), spec["body"][1])
    for i, spec in enumerate(specs):
        t = length * i / n
        s = solve(spec, last)
        if over:
            over(t, s)
        samples.append((t, s))
    if loop:
        gripped(samples)
    if not loop:
        stretched(samples)
    store(name, length, loop, samples)


def store(name, length, loop, samples):
    SAMPLES[name] = (length, loop, samples)
    if name in KICKS:
        swing = max(s[KICKS[name]][0][0] for _, s in samples) - min(s[KICKS[name]][0][0] for _, s in samples)
        assert swing > 40, f"{name}: the {KICKS[name]} swings only {swing:.0f} degrees, nobody would see the kick"
    bones = {}
    for bone in sorted({b for _, s in samples for b in s if ":" not in b}):
        r = {f"{t:.4f}": [round(float(v), 3) for v in s[bone][0]] for t, s in samples if bone in s}
        x = {f"{t:.4f}": [round(float(v), 3) for v in s[bone][1]] for t, s in samples if bone in s}
        entry = {"rotation": thin(r)}
        if any(any(abs(c) > 1e-3 for c in v) for v in x.values()):
            entry["position"] = thin(x)
        size = {f"{t:.4f}": [round(float(v), 3) for v in s["scale:" + bone]] for t, s in samples if "scale:" + bone in s}
        if any(any(abs(c - 1) > .008 for c in v) for v in size.values()):
            entry["scale"] = thin(size, .008)
        bones[bone] = entry
    legs = {b: v for b, v in bones.items() if b.endswith("_leg")}
    for part, chosen in (("", bones), ("_upper", {b: v for b, v in bones.items() if b not in legs}), ("_legs", legs)):
        CLIPS["fa_" + name + part] = {"animation_length": round(length, 4), "loop": loop, "bones": chosen}


def thin(keys, slack=.06):
    """Leaves out what the game would interpolate anyway."""
    ts = list(keys)
    if len({tuple(v) for v in keys.values()}) == 1:
        return {ts[0]: keys[ts[0]]}
    keep = [ts[0]]
    i = 0
    while i < len(ts) - 1:
        j = i + 1
        while j + 1 < len(ts):
            a, b = np.array(keys[ts[i]]), np.array(keys[ts[j + 1]])
            ta, tb = float(ts[i]), float(ts[j + 1])
            if any(np.abs(a + (b - a) * (float(ts[k]) - ta) / (tb - ta) - np.array(keys[ts[k]])).max() > slack for k in range(i + 1, j + 1)):
                break
            j += 1
        keep.append(ts[j])
        i = j
    return {t: keys[t] for t in keep}


# ---------------------------------------------------------------- shared legs
BASE = json.loads((ROOT / "animations/santoryu.json").read_text())["animations"]


def base(name, bone, kind, t):
    b = BASE["fa_" + name]["bones"].get(bone, {}).get(kind)
    if b is None:
        return np.zeros(3)
    if isinstance(b, list):
        return np.array(b, float)
    ks = sorted((float(k), v if isinstance(v, list) else v.get("post", v.get("vector"))) for k, v in b.items())
    for (ta, va), (tb, vb) in zip(ks, ks[1:]):
        if ta <= t <= tb:
            f = 0 if tb == ta else (t - ta) / (tb - ta)
            return np.array(va, float) * (1 - f) + np.array(vb, float) * f
    return np.array(ks[0][1] if t < ks[0][0] else ks[-1][1], float)


def moving(name, arms, source=None, lean=(0, 0, 0), sway=(0, 0, 0), keep=1.0):
    """Legs and body of a shared clip with the arms of a fencer on them."""
    source = source or name
    raw = BASE["fa_" + source]
    length, loop = raw["animation_length"], raw.get("loop", False)
    n = round(length * FPS)
    last, samples = {}, []
    for i in range(n + 1):
        t = length * i / n
        phase = math.sin(math.tau * i / n) if loop else 0
        body = base(source, "body", "rotation", t) * keep + np.array(lean, float) * (-1, 1, 1)
        spec = P(root=(base(source, "root", "rotation", t), base(source, "root", "position", t)),
                 body=(body, base(source, "body", "position", t)), head=(base(source, "head", "rotation", t) * keep, base(source, "head", "position", t)),
                 right_leg=(base(source, "right_leg", "rotation", t), base(source, "right_leg", "position", t)),
                 left_leg=(base(source, "left_leg", "rotation", t), base(source, "left_leg", "position", t)))
        a = arms(i / n) if callable(arms) else arms
        for k, v in a.items():
            spec[k] = v
        for hand in ("r", "l"):
            if hand in spec and spec[hand][0] == "t":
                s = 1 if hand == "r" else -1
                spec[hand] = ("t", spec[hand][1] + sway[0] * phase * s, spec[hand][2] + sway[1] * abs(phase), spec[hand][3] + sway[2] * phase * s)
        samples.append((t, solve(spec, last)))
    gripped(samples, 0 if loop else -1)
    store(name, length, loop, samples)


exec((Path(__file__).with_name("esgrima_poses.py")).read_text())


def first_person():
    """Keeps only what the eyes see: the shift of the body goes into the arms."""
    for name, (length, loop, samples) in list(SAMPLES.items()):
        if not name.startswith("fp_"):
            continue
        out = []
        for t, s in samples:
            w = world(s)
            f = {k: v for k, v in s.items() if k.endswith("item") or ":" in k}
            for arm in ("right_arm", "left_arm"):
                f[arm] = (s[arm][0], w[arm][1] - BIND[arm][1])
            out.append((t, f))
        store(name, length, loop, out)


if __name__ == "__main__":
    first_person()
    groups = [dict(name=n, parent=p, origin=list(o), rotation=list(r)) for n, p, o, r in RIG]
    (ROOT / "styles/esgrima_rig.json").write_text(json.dumps(dict(format_version=1, units="1/16 block, degrees", groups=groups), indent=1) + "\n")
    (ROOT / "styles/esgrima_timing.json").write_text(json.dumps(TIMING, indent=1) + "\n")
    (ROOT / "animations/esgrima.json").write_text(json.dumps(dict(format_version="1.8.0", animations=CLIPS), separators=(",", ":")) + "\n")
    print(len(CLIPS), "clips")
