package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fightingarts.StyleBoss;
import fightingarts.client.fx.*;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/** Yo-yo: a toy, a string, and the one who pulls at the other end of it. */
final class YoyoLook extends MasterLook {
    YoyoLook() { super(Cell.SEAL_COMPASS, Ramp.BREEZE, Ramp.WHITE, Ramp.GOLD); }

    private static Ramp tone(int i) { return i % 3 == 0 ? Ramp.WHITE : i % 3 == 1 ? Ramp.BREEZE : Ramp.FOAM; }

    /** Two halves on one axle. */
    private static void toy(Pen p, Vec3 at, Vec3 axle, double r, double spin, double gone, long seed) {
        Vec3 n = axle.normalize(), x = side(n), y = n.cross(x);
        for (int s = -1; s <= 1; s += 2) {
            double a = s;
            p.ink(Ramp.BREEZE, 1, gone).place(.95).seed(seed);
            p.tube(Pen.Sink.SOLID, 9, u -> at.add(n.scale(a * r * (.10 + .36 * u))), u -> r * (1 - .18 * u), 1, 14, 0);
            p.ink(Ramp.GOLD, 1, gone).place(.95).seed(seed);
            p.tube(Pen.Sink.SOLID, 9, u -> at.add(n.scale(a * r * (.44 + .06 * u))), u -> r * .84 * (1 - u), 1, 14, 0);
            p.ink(Ramp.WHITE, 1, gone).seed(seed);
            for (int i = 0; i < 4; i++) { Vec3 d = turn(x, y, spin + i * Math.PI / 2); p.box(at.add(n.scale(a * r * .5)).add(d.scale(r * .45)), d.scale(r * .2), n.scale(r * .02), d.cross(n).scale(r * .07)); }
        }
        p.ink(Ramp.BARK, 1, gone).place(.8).seed(seed);
        p.tube(Pen.Sink.SOLID, 9, u -> at.add(n.scale(r * (.2 * u - .1))), u -> r * .35, 1, 8, 0);
    }

    private static void feather(Pen p, Vec3 at, Vec3 d, double size, double t, double gone, long seed) {
        Vec3 s = side(d), u = s.cross(d), w = turn(s, u, t * .25 + seed % 6);
        p.ink(Ramp.WHITE, 1, gone).seed(seed);
        p.slab(at.add(d.scale(size * 1.9)), at.add(w.scale(size * .5)).subtract(d.scale(size * .3)), at.subtract(d.scale(size * 1.9)), at.subtract(w.scale(size * .5)).subtract(d.scale(size * .3)), w.cross(d));
        p.ink(Ramp.GOLD, 1, gone).seed(seed + 1);
        p.streak(at.subtract(d.scale(size * 2)), at.add(d.scale(size * 2)), size * .14);
    }

    @Override void shot(Pen p, int kind, Vec3 at, Vec3 way, double size, double t, boolean red, long seed) {
        Vec3 d = way.normalize(), s = side(d);
        if (kind == 1) feather(p, at, d, size * 1.5, t, 0, seed);
        else toy(p, at, s, size * 1.1, t * 1.4, 0, seed);
        for (int i = 0; i < 2; i++) { p.ink(i == 0 ? Ramp.BREEZE : Ramp.WHITE, .9).seed(seed + i); p.streak(at.subtract(d.scale(2.6 - i)).add(s.scale(.2 * Math.sin(t + i))), at, size * (.5 - .2 * i)); }
        p.ink(Ramp.PARRY);
        p.board(Cell.TWINKLE, p.loop(Cell.TWINKLE, .5, 0), at, size * 1.7, t * .2);
    }

    @Override void trail(Pen p, int kind, List<Vec3> path, double size, double gone, double t, long seed) {
        Vec3 at = path.getLast(), d = path.size() < 2 ? new Vec3(0, 0, 1) : at.subtract(path.get(path.size() - 2));
        p.ink(Ramp.GOLD, .9 * (1 - gone)).seed(seed);
        for (int i = 1; i < path.size(); i++) p.streak(path.get(i - 1), path.get(i), .03);
        for (int i = Math.max(1, path.size() - 9); i < path.size(); i++) { p.ink(tone(i), .6 * (1 - gone) * (1 - (path.size() - i) / 10.)).seed(seed + i); p.streak(path.get(i - 1), path.get(i), size * .6); }
        if (gone > 0) { p.ink(Ramp.BREEZE, 1, gone).seed(seed); p.bubble(at, size * (1 + 3 * out(gone))); return; }
        toy(p, at, side(d.lengthSqr() < 1e-6 ? Z : d.normalize()), size * 1.15, t * 1.5, 0, seed);
        YoyoFx.hum(p, at, side(d.lengthSqr() < 1e-6 ? Z : d.normalize()), .6, true, size * 2.2, seed);
    }

    @Override void prop(Pen p, int kind, Vec3 at, double r, double t, double warn, double stay, double light, long seed) {
        if (kind == 1) {
            if (t < warn) { p.ink(Ramp.BREEZE, span(t, 0, 4)).seed(seed); YoyoFx.loop(p, at.add(0, .12, 0), r * .8 * t / warn, true, t, seed); return; }
            double k = t - warn;
            YoyoFx.up(p, at, new Vec3(0, 0, 1), r, true, light, k, stay + 10, seed);
            YoyoFx.tornado(p, at, r * .8, 5.5, true, light, out(k / 4), ease((k - 6) / (stay + 3)), seed);
            toy(p, at.add(0, 1 + 7 * out(k / 9), 0), X, .7, t, ease((k - 9) / 8), seed);
            return;
        }
        // A moon on a string. It falls, it grinds, it bursts.
        double land = warn, burst = warn + stay;
        YoyoFx.moon(p, at.add(0, 30, 0), at, r, 9, land, burst, light, t, seed);
        double y = t < land ? 34 * (1 - in(span(t, land - 15, land))) : 0, gone = ease((t - burst) / 4), hot = span(t, land, burst), shake = t > land ? .05 + .12 * hot : 0;
        if (t < land - 15 || gone >= 1) return;
        Vec3 o = at.add(shake * Math.sin(t * 3.1), y + r * .86, shake * Math.cos(t * 2.7));
        toy(p, o, polar(t * .05, 1, .12), r * .92 * (1 + .12 * ease((hot - .7) / .3)), t * (1.2 + hot), gone, seed);
        p.ink(Ramp.GOLD).seed(seed);
        p.streak(o, o.add(0, 30, 0), .07);
    }

    @Override void beam(Pen p, int kind, Vec3 from, Vec3 to, double half, double t, double life, double light, long seed) {
        Vec3 d = to.subtract(from), dir = flat(d), s = side(dir);
        double far = d.horizontalDistance(), k = t / life;
        if (kind == 2) {
            // He has passed. Only now comes the wind.
            MasterFx.crossing(p, from, to, half * 1.3, ink, light, t, seed);
            for (int i = 0; i < 20; i++) { double q = (t - i * .25) / 18; if (q > 0 && q < 1) feather(p, from.add(dir.scale(far * (i + .5) / 20)).add(s.scale(half * (2 * chance(seed, i) - 1) * (1 + out(q)))).add(0, .5 + 2.4 * q * (1 - q) * 4 * chance(seed, i + 30), 0), polar(i * 2.4 + t * .15, 1, .2), .2, t, ease((q - .6) / .4), seed + i); }
        } else if (kind == 1) {
            for (int i = 0; i < 4; i++) { p.ink(tone(i), 1, ease(k)).seed(seed + i); SantoryuFx.leaf(p, from.add(d.scale(.5)).add(0, .6 + .35 * i, 0), turn(s, UP, .2 * (i - 1.5)), dir, far * .52 * out(t / 4), half * .8, .8, .2, ease(k)); }
        } else {
            double run = Math.min(1, (t + .5) / 6);
            Vec3 at = from.add(dir.scale(far * run)).add(0, half * .55, 0);
            if (half > .6) toy(p, at, s, half * .6, t * 1.5, ease(span(t, 9, life)), seed);
            p.ink(Ramp.GOLD, 1, ease(k)).seed(seed);
            p.streak(from.add(0, 1.2, 0), at, .035);
            p.rift(from.add(0, .07, 0), from.add(dir.scale(far * run)).add(0, .07, 0), s, half * .4, .3);
            for (int i = 0; i * 1.6 < far; i++) {
                double q = (t - i * 1.6 / far * 6) / 11;
                if (q <= 0 || q >= 1) continue;
                p.ink(tone(i), 1, ease(q)).seed(seed + i);
                p.slash(from.add(dir.scale(i * 1.6)).add(0, .1, 0), dir, UP, half * (.9 + .5 * q), .2, 2.6, .5, q);
            }
        }
        p.ink(Ramp.DUSTY).place(light);
        for (int i = 0; i * 2.6 < far; i++) p.dust(from.add(dir.scale(i * 2.6 + .6)), half * .7, 2, .5, (t - i * .3) / 16, seed + i);
    }

    @Override void field(Pen p, int kind, Vec3 at, double r, double t, double life, double light, long seed) {
        double a = Math.min(span(t, 0, 3), 1 - span(t, life - 3, life));
        if (kind == 1) {
            YoyoFx.tornado(p, at, r * .9, 6, true, light, out(t / 5), ease(span(t, life - 5, life)), seed);
            p.ink(Ramp.CRIMSON, a);
            p.ring(at.add(0, .06, 0), X, Z, r, .09);
            return;
        }
        // The shield is where he is, not where he was.
        StyleBoss b = MasterHud.boss();
        Vec3 o = b != null && b.distanceToSqr(at) < 16 ? b.getPosition(p.partial()) : at;
        for (int i = 0; i < 4; i++) {
            double w = p.now * (.8 + .1 * i) + i * 1.57;
            Vec3 x = turn(X, Z, w), y = turn(X, Z, w + Math.PI / 2).add(0, .5 * Math.sin(i * 2.1 + p.now * .1), 0).normalize();
            p.ink(tone(i), a).seed(i);
            p.slash(o.add(0, 1.3 + .3 * i, 0), x, y, r, -3, .1, .3, .33);
            if (i < 2) toy(p, o.add(0, 1.3 + .3 * i, 0).add(x.scale(r * .95)), UP, .34, w * 2, 0, i);
            p.ink(Ramp.GOLD, a);
            p.streak(o.add(0, 1.6, 0), o.add(0, 1.3 + .3 * i, 0).add(x.scale(r * .95)), .025);
        }
        p.ink(Ramp.CRIMSON, a);
        p.ring(o.add(0, .06, 0), X, Z, r, .1);
    }

    @Override void wall(Pen p, Vec3 at, Vec3 d, Vec3 s, double wide, double where, double gap, double up, double gone, double t, double light, long seed) {
        int n = (int) (wide * .8);
        for (int i = -n; i <= n; i++) {
            double x = i * wide / n;
            if (gap > 0 && Math.abs(x - where) < gap + .3) continue;
            double h = (gap > 0 ? 1.9 : .5) * up, w = t * .55 + i * 1.7;
            Vec3 o = at.add(s.scale(x));
            for (int k = 0; k < (gap > 0 ? 3 : 1); k++) {
                p.ink(tone(i + k), .9, gone + .05).seed(seed + i * 3 + k);
                p.slash(o.add(0, h * (.3 + .62 * k), 0), turn(X, Z, w + k), turn(X, Z, w + k + Math.PI / 2), .75 + .16 * k, 0, 4.3, .4, .33);
            }
            if (Math.floorMod(i, 3) == 0) feather(p, o.add(.6 * Math.sin(w), h * (1 + .6 * Math.sin(w * .7)), .6 * Math.cos(w)), polar(w, 1, .3), .16, t, gone, seed + i);
        }
        p.ink(Ramp.BREEZE, .9, gone).seed(seed);
        if (gap <= 0) p.streak(at.subtract(s.scale(wide)).add(0, .4, 0), at.add(s.scale(wide)).add(0, .4, 0), .4 * up);
        else for (int k = -1; k <= 1; k += 2) { Vec3 a = at.add(s.scale(where + k * gap)), b = at.add(s.scale(k * wide)); if ((k * wide - where - k * gap) * k > 0) { p.streak(a.add(0, 1.9 * up, 0), b.add(0, 1.9 * up, 0), .5 * up); p.ink(Ramp.LIME, .8 * up, gone); p.streak(a, a.add(0, 3.4 * up, 0), .08); p.ink(Ramp.BREEZE, .9, gone).seed(seed); } }
        p.ink(Ramp.DUSTY).place(light);
        for (int i = -n; i <= n; i += 2) if (gap <= 0 || Math.abs(i * wide / n - where) > gap) p.dust(at.add(s.scale(i * wide / n)), .7, 2, .5, Math.floorMod((int) (t * 8 + i * 37), 100) / 100., seed + i);
    }

    @Override void wave(Pen p, Vec3 mid, Vec3 d, Vec3 s, double half, double t, double fade, long seed) {
        for (int i = 0; i < 4; i++) { p.ink(tone(i), 1, fade).seed(seed + i); SantoryuFx.leaf(p, mid.add(0, .28 * i - .3, 0), d, turn(s, UP, .16 * (i - 1.5)), half * (1 - .1 * i), .8, 1.2, .24, fade); }
        for (int i = 0; i < 5; i++) feather(p, mid.add(s.scale((chance(seed, i) * 2 - 1) * half)).subtract(d.scale(1 + 2 * chance(seed, i + 9))), d, .14, t, fade, seed + i);
    }

    @Override void arm(Pen p, Vec3 at, Vec3 d, double length, double half, double way, boolean high, double t, double fade, double light, long seed) {
        super.arm(p, at, d, length, half, way, high, t, fade, light, seed);
        toy(p, at.add(d.scale(length)).add(0, 1, 0), UP, 1, t, 1 - fade, seed);
    }

    /** Inside of the eye the sun shines. */
    @Override void spot(Pen p, Vec3 at, double r, double t, double fade, long seed) {
        super.spot(p, at, r, t, fade, seed);
        Vec3 mid = MasterFx.middle();
        for (int i = 0; i < 9; i++) { double w = -p.now * .3 + i * .7; p.ink(tone(i), fade * .9, .1).seed(seed + i); p.slash(at.add(0, .3 + .75 * i, 0), turn(X, Z, w), turn(X, Z, w + Math.PI / 2), r * (1.1 + .07 * i), 0, 3.6, .2, .33); }
        if (mid == null) return;
        for (int i = 0; i < 34; i++) {
            double a = -p.now * .1 + i * 2.39996, q = 17.5 * Math.sqrt((i + .5) / 34);
            Vec3 o = mid.add(polar(a, q, .4 + 2.5 * chance(seed, i)));
            if (o.subtract(at).horizontalDistance() < r + 1) continue;
            p.ink(tone(i), fade * .8).seed(seed + i);
            p.slash(new Vec3(mid.x, o.y, mid.z), turn(X, Z, a), turn(X, Z, a + Math.PI / 2), q, 0, .5, .05 + .3 / q, .33);
        }
    }

    @Override void crash(Pen p, Vec3 at, double r, double light, double t, long seed) { if (r > 4) YoyoFx.crash(p, at, seed % 360, r, light, t, 42, seed); else YoyoFx.burst(p, at, r, false, light, t, 36, seed); }

    @Override void band(Pen p, Vec3 at, double in, double out, double t, double life, double light, long seed) {
        for (int i = 0; i < 9; i++) { double r = in + (out - in) * (i + .5) / 9; p.ink(tone(i), 1, ease(t / life)).seed(seed + i); p.slash(at.add(0, .2 + .12 * i, 0), turn(X, Z, -t * .3 + i), turn(X, Z, -t * .3 + i + Math.PI / 2), r, 0, 5.4, .22, t / life); }
        super.band(p, at, in, out, t, life, light, seed);
    }

    /** They fall from the pockets of the sky. */
    @Override void bolt(Pen p, Vec3 at, double size, double t, double light, long seed) {
        double y = t < 4 ? 16 * (1 - t / 4) : .5 * Math.abs(Math.sin((t - 4) * .5)) * Math.exp(-(t - 4) * .2), gone = ease(span(t, 12, 22));
        toy(p, at.add(0, y + size * .4, 0), polar(seed % 6, 1, 0), size * .45, t * 1.6, gone, seed);
        p.ink(Ramp.GOLD, 1, gone).seed(seed);
        p.streak(at.add(0, y + size * .4, 0), at.add(0, 18, 0), .04);
        if (t > 3.5) YoyoFx.burst(p, at, size, false, light, t - 3.5, 20, seed);
    }

    // ------------------------------------------------------------------ the king

    private static YoyoGriffin.Stance stand(double now, double walk, double fast) {
        var s = YoyoGriffin.run(walk * 1.3).mix(YoyoGriffin.run(0), 1 - fast);
        return s.mix(YoyoGriffin.rear(now * .1), .13 + .03 * Math.sin(now * .07));
    }

    @Override void mesh(StyleBoss b, double partial, PoseStack pose, MultiBufferSource buffers, int light, Act act) {
        double now = b.level().getGameTime() + partial, size = 2.15 * b.getScale() / 2.4, walk = b.walkAnimation.position((float) partial) * .6, fast = Math.min(1, b.walkAnimation.speed((float) partial) * 1.5);
        boolean weak = b.state() == StyleBoss.BROKEN;
        var stand = stand(now, walk, fast);
        var stance = stand;
        double lift = act.lift(), high = 0, pitch = 0, ahead = 0, roll = 0;
        double back = ease((act.after() - .7) / .3);
        Vec3 go = b.position().subtract(b.xOld, b.yOld, b.zOld);
        double hit = act.after() > 0 ? out(act.after() * 5) : 0, wind = ease(Math.min(1, act.wind() * 1.1));
        if (weak) {
            stance = spent(now);
            high = -.62;
        } else switch (act.name()) {
            case "garra_d", "garra_e" -> {
                boolean right = act.is("garra_d");
                stance = stand.mix(YoyoGriffin.rear(now * .3), .75 * (hit > 0 ? 1 - hit * .7 : wind));
                String n = right ? "_r" : "_l", o = right ? "_l" : "_r";
                double up = hit > 0 ? 118 - 150 * hit : 20 + 98 * wind;
                stance.set("arm" + n, up * (1 - back), 0, (right ? 1 : -1) * 16).set("talon" + n, hit > 0 ? -10 : -84, 0, 0).set("arm" + o, 24, 0, 0);
                pitch = hit > 0 ? -16 * hit * (1 - back) : 20 * wind; ahead = hit * 1.1 * (1 - back); roll = (right ? 1 : -1) * 9 * (hit > 0 ? -hit : wind) * (1 - back);
            }
            case "ofegar" -> {
                // Out of breath: the wings hang, the chest goes up and down.
                double k = ease(Math.min(1, act.t() / 9)) * (1 - back);
                stance = stand.mix(spent(now), .62 * k).set("neck", -14 * k + 7 * Math.sin(now * .42) * k, 0, 0);
                high = -.3 * k + .07 * Math.sin(now * .42) * k;
            }
            case "esmagar" -> { stance = YoyoGriffin.rear(now * .3).mix(YoyoGriffin.dive(now), hit).mix(stand, back); if (hit == 0) stance = stand.mix(stance, wind); pitch = hit > 0 ? -20 * (1 - back) * (1 - .5 * hit) : 30 * wind; high = hit > 0 ? 1.5 * (1 - hit) : 1.5 * wind; ahead = hit * (1 - back); }
            case "bater" -> {
                // The wings go far back, and then there is only wind.
                double w = hit > 0 ? 1.5 - 3.4 * hit : 1.5 * wind;
                stance = stand.mix(YoyoGriffin.rear(now * .2), .8 * (1 - back));
                var beat = YoyoGriffin.fly(w, 1.5, 0);
                for (String n : List.of("wing_r", "wing_l", "wing_tip_r", "wing_tip_l")) { float[] q = beat.turn.get(n).clone(); q[1] += (n.endsWith("_r") ? 1 : -1) * (hit > 0 ? -34 * hit : 22 * wind); if (back < .5) stance.turn.put(n, q); }
                pitch = hit > 0 ? 24 - 22 * hit : 24 * wind; high = .5 * lift;
            }
            case "empinar", "repelir", "despertar", "erguer" -> {
                double k = ease(Math.min(1, act.t() / 10)) * (1 - back);
                stance = stand.mix(YoyoGriffin.rear(now * .25), k).mix(YoyoGriffin.fly(now * .75, 1.2, 0), .35 * k);
                pitch = 20 * k; high = (act.is("erguer") ? 2.2 : .9) * k + .15 * Math.sin(now * .75) * k;
            }
            case "decolar" -> { double k = span(act.wind(), .2, .6); stance = stand.mix(YoyoGriffin.fly(now * .95, 1.3, 0), ease(k * 2)); high = -.35 * Math.sin(Math.PI * Math.min(1, act.wind() * 3)); pitch = 26 * k; }
            case "mergulho" -> { stance = YoyoGriffin.dive(now); double flat = go.horizontalDistance(); pitch = Math.clamp(Math.toDegrees(Math.atan2(go.y, Math.max(.05, flat))), -72, 30); }
            case "pousar" -> { stance = YoyoGriffin.fly(now * .9, 1.2, 0).mix(YoyoGriffin.rear(now * .3), ease(act.wind() * 1.3)).mix(stand, hit); pitch = 28 * (1 - hit) * Math.min(1, act.wind() * 2); high = -.5 * Math.sin(Math.PI * Math.min(1, act.after() * 2)); }
            default -> { if (!b.onGround() && Math.abs(go.y) + go.horizontalDistance() > .06 || b.isNoGravity()) { stance = YoyoGriffin.fly(now * .7, 1, 0); pitch = Math.clamp(go.y * 40, -40, 30); } }
        }
        pose.pushPose();
        pose.translate(0, 1.4 * size + high * size * .6, ahead);
        pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.mulPose(Axis.XP.rotationDegrees((float) pitch));
        pose.mulPose(Axis.ZP.rotationDegrees((float) roll));
        pose.scale((float) size, (float) size, (float) size);
        int lit = LightTexture.pack(Math.max(LightTexture.block(light), 9), LightTexture.sky(light));
        YoyoGriffin.draw(pose, buffers, lit, stance, 1, b.phase() > 1 && !weak ? .75 + .25 * Math.sin(now * .2) : .25);
        if (b.hurtTime > 5) YoyoGriffin.ghost(pose, buffers, stance, .55, 0xff7060);
        // He is a king.
        pose.mulPose(YoyoGriffin.bone(stance, "head"));
        var at = YoyoGriffin.crown();
        pose.translate(at.x, at.y, at.z);
        var gold = Blocks.GOLD_BLOCK.defaultBlockState();
        float w = .34f;
        for (int i = 0; i < 4; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(i * 90));
            piece(pose, buffers, gold, 0, .05f, w / 2, w, .09f, .035f);
            piece(pose, buffers, gold, -w / 2, .12f, w / 2, .06f, .17f, .06f);
            piece(pose, buffers, gold, 0, .11f, w / 2, .05f, .13f, .04f);
            piece(pose, buffers, Blocks.DIAMOND_BLOCK.defaultBlockState(), 0, .06f, w / 2 + .02f, .06f, .05f, .03f);
            pose.popPose();
        }
        pose.popPose();
    }

    /** On the knees, with the wings on the floor. */
    private static YoyoGriffin.Stance spent(double now) {
        var stance = new YoyoGriffin.Stance().set("neck", -18, 0, 0).set("head", -14 + 4 * Math.sin(now * .1), 14, 10).both("wing", -6, -8, -16).both("wing_tip", 0, -6, -14).both("arm", 70, 0, 10).both("talon", -90, 0, 0).both("thigh", 60, 0, -14).both("shin", -96, 0, 0);
        for (int i = 0; i < 6; i++) stance.both("quill" + i, 0, -8 + i * 11, 0);
        return stance;
    }

    private static void piece(PoseStack pose, MultiBufferSource buffers, net.minecraft.world.level.block.state.BlockState s, float x, float y, float z, float w, float h, float d) {
        pose.pushPose();
        pose.translate(x - w / 2, y - h / 2, z - d / 2);
        pose.scale(w, h, d);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(s, pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    @Override void body(Pen p, StyleBoss b, Vec3 feet, double now, double light, Act act) {
        Vec3 f = Vec3.directionFromRotation(0, b.getPreciseBodyRotation(p.partial()));
        if (act.is("mergulho")) YoyoFx.wings(p, feet.add(0, 2, 0), f, now * .6, 0, b.getId());
        boolean high = b.phase() > 1 && b.state() != StyleBoss.BROKEN;
        for (int i = 0; i < (high ? 6 : 2); i++) { double w = -now * .2 + i * 1.05; p.ink(tone(i), .8, .15).seed(i); p.slash(feet.add(0, .2 + .7 * i, 0), turn(X, Z, w), turn(X, Z, w + Math.PI / 2), 2.9 + .25 * i, 0, 2.2, .1, .33); }
        for (int i = 0; i < 6; i++) { double k = (now * .015 + i / 6.) % 1, a = i * 2.4 - now * .03; feather(p, feet.add(polar(a, 2.2 + 1.3 * k, 4.5 * (1 - k))), polar(a + 1.6, 1, -.3), .13, now, ease((k - .8) / .2), i); }
        Vec3 mid = MasterFx.middle();
        if (!high || mid == null) return;
        // The wall of the hurricane stands around the sand.
        for (int i = 0; i < 16; i++) { double w = -now * (.05 + .004 * (i % 4)) + i * .9; p.ink(tone(i), .75, .12).seed(i + 30); p.slash(mid.add(0, .6 + .62 * i, 0), turn(X, Z, w), turn(X, Z, w + Math.PI / 2), 19.6 + .22 * i, 0, 3.1, .035, .33); }
    }

    @Override int spirits() { return -1; }
}
