package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import fightingarts.CombatFeedback.Cue;
import fightingarts.CombatFeedback.Kind;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;

/** Emissive volumes expressed in the plane and axis of the server's exit point. */
final class CombatHitFlame {
    static final RenderType LAYER = RenderType.create("fightingarts_hit_light", DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.TRIANGLES, 4096, false, false, RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.RENDERTYPE_LIGHTNING_SHADER)
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false));
    private static final double GOLDEN_ANGLE = 2.39996323;
    private static final double[] RING_X = {1, .5, -.5, -1, -.5, .5};
    private static final double[] RING_Y = {0, .866, .866, 0, -.866, -.866};
    private static final int GOLD = 0xffdf18;

    private CombatHitFlame() {}

    static boolean isHit(Kind kind) {
        return kind == Kind.CONTACT || kind == Kind.HEAVY || kind == Kind.COUNTER;
    }

    static float strength(Cue cue) {
        float damage = Math.clamp((cue.value() - 2) / 14, 0, 1);
        return switch (cue.kind()) {
            case HEAVY -> Math.max(.65f, damage);
            case COUNTER -> Math.max(.50f, damage);
            default -> damage;
        };
    }

    static double duration(Cue cue) {
        return cue.volume() == null ? 5 : 7 + 3 * strength(cue);
    }

    static void renderFront(PoseStack pose, VertexConsumer out, Cue cue, Vec3 eye, double age, boolean halo) {
        renderFlash(pose, out, cue, eye, age, halo, false);
    }

    static void renderSignatureFlash(PoseStack pose, VertexConsumer out, Cue cue, Vec3 eye, double age) {
        renderFlash(pose, out, cue, eye, age, false, true);
    }

    private static void renderFlash(PoseStack pose, VertexConsumer out, Cue cue, Vec3 eye, double age,
                                    boolean halo, boolean signature) {
        Vec3 forward = cue.direction();
        Vec3 right = SkillMesh.facingSide(forward, new Vec3(0, -1, 0));
        Vec3 origin = cue.point().subtract(eye).subtract(forward.scale(.10));
        var shape = new Shape(origin, forward, right, forward.cross(right));
        float weight = strength(cue);
        float fade = opacity(age / (signature ? 2.6 : 5));
        double reach = (signature ? .72 : .16 + .23 * weight) * (.72 + .55 * (1 - Math.exp(-2 * age)));
        int color = cue.kind() == Kind.VENDAVAL_HIT ? 0xadff77 : 0xffffff;
        long seed = seed(cue);
        double phase = vary(seed, 0) * Math.TAU;
        if (halo) {
            flareHalo(pose, out, right, forward.cross(right), origin.subtract(forward.scale(reach * .6)),
                    origin.add(forward.scale(.04)), reach * .58, 0xffe8ad, fade * .46f);
            return;
        }
        for (int i = 0; i < (signature ? 12 : 8); i++) {
            double angle = phase + i * GOLDEN_ANGLE + .32 * vary(seed, 2 * i + 1);
            Vec3 radial = shape.radial(angle);
            Vec3 tangent = shape.radial(angle + Math.PI * .5);
            double length = reach * (.47 + .53 * vary(seed, 2 * i + 2));
            var center = new Ring(origin, reach * .13, color, fade);
            var shoulder = new Ring(origin.add(radial.scale(length * .28)).subtract(forward.scale(length * .17)),
                    reach * .20, signature ? color : 0xfff9df, fade);
            var point = new Ring(origin.add(radial.scale(length)).subtract(forward.scale(length * .51)),
                    0, signature ? color : 0xffefab, fade * .23f);
            tube(pose, out, tangent, forward, center, shoulder);
            tube(pose, out, tangent, forward, shoulder, point);
        }
    }

    static void render(PoseStack pose, VertexConsumer out, Cue cue, Vec3 eye, double age, boolean halo) {
        var volume = cue.volume();
        if (volume == null) return;

        Vec3 forward = cue.direction();
        Vec3 right = SkillMesh.facingSide(forward, new Vec3(0, -1, 0));
        Vec3 up = forward.cross(right);
        Vec3 origin = volume.rear().subtract(eye).add(forward.scale(.07));
        var shape = new Shape(origin, forward, right, up);
        float weight = strength(cue);
        double progress = age / duration(cue);
        double extension = .74 + .42 * (1 - Math.exp(-2.4 * age));
        double drift = progress * progress;
        float light = opacity(progress);

        double size = Math.clamp(Math.sqrt(volume.width() * volume.height()), .38, 6);
        double length = (1.05 + 2.45 * weight + size * (.44 + .47 * weight)) * extension;
        double spread = (.22 + .24 * weight + .29 * size) * extension;
        long seed = seed(cue);
        double phase = vary(seed, 21) * Math.TAU;
        int flames = 8 + Math.round(weight * 6);
        for (int i = 0; i < (halo ? 7 : flames); i++) {
            int sample = 22 + i * 5;
            double angle = phase + i * GOLDEN_ANGLE + .42 * vary(seed, sample);
            Vec3 radial = shape.radial(angle);
            Vec3 tangent = shape.radial(angle + Math.PI * .5);
            double reach = length * (.55 + .47 * vary(seed, sample + 1));
            double flare = spread * (.48 + .77 * vary(seed, sample + 2));
            double width = spread * (.11 + .17 * vary(seed, sample + 3));
            double curl = 2 * vary(seed, sample + 4) - 1;
            Vec3 root = shape.point(reach * (.01 + .33 * drift), radial, flare * (.23 + drift * .20));
            Vec3 shoulder = shape.point(reach * (.19 + .27 * drift), radial, flare * .88);
            Vec3 hook = shape.point(reach * (.51 + .21 * drift), radial, flare * 1.11)
                    .add(tangent.scale(flare * curl * .24));
            Vec3 tip = shape.point(reach * (1 + .29 * drift), radial, flare * .86)
                    .add(tangent.scale(flare * curl * .46));
            if (halo) {
                flareHalo(pose, out, radial, tangent, root, hook.lerp(tip, .51), width * 1.52,
                        GOLD, light * (.14f + .12f * weight));
                continue;
            }
            var base = new Ring(root, width * .20, GOLD, light);
            var belly = new Ring(shoulder, width, GOLD, light);
            var taper = new Ring(hook, width * .44, GOLD, light);
            var end = new Ring(tip, 0, GOLD, light * .85f);
            tube(pose, out, radial, tangent, base, belly);
            tube(pose, out, radial, tangent, belly, taper);
            tube(pose, out, radial, tangent, taper, end);

        }

        if (halo) return;
        // Slender solid streaks separate from the larger volumes and carry the hottest tips farther downrange.
        int sparks = 16 + Math.round(weight * 18);
        for (int i = 0; i < sparks; i++) {
            int sample = 100 + i * 5;
            double angle = phase + .68 + i * GOLDEN_ANGLE + .48 * vary(seed, sample);
            Vec3 radial = shape.radial(angle);
            Vec3 tangent = shape.radial(angle + Math.PI * .5);
            double travel = length * (.23 + .91 * vary(seed, sample + 1) + .41 * progress);
            double scatter = spread * (.57 + 1.42 * vary(seed, sample + 2) + .35 * drift);
            double streak = length * (.085 + .24 * vary(seed, sample + 3));
            double width = .012 + spread * .042 * vary(seed, sample + 4);
            var tail = new Ring(shape.point(travel, radial, scatter), 0, GOLD, 0);
            var head = new Ring(shape.point(travel + streak * .82, radial, scatter * 1.12), width, GOLD, light * .96f);
            var tip = new Ring(shape.point(travel + streak, radial, scatter * 1.17), 0, GOLD, light * .82f);
            tube(pose, out, radial, tangent, tail, head);
            tube(pose, out, radial, tangent, head, tip);
        }
    }

    private static float opacity(double progress) {
        double fade = Math.clamp((progress - .15) / .85, 0, 1);
        return (float)Math.pow(1 - fade, 1.5);
    }

    private static void flareHalo(PoseStack pose, VertexConsumer out, Vec3 u, Vec3 v, Vec3 start, Vec3 end,
                                  double width, int color, float alpha) {
        Vec3 middle = start.lerp(end, .34);
        for (int shell = 1; shell <= 3; shell++) {
            var a = new Ring(start, 0, color, 0);
            var b = new Ring(middle, width * (.6 + shell * .43), color, alpha / (shell * shell));
            var c = new Ring(end, 0, color, 0);
            tube(pose, out, u, v, a, b);
            tube(pose, out, u, v, b, c);
        }
    }

    private static long seed(Cue cue) {
        return cue.sequence() ^ Long.rotateLeft(cue.tick(), 19)
                ^ cue.actor().getMostSignificantBits() ^ cue.actor().getLeastSignificantBits();
    }

    // Sample the same independent variations on every render of this cue.
    private static double vary(long seed, int index) {
        long bits = seed + 0x9e3779b97f4a7c15L * (index + 1);
        bits = (bits ^ bits >>> 30) * 0xbf58476d1ce4e5b9L;
        bits = (bits ^ bits >>> 27) * 0x94d049bb133111ebL;
        return ((bits ^ bits >>> 31) >>> 11) * 0x1.0p-53;
    }

    private static void tube(PoseStack pose, VertexConsumer out, Vec3 u, Vec3 v, Ring a, Ring b) {
        Vec3 a0 = corner(a, u, v, 0);
        Vec3 b0 = corner(b, u, v, 0);
        for (int i = 0; i < RING_X.length; i++) {
            int next = (i + 1) % RING_X.length;
            Vec3 a1 = corner(a, u, v, next);
            Vec3 b1 = corner(b, u, v, next);
            float face = i % 3 == 0 ? 1 : i % 3 == 1 ? .97f : .93f;
            if (a.radius > 0) {
                vertex(pose, out, a0, a.color, a.alpha * face);
                vertex(pose, out, a1, a.color, a.alpha * face);
                vertex(pose, out, b1, b.color, b.alpha * face);
            }
            if (b.radius > 0) {
                vertex(pose, out, a0, a.color, a.alpha * face);
                vertex(pose, out, b1, b.color, b.alpha * face);
                vertex(pose, out, b0, b.color, b.alpha * face);
            }
            a0 = a1;
            b0 = b1;
        }
    }

    private static Vec3 corner(Ring ring, Vec3 u, Vec3 v, int i) {
        return ring.center.add(u.scale(ring.radius * RING_X[i])).add(v.scale(ring.radius * .67 * RING_Y[i]));
    }

    private static void vertex(PoseStack pose, VertexConsumer out, Vec3 point, int color, float alpha) {
        out.addVertex(pose.last(), (float)point.x, (float)point.y, (float)point.z)
                .setColor(color >> 16 & 255, color >> 8 & 255, color & 255, Math.round(Math.min(1, alpha) * 255));
    }

    private record Ring(Vec3 center, double radius, int color, float alpha) {}

    private record Shape(Vec3 origin, Vec3 axis, Vec3 right, Vec3 up) {
        Vec3 radial(double angle) {
            return right.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
        }

        Vec3 point(double distance, Vec3 radial, double offset) {
            return origin.add(axis.scale(distance)).add(radial.scale(offset));
        }
    }
}
