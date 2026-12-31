package fightingarts.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import fightingarts.MoonSlashSurface;
import fightingarts.SantoryuSkills;
import fightingarts.StyleId;
import fightingarts.StyleMode;
import fightingarts.client.fx.Cell;
import fightingarts.client.fx.CombatFx;
import fightingarts.client.fx.Pen;
import fightingarts.client.fx.Ramp;
import fightingarts.client.fx.SantoryuFx;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Turns the effect packets of Santoryu into drawings. Only the cut left on the terrain keeps its own renderer. */
final class SkillEffects {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final double SPIN_START = SantoryuSkills.SPIN_START * 20, SPIN_END = 43;
    private static final int FISSURE_LIFE = 120;
    private static final ResourceLocation FILAMENT = ResourceLocation.fromNamespaceAndPath("fightingarts",
            "textures/effect/awakened_filament.png");
    private static final List<Fissure> FISSURES = new ArrayList<>();
    private static final Map<Integer, WaveFrame> WAVES = new HashMap<>();
    private static final Map<Integer, Stride> STRIDES = new HashMap<>();
    private static ClientLevel world;

    private SkillEffects() {}

    static void clear() {
        RiftDragon.clear();
        FISSURES.clear();
        WAVES.clear();
        STRIDES.clear();
        MoonMarkLayer.clear();
        SkillImpact.clear();
        SantoryuSkills.clearClientStuns();
        world = MC.level;
    }

    static void add(SantoryuSkills.Effect effect) {
        if (world != MC.level) clear();
        if (MC.level == null) return;
        Vec3 from = effect.from(), to = effect.to();
        long now = MC.level.getGameTime(), seed = 31 * now + from.hashCode();
        double light = FxStage.light(from);
        switch (effect.kind()) {
            case 1 -> {
                boolean awakened = awakened(effect.target());
                FxStage.play(from.lerp(to, .5), SantoryuFx.FANG, (p, t) -> SantoryuFx.fang(p, from, to, awakened, light, t, seed));
            }
            case 2 -> {
                if (MC.level.getEntity(effect.target()) instanceof net.minecraft.world.entity.LivingEntity living) {
                    SantoryuSkills.stun(living);
                    MoonMarkLayer.add(living, to);
                }
            }
            case 3 -> {
                boolean awakened = awakened(effect.target()), own = MC.player != null && effect.target() == MC.player.getId();
                if (own) SkillImpact.trigger();
                List<Vec3> fire = firePositions(from, to);
                FxStage.play(from.lerp(to, .5), SantoryuFx.FINISH, (p, t) -> {
                    if (own && firstPerson()) SantoryuFx.finishInside(p, t);
                    else SantoryuFx.finish(p, from, to, awakened, light, t, seed);
                });
                FxStage.play(from.lerp(to, .5), 12, SantoryuFx.FIRE, (p, t) -> SantoryuFx.fire(p, fire, t, seed));
            }
            case 6 -> {
                Vec3 feet = floor(from), heading = to.subtract(from);
                double reach = heading.length();
                boolean echo = awakened(effect.target()) && MC.level.getEntity(effect.target()) != null
                        && status(effect.target()) != null && now - status(effect.target()).start() > 14;
                FxStage.play(from, SantoryuFx.MOON, (p, t) -> SantoryuFx.moon(p, feet, heading, reach, echo, light, t, seed));
            }
            case 7 -> {
                if (MC.player != null && MC.level.getEntity(effect.target()) == MC.player) {
                    MC.player.setOnGround(false);
                    MC.player.setDeltaMovement(to);
                }
                FxStage.play(from, SantoryuFx.LEAP, (p, t) -> SantoryuFx.leap(p, from, light, t, seed));
            }
            case 8 -> {
                if (MC.level.getEntity(effect.target()) instanceof net.minecraft.client.player.AbstractClientPlayer player)
                    SkillHud.queueLanding(player.getUUID());
                FxStage.play(from, CombatFx.LANDING, (p, t) -> CombatFx.landing(p, from, .8, Ramp.DRAGON, light, t, seed));
            }
            case 9 -> {
                if (FISSURES.size() >= 24) FISSURES.removeFirst();
                FISSURES.add(new Fissure(now, MoonSurface.project(from, to)));
            }
            case SantoryuSkills.WAVE, SantoryuSkills.WAVE_IMPACT -> wave(effect, now, light, seed);
            case SantoryuSkills.WIND -> FxStage.play(from, 30, (p, t) -> {
                var actor = MC.level.getEntity(effect.target());
                if (actor != null) SantoryuFx.pull(p, actor.getPosition(partial()), Vec3.directionFromRotation(0, actor.getYRot()), t);
            });
            case SantoryuSkills.CLOUD -> FxStage.play(from, 33, (p, t) -> {
                var actor = MC.level.getEntity(effect.target());
                if (actor != null && actor.isAlive())
                    SantoryuFx.cloud(p, actor.getPosition(partial()).add(0, actor.getBbHeight() + 3, 0), t, 33);
            });
            case SantoryuSkills.BOLT -> FxStage.play(to, SantoryuFx.STRIKE, (p, t) -> SantoryuFx.strike(p, from, to, t, seed));
            case SantoryuSkills.RUSH -> {
                var last = STRIDES.get(effect.target());
                Vec3 back = last != null && now - last.tick <= 5 && last.at.distanceToSqr(from) < 9 ? last.at
                        : from.subtract(Pen.flat(to).scale(.6));
                STRIDES.put(effect.target(), new Stride(from, now));
                FxStage.play(from, SantoryuFx.STEP, (p, t) -> SantoryuFx.step(p, back, from, light, t, seed));
                if (MC.player != null && effect.target() == MC.player.getId()) CombatContactWorld.rush(fightingarts.StyleId.SANTORYU, .85, 8, seed);
            }
            case SantoryuSkills.DRAGON -> {
                RiftDragon.event(effect);
                FxStage.play(from, SantoryuFx.ROAR, (p, t) -> SantoryuFx.roar(p, from, to.subtract(from), t, seed));
            }
            case SantoryuSkills.DRAGON_STEP -> RiftDragon.event(effect);
            case SantoryuSkills.DRAGON_IMPACT -> {
                RiftDragon.event(effect);
                FxStage.play(from, SantoryuFx.BITE, (p, t) -> SantoryuFx.bite(p, from, to, light, t, seed));
            }
            case SantoryuSkills.DRAGON_HIT -> FxStage.play(from, 8, (p, t) -> SantoryuFx.spark(p, from, t, seed));
            default -> {}
        }
    }

    /** A flying wave sends one packet for each tick of its way. */
    private static void wave(SantoryuSkills.Effect effect, long now, double light, long seed) {
        Vec3 direction = effect.to().subtract(effect.from()).normalize();
        var previous = WAVES.get(effect.target());
        if (direction.lengthSqr() < .01 && previous != null) direction = previous.direction;
        if (direction.lengthSqr() < .01) return;
        WAVES.put(effect.target(), new WaveFrame(effect, now, direction, previous == null ? now : previous.born));
        if (effect.kind() != SantoryuSkills.WAVE_IMPACT) return;
        Vec3 at = effect.to(), way = direction;
        FxStage.play(at, SantoryuFx.BITE, (p, t) -> SantoryuFx.burst(p, at, way, light, t, seed));
    }

    static boolean firstPerson() {
        return MC.options.getCameraType().isFirstPerson() && MC.getCameraEntity() == MC.player;
    }

    static float partial() {
        return MC.getTimer().getGameTimeDeltaPartialTick(false);
    }

    private static SantoryuSkills.Status status(int entity) {
        var actor = MC.level.getEntity(entity);
        return actor == null ? null : SkillHud.STATUS.get(actor.getUUID());
    }

    private static boolean awakened(int entity) {
        var actor = MC.level.getEntity(entity);
        if (actor instanceof net.minecraft.world.entity.Mob mob) {
            var frame = MobPresentation.current(mob);
            return frame != null && frame.empowered();
        }
        var style = actor == null ? null : AnimationRenderer.STATES.get(actor.getUUID());
        return style != null && style.mode() == StyleMode.AWAKENED;
    }

    /** The floor below a point, or the feet of a man who has his eyes there. */
    static Vec3 floor(Vec3 at) {
        var hit = MC.level.clip(new ClipContext(at, at.add(0, -3.2, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, MC.player));
        return hit.getType() == HitResult.Type.MISS ? at.add(0, -1.62, 0) : hit.getLocation();
    }

    /** What follows the state of the swordsmen: the spin, the waves in flight, the dragon and the aim of the leap. */
    static void paint(Pen p, float partial) {
        if (world != MC.level) clear();
        WAVES.values().removeIf(frame -> p.now - frame.tick >= SantoryuFx.WAVE_TAIL);
        for (var entry : WAVES.entrySet()) {
            var frame = entry.getValue();
            double age = p.now - frame.tick;
            SantoryuFx.wave(p, frame.effect.from().lerp(frame.effect.to(), Math.clamp(age, 0, 1)), frame.direction,
                    Math.clamp((age - 1) / (SantoryuFx.WAVE_TAIL - 1), 0, 1), p.now - frame.born, entry.getKey());
        }
        for (var player : MC.level.players()) {
            var state = SkillHud.STATUS.get(player.getUUID());
            var style = AnimationRenderer.STATES.get(player.getUUID());
            if (state == null || style == null || style.style() != StyleId.SANTORYU || state.skill() != 3) continue;
            double age = p.now - state.start();
            if (age < SPIN_START || age >= SPIN_END) continue;
            boolean inside = player == MC.player && firstPerson();
            Vec3 feet = player.getPosition(partial);
            SantoryuFx.whirl(p, feet, style.mode() == StyleMode.AWAKENED, inside, FxStage.light(feet), age - SPIN_START, SPIN_END - SPIN_START);
        }
        RiftDragon.paint(p);
        if (SkillHud.aiming() && MC.player != null) aim(p, partial);
    }

    private static void aim(Pen p, float partial) {
        Vec3 start = MC.player.getPosition(partial);
        var style = AnimationRenderer.STATES.get(MC.player.getUUID());
        if (style == null) return;
        var plan = fightingarts.LeapTrajectory.aim(MC.player, start, start.add(0, MC.player.getEyeHeight(), 0),
                MC.player.getViewVector(partial), style.mode());
        if (plan == null) return;
        var path = plan.path();
        double run = p.now * .22 % 1;
        for (int i = 1; i < path.size(); i++) {
            Vec3 a = path.get(i - 1).add(0, .12, 0), b = path.get(i).add(0, .12, 0);
            double near = Math.clamp((a.distanceTo(p.eye) - 1.4) / 1.6, 0, 1);
            if (near <= 0) continue;
            p.ink(Ramp.DRAGON, .85 * near).seed(i);
            p.streak(a.lerp(b, .15), a.lerp(b, .75), Math.min(.075, .02 + a.distanceTo(p.eye) * .003));
            if ((i + (int) (p.now * .22)) % 6 == 0) {
                p.ink(Ramp.WHITE, near);
                p.board(Cell.TWINKLE, 3, a.lerp(b, run), .12, 0);
            }
        }
        SantoryuFx.landingMark(p, plan.landing());
    }

    private static final org.joml.Matrix4f highwoodView = new org.joml.Matrix4f();
    private static final org.joml.Matrix4f highwoodProjection = new org.joml.Matrix4f();

    static void render(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            highwoodView.set(RenderSystem.getModelViewMatrix());
            highwoodProjection.set(RenderSystem.getProjectionMatrix());
        }
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL && MC.level != null) highwood(event);
        ShaderFrame.draw(event, SkillEffects::drawWorld);
    }

    private static void drawWorld(RenderLevelStageEvent event) {
        if (MC.level == null) return;
        if (world != MC.level) clear();
        double now = MC.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Camera camera = event.getCamera();
        Vec3 eye = camera.getPosition();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-eye.x, -eye.y, -eye.z);
        var buffers = MC.renderBuffers().bufferSource();
        RiftDragon.render(pose, buffers, now);
        FISSURES.removeIf(fissure -> now - fissure.start >= FISSURE_LIFE);
        for (var fissure : FISSURES) {
            double age = now - fissure.start;
            MoonSurface.render(pose, buffers, fissure.patches, (float) Math.min(1, (FISSURE_LIFE - age) / 10), (float) Math.min(1, age / 5));
        }
        pose.popPose();
        RiftDragon.flush(buffers);
        buffers.endBatch(SkillMesh.layer(SkillMesh.FISSURE));
    }

    private static void highwood(RenderLevelStageEvent event) {
        var stack = new PoseStack();
        var view = RenderSystem.getModelViewStack();
        view.pushMatrix().set(highwoodView);
        RenderSystem.applyModelViewMatrix();
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(highwoodProjection, com.mojang.blaze3d.vertex.VertexSorting.DISTANCE_TO_ORIGIN);
        try {
            var camera = event.getCamera();
            var eye = camera.getPosition();
            float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
            stack.translate(-eye.x, -eye.y, -eye.z);
            HighwoodVisuals.render(stack, MC.renderBuffers().bufferSource(), camera, MC.level.getGameTime() + partial, partial,
                    event.getProjectionMatrix(), event.getModelViewMatrix());
        } finally {
            RenderSystem.restoreProjectionMatrix();
            view.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }
    }

    /** Filaments that close on the sword while the awakened charge is held. */
    static void chargeBlade(PoseStack pose, MultiBufferSource buffers, double age) {
        for (int i = 0; i < 6; i++) {
            double t = (age * 3 + i / 6.0) % 1, angle = i * 2.4 + age * 2;
            double along = .06 + i * .08;
            Vec3 anchor = new Vec3(along, along, .025);
            Vec3 radial = new Vec3(Math.cos(angle), Math.sin(angle), Math.sin(angle * 2) * .45);
            Vec3 center = anchor.add(radial.scale((1 - t) * .95));
            Vec3 half = radial.scale(.24 * (1 - .4 * t));
            Vec3 across = new Vec3(-radial.y, radial.x, .08).scale(.12);
            SkillMesh.sprite(pose, buffers, FILAMENT, center, half.add(across), half.subtract(across),
                    (float) Math.sin(Math.PI * t), 0xffffff);
        }
    }

    private static List<Vec3> firePositions(Vec3 from, Vec3 to) {
        List<Vec3> positions = new ArrayList<>();
        int count = Mth.clamp((int) Math.ceil(from.distanceTo(to) * 2), 1, 60);
        for (int i = 0; i <= count; i++) {
            Vec3 point = from.lerp(to, i / (double) count);
            var ground = MC.level.clip(new ClipContext(point.add(0, 1, 0), point.add(0, -3, 0),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, MC.player));
            if (ground.getType() != HitResult.Type.MISS) positions.add(ground.getLocation());
        }
        return positions;
    }

    private record Fissure(long start, List<MoonSlashSurface.Patch> patches) {}

    private record WaveFrame(SantoryuSkills.Effect effect, long tick, Vec3 direction, long born) {}

    private record Stride(Vec3 at, long tick) {}
}
