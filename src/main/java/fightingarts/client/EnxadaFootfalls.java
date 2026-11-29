package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fightingarts.StyleId;
import fightingarts.StyleMode;
import fightingarts.StyleState;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

final class EnxadaFootfalls {
    private static final int LIFETIME = 100;
    private static final double REACH = 30;
    private static final Vec3 UP = EnxadaMesh.UP;
    private static final RenderType WOOD = RenderType.entityCutoutNoCull(EnxadaClient.texture("wood_vines"));
    private static final RenderType LEAF = RenderType.entityCutoutNoCull(EnxadaClient.texture("white"));
    private static final Map<AbstractClientPlayer, Tracker> TRACKERS = new WeakHashMap<>();
    private static final List<Sprout> SPROUTS = new ArrayList<>();

    private EnxadaFootfalls() {}

    static void clear() {
        TRACKERS.clear();
        SPROUTS.clear();
    }

    static void tick(ClientLevel level, long now) {
        SPROUTS.removeIf(sprout -> now - sprout.started() >= LIFETIME);
        for (var player : level.players()) {
            var style = AnimationRenderer.STATES.get(player.getUUID());
            if (style == null || style.style() != StyleId.ENXADA || style.mode() != StyleMode.AWAKENED
                    || !style.phase().equals("ACTIVE") || !player.isAlive() || player.isSpectator()
                    || player.isPassenger() || player.isInWater() || player.isInLava() || player.onClimbable()
                    || player.getAbilities().flying || player.isFallFlying() || player.isSleeping()) {
                TRACKERS.remove(player);
                continue;
            }
            TRACKERS.computeIfAbsent(player, ignored -> new Tracker()).tick(level, player, style, now);
        }
    }

    private static final class Tracker {
        private Vec3 previous;
        private boolean grounded;
        private boolean hasStepped;
        private double phase;
        private float yaw;

        void tick(ClientLevel level, AbstractClientPlayer player, StyleState style, long now) {
            Vec3 position = player.position();
            Vec3 from = previous;
            float previousYaw = yaw;
            Vec3 movement = from == null ? Vec3.ZERO : position.subtract(from);
            boolean reset = from == null || movement.horizontalDistanceSqr() > 2.25
                    || movement.y > 1.5 || (grounded && movement.y < -1.5);
            boolean walking = movement.horizontalDistanceSqr() > .018 * .018;
            boolean landing = !reset && !grounded;
            previous = position;
            yaw = player.yBodyRot;
            grounded = player.onGround();
            if (!grounded) return;
            var pose = EnxadaAnimation.footfallPose(player, style);
            if (pose == null) return;
            double before = phase;
            phase = pose.phase();
            if (reset) return;
            Vec3 ahead = walking ? movement.multiply(1, 0, 1).normalize() : Vec3.directionFromRotation(0, yaw);
            if (landing) {
                Vec3[] soles = pose.soles(player, position, yaw, -1);
                if (soles == null) return;
                for (int foot = 0; foot < soles.length; foot++) {
                    Vec3 point = surface(level, player, soles[foot], soles[foot].y + .23, soles[foot].y - .075);
                    if (point != null) plant(level, player, point, ahead, foot, now);
                }
                return;
            }
            if (!walking || pose.gait() == null) return;
            double advance = AnimationRenderer.wrapCycle(phase - before);
            if (advance > .5) return;
            // The seam is a single contact at phase zero, shared by the end and start of the loop.
            if (!hasStepped && before < 1e-6)
                step(level, player, pose, from, previousYaw, ahead, 0, now - 1);
            double middle = crossed(before, advance, pose.markerPhase());
            if (middle >= 0)
                step(level, player, pose, from.lerp(position, middle), Mth.rotLerp((float)middle, previousYaw, yaw),
                        ahead, 1, now - 1 + middle);
            double seam = crossed(before, advance, 0);
            if (seam >= 0)
                step(level, player, pose, from.lerp(position, seam), Mth.rotLerp((float)seam, previousYaw, yaw),
                        ahead, 0, now - 1 + seam);
            hasStepped = true;
        }
    }

    private static double crossed(double before, double advance, double marker) {
        double distance = marker > before ? marker - before : marker + 1 - before;
        return advance > 0 && distance <= advance ? distance / advance : -1;
    }

    private static int contactFoot(String gait, int marker) {
        // At the loop seam the leading sole is left, except when the clip steps to the right.
        return gait.equals("walk_right") ? marker : 1 - marker;
    }

    private static void step(ClientLevel level, AbstractClientPlayer player, EnxadaAnimation.FootfallPose pose,
                             Vec3 position, float yaw, Vec3 ahead, int marker, double started) {
        Vec3[] soles = pose.soles(player, position, yaw, marker);
        if (soles == null) return;
        int foot = contactFoot(pose.gait(), marker);
        Vec3 sole = soles[foot];
        Vec3 point = surface(level, player, sole, Math.max(sole.y, position.y) + .28, position.y - .36);
        if (point != null) plant(level, player, point, ahead, foot, started);
    }

    private static Vec3 surface(ClientLevel level, AbstractClientPlayer player, Vec3 sole, double top, double bottom) {
        if (!level.hasChunkAt(BlockPos.containing(sole))) return null;
        var hit = level.clip(new ClipContext(new Vec3(sole.x, top, sole.z), new Vec3(sole.x, bottom, sole.z),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.of(player)));
        return hit.getType() == HitResult.Type.BLOCK && hit.getDirection() == Direction.UP ? hit.getLocation() : null;
    }

    private static void plant(ClientLevel level, AbstractClientPlayer player, Vec3 point, Vec3 ahead, int foot,
                              double started) {
        var random = RandomSource.create((long)(started * 43) + player.getId() * 1879L + foot * 733L);
        var branches = new Branch[3];
        double direction = Math.atan2(ahead.z, ahead.x);
        double outward = direction + (foot == 0 ? .5 : -.5) * Math.PI;
        for (int i = 0; i < branches.length; i++) {
            double angle = outward + (i - 1) * 1.5 + (random.nextDouble() - .5) * .55;
            double turn = (i % 2 == 0 ? 1 : -1) * (.76 + .72 * random.nextDouble());
            double height = (i == 1 ? .73 : .34) + random.nextDouble() * .21;
            double reach = .24 + random.nextDouble() * .21;
            branches[i] = new Branch(angle, turn, height, reach, i * 1.7, random.nextDouble() * Math.TAU);
        }
        SPROUTS.add(new Sprout(point, started, branches));
        var state = level.getBlockState(BlockPos.containing(point.add(0, -.015, 0)));
        for (int i = 0; i < 4; i++) {
            level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state), point.x, point.y + .025, point.z,
                    (random.nextDouble() - .5) * .24, .08 + random.nextDouble() * .09,
                    (random.nextDouble() - .5) * .24);
        }
    }

    static void render(ClientLevel level, PoseStack pose, MultiBufferSource buffers, Vec3 eye, double now) {
        if (SPROUTS.isEmpty()) return;
        renderLayer(level, pose, buffers.getBuffer(WOOD), eye, now, true);
        renderLayer(level, pose, buffers.getBuffer(LEAF), eye, now, false);
    }

    private static void renderLayer(ClientLevel level, PoseStack pose, VertexConsumer out, Vec3 eye, double now,
                                    boolean bark) {
        for (Sprout sprout : SPROUTS) {
            double age = now - sprout.started();
            if (age < 0 || age >= LIFETIME || sprout.point().distanceToSqr(eye) > REACH * REACH) continue;
            int light = LevelRenderer.getLightColor(level, BlockPos.containing(sprout.point().add(0, .08, 0)));
            var relative = sprout.point().subtract(eye);
            pose.pushPose();
            pose.translate(relative.x, relative.y, relative.z);
            for (int i = 0; i < sprout.branches().length; i++)
                renderBranch(pose, out, sprout.branches()[i], age, i == 1, bark, light);
            pose.popPose();
        }
    }

    private static void renderBranch(PoseStack pose, VertexConsumer out, Branch branch, double age, boolean main,
                                     boolean bark, int light) {
        double grow = 1 - Math.pow(1 - Math.clamp((age - branch.delay()) / 13, 0, 1), 2.4);
        double retract = AttackHotbar.ease((age - (LIFETIME - 16)) / 16);
        double length = grow * (1 - retract);
        if (length < .008) return;
        double swing = .057 * Math.sin(age * .20 + branch.phase())
                + .16 * Math.sin(grow * Math.PI) * Math.cos(age * .51);
        double width = (main ? .074 : .047) * Math.min(1, length * 4);
        if (bark) {
            Vec3[] spine = new Vec3[9];
            for (int i = 0; i < spine.length; i++)
                spine[i] = branch.point(length * i / (spine.length - 1), swing);
            tube(pose, out, spine, width, 0xc3a584, light);
            return;
        }
        Vec3[] twine = new Vec3[13];
        Vec3 guide = new Vec3(-Math.sin(branch.angle()), 0, Math.cos(branch.angle()));
        for (int i = 0; i < twine.length; i++) {
            double t = length * i / (twine.length - 1);
            Vec3 center = branch.point(t, swing);
            Vec3 axis = branch.point(t + .008, swing).subtract(center).normalize();
            Vec3 across = axis.cross(guide).normalize();
            double wrap = branch.phase() + t * 17;
            Vec3 radial = across.scale(Math.cos(wrap)).add(axis.cross(across).scale(Math.sin(wrap)));
            twine[i] = center.add(radial.scale(width * (1 - .80 * t) + .009));
        }
        tube(pose, out, twine, width * .32, 0x54792b, light);
        for (int i = 0; i < 3; i++) {
            double at = .31 + i * .24;
            double open = AttackHotbar.ease((length - at) / .15)
                    * (1 - AttackHotbar.ease((age - 78 - i) / 13));
            if (open <= .005) continue;
            Vec3 joint = branch.point(at, swing);
            Vec3 direction = Vec3.directionFromRotation(0, (float)Math.toDegrees(branch.angle() + i * 2.3));
            double flutter = .10 * Math.sin(age * .34 + i + branch.phase());
            leaf(pose, out, joint, direction, open, flutter, main && i == 2, light);
        }
    }

    private static Vec3 across(Vec3 axis) {
        return axis.cross(Math.abs(axis.y) > .9 ? new Vec3(1, 0, 0) : UP).normalize();
    }

    private static void tube(PoseStack pose, VertexConsumer out, Vec3[] spine, double width, int tint, int light) {
        Vec3[] previous = null;
        Vec3 side = null;
        for (int i = 0; i < spine.length; i++) {
            Vec3 axis = spine[Math.min(i + 1, spine.length - 1)].subtract(spine[Math.max(i - 1, 0)]).normalize();
            side = side == null ? across(axis) : side.subtract(axis.scale(side.dot(axis))).normalize();
            Vec3 normal = axis.cross(side);
            float v = i / (float)(spine.length - 1);
            double radius = width * (1 - .94 * v);
            Vec3[] ring = {spine[i].add(side.scale(radius)), spine[i].add(normal.scale(radius)),
                    spine[i].subtract(side.scale(radius)), spine[i].subtract(normal.scale(radius))};
            if (previous != null) {
                float lastV = (i - 1) / (float)(spine.length - 1);
                for (int j = 0; j < ring.length; j++) {
                    int next = (j + 1) % ring.length;
                    Vec3 face = ring[j].subtract(spine[i]).add(ring[next].subtract(spine[i])).normalize();
                    float u = j / 4f, nextU = (j + 1) / 4f;
                    vertex(pose, out, previous[j], face, u, lastV, tint, light);
                    vertex(pose, out, previous[next], face, nextU, lastV, tint, light);
                    vertex(pose, out, ring[next], face, nextU, v, tint, light);
                    vertex(pose, out, ring[j], face, u, v, tint, light);
                }
            }
            previous = ring;
        }
    }

    private static void leaf(PoseStack pose, VertexConsumer out, Vec3 joint, Vec3 direction, double open,
                             double flutter, boolean rose, int light) {
        double size = (rose ? .115 : .195) * open;
        Vec3 mid = joint.add(direction.scale(size * .55)).add(0, size * (.38 + flutter), 0);
        Vec3 tip = joint.add(direction.scale(size * (rose ? .81 : 1.12))).add(0, size * (.52 + flutter), 0);
        Vec3 ribs = direction.cross(UP).scale(size * .29);
        Vec3 ridge = mid.add(0, size * .20, 0);
        int bright = rose ? 0x942a45 : 0x739938;
        int dark = rose ? 0x4f1428 : 0x34591d;
        leafFace(pose, out, joint, mid.add(ribs), tip, ridge, bright, light);
        leafFace(pose, out, ridge, tip, mid.subtract(ribs), joint, dark, light);
        if (rose) leafFace(pose, out, mid.subtract(ribs), mid.add(0, size * .74, 0), mid.add(ribs), ridge, 0xb93c58, light);
    }

    private static void leafFace(PoseStack pose, VertexConsumer out, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color,
                                 int light) {
        Vec3 normal = c.subtract(a).cross(b.subtract(a)).normalize();
        if (normal.y < 0) normal = normal.scale(-1);
        vertex(pose, out, a, normal, 0, 0, color, light);
        vertex(pose, out, b, normal, 0, 1, color, light);
        vertex(pose, out, c, normal, 1, 1, color, light);
        vertex(pose, out, d, normal, 1, 0, color, light);
    }

    private static void vertex(PoseStack pose, VertexConsumer out, Vec3 p, Vec3 normal, float u, float v, int color,
                               int light) {
        out.addVertex(pose.last(), (float)p.x, (float)p.y, (float)p.z)
                .setColor(color >> 16 & 255, color >> 8 & 255, color & 255, 255)
                .setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(pose.last(), (float)normal.x, (float)normal.y, (float)normal.z);
    }

    private record Sprout(Vec3 point, double started, Branch[] branches) {}

    private record Branch(double angle, double turn, double height, double reach, double delay, double phase) {
        Vec3 point(double t, double sway) {
            double bend = angle + turn * t + sway * t * t;
            double distance = reach * t * (1.5 - .45 * t);
            return new Vec3(Math.cos(bend) * distance, height * t * (.64 + .36 * t) - .025,
                    Math.sin(bend) * distance);
        }
    }
}
