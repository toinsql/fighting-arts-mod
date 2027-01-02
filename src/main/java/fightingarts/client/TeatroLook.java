package fightingarts.client;

import fightingarts.client.fx.*;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/** The theatre: everything is cut out of cardboard, except what hurts. */
final class TeatroLook extends MasterLook {
    TeatroLook() { super(Cell.SEAL_COMPASS, Ramp.GOLD, Ramp.WHITE, Ramp.WEB); }
    private static final Ramp[] COATS = {Ramp.LIME, Ramp.STEEL, Ramp.WATER, Ramp.LEAFY, Ramp.ICE, Ramp.CRIMSON, Ramp.FIRE};

    /** A flat piece with a brown edge. x and y are half of its width and height. */
    private static void board(Pen p, Ramp r, Vec3 at, Vec3 x, Vec3 y, double light, long seed) {
        Vec3 n = x.cross(y).normalize().scale(.05);
        p.ink(Ramp.DUSTY).place(Math.max(.55, light)).seed(seed);
        p.box(at, x.scale(1.06), y.scale(1.03), n);
        p.ink(r).place(Math.max(.7, light)).seed(seed + 1);
        for (int i = -1; i <= 1; i += 2) { Vec3 o = at.add(n.scale(1.3 * i)); p.slab(o.subtract(x).subtract(y), o.add(x).subtract(y), o.add(x).add(y), o.subtract(x).add(y), n.scale(i).normalize()); }
    }

    /** A person in five pieces on a stick. */
    private static void doll(Pen p, Ramp coat, Vec3 at, Vec3 s, double high, double open, double light, long seed) {
        Vec3 y = UP.scale(high / 2), x = s.scale(high / 2 * open);
        board(p, Ramp.WHITE, at.add(y.scale(1.72)), x.scale(.27), y.scale(.27), light, seed);
        board(p, coat, at.add(y.scale(1.08)), x.scale(.28), y.scale(.36), light, seed + 2);
        for (int i = -1; i <= 1; i += 2) {
            board(p, coat, at.add(x.scale(.44 * i)).add(y.scale(i > 0 ? 1.5 : 1)), x.scale(.13), y.scale(.38), light, seed + 4 + i);
            board(p, Ramp.INK, at.add(x.scale(.15 * i)).add(y.scale(.36)), x.scale(.13), y.scale(.36), light, seed + 8 + i);
        }
        p.ink(Ramp.INK).place(1);
        Vec3 f = p.facing(s, at);
        for (int i = -1; i <= 1; i += 2) p.board(Cell.GLOW, 0, at.add(y.scale(1.76)).add(x.scale(.1 * i)), .05 * high, 0);
    }

    private static Vec3 across(Pen p, Vec3 at) { return side(flat(p.eye.subtract(at))); }

    @Override void prop(Pen p, int kind, Vec3 at, double size, double t, double warn, double stay, double light, long seed) {
        double gone = span(t, warn + stay, warn + stay + 6);
        if (gone >= 1) return;
        Vec3 s = across(p, at);
        switch (kind % 4) {
            case 0 -> {
                // A house front that tips over.
                double up = out(t / 5), tip = in(span(t, warn - 7, warn)) * 1.45, high = Math.max(2.2, size);
                Vec3 d = flat(p.eye.subtract(at)), y = UP.scale(Math.cos(tip)).add(d.scale(Math.sin(tip))).scale(high / 2 * up);
                board(p, Ramp.WEB, at.add(y).add(0, .06, 0), s.scale(size), y, light, seed);
                for (int i = -1; i <= 1; i++) board(p, i == 0 ? Ramp.CRIMSON : Ramp.GOLD, at.add(y.scale(i == 0 ? .7 : 1.2)).add(0, .1, 0).add(s.scale(i * size * .55)).add(d.scale(.08 * Math.cos(tip))), s.scale(size * .16), y.scale(i == 0 ? .6 : .28), light, seed + i);
            }
            case 1 -> doll(p, Ramp.CRIMSON, at, s, size, out(t / 4) * (1 - gone), light, seed);
            case 2 -> { doll(p, COATS[(kind / 4) % 7], at, s, size, out(t / 4) * (1 - gone), light, seed); if (t < 8) TeatroFx.petals(p, at.add(0, 1, 0), UP, 10, 1.6, .16, true, t, 12, seed); }
            default -> {
                // The sun and its chain.
                double down = 1 - in(span(t, warn - 9, warn)), high = 2 * size * .8 + 1 + 16 * down;
                Vec3 o = at.add(0, t < 4 ? 26 : Math.max(size * .8, high), 0), x = s.scale(size * .7);
                if (gone > 0) o = at.add(0, size * .8 * (1 - gone), 0);
                board(p, Ramp.GOLD, o, x, UP.scale(size * .7), light, seed);
                board(p, Ramp.GOLD, o.add(flat(p.eye.subtract(o)).scale(-.06)), x.add(UP.scale(size * .7)).scale(.72), UP.scale(size * .7).subtract(x).scale(.72), light, seed + 1);
                p.ink(Ramp.INK).place(1);
                Vec3 f = flat(p.eye.subtract(o)).scale(.2);
                for (int i = -1; i <= 1; i += 2) p.streak(o.add(f).add(x.scale(.34 * i)).add(0, size * .1, 0), o.add(f).add(x.scale(.34 * i)).add(0, size * .32, 0), size * .07);
                for (int i = 0; i < 8; i++) { double a = Math.PI * (1.15 + .1 * i), b = a + Math.PI * .1; p.streak(o.add(f).add(x.scale(.62 * Math.cos(a))).add(0, size * .44 * Math.sin(a), 0), o.add(f).add(x.scale(.62 * Math.cos(b))).add(0, size * .44 * Math.sin(b), 0), size * .05); }
                for (int i = 0; i < 12; i++) { p.ink(Ramp.STEEL).place(.9); p.ring(o.add(0, size * .75 + i * .5, 0), i % 2 == 0 ? s : flat(p.eye.subtract(o)), UP, .2, .06); }
            }
        }
    }

    @Override void shot(Pen p, int kind, Vec3 at, Vec3 way, double size, double t, boolean red, long seed) {
        p.ink(red ? Ramp.CRIMSON : Ramp.PARRY).seed(seed);
        p.board(Cell.GLOW, 0, at, size * 2, 0);
        Vec3 s = across(p, at);
        board(p, red ? Ramp.CRIMSON : Ramp.GOLD, at, turn(s, UP, t * .5).scale(size), turn(UP, s.scale(-1), t * .5).scale(size), 1, seed);
        p.ink(Ramp.GOLD, .8);
        p.streak(at.subtract(way.normalize().scale(2)), at, size * .25);
    }

    @Override void spot(Pen p, Vec3 at, double r, double t, double fade, long seed) {
        super.spot(p, at, r, t, fade, seed);
        // Everything else is night.
        p.ink(Ramp.VOID, fade * .8).seed(seed);
        for (int i = 0; i < 3; i++) p.ring(at.add(0, .03, 0), X, Z, r + 1.6 + i * 5, 2.4);
    }

    @Override void crossing(Pen p, Vec3 from, Vec3 to, double half, double light, double t, long seed) {
        TeatroFx.pass(p, from.add(0, 1, 0), from.lerp(to, .5).add(0, 1, 0), to.add(0, 1, 0), true, 2, light, t, 24, seed);
        super.crossing(p, from, to, half, light, t, seed);
    }

    @Override void crash(Pen p, Vec3 at, double r, double light, double t, long seed) {
        TeatroFx.burst(p, at, Math.min(r, 8), true, light, t, 30, seed);
        if (r > 3) MasterFx.crash(p, at, r, ink, light, t, seed);
    }

    @Override void bolt(Pen p, Vec3 at, double size, double t, double light, long seed) {
        if (t < 5) board(p, Ramp.GOLD, at.add(0, 12 * (1 - t / 5) + size * .5, 0), across(p, at).scale(size * .6), UP.scale(size * .6), light, seed);
        if (t > 3) TeatroFx.burst(p, at, size, true, light, t - 3, 24, seed);
    }

    @Override void aura(Pen p, LivingEntity boss, Vec3 feet, double now, boolean weak) {
        if (weak) return;
        TeatroFx.aura(p, feet, 1, boss.getId());
        for (int i = 0; i < 7; i++) {
            double a = now * .03 + i * Math.TAU / 7;
            Vec3 o = feet.add(polar(a, 1.7, boss.getBbHeight() * .5 + .3 * Math.sin(now * .07 + i)));
            board(p, COATS[i], o, side(polar(a, 1, 0)).scale(.16), UP.scale(.22), 1, i);
        }
    }

    @Override int spirits() { return 0xffd45a; }
}
