package fightingarts.client;

import fightingarts.client.fx.*;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/** The red draw: black rifts with a burning edge. */
final class SaqueLook extends MasterLook {
    SaqueLook() { super(Cell.SEAL_DRAW, Ramp.CRIMSON, Ramp.BLOOD, Ramp.VOID); }

    @Override void beam(Pen p, int kind, Vec3 from, Vec3 to, double half, double t, double life, double light, long seed) {
        Vec3 up = new Vec3(0, kind == 1 ? 1.4 : .9, 0);
        SaqueFx.rift(p, from.add(up), to.add(up), true, false, light, t, life + 8, seed);
        double k = 1 - in(t / life);
        Vec3 d = to.subtract(from).normalize(), s = new Vec3(-d.z, 0, d.x);
        p.ink(Ramp.VOID, 1).seed(seed);
        p.rift(from.add(0, .1, 0), to.add(0, .1, 0), s, half * .5 * k, half * .3);
        if (kind != 1) return;
        // A wall of nothing from the floor to the sky.
        p.ink(Ramp.VOID, k).place(1);
        p.slab(from, to, to.add(0, 16 * out(t / 3), 0), from.add(0, 16 * out(t / 3), 0), s);
        for (int i = -1; i <= 1; i += 2) {
            p.ink(Ramp.CRIMSON, k).seed(seed + i);
            p.beam(from.add(s.scale(i * half * k)).add(0, .2, 0), to.add(s.scale(i * half * k)).add(0, .2, 0), .25);
            p.streak(from.add(0, 16 * out(t / 3), 0), to.add(0, 16 * out(t / 3), 0), .3);
        }
    }

    @Override void prop(Pen p, int kind, Vec3 at, double size, double t, double warn, double stay, double light, long seed) {
        if (t > warn - 8) SaqueFx.fangs(p, at, new Vec3(0, 0, 1), size, 2, 7, light, t - warn + 8, 26, seed);
    }

    @Override void crossing(Pen p, Vec3 from, Vec3 to, double half, double light, double t, long seed) {
        SaqueFx.blink(p, from, to, true, light, t, 24, seed);
        if (half > 1) super.crossing(p, from, to, half, light, t, seed);
    }

    @Override void crash(Pen p, Vec3 at, double r, double light, double t, long seed) {
        SaqueFx.slam(p, at, r, 2, light, t, 34, seed);
        if (r > 5) MasterFx.crash(p, at, r, ink, light, t, seed);
    }

    /** The light goes out of the world: only the red is left. */
    @Override void field(Pen p, int kind, Vec3 at, double r, double t, double life, double light, long seed) {
        double a = Math.min(span(t, 0, 8), 1 - span(t, life - 6, life));
        p.ink(Ramp.VOID, a * .92).seed(seed);
        p.ring(at.add(0, .03, 0), X, Z, r * .5, r * .5);
        for (int i = 0; i < 40; i++) {
            double w = i * 2.39996 + t * .004, q = r * (.3 + .7 * chance(seed, i)), h = (chance(seed, i + 40) * 6 + t * .03) % 6;
            p.ink(i % 3 == 0 ? Ramp.CRIMSON : Ramp.VOID, a).seed(seed + i);
            p.board(Cell.PETAL, i & 3, at.add(polar(w, q, h)), .16, t * .05 + i);
        }
        p.ink(Ramp.CRIMSON, a * (.5 + .5 * Math.abs(Math.sin(t * .16))));
        p.ring(at.add(0, .07, 0), X, Z, r - .4, .22);
    }

    @Override void band(Pen p, Vec3 at, double in, double out, double t, double life, double light, long seed) {
        SaqueFx.shapes(p, at, new Vec3(0, 0, 1), out, new double[]{0, 1, 2, 3}, light, t, life, seed);
        super.band(p, at, in, out, t, life, light, seed);
    }

    @Override void bolt(Pen p, Vec3 at, double size, double t, double light, long seed) { SaqueFx.boom(p, at.add(0, .6, 0), size, light, t, 20, seed); }

    @Override void aura(Pen p, LivingEntity boss, Vec3 feet, double now, boolean weak) {
        if (weak) return;
        SaqueFx.aura(p, feet, 1, boss.getId());
        // The broken moon behind the head.
        Vec3 look = flat(boss.getViewVector(p.partial())), s = side(look), o = feet.add(0, boss.getBbHeight() * .95, 0).subtract(look.scale(.9));
        p.ink(Ramp.CRIMSON, .9).seed(5);
        p.slash(o, s, UP, 1.5, .4 + .03 * Math.sin(now * .05), 4.1, .5, .5);
        p.ink(Ramp.BLOOD, .8).seed(6);
        for (int i = 0; i < 5; i++) p.board(Cell.SHARD, i & 3, o.add(s.scale(.9 + .25 * i + .1 * Math.sin(now * .06 + i))).add(0, -.9 + .35 * i, 0), .2, i + now * .02);
    }

    @Override int spirits() { return 0xff3a4a; }
}
