package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fightingarts.EnxadaAwakening;
import fightingarts.EnxadaNetwork.Effect;
import fightingarts.StyleId;
import fightingarts.StyleService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class EnxadaCinematic {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final AwakeningAtmosphere.Profile ATMOSPHERE =
            new AwakeningAtmosphere.Profile(new Vec3(.051, .024, .012), 40, 12);
    private static final ResourceLocation EARTH = EnxadaClient.texture("earth");
    private static final ResourceLocation ROOT = EnxadaClient.texture("vine_ground");
    private static final ResourceLocation WOOD = EnxadaClient.texture("wood_vines");
    private static final ResourceLocation FACE = EnxadaClient.texture("skull_face");
    private static final ResourceLocation BONE = EnxadaClient.texture("skull_side");
    private static final ResourceLocation FOG = EnxadaClient.texture("fog");
    private static final double SKULL_FADE_END = EnxadaAwakening.BEAM_END + .31;
    private static final double BEAM_ZOOM_SECONDS = .50;
    private static final Map<Integer, Scene> SCENES = new HashMap<>();

    private EnxadaCinematic() {}

    static void clear() { SCENES.clear(); }

    static void start(Effect effect) {
        SCENES.put(effect.owner(), new Scene(effect));
    }

    static void tick(long now) {
        SCENES.values().removeIf(scene -> EnxadaAwakening.seconds(now - scene.effect.start()) >= EnxadaAwakening.EFFECT_END
                || !scene.tick());
    }

    static void observe(fightingarts.StyleState state) {
        if (MC.level == null || state.style() != StyleId.ENXADA) return;
        var actor = MC.level.getPlayerByUUID(state.playerId());
        if (actor == null || SCENES.containsKey(actor.getId()) || !state.phase().equals(StyleService.AWAKENING)) return;
        double elapsed = EnxadaAwakening.seconds(MC.level.getGameTime() - state.phaseStart());
        Vec3 direction = Vec3.directionFromRotation(0, actor.getYRot());
        Vec3 origin = actor.position().subtract(0, EnxadaAwakening.height(elapsed), 0);
        start(new Effect(fightingarts.EnxadaNetwork.Visual.AWAKENING, actor.getId(), actor.getId(), state.phaseStart(),
                (int)(EnxadaAwakening.EFFECT_END * 20), origin, direction, 0));
    }

    static AwakeningAtmosphere.Sample atmosphere(Vec3 viewer, float partial) {
        var result = ATMOSPHERE.sample(0, 0);
        for (Scene scene : SCENES.values()) {
            double age = EnxadaAwakening.seconds(MC.level.getGameTime() + (double)partial - scene.effect.start());
            double influence = ATMOSPHERE.influence(scene.effect.position().distanceTo(viewer))
                    * ease((EnxadaAwakening.EFFECT_END - age) / 1.1);
            result = result.strongest(ATMOSPHERE.sample(ease(age / 1.46) * influence,
                    ease((age - EnxadaAwakening.LIFT_START) / .12) * influence));
        }
        return result;
    }

    private static double ease(double t) { return EnxadaAwakening.ease(t); }

    static double[] camera(float heading, Vec3 feet, double age) {
        double beamProgress = (age - EnxadaAwakening.BEAM_START) / (EnxadaAwakening.BEAM_END - EnxadaAwakening.BEAM_START);
        double distance;
        if (age < 1.58) distance = 3.65 - .22 * ease(age / 1.58);
        else if (age < 2.54) distance = 5.15 - .65 * ease((age - 1.58) / .92);
        else if (age < 3.08) distance = 7.05 - .65 * ease((age - 2.54) / .50);
        else if (age < 3.42) distance = 8.90 - .52 * ease((age - 3.08) / .30);
        else if (age < EnxadaAwakening.BEAM_START) distance = 10.40 + 5.55 * (age - 3.42) / 1.83;
        else if (age < EnxadaAwakening.BEAM_END)
            distance = 15.95 - 10.85 * ease(1 + (age - EnxadaAwakening.BEAM_END) / BEAM_ZOOM_SECONDS);
        else distance = 5.10;
        double pulse = pulse(age);
        boolean beam = age >= EnxadaAwakening.BEAM_START && age < EnxadaAwakening.BEAM_END;
        double shake = pulse * .24 + (beam ? .42 + .31 * Math.sin(Math.PI * beamProgress) : 0);
        float angle = heading + 13 - (float)(age * 2);
        Vec3 forward = Vec3.directionFromRotation(0, angle);
        Vec3 across = new Vec3(-forward.z, 0, forward.x);
        Vec3 focus = feet.add(0, .99, 0);
        Vec3 cam = focus.add(forward.scale(distance + shake * Math.sin(age * 84)))
                .add(across.scale(shake * Math.cos(age * 93))).add(0, .50 + distance * .11 + shake * Math.sin(age * 101), 0);
        Vec3 look = focus.subtract(cam);
        double yaw = Math.toDegrees(Math.atan2(-look.x, look.z));
        double pitch = -Math.toDegrees(Math.atan2(look.y, look.horizontalDistance()));
        return new double[]{cam.x, cam.y, cam.z, yaw, pitch};
    }

    private static double pulse(double age) {
        double intensity = 0;
        for (double start : EnxadaAwakening.PULSES) {
            double delta = age - start;
            if (delta >= 0 && delta < .15) intensity = Math.max(intensity, 1 - delta / .15);
        }
        return intensity;
    }

    static void render(PoseStack pose, MultiBufferSource buffers, Vec3 eye, Vec3 right, Vec3 up, float partial) {
        double now = MC.level.getGameTime() + (double)partial;
        MobPresentation.awakened(fightingarts.StyleId.ENXADA, (mob, state) -> {
            if (!state.phase().equals(StyleService.AWAKENING) || mob.distanceToSqr(eye) > 5600) return;
            var scene = SCENES.get(mob.getId());
            if (scene != null && scene.effect.start() == state.phaseStart()) return;
            start(new Effect(fightingarts.EnxadaNetwork.Visual.AWAKENING, mob.getId(), mob.getId(), state.phaseStart(),
                    (int)(EnxadaAwakening.EFFECT_END * 20), mob.position(), Vec3.directionFromRotation(0, mob.getYRot()), 0));
        });
        for (Scene scene : SCENES.values()) {
            double age = EnxadaAwakening.seconds(now - scene.effect.start());
            if (now < scene.effect.start() || scene.effect.position().distanceToSqr(eye) > 5600) continue;
            Vec3 player = MC.level.getEntity(scene.effect.owner()) instanceof net.minecraft.world.entity.LivingEntity actor
                    ? actor.getPosition(partial) : scene.effect.position().add(0, EnxadaAwakening.height(age), 0);
            ground(pose, buffers, scene, age);
            Vec3 skull = player.subtract(scene.effect.direction().scale(2)).add(0, 3.0, 0);
            branches(pose, buffers, scene, skull, age);
            if (age >= 4.79 && age < SKULL_FADE_END) skull(pose, buffers, scene, skull, age);
            if (age >= EnxadaAwakening.BEAM_START && age < EnxadaAwakening.BEAM_END)
                beam(pose, buffers, skull, player, scene.effect.direction(), right, up, age);
            if (age >= EnxadaAwakening.BEAM_START && age < EnxadaAwakening.BEAM_START + .85)
                shockwave(pose, buffers, scene.effect.position(), age);
            double pulse = pulse(age);
            if (pulse > 0) veins(pose, buffers, scene, player, age, pulse);
        }
    }

    private static void shockwave(PoseStack pose, MultiBufferSource buffers, Vec3 center, double age) {
        double progress = Math.clamp((age - EnxadaAwakening.BEAM_START) / .8, 0, 1);
        double radius = progress * StyleService.AWAKEN_RADIUS;
        var out = EnxadaMesh.layer(buffers, EARTH);
        float fade = (float)(.91 * (1 - progress));
        for (int i = 0; i < 48; i++) {
            double a = i * Math.TAU / 48, b = (i + 1) * Math.TAU / 48;
            var first = new Vec3(Math.cos(a), 0, Math.sin(a));
            var second = new Vec3(Math.cos(b), 0, Math.sin(b));
            Vec3 x = center.add(first.scale(radius)), y = center.add(second.scale(radius));
            EnxadaMesh.quad(pose, out, x.add(first.scale(-.92)).add(0, .12, 0),
                    y.add(second.scale(-.92)).add(0, .12, 0),
                    y.add(0, .75 + (i % 3) * .20, 0), x.add(0, .75 + (i % 3) * .20, 0), fade, 0x150b0b);
        }
    }

    private static void ground(PoseStack pose, MultiBufferSource buffers, Scene scene, double age) {
        int popped = 0;
        for (double trigger : EnxadaAwakening.PULSES) if (age >= trigger) popped++;
        if (popped == 0) return;
        double radius = (popped - 1) * .74;
        float fade = (float)ease((EnxadaAwakening.EFFECT_END - age) / 1.00);
        var out = EnxadaMesh.layer(buffers, EARTH);
        for (Ground tile : scene.ground) {
            if (tile.distance > radius + .1) continue;
            Vec3 at = tile.position;
            double width = .502;
            float alpha = fade * (tile.distance < radius - 1 ? .88f : .49f);
            EnxadaMesh.quad(pose, out, at.add(-width, 0, width), at.add(width, 0, width),
                    at.add(width, 0, -width), at.add(-width, 0, -width), alpha, 0x926353);
        }
    }

    private static void branches(PoseStack pose, MultiBufferSource buffers, Scene scene, Vec3 skull, double age) {
        double sink = 1 - ease((age - EnxadaAwakening.DESCENT_START)
                / (EnxadaAwakening.EFFECT_END - EnxadaAwakening.DESCENT_START));
        for (Branch branch : scene.branches) {
            double rise = ease((age - branch.start) / (4.79 - branch.start)) * sink;
            if (rise < .01) continue;
            Vec3 direction = branch.direction;
            Vec3 bend = branch.base.add(direction.scale(.34 * rise)).add(0, 3.7 * rise, 0);
            Vec3 joint = branch.base.add(direction.scale(-.50 * rise)).add(0, 7.1 * rise, 0);
            Vec3 end = branch.base.add(direction.scale(1.32 * rise)).add(0, 10 * rise, 0);
            EnxadaMesh.stem(pose, buffers, WOOD, branch.base, bend, .43, .33, 1, 0xb0a291);
            EnxadaMesh.stem(pose, buffers, WOOD, bend, joint, .33, .25, 1, 0x9c9786);
            EnxadaMesh.stem(pose, buffers, WOOD, joint, end, .25, .04, 1, 0xa0ad77);
            EnxadaMesh.stem(pose, buffers, WOOD, bend.lerp(joint, .37),
                    joint.add(direction.scale(1.45 * rise)).add(0, 1.1 * rise, 0), .22, .025, 1, 0xa0ad77);
            if (age >= 4.79 && age < SKULL_FADE_END) {
                double grow = ease((age - 4.79) / .27);
                float loss = (float)ease((SKULL_FADE_END - age) / .31);
                Vec3 previous = end;
                for (int i = 1; i <= 12; i++) {
                    double t = i / 12.0 * grow;
                    Vec3 point = end.lerp(skull, t).add(0, -Math.sin(t * Math.PI) * 1.85, 0)
                            .add(direction.scale(Math.sin(t * 13 + age * 4) * .19));
                    double beat = .5 + .5 * Math.cos(t * 19 - age * 25);
                    EnxadaMesh.stem(pose, buffers, ROOT, previous, point, .10 + beat * .084, .11,
                            loss, beat > .72 ? 0x2f3323 : 0x13100f);
                    previous = point;
                }
            }
        }
    }

    private static void skull(PoseStack pose, MultiBufferSource buffers, Scene scene, Vec3 center, double age) {
        float appear = (float)(ease((age - 4.79) / .28) * ease((SKULL_FADE_END - age) / .31));
        if (appear <= .01f) return;
        double jaw = ease((age - 5.13) / .12);
        var heading = scene.effect.direction();
        pose.pushPose();
        pose.translate(center.x, center.y, center.z);
        pose.mulPose(Axis.YP.rotationDegrees((float)Math.toDegrees(Math.atan2(heading.x, heading.z))));
        pose.scale(appear, appear, appear);
        EnxadaMesh.box(pose, buffers, BONE, FACE, new Vec3(-3.15, -.32, -3.4),
                new Vec3(3.15, 4.67, 1.35), appear, 0xc7ada0);
        EnxadaMesh.box(pose, buffers, BONE, BONE, new Vec3(-2.54, 4.55, -2.96),
                new Vec3(2.54, 5.62, .72), appear, 0x8d7164);
        for (int side : new int[]{-1, 1}) {
            var cheek = new Vec3(side * 2.26, -.26, 1.12);
            EnxadaMesh.stem(pose, buffers, BONE, cheek, cheek.add(side * .60, 2.14, -.84), .34, .79, appear, 0xa28a7c);
            for (int i = 0; i < 3; i++) {
                double x = side * (.38 + i * .68);
                EnxadaMesh.box(pose, buffers, BONE, BONE, new Vec3(x - .25, -1.05 + i * .13, .82),
                        new Vec3(x + .25, -.16, 1.46), appear, 0xb9a894);
            }
        }
        pose.pushPose();
        pose.translate(0, -.7, -1.54);
        pose.mulPose(Axis.XP.rotationDegrees((float) (jaw * 29)));
        EnxadaMesh.box(pose, buffers, BONE, BONE, new Vec3(-2.41, -1.50, -.1),
                new Vec3(2.41, -.75, 2.99), appear, 0x9b8375);
        for (int i = -3; i <= 3; i++) {
            EnxadaMesh.box(pose, buffers, BONE, BONE, new Vec3(i * .59 - .17, -.81, 2.45),
                    new Vec3(i * .59 + .17, -.38, 2.91), appear, 0xc6b5a0);
        }
        pose.popPose();
        pose.popPose();
    }

    private static void beam(PoseStack pose, MultiBufferSource buffers, Vec3 skull, Vec3 player,
                             Vec3 direction, Vec3 right, Vec3 up, double age) {
        double elapsed = age - EnxadaAwakening.BEAM_START;
        Vec3 head = player.add(0, .90, 0);
        Vec3 mouth = skull.add(direction.scale(1.55)).add(0, -.22, 0);
        float opacity = (float)ease((EnxadaAwakening.BEAM_END - age) / .10);
        EnxadaMesh.stem(pose, buffers, BONE, mouth, head, .72, .48, opacity, 0x0f080c);
        for (int i = 0; i < 10; i++) {
            double step = i / 10.0;
            Vec3 at = mouth.lerp(head, step).add(right.scale(Math.cos(elapsed * 28 + i) * .38))
                    .add(up.scale(Math.sin(elapsed * 33 + i) * .38));
            SkillMesh.sprite(pose, buffers, FOG, at, right.scale(.93 - step * .25), up.scale(.88),
                    opacity * .88f, i % 4 == 0 ? 0x6a2830 : 0x1f151a);
        }
    }

    private static void veins(PoseStack pose, MultiBufferSource buffers, Scene scene, Vec3 center, double age, double pulse) {
        var random = RandomSource.create(scene.effect.owner() * 61L + (long)(age * 10));
        for (int i = 0; i < 7; i++) {
            double direction = i * 2.399 + random.nextFloat() * .7;
            Vec3 side = new Vec3(Math.cos(direction), 0, Math.sin(direction));
            Vec3 along = new Vec3(-side.z, 0, side.x);
            Vec3 p = center.add(side.scale(.38)).add(0, .28 + random.nextFloat() * .63, 0);
            for (int j = 1; j <= 4; j++) {
                Vec3 end = p.add(along.scale((random.nextFloat() - .5) * .19)).add(0, .19, 0);
                EnxadaMesh.stem(pose, buffers, EARTH, p, end, .027, .015, (float)pulse, 0x13090c);
                p = end;
            }
        }
    }

    private static Vec3 surface(Vec3 position) {
        if (MC.player == null || !MC.level.hasChunkAt(BlockPos.containing(position))) return null;
        var hit = MC.level.clip(new ClipContext(position.add(0, 2, 0), position.add(0, -5, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, MC.player));
        return hit.getType() == HitResult.Type.BLOCK && hit.getDirection() == Direction.UP ? hit.getLocation() : null;
    }

    private static final class Scene {
        final Effect effect;
        final List<Ground> ground = new ArrayList<>();
        final List<Branch> branches = new ArrayList<>();

        Scene(Effect effect) {
            this.effect = effect;
            var origin = effect.position();
            var first = BlockPos.containing(origin.add(effect.direction().scale(1.25)));
            var random = RandomSource.create(effect.owner() * 137L + effect.start());
            for (int dx = -12; dx <= 12; dx++) for (int dz = -12; dz <= 12; dz++) {
                double distance = Math.hypot(dx, dz);
                if (distance > 11.6) continue;
                Vec3 on = surface(new Vec3(first.getX() + .5 + dx, origin.y, first.getZ() + .5 + dz));
                if (on != null) ground.add(new Ground(on.add(0, .018, 0), distance + (distance == 0 ? 0 : random.nextFloat() * .71)));
            }
            double yaw = Math.atan2(effect.direction().z, effect.direction().x);
            for (int i = 0; i < 17; i++) {
                double angle = yaw + .98 + (2 * Math.PI - 1.96) * (i + .24 + random.nextFloat() * .46) / 17;
                var side = new Vec3(Math.cos(angle), 0, Math.sin(angle));
                double radius = (i % 3 == 0 ? 4.5 : 8.5) + random.nextFloat() * 5.5;
                Vec3 on = surface(origin.add(side.scale(radius)));
                if (on != null) branches.add(new Branch(on, side, 3.63 + Math.sqrt(i / 17.0) * .88));
            }
        }

        boolean tick() {
            if (MC.level.getEntity(effect.owner()) instanceof net.minecraft.world.entity.Mob mob) {
                var state = MobPresentation.awakening(mob);
                return state != null && state.style() == fightingarts.StyleId.ENXADA
                        && (!state.phase().equals(StyleService.AWAKENING) || state.phaseStart() == effect.start());
            }
            if (!(MC.level.getEntity(effect.owner()) instanceof net.minecraft.client.player.AbstractClientPlayer actor)) return true;
            var state = AnimationRenderer.STATES.get(actor.getUUID());
            return state == null || state.phase().equals(StyleService.AWAKENING) || state.mode() == fightingarts.StyleMode.AWAKENED;
        }
    }

    private record Ground(Vec3 position, double distance) {}
    private record Branch(Vec3 base, Vec3 direction, double start) {}
}
