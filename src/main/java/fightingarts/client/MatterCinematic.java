package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import fightingarts.MatterAnimationTiming;
import fightingarts.MatterNetwork;
import fightingarts.StyleId;
import fightingarts.StyleMode;
import fightingarts.StyleService;
import fightingarts.StyleState;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

final class MatterCinematic {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Map<Integer, Scene> SCENES = new HashMap<>();
    private static final AwakeningAtmosphere.Profile LIGHT =
            new AwakeningAtmosphere.Profile(new Vec3(1, 1, 1), 30, 12);
    private static final int WHITE = 0xffffff;
    private static final double ROOT_RADIUS = 15;
    private static final double ROOT_SPEED = 8.6;

    private MatterCinematic() {}

    static void clear() { SCENES.clear(); }

    static void receive(MatterNetwork.Effect effect) {
        boolean matter = effect.visual() == MatterNetwork.Visual.MATTER_CEREMONY;
        SCENES.put(effect.owner(), new Scene(effect.owner(), effect.start(), effect.point(), effect.end(), matter));
    }

    static void observe(StyleState state) {
        if (MC.level == null || state.style() != StyleId.MATERIA || !state.phase().equals(StyleService.AWAKENING)
                || !(MC.level.getPlayerByUUID(state.playerId()) instanceof AbstractClientPlayer actor)) return;
        var status = MatterClient.status(actor.getUUID());
        if (status == null) return;
        boolean matter = status.has(MatterNetwork.MATTER);
        double age = MatterAnimation.age(actor, state, 0);
        var scene = SCENES.get(actor.getId());
        if (scene != null && scene.start == state.phaseStart()) return;
        Vec3 anchor = actor.position().subtract(0, matter ? MatterAnimationTiming.lift(age) : 0, 0);
        SCENES.put(actor.getId(), new Scene(actor.getId(), state.phaseStart(), anchor,
                Vec3.directionFromRotation(0, actor.getYRot()), matter));
    }

    static AwakeningAtmosphere.Sample atmosphere(Vec3 view, float partial) {
        if (MC.level == null) return AwakeningAtmosphere.Sample.brighten(0);
        double now = MC.level.getGameTime() + (double)partial;
        double strength = 0;
        for (Scene scene : SCENES.values()) {
            double age = (now - scene.start) / 20;
            strength = Math.max(strength, .48 * LIGHT.influence(scene.anchor.distanceTo(view))
                    * ramp(age, .65, 1.8) * (1 - ramp(age, scene.end() - 1, scene.end())));
        }
        return AwakeningAtmosphere.Sample.brighten(strength);
    }

    static double[] camera(float heading, Vec3 feet, boolean matter, double age) {
        double distance, focusHeight, shake;
        if (matter) {
            distance = 3.85 + 5.7 * ramp(age, .20, 1.20) - 6.4 * ramp(age, 3.25, 3.92)
                    + 2.7 * ramp(age, 4, 4.24) + 4.25 * ramp(age, 4.79, 5.7)
                    - 6.3 * ramp(age, 10, 13.8);
            focusHeight = 1.05 + 1.6 * ramp(age, .32, .98) * (1 - ramp(age, 3.1, 3.92))
                    + .9 * ramp(age, 4.79, 5.3) * (1 - ramp(age, 6.1, 7.35));
            shake = .085 * ramp(age, .88, 1.1) * (1 - ramp(age, 3.15, 3.75))
                    + 1.14 * ramp(age, 7.375, 7.47) * (1 - ramp(age, 9.78, 10.85));
        } else {
            distance = 3.8 + 6 * ramp(age, .16, .97) - 1.4 * ramp(age, 2.05, 3.07)
                    - 5.2 * ramp(age, 4.08, 5.42);
            focusHeight = 1.06 + 1.45 * ramp(age, .30, 1.32) * (1 - ramp(age, 2.75, 3.40));
            shake = .83 * ramp(age, 3.24, 3.34) * (1 - ramp(age, 3.8, 5.1));
        }
        float orbit = (float)(19 - age * 2.2 + 13 * ramp(age, .25, 1.0)
                * (1 - ramp(age, matter ? 3.25 : 3.35, matter ? 3.92 : 4.35)));
        if (matter) orbit += (float)(22 * ramp(age, 4.79, 6.5) * (1 - ramp(age, 7.8, 10)));
        Vec3 forward = Vec3.directionFromRotation(0, heading + orbit);
        Vec3 side = new Vec3(-forward.z, 0, forward.x);
        Vec3 target = feet.add(0, focusHeight, 0);
        Vec3 camera = target.add(forward.scale(distance + shake * Math.sin(age * 91)))
                .add(side.scale(shake * Math.cos(age * 113)))
                .add(0, .35 + distance * .105 + shake * Math.sin(age * 103), 0);
        Vec3 direction = target.subtract(camera);
        return new double[]{camera.x, camera.y, camera.z, Math.toDegrees(Math.atan2(-direction.x, direction.z)),
                -Math.toDegrees(Math.atan2(direction.y, direction.horizontalDistance()))};
    }

    static void shakePickup(net.neoforged.neoforge.client.event.ViewportEvent.ComputeCameraAngles event) {
        StyleState style = StyleClient.local();
        if (style == null || style.style() != StyleId.MATERIA || !style.phase().equals(StyleService.AWAKENING)
                || !StyleClient.isCinematic()) return;
        double age = MatterAnimation.age(MC.player, style, (float)event.getPartialTick());
        double envelope = MatterAnimation.matter(MC.player)
                ? ramp(age, MatterAnimationTiming.MATTER_CATCH, 7.48) * (1 - ramp(age, 9.58, 10.6))
                : ramp(age, MatterAnimationTiming.CUT_CATCH - .035, 3.40) * (1 - ramp(age, 3.42, 4.05));
        float strength = (float)(envelope * MC.options.damageTiltStrength().get());
        event.setRoll(event.getRoll() + (float)Math.sin(age * 84) * 5.8f * strength);
        event.setPitch(event.getPitch() + (float)Math.sin(age * 91) * 3.0f * strength);
        event.setYaw(event.getYaw() + (float)Math.cos(age * 78) * 2.2f * strength);
    }

    static void title(GuiGraphics g, StyleState style, float partial) {
        double age = MatterAnimation.age(MC.player, style, partial);
        boolean awakening = style.phase().equals(StyleService.AWAKENING);
        boolean matter = MatterAnimation.matter(MC.player);
        if (!awakening) {
            double catchAt = MatterAnimationTiming.cinematicCatch(style.phase(), matter);
            float alpha = (float)ramp(age, catchAt, catchAt + .34);
            title(g, "iron", "eye", alpha, 0);
            return;
        }
        float alpha = (float)(matter ? ramp(age, 10, 13) : ramp(age, 4.08, 4.5));
        double morph = matter ? ramp(age, 13, 15.5) : ramp(age, 4.5, 4.75);
        int shake = matter ? (int)Math.round(3 * Math.sin(morph * Math.PI) * Math.sin(age * 125)) : 0;
        title(g, "iron", "eye", (float)(alpha * (1 - morph)), shake);
        title(g, matter ? "matter" : "cut", matter ? "halo" : "hotbar_eye", (float)(alpha * morph), -shake);
    }

    private static void title(GuiGraphics g, String key, String icon, float alpha, int shake) {
        if (alpha <= .004) return;
        int width = g.guiWidth() / 2 + shake;
        int y = StyleClient.titleTop(g), size = StyleClient.titleSize(g);
        g.setColor(1, 1, 1, alpha);
        MatterClient.sprite(g, icon, width - size / 2, y, size, size, false);
        g.setColor(1, 1, 1, 1);
        g.drawCenteredString(MC.font, Component.translatable("fightingarts.matter." + key), width, y + size + 4,
                ((int)(255 * alpha) << 24) | WHITE);
    }

    static double handLight(AbstractClientPlayer player, StyleState style, double age) {
        if (style.phase().equals(StyleService.AWAKENING))
            return MatterAnimation.matter(player) ? ramp(age, 1.25, 2.50) : ramp(age, .75, 1.5);
        if (!style.phase().equals("ACTIVE")) return 0;
        return style.mode() == fightingarts.StyleMode.AWAKENED ? 1 : 0;
    }

    static double eyeLight(AbstractClientPlayer player, float partial) {
        StyleState style = AnimationRenderer.STATES.get(player.getUUID());
        if (style == null || style.style() != StyleId.MATERIA || style.mode() != fightingarts.StyleMode.AWAKENED) return 0;
        if (style.phase().equals("ACTIVE")) return 1;
        if (!style.phase().equals(StyleService.AWAKENING)) return 0;
        double age = MatterAnimation.age(player, style, partial);
        if (MatterAnimation.matter(player)) return ramp(age, 3.65, 4);
        if (age >= MatterAnimationTiming.CUT_CATCH) return 1;
        return ramp(age, 1.65, 2.26) * Math.pow(Math.max(0, Math.sin(age * 16)), 2);
    }

    static void hand(PoseStack pose, MultiBufferSource buffers, boolean left, boolean slim, double intensity) {
        var out = MatterLightMesh.layer(buffers, MatterClient.texture("white"));
        double center = (left ? 1 : -1) * (slim ? .035 : .0625), half = slim ? .098 : .13;
        double start = .61 - .22 * intensity;
        MatterLightMesh.box(pose, out, new Vec3(center - half, start, -.132),
                new Vec3(center + half, .633, .132), (float)Math.min(1, intensity * 2), WHITE);
    }

    static void actor(PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer player,
                      PlayerModel<AbstractClientPlayer> model, StyleState style, MatterNetwork.Status status, float partial) {
        if (status == null) return;
        double age = MatterAnimation.age(player, style, partial);
        double now = player.level().getGameTime() + (double)partial;
        boolean active = style.phase().equals("ACTIVE");
        boolean awakening = style.phase().equals(StyleService.AWAKENING);
        boolean matter = MatterAnimation.matter(player);
        if (status.has(MatterNetwork.ANGEL_PREPARING)) {
            float power = chargePower(now - status.angelStart());
            int color = Math.round(power * 236) << 24 | WHITE;
            var glow = RenderType.entityTranslucentEmissive(MatterClient.texture("white"));
            model.renderToBuffer(pose, buffers.getBuffer(glow), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, color);
        }
        if (matter && (active || awakening && age >= 3.92))
            MatterVisuals.wings(pose, buffers, player, model, status, now, active ? 1 : Math.max(.012, ramp(age, 3.92, 4)));
        if (!active && !awakening) return;
        double eyes = eyeLight(player, partial);
        double rebuildAge = rebuildAge(player, status, now);
        boolean rebuild = active && matter && rebuildAge >= 0 && rebuildAge < 45;
        if (!awakening && !rebuild) return;
        double progress = rebuild ? ramp(rebuildAge, 0, 17) * (1 - ramp(rebuildAge, 30, 45))
                : matter ? ramp(age, 1.4, 3.95) : ramp(age, .85, 3.1);
        if (progress <= 0) return;
        drawVeins(pose, buffers, model, progress, matter && !rebuild, rebuild, rebuild ? 0 : eyes);
    }

    private static double rebuildAge(AbstractClientPlayer player, MatterNetwork.Status status, double now) {
        double cueAge = MatterRebuildEffects.age(player.getId(), now);
        if (Double.isFinite(cueAge)) return cueAge;
        return status != null && status.action() == 5 && status.has(MatterNetwork.MATTER)
                ? now - status.start() : Double.NEGATIVE_INFINITY;
    }

    static float chargePower(double age) {
        return (float)(ramp(age, 0, 28) * (1 - ramp(age, 112, 120)));
    }

    private static void drawVeins(PoseStack pose, MultiBufferSource buffers, PlayerModel<?> model,
                                 double progress, boolean back, boolean rebuild, double eye) {
        var material = EnxadaMesh.layer(buffers, MatterClient.texture("white"));
        for (int sign : new int[]{-1, 1}) {
            ModelPart arm = sign < 0 ? model.rightArm : model.leftArm;
            ModelPart leg = sign < 0 ? model.rightLeg : model.leftLeg;
            for (int branch = 0; branch < 2; branch++) {
                double x = sign * (.063 + .074 * branch);
                Vec3 from = point(pose, arm, new Vec3(x, .48, -.160));
                Vec3 shoulder = point(pose, arm, new Vec3(x, -.04, -.160));
                Vec3 chest = point(pose, model.body, new Vec3(sign * .10, .25 + .14 * branch, back ? .163 : -.163));
                Vec3 waist = point(pose, model.body, new Vec3(sign * .145, .64, -.163));
                Vec3 boot = point(pose, leg, new Vec3(sign * .064, .708, -.160));
                Vec3 temple = point(pose, model.head, new Vec3(sign * .22, -.19 - .08 * branch, -.255));
                veins(material, from, shoulder, ramp(progress, 0, .48), .023, branch);
                veins(material, shoulder, chest, ramp(progress, .23, .65), .018, branch);
                veins(material, chest, back ? temple : waist, ramp(progress, .48, .89), .014, branch);
                if (!back) veins(material, waist, boot, ramp(progress, .63, 1), .012, branch);
                if (rebuild) {
                    Vec3 outer = point(pose, arm, new Vec3(x, .48, .162));
                    Vec3 upper = point(pose, arm, new Vec3(x, .02, .162));
                    Vec3 spine = point(pose, model.body, new Vec3(sign * .12, .31 + .11 * branch, .162));
                    Vec3 hip = point(pose, model.body, new Vec3(sign * .16, .67, .162));
                    Vec3 heel = point(pose, leg, new Vec3(sign * .065, .708, .161));
                    veins(material, outer, upper, ramp(progress, 0, .48), .019, branch);
                    veins(material, upper, spine, ramp(progress, .23, .65), .017, branch);
                    veins(material, spine, hip, ramp(progress, .48, .89), .014, branch);
                    veins(material, hip, heel, ramp(progress, .63, 1), .012, branch);
                }
                if (eye > .01) veins(material, temple,
                        point(pose, model.head, new Vec3(sign * (.12 + .02 * branch), -.154, -.255)),
                        eye, .012, branch);
            }
        }
    }

    private static Vec3 point(PoseStack pose, ModelPart bone, Vec3 local) {
        pose.pushPose();
        bone.translateAndRotate(pose);
        Vector3f result = pose.last().pose().transformPosition(local.toVector3f());
        pose.popPose();
        return new Vec3(result);
    }

    private static void veins(com.mojang.blaze3d.vertex.VertexConsumer out, Vec3 from, Vec3 to,
                              double progress, double width, int seed) {
        if (progress < .01 || from.distanceToSqr(to) < .0001) return;
        var fixed = new PoseStack();
        Vec3 axis = to.subtract(from);
        Vec3 perpendicular = axis.cross(new Vec3(0, 0, 1));
        if (perpendicular.lengthSqr() < .0001) perpendicular = axis.cross(new Vec3(0, 1, 0));
        perpendicular = perpendicular.normalize();
        Vec3 previous = from;
        int segments = 7;
        for (int i = 1; i <= segments && (i - 1.0) / segments < progress; i++) {
            double t = Math.min(progress, i / (double)segments);
            Vec3 next = from.lerp(to, t).add(perpendicular.scale(Math.sin(t * 23 + seed * 2) * .027 * Math.sin(t * Math.PI)));
            Vec3 edge = perpendicular.scale(width * (1 - .64 * t));
            EnxadaMesh.quad(fixed, out, previous.subtract(edge), previous.add(edge), next.add(edge), next.subtract(edge), 1, WHITE);
            previous = next;
        }
    }

    static void render(PoseStack pose, MultiBufferSource buffers, Vec3 eye, Vec3 right, Vec3 up, float partial) {
        double now = MC.level.getGameTime() + (double)partial;
        MobPresentation.awakened(StyleId.MATERIA, (mob, state) -> {
            if (!state.phase().equals(StyleService.AWAKENING) || mob.distanceToSqr(eye) > 64 * 64) return;
            var scene = SCENES.get(mob.getId());
            if (scene == null || scene.start != state.phaseStart())
                SCENES.put(mob.getId(), new Scene(mob.getId(), state.phaseStart(), mob.position(),
                        Vec3.directionFromRotation(0, mob.getYRot()), true));
        });
        SCENES.values().removeIf(scene -> (now - scene.start) / 20 > scene.end()
                || !(MC.level.getEntity(scene.owner) instanceof LivingEntity actor)
                || cancelled(scene, actor, now));
        for (Scene scene : SCENES.values()) {
            double age = (now - scene.start) / 20;
            if (age < 0 || scene.anchor.distanceToSqr(eye) > 64 * 64
                    || !(MC.level.getEntity(scene.owner) instanceof LivingEntity actor)) continue;
            if (scene.matter) renderMatter(pose, buffers, eye, right, up, actor, scene, age, partial);
            else renderCuts(pose, buffers, eye, scene, age);
            double wave = age - MatterAnimationTiming.awakeningWaveTick(scene.matter) / 20.0;
            if (wave >= 0 && wave < .85)
                AwakeningEffects.shockwave(pose, buffers, scene.anchor, wave,
                        MatterClient.texture("spin_band"), WHITE, 0xc7dafa);
        }
    }

    private static boolean cancelled(Scene scene, LivingEntity actor, double now) {
        if (actor instanceof net.minecraft.world.entity.Mob) {
            var state = MobPresentation.awakening(actor);
            return state == null || state.style() != StyleId.MATERIA
                    || state.phase().equals(StyleService.AWAKENING) && state.phaseStart() != scene.start;
        }
        StyleState style = AnimationRenderer.STATES.get(actor.getUUID());
        if (style == null || style.style() != StyleId.MATERIA) return true;
        double cameraEnd = scene.cameraEnd();
        return (now - scene.start) / 20 < cameraEnd - .12 && !style.phase().equals(StyleService.AWAKENING);
    }

    private static void renderCuts(PoseStack pose, MultiBufferSource buffers, Vec3 eye, Scene scene, double age) {
        if (age < .75) return;
        double distance = (age - .75) * ROOT_SPEED;
        float alpha = (float)(1 - ramp(age, 8.15, scene.end()));
        for (int i = 0; i < scene.paths().size(); i++) {
            Path path = scene.paths().get(i);
            var out = MatterLightMesh.layer(buffers, MatterClient.texture("white"));
            double progress = 0;
            for (int j = 1; j < path.nodes.size(); j++) {
                Vec3 from = path.nodes.get(j - 1), to = path.nodes.get(j);
                double length = from.distanceTo(to);
                if (progress >= distance) break;
                Vec3 head = from.lerp(to, Math.min(1, (distance - progress) / Math.max(.001, length)));
                ribbon(pose, out, from, head, .035 + .027 * (1 - j / (double)path.nodes.size()), alpha);
                progress += length;
            }
            Vec3 end = path.nodes.getLast();
            if (distance >= progress && MC.level.getEntity(scene.owner) instanceof LivingEntity actor) {
                double spread = Math.min(.47, .16 + (distance - progress) * .2);
                for (int j = 0; j < 12; j++) {
                    double a = Math.TAU * j / 12, b = Math.TAU * (j + 1) / 12;
                    Vec3 from = surface(end.add(Math.cos(a)*spread, 0, Math.sin(a)*spread), actor, .45, .52);
                    Vec3 to = surface(end.add(Math.cos(b)*spread, 0, Math.sin(b)*spread), actor, .45, .52);
                    if (from != null && to != null && Math.abs(from.y - to.y) < .51)
                        ribbon(pose, out, from, to, .044, alpha);
                }
            }
            double flash = age - (MatterAnimationTiming.CUT_CATCH + Math.floor(i / 2.0) * .4);
            if (flash >= 0 && flash < .34) strike(pose, buffers, eye, end, scene.start + i, flash, .34, 9);
        }
    }

    private static void renderMatter(PoseStack pose, MultiBufferSource buffers, Vec3 eye, Vec3 right, Vec3 up,
                                     LivingEntity actor, Scene scene, double age, float partial) {
        double bladeLightning = MatterAnimationTiming.MATTER_BLADE_LIGHTNING;
        Vec3 feet = actor.getPosition(partial);
        if (age >= bladeLightning && age < 10) {
            for (int blade = 0; blade < 2; blade++) {
                double offset = blade * .071;
                double period = age < 7.375 ? .14 : .10;
                double flash = (age - bladeLightning + offset) % period;
                Vec3 point = actor instanceof AbstractClientPlayer player ? MatterWeaponRig.cinematicPoint(player, blade, partial) : null;
                if (point == null) {
                    if (age < 7.375 && actor instanceof AbstractClientPlayer) continue;
                    point = feet.add(Vec3.directionFromRotation(0, actor.getYRot() + (blade == 0 ? 85 : -85)).scale(.56)).add(0, 1.05, 0);
                }
                long beat = (long)Math.floor((age - bladeLightning + offset) / period);
                strike(pose, buffers, eye, point, scene.start + beat * 941 + blade * 67L, flash, period + .045,
                        age < MatterAnimationTiming.MATTER_CATCH ? 5 : 8);
            }
        }
        if (age >= 7.375) {
            int pulse = 0;
            for (double beat = 7.375; beat < 15.50 && beat <= age; beat += .20 + .49 * ramp(beat, 11.15, 15.5), pulse++) {
                double flash = age - beat;
                if (flash < .28) {
                    int sites = 1 + (int)Math.ceil(5 * (1 - ramp(beat, 10.95, 15.5)));
                    for (int site = 0; site < sites; site++) {
                        double angle = scene.start * .037 + pulse * 2.399963 + site * 1.21;
                        double radius = 3 + Math.floorMod(pulse * 79 + site * 43, 120) / 10.0;
                        Vec3 ground = surface(scene.anchor.add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius), actor, 4, 38);
                        if (ground != null)
                            strike(pose, buffers, eye, ground, scene.start + pulse * 71 + site, flash, .28, 3);
                    }
                }
            }
        }
        if (age >= 3.92 && age < 5.3) {
            for (int i = 0; i < 30; i++) {
                double elapsed = age - 3.92 - (i % 15) * .029;
                if (elapsed < 0 || elapsed > .86) continue;
                Vec3 side = new Vec3(-scene.forward.z, 0, scene.forward.x);
                double sign = i < 15 ? -1 : 1;
                Vec3 center = feet.add(side.scale(sign * (.22 + (i % 15) * .15 + elapsed * .5)))
                        .subtract(scene.forward.scale(.26 + elapsed * .38))
                        .add(0, 1.42 + Math.sin(i) * .31 - elapsed * (.30 + elapsed), 0);
                double tilt = i * 1.83 + elapsed * 12;
                Vec3 along = up.scale(Math.cos(tilt)).add(right.scale(Math.sin(tilt)));
                Vec3 across = right.scale(Math.cos(tilt)).subtract(up.scale(Math.sin(tilt)));
                var out = MatterLightMesh.layer(buffers, MatterClient.texture("white"));
                float opacity = (float)(1 - ramp(elapsed, .38, .86));
                MatterLightMesh.quad(pose, out, center.subtract(along.scale(.13)), center.add(across.scale(.034)),
                        center.add(along.scale(.13)), center.subtract(across.scale(.034)), opacity, WHITE);
            }
        }
    }

    private static void ribbon(PoseStack pose, com.mojang.blaze3d.vertex.VertexConsumer out, Vec3 from, Vec3 to,
                               double width, float alpha) {
        Vec3 vector = to.subtract(from);
        Vec3 side = new Vec3(-vector.z, 0, vector.x).normalize().scale(width);
        if (side.lengthSqr() > 1e-6)
            MatterLightMesh.quad(pose, out, from.subtract(side), from.add(side), to.add(side), to.subtract(side), alpha, WHITE);
    }

    private static void strike(PoseStack pose, MultiBufferSource buffers, Vec3 eye, Vec3 at, long seed,
                               double flash, double duration, int count) {
        for (int bolt = 0; bolt < count; bolt++) {
            double offset = bolt * duration * .033;
            if (flash < offset) continue;
            double angle = seed * .73 + bolt * 2.399963;
            double spread = 1.85 + bolt * .46;
            Vec3 top = at.add(Math.cos(angle) * spread, 13 + (bolt % 4) * 2.0, Math.sin(angle) * spread);
            float alpha = (float)Math.clamp((1 - (flash - offset) / duration) * 1.28, 0, 1);
            MatterVisuals.lightning(pose, buffers, at, top, eye, seed + bolt * 223L, alpha,
                    (bolt == 0 ? .66 : .45) + (bolt % 3) * .063);
        }
    }

    private static double ramp(double age, double from, double to) {
        return MatterAnimationTiming.ease((age - from) / (to - from));
    }

    private static Vec3 surface(Vec3 point, LivingEntity actor, double rise, double drop) {
        var hit = MC.level.clip(new ClipContext(point.add(0, rise, 0), point.subtract(0, drop, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, actor));
        return hit.getType() == HitResult.Type.BLOCK ? hit.getLocation().add(0, .039, 0) : null;
    }

    private record Path(List<Vec3> nodes) {}

    private static final class Scene {
        final int owner;
        final long start;
        final Vec3 anchor, forward;
        final boolean matter;
        private List<Path> paths;

        Scene(int owner, long start, Vec3 anchor, Vec3 forward, boolean matter) {
            this.owner = owner;
            this.start = start;
            this.anchor = anchor;
            this.forward = forward;
            this.matter = matter;
        }

        double cameraEnd() { return MatterAnimationTiming.phaseSeconds(StyleService.AWAKENING, StyleMode.AWAKENED, matter); }

        double end() { return matter ? cameraEnd() : Math.max(cameraEnd(), 8.65); }

        List<Path> paths() {
            if (paths != null) return paths;
            if (!(MC.level.getEntity(owner) instanceof LivingEntity actor)) return List.of();
            var seeded = new Random(start ^ actor.getUUID().getLeastSignificantBits());
            var result = new ArrayList<Path>(26);
            double front = Math.atan2(forward.z, forward.x);
            double sector = Math.TAU - 1.26;
            for (int i = 0; i < 26; i++) {
                double heading = sector * (i + seeded.nextDouble() * .75) / 26;
                double radius = 3.7 + (ROOT_RADIUS - 3.7) * Math.sqrt(seeded.nextDouble());
                double curl = (seeded.nextDouble() - .5) * 1.9;
                Path chosen = null;
                double best = Double.NEGATIVE_INFINITY;
                for (int attempt = 0; attempt < 7; attempt++) {
                    double turn = (attempt + 1) / 2 * (attempt % 2 == 0 ? -.31 : .31);
                    double angle = front + .63 + Math.clamp(heading + turn, 0, sector);
                    Path trial = path(actor, angle, radius * (1 - attempt * .06), curl, i);
                    if (trial == null) continue;
                    Vec3 endpoint = trial.nodes.getLast();
                    double distinct = result.stream().mapToDouble(path -> path.nodes.getLast().distanceTo(endpoint)).min().orElse(3);
                    double score = Math.min(2, distinct) * 2.4 + endpoint.distanceTo(anchor) * .45 - attempt * .1;
                    if (score > best) {
                        best = score;
                        chosen = trial;
                    }
                    if (distinct > .92 && endpoint.distanceTo(anchor) >= radius - .8) break;
                }
                if (chosen != null) result.add(chosen);
            }
            Collections.shuffle(result, seeded);
            paths = List.copyOf(result);
            return paths;
        }

        private Path path(LivingEntity actor, double angle, double radius, double curl, int seed) {
            Vec3 direction = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            Vec3 side = new Vec3(-direction.z, 0, direction.x);
            Vec3 point = surface(anchor, actor, .75, 1.25);
            if (point == null) return null;
            var nodes = new ArrayList<Vec3>();
            nodes.add(point);
            int steps = Math.max(7, (int)(radius * 2.3));
            double travelled = 0;
            for (int j = 1; j <= steps; j++) {
                double t = j / (double)steps;
                double bend = Math.sin(Math.PI * t) * (Math.sin(t * 11 + seed) * .43 + curl);
                Vec3 horizontal = anchor.add(direction.scale(radius * t)).add(side.scale(bend));
                Vec3 next = surface(new Vec3(horizontal.x, point.y, horizontal.z), actor, 1.05, 1.12);
                if (next == null) break;
                travelled += point.distanceTo(next);
                if (travelled > ROOT_SPEED * 2) break;
                nodes.add(next);
                point = next;
            }
            return nodes.size() > 1 ? new Path(List.copyOf(nodes)) : null;
        }
    }
}
