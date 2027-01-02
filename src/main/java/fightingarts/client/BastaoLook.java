package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fightingarts.StyleBoss;
import fightingarts.client.fx.*;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/** Bastao: gold in old stone, and a mountain that stands up. */
final class BastaoLook extends MasterLook {
    BastaoLook() { super(Cell.SEAL_ROOTS, Ramp.GOLD, Ramp.DUSTY, Ramp.BARK); }

    /** A piece of rock out of crooked boxes. */
    private static void rock(Pen p, Vec3 at, double r, double turn, double light, double gone, long seed) {
        for (int i = 0; i < 4; i++) {
            Vec3 a = polar(turn + i * 1.3, 1, .7 * Math.sin(turn * .7 + i * 2)).normalize(), b = side(a), c = b.cross(a).normalize();
            p.ink(i == 3 ? Ramp.BARK : Ramp.DUSTY, 1, gone).place(Math.max(.3, light) * (.62 + .11 * i)).seed(seed + i);
            double w = r * (.5 + .16 * chance(seed, i));
            p.box(at.add(a.scale(i == 0 ? 0 : r * .3)), a.scale(w), b.scale(w * .9), c.scale(w * .82));
        }
        p.ink(Ramp.GOLD, 1, gone).seed(seed);
        for (int i = 0; i < 3; i++) { Vec3 a = polar(turn + i * 2.1, r * .74, r * .5 * Math.sin(turn + i * 2)); p.streak(at.add(a), at.add(a.yRot(.7f)), r * .07); }
    }

    private static void column(Pen p, Vec3 a, Vec3 b, double r, double light, double gone, long seed) {
        Vec3 d = b.subtract(a);
        double l = d.length();
        if (l < .2) return;
        d = d.scale(1 / l);
        Vec3 x = side(d), y = d.cross(x);
        int n = Math.max(2, (int) (l / 1.5));
        for (int i = 0; i < n; i++) {
            double u = (i + .5) / n, w = r * (.86 + .2 * chance(seed, i)), roll = .3 * i;
            p.ink(i % 3 == 0 ? Ramp.BARK : Ramp.DUSTY, 1, gone).place(Math.max(.3, light) * (.7 + .3 * chance(seed, i + 30))).seed(seed + i);
            p.box(a.add(d.scale(l * u)), turn(x, y, roll).scale(w), turn(x, y, roll + Math.PI / 2).scale(w), d.scale(l / n * .52));
            if (i % 2 == 1) { p.ink(Ramp.GOLD, 1, gone).seed(seed + i); p.box(a.add(d.scale(l * (i + 1.) / n)), x.scale(r * 1.1), y.scale(r * 1.1), d.scale(.09)); }
        }
    }

    @Override void shot(Pen p, int kind, Vec3 at, Vec3 way, double size, double t, boolean red, long seed) {
        Vec3 d = way.normalize(), s = side(d), u = s.cross(d);
        rock(p, at, size * 1.05, t * .32 + seed % 7, .8, 0, seed);
        for (int i = 0; i < 3; i++) { Vec3 off = turn(s, u, i * 2.1 + t * .4).scale(size * .7); p.ink(i == 0 ? Ramp.WHITE : Ramp.GOLD).seed(seed + i); p.streak(at.add(off).subtract(d.scale(1.6 + 2.4 * size)), at.add(off), .05 + .1 * size); }
        p.ink(Ramp.PARRY, .9);
        p.ring(at, p.right, p.up, size * 1.5, .07);
        p.ink(Ramp.DUSTY).place(.7);
        for (int i = 1; i < 4; i++) p.dust(at.subtract(way.scale(i * 1.3)), size * .5, 2, .25 + .2 * size, i * .24, seed + i);
    }

    @Override void prop(Pen p, int kind, Vec3 at, double r, double t, double warn, double stay, double light, long seed) {
        double down = ease(span(t, warn + stay, warn + stay + 8));
        if (kind == 1) {
            // A wall to hide behind. Green on the side on which there is room.
            double up = out(t / warn) * (1 - down);
            if (up < .03) return;
            Vec3 mid = MasterFx.middle(), f = mid == null ? new Vec3(0, 0, 1) : flat(at.subtract(mid)), s = side(f);
            for (int i = -1; i <= 1; i++) {
                double h = (i == 0 ? 2.5 : 1.9) * up;
                p.ink(i == 0 ? Ramp.DUSTY : Ramp.BARK).place(Math.max(.4, light) * .9).seed(seed + i);
                p.box(at.add(s.scale(i * 1.25)).add(f.scale(-.25 * Math.abs(i))).add(0, h - .1, 0), s.scale(.68), UP.scale(h), f.scale(.5 + .1 * (i + 1)));
                p.ink(Ramp.GOLD, .9).seed(seed + i);
                p.box(at.add(s.scale(i * 1.25)).add(f.scale(-.25 * Math.abs(i))).add(0, h * 1.3, 0), s.scale(.7), UP.scale(.07), f.scale(.63 + .1 * (i + 1)));
            }
            p.ink(Ramp.DUSTY).place(light);
            if (t < 16) p.dust(at, 1.8, 12, .6, t / 16, seed);
            return;
        }
        if (t < warn) {
            p.ink(Ramp.GOLD, span(t, 0, 4)).seed(seed);
            p.floor(Cell.CRACK_1, 0, at, r * (.5 + .45 * t / warn), seed % 6);
            for (int i = 0; i < 6; i++) rock(p, at.add(polar(i * 1.05 + seed, r * .6, .1 + .35 * Math.abs(Math.sin(t * .8 + i)) * t / warn)), .14, t * .3 + i, light, 0, seed + i);
            return;
        }
        double k = t - warn, up = out(k / 3) * (1 - down);
        int n = r > 3.4 ? 9 : 6;
        for (int i = 0; i < n; i++) {
            double a = i * Math.TAU / n + chance(seed, i) * .5, q = i == 0 ? 0 : r * (.45 + .35 * chance(seed, i + 9)), h = (i == 0 ? 3.6 : 1.8 + 1.5 * chance(seed, i + 20)) * up * (r > 3.4 ? 1.35 : 1);
            Vec3 o = at.add(polar(a, q, -.2));
            column(p, o, o.add(polar(a, .35 * h * (i == 0 ? .1 : 1), h)), r * (i == 0 ? .27 : .18), light, down, seed + i);
        }
        BastaoFx.erupt(p, at, r, light, k, stay + 8, seed);
    }

    @Override void beam(Pen p, int kind, Vec3 from, Vec3 to, double half, double t, double life, double light, long seed) {
        Vec3 d = to.subtract(from), dir = flat(d), s = side(dir);
        double far = d.horizontalDistance(), gone = ease(span(t, life * .6, life));
        if (kind == 2) {
            // The stick flies, and turns over itself while it does.
            double k = Math.min(1, (t + .5) / 5);
            Vec3 at = from.lerp(to, k).add(0, 1.1 * (1 - k) + .5 + Math.sin(Math.PI * k), 0), lay = dir.scale(Math.cos(t * 1.7)).add(0, Math.sin(t * 1.7), 0);
            if (t < 7) { p.ink(Ramp.BARK).place(.9).seed(seed); Vec3 v = s.cross(lay); p.box(at, lay.scale(1.3), s.scale(.09), v.scale(.09)); p.ink(Ramp.GOLD); for (int i = -1; i <= 1; i += 2) p.box(at.add(lay.scale(1.2 * i)), lay.scale(.16), s.scale(.13), v.scale(.13)); p.ink(Ramp.GOLD, .8).seed(seed); p.ring(at, dir, UP, 1.3, .16); }
            p.ink(Ramp.GOLD, 1, ease(t / life)).seed(seed);
            p.streak(from.add(0, 1, 0), at, .3);
            p.ink(Ramp.WHITE, 1, ease(t / life)).seed(seed + 1);
            p.streak(from.add(0, 1, 0), at, .12);
            if (t > 4) BastaoFx.burst(p, to.add(0, .4, 0), 1.3, true, true, light, t - 4, life - 4, seed);
            return;
        }
        if (kind == 1) {
            double w = (1 - in(Math.min(1, (t + .7) / 2.2))) * .9;
            Vec3 lay = dir.scale(Math.cos(w)).add(0, Math.sin(w), 0), foot = from.add(dir.scale(1.5)).add(0, half * .45, 0);
            column(p, foot, foot.add(lay.scale(far - 1.5)), half * .62, light, gone, seed);
            if (t > 1.5) BastaoFx.fallen(p, from.add(dir.scale(1.5)), to, half * 1.4, false, light, t - 1.5, 26, seed);
            return;
        }
        for (double x = .8; x < far; x += 1.5) {
            double own = t - x * .16;
            if (own <= 0) continue;
            double up = out(own / 2.5) * (1 - ease(span(own, 9, 15))), h = (1.1 + 1.3 * chance(seed, (int) (x * 3))) * (half > 1.15 ? 1.2 : 1);
            int i = (int) (x * 10);
            for (int k = -1; k <= 1; k += 2) {
                Vec3 o = from.add(dir.scale(x + .4 * k)).add(s.scale(k * half * (.2 + .5 * chance(seed, i + k)))).add(0, -.15, 0), tip = o.add(s.scale(k * .4 * h)).add(dir.scale(.5 * h)).add(0, h * up, 0);
                p.ink(k < 0 ? Ramp.DUSTY : Ramp.BARK).place(Math.max(.35, light) * (.75 + .25 * chance(seed, i))).seed(seed + i + k);
                if (up > .05) p.spike(o, o.lerp(tip, 1).add(0, .2 * up, 0), .48 * (.6 + .4 * up));
            }
        }
        p.ink(Ramp.GOLD, 1, ease(t / life)).seed(seed);
        p.rift(from.add(0, .07, 0), to.add(0, .07, 0), s, half * .45, .35);
        p.ink(Ramp.DUSTY).place(light);
        for (int i = 0; i * 2.4 < far; i++) p.dust(from.add(dir.scale(i * 2.4 + 1)), half * .8, 3, .55, (t - i * .35) / 17, seed + i);
    }

    /** The pillar that he pulls over the sand. */
    @Override void arm(Pen p, Vec3 at, Vec3 d, double length, double half, double way, boolean high, double t, double fade, double light, long seed) {
        Vec3 o = at.add(0, half * .8, 0), back = new Vec3(-d.z, 0, d.x).scale(-way);
        column(p, o.add(d.scale(2)), o.add(d.scale(2 + (length - 2) * fade)), half * .85, light, 1 - fade, seed);
        for (int i = 1; i < 6; i++) { p.ink(i % 2 == 0 ? Ramp.GOLD : Ramp.WHITE, fade * .7 * (1 - i / 6.)).seed(seed + i); p.streak(o.add(d.scale(2)).add(back.scale(i * .2)), o.add(d.scale(length)).add(back.scale(i * .8)), half * .5); }
        p.ink(Ramp.DUSTY).place(light);
        for (int i = 2; i < length; i += 2) p.dust(at.add(d.scale(i)).add(back.scale(1)), .7, 2, .6, (t * .11 + i * .31) % 1, seed + i);
        p.ink(Ramp.CRIMSON, fade);
        p.scratch(at.add(0, .07, 0), at.add(d.scale(length)).add(0, .07, 0), back.scale(.1), true);
    }

    @Override void wall(Pen p, Vec3 at, Vec3 d, Vec3 s, double wide, double where, double gap, double up, double gone, double t, double light, long seed) {
        int n = (int) (wide / 1.15);
        for (int i = -n; i <= n; i++) {
            double x = i * 1.15;
            if (gap > 0 && Math.abs(x - where) < gap + .4) continue;
            double h = (gap > 0 ? 1.7 + .5 * chance(seed, i + 60) : .5) * up, step = .12 * Math.abs(Math.sin(t * .8 + i));
            p.ink(Math.floorMod(i, 3) == 0 ? Ramp.BARK : Ramp.DUSTY, 1, gone).place(Math.max(.4, light) * (.75 + .25 * chance(seed, i + 30))).seed(seed + i);
            p.box(at.add(s.scale(x)).add(0, h + step, 0), s.scale(.56), UP.scale(h), d.scale(.45));
            p.ink(Ramp.GOLD, 1, gone).seed(seed + i);
            p.box(at.add(s.scale(x)).add(0, h * 1.55 + step, 0), s.scale(.57), UP.scale(.06), d.scale(.47));
            if (Math.floorMod(i, 2) == 0) { p.ink(Ramp.DUSTY).place(light); p.dust(at.add(s.scale(x)).subtract(d.scale(.8)), .6, 2, .5, (t * .1 + i * .37) % 1 < 0 ? 0 : Math.abs((t * .1 + i * .37) % 1), seed + i); }
        }
    }

    @Override void band(Pen p, Vec3 at, double in, double out, double t, double life, double light, long seed) {
        int n = (int) Math.clamp((in + out) * 2.2, 8, 46);
        double up = out(t / 3) * (1 - ease(span(t, life * .6, life)));
        for (int i = 0; i < n; i++) {
            double a = i * Math.TAU / n, r = in + (out - in) * (.25 + .5 * chance(seed, i)), h = (1.2 + 1.5 * chance(seed, i + 40)) * up;
            p.ink(i % 3 == 0 ? Ramp.BARK : Ramp.DUSTY).place(Math.max(.35, light) * (.7 + .3 * chance(seed, i + 80))).seed(seed + i);
            Vec3 o = at.add(polar(a, r, -.1)), f = polar(a, 1, 0), s = side(f);
            if (up > .04) { p.box(o.add(0, h * .5, 0), s.scale(.42), UP.scale(h * .5 + .05), f.scale(.42)); p.ink(Ramp.GOLD); p.box(o.add(0, h * .8, 0), s.scale(.44), UP.scale(.05), f.scale(.44)); }
        }
        p.ink(Ramp.GOLD, 1, t / life).seed(seed);
        p.ring(at.add(0, .1, 0), X, Z, (in + out) / 2, (out - in) * .5, .2);
        p.ink(Ramp.DUSTY).place(light);
        for (int i = 0; i < 12; i++) p.dust(at.add(polar(i * .524, (in + out) / 2, 0)), (out - in) * .4, 2, .5, t / life, seed + i);
    }

    @Override void crash(Pen p, Vec3 at, double r, double light, double t, long seed) {
        BastaoFx.slam(p, at, r, true, light, t, 42, seed);
        for (int i = 0; i < 9; i++) {
            double k = t / (16 + 10 * chance(seed, i));
            if (k < 1) rock(p, at.add(polar(i * 2.4, r * (.3 + .9 * out(k) * chance(seed, i + 9)), (3 + 3 * chance(seed, i + 20)) * 4 * k * (1 - k) * .5)), .2 + .25 * chance(seed, i + 30), t * .4 + i, light, ease((k - .7) / .3), seed + i);
        }
    }

    @Override void bolt(Pen p, Vec3 at, double size, double t, double light, long seed) {
        if (t < 4) rock(p, at.add(0, 15 * (1 - t / 4), 0), size * .5, t * .6, light, 0, seed);
        if (t < 5) { p.ink(Ramp.GOLD).seed(seed); p.streak(at.add(0, 15 * (1 - t / 5) + 5, 0), at.add(0, 15 * (1 - t / 5), 0), size * .35); }
        if (t > 3.5) { BastaoFx.burst(p, at.add(0, .5, 0), size, true, true, light, t - 3.5, 20, seed); for (int i = 0; i < 6; i++) { double k = (t - 3.5) / 14; if (k < 1) rock(p, at.add(polar(i * 1.05, size * out(k), 2.6 * k * (1 - k) * 2)), .2, t * .5 + i, light, k, seed + i); } }
    }

    /** Dust falls off him, and his heart shows on the floor. */
    @Override void body(Pen p, StyleBoss b, Vec3 feet, double now, double light, Act act) {
        double beat = beat(now, b.phase() > 1), u = b.getScale() / 2.4;
        p.ink(Ramp.GOLD, .5 * beat).seed(1);
        p.floor(seal, 0, feet, 3 * u, now * .01);
        p.ring(feet.add(0, .08, 0), X, Z, (2.2 + 1.6 * (1 - beat)) * u, .1 * beat + .02);
        p.ink(Ramp.DUSTY).place(light);
        for (int i = 0; i < 5; i++) { double k = (now * .025 + i * .2) % 1; p.dust(feet.add(polar(i * 2.4 + Math.floor(now * .025 + i * .2), 1.5 * u, 5 * u * (1 - k))), .3, 1, .35, .2 + .7 * k, i); }
        if (b.phase() > 1) for (int i = 0; i < 9; i++) { double a = now * .03 + i * Math.TAU / 9; rock(p, feet.add(polar(a, (3.1 + .3 * Math.sin(now * .05 + i)) * u, (2.5 + 1.7 * Math.sin(now * .035 + i * 2)) * u)), .2 * u, now * .05 + i, Math.max(.6, light), 0, i); }
    }

    private static double beat(double now, boolean fast) {
        double k = now % (fast ? 24 : 34);
        return Math.max(Math.exp(-k * .35), k > 8 ? .8 * Math.exp(-(k - 8) * .3) : 0);
    }

    // ------------------------------------------------------------------ the mountain

    /** lean, twist, drop; right arm: lift, spread, elbow; left arm the same; head. */
    private static final double[] REST = {9, 0, 0, 14, 13, 24, 14, 13, 24, 0};
    private record Move(double[] up, double[] down) {}
    private static final Map<String, Move> MOVES = Map.ofEntries(
            Map.entry("palma_d", new Move(new double[]{-18, 30, 0, 168, 12, 22, 0, 30, 35, -8}, new double[]{50, -24, .95, 66, 2, 4, -35, 34, 22, -28})),
            Map.entry("palma_e", new Move(new double[]{-18, -30, 0, 0, 30, 35, 168, 12, 22, -8}, new double[]{50, 24, .95, -35, 34, 22, 66, 2, 4, -28})),
            Map.entry("varrer", new Move(new double[]{20, 82, .7, 66, 30, 8, 10, 40, 40, -10}, new double[]{24, -84, .8, 70, 30, 4, -20, 44, 30, -10})),
            Map.entry("varrer_volta", new Move(new double[]{24, -84, .8, 70, 30, 4, -20, 44, 30, -10}, new double[]{24, 84, .8, 66, 24, 4, 10, 44, 30, -10})),
            Map.entry("arremessar", new Move(new double[]{-22, 10, .2, 172, 4, 40, 172, 4, 40, -12}, new double[]{44, 0, .3, 78, 6, 8, 78, 6, 8, -26})),
            Map.entry("cravar", new Move(new double[]{-16, 0, 0, 170, 8, 30, 170, 8, 30, -14}, new double[]{58, 0, 1.2, 74, 4, 2, 74, 4, 2, -30})),
            Map.entry("coracao", new Move(new double[]{-16, 0, .2, 24, 74, 50, 24, 74, 50, -20}, new double[]{-14, 0, .25, 30, 78, 40, 30, 78, 40, -22})),
            Map.entry("erguer", new Move(new double[]{-14, 0, 0, 158, 30, 12, 158, 30, 12, -24}, new double[]{-12, 0, 0, 160, 26, 10, 160, 26, 10, -26})),
            Map.entry("despertar", new Move(new double[]{34, 0, 1, 50, 20, 70, 50, 20, 70, 24}, new double[]{-22, 0, 0, 130, 62, 6, 130, 62, 6, -36})),
            Map.entry("coluna", new Move(new double[]{-18, 0, 0, 174, 2, 8, 168, -6, 20, -14}, new double[]{58, 0, .9, 84, 0, 4, 80, -8, 10, -30})),
            Map.entry("repelir", new Move(new double[]{30, 0, .9, 84, -24, 80, 84, -24, 80, 10}, new double[]{-10, 0, 0, 70, 84, 0, 70, 84, 0, -22})),
            Map.entry("kneel", new Move(new double[]{46, 0, 1.7, 52, 16, 14, 52, 16, 14, 26}, new double[]{46, 0, 1.7, 52, 16, 14, 52, 16, 14, 26})));

    private static double[] mix(double[] a, double[] b, double k) {
        double[] o = new double[a.length];
        for (int i = 0; i < o.length; i++) o[i] = a[i] + (b[i] - a[i]) * k;
        return o;
    }

    private static double[] pose(Act act, double now, double walk, double fast) {
        double[] rest = REST.clone();
        rest[0] += 2 * Math.sin(now * .06);
        rest[2] += .06 * Math.sin(now * .06 + 1);
        rest[3] += 24 * Math.sin(walk) * fast + 3 * Math.sin(now * .05);
        rest[6] -= 24 * Math.sin(walk) * fast + 3 * Math.sin(now * .05 + 1);
        rest[1] += 9 * Math.sin(walk) * fast;
        if (act.is("pular")) {
            double[] low = {34, 0, 1.3, -46, 22, 20, -46, 22, 20, -20}, air = {4, 0, -.1, 160, 24, 16, 160, 24, 16, -10}, land = {52, 0, 1.45, 58, 30, 10, 58, 30, 10, -26};
            if (act.after() > 0) return mix(land, rest, ease((act.after() - .45) / .55));
            return act.wind() < .16 ? mix(rest, low, ease(act.wind() / .16)) : mix(mix(low, air, out((act.wind() - .16) / .3)), land, in(span(act.wind(), .82, 1)));
        }
        Move m = MOVES.get(act.name());
        if (m == null) return rest;
        if (act.after() <= 0) return mix(rest, m.up, act.is("kneel") ? ease(act.t() / 8) : ease(Math.min(1, act.wind() * 1.15)));
        return mix(mix(m.up, m.down, out(act.after() * (act.name().startsWith("varrer") ? 1.5 : 6))), rest, ease((act.after() - .72) / .28));
    }

    /** One block with its middle at x y z. */
    private record Mason(PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        void lay(BlockState s, double x, double y, double z, double w, double h, double d, int glow) {
            pose.pushPose();
            pose.translate(x - w / 2, y - h / 2, z - d / 2);
            pose.scale((float) w, (float) h, (float) d);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(s, pose, buffers, glow > 0 ? glow : light, overlay);
            pose.popPose();
        }
        void lay(BlockState s, double x, double y, double z, double w, double h, double d) { lay(s, x, y, z, w, h, d, 0); }
        void bend(Axis a, double deg) { pose.mulPose(a.rotationDegrees((float) deg)); }
    }

    @Override void mesh(StyleBoss b, double partial, PoseStack pose, MultiBufferSource buffers, int light, Act act) {
        double now = b.level().getGameTime() + partial, u = b.getScale() / 2.4, walk = b.walkAnimation.position((float) partial) * .55, fast = Math.min(1, b.walkAnimation.speed((float) partial) * 1.4);
        boolean weak = b.state() == StyleBoss.BROKEN, awake = b.phase() > 1;
        if (weak) act = new Act("kneel", 1, 0, act.t() + 20);
        double[] q = pose(act, now, walk, fast);
        double beat = weak ? .2 : beat(now, awake);
        var m = new Mason(pose, buffers, light, OverlayTexture.pack(OverlayTexture.u(0), OverlayTexture.v(b.hurtTime > 5)));
        int full = LightTexture.FULL_BRIGHT, gold = LightTexture.pack(Math.clamp((int) (9 + 6 * beat), 0, 15), 15);
        BlockState stone = Blocks.STONE.defaultBlockState(), cobble = Blocks.COBBLESTONE.defaultBlockState(), moss = Blocks.MOSSY_COBBLESTONE.defaultBlockState(), dark = Blocks.DEEPSLATE.defaultBlockState(), tuff = Blocks.TUFF.defaultBlockState(),
                andesite = Blocks.ANDESITE.defaultBlockState(), grass = Blocks.GRASS_BLOCK.defaultBlockState(), snow = Blocks.SNOW_BLOCK.defaultBlockState(), vein = Blocks.RAW_GOLD_BLOCK.defaultBlockState(), heart = Blocks.SHROOMLIGHT.defaultBlockState(),
                log = Blocks.SPRUCE_LOG.defaultBlockState(), leaf = Blocks.SPRUCE_LEAVES.defaultBlockState(), carved = Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
        pose.pushPose();
        pose.scale((float) u, (float) u, (float) u);
        double hip = 2.45 - q[2];
        // Legs: two short pillars that bend when he goes down.
        for (int s = -1; s <= 1; s += 2) {
            double step = Math.sin(walk + (s > 0 ? Math.PI : 0)) * fast, knee = Math.max(0, q[2]) * 34, open = 6 + Math.max(0, q[2]) * 6;
            pose.pushPose();
            pose.translate(s * .78, hip, 0);
            m.bend(Axis.ZP, s * open);
            m.bend(Axis.XP, -30 * step - knee);
            m.lay(tuff, 0, -.55, 0, 1.05, 1.3, 1.1);
            m.lay(moss, s * .12, -.3, .1, .98, .6, 1.14);
            pose.translate(0, -1.15, 0);
            m.bend(Axis.XP, 1.55 * knee + 18 * Math.max(0, step));
            m.lay(vein, 0, 0, .1, .86, .2, .95, gold);
            m.lay(stone, 0, -.6, 0, 1.2, 1.1, 1.25);
            m.bend(Axis.XP, 12 * step - .55 * knee);
            m.lay(cobble, 0, -1.02, .22, 1.35, .5, 1.75);
            pose.popPose();
        }
        pose.translate(0, hip, 0);
        m.bend(Axis.YP, q[1] * .45);
        m.lay(dark, 0, .1, 0, 2.1, .9, 1.35);
        m.lay(vein, 0, .48, 0, 1.75, .18, 1.3, gold);
        m.bend(Axis.YP, q[1] * .55);
        m.bend(Axis.XP, q[0]);
        // Chest. It is open in the middle, and there it is.
        m.lay(andesite, 0, .9, -.05, 1.9, .8, 1.35);
        m.lay(stone, 0, 2.15, -.42, 3.3, 1.9, 1.25);
        m.lay(cobble, -1.15, 2.1, .28, 1.15, 1.75, 1.15);
        m.lay(tuff, 1.15, 2.1, .28, 1.15, 1.75, 1.15);
        m.lay(andesite, 0, 2.95, .32, 1.3, .55, 1.0);
        m.lay(dark, 0, 1.32, .3, 1.3, .35, 1.0);
        double size = .62 + .22 * beat;
        pose.pushPose();
        pose.translate(0, 2.08, .42);
        m.bend(Axis.YP, now * .8);
        m.bend(Axis.ZP, 45);
        m.lay(heart, 0, 0, 0, size, size, size, full);
        pose.popPose();
        for (int s = -1; s <= 1; s += 2) { m.lay(vein, s * .6, 2.1, .84, .1, 1.5, .12, gold); m.lay(vein, s * 1.2, 1.9, .87, .7, .09, .06, gold); m.lay(vein, s * 1.4, 2.5, .87, .09, .7, .06, gold); }
        m.lay(vein, 0, 2.2, -1.06, 2.2, .12, .06, gold);
        // On his back it is already autumn: grass, a few firs, and snow at the top.
        m.lay(grass, 0, 3.15, -.65, 3.0, .35, 1.35);
        m.lay(grass, -1.5, 3.1, .1, 1.35, .5, 1.3);
        m.lay(grass, 1.5, 3.0, .1, 1.35, .5, 1.3);
        fir(m, log, leaf, -1.75, 3.35, -.1, .8, now);
        fir(m, log, leaf, -.95, 3.3, -.95, 1.1, now + 9);
        fir(m, log, leaf, 1.25, 3.3, -.75, .9, now + 20);
        m.lay(snow, .3, 3.4, -.85, 1.0, .25, .8);
        // Head: small, old, and with a brow.
        pose.pushPose();
        pose.translate(0, 3.25, .55);
        m.bend(Axis.XP, q[9] - q[0] * .45 + 2 * Math.sin(now * .04));
        m.bend(Axis.YP, 5 * Math.sin(now * .03) - q[1] * .3);
        m.lay(carved, 0, .42, .2, 1.15, 1.0, 1.05);
        m.lay(stone, 0, .8, .32, 1.32, .32, 1.1);
        m.lay(cobble, 0, .05, .42, .9, .38, .9);
        m.lay(moss, 0, -.22, .5, .6, .35, .55);
        m.lay(snow, 0, 1.02, .15, 1.2, .18, 1.0);
        for (int s = -1; s <= 1; s += 2) { m.lay(Blocks.BLACK_CONCRETE.defaultBlockState(), s * .3, .5, .735, .34, .24, .03); m.lay(heart, s * .3, .5, .75, weak ? .2 : .26, weak ? .04 : .15, .05, full); m.lay(stone, s * .72, .5, .15, .3, .6, .6); }
        pose.popPose();
        for (int s = -1; s <= 1; s += 2) {
            // s = -1 is his right hand.
            int o = s < 0 ? 3 : 6;
            pose.pushPose();
            pose.translate(s * 1.95, 2.65, 0);
            m.bend(Axis.ZP, s * q[o + 1]);
            m.bend(Axis.XP, -q[o] + (q[o] > 100 ? 0 : -q[0] * .35));
            m.lay(stone, s * .1, .05, 0, 1.25, 1.2, 1.3);
            m.lay(moss, s * .12, .5, 0, 1.3, .4, 1.34);
            m.lay(andesite, s * .08, -.95, 0, .88, 1.3, .92);
            m.lay(vein, s * .08, -1.62, 0, .7, .2, .74, gold);
            pose.translate(s * .08, -1.7, 0);
            m.bend(Axis.XP, -q[o + 2]);
            m.lay(cobble, 0, -.75, 0, 1.2, 1.4, 1.25);
            m.lay(tuff, 0, -.55, .1, 1.28, .5, 1.3);
            m.lay(vein, s * .62, -.8, 0, .06, 1.1, .12, gold);
            m.lay(dark, 0, -1.75, 0, 1.45, .95, 1.45);
            for (int i = 0; i < 3; i++) m.lay(stone, -.48 + .48 * i, -2.35, .12, .42, .6, .95);
            m.lay(stone, -s * .78, -1.9, .2, .36, .7, .5);
            boolean holds = act.name().startsWith("varrer") && s < 0 || act.is("coluna") && s < 0;
            if (holds && (act.wind() > .25 || act.after() > 0)) {
                double there = Math.min(1, act.t() / 9);
                m.bend(Axis.XP, 62);
                for (int i = 0; i < 6; i++) { double l = 1.5 * there; m.lay(i % 2 == 0 ? dark : stone, 0, -1.9 - i * l, -1.3, .9 - .03 * (i % 3), l, .9 - .03 * (i % 3)); if (i > 0) m.lay(vein, 0, -1.9 - (i - .5) * l, -1.3, .98, .14, .98, gold); }
            }
            if (act.is("arremessar") && act.after() <= 0 && s < 0) { double g = ease(act.wind() * 1.4) * 1.9; m.lay(cobble, 1.9, -3.1, .2, g, g, g); m.lay(vein, 1.9, -3.1, .2, g * 1.02, .12, g * 1.02, gold); m.lay(moss, 1.9, -3.1 - g * .3, .2, g * .8, g * .6, g * 1.03); }
            pose.popPose();
        }
        pose.popPose();
    }

    private static void fir(Mason m, BlockState log, BlockState leaf, double x, double y, double z, double h, double now) {
        m.pose.pushPose();
        m.pose.translate(x, y, z);
        m.bend(Axis.ZP, 4 * Math.sin(now * .07));
        m.lay(log, 0, h * .3, 0, .14, h * .6, .14);
        for (int i = 0; i < 3; i++) m.lay(leaf, 0, h * (.45 + .32 * i), 0, h * (.72 - .2 * i), h * .3, h * (.72 - .2 * i));
        m.pose.popPose();
    }

    @Override int spirits() { return -1; }
}
