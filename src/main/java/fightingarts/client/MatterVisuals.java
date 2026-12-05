package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import fightingarts.MatterAnimationTiming;
import fightingarts.MatterNetwork;
import fightingarts.StyleId;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Vector3f;

final class MatterVisuals {
    private static final Minecraft MC = Minecraft.getInstance();
    static final double CUFF_LINK_WIDTH = .037;
    private static final double CHAIN_WIDTH = .064;
    private static final double LINK_LENGTH = .234;
    private static final ResourceLocation CHAIN = ResourceLocation.withDefaultNamespace("textures/block/chain.png");
    private static final List<MatterNetwork.Effect> EFFECTS = new ArrayList<>();
    private static final List<EyeEmitter> EYES = new ArrayList<>();
    private static Vec3 privateMark;
    private static final AwakeningAtmosphere.Profile LIGHT = new AwakeningAtmosphere.Profile(new Vec3(1, .99, 1), 30, 12);
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final int WHITE = 0xffffff, LILAC = 0xc9c2f5;

    private MatterVisuals() {}

    static void clear() { EFFECTS.clear(); clearEyes(); privateMark = null; MatterDissolve.clear(); MatterChainPhysics.clear(); }

    private static void clearEyes() {
        EYES.clear();
        MatterEyesMaterial.clearEmitters();
    }

    static void clearMark() { privateMark = null; }

    static void receive(MatterNetwork.Effect effect) {
        if (MC.level == null) return;
        switch (effect.visual()) {
            case MARK -> { privateMark = effect.point(); return; }
            case CLEAR_MARK -> { privateMark = null; return; }
            case CUT_CEREMONY, MATTER_CEREMONY -> { MatterCinematic.receive(effect); return; }
            default -> {}
        }
        if (effect.visual() == MatterNetwork.Visual.REBUILD || effect.visual() == MatterNetwork.Visual.REBUILD_CANCEL) {
            MatterRebuildEffects.flow(effect);
            return;
        }
        if (EFFECTS.size() >= 320) EFFECTS.removeFirst();
        EFFECTS.add(effect);
    }

    static AwakeningAtmosphere.Sample atmosphere(Vec3 viewer, float partial) {
        if (MC.level == null) return AwakeningAtmosphere.Sample.brighten(0);
        double now = MC.level.getGameTime() + partial;
        double amount = 0;
        for (var effect : EFFECTS) {
            if (switch (effect.visual()) {
                case AWAKEN, MATTER_AWAKEN, ANGEL, ANGEL_CHARGE -> false;
                default -> true;
            }) continue;
            double age = now - effect.start();
            if (age < 0 || age >= effect.duration()) continue;
            double phase = Math.min(1, Math.min(age / 3, (effect.duration() - age) / 20));
            amount = Math.max(amount, LIGHT.influence(viewer.distanceTo(effect.point())) * phase
                    * (effect.visual() == MatterNetwork.Visual.ANGEL_CHARGE ? 1
                    : effect.visual() == MatterNetwork.Visual.ANGEL ? .68 : .48));
        }
        return AwakeningAtmosphere.Sample.brighten(amount);
    }

    static void render(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            MatterEyesMaterial.beginEmitters();
            return;
        }
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || MC.level == null || MC.player == null) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        double now = MC.level.getGameTime() + partial;
        var camera = event.getCamera();
        MatterWeaponRig.worldProjection(event.getProjectionMatrix(), event.getModelViewMatrix());
        Vec3 eye = camera.getPosition();
        Vec3 right = new Vec3(camera.rotation().transform(new Vector3f(1, 0, 0)));
        Vec3 up = new Vec3(camera.rotation().transform(new Vector3f(0, 1, 0)));
        PoseStack pose = event.getPoseStack();
        var buffers = MC.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(-eye.x, -eye.y, -eye.z);
        EFFECTS.removeIf(effect -> now - effect.start() > effect.duration());
        MatterChainPhysics.discardStale(now);
        for (var effect : EFFECTS) {
            double age = now - effect.start();
            if (age >= 0 && effect.point().distanceToSqr(eye) < 100 * 100)
                draw(pose, buffers, effect, age, eye, right, up, partial);
        }
        for (var player : MC.level.players()) {
            if (player.distanceToSqr(eye) > 48 * 48 || player.isInvisible()
                    || !MatterClient.visibleInDomain(player.getId())) continue;
            var style = AnimationRenderer.STATES.get(player.getUUID());
            if (style == null || style.style() != StyleId.MATERIA || style.swords().size() < 2
                    || style.swords().get(0).isEmpty() || style.swords().get(1).isEmpty()) continue;
            equipment(pose, buffers, player, style, partial, now, eye);
            var state = MatterClient.status(player.getUUID());
            if (state != null && state.has(MatterNetwork.ANGEL)) {
                double age = now - (state.flightEnd() - MatterAnimationTiming.ANGEL_FORM_TICKS);
                MatterBirds.luminous(pose, buffers, player.getPosition(partial).add(0, .45, 0),
                        eye, player.getId(), age, MatterAnimationTiming.ANGEL_FORM_TICKS);
            }
            double spinTail = MatterClient.spinTail(player.getUUID(), now);
            if (state != null && (state.action() == 3 || spinTail > .003)) {
                double elapsed = MatterClient.spinAge(player.getUUID(), now);
                Vec3 point = player.getPosition(partial).add(0, .78, 0);
                spinField(pose, buffers, point, elapsed, state.action() == 3 ? 1 : spinTail);
            }
            if (state != null && state.has(MatterNetwork.MATTER) && style.phase().equals("ACTIVE")) {
                Vec3 center = player.getPosition(partial).add(0, .75, 0);
                for (int i = 0; i < 6; i++) {
                    double angle = i * 1.047 + now * .04;
                    Vec3 at = center.add(Math.cos(angle) * (.6 + i * .12), ((now + i * 8) % 35) / 20, Math.sin(angle) * (.6 + i * .12));
                    if (at.distanceToSqr(eye) > .6) sprite(pose, buffers, "spark", at, right, up, .12, .13,
                            (float)(.25 + .30 * Math.sin(Math.PI * ((now + i * 8) % 35) / 35)), WHITE);
                }
            }
        }
        MatterCinematic.render(pose, buffers, eye, right, up, partial);
        Vec3 aimMark = MatterClient.markAim();
        if (aimMark != null) mark(pose, buffers, aimMark, now, .59f);
        if (privateMark != null && privateMark.distanceToSqr(eye) < 55 * 55)
            mark(pose, buffers, privateMark, now, .94f);
        MatterDissolve.render(pose, buffers, now, eye);
        MatterRebuildEffects.render(pose, buffers, eye, event.getFrustum(), event.getLevelRenderer().getParticlesTarget(), now);
        domain(event, pose, buffers, now, partial, eye, right, up);
        buffers.endBatch();
        try {
            lightMask(event, pose, buffers, eye, right, up, now, partial);
        } finally {
            EYES.clear();
        }
        pose.popPose();
    }

    private static void lightMask(RenderLevelStageEvent event, PoseStack pose, MultiBufferSource.BufferSource buffers,
                                  Vec3 eye, Vec3 right, Vec3 up, double now, float partial) {
        var sources = EFFECTS.stream().filter(effect -> {
            double age = now - effect.start();
            return age >= 0 && age < effect.duration()
                    && (effect.visual() == MatterNetwork.Visual.ANGEL_CHARGE || effect.point().distanceToSqr(eye) > 1)
                    && effect.point().distanceToSqr(eye) < 48 * 48 && switch (effect.visual()) {
                        case ANGEL, ANGEL_CHARGE, AWAKEN, MATTER_AWAKEN, BOLT, LIGHTNING, SPARK -> true;
                        default -> false;
                    };
        }).limit(8).toList();
        if (sources.isEmpty() && EYES.isEmpty()) return;
        var main = MC.getMainRenderTarget();
        var particles = event.getLevelRenderer().getParticlesTarget();
        var output = particles == null ? main : particles;
        try {
            if (!MatterBloom.bindMask(main)) return;
            for (var effect : sources) {
                float fade = (float)(1 - (now - effect.start()) / effect.duration());
                if (effect.visual() == MatterNetwork.Visual.ANGEL_CHARGE) {
                    chargeHalo(pose, buffers, effect, eye, right, up, now - effect.start(), partial, true);
                } else if (effect.visual() == MatterNetwork.Visual.BOLT || effect.visual() == MatterNetwork.Visual.LIGHTNING && effect.size() > 0) {
                    lightning(pose, buffers, effect.point(), effect.end(), eye, effect.start(), fade * .43f, effect.size());
                } else {
                    double size = effect.visual() == MatterNetwork.Visual.LIGHTNING ? 1.6 : Math.min(3.5, effect.size() * .85);
                    Vec3 point = effect.point().add(0,
                            effect.visual() == MatterNetwork.Visual.SPARK || effect.visual() == MatterNetwork.Visual.LIGHTNING ? 0 : 1.4, 0);
                    sprite(pose, buffers, "spark", point, right, up, size, size, fade * .55f, WHITE);
                }
            }
            var eyeLight = EnxadaMesh.layer(buffers, MatterClient.texture("white"));
            for (EyeEmitter emitter : EYES) {
                Vec3 center = emitter.center.add(eye);
                Vec3 view = eye.subtract(center).normalize();
                float alpha = emitter.power * (float)AttackHotbar.ease(emitter.forward.dot(view) * 1.8) * .75f;
                if (alpha > .005f)
                    eyeHalo(pose, eyeLight, center.add(view.scale(.029)), right, up, .172, .103, alpha);
            }
            buffers.endBatch();
        } finally {
            output.bindWrite(false);
        }
    }

    static void emitEye(PoseStack pose, Vec3 local, float power) {
        if (EYES.size() >= 48) return;
        var matrix = pose.last().pose();
        Vec3 center = new Vec3(matrix.transformPosition(local.toVector3f()));
        if (center.lengthSqr() > 28 * 28) return;
        Vec3 front = new Vec3(matrix.transformDirection(new Vector3f(0, 0, -1))).normalize();
        EYES.add(new EyeEmitter(center, front, power));
    }

    private static void eyeHalo(PoseStack pose, VertexConsumer out, Vec3 center, Vec3 right, Vec3 up,
                                double width, double height, float alpha) {
        for (int i = 0; i < 16; i++) {
            double a = i * Math.TAU / 16, b = (i + 1) * Math.TAU / 16;
            Vec3 first = right.scale(width * Math.cos(a)).add(up.scale(height * Math.sin(a)));
            Vec3 next = right.scale(width * Math.cos(b)).add(up.scale(height * Math.sin(b)));
            EnxadaMesh.vertex(pose, out, center, .5f, .5f, alpha, WHITE);
            EnxadaMesh.vertex(pose, out, center.add(first), .5f, .5f, 0, WHITE);
            EnxadaMesh.vertex(pose, out, center.add(next), .5f, .5f, 0, WHITE);
            EnxadaMesh.vertex(pose, out, center, .5f, .5f, alpha, WHITE);
        }
    }

    private record EyeEmitter(Vec3 center, Vec3 forward, float power) {}

    private static void draw(PoseStack pose, MultiBufferSource buffers, MatterNetwork.Effect effect,
                             double age, Vec3 eye, Vec3 right, Vec3 up, float partial) {
        Vec3 point = effect.point(), end = effect.end();
        double size = effect.size();
        double life = Math.clamp(age / effect.duration(), 0, 1);
        float fade = (float)(1 - life);
        switch (effect.visual()) {
            case SLASH, STRAIGHT_SLASH -> {
                boolean straight = effect.visual() == MatterNetwork.Visual.STRAIGHT_SLASH;
                Vec3 front = end.subtract(point).normalize();
                if (front.lengthSqr() < .01) front = point.subtract(eye).normalize();
                Vec3 side = new Vec3(-front.z, 0, front.x).normalize();
                if (side.lengthSqr() < .01) side = right;
                Vec3 high = front.cross(side).normalize();
                Vec3 diagonal = straight ? side : side.scale(.79).add(high.scale(.61)).normalize();
                Vec3 center = point.lerp(end, Math.min(1, age));
                double ghost = Math.max(0, age - 1);
                double clearance = effect.owner() == MC.player.getId() && MC.options.getCameraType().isFirstPerson()
                        ? AttackHotbar.ease((center.distanceTo(eye) - .50) / 1.55) : 1;
                cuttingArc(pose, buffers, center, front, diagonal, size * .50, size * (straight ? .12 : .27),
                        fade * (float)(clearance * Math.pow(.53, ghost)), straight ? 0 : 1);
                if (!straight && ghost < .2) {
                    Vec3 lifted = center.add(front.scale(.055));
                    cuttingArc(pose, buffers, lifted, front, diagonal, size * .49, size * .095,
                            fade * (float)clearance * .88f, 1.5);
                }
            }
            case CROSS -> {
                Vec3 front = end.subtract(point).multiply(1, 0, 1).normalize();
                if (front.lengthSqr() < .01) front = point.subtract(eye).multiply(1, 0, 1).normalize();
                Vec3 side = UP.cross(front);
                Vec3 center = point.add(front.scale(.52 * AttackHotbar.ease(age / 4)));
                cuttingArc(pose, buffers, center, front, side.add(UP).normalize(), size * .63, size * .30, fade);
                cuttingArc(pose, buffers, center.subtract(front.scale(.11)), front, side.subtract(UP).normalize(),
                        size * .63, size * .30, fade * .94f);
            }
            case BOLT -> lightningCluster(pose, buffers, point, end, eye, effect.start(), fade, size, 3);
            case LIGHTNING -> {
                if (size > 0) lightningCluster(pose, buffers, point, end, eye, effect.start(), fade, size, 5);
                float flash = (float)Math.max(0, 1 - age / 4);
                sprite(pose, buffers, "spark", point.add(0, .22, 0), right, up, 2.3 - life, 2.3 - life, flash, WHITE);
                ring(pose, buffers, "slash", point.add(0, .058, 0), .25 + life * 1.5, 0, fade * .78f, 8);
            }
            case SPARK -> {
                sprite(pose, buffers, "spark", point, right, up, size * (1.1 + life), size * (1.1 + life), fade, WHITE);
                for (int i = 0; i < 6; i++) {
                    double angle = Math.PI * 2 * i / 6 + effect.start() * .29;
                    Vec3 at = point.add(Math.cos(angle) * life * size, Math.sin(angle * 2) * life - life * life * .45,
                            Math.sin(angle) * life * size);
                    sprite(pose, buffers, "spark", at, right, up, size * .35, size * .35, fade, LILAC);
                }
            }
            case HAND -> {
                double rise = AttackHotbar.ease(age / 6);
                var caster = MC.level.getEntity(effect.owner());
                Vec3 facing = caster == null ? end.subtract(point) : caster.position().subtract(point);
                Vec3 root = point.lerp(end, Math.clamp((age - 6) / 12, 0, 1) * .26)
                        .add(0, (rise - 1) * size * .9, 0);
                double curl = .65 * Math.sin(Math.PI * Math.clamp(age / 12, 0, 1));
                sculptedHand(pose, buffers, root, facing, size * .85, curl, 1, (float)Math.min(1, fade * 2));
                ring(pose, buffers, "slash", point.add(0, .06, 0), size * Math.min(1, .4 + life), age * .22, fade, 7);
            }
            case FIRE -> {
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4 + life * 3;
                    double radius = life * .85;
                    Vec3 at = point.add(Math.cos(a) * radius, (i / 8.0 + life * .45) * size, Math.sin(a) * radius);
                    sprite(pose, buffers, "slash",
                            at, right, up, .43, .61, fade * .87f, WHITE);
                }
            }
            case ANGEL, AWAKEN, MATTER_AWAKEN -> {
                Vec3 center = point.add(0, 1.5, 0);
                double growth = .2 + Math.min(1, life * 2) * size;
                ring(pose, buffers, "slash", point.add(0, .07, 0), growth, age * .10, fade * .88f, 15);
                double flashSize = effect.visual() == MatterNetwork.Visual.ANGEL ? growth * .87 : growth * 1.7;
                sprite(pose, buffers, "spark", center, right, up, flashSize, flashSize, fade * .28f, LILAC);
                ring(pose, buffers, "beam", center.add(0, .65 + life * 1.3, 0), growth * .64,
                        -age * .13, fade * .63f, 22);
                for (int i = 0; i < 5; i++) {
                    double angle = i * Math.PI * 2 / 5 + age * .025;
                    Vec3 at = point.add(Math.cos(angle) * growth * .75, 0, Math.sin(angle) * growth * .75);
                    lightning(pose, buffers, at, at.add(0, growth * .55, 0), eye, effect.start() + i, fade * .63f, .28);
                }
                if (effect.visual() == MatterNetwork.Visual.MATTER_AWAKEN) {
                    var owner = MC.level.getEntity(effect.owner());
                    Vec3 feet = owner == null ? point : owner.getPosition(partial);
                    MatterBirds.luminous(pose, buffers, feet, eye, effect.owner(), age, effect.duration());
                }
            }
            case ANGEL_CHARGE -> chargeHalo(pose, buffers, effect, eye, right, up, age, partial, false);
            case IRON_ENTRY -> MatterBirds.entry(pose, buffers, effect, age, eye);
            case GROUND_CUT -> {
                Vec3 front = end.subtract(point).multiply(1, 0, 1).normalize();
                double growth = .55 + .45 * AttackHotbar.ease(age / 2.4);
                double halfHeight = size * .50 * growth;
                cuttingArc(pose, buffers, point.add(0, halfHeight, 0), front, UP, halfHeight, .73 + life,
                        fade * .86f);
            }
        }
    }

    private static void chargeHalo(PoseStack pose, MultiBufferSource buffers, MatterNetwork.Effect effect,
                                   Vec3 eye, Vec3 right, Vec3 up, double age, float partial, boolean mask) {
        var caster = MC.level.getEntity(effect.owner());
        if (caster == null || caster.isInvisible() || !MatterClient.visibleInDomain(effect.owner())) return;
        Vec3 body = caster.getPosition(partial).add(0, .92, 0);
        double distance = body.distanceTo(eye);
        float power = MatterCinematic.chargePower(age) * (float)AttackHotbar.ease((distance - 1.15) / .9);
        if (power < .004f) return;
        Vec3 center = body.add(eye.subtract(body).normalize().scale(.59));
        double radius = (mask ? 1.26 : 1.87) * (1 + .04 * Math.sin(age * .22));
        float intensity = power * (mask ? .66f : .24f);
        var out = EnxadaMesh.layer(buffers, MatterClient.texture("white"));
        for (int ring = 0; ring < 6; ring++) {
            double inner = ring / 6.0, outer = (ring + 1) / 6.0;
            float innerAlpha = chargeFalloff(inner) * intensity, outerAlpha = chargeFalloff(outer) * intensity;
            for (int i = 0; i < 28; i++) {
                double a = i * Math.TAU / 28, b = (i + 1) * Math.TAU / 28;
                Vec3 first = right.scale(radius * Math.cos(a)).add(up.scale(radius * 1.27 * Math.sin(a)));
                Vec3 next = right.scale(radius * Math.cos(b)).add(up.scale(radius * 1.27 * Math.sin(b)));
                EnxadaMesh.vertex(pose, out, center.add(first.scale(inner)), .5f, .5f, innerAlpha, WHITE);
                EnxadaMesh.vertex(pose, out, center.add(first.scale(outer)), .5f, .5f, outerAlpha, WHITE);
                EnxadaMesh.vertex(pose, out, center.add(next.scale(outer)), .5f, .5f, outerAlpha, WHITE);
                EnxadaMesh.vertex(pose, out, center.add(next.scale(inner)), .5f, .5f, innerAlpha, WHITE);
            }
        }
    }

    private static float chargeFalloff(double radius) {
        double edge = 1 - radius * radius;
        return (float)(edge * edge * Math.exp(-2.4 * radius * radius));
    }

    private static void cuttingArc(PoseStack pose, MultiBufferSource buffers, Vec3 center, Vec3 forward,
                                   Vec3 across, double halfSpan, double depth, float alpha) {
        cuttingArc(pose, buffers, center, forward, across, halfSpan, depth, alpha, 1);
    }

    private static void cuttingArc(PoseStack pose, MultiBufferSource buffers, Vec3 center, Vec3 forward,
                                   Vec3 across, double halfSpan, double depth, float alpha, double curve) {
        Vec3 normal = forward.cross(across).normalize();
        if (normal.lengthSqr() < .01 || alpha <= .005f) return;
        var surface = EnxadaMesh.layer(buffers, MatterClient.texture("pearl"));
        var wake = new SkillMesh.Knot[25];
        int[] bevel = {0xffffff, 0xe8f6ff, 0xa6b8d6, 0x687d9f, 0xbacdea, 0xf2f7ff};
        Vec3[] previous = null;
        float previousAlpha = 0;
        for (int i = 0; i < wake.length; i++) {
            float u = i / (float)(wake.length - 1);
            double x = 2 * u - 1;
            double shape = curve == 0 ? Math.sqrt(Math.max(0, 1 - x * x)) : Math.pow(Math.max(0, 1 - x * x), .72);
            Vec3 leading = center.add(across.scale(x * halfSpan))
                    .subtract(forward.scale(depth * curve * .64 * x * x))
                    .add(normal.scale(.18 * depth * curve * Math.sin(x * Math.PI)));
            double thickness = Math.min(.36, depth * .22) * shape;
            double chord = depth * shape;
            // Connected rails form the cutting edge, two bevels on each side, and the rear.
            Vec3[] section = {
                    leading,
                    leading.subtract(forward.scale(chord * .26)).add(normal.scale(thickness)),
                    leading.subtract(forward.scale(chord * .79)).add(normal.scale(thickness * .58)),
                    leading.subtract(forward.scale(chord)),
                    leading.subtract(forward.scale(chord * .79)).subtract(normal.scale(thickness * .58)),
                    leading.subtract(forward.scale(chord * .26)).subtract(normal.scale(thickness))
            };
            float sectionAlpha = alpha * (float)Math.min(1, shape * 1.6);
            if (previous != null) {
                float priorU = (i - 1) / (float)(wake.length - 1);
                for (int face = 0; face < section.length; face++) {
                    int next = (face + 1) % section.length;
                    Vec3 n = section[face].subtract(previous[face])
                            .cross(previous[next].subtract(previous[face])).normalize();
                    slashVertex(pose, surface, previous[face], n, priorU, 0, previousAlpha, bevel[face]);
                    slashVertex(pose, surface, section[face], n, u, 0, sectionAlpha, bevel[face]);
                    slashVertex(pose, surface, section[next], n, u, 1, sectionAlpha, bevel[face]);
                    slashVertex(pose, surface, previous[next], n, priorU, 1, previousAlpha, bevel[face]);
                }
            }
            Vec3 tail = section[3];
            Vec3 spread = forward.scale(chord * -.51).add(normal.scale(thickness * .79));
            wake[i] = new SkillMesh.Knot(tail.add(spread), spread, u, sectionAlpha * .49f);
            previous = section;
            previousAlpha = sectionAlpha;
        }
        SkillMesh.ribbon(pose, buffers, SkillMesh.SLASH_WAKE, wake, 0xb6c2f3);
    }

    private static void slashVertex(PoseStack pose, VertexConsumer out, Vec3 v, Vec3 normal,
                                    float u, float w, float alpha, int color) {
        out.addVertex(pose.last(), (float)v.x, (float)v.y, (float)v.z)
                .setColor(color >> 16 & 255, color >> 8 & 255, color & 255, Math.round(255 * alpha))
                .setUv(u, w).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose.last(), (float)normal.x, (float)normal.y, (float)normal.z);
    }

    static void lightningShake(net.neoforged.neoforge.client.event.ViewportEvent.ComputeCameraAngles event) {
        if (MC.player == null || MC.level == null || MatterClient.domainLocked()) return;
        double tick = MC.level.getGameTime() + event.getPartialTick();
        double amount = 0;
        for (var cue : EFFECTS) {
            if (cue.visual() != MatterNetwork.Visual.LIGHTNING) continue;
            double age = tick - cue.start();
            if (age < 0 || age > 5) continue;
            double distance = cue.point().distanceTo(MC.player.getEyePosition());
            amount = Math.max(amount, (1 - age / 5) * Math.clamp(1 - distance / 24, 0, 1));
        }
        float shake = (float)(amount * MC.options.damageTiltStrength().get());
        event.setPitch(event.getPitch() + (float)Math.sin(tick * 2.58) * shake * 1.7f);
        event.setRoll(event.getRoll() + (float)Math.sin(tick * 3.46) * shake * 1.1f);
    }

    static void lightning(PoseStack pose, MultiBufferSource buffers, Vec3 from, Vec3 to, Vec3 eye,
                          long seed, float alpha, double width) {
        Vec3 axis = to.subtract(from);
        if (axis.lengthSqr() < .01 || alpha <= .015f) return;
        Vec3 side = SkillMesh.facingSide(axis, eye.subtract(from));
        Vec3 cross = axis.normalize().cross(side);
        int count = Math.clamp((int)(axis.length() * 2), 3, 15);
        var out = EnxadaMesh.layer(buffers, MatterClient.texture("white"));
        Vec3 previous = from;
        double previousWidth = boltWidth(from, eye, width, 0);
        for (int i = 1; i <= count; i++) {
            float t = i / (float)count;
            double bend = Math.sin(t * Math.PI) * Math.min(1.15, axis.length() * .095);
            Vec3 p = from.lerp(to, t).add(side.scale(Math.sin(seed * 1.71 + i * 2.77) * bend))
                    .add(cross.scale(Math.cos(seed + i * 3.03) * bend));
            double nextWidth = boltWidth(p, eye, width, t);
            boltSegment(pose, out, previous, p, side, previousWidth * 2.7, nextWidth * 2.7, alpha * .18f, 0x91baff);
            boltSegment(pose, out, previous, p, side, previousWidth * 1.62, nextWidth * 1.62, alpha * .46f, 0xc3dcff);
            boltSegment(pose, out, previous, p, side, previousWidth, nextWidth, alpha, WHITE);
            previous = p;
            previousWidth = nextWidth;
        }
    }

    private static double boltWidth(Vec3 point, Vec3 eye, double width, double t) {
        double proximity = .23 + .77 * AttackHotbar.ease((point.distanceTo(eye) - .85) / 3.1);
        return width * proximity * (.085 + .13 * Math.sin(t * Math.PI));
    }

    private static void boltSegment(PoseStack pose, VertexConsumer out, Vec3 start, Vec3 end, Vec3 side,
                                    double firstWidth, double lastWidth, float alpha, int color) {
        Vec3 a = side.scale(firstWidth), b = side.scale(lastWidth);
        EnxadaMesh.quad(pose, out, start.subtract(a), start.add(a), end.add(b), end.subtract(b), alpha, color);
    }

    private static void lightningCluster(PoseStack pose, MultiBufferSource buffers, Vec3 from, Vec3 to,
                                         Vec3 eye, long seed, float alpha, double width, int amount) {
        Vec3 axis = to.subtract(from);
        if (axis.lengthSqr() < .01) return;
        Vec3 side = SkillMesh.facingSide(axis, eye.subtract(from));
        Vec3 cross = axis.normalize().cross(side);
        double spread = Math.min(4.5, axis.length() * .25);
        for (int i = 0; i < amount; i++) {
            double angle = seed * .82 + i * 2.399963;
            Vec3 end = i == 0 ? to : to.add(side.scale(Math.cos(angle) * spread)).add(cross.scale(Math.sin(angle) * spread));
            lightning(pose, buffers, from, end, eye, seed + i * 317L, alpha * (i == 0 ? 1 : .79f), width * (i == 0 ? 1 : .55));
        }
    }

    private static void mark(PoseStack pose, MultiBufferSource buffers, Vec3 point, double now, float strength) {
        ring(pose, buffers, "beam", point.add(0, .041, 0), .48, now * .11, strength, 16);
        ring(pose, buffers, "beam", point.add(0, .057, 0), .69, -now * .07, strength * .68f, 24);
        Vec3 end = point.add(0, .82 + .14 * Math.sin(now * .19), 0);
        EnxadaMesh.stem(pose, buffers, MatterClient.texture("beam"), point.add(0, .04, 0), end, .064, .008, strength, WHITE);
    }

    private static void spinField(PoseStack pose, MultiBufferSource buffers, Vec3 center, double age, double tail) {
        double front = AttackHotbar.ease(age / 6);
        float alpha = (float)(front * tail);
        if (alpha <= 0) return;
        double angle = fightingarts.MatterSpin.angle(age);
        double reach = fightingarts.MatterSpin.extend(age) * (.32 + .68 * tail);
        for (int band = 0; band < 4; band++) {
            double radius = .72 + (band + .5) * 1.06 * reach;
            spinRing(pose, buffers, center.add(0, band * .036, 0), radius, angle - band * .22,
                    1.52 * reach, (.27f + .09f * band) * alpha, 0xbfc7dd);
        }
        spinRing(pose, buffers, center.add(0, .19, 0), 4.78 * reach, angle, .70 * reach, .88f * alpha, WHITE);
    }

    private static void spinRing(PoseStack pose, MultiBufferSource buffers, Vec3 center,
                                 double radius, double rotation, double width, float alpha, int color) {
        for (int strip = 0; strip < 4; strip++) {
            var knots = new SkillMesh.Knot[17];
            for (int segment = 0; segment <= 16; segment++) {
                float u = segment / 16f;
                double angle = rotation + (strip + u) * Math.PI / 2;
                Vec3 radial = new Vec3(Math.cos(angle), 0, Math.sin(angle));
                double ripple = .075 * Math.sin(angle * 9 - rotation * 1.7);
                Vec3 point = center.add(radial.scale(radius + ripple)).add(0, .09 * Math.cos(3 * angle), 0);
                Vec3 halfWidth = radial.scale(width * .36).add(0, width * .25, 0);
                knots[segment] = new SkillMesh.Knot(point, halfWidth, u, alpha);
            }
            SkillMesh.ribbon(pose, buffers, MatterClient.texture("spin_band"), knots, color);
        }
    }

    private static void ring(PoseStack pose, MultiBufferSource buffers, String material, Vec3 center,
                             double radius, double angle, float alpha, int count) {
        double width = Math.max(.22, radius * Math.PI * 2 / count * 1.27);
        for (int i = 0; i < count; i++) {
            double a = i * Math.PI * 2 / count + angle;
            Vec3 radial = new Vec3(Math.cos(a), 0, Math.sin(a));
            sprite(pose, buffers, material, center.add(radial.scale(radius)), new Vec3(-radial.z, 0, radial.x), radial,
                    width, Math.min(.62, .21 + radius * .11), alpha * (.65f + .35f * (i % 3) / 2), WHITE);
        }
    }

    private static void sprite(PoseStack pose, MultiBufferSource buffers, String texture, Vec3 center,
                               Vec3 horizontal, Vec3 vertical, double width, double height, float alpha, int tint) {
        if (alpha <= .005f) return;
        SkillMesh.sprite(pose, buffers, MatterClient.texture(texture), center,
                horizontal.scale(width * .5), vertical.scale(height * .5), alpha, tint);
    }

    static void wings(PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer player,
                      PlayerModel<AbstractClientPlayer> model, MatterNetwork.Status status, double now, double spread) {
        boolean angel = status.has(MatterNetwork.ANGEL);
        var style = AnimationRenderer.STATES.get(player.getUUID());
        double sceneAge = (now - style.phaseStart()) / 20;
        double flight = style.phase().equals(fightingarts.StyleService.AWAKENING)
                ? AttackHotbar.ease((sceneAge - 4.60) / .72) * (1 - AttackHotbar.ease((sceneAge - 12.73) / 1.45))
                : MatterPunchy.usesFlight(player) ? 1 : 0;
        boolean detail = player.distanceToSqr(MC.gameRenderer.getMainCamera().getPosition()) < 20 * 20;
        MatterCloudPass.begin(player);
        try {
            pose.pushPose();
            model.body.translateAndRotate(pose);
            int pairs = angel ? 3 : 1;
            for (int i = 0; i < pairs; i++) {
                for (int sign : new int[]{-1, 1}) {
                    pose.pushPose();
                    pose.translate(sign * .13, .17 + i * .13, .16 + i * .055);
                    double flap = (1 - flight) * 6 * Math.sin(now * .115 + i * .92)
                            + flight * 37 * Math.sin(now * .48 + i * .92);
                    pose.mulPose(Axis.YP.rotationDegrees((float)(sign * (-11 + flap))));
                    pose.mulPose(Axis.ZP.rotationDegrees(sign * (-8 + i * 35)));
                    pose.scale((float)spread, (float)(.4 + .6 * spread), (float)spread);
                    double reach = (angel ? 1.94 : 1.69) - i * .22;
                    MatterAngelModel.wing(pose, buffers, sign, reach, angel, detail, now);
                    pose.popPose();
                }
            }
            pose.popPose();
            if (angel) {
                MatterAngelModel.guardian(pose, buffers, model, now, detail);
                return;
            }
        } finally {
            MatterCloudPass.end();
        }
    }

    static int chainArm(int blade, int action, boolean ownHands) {
        return ownHands || action == 1 || action == 2 || action == 3 || action == 4 || action == 7 ? blade : 1 - blade;
    }

    static void heldChain(PoseStack pose, MultiBufferSource buffers, Vec3 wrist, Vec3 pommel, Vec3 ahead, double sag) {
        var nodes = new Vec3[15];
        for (int i = 0; i < nodes.length; i++) {
            double t = i / (double)(nodes.length - 1);
            double slack = 4 * t * (1 - t);
            nodes[i] = wrist.lerp(pommel, t).add(0, -sag * slack, 0).add(ahead.scale(.34 * slack));
        }
        chain(pose, buffers, nodes, CHAIN_WIDTH);
    }

    private static void equipment(PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer player,
                                  fightingarts.StyleState style, float partial, double now, Vec3 eye) {
        Vec3 base = player.getPosition(partial);
        Vec3 ahead = Vec3.directionFromRotation(0, player.yBodyRotO + (player.yBodyRot - player.yBodyRotO) * partial);
        Vec3 side = new Vec3(-ahead.z, 0, ahead.x);
        boolean firstPerson = player == MC.player && MC.options.getCameraType().isFirstPerson();
        var anchors = MatterWeaponRig.anchors(player.getUUID(), now);
        var status = MatterClient.status(player.getUUID());
        int action = status == null ? 0 : status.action();
        double age = MatterAnimation.age(player, style, partial);
        boolean drawn = fightingarts.MatterAnimationTiming.drawn(style, age);
        boolean matter = MatterAnimation.matter(player);
        Vec3[] extensions = {MatterClient.blade(player.getUUID(), 0, partial), MatterClient.blade(player.getUUID(), 1, partial)};
        boolean[] cinematics = {
                fightingarts.MatterAnimationTiming.cinematicBlade(style.phase(), matter, false, age),
                fightingarts.MatterAnimationTiming.cinematicBlade(style.phase(), matter, true, age)
        };
        boolean ownHands = extensions[0] != null || extensions[1] != null || cinematics[0] || cinematics[1];
        for (int blade = 0; blade < 2; blade++) {
            Vec3 extension = extensions[blade];
            boolean detached = extension != null || cinematics[blade];
            int arm = chainArm(blade, action, ownHands);
            int sideSign = arm == 0 ? 1 : -1;
            Vec3 pommel = anchors == null ? null : anchors.pommels()[blade];
            if (extension != null) {
                boolean pinned = status != null && status.pinned(blade);
                pommel = flyingBlade(pose, buffers, player, extension, ahead, blade, now, eye, pinned, action == 3, partial);
            }
            if (firstPerson && extension == null || pommel == null) continue;
            Vec3 wrist;
            if (firstPerson) {
                var camera = MC.gameRenderer.getMainCamera();
                wrist = MatterWeaponRig.firstPersonWrist(arm, camera);
                if (wrist == null) wrist = eye.add(new Vec3(camera.getLeftVector()).scale(-sideSign * .51))
                        .add(new Vec3(camera.getLookVector()).scale(.63)).subtract(new Vec3(camera.getUpVector()).scale(.47));
            } else if (anchors != null) {
                Vec3[] wrap = anchors.cuffs()[arm];
                chain(pose, buffers, wrap, CUFF_LINK_WIDTH);
                wrist = wrap[wrap.length - 1];
            } else wrist = base.add(0, .96, 0).add(side.scale(sideSign * .39));
            if (!detached) {
                Vec3[] links = MatterChainPhysics.held(player.getUUID(), blade, wrist, pommel, base, ahead,
                        player.getBbHeight(), now, !drawn);
                chain(pose, buffers, links, CHAIN_WIDTH);
                continue;
            }
            double length = wrist.distanceTo(pommel);
            var hook = status == null ? null : status.hook(blade);
            double open = hook == null ? .9 : Math.max(0, hook.length() - length);
            double sag = Math.clamp(.12 * length + .20 * open, .09, .64);
            if (hook != null) sag = fightingarts.MatterGrapple.sag(length, hook.length());
            if (action == 3) sag = .08;
            Vec3[] segments = new Vec3[Math.clamp((int)(length * 5), 7, 128) + 1];
            for (int j = 0; j < segments.length; j++) {
                double t = j / (double)(segments.length - 1);
                double arc = 4 * t * (1 - t);
                double trailing = hook == null ? .048 * Math.sin(now * .31 - t * 11) * Math.min(1, open) : 0;
                segments[j] = fightingarts.MatterGrapple.point(wrist, pommel, sag, t)
                        .add(ahead.scale(arc * trailing));
                if (!firstPerson && j > 0 && j < segments.length - 1)
                    segments[j] = MatterChainPhysics.clearBody(segments[j], base, ahead, player.getBbHeight(), false);
            }
            if (firstPerson) {
                // The short link next to the wrist is drawn with the actual hand transform and projection.
                int join = Math.min(3, segments.length - 2);
                MatterWeaponRig.firstPersonChainJoin(arm, segments[join]);
                chain(pose, buffers, java.util.Arrays.copyOfRange(segments, join, segments.length), CHAIN_WIDTH);
            } else {
                chain(pose, buffers, segments, CHAIN_WIDTH);
            }
        }
    }

    static void chain(PoseStack pose, MultiBufferSource buffers, Vec3[] nodes, double width) {
        double texturePhase = 0;
        for (int i = 1; i < nodes.length; i++) {
            double distance = nodes[i - 1].distanceTo(nodes[i]);
            chainLink(pose, buffers, nodes[i - 1], nodes[i], texturePhase, texturePhase + distance / LINK_LENGTH, width);
            texturePhase += distance / LINK_LENGTH;
        }
    }

    private static void chainLink(PoseStack pose, MultiBufferSource buffers, Vec3 a, Vec3 b, double from, double to, double width) {
        Vec3 tangent = b.subtract(a).normalize();
        if (tangent.lengthSqr() < .0001) return;
        Vec3 across = tangent.cross(Math.abs(tangent.y) > .95 ? new Vec3(1, 0, 0) : UP).normalize().scale(width);
        Vec3 depth = tangent.cross(across);
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(CHAIN));
        for (Vec3 side : new Vec3[]{across, depth}) {
            chainVertex(pose, out, a.subtract(side), 0, (float)from);
            chainVertex(pose, out, a.add(side), 1, (float)from);
            chainVertex(pose, out, b.add(side), 1, (float)to);
            chainVertex(pose, out, b.subtract(side), 0, (float)to);
        }
    }

    private static void chainVertex(PoseStack pose, VertexConsumer out, Vec3 p, float u, float v) {
        out.addVertex(pose.last(), (float)p.x, (float)p.y, (float)p.z).setColor(226, 231, 243, 255).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0x00d000b0).setNormal(pose.last(), 0, 1, 0);
    }

    private static Vec3 flyingBlade(PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer player, Vec3 position,
                                    Vec3 fallback, int index, double now, Vec3 camera, boolean pinned, boolean spinning, float partial) {
        Vec3 travel = MatterClient.bladeHeading(player.getUUID(), index, fallback).normalize();
        Vec3 n = travel;
        double returning = 0;
        if (!pinned && !spinning) {
            Vec3 hand = player.getPosition(partial).add(0, player.getBbHeight() * .56, 0);
            Vec3 outward = position.subtract(hand).normalize();
            if (outward.lengthSqr() > .01) {
                double direction = travel.dot(outward);
                returning = AttackHotbar.ease((-direction + .07) / .72);
                double spinTail = MatterClient.spinTail(player.getUUID(), now);
                if (spinTail > .003) returning = Math.max(returning, 1 - spinTail);
                Vec3 tipDirection = direction < 0 ? travel.scale(-1) : travel;
                n = outward.lerp(tipDirection, direction * direction * .74).normalize();
            }
        }
        double pivot = .47 + (SwordModel.GRIP_COORDINATE - .47) * returning;
        double modelScale = .75;
        var normal = new Vector3f((float)n.x, (float)n.y, (float)n.z);
        pose.pushPose();
        pose.translate(position.x, position.y, position.z);
        pose.mulPose(Axis.of(normal).rotationDegrees(pinned ? 6 : (float)(now * (index == 0 ? 18 : -18) % 360)));
        pose.mulPose(new org.joml.Quaternionf().rotationTo(new Vector3f(1, 1, 0).normalize(), normal));
        pose.scale((float)modelScale, (float)modelScale, (float)modelScale);
        pose.translate(-pivot, -pivot, 0);
        var item = AnimationRenderer.STATES.get(player.getUUID()).swords().get(index);
        int light = net.minecraft.client.renderer.LevelRenderer.getLightColor(player.level(),
                net.minecraft.core.BlockPos.containing(position));
        MatterWeaponRig.draw(pose, buffers, light, player, item, ItemDisplayContext.NONE, false, partial);
        pose.popPose();
        if (!pinned) {
            Vec3 side = SkillMesh.facingSide(travel, camera.subtract(position));
            var ribbon = new SkillMesh.Knot[9];
            for (int i = 0; i <= 8; i++) {
                float f = i / 8f;
                ribbon[i] = new SkillMesh.Knot(position.subtract(travel.scale(2.15 * (1 - f))),
                        side.scale(.19 * Math.sin(Math.PI * f)), f, .76f * f * f);
            }
            SkillMesh.ribbon(pose, buffers, MatterClient.texture("spin_band"), ribbon, 0xd1dfff);
        }
        return pinned ? fightingarts.MatterGrapple.pinnedPommel(position, n)
                : position.subtract(n.scale((pivot - MatterWeaponRig.POMMEL) * Math.sqrt(2) * modelScale));
    }

    private static void sculptedHand(PoseStack pose, MultiBufferSource buffers, Vec3 base, Vec3 facing,
                                     double size, double curl, int side, float opacity) {
        pose.pushPose();
        pose.translate(base.x, base.y, base.z);
        pose.mulPose(Axis.YP.rotationDegrees((float)Math.toDegrees(Math.atan2(facing.x, facing.z))));
        pose.scale((float)size, (float)size, (float)size);
        MatterModels.hand(pose, buffers, curl, side, opacity);
        pose.popPose();
    }

    private static void domain(RenderLevelStageEvent event, PoseStack pose, MultiBufferSource buffers, double now,
                               float partial, Vec3 eye, Vec3 right, Vec3 up) {
        var view = MatterClient.domain();
        if (view == null || !MatterClient.blackSky() || MC.level == null) return;
        var target = MC.level.getEntity(view.target());
        if (target == null) return;
        Vec3 center = target.getPosition(partial);
        var floor = MatterLightMesh.layer(buffers, MatterClient.texture("white"));
        double x = eye.x, z = eye.z;
        MatterLightMesh.quad(pose, floor, new Vec3(x-72,1.012,z-72), new Vec3(x-72,1.012,z+72),
                new Vec3(x+72,1.012,z+72), new Vec3(x+72,1.012,z-72), 1, 0x000000);
        for (int mist = 0; mist < 20; mist++) {
            double angle = mist * 2.399963 + now * .006;
            double radius = 6 + (mist * 7 % 14);
            Vec3 place = center.add(Math.cos(angle) * radius, -.015 + .24 * Math.sin(angle + now * .017),
                    Math.sin(angle) * radius);
            Vec3 along = new Vec3(-Math.sin(angle), 0, Math.cos(angle));
            sprite(pose, buffers, "beam", place, along, UP, 4.8, .35, .19f, 0x302d3c);
        }
        for (int i = 0; i < 5; i++) {
            double a = i * Math.PI * 2 / 5 + .38;
            Vec3 at = center.add(Math.cos(a) * .91, .10 + .17 * (i % 3), Math.sin(a) * .91);
            if (view.role() != 2) sculptedHand(pose, buffers, at, center.subtract(at), .92,
                    .63 + .1 * Math.sin(now * .19 + i), i % 2 == 0 ? 1 : -1, .97f);
        }
        var sceneToClip = view.role() == 1 && !MC.options.hideGui
                ? new org.joml.Matrix4f(event.getProjectionMatrix()).mul(event.getModelViewMatrix()) : null;
        for (int i = 0; i < 24; i++) {
            double angle = i * 2.399963;
            double radius = 6 + (i * 7) % 17;
            Vec3 p = center.add(Math.cos(angle) * radius, 2.35 + (i * 17) % 13, Math.sin(angle) * radius);
            if (p.distanceToSqr(eye) <= 55 * 55) {
                double w = 1.7 + i % 5 * .5;
                float clear = sceneToClip == null ? 1
                        : eyeClearance(sceneToClip, p.subtract(eye), right.scale(w / 2), up.scale(w * .375));
                sprite(pose, buffers, "eye", p, right, up, w, w * .75,
                        clear * (float)(.6 + .35 * Math.sin(now * .065 + i)), WHITE);
            }
        }
        if (view.role() == 2 && view.stage() == 2) {
            var caster = MC.level.getEntity(view.caster());
            if (caster != null) {
                Vec3 forward = caster.position().subtract(center).multiply(1, 0, 1).normalize();
                Vec3 lateral = new Vec3(-forward.z, 0, forward.x);
                double age = Math.max(0, now - view.start());
                int count = Math.min(30, 2 + (int)(age / 20));
                for (int i = 0; i < count; i++) {
                    int cell = (i * 13 + 18) % 35;
                    int column = cell % 7 - 3, row = cell / 7;
                    double depth = 7.2 + (i * 3 % 5) * .31;
                    Vec3 point = center.add(forward.scale(depth)).add(lateral.scale(column * 1.45))
                            .add(0, .85 + row * 1.18, 0);
                    if (column == 0 && row < 2) continue;
                    double width = .54 + .13 * (i * 2 % 5);
                    float alpha = (float)AttackHotbar.ease((age - Math.max(0, i - 1) * 20) / 9);
                    sprite(pose, buffers, "eye", point, right, up, width, width * .66, alpha * .91f, WHITE);
                }
            }
        }
        MatterDomainPanel.render(pose, buffers, target, partial);
    }

    private static float eyeClearance(org.joml.Matrix4f projection, Vec3 center, Vec3 right, Vec3 up) {
        var middle = projected(projection, center);
        if (middle.w <= .01f) return 1;
        var side = projected(projection, center.add(right));
        var top = projected(projection, center.add(up));
        if (side.w <= .01f || top.w <= .01f) return 1;
        double x = middle.x / middle.w, y = middle.y / middle.w;
        int width = MC.getWindow().getGuiScaledWidth(), height = MC.getWindow().getGuiScaledHeight();
        return MatterHud.crownClearance(width, height, (x + 1) * width / 2, (1 - y) * height / 2,
                Math.abs(side.x / side.w - x) * width / 2, Math.abs(top.y / top.w - y) * height / 2);
    }

    private static org.joml.Vector4f projected(org.joml.Matrix4f projection, Vec3 point) {
        return projection.transform(new org.joml.Vector4f((float)point.x, (float)point.y, (float)point.z, 1));
    }
}
