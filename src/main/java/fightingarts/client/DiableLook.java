package fightingarts.client;

import fightingarts.StyleBoss;
import fightingarts.client.fx.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/** Diable Jambe: a stove in the duel, and a blue one at full strength. */
final class DiableLook extends MasterLook {
    DiableLook() { super(Cell.SEAL_COMPASS, Ramp.FIRE, Ramp.GOLD, Ramp.BLAST); }

    /** 1 is the red fire, 2 the blue one. */
    private static int tone() { StyleBoss b = MasterHud.boss(); return b != null && b.form() == 1 ? 2 : 1; }
    private static Ramp ramp(int i) { return tone() == 2 ? i % 3 == 0 ? Ramp.ICE : i % 3 == 1 ? Ramp.VOLT : Ramp.WHITE : i % 3 == 0 ? Ramp.FIRE : i % 3 == 1 ? Ramp.GOLD : Ramp.BLAST; }

    @Override void wave(Pen p, Vec3 mid, Vec3 d, Vec3 s, double half, double t, double fade, long seed) {
        Vec3 o = mid.add(0, .5, 0);
        p.ink(ramp(0), 1, fade).seed(seed);
        SantoryuFx.leaf(p, o, d, s, half, half * .4, 1.3, .3, fade);
        p.ink(ramp(1), 1, fade).seed(seed + 1);
        SantoryuFx.leaf(p, o.add(0, .25, 0), d, turn(s, UP, .3), half * .85, half * .36, 1, .22, fade);
        for (int i = 0; i < 9; i++) {
            Vec3 at = o.add(s.scale((chance(seed, i) * 2 - 1) * half)).subtract(d.scale(.5 + 1.4 * chance(seed, i + 9)));
            p.ink(ramp(i), .9, fade);
            p.board(Cell.FLAME_1, p.loop(Cell.FLAME_1, .6, i * 3), at.add(0, .2, 0), .3 + .3 * chance(seed, i + 20), 0);
        }
    }

    @Override void crossing(Pen p, Vec3 from, Vec3 to, double half, double light, double t, long seed) {
        DiableFx.pass(p, from.add(0, 1, 0), to.add(0, 1, 0), (int) (seed & 3), light, t, 24, seed);
        flames(p, from, to, half, t, seed);
    }

    private static void flames(Pen p, Vec3 from, Vec3 to, double half, double t, long seed) {
        Vec3 d = to.subtract(from), s = side(flat(d));
        int n = (int) Math.clamp(d.length() * 2.4, 6, 46);
        double k = t / 24;
        for (int i = 0; i < n; i++) {
            double own = k * 1.3 - .3 * i / n;
            if (own <= 0 || own >= 1) continue;
            p.ink(ramp(i), 1, ease(own)).seed(seed + i);
            p.standing(Pen.Sink.LIGHT, Cell.FLAME_1, p.loop(Cell.FLAME_1, .6, i * 5), from.add(d.scale((i + .5) / n)).add(s.scale((chance(seed, i) * 2 - 1) * half * .8)), .5, 1.1 + 1.3 * Math.sin(Math.PI * own));
        }
    }

    @Override void crash(Pen p, Vec3 at, double r, double light, double t, long seed) {
        DiableFx.stomp(p, at, r, tone(), light, t, 42, seed);
        if (r > 6) { MasterFx.crash(p, at, r, new Ramp[]{ramp(0), ramp(1), ramp(2)}, light, t, seed); DiableFx.inferno(p, at, r * .6, 9, r, tone(), light, t, 42, seed); }
    }

    @Override void band(Pen p, Vec3 at, double in, double out, double t, double life, double light, long seed) {
        double k = t / life;
        int n = (int) Math.clamp((out * out - in * in) * 1.1, 8, 90);
        for (int i = 0; i < n; i++) {
            double a = i * 2.39996, r = Math.sqrt(in * in + (out * out - in * in) * (i + .5) / n), own = k * 1.2 - .2 * chance(seed, i);
            if (own <= 0 || own >= 1) continue;
            p.ink(ramp(i), 1, ease(own)).seed(seed + i);
            p.standing(Pen.Sink.LIGHT, Cell.FLAME_1, p.loop(Cell.FLAME_1, .6, i * 5), at.add(polar(a, r, 0)), .55, 1.2 + 1.9 * chance(seed, i + 90) * Math.sin(Math.PI * own));
        }
        p.ink(ramp(0), 1, k).seed(seed);
        p.ring(at.add(0, .1, 0), X, Z, (in + out) / 2, (out - in) * .5, .2);
    }

    @Override void field(Pen p, int kind, Vec3 at, double r, double t, double life, double light, long seed) {
        if (kind == 1) { DiableFx.party(p, at, r * 1.6, tone(), false, light, t, life, seed); DiableFx.inferno(p, at, r, 7, r * 2, tone(), light, t, life, seed); return; }
        double a = Math.min(span(t, 0, 4), 1 - span(t, life - 10, life));
        p.ink(ramp(0), a * .8).seed(seed);
        p.floor(Cell.CRACK_1, 0, at, r, seed % 6);
        for (int i = 0; i < 14; i++) {
            p.ink(ramp(i), a).seed(seed + i);
            p.standing(Pen.Sink.LIGHT, Cell.FLAME_1, p.loop(Cell.FLAME_1, .5, i * 5), at.add(polar(i * 2.4, r * Math.sqrt((i + .5) / 14), 0)), .4, .5 + .7 * chance(seed, i) + .2 * Math.sin(t * .4 + i));
        }
        p.ink(Ramp.CRIMSON, a * .8);
        p.ring(at.add(0, .06, 0), X, Z, r, .07);
    }

    @Override void arm(Pen p, Vec3 at, Vec3 d, double length, double half, double way, boolean high, double t, double fade, double light, long seed) {
        Vec3 o = at.add(0, .4, 0), back = new Vec3(-d.z, 0, d.x).scale(-way);
        for (int i = 0; i < 5; i++) {
            p.ink(ramp(i), fade * (1 - i * .17)).seed(seed + i);
            p.streak(o.add(d.scale(.6)).add(back.scale(.08 * i)), o.add(d.scale(length)).add(back.scale(i * .5)), half * (.8 - .1 * i));
        }
        for (int i = 0; i < 16; i++) {
            double u = 1 + (length - 1) * i / 16;
            p.ink(ramp(i), fade);
            p.standing(Pen.Sink.LIGHT, Cell.FLAME_1, p.loop(Cell.FLAME_1, .6, i * 3), at.add(d.scale(u)).add(back.scale(.15 * chance(seed, i))), .4, .7 + .5 * chance(seed, i + 40));
        }
        p.ink(Ramp.CRIMSON, fade);
        p.scratch(at.add(0, .07, 0), at.add(d.scale(length)).add(0, .07, 0), back.scale(.1), true);
    }

    /** A coal with a tail. */
    @Override void bolt(Pen p, Vec3 at, double size, double t, double light, long seed) {
        if (t < 5) {
            double k = t / 4;
            Vec3 from = at.add(5 * (chance(seed, 1) - .5), 15, 5 * (chance(seed, 2) - .5)), o = from.lerp(at, Math.min(1, k));
            p.ink(ramp(1)).seed(seed);
            p.streak(o.add(from.subtract(at).normalize().scale(4)), o, .5);
            p.board(Cell.GLOW, 0, o, 1.1, 0);
        }
        if (t > 2) { DiableFx.stomp(p, at, size, tone(), light, t - 2, 22, seed); band(p, at, 0, size, t - 2, 22, light, seed); }
    }

    @Override void aura(Pen p, LivingEntity boss, Vec3 feet, double now, boolean weak) {
        if (!weak) DiableFx.aura(p, feet, boss.getBbWidth() * 1.3, boss.getBbHeight(), 1, 2, false, .8, boss.getId());
    }

    @Override int spirits() { return -1; }
}
