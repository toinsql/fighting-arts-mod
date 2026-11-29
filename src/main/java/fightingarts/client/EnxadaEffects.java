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
    private static final ResourceLocation ROOTS = EnxadaClient.texture("roots");
    private static final ResourceLocation GRIT = EnxadaClient.texture("grit");
    private static final ResourceLocation HOLE = EnxadaClient.texture("hole");
    private static final ResourceLocation WHITE = EnxadaClient.texture("white");
    private static final ResourceLocation VINE_TRAIL = EnxadaClient.texture("skill5_trail");
    private static final ResourceLocation BRANCH = EnxadaClient.texture("branch");
    private static final ResourceLocation BARK = EnxadaClient.texture("wood_vines");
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
            case BLOOM -> BLOOMS.add(new Bloom(effect, flowers(effect.position())));
            case BLOOD -> {
                spawnBlood(effect);
                if (effect.data() == 3 && level.getEntity(effect.subject()) instanceof LivingEntity target) {
                    int remaining = (int) (effect.duration() - Math.max(0, level.getGameTime() - effect.start()));
                    if (remaining > 0) SantoryuSkills.stun(target, remaining);
                }
            }
            default -> EFFECTS.add(effect);
        }
    }

    private static void tick(ClientTickEvent.Post event) {
        updateWorld();
        if (level == null) return;
        long now = level.getGameTime();
        EnxadaAnimation.tick(now);
        EnxadaCinematic.tick(now);
        EnxadaFootfalls.tick(level, now);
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
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || level == null || level != MC.level) return;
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
        renderBlood(pose, buffers, partial, right, up);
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
        Vec3 across = new Vec3(heading.z, 0, -heading.x);
        switch (effect.visual()) {
            case SLASH -> {
                across = EnxadaSkills.slashAcross(heading);
                float opacity = (float)(1 - age / effect.duration());
                arc(pose, buffers, center, heading, across, age, opacity, false);
                arc(pose, buffers, center, heading, across, age, opacity, true);
            }
            case WAVE -> {
                across = EnxadaSkills.slashAcross(heading);
                double width = effect.data() / 100.0;
                Vec3 moving = center.add(heading.scale(age * .35));
                float opacity = (float)(1 - age / 4);
                wave(pose, buffers, moving, heading, across, width, opacity, false);
                wave(pose, buffers, moving, heading, across, width, opacity, true);
            }
            case FURROW -> furrow(pose, buffers, effect, age, fade);
            case ROOT -> {
                if (effect.subject() < 0) {
                    vineTrail(pose, buffers, effect, fade);
                    break;
                }
                if (effect.subject() >= 0) center = anchor(effect, partial).add(0, .04, 0);
                ground(pose, buffers, ROOTS, center, across.scale(effect.data() == 2 ? .72 : .48),
                        heading.scale(.48), fade, effect.data() == 2 ? 0x9afe71 : 0xffffff);
                if (effect.data() == 2) {
                    SkillMesh.sprite(pose, buffers, FOG, center.add(0, .08, 0),
                            right.scale(.7), up.scale(.24), fade * .85f, 0x8eff69);
                    if (level.getEntity(effect.subject()) instanceof LivingEntity victim)
                        vineCoil(pose, buffers, center, victim.getBbWidth(), victim.getBbHeight(), age, fade);
                }
            }
            case HOLE -> ground(pose, buffers, HOLE, center, across.scale(.57), heading.scale(.57), fade, 0xffffff);
            case THORNS -> {
                if (level.getEntity(effect.subject()) instanceof LivingEntity target && target.isAlive())
                    brambles(pose, buffers, target.getPosition(partial), target.getBbWidth(), target.getBbHeight(),
                            target.getId(), age, fade);
            }
            case FOG, FOG_END -> cloud(pose, buffers, effect, anchor(effect, partial), age, fade, eye, right, up);
            case CROW -> {
                var motion = CROW_MOTION.get(new EffectKey(Visual.CROW, effect.owner(), effect.subject()));
                crow(pose, buffers, effect, motion == null ? center : motion.position(effect.start() + age), heading, fade);
            }
            case SMOKE -> {
                double size = .6 + age * .033;
                SkillMesh.sprite(pose, buffers, FOG, center.add(0, age * .03, 0), right.scale(size), up.scale(size),
                        fade * .9f, effect.data() == 0 ? 0x292526 : 0x5a6934);
            }
            case PARRY -> {
                double radius = .26 + age * .052;
                Vec3 planeSide = across.lengthSqr() < .1 ? right : across;
                SkillMesh.sprite(pose, buffers, GRIT, center, planeSide.scale(radius), UP.scale(radius),
                        (float) (1 - age / 10), 0xffd2a2);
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
                    random.nextGaussian() * .09), velocity, .022 + random.nextDouble() * .025,
                    i % 4 == 0 ? 0x961620 : i % 3 == 0 ? 0x68101b : 0x7b101a));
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

    private static void renderBlood(PoseStack pose, MultiBufferSource buffers, float partial, Vec3 right, Vec3 up) {
        for (Droplet drop : BLOOD) {
            Vec3 point = drop.previous.lerp(drop.position, partial);
            float alpha = (float)Math.clamp((34 - drop.age) / 12.0, 0, 1);
            Vec3 x = drop.resting ? new Vec3(drop.size, 0, 0) : right.scale(drop.size);
            Vec3 y = drop.resting ? new Vec3(0, 0, -drop.size) : up.scale(drop.size);
            SkillMesh.sprite(pose, buffers, WHITE, point, x, y, alpha, drop.tint);
        }
    }

    private static void scatter(Vec3 origin, net.minecraft.core.particles.ParticleOptions option, int count, double spread) {
        var random = level.random;
        for (int i = 0; i < count; i++) level.addParticle(option, origin.x + random.nextGaussian() * .13 * spread,
                origin.y + random.nextDouble() * .19, origin.z + random.nextGaussian() * .13 * spread,
                random.nextGaussian() * .09 * spread, .06 + random.nextDouble() * .15, random.nextGaussian() * .09 * spread);
    }

    private static void arc(PoseStack pose, MultiBufferSource buffers, Vec3 origin, Vec3 heading, Vec3 across,
                            double age, float alpha, boolean tip) {
        // Match the server's aperture and outer radius. Advance the blade across the sector.
        int sections = 28;
        var layer = EnxadaMesh.layer(buffers, tip ? SkillMesh.SLASH_EDGE : SkillMesh.SLASH_WAKE);
        double sliced = Math.clamp(age / 2.7 + .20, 0, 1);
        Vec3 normal = heading.cross(across);
        for (int i = 0; i < sections; i++) {
            double u = i / (double)sections, v = (i + 1) / (double)sections;
            if (u > sliced || u < sliced - .72 && sliced < 1) continue;
            Vec3 a = polar(heading, across, Math.toRadians(65 * (u - .5)));
            Vec3 b = polar(heading, across, Math.toRadians(65 * (v - .5)));
            Vec3 base = origin.add(normal.scale(.10));
            Vec3 outerA = base.add(a.scale(3)).add(normal.scale((u - .5) * .42));
            Vec3 outerB = base.add(b.scale(3)).add(normal.scale((v - .5) * .42));
            double inner = 2.97 - .44 * Math.sin(Math.PI * (u + v) * .5);
            Vec3 wakeA = base.add(a.scale(inner)).add(normal.scale(-.24 + (u - .5) * .42));
            Vec3 wakeB = base.add(b.scale(inner)).add(normal.scale(-.24 + (v - .5) * .42));
            float edge = alpha * (float)Math.sin(Math.PI * (u + v) * .5);
            if (tip) {
                wakeA = outerA.add(a.scale(-.070)).add(normal.scale(-.075));
                wakeB = outerB.add(b.scale(-.070)).add(normal.scale(-.075));
            }
            strip(pose, layer, wakeA, wakeB, outerB, outerA, (float)u, (float)v, tip ? edge : edge * .92f,
                    tip ? 0xffe0ae : 0xb85132);
        }
    }

    private static Vec3 polar(Vec3 heading, Vec3 across, double angle) {
        return heading.scale(Math.cos(angle)).add(across.scale(Math.sin(angle)));
    }

    private static void wave(PoseStack pose, MultiBufferSource buffers, Vec3 center, Vec3 forward, Vec3 across,
                             double width, float alpha, boolean edge) {
        var out = EnxadaMesh.layer(buffers, edge ? SkillMesh.SLASH_EDGE : SkillMesh.SLASH_WAKE);
        Vec3 normal = forward.cross(across);
        Vec3 last = null;
        for (int i = 0; i <= 18; i++) {
            double u = i / 9.0 - 1;
            Vec3 tip = center.add(across.scale(width * u)).add(forward.scale(-width * .36 * u * u))
                    .add(normal.scale(-.33 + .64 * (1 - u * u)));
            if (last != null) {
                float fade = alpha * (float)Math.sqrt(Math.max(.05, 1 - u * u));
                Vec3 trail = edge ? normal.scale(-.06) : forward.scale(-.44).add(normal.scale(-.17));
                strip(pose, out, last.add(trail), tip.add(trail), tip, last, (i - 1) / 18f, i / 18f,
                        edge ? fade : fade * .92f, edge ? 0xffce96 : 0xb85132);
            }
            last = tip;
        }
    }

    private static void strip(PoseStack pose, VertexConsumer out, Vec3 a, Vec3 b, Vec3 c, Vec3 d,
                              float u0, float u1, float alpha, int color) {
        vertex(pose, out, a, u0, 1, alpha, color);
        vertex(pose, out, b, u1, 1, alpha, color);
        vertex(pose, out, c, u1, 0, alpha, color);
        vertex(pose, out, d, u0, 0, alpha, color);
    }

    private static void furrow(PoseStack pose, MultiBufferSource buffers, Effect effect, double age, float fade) {
        Vec3 from = effect.position(), to = from.add(effect.direction());
        Vec3 along = to.subtract(from).multiply(1, 0, 1).normalize();
        if (along.lengthSqr() < .001) return;
        Vec3 across = new Vec3(-along.z, 0, along.x);
        boolean awakened = (effect.data() & 1) != 0;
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
        if (awakened) {
            float reveal = fade * (float)AttackHotbar.ease(age / 7);
            Vec3 center = from.lerp(to, .57);
            for (int i : new int[]{-1, 1}) {
                var stem = center.add(across.scale(.11 * i));
                var joint = stem.add(across.scale(i * .31)).add(0, .32 * reveal, 0);
                var tip = joint.add(along.scale(.23)).add(across.scale(i * .19)).add(0, .39 * reveal, 0);
                EnxadaMesh.stem(pose, buffers, BARK, stem, joint, .065, .045, reveal, 0xa5a86a);
                EnxadaMesh.stem(pose, buffers, BARK, joint, tip, .045, .012, reveal, 0x809850);
                SkillMesh.sprite(pose, buffers, BRANCH, joint.lerp(tip, .32), across.scale(.27), UP.scale(.33),
                        reveal, 0xb4bc7e);
            }
        }
    }

    private static void vineTrail(PoseStack pose, MultiBufferSource buffers, Effect effect, float fade) {
        Vec3 start = effect.position().add(0, .015, 0), end = start.add(effect.direction());
        Vec3 forward = effect.direction().multiply(1, 0, 1).normalize();
        if (forward.lengthSqr() < .001) return;
        Vec3 across = new Vec3(-forward.z, 0, forward.x);
        var soil = EnxadaMesh.layer(buffers, VINE_TRAIL);
        for (int step = 0; step < 4; step++) {
            float u = step / 4f;
            Vec3 from = start.lerp(end, u), to = start.lerp(end, u + .25);
            for (int side : new int[]{-1, 1}) {
                Vec3 a = across.scale(side * rootWidth(from, side)), b = across.scale(side * rootWidth(to, side));
                float edge = side < 0 ? 0 : 1;
                vertex(pose, soil, from.add(a), u, edge, fade * .09f, 0x9f9a83);
                vertex(pose, soil, to.add(b), u + .25f, edge, fade * .09f, 0x9f9a83);
                vertex(pose, soil, to, u + .25f, .5f, fade, 0xc2b79b);
                vertex(pose, soil, from, u, .5f, fade, 0xc2b79b);
            }
        }

        for (int branch : new int[]{-1, 1}) {
            Vec3 previous = null;
            for (int step = 0; step <= 4; step++) {
                Vec3 floor = start.lerp(end, step / 4.0);
                double phase = floor.x * 2.65 + floor.z * 2.51 + branch * Math.PI * .5;
                Vec3 joint = floor.add(across.scale(.047 * branch + Math.sin(phase) * .067))
                        .add(0, .048 + .045 * (1 + Math.cos(phase)), 0);
                if (previous != null)
                    EnxadaMesh.stem(pose, buffers, BARK, previous, joint, .039, .034, fade, branch < 0 ? 0x829a52 : 0x9cb86a);
                previous = joint;
            }
        }
        BlockPos tile = BlockPos.containing(end);
        if ((tile.hashCode() & 1) == 0 && !tile.equals(BlockPos.containing(start))) {
            Vec3 leaf = end.add(across.scale(.16)).add(0, .15, 0);
            EnxadaMesh.stem(pose, buffers, BARK, end.add(0, .045, 0), leaf, .025, .006, fade, 0x819c50);
            SkillMesh.sprite(pose, buffers, BRANCH, leaf, across.scale(.13), UP.scale(.14), fade, 0x9aaa64);
        }
    }

    private static double rootWidth(Vec3 floor, int side) {
        double phase = floor.x * 6.11 + floor.z * 4.57 + side * 1.91;
        return .131 + .048 * Math.sin(phase) + .024 * Math.cos(phase * 1.62);
    }

    private static void vineCoil(PoseStack pose, MultiBufferSource buffers, Vec3 feet, double width, double height,
                                 double age, float fade) {
        double growth = AttackHotbar.ease(age / 9);
        double radius = width * .5 + .16;
        for (int branch = 0; branch < 2; branch++) {
            double start = branch * Math.PI;
            Vec3 previous = feet.add(Math.cos(start) * radius, 0, Math.sin(start) * radius);
            for (int i = 1; i <= 9; i++) {
                double fraction = i / 9.0 * growth;
                double angle = start + fraction * Math.TAU * (branch == 0 ? 1 : -.82);
                Vec3 tip = feet.add(Math.cos(angle) * radius, fraction * height * .70, Math.sin(angle) * radius);
                double stem = .058 - .035 * fraction;
                EnxadaMesh.stem(pose, buffers, BARK, previous, tip, stem + .007, stem, fade, 0x9aaa6d);
                previous = tip;
            }
        }
    }

    private static void ground(PoseStack pose, MultiBufferSource buffers, ResourceLocation texture, Vec3 center,
                               Vec3 across, Vec3 heading, float fade, int tint) {
        quad(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(texture, false)),
                center, across, heading, 0, 0, 1, 1, fade, tint);
    }

    private static void quad(PoseStack pose, VertexConsumer out, Vec3 center, Vec3 right, Vec3 up,
                             float u0, float v0, float u1, float v1, float alpha, int tint) {
        vertex(pose, out, center.subtract(right).subtract(up), u0, v1, alpha, tint);
        vertex(pose, out, center.add(right).subtract(up), u1, v1, alpha, tint);
        vertex(pose, out, center.add(right).add(up), u1, v0, alpha, tint);
        vertex(pose, out, center.subtract(right).add(up), u0, v0, alpha, tint);
    }

    private static void vertex(PoseStack pose, VertexConsumer out, Vec3 point, float u, float v, float alpha, int tint) {
        out.addVertex(pose.last(), (float) point.x, (float) point.y, (float) point.z)
                .setColor(tint >> 16 & 255, tint >> 8 & 255, tint & 255, Math.round(255 * alpha))
                .setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xf000f0).setNormal(pose.last(), 0, 1, 0);
    }

    private static void brambles(PoseStack pose, MultiBufferSource buffers, Vec3 anchor, double width, double height,
                                 int seed, double age, float fade) {
        var random = RandomSource.create(seed * 7381L);
        for (int i = 0; i < 7; i++) {
            double angle = i * 2.399 + random.nextDouble() * .9;
            double growth = AttackHotbar.ease((age - i * 1.6) / 11);
            if (growth <= 0) continue;
            double reach = width * .5 + .10 + random.nextDouble() * .21;
            double vineHeight = height * (.52 + random.nextDouble() * .48) + .28;
            Vec3 start = anchor.add(Math.cos(angle) * reach * 1.34, -.04, Math.sin(angle) * reach * 1.34);
            for (int section = 1; section <= 6; section++) {
                double t = growth * section / 6;
                double turn = angle + t * (i % 2 == 0 ? 1.85 : -2.1);
                double radius = reach * (1.22 - .46 * t) + .06 * Math.sin(t * 13 + age * .14 + i);
                Vec3 out = new Vec3(Math.cos(turn), 0, Math.sin(turn));
                Vec3 joint = anchor.add(out.scale(radius)).add(0, vineHeight * t, 0);
                double thickness = .074 - .054 * t;
                EnxadaMesh.stem(pose, buffers, BARK, start, joint, thickness + .01, thickness, fade, 0x92a16a);
                if (section % 2 == 0) {
                    Vec3 thorn = joint.add(out.scale(.19 + .08 * (1 - t))).add(0, .16, 0);
                    EnxadaMesh.stem(pose, buffers, BARK, joint, thorn, thickness, .004, fade, 0xb29c70);
                }
                start = joint;
            }
        }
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
            volume.render(pose, buffers, eye, right, up, seed);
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
        final int tint;
        int age;
        boolean resting;

        Droplet(Vec3 point, Vec3 motion, double size, int tint) {
            position = previous = point;
            velocity = motion;
            this.size = size;
            this.tint = tint;
        }
    }
    private record Flower(Vec3 base, BlockState state, int delay, float yaw) {}
    private record Bloom(Effect effect, List<Flower> flowers) {}
}
