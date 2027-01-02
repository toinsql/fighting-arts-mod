package fightingarts.client;

import fightingarts.*;
import fightingarts.MasterNetwork.Fx;
import fightingarts.client.fx.*;
import fightingarts.client.fx.CombatFx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/**
 * Warnings and blows of the great fights. Gold means that a blade may turn it away, red that the floor must be left.
 * The shapes belong to every style, the inks to one.
 */
final class MasterFx {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1);

    private record Flying(double start, Fx fx) {}
    private static final List<Flying> CRESCENTS = new ArrayList<>();
    private static final List<Flying> SHOTS = new ArrayList<>();
    private static final class Path {
        final Fx fx;
        final List<Vec3> at = new ArrayList<>();
        long last;
        final long born = MC.level.getGameTime();
        Path(Fx fx) { this.fx = fx; }
    }
    private static final java.util.Map<Integer, Path> PATHS = new java.util.HashMap<>();
    private static Flying arena;
    private static double heat;

    private MasterFx() {}

    static void install() {
        FxStage.painter(MasterFx::paint);
    }

    private static Ramp[] inks(StyleId style) { return MasterLook.of(style).ink; }
    private static Cell seal(StyleId style) { return MasterLook.of(style).seal; }

    /** The middle of the sand, or null while nobody fights. */
    static Vec3 middle() { return arena == null ? null : arena.fx.from(); }

    private static Entity actor(int id) { return MC.level == null ? null : MC.level.getEntity(id); }

    static void play(Fx f) {
        if (MC.level == null) return;
        long seed = MC.level.getGameTime() * 31 + f.from().hashCode() + f.kind().ordinal();
        MasterLook look = MasterLook.of(f.style());
        Ramp[] ink = look.ink;
        Vec3 at = f.from();
        double light = FxStage.light(at), life = f.ticks();
        switch (f.kind()) {
            case CIRCLE -> FxStage.play(at, life + 4, (p, t) -> disc(p, at, f.size(), t, life, f.style()));
            case FOLLOW -> {
                Vec3[] spot = {at};
                FxStage.play(at, life + 6, (p, t) -> {
                    Entity prey = actor((int) f.width());
                    if (t < 24 && prey != null) spot[0] = new Vec3(prey.getPosition(p.partial()).x, at.y, prey.getPosition(p.partial()).z);
                    disc(p, spot[0], f.size(), t, 35, f.style());
                });
            }
            case HEAD -> FxStage.play(at, life + 4, (p, t) -> {
                Entity prey = actor((int) f.width());
                Vec3 o = prey == null ? at : new Vec3(prey.getPosition(p.partial()).x, at.y, prey.getPosition(p.partial()).z);
                double k = span(t, 0, life);
                p.ink(Ramp.PARRY, span(t, 0, 3) * (1 - span(t, life, life + 4))).seed(seed);
                p.floor(seal(f.style()), 0, o, f.size() * (1.5 - .5 * out(k)), t * .07);
                p.ring(o.add(0, .07, 0), X, Z, f.size() * (2.4 - 1.5 * k), .12);
            });
            case LANE -> lane(f, at, life);
            case SHOCK -> FxStage.play(at, life + 3, (p, t) -> shock(p, at, f.size() * Math.min(1, t / life), span(t, life - 5, life + 3), ink, light, t, seed));
            case CRESCENT -> CRESCENTS.add(new Flying(MC.level.getGameTime(), f));
            case CROSSING -> {
                FxStage.play(at.lerp(f.to(), .5), 24, (p, t) -> look.crossing(p, at, f.to(), f.width(), light, t, seed));
                shake(.8, 9);
            }
            case GLINT -> FxStage.play(at, life + 5, (p, t) -> glint(p, f, t, life, seed));
            case PHANTOM -> FxStage.play(at, 15, (p, t) -> phantom(p, at, f.to(), ink, t, life, seed));
            case BOLT -> {
                FxStage.play(at, 24, (p, t) -> {
                    look.bolt(p, at, f.size(), t, light, seed);
                    p.ink(ink[2], 1, t / 10).seed(seed);
                    if (t < 10) p.front(at, f.size() * 1.5);
                    p.ink(Ramp.SOOT, 1 - span(t, 12, 24)).seed(seed);
                    p.floor(Cell.CRACK_0, 0, at, f.size() * .9, seed);
                });
                shake(.35, 6);
            }
            case CRASH -> {
                FxStage.play(at, 42, (p, t) -> look.crash(p, at, f.size(), light, t, seed));
                shake(1, 12);
            }
            case BROKEN -> broken(f, ink, seed);
            case QUAKE -> shake(f.size(), f.ticks());
            case RISE -> FxStage.play(at, life + 20, (p, t) -> rise(p, at, f.size(), ink, look.seal, light, t, life, seed));
            case SWEEP -> sweep(f, ink, seed);
            case SHOT -> SHOTS.add(new Flying(MC.level.getGameTime(), f));
            case TRAIL -> {
                Path path = PATHS.computeIfAbsent(f.actor(), i -> new Path(f));
                path.at.add(f.to());
                if (path.at.size() > 26) path.at.removeFirst();
                path.last = MC.level.getGameTime();
            }
            case PROP -> {
                FxStage.play(at, life + f.to().x + 10, (p, t) -> look.prop(p, (int) f.width(), at, f.size(), t, life, f.to().x, light, seed));
            }
            case SAFE -> FxStage.play(at, life + 4, (p, t) -> {
                double in = span(t, 0, 5) * (1 - span(t, life, life + 4)), k = span(t, 0, life);
                p.ink(Ramp.LIME, in).seed(3);
                p.floor(look.seal, 0, at, f.size() * .9, t * .03);
                p.ring(at.add(0, .07, 0), X, Z, f.size(), .14);
                p.ring(at.add(0, .2 + 2.2 * (t * .03 % 1), 0), X, Z, f.size() * .96, .07);
                p.shaft(at, at.add(0, 7, 0), .12 * in);
                // The sand outside grows red.
                p.ink(life - t < 5 ? Ramp.WHITE : Ramp.CRIMSON, in * (.3 + .7 * k)).seed(4);
                for (int i = 0; i < 4; i++) p.ring(f.to().add(0, .06, 0), X, Z, (17) * (1 - ((i / 4. + t * .012) % 1) * .9), .1 + .1 * k);
            });
            case ARM -> FxStage.play(at, life + 5, (p, t) -> {
                double a = f.to().x + f.to().y * Math.min(t, life), fade = span(t, 0, 4) * (1 - span(t, life, life + 5));
                if (f.to().z > 1.5) look.spot(p, at.add(Math.cos(a) * f.size(), 0, Math.sin(a) * f.size()), f.width(), t, fade, seed);
                else look.arm(p, at, new Vec3(Math.cos(a), 0, Math.sin(a)), f.size(), f.width(), Math.signum(f.to().y), f.to().z > 0, t, fade, light, seed);
            });
            case CALL -> MasterHud.call((int) f.size(), f.ticks());
            case WALL -> {
                double speed = f.to().length(), run = 34 / speed;
                Vec3 d = f.to().normalize(), s = new Vec3(-d.z, 0, d.x);
                FxStage.play(at, (int) (life + run) + 6, (p, t) -> {
                    double along = Math.max(0, t - life) * speed;
                    if (t < life) {
                        double a = span(t, 0, 4);
                        p.ink(Ramp.CRIMSON, a).seed(seed);
                        for (int i = 0; i < 4; i++) {
                            double q = ((t * .09 + i / 4.) % 1) * 34, w = Math.sqrt(Math.max(0, 289 - (q - 17) * (q - 17)));
                            Vec3 o = at.add(d.scale(q)).add(0, .08, 0);
                            if (!f.red()) { p.streak(o.subtract(s.scale(w)), o.add(s.scale(w)), .07); continue; }
                            if (f.size() - f.width() > -w) p.streak(o.subtract(s.scale(w)), o.add(s.scale(f.size() - f.width())), .07);
                            if (f.size() + f.width() < w) p.streak(o.add(s.scale(f.size() + f.width())), o.add(s.scale(w)), .07);
                        }
                        if (f.red()) {
                            p.ink(Ramp.LIME, a * .8);
                            for (int i = -1; i <= 1; i += 2) { Vec3 o = at.add(s.scale(f.size() + i * f.width())).add(0, .09, 0); p.streak(o.add(d.scale(2)), o.add(d.scale(32)), .08); }
                        }
                    }
                    double w = Math.sqrt(Math.max(1, 289 - (along - 17) * (along - 17))), up = t < life ? in(t / life) * .5 : 1, gone = span(t, life + run - 4, life + run + 5);
                    look.wall(p, at.add(d.scale(along)), d, s, w, f.size(), f.red() ? f.width() : 0, up, gone, t, light, seed);
                });
            }
            case BAND -> FxStage.play(at, life + 22, (p, t) -> {
                double in = f.width(), out = f.size(), a = span(t, 0, 4) * (1 - span(t, life, life + 3)), k = span(t, 0, life);
                if (a > 0) {
                    p.ink(Ramp.CRIMSON, a).seed(seed);
                    p.ring(at.add(0, .07, 0), X, Z, out - .1, .12);
                    if (in > .2) p.ring(at.add(0, .07, 0), X, Z, in + .1, .12);
                    p.ink(life - t < 5 ? Ramp.WHITE : Ramp.CRIMSON, a * (.25 + .5 * k)).seed(seed + 1);
                    p.ring(at.add(0, .06, 0), X, Z, (in + out) / 2, (out - in) * .5 * k);
                }
                if (t > life) look.band(p, at, in, out, t - life, 22, light, seed);
            });
            case SECTOR -> FxStage.play(at.add(polar(f.to().x, f.size() * .5, 0)), life + 21, (p, t) -> look.sector(p, at, f.to().x, f.to().y, f.size(), f.red(), t, life, light, seed));
            case FIELD -> FxStage.play(at, life, (p, t) -> look.field(p, (int) f.width(), at, f.size(), t, life, light, seed));
            case BEAM -> {
                FxStage.play(at.lerp(f.to(), .5), life, (p, t) -> look.beam(p, (int) f.width(), at, f.to(), f.size(), t, life, light, seed));
                shake(.8, 9);
            }
            case BLADE -> {
                FxStage.play(at, life + f.width() + 6, (p, t) -> blade(p, at, f.size(), ink, light, t, life, f.width(), seed));
                FxStage.play(at, life, 24, (p, t) -> crash(p, at, 1.5, ink, light, t, seed));
            }
            case ARENA -> {
                if (arena == null || arena.fx.actor() != f.actor()) heat = 0;
                arena = new Flying(MC.level.getGameTime(), f);
                if (f.width() >= 3) shake(1.2, 24);
            }
        }
    }

    private static void shake(double force, double ticks) {
        if (MC.player == null) return;
        for (int i = 0; i * 3 < ticks; i++) {
            double k = force * (1 - i * 3 / ticks), way = i % 2 == 0 ? 1 : -1;
            CombatCamera.play(new CombatCamera.Beat(i * 3, .8, 2.2, new CombatCamera.Push(.5 * way * k, 1.1 * k, 1.3 * -way * k, 0, 0, .05 * way * k, .10 * k)), MC.level.getGameTime());
        }
    }

    // ------------------------------------------------------------------ warnings

    private static void disc(Pen p, Vec3 at, double r, double t, double life, StyleId style) {
        double in = span(t, 0, 4), gone = span(t, life, life + 4), k = span(t, 0, life);
        if (gone >= 1) return;
        boolean now = life - t < 5;
        p.ink(Ramp.CRIMSON, in * (1 - gone)).seed(7);
        p.floor(seal(style), 0, at, r * .94, t * .03);
        Vec3 o = at.add(0, .06, 0);
        p.ring(o, X, Z, r, .13);
        // The inner ring runs out. Where it meets the edge the blow falls.
        p.ink(now ? Ramp.WHITE : Ramp.CRIMSON, in * (1 - gone)).seed(9);
        p.ring(o.add(0, .01, 0), X, Z, Math.max(.05, r * k), .09 + .22 * k);
    }

    private static void lane(Fx f, Vec3 from, double life) {
        Vec3 to = f.to(), d = to.subtract(from).multiply(1, 0, 1), dir = d.normalize(), s = side(dir);
        double length = d.length(), half = f.width();
        FxStage.play(from.lerp(to, .5), life + 3, (p, t) -> {
            double in = span(t, 0, 3), k = span(t, 0, life), a = in * (1 - span(t, life, life + 3));
            Vec3 o = from.add(0, .07, 0);
            p.ink(Ramp.CRIMSON, a).seed(5);
            for (int i = -1; i <= 1; i += 2) p.scratch(o.add(s.scale(half * i)), o.add(s.scale(half * i)).add(dir.scale(length * out(t / 4))), s.scale(.08), true);
            p.ink(life - t < 5 ? Ramp.WHITE : Ramp.CRIMSON, a * (.35 + .4 * k)).seed(6);
            p.scratch(o, o.add(dir.scale(length * out(t / 4))), s.scale(half * k), true);
            p.ink(Ramp.CRIMSON, a).seed(8);
            for (int i = 0; i < length / 2.2; i++) {
                double u = (i * 2.2 + t * .22) % length;
                Vec3 tip = o.add(dir.scale(u + .55));
                for (int w = -1; w <= 1; w += 2) p.scratch(tip, tip.subtract(dir.scale(.55)).add(s.scale(.5 * w)), s.scale(.05), true);
            }
        });
    }

    private static void glint(Pen p, Fx f, double t, double life, long seed) {
        if (!(actor(f.actor()) instanceof LivingEntity e)) return;
        double scale = e.getScale();
        Vec3 look = Vec3.directionFromRotation(0, e.yBodyRot), s = side(look);
        Vec3 at = e.getPosition(p.partial()).add(0, e.getBbHeight() * .72, 0).add(look.scale(.45 * scale)).add(s.scale(.35 * scale));
        // Small while the blade waits, a star in the last moment in which a parry still works.
        double near = span(t, life - 7, life - 3), fade = 1 - span(t, life - 1, life + 3);
        Ramp ramp = f.red() ? Ramp.CRIMSON : Ramp.PARRY;
        double size = (.16 + .9 * Math.sin(Math.PI * .5 * near)) * Math.sqrt(scale) * fade;
        if (t < 3 || size <= .01) return;
        p.ink(ramp, .5 + .5 * near).seed(seed);
        Vec3 h = p.right.scale(size * 1.5), v = p.up.scale(size);
        p.shaft(at.subtract(h), at.add(h), .05 * size + .012);
        p.shaft(at.subtract(v), at.add(v), .05 * size + .012);
        p.board(Cell.TWINKLE, frame(Cell.TWINKLE, .5), at, size * .55, t * .1);
        if (near > 0 && near < 1) {
            p.ink(ramp, 1, near).seed(seed + 1);
            p.ring(at, p.right, p.up, size * 1.3, .06);
        }
    }

    // ------------------------------------------------------------------ blows

    private static void shock(Pen p, Vec3 at, double r, double gone, Ramp[] ink, double light, double t, long seed) {
        if (r < .3) return;
        double high = 1.1 * (1 - .5 * gone);
        int n = Math.clamp((int) (r * 9), 30, 130);
        for (int layer = 0; layer < 2; layer++) {
            Rib[] ribs = new Rib[n + 1];
            for (int i = 0; i <= n; i++) {
                double a = Math.TAU * i / n, h = high * (.62 + .25 * Math.sin(a * 9 + t * .6 + layer * 2) + .18 * Math.sin(a * 23 - t));
                Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a));
                // A wave that leans forward over its own foot.
                ribs[i] = new Rib(at.add(d.scale(r - .55 - .3 * layer)).add(0, .02, 0), at.add(d.scale(r + .15 - .5 * layer)).add(0, h * (1 - .35 * layer), 0), 1, gone + .08 * layer);
            }
            p.ink(layer == 0 ? ink[0] : ink[2]).seed(seed + layer);
            p.wake(ribs);
        }
        p.ink(Ramp.CRIMSON, 1 - gone).seed(seed + 5);
        p.ring(at.add(0, .06, 0), X, Z, r + .2, .10);
        p.ink(Ramp.DUSTY).place(light);
        for (int i = 0; i < 10; i++) {
            double a = i * Math.TAU / 10 + Math.floor(t / 2) * .7;
            p.dust(at.add(Math.cos(a) * r, 0, Math.sin(a) * r), .4, 1, .3, (t % 2) / 2 * .5 + .2, seed + i + (long) (t / 2) * 11);
        }
    }

    private static void paint(Pen p, float partial) {
        if (MC.level == null) { CRESCENTS.clear(); SHOTS.clear(); PATHS.clear(); arena = null; return; }
        double now = p.now;
        edge(p, now);
        StyleBoss boss = MasterHud.boss();
        if (boss != null && boss.beast() && !boss.isInvisible()) {
            Vec3 feet = boss.getPosition(p.partial());
            MasterLook.of(boss.style()).body(p, boss, feet, now, FxStage.light(feet.add(0, 2, 0)), MasterLook.Act.of(boss, now));
        }
        if (boss != null && boss.isAlive() && !boss.isInvisible() && boss.form() == 1 && boss.phase() >= 2 && boss.state() != StyleBoss.YIELDED)
            MasterLook.of(boss.style()).aura(p, boss, boss.getPosition(p.partial()), now, boss.state() == StyleBoss.BROKEN);
        SHOTS.removeIf(c -> now - c.start > c.fx.ticks() || now < c.start - 40);
        for (Flying c : SHOTS) {
            double t = Math.max(0, now - c.start);
            MasterLook.of(c.fx.style()).shot(p, (int) c.fx.width(), c.fx.from().add(c.fx.to().scale(t)), c.fx.to(), c.fx.size(), t, c.fx.red(), c.fx.hashCode());
        }
        PATHS.values().removeIf(c -> now - c.last > 14 || now < c.born - 40);
        for (Path c : PATHS.values()) {
            List<Vec3> way = new ArrayList<>(c.at);
            // Between two messages the body goes on as it came.
            double on = Math.min(1, now - c.last);
            if (way.size() > 2) way.add(way.getLast().add(way.getLast().subtract(way.get(way.size() - 2)).scale(now - c.last > 2 ? 0 : on)));
            MasterLook.of(c.fx.style()).trail(p, (int) c.fx.width(), way, c.fx.size(), span(now - c.last, 2, 14), now - c.born, c.fx.actor());
        }
        CRESCENTS.removeIf(c -> now - c.start > c.fx.ticks() + 4 || now < c.start - 40);
        for (Flying c : CRESCENTS) {
            double t = Math.max(0, now - c.start);
            Vec3 way = c.fx.to(), at = c.fx.from().add(way.scale(Math.min(t, c.fx.ticks()))), d = way.normalize(), s = side(d);
            double fade = span(t, c.fx.ticks() - 2, c.fx.ticks() + 4), half = c.fx.size() * Math.min(1, .5 + t * .12);
            Ramp[] ink = inks(c.fx.style());
            long seed = c.fx.hashCode();
            Vec3 mid = at.add(0, .55, 0);
            MasterLook.of(c.fx.style()).wave(p, mid, d, s, half, t, fade, seed);
            p.ink(Ramp.PARRY, 1 - fade).seed(seed + 4);
            p.board(Cell.TWINKLE, p.loop(Cell.TWINKLE, .5, 0), mid.add(d.scale(.5)), .3, now * .2);
            p.ink(ink[2], .9, fade);
            for (int i = 0; i < 9; i++) {
                double u = (chance(seed, i) - .5) * 2 * half;
                Vec3 o = at.add(s.scale(u)).add(0, .1 + .8 * chance(seed, i + 20), 0).subtract(d.scale(1 + chance(seed, i + 40) * 1.6));
                p.streak(o.subtract(d.scale(1.5)), o, .035);
            }
            p.ink(Ramp.DUSTY).place(FxStage.light(at));
            for (int i = 0; i < 3; i++) p.dust(at.subtract(d.scale(1 + i)), half * .5, 3, .32, .25 + .22 * i, seed + i + (long) t);
        }
    }

    static void crossing(Pen p, Vec3 from, Vec3 to, double half, Ramp[] ink, double light, double t, long seed) {
        Vec3 d = to.subtract(from).normalize(), s = side(d);
        double l = from.distanceTo(to), burn = span(t, 6, 22);
        for (int i = 0; i < 3; i++) {
            double w = (i - 1) * .9, run = out((t - i * .5) / 3);
            if (run <= 0) continue;
            int n = 30;
            Rib[] ribs = new Rib[n + 1];
            for (int k = 0; k <= n; k++) {
                double u = run * k / n, c = Math.sin(Math.PI * Math.clamp(u, .02, .98));
                Vec3 o = from.add(d.scale(l * u)).add(0, 1.15 + .35 * (i - 1) + .2 * Math.sin(u * 5 + i), 0), v = turn(s, UP, w);
                ribs[k] = new Rib(o.subtract(v.scale(half * .55 * c)), o.add(v.scale(half * .85 * c)), 1, burn * (1.15 - .4 * u));
            }
            p.ink(ink[i]).seed(seed + i);
            p.wake(ribs);
        }
        if (t < 7) {
            p.ink(Ramp.WHITE, 1, span(t, 2, 7)).seed(seed);
            p.shaft(from.add(0, 1.2, 0), from.lerp(to, out(t / 2)).add(0, 1.2, 0), .09);
        }
        // The ground opens a moment later, as if it had not noticed.
        if (t > 4) {
            p.ink(Ramp.INK, 1 - span(t, 16, 24)).seed(seed);
            p.scratch(from.add(0, .05, 0), from.lerp(to, out((t - 4) / 4)).add(0, .05, 0), s.scale(.12), false);
            p.ink(ink[1]);
            for (int i = 0; i < 6; i++) p.sparks(from.lerp(to, (i + .5) / 6).add(0, .3, 0), UP, .8, 7, 1.8, t - 4 - i * .4, 11, .025, seed + i);
        }
        p.ink(Ramp.DUSTY).place(light);
        for (int i = 0; i < l / 1.6; i++) p.dust(from.add(d.scale(i * 1.6)), .7, 3, .36, (t - i * .25) / 15, seed + i * 7);
    }

    /** An arm of air, a blade of light, and then the cut. */
    private static void phantom(Pen p, Vec3 from, Vec3 to, Ramp[] ink, double t, double wait, long seed) {
        Vec3 d = to.subtract(from).multiply(1, 0, 1).normalize(), s = side(d);
        Vec3 hand = from.add(0, 1.5, 0);
        if (t < wait) {
            double k = t / wait;
            p.ink(Ramp.PARRY, k).seed(seed);
            p.shaft(hand.subtract(d.scale(.2)), hand.add(s.scale(-.5)).add(0, 1.0, 0), .05 + .03 * k);
            p.board(Cell.TWINKLE, frame(Cell.TWINKLE, k), hand.add(s.scale(-.5)).add(0, 1, 0), .35 * k, 0);
            return;
        }
        double k = (t - wait) / 8;
        p.ink(ink[1]).seed(seed);
        p.slash(from.lerp(to, .25).add(0, 1.1, 0), turn(s, UP, .5), d, 2.4, 2.2, -.2, Math.PI + .2, .4, k, 0);
        p.ink(ink[0]).seed(seed + 3);
        p.slash(from.lerp(to, .25).add(0, 1.0, 0), turn(s, UP, .5), d, 2.1, 1.9, 0, Math.PI, .22, k - .05, 0);
    }

    private static void sweep(Fx f, Ramp[] ink, long seed) {
        if (!(actor(f.actor()) instanceof LivingEntity e)) return;
        Vec3 d = flat(f.to()), s = side(d);
        double scale = e.getScale(), reach = f.size() * .92 + (scale - 1) * 1.1, lean = f.width() >= 0 ? .34 : -.34;
        Vec3 o = f.from().add(0, e.getBbHeight() * .55, 0).add(d.scale(.2));
        FxStage.play(o, 14, (p, t) -> {
            double k = t / 12;
            Vec3 across = turn(s, UP, lean).scale(f.width() >= 0 ? 1 : -1);
            p.ink(ink[0]).seed(seed);
            p.slash(o, across, d, reach, reach, -.35, Math.PI + .25, .34 + .1 * scale, k, .1);
            p.ink(ink[1]).seed(seed + 2);
            p.slash(o.add(0, .12, 0), across, d, reach * 1.04, reach * 1.04, -.2, Math.PI + .15, .10, k * 1.1, .1);
        });
    }

    static void crash(Pen p, Vec3 at, double r, Ramp[] ink, double light, double t, long seed) {
        p.ink(Ramp.SOOT, 1 - span(t, 26, 42)).seed(seed);
        p.floor(seed % 2 == 0 ? Cell.CRACK_0 : Cell.CRACK_1, 0, at, r * 1.15 * out(t / 3), chance(seed, 1) * 6);
        if (t < 12) {
            p.ink(ink[0], 1, t / 12).seed(seed);
            p.front(at, r * 1.7);
            for (int i = 0; i < 2; i++) {
                double k = (t - i * 1.5) / 10;
                if (k <= 0 || k >= 1) continue;
                p.ink(ink[1 + i], 1, ease(k) * .96).seed(seed + i);
                p.ring(at.add(0, .2 + .5 * i, 0), X, Z, .6 + (r * 1.15 - .2) * out(k), .4 * (1 - k) + .03, .4 * (1 - k));
            }
        }
        // Blades of wind climb out of the floor in a crown.
        for (int i = 0; i < 11 && t < 14; i++) {
            double a = i * Math.TAU / 11 + chance(seed, i) * .4, k = t / (8 + 5 * chance(seed, i + 9));
            if (k >= 1) continue;
            Vec3 o = at.add(polar(a, r * (.35 + .5 * out(k)), 0));
            p.ink(ink[i % 3], 1, ease(k));
            p.streak(o.add(0, 2.2 * k, 0), o.add(polar(a, .5 * k, .8 + 3.4 * out(k))), .07 * (1 - k) + .01);
        }
        p.ink(ink[1]);
        p.sparks(at.add(0, .3, 0), UP, 1.3, 34, 4, t, 16, .034, seed);
        p.ink(Ramp.DUSTY).place(light);
        CombatFx.bits(p, Sink.SMOKE, Cell.ROCK, at, UP, 1.1, 18, 3.4, t, 22, .12, .95, seed);
        p.dust(at, r * 1.25, 20, .7, t / 26, seed);
    }

    private static void broken(Fx f, Ramp[] ink, long seed) {
        Vec3 at = f.from();
        double high = f.size();
        FxStage.play(at, CombatFx.PARRY, (p, t) -> CombatFx.parry(p, at.add(0, high * .6, 0), p.look, ink[0], t, seed));
        FxStage.play(at, f.ticks(), (p, t) -> {
            Entity e = actor(f.actor());
            if (e == null) return;
            // The opening shines: here a great blow counts.
            Vec3 o = e.getPosition(p.partial()).add(0, high * .42, 0);
            double a = Math.min(span(t, 6, 12), 1 - span(t, f.ticks() - 8, f.ticks())), pulse = .5 + .5 * Math.sin(t * .35);
            p.ink(Ramp.PARRY, a * (.5 + .4 * pulse)).seed(seed);
            p.ring(o, p.right, p.up, .55 + .12 * pulse, .06);
            p.board(Cell.TWINKLE, p.loop(Cell.TWINKLE, .3, 0), o, .35, 0);
            for (int i = 0; i < 7; i++) {
                double c = (t * .05 + chance(seed, i)) % 1;
                p.ink(Ramp.SPARK, a * (1 - c));
                p.board(Cell.TWINKLE, frame(Cell.TWINKLE, c), o.add(polar(i * 2.4, .7, -.4 + 1.3 * c)), .10, 0);
            }
        });
        shake(.9, 9);
    }

    /** A sword as tall as a house: it hangs, falls, and stays. */
    private static void blade(Pen p, Vec3 at, double high, Ramp[] ink, double light, double t, double wait, double stay, long seed) {
        double fall = span(t, wait - 5, wait), gone = span(t, wait + stay - 2, wait + stay + 6), in = span(t, 2, 9);
        if (in <= 0 || gone >= 1) return;
        double turn = chance(seed, 3) * Math.PI, sway = t > wait ? Math.exp(-(t - wait) * .25) * Math.sin(t * 1.9) * .12 : 0;
        Vec3 tip = at.add(0, 15 * (1 - fall * fall) - .5, 0), up = new Vec3(.10 * Math.cos(seed) + sway, 1, .10 * Math.sin(seed)).normalize();
        double blade = high * .74, half = high * .062;
        // Solid steel: an edge on both sides, a guard and a wrapped handle. It sinks into the floor in the end.
        tip = tip.subtract(up.scale(high * 1.05 * gone));
        Vec3 s = polar(turn, 1, 0), flat = s.cross(up).normalize(), guard = tip.add(up.scale(blade)), low = tip.add(up.scale(high * .12));
        double lit = Math.max(.45, light);
        p.ink(Ramp.STEEL).place(lit);
        p.box(low.lerp(guard, .5), s.scale(half), up.scale(low.distanceTo(guard) / 2), flat.scale(half * .22));
        p.spike(low, tip, half * 1.1);
        p.ink(Ramp.INK).place(lit);
        p.box(low.lerp(guard, .55), s.scale(half * .3), up.scale(low.distanceTo(guard) * .42), flat.scale(half * .28));
        p.ink(Ramp.GOLD).place(lit);
        p.box(guard, s.scale(half * 2.4), up.scale(half * .3), flat.scale(half * .7));
        p.ink(ink[0]).place(lit);
        p.box(guard.lerp(tip.add(up.scale(high)), .5), s.scale(half * .42), up.scale(high * .13), flat.scale(half * .42));
        if (fall > 0 && t < wait + 3) {
            p.ink(ink[1], 1 - span(t, wait, wait + 3));
            p.streak(at.add(0, 17, 0), tip, half * 1.2);
        }
        // Before the end all of them start to sing.
        double sing = span(t, wait + stay - 20, wait + stay);
        if (sing > 0) {
            p.ink(ink[1], sing * (1 - gone)).seed(seed + 6);
            p.ring(at.add(0, .3 + blade * ((t * .07) % 1), 0), X, Z, .5 + half, .08);
            p.shaft(low, guard, half * .12 * sing);
        }
    }

    /** Flames around the sand: low at first, a wall in the end. */
    private static void edge(Pen p, double now) {
        if (arena == null) return;
        StyleBoss boss = MasterHud.boss();
        boolean on = boss != null && boss.getId() == arena.fx.actor();
        if (!on && now - arena.start > 10 && (heat -= .03) <= 0) { arena = null; return; }
        double want = arena.fx.width();
        if (on) heat += Math.clamp(want - heat, -.05, .05);
        double level = Math.max(0, heat), r = arena.fx.size() + .6, high = .35 + .32 * level * level;
        Vec3 o = arena.fx.from().add(0, .02, 0);
        Ramp[] ink = inks(arena.fx.style());
        int n = 96, layers = level > 1.5 ? 3 : 2;
        for (int layer = 0; layer < layers; layer++) {
            Rib[] ribs = new Rib[n + 1];
            for (int i = 0; i <= n; i++) {
                double a = Math.TAU * i / n, w = now * (.16 + .05 * layer);
                double h = high * (.55 + .28 * Math.sin(a * 11 + w + layer * 2) + .22 * Math.sin(a * 29 - w * 1.7) + .16 * Math.sin(a * 5 + w * .6)) * (1 - .22 * layer);
                Vec3 d = polar(a, 1, 0);
                ribs[i] = new Rib(o.add(d.scale(r + layer * .35)), o.add(d.scale(r + .25 + layer * .35 + .1 * h)).add(0, Math.max(.05, h), 0), Math.min(1, level), .12 + .1 * layer);
            }
            p.ink(ink[layer], Math.min(1, level)).seed(layer * 7L);
            p.wake(ribs);
        }
        p.ink(ink[1], Math.min(1, level));
        p.ring(o.add(0, .05, 0), X, Z, r - .15, .07);
        // Sparks climb out of the fire, more of them the hotter it is.
        for (int i = 0; i < 14 * level; i++) {
            double life = 34 + 20 * chance(i, 2), c = (now + 60 * chance(i, 5)) % life / life;
            long round = (long) ((now + 60 * chance(i, 5)) / life);
            Vec3 at = o.add(polar(Math.TAU * chance(round * 31 + i, 1), r - 2.5 * chance(round + i, 4), .2 + (2 + 2.4 * level) * c));
            p.ink(ink[i % 2], 1 - c);
            p.board(Cell.TWINKLE, frame(Cell.TWINKLE, c), at, .12 + .05 * level, c * 3);
        }
    }

    /** The full strength comes up in a storm. */
    private static void rise(Pen p, Vec3 at, double r, Ramp[] ink, Cell seal, double light, double t, double life, long seed) {
        double grow = ease(t / life), end = span(t, life, life + 20);
        for (int i = 0; i < 6; i++) {
            double high = .3 + i * .95 * (.5 + .5 * grow), wide = (1.3 + .55 * i) * (.5 + .7 * grow) * (1 + .7 * end);
            int n = 34;
            Rib[] ribs = new Rib[n + 1];
            for (int k = 0; k <= n; k++) {
                double a = t * (.34 - .02 * i) + i * 1.3 + Math.PI * 1.5 * k / n;
                ribs[k] = new Rib(at.add(polar(a, wide * .9, high)), at.add(polar(a, wide, high + .8 * Math.sin(Math.PI * k / n))), 1, end + (1 - span(t, i * 4, i * 4 + 8)) + .15 * (1 - k / (double) n));
            }
            p.ink(ink[i % 3]).seed(seed + i);
            p.wake(ribs);
        }
        if (t < life) for (int i = 0; i < 4; i++) if (chance((long) (t * .6) + i * 91, 3) > .55) {
            double a = chance((long) (t * .6), i) * Math.TAU;
            p.ink(ink[2]);
            p.bolt(at.add(polar(a, .8, 5 + 2 * grow)), at.add(polar(a + .8, 2.5 + r * .3 * grow, .05)), .07, (long) (t * .6) + i, .9, 2);
        }
        p.ink(ink[2], .8 * (1 - end)).seed(seed);
        p.floor(seal, 0, at, r * .62 * grow, t * .05);
        p.ink(Ramp.DUSTY).place(light);
        for (int i = 0; i < 4; i++) p.dust(at, 2 + 4 * grow, 5, .5, ((t * .06 + i * .25) % 1), seed + i);
        if (t > life && t < life + 12) {
            p.ink(ink[1], 1, (t - life) / 12).seed(seed);
            p.front(at, r * 1.6);
        }
    }
}
