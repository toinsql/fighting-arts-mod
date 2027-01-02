package fightingarts.client;

import fightingarts.client.fx.*;
import java.util.List;
import java.util.function.DoubleFunction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/** Pistolas: lead, gold coins, and a river snake as long as the night. */
final class PistolasLook extends MasterLook {
    PistolasLook() { super(Cell.SEAL_EYE, Ramp.LIME, Ramp.GOLD, Ramp.WHITE); }

    @Override void shot(Pen p, int kind, Vec3 at, Vec3 way, double size, double t, boolean red, long seed) {
        Vec3 d = way.normalize(), s = side(d), u = s.cross(d);
        if (t < 5) PistolasFx.flash(p, at.subtract(way.scale(t)), d, .7 + size, true, false, .6, t, seed);
        if (kind == 1) {
            // The one you must not take: a snake made of light.
            DoubleFunction<Vec3> body = q -> at.subtract(d.scale((1 - q) * size * 9)).add(s.scale(Math.sin(q * 9 - t * 1.2) * size * .6 * (1 - q)));
            PistolasFx.snake(p, body, size * .55, 16, .9, 0, .7, false, seed);
            p.ink(Ramp.LIME, .9).seed(seed);
            p.streak(at.subtract(d.scale(6)), at, size * .5);
            return;
        }
        double r = size * .5;
        p.ink(Ramp.GOLD).place(.98).seed(seed);
        p.box(at, s.scale(r * .55), u.scale(r * .55), d.scale(r * 1.1));
        p.ink(Ramp.WHITE).seed(seed);
        p.streak(at.subtract(d.scale(2.2)), at.add(d.scale(.3)), r * .5);
        p.ink(Ramp.LIME, .95).seed(seed + 1);
        p.streak(at.subtract(d.scale(4.2)), at, r * 1.1);
        p.board(Cell.GLOW, 0, at, size * 1.6, 0);
        p.ink(Ramp.PARRY);
        p.board(Cell.TWINKLE, p.loop(Cell.TWINKLE, .5, 0), at, size * 1.3, t * .3);
    }

    @Override void trail(Pen p, int kind, List<Vec3> path, double size, double gone, double t, long seed) {
        if (path.size() < 2) return;
        int n = path.size() - 1;
        DoubleFunction<Vec3> body = q -> { double w = q * n; int i = Math.min(n - 1, (int) w); Vec3 a = path.get(i), b = path.get(i + 1), d = b.subtract(a); return a.lerp(b, w - i).add(d.lengthSqr() < 1e-6 ? Vec3.ZERO : side(d.normalize()).scale(.22 * Math.sin(q * 14 - t * .7) * (1 - q * .6))); };
        PistolasFx.snake(p, body, size * .62, Math.clamp(n * 2, 6, 22), .5 + .4 * Math.sin(t * .5), gone, .6, false, seed);
        p.ink(Ramp.LIME, .7 * (1 - gone)).seed(seed);
        for (int i = Math.max(1, n - 9); i <= n; i++) p.streak(path.get(i - 1), path.get(i), .08);
    }

    @Override void prop(Pen p, int kind, Vec3 at, double size, double t, double warn, double stay, double light, long seed) {
        if (kind == 1) { PistolasFx.jaws(p, at, new Vec3(chance(seed, 1) - .5, 0, chance(seed, 2) - .5), size, Math.max(0, warn - 20), warn, light, t, warn + stay + 10, seed); return; }
        PistolasFx.coin(p, at.add(0, -1.2, 0), at, light, t, warn + stay + 8, seed);
        // A coin for a large hand.
        double a = t * .5 + seed, gone = ease(span(t, warn + stay, warn + stay + 8)), up = out(t / 9);
        Vec3 o = at.add(0, .12 * Math.sin(t * .2), 0), n = new Vec3(Math.cos(a), .2, Math.sin(a)).normalize(), x = side(n), y = x.cross(n);
        for (int i = 0; i < 3; i++) { p.ink(Ramp.GOLD, 1, gone).place(.95).seed(seed); p.box(o, turn(x, y, i * Math.PI / 3).scale(.5 * up), turn(x, y, i * Math.PI / 3 + Math.PI / 2).scale(.28 * up), n.scale(.06)); }
        p.ink(Ramp.LIME, 1, gone);
        p.box(o, x.scale(.07), y.scale(.28 * up), n.scale(.08));
        p.ink(t > warn - 6 && t < warn + 5 ? Ramp.WHITE : Ramp.GOLD, .8, gone);
        p.board(Cell.TWINKLE, p.loop(Cell.TWINKLE, .4, 1), o, .9, t * .1);
    }

    @Override void beam(Pen p, int kind, Vec3 from, Vec3 to, double half, double t, double life, double light, long seed) {
        Vec3 up = new Vec3(0, 1.1, 0);
        if (kind == 0) {
            PistolasFx.beam(p, from.add(up), to.add(up), false, light, t, life * .8, seed);
            if (t < 7) PistolasFx.coinHit(p, from.add(up), to.add(up), t, 7, seed);
            return;
        }
        if (kind == 2) {
            PistolasFx.cannon(p, from.add(0, 2, 0), to.add(0, 1, 0), false, 6, light, t, life + 6, seed);
            if (t > 5) PistolasFx.blast(p, to, half * 1.3, true, true, light, t - 5, life - 4, seed);
            return;
        }
        // The whole snake goes past, and it takes a while.
        Vec3 d = to.subtract(from), dir = flat(d), s = side(dir);
        double far = d.horizontalDistance(), head = (far + 16) * ease(t / (life * .9)) * 1.05, length = 20, gone = ease(span(t, life - 4, life));
        DoubleFunction<Vec3> body = q -> {
            double w = Math.clamp(head - length * (1 - q), -2, far + 2);
            double high = Math.min(1, Math.min(w + 2, far + 2 - w) * .5);
            return from.add(dir.scale(w)).add(s.scale(.8 * Math.sin(w * .55))).add(0, -1.1 + 2.0 * high, 0);
        };
        PistolasFx.snake(p, body, half * .62, 44, .9, gone, light, false, seed);
        p.ink(Ramp.LIME, 1, ease(t / life)).seed(seed);
        p.rift(from.add(0, .08, 0), to.add(0, .08, 0), s, half * .5, .3);
        p.ink(Ramp.DUSTY).place(light);
        for (int i = 0; i * 2.6 < far; i++) p.dust(from.add(dir.scale(i * 2.6)), half, 4, .7, (t - i * .35) / 18, seed + i);
    }

    @Override void crash(Pen p, Vec3 at, double r, double light, double t, long seed) {
        if (r < 1.3) { PistolasFx.blast(p, at, r, false, true, light, t, 20, seed); return; }
        PistolasFx.blast(p, at, r, r > 3, true, light, t, 38, seed);
    }

    @Override void crossing(Pen p, Vec3 from, Vec3 to, double half, double light, double t, long seed) {
        super.crossing(p, from, to, half, light, t, seed);
        for (int i = 0; i < 3; i++) PistolasFx.tracer(p, from.add(0, .8 + .4 * i, 0), to.add(0, .8 + .4 * i, 0), i == 1, false, true, light, t - i * 2, seed + i);
    }

    /** The chamber goes off. */
    @Override void slice(Pen p, Vec3 at, double own, int i, double light, long seed) {
        p.ink(i % 3 == 0 ? Ramp.WHITE : i % 3 == 1 ? Ramp.LIME : Ramp.GOLD, 1, ease(own)).seed(seed);
        p.streak(at.add(0, 7 * (1 - out(own * 3)) + .1, 0), at.add(0, 7 * (1 - out(own * 3)) + 3.2 * (1 - own), 0), .16 * (1 - own));
        p.board(Cell.BURST_1, frame(Cell.BURST_1, Math.min(.99, own * 1.6)), at.add(0, .3, 0), .9, i);
        if (i % 2 == 0) { p.ink(Ramp.SMOKE).place(light); p.dust(at, .6, 2, .5, own, seed); }
    }

    @Override void bolt(Pen p, Vec3 at, double size, double t, double light, long seed) {
        for (int i = 0; i < 5; i++) {
            double own = (t - i * .7) / 9;
            if (own <= 0 || own >= 1) continue;
            slice(p, at.add(polar(i * 2.4, size * .6 * chance(seed, i), 0)), own, i, light, seed + i);
        }
    }

    @Override void band(Pen p, Vec3 at, double in, double out, double t, double life, double light, long seed) {
        int n = (int) Math.clamp((out * out - in * in) * .5, 8, 50);
        for (int i = 0; i < n; i++) { double own = t / life * 1.3 - .3 * chance(seed, i); if (own > 0 && own < 1) slice(p, at.add(polar(i * 2.39996, Math.sqrt(in * in + (out * out - in * in) * (i + .5) / n), 0)), own, i, light, seed + i); }
    }

    /** The great one lies around the sand, and she turns with the fight. */
    @Override void aura(Pen p, LivingEntity boss, Vec3 feet, double now, boolean weak) {
        PistolasFx.aura(p, feet, .8, boss.getId());
        Vec3 mid = MasterFx.middle();
        if (mid == null) return;
        double turn = now * (weak ? .002 : .012);
        DoubleFunction<Vec3> body = q -> { double a = turn + q * 5.3, r = 20.2 + .7 * Math.sin(q * 26 - now * .05), last = ease((q - .93) / .07); return mid.add(polar(a, r - 1.2 * last, .7 + .5 * Math.sin(q * 17 - now * .04) + 2.2 * last)); };
        PistolasFx.snake(p, body, 1.05, 78, weak ? 0 : .35 + .3 * Math.sin(now * .08), 0, .75, false, 5);
    }

    @Override int spirits() { return -1; }
}
