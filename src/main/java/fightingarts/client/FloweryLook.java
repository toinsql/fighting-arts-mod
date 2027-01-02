package fightingarts.client;

import fightingarts.StyleBoss;
import fightingarts.client.fx.*;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/** The garden and what was planted in it on a sad day. */
final class FloweryLook extends MasterLook {
    FloweryLook() { super(Cell.SEAL_ROOTS, Ramp.GOLD, Ramp.THUNDER, Ramp.VOLT); }
    private static final net.minecraft.client.Minecraft MC = net.minecraft.client.Minecraft.getInstance();

    /** The box in which the own player stands, for as long as it is open. */
    private static Vec3 box;
    private static double left;

    static { net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.PlayerTickEvent.Post e) -> { if (e.getEntity() == MC.player) hold(); }); }

    private static final AwakeningAtmosphere.Profile NIGHT = new AwakeningAtmosphere.Profile(new Vec3(.015, .012, .05), 40, 12);
    private static double night, seen;

    /** While the box is open there is nothing but the box. */
    static { AwakeningAtmosphere.register((viewer, partial) -> {
        if (MC.level == null) return NIGHT.sample(0, 0);
        double now = MC.level.getGameTime() + partial, by = Math.clamp(now - seen, 0, 5);
        seen = now;
        night = Math.clamp(night + (box != null && now <= left ? .08 : -.05) * by, 0, 1);
        return night <= 0 ? NIGHT.sample(0, 0) : new AwakeningAtmosphere.Sample(NIGHT.tint(), ease(night) * .88, .9, 0, .2);
    }); }

    private static void hold() {
        if (box == null || MC.level == null) return;
        if (MC.level.getGameTime() > left) { box = null; return; }
        var p = MC.player;
        if (p.isSpectator() || p.isCreative()) return;
        double side = fightingarts.FloweryTricks.HALF - p.getBbWidth() / 2 - .05, x = p.getX() - box.x, z = p.getZ() - box.z, cx = Math.clamp(x, -side, side), cz = Math.clamp(z, -side, side);
        if (cx == x && cz == z || Math.abs(x) > side + 3 || Math.abs(z) > side + 3) return;
        p.setPos(box.x + cx, p.getY(), box.z + cz);
        Vec3 v = p.getDeltaMovement();
        p.setDeltaMovement(cx == x ? v.x : 0, v.y, cz == z ? v.z : 0);
    }

    private static Pen ink(Pen p, Ramp r, double light, long seed) { return p.ink(r).place(Math.max(.45, light)).seed(seed); }

    /** What stands at the fountain: dark water for a stalk, leaves for hands, and a face that learnt to smile from pictures. */
    @Override void body(Pen p, StyleBoss b, Vec3 feet, double now, double light, Act act) {
        boolean weak = b.state() == StyleBoss.BROKEN, late = b.phase() > 1, hurt = b.hurtTime > 6, his = act.is("vez") || act.is("ultima_jarona"), ours = act.is("sua_vez");
        double u = b.getScale() / 2.4, high = 3.9, nod = .1 * Math.sin(now * .06), open = 1, reach = .35 + .1 * Math.sin(now * .08), mouth = .12;
        if (his) { high = 4.7 + .15 * Math.sin(now * .2); nod = -.45; mouth = .5 + .2 * Math.sin(now * .5); reach = 1 + .15 * Math.sin(now * .25); }
        if (ours) { high = 2.9 + .1 * Math.sin(now * .15); nod = .35; open = .8; mouth = .05; reach = .05; }
        if (act.is("repelir") || act.is("despertar")) { high = 3.4 + 1.6 * act.lift(); mouth = act.lift(); reach = 1.2 * act.lift(); open = .7 + .5 * act.lift(); }
        if (weak) { high = 1.5; nod = 1.05; open = .55; reach = -.3; mouth = .2; }
        double yaw = Math.toRadians(net.minecraft.util.Mth.rotLerp(p.partial(), b.yBodyRotO, b.yBodyRot) + 90);
        Vec3 f = new Vec3(Math.cos(yaw), 0, Math.sin(yaw)), s = new Vec3(-f.z, 0, f.x), o = feet, head = o.add(0, high * u, 0).add(f.scale((weak ? 1.5 : .45 + .25 * nod) * u));
        // Puddle and stalk.
        ink(p, Ramp.INK, 1, 1); Solid.disc(p, o.add(0, .05, 0), new Vec3(1.7 * u, 0, 0), new Vec3(0, 0, -1.7 * u), 14);
        for (int i = 0; i < 2; i++) { double k = (now * .02 + i * .5) % 1; p.ink(i == 0 ? Ramp.THUNDER : Ramp.VOLT, 1 - k); p.ring(o.add(0, .08, 0), X, Z, (.5 + 2.2 * k) * u, .07); }
        for (int i = 0; i < 3; i++) {
            int n = i;
            ink(p, hurt ? Ramp.CRIMSON : i == 0 ? Ramp.INK : i == 1 ? Ramp.THUNDER : Ramp.LEAFY, .8, i);
            p.root(k -> o.lerp(head.subtract(f.scale(.3 * u)), k).add(Solid.round(s, f, n * 2.1 + k * 6 + now * .03).scale((.17 + .12 * Math.sin(k * 5 + now * .07)) * u)).add(f.scale(-.55 * u * Math.sin(Math.PI * k))), k -> (.24 - .1 * k) * u, 14);
        }
        for (int i = 0; i < 7; i++) { double k = (now * .018 + i / 7.) % 1; ink(p, i % 2 == 0 ? Ramp.THUNDER : Ramp.VOLT, 1, i); Vec3 q = o.add(polar(i * 2.4 + now * .02, (.5 + .5 * k) * u, 3.4 * k * u)); double w = .09 * (1 - k) * u; p.box(q, new Vec3(w, 0, 0), new Vec3(0, w, 0), new Vec3(0, 0, w)); }
        // Two leaves that point at things.
        for (int sg = -1; sg <= 1; sg += 2) {
            Vec3 root = o.lerp(head, .42), way = s.scale(sg).add(f.scale(.35 * reach)).add(0, .9 * reach - .25, 0).normalize();
            double l = (2.1 + .3 * reach) * u;
            ink(p, hurt ? Ramp.CRIMSON : Ramp.LEAFY, light, sg);
            Solid.leaf(p, k -> root.add(way.scale(l * k)).add(0, (.5 * Math.sin(Math.PI * k) - .35 * k * k) * u, 0), f.scale(.5 * u), 6, .7);
            ink(p, Ramp.MOSS, light, sg); p.root(k -> root.add(way.scale(l * k * .95)).add(0, (.5 * Math.sin(Math.PI * k) - .35 * k * k + .03) * u, 0), k -> .05 * u * (1.2 - k), 6);
        }
        // The head.
        Vec3 look = f.scale(Math.cos(nod)).add(0, -Math.sin(nod), 0).normalize();
        if (!weak && !ours && MC.player != null) { Vec3 to = MC.player.getEyePosition(p.partial()).subtract(head).normalize(); if (to.dot(f) > -.2) look = look.lerp(to, .6).normalize(); }
        Vec3 x = side(look), y = x.cross(look).normalize();
        if (y.y < 0) { y = y.scale(-1); x = x.scale(-1); }
        double tip = .12 * Math.sin(now * .05) + (his ? .2 * Math.sin(now * .11) : 0);
        Vec3 hx = turn(x, y, tip), hy = turn(y, x.scale(-1), tip), lk = look;
        for (int row = 0; row < 2; row++) for (int i = 0; i < 8; i++) {
            double a = (i + row * .5) * Math.TAU / 8 + (late ? now * .012 : 0), l = (1.75 - .15 * row) * u * open * (1 + .04 * Math.sin(now * .15 + i));
            Vec3 d = Solid.round(hx, hy, a), w = Solid.round(hx, hy, a + Math.PI / 2);
            Ramp c = hurt ? Ramp.CRIMSON : late ? FloweryFx.seven(i + row * 3) : row == 0 ? Ramp.GOLD : Ramp.FIRE;
            double back = (row == 0 ? .12 : -.06) * u, curl = (weak ? .9 : his ? .5 : -.1) * u;
            ink(p, c, Math.max(.8, light), i);
            Solid.leaf(p, k -> head.add(d.scale((.55 * u) + l * k)).add(lk.scale(back + curl * k * k)), w.scale(.52 * u), 5, .75);
        }
        ink(p, hurt ? Ramp.CRIMSON : Ramp.BARK, Math.max(.7, light), 3);
        Solid.ball(p, head, hx.scale(.98 * u), hy.scale(.98 * u), lk.scale(.36 * u), 7, 14);
        Vec3 face = head.add(lk.scale(.4 * u));
        // Eyes: two lines when it is the other's turn, holes when it is its own.
        boolean wink = Math.floorMod((long) now, 70L) < 4;
        for (int sg = -1; sg <= 1; sg += 2) {
            Vec3 e = face.add(hx.scale(sg * .36 * u)).add(hy.scale(.2 * u));
            double eh = weak || wink || ours ? .035 : his ? .3 : .2;
            ink(p, Ramp.INK, 1, sg); Solid.disc(p, e, hx.scale(.13 * u), hy.scale(eh * u), 8);
            if (his || late && !ours && !weak) { ink(p, late ? Ramp.CRIMSON : Ramp.WHITE, 1, sg); Solid.disc(p, e.add(lk.scale(.03)), hx.scale(.05 * u), hy.scale(.05 * u), 6); }
            if (!his) { ink(p, Ramp.FLESH, 1, sg); Solid.disc(p, face.add(hx.scale(sg * .6 * u)).subtract(hy.scale(.08 * u)).subtract(lk.scale(.06 * u)), hx.scale(.1 * u), hy.scale(.06 * u), 6); }
        }
        double wide = his ? .55 : .3, mh = Math.max(.03, mouth * .5);
        Vec3 m = face.subtract(hy.scale(.3 * u));
        ink(p, Ramp.INK, 1, 9);
        if (mouth < .2) for (int i = -3; i <= 3; i++) { double k = i / 3.; Vec3 q = m.add(hx.scale(k * wide * u)).add(hy.scale((ours ? -.1 : .14) * k * k * u)).subtract(lk.scale(.05 * k * k * u)); p.box(q, hx.scale(.06 * u), hy.scale(.03 * u), lk.scale(.02)); }
        else {
            Solid.disc(p, m.subtract(lk.scale(.02)), hx.scale(wide * u), hy.scale(mh * u), 12);
            ink(p, Ramp.WHITE, 1, 10);
            for (int i = -3; i <= 3; i++) { Vec3 t = m.add(hx.scale(i * .14 * wide / .5 * u)).add(lk.scale(.03)); double in = mh * Math.sqrt(Math.max(0, 1 - i * i / 14.)); p.slab(t.add(hx.scale(.065 * u)).add(hy.scale(in * u)), t.subtract(hx.scale(.065 * u)).add(hy.scale(in * u)), t.add(hy.scale(in * .3 * u)), t.add(hy.scale(in * .3 * u)), lk); }
        }
        p.ink(late ? Ramp.THUNDER : Ramp.GOLD, his ? .6 : .3).seed(5);
        p.board(Cell.GLOW, 0, head, 2.8 * u, 0);
        if (ours) {
            // A small heart, where it hurts.
            double k = 1 + .15 * Math.abs(Math.sin(now * .25));
            Vec3 h = o.lerp(head, .5).add(f.scale(.5 * u));
            ink(p, Ramp.CRIMSON, 1, 4);
            Vec3 a = hx.scale(.2 * u * k), c = hy.scale(.2 * u * k);
            Solid.disc(p, h.add(a.scale(.55)).add(c.scale(.5)), a.scale(.72), c.scale(.72), 10); Solid.disc(p, h.subtract(a.scale(.55)).add(c.scale(.5)), a.scale(.72), c.scale(.72), 10);
            p.slab(h.add(a.scale(1.2)).add(c.scale(.3)), h.add(c.scale(.9)), h.subtract(a.scale(1.2)).subtract(c.scale(-.3)), h.subtract(c.scale(1.2)), lk);
        }
    }

    /** 1: the green box with the black floor. */
    @Override void field(Pen p, int kind, Vec3 at, double r, double t, double life, double light, long seed) {
        if (kind != 1) return;
        if (MC.level != null) { box = at; left = MC.level.getGameTime() + Math.min(6, life - t); }
        double k = out(t / 8) * (1 - in(span(t, life - 6, life))), h = r * k, turn = (1 - Math.min(1, t / 8)) * Math.PI;
        Vec3 x = polar(turn, 1, 0), z = new Vec3(-x.z, 0, x.x);
        // A night around it, so that nothing else is seen.
        p.ink(Ramp.VOID, .9 * k).seed(2);
        for (int i = 0; i < 4; i++) p.ring(at.add(0, .022, 0), X, Z, 6.6 + i * 3, 1.6);
        int n = 9;
        for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) {
            double a = -h + 2 * h * i / n, b = -h + 2 * h * j / n, w = 2 * h / n;
            p.ink((i + j & 1) == 0 ? Ramp.INK : Ramp.SOOT).place(.3).seed(1);
            p.slab(at.add(x.scale(a)).add(z.scale(b)).add(0, .03, 0), at.add(x.scale(a)).add(z.scale(b + w)).add(0, .03, 0), at.add(x.scale(a + w)).add(z.scale(b + w)).add(0, .03, 0), at.add(x.scale(a + w)).add(z.scale(b)).add(0, .03, 0), UP);
        }
        p.ink(Ramp.LIME).place(1).seed(3);
        double e = h + .11;
        for (int sg = -1; sg <= 1; sg += 2) {
            p.box(at.add(z.scale(sg * e)).add(0, .12, 0), x.scale(h + .22), UP.scale(.12), z.scale(.11));
            p.box(at.add(x.scale(sg * e)).add(0, .12, 0), z.scale(h + .22), UP.scale(.12), x.scale(.11));
            p.box(at.add(z.scale(sg * e)).add(0, 3.1 * k, 0), x.scale(h + .22), UP.scale(.05), z.scale(.05));
            p.box(at.add(x.scale(sg * e)).add(0, 3.1 * k, 0), z.scale(h + .22), UP.scale(.05), x.scale(.05));
            for (int q = -1; q <= 1; q += 2) p.box(at.add(x.scale(sg * e)).add(z.scale(q * e)).add(0, 1.55 * k, 0), x.scale(.1), UP.scale(1.55 * k), z.scale(.1));
        }
    }

    @Override void shot(Pen p, int kind, Vec3 at, Vec3 way, double size, double t, boolean red, long seed) {
        Vec3 d = way.normalize(), s = side(d);
        p.ink(red ? Ramp.CRIMSON : Ramp.PARRY).seed(seed);
        p.board(Cell.GLOW, 0, at, size * 2.2, 0);
        ink(p, FloweryFx.seven(kind), 1, seed);
        for (int i = 0; i < 5; i++) { Vec3 q = Solid.round(s, UP, i * Math.TAU / 5 + t * .3); Solid.leaf(p, k -> at.add(q.scale(.06 + .42 * k)), q.cross(d).normalize().scale(.15), 3, .7); }
        ink(p, Ramp.WHITE, 1, seed); p.box(at, s.scale(.08), UP.scale(.08), d.scale(.08));
        p.ink(FloweryFx.seven(kind), .7); p.streak(at.subtract(d.scale(1.4)), at, .09);
    }

    @Override void beam(Pen p, int kind, Vec3 from, Vec3 to, double half, double t, double life, double light, long seed) {
        Vec3 d = to.subtract(from);
        double l = d.length();
        if (kind == 3) { FloweryFx.pass(p, from.add(0, 1.1, 0), from.lerp(to, .5).add(0, 1.1, 0), to.add(0, 1.1, 0), (int) Math.floorMod(seed, 7L), true, half * 1.6, 2, light, t, life, seed); return; }
        double up = out(t / 3) * (1 - in(span(t, life - 5, life)));
        for (int i = 0; i < l / .85; i++) {
            Vec3 o = from.add(d.scale((i + .5) * .85 / l)).add(side(d.normalize()).scale((chance(seed, i) - .5) * half));
            double h = (3.6 + 2 * chance(seed, i + 40)) * up;
            boolean blue = i % 5 == 2;
            for (int k = 0; k < 4; k++) { ink(p, blue ? Ramp.VOLT : k % 2 == 0 ? Ramp.WHITE : Ramp.PEARL, light, seed + i); p.box(o.add(0, h * (k + .5) / 4, 0), new Vec3(.12, 0, 0), new Vec3(0, h / 8.6, 0), new Vec3(0, 0, .12)); }
            p.ink(Ramp.LEAFY).seed(seed + i);
            p.board(Pen.Sink.LIGHT, Cell.LEAF, i & 3, o.add(.2, h * .8, .1), .24, i);
        }
        FloweryFx.sprout(p, from.lerp(to, .5), half, light, t, seed);
    }

    /** Briars all around. */
    @Override void band(Pen p, Vec3 at, double in, double out, double t, double life, double light, long seed) {
        double m = (in + out) / 2, up = out(t / 3) * (1 - in(span(t, life - 6, life)));
        int n = (int) Math.clamp(m * 3, 8, 46);
        for (int i = 0; i < n; i++) {
            Vec3 o = at.add(polar(i * Math.TAU / n, m + (out - in) * .6 * (chance(seed, i) - .5), 0));
            ink(p, i % 4 == 0 ? Ramp.MOSS : Ramp.LEAFY, light, seed + i);
            p.spike(o, o.add(polar(chance(seed, i + 9) * 6, .5, (1.2 + 1.2 * chance(seed, i + 30)) * up)), .15);
            if (i % 3 == 0) { p.ink(FloweryFx.seven(i / 3)).seed(i); p.board(Pen.Sink.LIGHT, Cell.PETAL, i & 3, o.add(0, 1.3 * up, 0), .3, i); }
        }
    }

    @Override void prop(Pen p, int kind, Vec3 at, double size, double t, double warn, double stay, double light, long seed) { FloweryFx.pad(p, at.add(0, .2, 0), 0, true, t, seed); }

    @Override void crossing(Pen p, Vec3 from, Vec3 to, double half, double light, double t, long seed) {
        int n = (int) Math.floorMod(seed, 7L);
        FloweryFx.dash(p, from, to.subtract(from).normalize(), n, true, light, t, seed);
        Ramp[] own = {FloweryFx.seven(n), FloweryFx.seven(n + 2), Ramp.WHITE};
        MasterFx.crossing(p, from, to, half, own, light, t, seed);
    }

    @Override void crash(Pen p, Vec3 at, double r, double light, double t, long seed) {
        FloweryFx.landing(p, at, 3, true, light, t, 24, seed);
        FloweryFx.petals(p, at.add(0, .6, 0), UP, (int) Math.min(50, 10 + r * 4), Math.min(7, r), .17, true, t, 24, seed);
        if (r > 3) MasterFx.crash(p, at, r, ink, light, t, seed);
    }

    @Override void bolt(Pen p, Vec3 at, double size, double t, double light, long seed) { FloweryFx.star(p, at.add(0, .8, 0), size, seed % 6, t / 10); FloweryFx.petals(p, at.add(0, .6, 0), UP, 14, size, .16, true, t, 20, seed); }

    @Override void aura(Pen p, LivingEntity boss, Vec3 feet, double now, boolean weak) {
        if (weak) return;
        for (int i = 0; i < 14; i++) { double k = (now * .012 + i / 14.) % 1; p.ink(FloweryFx.seven(i), 1 - k).seed(i); p.board(Cell.PETAL, i & 3, feet.add(polar(i * 2.4 + now * .03, 2.6, 6 * k)), .2, now * .05 + i); }
    }
}
