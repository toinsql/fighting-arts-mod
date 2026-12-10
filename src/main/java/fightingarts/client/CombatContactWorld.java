package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderType;
import fightingarts.CombatFeedback.Cue;
import fightingarts.CombatFeedback.Kind;
import fightingarts.CombatPresentationConfig;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

public final class CombatContactWorld {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final WorldBloom BLOOM = new WorldBloom("fightingarts:combat_bloom", 5.5f);
    private static final ResourceLocation CONTACT = ResourceLocation.fromNamespaceAndPath(
            "fightingarts", "textures/matter/spark.png");
    private static final Deque<Cue> CONTACTS = new ArrayDeque<>();
    private static final Map<UUID, DashTrace> DASHES = new HashMap<>();

    private CombatContactWorld() {}

    static void receive(Cue cue) {
        if (cue.kind() == Kind.DASH_START) {
            if (DASHES.size() >= 32) DASHES.clear();
            DASHES.put(cue.actor(), new DashTrace(cue));
        } else if (cue.kind() == Kind.DASH_END) {
            var dash = DASHES.get(cue.actor());
            if (dash != null && cue.tick() >= dash.start.tick()) {
                dash.end = cue.point();
                dash.endTick = cue.tick() + 1;
            }
        } else if (cue.kind() != Kind.PERIODIC && (!cue.kind().frame() || cue.kind().confirmedFrame())) {
            if (CONTACTS.size() >= 32) CONTACTS.removeFirst();
            CONTACTS.addLast(cue);
        }
    }

    static void clear() {
        CONTACTS.clear();
        DASHES.clear();
        BLOOM.release();
    }

    static void reload() { BLOOM.reload(); }

    static boolean lookingAtImpact(net.minecraft.client.Camera camera, Vec3 point) {
        return point.subtract(camera.getPosition()).normalize().dot(new Vec3(camera.getLookVector())) >= .74;
    }

    public static void applyDashPose(net.minecraft.client.model.PlayerModel<?> model,
                                     net.minecraft.client.player.AbstractClientPlayer player, float partial) {
        DashTrace dash = DASHES.get(player.getUUID());
        var style = AnimationRenderer.STATES.get(player.getUUID());
        if (dash == null || style == null || !style.phase().equals("ACTIVE")) return;
        double now = player.level().getGameTime() + partial;
        double age = now - dash.start.tick();
        double release = Math.max(0, dash.endTick - dash.start.tick());
        if (age < 0 || age >= release + 3) return;

        var facing = Vec3.directionFromRotation(0, player.yBodyRotO
                + net.minecraft.util.Mth.wrapDegrees(player.yBodyRot - player.yBodyRotO) * partial);
        double forward = dash.start.direction().dot(facing);
        double side = dash.start.direction().dot(new Vec3(facing.z, 0, -facing.x));
        boolean air = dash.start.value() > 0;
        var pose = stride(Math.min(age, release));
        float blend = smooth(age / .65) * (1 - smooth((age - release) / 3));
        float lead = pose.lead * (air ? 1.15f : 1);
        float trail = pose.trail * (air ? .74f : 1);
        boolean leftLeads = Math.abs(side) > .3 ? side > 0 : (dash.start.sequence() & 1) == 0;
        var leadLeg = leftLeads ? model.leftLeg : model.rightLeg;
        var trailLeg = leftLeads ? model.rightLeg : model.leftLeg;
        leadLeg.xRot = net.minecraft.util.Mth.lerp(blend, leadLeg.xRot, lead * (float)forward);
        trailLeg.xRot = net.minecraft.util.Mth.lerp(blend, trailLeg.xRot, trail * (float)forward);
        leadLeg.zRot = net.minecraft.util.Mth.lerp(blend, leadLeg.zRot, (float)side * pose.spread);
        trailLeg.zRot = net.minecraft.util.Mth.lerp(blend, trailLeg.zRot, (float)side * -pose.spread * .65f);
        double roll = Math.abs(side) > .3 ? side : leftLeads ? .42 : -.42;
        model.body.zRot += (float)(roll * pose.roll * blend);
        model.leftPants.copyFrom(model.leftLeg);
        model.rightPants.copyFrom(model.rightLeg);
        model.jacket.zRot = model.body.zRot;
    }

    // Push-off, extended stride, then the leading foot comes back under the torso.
    private static final Stride PUSH = new Stride(-.82f, .58f, .52f, -.23f);
    private static final Stride EXTEND = new Stride(-1.02f, .72f, .64f, -.29f);
    private static final Stride PLANT = new Stride(-.31f, .22f, .23f, -.09f);

    private static Stride stride(double tick) {
        return tick < 1.35 ? PUSH.mix(EXTEND, smooth(tick / 1.35))
                : EXTEND.mix(PLANT, smooth((tick - 1.35) / 2.65));
    }

    private static float smooth(double value) {
        float t = (float)Math.clamp(value, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private record Stride(float lead, float trail, float spread, float roll) {
        Stride mix(Stride next, float alpha) {
            return new Stride(net.minecraft.util.Mth.lerp(alpha, lead, next.lead),
                    net.minecraft.util.Mth.lerp(alpha, trail, next.trail),
                    net.minecraft.util.Mth.lerp(alpha, spread, next.spread),
                    net.minecraft.util.Mth.lerp(alpha, roll, next.roll));
        }
    }

    static void render(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            BLOOM.composite(MC.getMainRenderTarget());
            return;
        }
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || MC.level == null
                || CONTACTS.isEmpty() && DASHES.isEmpty()) return;
        double now = MC.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        var camera = event.getCamera();
        Vec3 eye = camera.getPosition();
        Vec3 right = new Vec3(camera.getLeftVector()).scale(-1);
        Vec3 up = new Vec3(camera.getUpVector());
        var buffers = MC.renderBuffers().bufferSource();

        CONTACTS.removeIf(cue -> now - cue.tick() >= (cue.kind().confirmedFrame() ? 2.6
                : CombatHitFlame.isHit(cue.kind()) ? CombatHitFlame.duration(cue) : 5));
        renderHits(event.getPoseStack(), buffers, eye, now, true);
        renderHits(event.getPoseStack(), buffers, eye, now, false);
        for (Cue cue : CONTACTS) {
            double age = now - cue.tick();
            if (CombatHitFlame.isHit(cue.kind()) || age < 0 || eye.distanceToSqr(cue.point()) > 32 * 32) continue;
            if (cue.kind().confirmedFrame()) {
                if (CombatPresentationConfig.PROFILE.get() != CombatPresentationConfig.Profile.OFF
                        && lookingAtImpact(camera, cue.point())) {
                    var light = buffers.getBuffer(CombatHitFlame.LAYER);
                    CombatHitFlame.renderSignatureFlash(event.getPoseStack(), light, cue, eye, age);
                }
                continue;
            }
            if (MC.player != null && cue.actor().equals(MC.player.getUUID())
                    && MC.options.getCameraType().isFirstPerson() && eye.distanceToSqr(cue.point()) < .36) continue;
            float fade = (float)Math.pow(1 - age / 5, 2);
            double size = (cue.kind() == Kind.PARRY ? .26 : .15)
                    * (.65 + .85 * Math.min(1, age));
            int color = switch (cue.kind()) {
                case BLOCK -> 0x9bdbff;
                case PARRY -> 0xffd381;
                default -> 0xffffff;
            };
            SkillMesh.sprite(event.getPoseStack(), buffers, CONTACT,
                    cue.point().subtract(eye).subtract(cue.direction().scale(.055)),
                    right.scale(size * 1.25), up.scale(size), fade, color);
        }
        DASHES.values().removeIf(dash -> now - dash.start.tick() > 9);
        for (var dash : DASHES.values()) {
            var player = MC.level.getPlayerByUUID(dash.start.actor());
            Vec3 from = dash.start.point();
            Vec3 to = dash.end != null ? dash.end : player == null ? from
                    : player.getPosition(event.getPartialTick().getGameTimeDeltaPartialTick(false));
            double length = Math.clamp(to.subtract(from).dot(dash.start.direction()), 0, 3);
            if (length < .1) continue;
            float fade = 1 - smooth((now - dash.endTick) / 5);
            if (fade <= 0 || eye.distanceToSqr(to) > 32 * 32) continue;
            Vec3 side = dash.start.direction().cross(new Vec3(0, 1, 0)).scale(.35);
            var wind = buffers.getBuffer(RenderType.dragonRays());
            for (int lane = 0; lane < 5; lane++) {
                double sign = lane % 2 == 0 ? -1 : 1;
                double height = .29 + lane * .17 + (dash.start.value() > 0 ? .20 : 0);
                Vec3 tangent = dash.start.direction();
                Vec3 head = from.add(tangent.scale(length)).subtract(eye);
                Vec3 span = SkillMesh.facingSide(tangent, head.scale(-1)).scale(lane < 2 ? .13 : .055);
                var knots = new BreezePoint[9];
                double tail = length * (.42 * (1 - fade) + lane * .08);
                for (int i = 0; i < knots.length; i++) {
                    float t = i / (float)(knots.length - 1);
                    double distance = tail + (length - tail) * t;
                    double spread = .75 + 1.35 * Math.pow(1 - t, 2) + .5 * (1 - fade);
                    Vec3 center = from.subtract(eye).add(tangent.scale(distance))
                            .add(side.scale(sign * spread))
                            .add(0, height + (to.y - from.y) * distance / length
                                    + .23 * Math.sin(t * Math.PI + lane * .42) + .26 * (1 - fade), 0);
                    float taper = (float)Math.sin(t * Math.PI);
                    knots[i] = new BreezePoint(center, span.scale(.13 + taper), taper * fade * (lane < 2 ? .20f : .10f));
                    if (i > 0) drawWind(event.getPoseStack(), wind, knots[i - 1], knots[i]);
                }
            }
        }
        buffers.endBatch(SkillMesh.layer(CONTACT));
        buffers.endBatch(CombatHitFlame.LAYER);
        buffers.endBatch(RenderType.dragonRays());
        if (CombatPresentationConfig.POST_PROCESSING.get()
                && CombatPresentationConfig.PROFILE.get() == CombatPresentationConfig.Profile.STANDARD) {
            renderBloomMask(event, buffers, eye, now);
        }
    }

    private static void renderBloomMask(RenderLevelStageEvent event,
                                        net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers,
                                        Vec3 eye, double now) {
        var sources = CONTACTS.stream().filter(cue -> cue.volume() != null && CombatHitFlame.isHit(cue.kind())
                && now >= cue.tick() && eye.distanceToSqr(cue.point()) <= 32 * 32).limit(8).toList();
        if (sources.isEmpty()) return;
        var scene = MC.getMainRenderTarget();
        var particles = event.getLevelRenderer().getParticlesTarget();
        var output = particles == null ? scene : particles;
        try {
            if (!BLOOM.bindMask(scene)) return;
            var light = buffers.getBuffer(CombatHitFlame.LAYER);
            for (Cue cue : sources) CombatHitFlame.render(event.getPoseStack(), light, cue, eye, now - cue.tick(), false);
            buffers.endBatch(CombatHitFlame.LAYER);
        } finally {
            output.bindWrite(false);
        }
    }

    private static void renderHits(PoseStack pose, net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers,
                                   Vec3 eye, double now, boolean halo) {
        RenderType layer = halo ? RenderType.dragonRays() : CombatHitFlame.LAYER;
        for (Cue cue : CONTACTS) {
            double age = now - cue.tick();
            double distance = eye.distanceToSqr(cue.point());
            if (!CombatHitFlame.isHit(cue.kind()) || age < 0 || distance > 32 * 32) continue;
            var light = buffers.getBuffer(layer);
            CombatHitFlame.render(pose, light, cue, eye, age, halo);
            boolean nearCamera = MC.player != null && cue.actor().equals(MC.player.getUUID())
                    && MC.options.getCameraType().isFirstPerson() && distance < .36;
            if (age < 5 && !nearCamera) CombatHitFlame.renderFront(pose, light, cue, eye, age, halo);
        }
        buffers.endBatch(layer);
    }

    private static void drawWind(PoseStack pose, VertexConsumer vertices, BreezePoint from, BreezePoint to) {
        for (int side = -1; side <= 1; side += 2) {
            Vec3 outerFrom = from.center.add(from.width.scale(side));
            Vec3 outerTo = to.center.add(to.width.scale(side));
            if (side > 0) {
                windVertex(pose, vertices, from.center, from.alpha);
                windVertex(pose, vertices, outerFrom, 0);
                windVertex(pose, vertices, outerTo, 0);
                windVertex(pose, vertices, from.center, from.alpha);
                windVertex(pose, vertices, outerTo, 0);
                windVertex(pose, vertices, to.center, to.alpha);
            } else {
                windVertex(pose, vertices, from.center, from.alpha);
                windVertex(pose, vertices, outerTo, 0);
                windVertex(pose, vertices, outerFrom, 0);
                windVertex(pose, vertices, from.center, from.alpha);
                windVertex(pose, vertices, to.center, to.alpha);
                windVertex(pose, vertices, outerTo, 0);
            }
        }
    }

    private static void windVertex(PoseStack pose, VertexConsumer vertices, Vec3 point, float alpha) {
        vertices.addVertex(pose.last(), (float)point.x, (float)point.y, (float)point.z)
                .setColor(255, 255, 255, Math.round(alpha * 255));
    }

    private record BreezePoint(Vec3 center, Vec3 width, float alpha) {}

    private static final class DashTrace {
        final Cue start;
        Vec3 end;
        long endTick;

        DashTrace(Cue start) {
            this.start = start;
            this.endTick = start.tick() + fightingarts.CombatDash.DURATION;
        }
    }
}
