package fightingarts.client;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import fightingarts.EnxadaNetwork;
import fightingarts.EnxadaNetwork.Effect;
import fightingarts.EnxadaNetwork.Visual;
import fightingarts.EnxadaSkills;
import fightingarts.SantoryuSkills;
import fightingarts.client.fx.Cell;
import fightingarts.client.fx.EnxadaFx;
import fightingarts.client.fx.Pen;
import fightingarts.client.fx.Ramp;
import java.util.*;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;

public final class EnxadaEffects {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final ResourceLocation FOG = EnxadaClient.texture("fog");
    private static final ResourceLocation DIRT = ResourceLocation.withDefaultNamespace("textures/block/dirt.png");
    private static final ModelResourceLocation CROW = ModelResourceLocation.standalone(
            ResourceLocation.fromNamespaceAndPath("fightingarts", "enxada/scarecrow"));
    private static final BlockState[] FLOWERS = {
            Blocks.POPPY.defaultBlockState(), Blocks.CORNFLOWER.defaultBlockState(),
            Blocks.DANDELION.defaultBlockState(), Blocks.OXEYE_DAISY.defaultBlockState()
    };
    private static final BlockState WITHER = Blocks.WITHER_ROSE.defaultBlockState();
    private static final RenderType BLOCK_TEXTURE = RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS, false);
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final List<Effect> EFFECTS = new ArrayList<>();
    private static final Map<EffectKey, Effect> TARGETED = new HashMap<>();
    private static final List<Bloom> BLOOMS = new ArrayList<>();
    private static final List<Droplet> BLOOD = new ArrayList<>();
    private static final Map<EffectKey, CrowMotion> CROW_MOTION = new HashMap<>();
    private static ClientLevel level;

    private EnxadaEffects() {}

    static void install(IEventBus bus) {
        bus.addListener((ModelEvent.RegisterAdditional event) -> event.register(CROW));
        EnxadaNetwork.clientEffect = EnxadaEffects::receive;
        NeoForge.EVENT_BUS.addListener(EnxadaEffects::tick);
        NeoForge.EVENT_BUS.addListener(EnxadaEffects::world);
        NeoForge.EVENT_BUS.addListener(EnxadaEffects::buriedHud);
        NeoForge.EVENT_BUS.addListener(EnxadaEffects::fogColor);
        NeoForge.EVENT_BUS.addListener(EnxadaEffects::fogDistance);
    }

    private static void updateWorld() {
        if (MC.level == level) return;
        level = MC.level;
        EFFECTS.clear();
        TARGETED.clear();
        BLOOMS.clear();
        BLOOD.clear();
        CROW_MOTION.clear();
        EnxadaAnimation.clear();
        EnxadaCinematic.clear();
        EnxadaFootfalls.clear();
    }

    private static void receive(Effect effect) {
        updateWorld();
        if (level == null) return;
        switch (effect.visual()) {
            case ANIMATION -> EnxadaAnimation.cue(effect);
            case SLIDE_FLIGHT -> EnxadaClient.slideFlight(effect);
            case AWAKENING -> EnxadaCinematic.start(effect);
            case FOG_END -> {
                TARGETED.remove(new EffectKey(Visual.FOG, effect.owner(), effect.subject()));
                TARGETED.put(new EffectKey(Visual.FOG_END, effect.owner(), effect.subject()), effect);
            }
            case FOG, BURIED, GRABBED, CROW, THORNS, SLIDING -> {
                EffectKey key = new EffectKey(effect.visual(), effect.owner(), effect.subject());
                if (effect.duration() == 0) TARGETED.remove(key);
                else {
                    if (effect.visual() == Visual.CROW) {
                        var old = CROW_MOTION.get(key);
                        long now = level.getGameTime();
                        Vec3 from = old == null || effect.duration() == 14 || effect.data() < 0
                                ? effect.position() : old.position(now);
                        CROW_MOTION.put(key, new CrowMotion(from, effect.position(), now));
                    }
                    TARGETED.put(key, effect);
                }
            }
            case BLOOM -> {
                BLOOMS.add(new Bloom(effect, flowers(effect.position())));
                Vec3 at = effect.position();
                double light = FxStage.light(at);
                FxStage.play(at, 44, (p, t) -> EnxadaFx.petals(p, at, 2.6, 46, light, t, 44, effect.start()));
            }
            case BLOOD -> {
                spawnBlood(effect);
                Vec3 at = effect.position(), away = effect.direction();
                double weight = effect.data() / 3.0;
                long seed = effect.start() * 13 + effect.subject();
                FxStage.play(at, 15, (p, t) -> EnxadaFx.wound(p, at, away, weight, t, seed));
                if (effect.data() == 3 && level.getEntity(effect.subject()) instanceof LivingEntity target) {
                    int remaining = (int) (effect.duration() - Math.max(0, level.getGameTime() - effect.start()));
                    if (remaining > 0) SantoryuSkills.stun(target, remaining);
                }
            }
            case FURROW -> {
                EFFECTS.add(effect);
                start(effect);
            }
            default -> start(effect);
        }
    }

    /** Effects that run on their own once they started. */
    private static void start(Effect effect) {
        Vec3 at = effect.position();
        Vec3 heading = effect.direction().lengthSqr() > .0001 ? effect.direction() : new Vec3(0, 0, 1);
        Vec3 across = EnxadaSkills.slashAcross(heading);
        double light = FxStage.light(at), life = effect.duration();
        long seed = effect.start() * 31 + effect.owner() * 7L + (long) (at.x * 13 + at.z * 29);
        switch (effect.visual()) {
            case SLASH -> {
                boolean awakened = awakened(effect.owner());
                FxStage.play(at, 18, (p, t) -> EnxadaFx.slash(p, at, heading, across, awakened, light, t, seed));
            }
            case WAVE -> {
                double half = effect.data() / 100.0;
                FxStage.play(at, 5, (p, t) -> EnxadaFx.wave(p, at.add(heading.scale(t * .7)), heading, across, half, light, t, seed));
                Vec3 floor = floor(at, .5, 3);
                if (floor != null) FxStage.play(at, 21, (p, t) -> EnxadaFx.briars(p, floor, across, half, light, t, seed));
            }
            case CHOP -> {
                Vec3 floor = floor(at, .6, 3), ground = floor == null ? at : floor;
                boolean finish = effect.data() >= 3;
                FxStage.play(at, 34, (p, t) -> EnxadaFx.chop(p, ground, heading, finish, light, t, seed));
            }
            case FURROW -> {
                Vec3 to = at.add(effect.direction());
                boolean awakened = (effect.data() & 1) != 0;
                FxStage.play(at, 100, (p, t) -> EnxadaFx.furrow(p, at, to, awakened, light, t, seed));
            }
            case ROOT -> {
                if (effect.subject() < 0) {
                    Vec3 to = at.add(effect.direction());
                    FxStage.play(at, life, (p, t) -> EnxadaFx.crawl(p, at, to, light, t, Math.clamp((life - t) / 10, 0, 1), seed));
                    return;
                }
                Vec3 ground = floor(at, .6, 3);
                if (ground != null) FxStage.play(ground, 40, (p, t) -> EnxadaFx.uproot(p, ground, light, t, 40, seed));
                FxStage.play(at, life, (p, t) -> {
                    if (level.getEntity(effect.subject()) instanceof LivingEntity victim && victim.isAlive())
                        EnxadaFx.coil(p, victim.getPosition(SkillEffects.partial()), victim.getBbWidth(), victim.getBbHeight(),
                                false, light, t, Math.clamp((life - t) / 10, 0, 1), seed);
                });
            }
            case HOLE -> FxStage.play(at, life, (p, t) -> EnxadaFx.grave(p, at, light, t, Math.clamp((life - t) / 14, 0, 1), seed));
            case SMOKE -> FxStage.play(at, 22, (p, t) -> EnxadaFx.shade(p, at.add(0, -.3, 0), effect.data() != 0, light, t, 22, seed));
            default -> {}
        }
    }

    private static boolean awakened(int entity) {
        var actor = level.getEntity(entity);
        var style = actor == null ? null : AnimationRenderer.STATES.get(actor.getUUID());
        return style != null && style.mode() == fightingarts.StyleMode.AWAKENED;
    }

    /** What follows a target or a scarecrow, the blood that flies, and the smoke that rolls over the fog. */
    static void paint(Pen p, float partial) {
        if (level == null || level != MC.level) return;
        for (Droplet drop : BLOOD) {
            Vec3 point = drop.previous.lerp(drop.position, partial);
            p.ink(Ramp.BLOOD, 1, Math.clamp((drop.age - 22) / 12.0, 0, 1)).place(.8).seed(drop.seed);
            if (drop.resting) p.floor(Cell.SPLAT, drop.seed % 3, point, drop.size * 3.4, drop.seed);
            else p.board(Pen.Sink.SMOKE, Cell.DROP, drop.seed & 3, point, drop.size * 1.7, 0);
        }
        for (Effect effect : TARGETED.values()) {
            double age = age(effect, p.now);
            if (age >= effect.duration() || effect.position().distanceToSqr(p.eye) > 52 * 52) continue;
            double fade = Math.clamp((effect.duration() - age) / 12, 0, 1);
            switch (effect.visual()) {
                case THORNS -> {
                    if (level.getEntity(effect.subject()) instanceof LivingEntity target && target.isAlive()) {
                        Vec3 feet = target.getPosition(partial);
                        EnxadaFx.coil(p, feet, target.getBbWidth(), target.getBbHeight(), true, FxStage.light(feet), age, fade, target.getId());
                    }
                }
                case GRABBED -> {
                    if (level.getEntity(effect.subject()) instanceof LivingEntity target && level.getEntity(effect.owner()) instanceof Entity owner)
                        EnxadaFx.grip(p, target.getPosition(partial).add(0, target.getBbHeight() * .6, 0),
                                target.position().subtract(owner.position()), age, target.getId());
                }
                case CROW -> {
                    var motion = CROW_MOTION.get(new EffectKey(Visual.CROW, effect.owner(), effect.subject()));
                    if (effect.data() >= 0 && effect.owner() == MC.player.getId())
                        EnxadaFx.soul(p, motion == null ? effect.position() : motion.position(p.now), 1 + effect.data(), p.now, effect.subject());
                }
                default -> {}
            }
        }
        for (var plume : EnxadaSmoke.PLUMES) {
            p.ink(plume.dark() ? Ramp.ROT : Ramp.MOSS, plume.opacity(), .10).place(.42).seed(plume.kind() * 13);
            EnxadaFx.plume(p, plume.at(), plume.size(), p.now, plume.kind(), 1);
        }
        EnxadaSmoke.PLUMES.clear();
    }

    /** The charge tears the ground and the slide brakes on it. */
    private static void run(long now) {
        for (var player : level.players()) {
            var action = EnxadaAnimation.action(player);
            if (action != EnxadaNetwork.Animation.CHARGE && action != EnxadaNetwork.Animation.SLIDE || !player.onGround()) continue;
            Vec3 from = new Vec3(player.xo, player.yo, player.zo), to = player.position();
            double moved = to.subtract(from).horizontalDistance(), light = FxStage.light(to);
            if (moved < .10 || moved > 2 || player.distanceToSqr(MC.gameRenderer.getMainCamera().getPosition()) > 48 * 48) continue;
            long seed = now * 7 + player.getId();
            boolean awakened = awakened(player.getId());
            if (player == MC.player && now % 2 == 0) CombatContactWorld.rush(fightingarts.StyleId.ENXADA, action == EnxadaNetwork.Animation.CHARGE ? .62 : .42, 7, seed);
            if (action == EnxadaNetwork.Animation.CHARGE) FxStage.play(to, 18, (p, t) -> EnxadaFx.rush(p, from, to, awakened, light, t, seed));
            else FxStage.play(to, fightingarts.client.fx.CombatFx.SKID, (p, t) ->
                    fightingarts.client.fx.CombatFx.skid(p, from, to, Math.min(1, moved * 1.6), Ramp.RUST, light, t, seed));
        }
    }

    private static void tick(ClientTickEvent.Post event) {
        updateWorld();
        if (level == null) return;
        long now = level.getGameTime();
        EnxadaAnimation.tick(now);
        EnxadaCinematic.tick(now);
        EnxadaFootfalls.tick(level, now);
        run(now);
        EFFECTS.removeIf(effect -> age(effect, now) >= effect.duration());
        TARGETED.values().removeIf(effect -> age(effect, now) >= effect.duration());
        CROW_MOTION.keySet().retainAll(TARGETED.keySet());
        BLOOD.removeIf(EnxadaEffects::tickDroplet);
        BLOOMS.removeIf(bloom -> {
            long age = (long) age(bloom.effect, now);
            for (Flower flower : bloom.flowers) {
                long progress = age - flower.delay;
                if (progress == 1) {
                    BlockPos floor = BlockPos.containing(flower.base.add(0, -.1, 0));
                    scatter(flower.base, new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(floor)), 8, .4);
                } else if (progress == 6 || progress == 16) {
                    scatter(flower.base.add(0, .55, 0),
                            new BlockParticleOption(ParticleTypes.BLOCK, progress == 6 ? flower.state : WITHER), 9, .8);
                }
            }
            return age >= bloom.effect.duration();
        });
    }

    private static double age(Effect effect, double now) {
        return Math.max(0, now - effect.start() + (effect.visual() == Visual.FOG || effect.visual() == Visual.THORNS
                ? effect.data() : 0));
    }

    private static Effect onLocal(Visual visual) {
        if (MC.player == null || MC.level != level) return null;
        int id = MC.player.getId();
        for (Effect effect : TARGETED.values()) if (effect.visual() == visual && effect.subject() == id) return effect;
        return null;
    }

    static boolean restrained() { return onLocal(Visual.BURIED) != null || onLocal(Visual.GRABBED) != null; }

    public static boolean sliding(Entity entity) {
        int id = entity.getId();
        return entity.level() == level && entity.onGround() && TARGETED.containsKey(new EffectKey(Visual.SLIDING, id, id));
    }

    public static int outlineColor(Entity entity) {
        if (entity.level() != level || MC.player == null) return -1;
        if (EnxadaClient.aimTarget() == entity.getId()) return 0xd12b31;
        for (Effect effect : TARGETED.values()) {
            if (effect.visual() == Visual.BURIED && effect.subject() == entity.getId()) return 0x4a291b;
            if (effect.visual() == Visual.FOG && effect.owner() == MC.player.getId() && effect.subject() == entity.getId()
                    && fogVolume(effect, anchor(effect, 1), age(effect, level.getGameTime()))
                            .contains(MC.gameRenderer.getMainCamera().getPosition()))
                return 0x7c242b;
        }
        return -1;
    }

    public static boolean occludedByFog(Entity entity, float partial) {
        if (level == null || entity.level() != level) return false;
        Vec3 eye = MC.gameRenderer.getMainCamera().getPosition();
        Vec3 center = entity.getPosition(partial).add(0, entity.getBbHeight() * .5, 0);
        double now = level.getGameTime() + (double)partial;
        for (Effect effect : TARGETED.values()) {
            if (effect.visual() != Visual.FOG && effect.visual() != Visual.FOG_END) continue;
            double time = age(effect, now);
            if (fogStrength(effect, time) <= .02) continue;
            var volume = fogVolume(effect, anchor(effect, partial), time);
            if (volume.contains(center) && !volume.contains(eye)) return true;
        }
        return false;
    }

    static boolean fogRunner(Entity entity) {
        for (Effect effect : TARGETED.values())
            if (effect.visual() == Visual.FOG && effect.owner() == entity.getId()) return true;
        return false;
    }

    public static boolean fogObscuresSky(Vec3 camera, float partial) {
        return fogAt(camera, partial) != null;
    }

    private static FogView fogAt(Vec3 camera, float partial) {
        if (MC.player == null || MC.level != level) return null;
        FogView strongest = null;
        double now = level.getGameTime() + (double)partial;
        for (Effect effect : TARGETED.values()) {
            if (effect.visual() != Visual.FOG && effect.visual() != Visual.FOG_END) continue;
            double time = age(effect, now);
            if (fogStrength(effect, time) <= .02) continue;
            var volume = fogVolume(effect, anchor(effect, partial), time);
            double edge = volume.edgeDistance(camera);
            if (edge <= 0) continue;
            float blend = (float)(Math.clamp(edge * 2, 0, 1) * volume.growth());
            if (strongest == null || blend > strongest.blend()) strongest = new FogView(effect, blend);
        }
        return strongest;
    }

    private record FogView(Effect effect, float blend) {}

    private static void fogColor(ViewportEvent.ComputeFogColor event) {
        var fog = fogAt(event.getCamera().getPosition(), (float)event.getPartialTick());
        if (fog == null) return;
        float blend = fog.blend();
        event.setRed(event.getRed() + (.076f - event.getRed()) * blend);
        event.setGreen(event.getGreen() + (.109f - event.getGreen()) * blend);
        event.setBlue(event.getBlue() + (.056f - event.getBlue()) * blend);
    }

    private static void fogDistance(ViewportEvent.RenderFog event) {
        var fog = fogAt(event.getCamera().getPosition(), (float)event.getPartialTick());
        if (fog == null) return;
        float blend = fog.blend();
        float distance = fog.effect().owner() == MC.player.getId() ? 3 : 1.5f;
        event.scaleFarPlaneDistance(1 - blend);
        event.setFarPlaneDistance(event.getFarPlaneDistance() + distance * blend);
        event.setNearPlaneDistance(Math.min(event.getNearPlaneDistance(), event.getFarPlaneDistance() * .18f));
        event.setFogShape(FogShape.SPHERE);
        event.setCanceled(true);
    }

    private static void buriedHud(RenderGuiEvent.Post event) {
        if (onLocal(Visual.BURIED) == null) return;
        GuiGraphics g = event.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight();
        RenderSystem.enableBlend();
        g.setColor(.62f, .50f, .44f, 1);
        g.blit(DIRT, 0, 0, w, h, 0, 0, 16, 16, 16, 16);
        g.setColor(1, 1, 1, 1);
        g.fillGradient(0, 0, w, h / 2, 0xee0f0807, 0x08060101);
        g.fillGradient(0, h / 2, w, h, 0x08060101, 0xf2110806);
        g.pose().pushPose();
        g.pose().translate(w, 0, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(90));
        g.fillGradient(0, 0, h, w / 2, 0xe80b0805, 0x00000000);
        g.fillGradient(0, w / 2, h, w, 0x00000000, 0xe80b0805);
        g.pose().popPose();
        RenderSystem.disableBlend();
    }

    private static void world(RenderLevelStageEvent event) {
        ShaderFrame.draw(event, EnxadaEffects::drawWorld);
    }

    private static void drawWorld(RenderLevelStageEvent event) {
        if (level == null || level != MC.level) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        double now = level.getGameTime() + partial;
        Camera camera = event.getCamera();
        Vec3 eye = camera.getPosition();
        var pose = event.getPoseStack();
        var buffers = MC.renderBuffers().bufferSource();
        Vec3 right = new Vec3(camera.rotation().transform(new Vector3f(1, 0, 0)));
        Vec3 up = new Vec3(camera.rotation().transform(new Vector3f(0, 1, 0)));
        EnxadaFootfalls.render(level, pose, buffers, eye, now);
        pose.pushPose();
        pose.translate(-eye.x, -eye.y, -eye.z);
        EnxadaCinematic.render(pose, buffers, eye, right, up, partial);
        for (Bloom bloom : BLOOMS) renderBloom(pose, buffers, bloom, age(bloom.effect, now));
        for (Effect effect : EFFECTS) render(pose, buffers, effect, age(effect, now), partial, eye, right, up);
        for (Effect effect : TARGETED.values()) render(pose, buffers, effect, age(effect, now), partial, eye, right, up);
        pose.popPose();
        buffers.endBatch();
        if (MC.player == null) return;
        List<LivingEntity> silhouettes = new ArrayList<>(), buried = new ArrayList<>();
        for (Effect effect : TARGETED.values()) {
            if (effect.visual() == Visual.FOG && effect.owner() == MC.player.getId()
                    && fogVolume(effect, anchor(effect, partial), age(effect, now)).contains(eye)
                    && level.getEntity(effect.subject()) instanceof LivingEntity target && target.isAlive()
                    && target.distanceToSqr(MC.player) <= 441) silhouettes.add(target);
            if (effect.visual() == Visual.BURIED && effect.subject() != MC.player.getId()
                    && level.getEntity(effect.subject()) instanceof LivingEntity target
                    && target.distanceToSqr(MC.player) < 625 && !occludedByFog(target, partial)) buried.add(target);
        }
        if (!silhouettes.isEmpty() || !buried.isEmpty()) {
            var shader = RenderSystem.getShader();
            try {
                BlindSight.drawBodyMasks(pose, eye, partial, silhouettes, target -> 0xff651b26);
                if (!buried.isEmpty()) BlindSight.drawBodyMasks(pose, eye, partial, buried, target -> 0xff4a291b, true);
            } finally {
                RenderSystem.enableDepthTest();
                RenderSystem.depthMask(true);
                RenderSystem.enableCull();
                RenderSystem.setShader(() -> shader);
            }
        }
    }

    private static Vec3 anchor(Effect effect, float partial) {
        Entity target = effect.subject() < 0 ? null : level.getEntity(effect.subject());
        return target == null ? effect.position() : target.getPosition(partial);
    }

    private static void render(PoseStack pose, MultiBufferSource buffers, Effect effect, double age, float partial,
                               Vec3 eye, Vec3 right, Vec3 up) {
        int range = effect.visual() == Visual.FOG || effect.visual() == Visual.FOG_END ? EnxadaNetwork.FOG_VIEW_DISTANCE : 52;
        if (age >= effect.duration() || effect.position().distanceToSqr(eye) > (double)range * range) return;
        float fade = (float) Math.clamp((effect.duration() - age) / 12, 0, 1);
        Vec3 center = effect.position();
        Vec3 heading = effect.direction().lengthSqr() > .01 ? effect.direction() : new Vec3(0, 0, 1);
        switch (effect.visual()) {
            case FURROW -> furrow(pose, buffers, effect, age, fade);
            case FOG, FOG_END -> cloud(pose, buffers, effect, anchor(effect, partial), age, fade, eye, right, up);
            case CROW -> {
                var motion = CROW_MOTION.get(new EffectKey(Visual.CROW, effect.owner(), effect.subject()));
                crow(pose, buffers, effect, motion == null ? center : motion.position(effect.start() + age), heading, fade);
            }
            default -> { }
        }
    }

    private static void spawnBlood(Effect effect) {
        int count = switch (effect.data()) { case 3 -> 26; case 2 -> 21; case 1 -> 14; default -> 7; };
        var random = level.random;
        for (int i = 0; i < count; i++) {
            Vec3 velocity = new Vec3(random.nextGaussian() * .075, .045 + random.nextDouble() * .11,
                    random.nextGaussian() * .075).add(effect.direction().scale(.026));
            BLOOD.add(new Droplet(effect.position().add(random.nextGaussian() * .09, random.nextGaussian() * .06,
                    random.nextGaussian() * .09), velocity, .022 + random.nextDouble() * .025, random.nextInt(900)));
        }
        if (BLOOD.size() > 1600) BLOOD.subList(0, BLOOD.size() - 1600).clear();
    }

    private static boolean tickDroplet(Droplet drop) {
        drop.previous = drop.position;
        if (++drop.age >= 34 || MC.player == null) return true;
        if (drop.resting) return false;
        Vec3 next = drop.position.add(drop.velocity);
        var hit = level.clip(new ClipContext(drop.position, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, MC.player));
        if (hit.getType() == HitResult.Type.BLOCK) {
            drop.resting = true;
            drop.position = hit.getLocation().add(0, .008, 0);
        } else {
            drop.position = next;
            drop.velocity = drop.velocity.scale(.96).add(0, -.032, 0);
        }
        return false;
    }

    private static void scatter(Vec3 origin, net.minecraft.core.particles.ParticleOptions option, int count, double spread) {
        var random = level.random;
        for (int i = 0; i < count; i++) level.addParticle(option, origin.x + random.nextGaussian() * .13 * spread,
                origin.y + random.nextDouble() * .19, origin.z + random.nextGaussian() * .13 * spread,
                random.nextGaussian() * .09 * spread, .06 + random.nextDouble() * .15, random.nextGaussian() * .09 * spread);
    }

    private static void furrow(PoseStack pose, MultiBufferSource buffers, Effect effect, double age, float fade) {
        Vec3 from = effect.position(), to = from.add(effect.direction());
        Vec3 along = to.subtract(from).multiply(1, 0, 1).normalize();
        if (along.lengthSqr() < .001) return;
        Vec3 across = new Vec3(-along.z, 0, along.x);
        var state = Block.stateById(effect.data() >> 1);
        var sprite = MC.getBlockRenderer().getBlockModel(state).getParticleIcon();
        var out = buffers.getBuffer(BLOCK_TEXTURE);
        Vec3 side = across.scale(.14);
        for (int i : new int[]{-1, 1}) {
            Vec3 bank = across.scale(i * .082);
            Vec3 inner = across.scale(i * .027);
            vertex(pose, out, from.add(bank).add(side.scale(i * .7)), sprite.getU(.06f), sprite.getV(.35f), fade * .86f, 0x827367);
            vertex(pose, out, to.add(bank).add(side.scale(i * .7)), sprite.getU(.94f), sprite.getV(.35f), fade * .86f, 0x827367);
            vertex(pose, out, to.add(inner), sprite.getU(.94f), sprite.getV(.58f), fade, 0x463933);
            vertex(pose, out, from.add(inner), sprite.getU(.06f), sprite.getV(.58f), fade, 0x463933);
        }
    }

    private static void vertex(PoseStack pose, VertexConsumer out, Vec3 point, float u, float v, float alpha, int tint) {
        out.addVertex(pose.last(), (float) point.x, (float) point.y, (float) point.z)
                .setColor(tint >> 16 & 255, tint >> 8 & 255, tint & 255, Math.round(255 * alpha))
                .setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xf000f0).setNormal(pose.last(), 0, 1, 0);
    }

    private static double fogStrength(Effect effect, double age) {
        return effect.visual() == Visual.FOG_END ? 1 - AttackHotbar.ease(age / effect.duration())
                : AttackHotbar.ease(age / 28);
    }

    private static double fogRadius(double growth) {
        return EnxadaSkills.FOG_RADIUS * (.53 + .47 * growth);
    }

    private static EnxadaSmoke.Volume fogVolume(Effect effect, Vec3 center, double age) {
        double growth = Math.max(.001, fogStrength(effect, age));
        double time = effect.visual() == Visual.FOG_END ? 300 + age : age;
        return new EnxadaSmoke.Volume(center, fogRadius(growth) * growth, growth, time);
    }

    private static void cloud(PoseStack pose, MultiBufferSource buffers, Effect effect, Vec3 center, double age,
                              float fade, Vec3 eye, Vec3 right, Vec3 up) {
        double growth = fogStrength(effect, age);
        if (growth <= .02) return;
        double radius = fogRadius(growth);
        float strength = (float)growth * fade;
        boolean owner = effect.owner() == MC.player.getId();
        long seed = effect.subject() * 179L + effect.owner();
        double phase = effect.visual() == Visual.FOG_END ? 300 + age : age;
        var volume = fogVolume(effect, center, age);
        if (!volume.contains(eye)) {
            volume.render(pose, buffers, eye, seed);
            return;
        }
        var random = RandomSource.create(seed);
        for (int i = 0; i < 88; i++) {
            double angle = i * 2.399;
            double outer = Math.sqrt(i / 88.0) * radius * .91;
            double sway = angle + Math.sin(phase / 70 + i) * .13;
            double lift = .4 + random.nextFloat() * 4.7 + (effect.visual() == Visual.FOG_END ? age * .10 : 0);
            Vec3 point = center.add(Math.cos(sway) * outer, lift, Math.sin(sway) * outer);
            double size = 2.2 + random.nextFloat() * 2.3;
            double distance = eye.distanceTo(point);
            if (distance < (owner ? 3 : 1.6)) continue;
            float alpha = strength * .19f;
            SkillMesh.sprite(pose, buffers, FOG, point, right.scale(size), up.scale(size * .74), alpha, 0x506648);
        }
        random = RandomSource.create(seed + 13);
        var lower = Blocks.TALL_GRASS.defaultBlockState();
        var upper = lower.setValue(net.minecraft.world.level.block.DoublePlantBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER);
        for (int dz = -20; dz <= 20; dz++) for (int dx = -20; dx <= 20; dx++) {
            double x = dx + random.nextDouble() * .95 - .475, z = dz + random.nextDouble() * .95 - .475;
            float density = random.nextFloat(), height = .77f + random.nextFloat() * .53f;
            double distance = Math.hypot(x, z);
            if (distance > radius || density > .77f || distance < .65) continue;
            Vec3 point = center.add(x, 0, z);
            if (eye.distanceToSqr(point.add(0, 1, 0)) > 34) continue;
            Vec3 floor = floor(point, 3, 7);
            if (floor == null) continue;
            double rise = AttackHotbar.ease(Math.min(1, growth * 1.21 - density * .24));
            if (rise < .015) continue;
            Vec3 base = floor.add(0, -1.13 * (1 - rise), 0);
            float yaw = (float)(density * 360);
            block(pose, buffers, lower, base, height * rise, yaw, true);
            block(pose, buffers, upper, base.add(0, height * rise, 0), height * rise, yaw, true);
        }
    }


    private static List<Flower> flowers(Vec3 origin) {
        List<Flower> result = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            double angle = i * 2.399;
            double radius = 1.1 + i * .13;
            Vec3 base = floor(origin.add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius), 1.1, 3);
            if (base != null) result.add(new Flower(base, FLOWERS[i % FLOWERS.length], i % 6, i * 73 % 360));
        }
        return result;
    }

    private static Vec3 floor(Vec3 position, double up, double down) {
        if (!level.hasChunkAt(BlockPos.containing(position))) return null;
        var hit = level.clip(new ClipContext(position.add(0, up, 0), position.add(0, -down, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, MC.player));
        return hit.getType() == HitResult.Type.BLOCK && hit.getDirection() == Direction.UP ? hit.getLocation() : null;
    }

    private static void renderBloom(PoseStack pose, MultiBufferSource buffers, Bloom bloom, double age) {
        for (Flower flower : bloom.flowers) {
            double progress = age - flower.delay;
            if (progress < 0 || progress > 28) continue;
            double rise = AttackHotbar.ease(progress / 7);
            double sink = AttackHotbar.ease((progress - 20) / 8);
            Vec3 point = flower.base.add(0, -.65 + rise * .65 - sink * .75, 0);
            block(pose, buffers, progress < 14 ? flower.state : WITHER, point, .85 + .15 * rise, flower.yaw, false);
        }
    }

    private static void block(PoseStack pose, MultiBufferSource buffers, BlockState state, Vec3 origin, double height,
                              float yaw, boolean dark) {
        pose.pushPose();
        pose.translate(origin.x, origin.y, origin.z);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.scale(1, (float) height, 1);
        pose.translate(-.5, 0, -.5);
        MC.getBlockRenderer().renderSingleBlock(state, pose, buffers, dark ? 0x00600060 : 0xf000f0,
                OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    private static void crow(PoseStack pose, MultiBufferSource buffers, Effect effect, Vec3 center, Vec3 direction, float fade) {
        var model = MC.getModelManager().getModel(CROW);
        boolean owned = effect.owner() == MC.player.getId();
        Vec3 toCrow = center.add(0, .75, 0).subtract(MC.player.getEyePosition());
        float alpha = owned && toCrow.dot(MC.player.getLookAngle()) > 0 ? .42f : 1;
        if (effect.data() == -1) alpha *= fade;
        pose.pushPose();
        pose.translate(center.x, center.y, center.z);
        pose.mulPose(Axis.YP.rotationDegrees((float) Math.toDegrees(Math.atan2(direction.x, direction.z))));
        pose.translate(-.5, 0, -.5);
        var out = buffers.getBuffer(BLOCK_TEXTURE);
        for (Direction side : Direction.values()) drawCrow(pose, out, model.getQuads(null, side, RandomSource.create(42)), alpha);
        drawCrow(pose, out, model.getQuads(null, null, RandomSource.create(42)), alpha);
        pose.popPose();
    }

    private static void drawCrow(PoseStack pose, VertexConsumer out,
                                 List<net.minecraft.client.renderer.block.model.BakedQuad> quads, float alpha) {
        for (var quad : quads) out.putBulkData(pose.last(), quad, .92f, .86f, .73f, alpha, 0xe000e0, OverlayTexture.NO_OVERLAY);
    }

    private record EffectKey(Visual visual, int owner, int subject) {}
    private record CrowMotion(Vec3 from, Vec3 to, long started) {
        Vec3 position(double tick) { return from.lerp(to, Math.clamp((tick - started) / 3, 0, 1)); }
    }
    private static final class Droplet {
        Vec3 position, previous, velocity;
        final double size;
        final int seed;
        int age;
        boolean resting;

        Droplet(Vec3 point, Vec3 motion, double size, int seed) {
            position = previous = point;
            velocity = motion;
            this.size = size;
            this.seed = seed;
        }
    }
    private record Flower(Vec3 base, BlockState state, int delay, float yaw) {}
    private record Bloom(Effect effect, List<Flower> flowers) {}
}
