package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import static fightingarts.Bastao.*;
import static fightingarts.client.fx.Pen.chance;
import static fightingarts.client.fx.Pen.out;
import static fightingarts.client.fx.Pen.polar;
import static fightingarts.client.fx.Pen.side;
import static fightingarts.client.fx.Pen.span;
import static fightingarts.client.fx.Pen.turn;

/**
 * As pecas solidas: blocos do proprio chao que sobem, voam, prendem e quebram, o bastao jogado e o bastao gigante. Sao
 * desenhados com a textura do mundo, entao areia e areia e pedra e pedra. As luzes e a poeira ficam em BastaoFx.
 * t = ticks desde o comeco.
 */
final class BastaoStage {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private record Show(Fx f, BlockState block, long seed) {}
    private record Plates(Fx f, double born) {}

    private static final List<Show> SHOWS = new ArrayList<>();
    private static final Map<Integer, Plates> PLATED = new HashMap<>();
    private static final Map<Integer, Fx> GIANTS = new HashMap<>(), SUNK = new HashMap<>();
    private static final Map<Integer, Long> TAKEN = new HashMap<>(), CRUSHED = new HashMap<>();
    private static final Map<Integer, Double> GONE = new HashMap<>();
    private static final List<Work> WORKS = new ArrayList<>();
    private static ClientLevel level;
    private static boolean lowered;

    private static PoseStack pose;
    private static MultiBufferSource.BufferSource buffers;

    private BastaoStage() {}

    static void install() {
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent e) -> ShaderFrame.draw(e, BastaoStage::draw));
        NeoForge.EVENT_BUS.addListener((RenderLivingEvent.Pre<?, ?> e) -> lower(e));
        NeoForge.EVENT_BUS.addListener((RenderLivingEvent.Post<?, ?> e) -> {
            if (lowered) e.getPoseStack().popPose();
            lowered = false;
        });
    }

    static void forget() {
        level = MC.level;
        SHOWS.clear();
        PLATED.clear();
        GIANTS.clear();
        SUNK.clear();
        TAKEN.clear();
        GONE.clear();
        CRUSHED.clear();
        WORKS.clear();
    }

    static void add(Fx f) {
        long seed = f.start() * 31 + f.actor() * 7L + f.kind().ordinal() * 131L + f.n();
        switch (f.kind()) {
            case PLATES -> {
                var old = PLATED.get(f.actor());
                if (f.n() <= 0) PLATED.remove(f.actor());
                else PLATED.put(f.actor(), new Plates(f, old == null ? f.start() : old.born));
                return;
            }
            case COLUMN, TOPPLE -> GIANTS.put(f.actor(), f);
            case FALLEN -> {
                GIANTS.put(f.actor(), f);
                SHOWS.add(new Show(f, Block.stateById(f.block()), seed));
            }
            case TAKE -> TAKEN.put(f.actor(), f.start());
            case SINK -> SUNK.put(f.n(), f);
            case CRUSH -> {
                CRUSHED.put(f.n(), f.start());
                SHOWS.removeIf(s -> s.f.kind() == Effect.PIN && s.f.n() == f.n());
            }
            case SPAN -> SHOWS.removeIf(s -> s.f.kind() == Effect.SPAN && s.f.actor() == f.actor());
            case BURST -> {
                int id = f.n() >> 2;
                GONE.put(id, (double) f.start());
                SHOWS.removeIf(s -> s.f.kind() == Effect.ROCK && s.f.n() >> 2 == id);
            }
            default -> {}
        }
        switch (f.kind()) {
            case COLUMN, TOPPLE, FALLEN, KICK, LANDING -> {}
            default -> SHOWS.add(new Show(f, Block.stateById(f.block()), seed));
        }
        if (f.kind() == Effect.LANDING && f.n() > 0) SHOWS.add(new Show(f, Block.stateById(f.block()), seed));
    }

    static void work(Work w) { WORKS.add(w); }

    /** Quanto o ultimo anel ja se encaixou no bastao, com um tranco no fim. */
    static double taken(Entity p, double now) {
        Long at = TAKEN.get(p.getId());
        return at == null ? 1 : Math.max(0, pop((now - at - 6.5) / 4));
    }

    /** O tick em que aquele bloco voador estourou, ou infinito. */
    /** A prisao desse inimigo, aberta em since, ja estourou? */
    static boolean crushed(int id, long since) { return CRUSHED.getOrDefault(id, -1L) >= since; }

    static double gone(int id) { return GONE.getOrDefault(id, Double.MAX_VALUE); }

    // ---------------------------------------------------------------- pecas

    /** Chega, passa um pouco e volta. */
    private static double pop(double t) {
        if (t <= 0) return 0;
        if (t >= 1) return 1;
        double u = t - 1;
        return 1 + 2.7 * u * u * u + 1.7 * u * u;
    }

    private static double sink(double t, double life, double ticks) { return 1 - Math.pow(Math.clamp((t - life + ticks) / ticks, 0, 1), 2); }

    private static int light(Vec3 at) {
        var pos = BlockPos.containing(at);
        for (int i = 0; i < 3 && level.getBlockState(pos).isSolidRender(level, pos); i++) pos = pos.above();
        return LevelRenderer.getLightColor(level, pos);
    }

    private static void block(BlockState s, Vec3 at, double x, double y, double z, Quaternionf q, int light) {
        if (x < .02 || y < .02 || z < .02) return;
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(q);
        pose.scale((float) x, (float) y, (float) z);
        pose.translate(-.5, -.5, -.5);
        MC.getBlockRenderer().renderSingleBlock(s, pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    private static Quaternionf tumble(long seed, double w) {
        var axis = new Vector3f((float) chance(seed, 1) - .5f, (float) chance(seed, 2) - .5f, (float) chance(seed, 3) - .5f);
        if (axis.lengthSquared() < .01) axis.set(0, 1, 0);
        return new Quaternionf().rotationAxis((float) w, axis.normalize());
    }

    /** Cacos que voam, caem e encolhem. floor = altura em que eles param. */
    private static void shards(BlockState s, Vec3 o, int count, double speed, double climb, double size, double floor, double t, double life, int light, long seed) {
        if (t < 0 || t >= life) return;
        for (int i = 0; i < count; i++) {
            double w = i * 2.39996 + chance(seed, i) * 1.2, q = .45 + .75 * chance(seed, i + 40), far = speed * q * 6 * (1 - Math.exp(-t / 6)), own = size * (.55 + .8 * chance(seed, i + 80));
            double y = o.y + climb * q * t - .045 * t * t;
            boolean down = y < floor + own * .4;
            block(s, new Vec3(o.x + Math.cos(w) * far, down ? floor + own * .35 : y, o.z + Math.sin(w) * far), own * (1 - span(t, life - 5, life)), own * (1 - span(t, life - 5, life)), own * (1 - span(t, life - 5, life)),
                    tumble(seed + i * 17L, chance(seed, i + 9) * 6 + Math.min(t, 11) * (.25 + .4 * q)), light);
        }
    }

    /** Uma pedra que sai do chao inclinada para fora. */
    private static void slab(BlockState s, Vec3 foot, Vec3 out, double lean, double wide, double tall, double up, int light, double yaw) {
        if (up <= .01) return;
        Vec3 axis = new Vec3(out.z, 0, -out.x);
        var q = new Quaternionf().rotationAxis((float) lean, (float) axis.x, 0, (float) axis.z).rotateY((float) yaw);
        int n = Math.max(1, (int) Math.round(tall / wide));
        var way = q.transform(new Vector3f(0, 1, 0));
        for (int i = 0; i < n; i++) {
            double high = tall / n, d = tall * (up - 1) + high * (i + .5);
            if (d < -high * .5) continue;
            block(s, foot.add(way.x * d, way.y * d, way.z * d), wide * (1 - .06 * i), high, wide * (1 - .06 * i), q, light);
        }
    }

    /** Uma roda de pedras levantadas em volta de um ponto. */
    private static void crater(BlockState s, Vec3 o, double r, int count, double size, double t, double life, int light, long seed) {
        for (int i = 0; i < count; i++) {
            double w = i * Math.TAU / count + chance(seed, i) * .5, far = r * (.55 + .45 * chance(seed, i + 20)), own = size * (.6 + .6 * chance(seed, i + 50));
            Vec3 d = polar(w, 1, 0);
            slab(s, o.add(d.scale(far)), d, .35 + .5 * chance(seed, i + 70), own, own * 1.15, .62 * pop((t - far * .5) / 3) * sink(t, life, 6), light, chance(seed, i + 90) * 6);
        }
    }

    // ---------------------------------------------------------------- o quadro

    private static void draw(RenderLevelStageEvent event) {
        if (MC.level == null) return;
        if (level != MC.level) forget();
        if (SHOWS.isEmpty() && PLATED.isEmpty() && GIANTS.isEmpty() && WORKS.isEmpty()) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        double now = level.getGameTime() + (double) partial;
        Vec3 eye = event.getCamera().getPosition();
        pose = event.getPoseStack();
        buffers = MC.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(-eye.x, -eye.y, -eye.z);
        SHOWS.removeIf(s -> now - s.f.start() > s.f.duration() + 1 || now < s.f.start() - 20);
        WORKS.removeIf(w -> now - w.start() > w.ticks() + 8 || now < w.start() - 20);
        SUNK.values().removeIf(f -> now - f.start() > f.duration() + 2);
        GONE.values().removeIf(v -> now - v > 80);
        CRUSHED.values().removeIf(v -> now - v > 120);
        for (var s : SHOWS) if (now >= s.f.start() && s.f.from().distanceToSqr(eye) < 90 * 90 | s.f.from().equals(Vec3.ZERO)) show(s, now - s.f.start(), now, partial);
        for (var w : WORKS) rise(w, now - w.start());
        plates(now, partial);
        giants(now, partial);
        pose.popPose();
        buffers.endBatch();
    }

    private static Vec3 chest(Entity e, float partial) { return e.getPosition(partial).add(0, e.getBbHeight() * .55, 0); }

    private static void show(Show s, double t, double now, float partial) {
        Fx f = s.f;
        BlockState b = s.block;
        Vec3 from = f.from(), to = f.to();
        long seed = s.seed;
        double life = f.duration();
        Entity actor = level.getEntity(f.actor());
        switch (f.kind()) {
            case SLAM -> {
                int l = light(from);
                crater(b, from, to.x, 8, .48, t, life, l, seed);
                shards(b, from.add(0, .2, 0), 7, .22, .34, .17, from.y, t, 14, l, seed);
            }
            case LAUNCH -> shards(b, from.add(0, .1, 0), 6, .20, .26, .16, from.y, t, 14, light(from), seed);
            case LANDING -> {
                int l = light(from);
                crater(b, from, DIVE_RADIUS * .8, 11, .68, t, life, l, seed);
                shards(b, from.add(0, .2, 0), 11, .32, .46, .22, from.y, t, 18, l, seed);
            }
            case TAP -> shards(b, from.add(0, .05, 0), f.n() > 0 ? 6 : 4, .13, .24, .11, from.y, t, 11, light(from), seed);
            case PLANT -> {
                int l = light(from);
                crater(b, from, .85, 6, .36, t, life + 2, l, seed);
                shards(b, from, 6, .18, .30, .13, from.y, t, 12, l, seed);
            }
            case TAKE -> {
                if (actor == null) return;
                var line = BastaoModel.line(actor, now);
                Vec3 goal = line == null ? chest(actor, partial) : line.front();
                double k = span(t, 0, 7), u = k * k * (3 - 2 * k), size = .62 - .32 * u;
                if (t < 7.5) block(b, from.lerp(goal, u).add(0, 1.1 * Math.sin(Math.PI * u), 0), size, size * (1 + .25 * Math.sin(Math.PI * u)), size, tumble(seed, t * .55), light(from));
                shards(b, from, 5, .14, .26, .13, from.y, t, 9, light(from), seed);
            }
            case BREAK, HEAVY -> {
                if (actor == null) return;
                Vec3 o = chest(actor, partial);
                int l = light(o);
                if (f.kind() == Effect.BREAK) shards(b, o.add(0, .2, 0), 9, .24, .22, .19, actor.getY(), t, 14, l, seed);
                // Os tres aneis abrem numa roda em volta dele e viram po.
                else for (int i = 0; i < 12; i++) {
                    double w = i * Math.TAU / 12 + t * .28, r = .5 + 2.1 * out(t / 9), size = .34 * (1 - span(t, 6, 14));
                    block(b, actor.getPosition(partial).add(polar(w, r, .9 + .35 * Math.sin(i * 1.9))), size, size, size, tumble(seed + i, t * .5), l);
                }
            }
            case PILLARS -> {
                int count = (int) to.z, l = light(from.add(to.x, 0, 0));
                for (int i = 0; i < count; i++) {
                    double w = i * Math.TAU / count + f.n() * .45, tall = to.y * (.82 + .36 * chance(seed, i)), late = (double) i / count * 3.2;
                    Vec3 d = polar(w, 1, 0);
                    slab(b, from.add(d.scale(to.x)), d, .22, .74 + .12 * f.n() * chance(seed, i + 30), tall, pop((t - late) / 3.4) * sink(t, life, 6), l, chance(seed, i + 9) * 1.2);
                }
                for (int i = 0; i < 4; i++) shards(b, from.add(polar(i * Math.PI / 2 + f.n(), to.x, .3)), 3, .12, .36, .16, from.y, t - 1, 13, l, seed + i);
            }
            case SPAN -> flying(f, actor, t, now, partial);
            case PIN -> {
                if (!(level.getEntity(f.n()) instanceof LivingEntity e) || !e.isAlive()) return;
                double r = e.getBbWidth() * .5 + .16, tall = Math.min(1.5, e.getBbHeight() * .48), shake = t < 6 ? 0 : .03 * Math.sin(now * 1.9);
                Vec3 o = e.getPosition(partial);
                int l = light(o);
                for (int i = 0; i < 6; i++) {
                    Vec3 d = polar(i * Math.TAU / 6 + f.n(), 1, 0);
                    slab(b, o.add(d.scale(r + .12 + shake)), d, -.34, .52, tall * (.75 + .4 * chance(seed, i)), pop((t - i * .4) / 3) * sink(t, life, 8), l, i);
                }
                shards(b, o, 5, .12, .24, .13, o.y, t, 10, l, seed);
            }
            case CRUSH -> {
                Entity e = level.getEntity(f.n());
                Vec3 o = e != null && e.isAlive() && t < 2.6 ? e.getPosition(partial) : from;
                double wide = Math.max(.6, to.x), tall = Math.max(1.2, to.y * .9), shut = span(t, 0, 2.2);
                int l = light(o);
                if (t < 3) for (int i = 0; i < 6; i++) {
                    Vec3 d = polar(i * Math.TAU / 6 + f.n(), 1, 0);
                    slab(b, o.add(d.scale(wide * (1.5 - 1.05 * shut * shut) + .2)), d, -.34 - .2 * shut, .66, tall, pop((t + .6) / 1.8), l, i);
                }
                shards(b, o.add(0, tall * .55, 0), 16, .38, .34, .27, o.y, t - 2.6, 17, l, seed);
            }
            case PILE -> {
                int l = light(from);
                crater(b, from, PILE_RADIUS * .85, 11, .66, t, life, l, seed);
                shards(b, from.add(0, .2, 0), 13, .34, .48, .24, from.y, t, 18, l, seed);
            }
            case SINK -> {
                if (!(level.getEntity(f.n()) instanceof LivingEntity e)) return;
                Vec3 o = e.getPosition(partial);
                crater(b, o, e.getBbWidth() * .5 + .55, 7, .5, t, life + 3, light(o), seed);
            }
            case ERUPT -> {
                int l = light(from);
                double up = pop(t / 3.6) * sink(t, life, 11);
                slab(b, from, new Vec3(1, 0, 0), .05, 1.5, 5.2, up, l, .4);
                for (int i = 0; i < 8; i++) {
                    Vec3 d = polar(i * Math.TAU / 8 + .3, 1, 0);
                    slab(b, from.add(d.scale(1.25 + .9 * (i % 2))), d, .32 + .16 * (i % 2), .82, 3.1 - 1.1 * (i % 2), pop((t - .6 - .5 * (i % 2)) / 3.6) * sink(t, life, 9), l, i);
                }
                shards(b, from.add(0, .6, 0), 20, .42, .85, .32, from.y, t, 30, l, seed);
            }
            case POP -> {
                double k = Math.clamp(t / life, 0, 1), up = out(k), size = (f.n() > 0 ? 1.65 : .82) * (.45 + .55 * up), pull = 1 + .35 * (1 - k);
                int l = light(from);
                Vec3 goal = actor == null ? from.add(0, 1.3, 0) : actor.getEyePosition(partial).add(0, -.45, 0).add(actor.getViewVector(partial).scale(f.n() > 0 ? 2.7 : 1.6)).add(0, f.n() > 0 ? -.35 : 0, 0);
                block(b, from.lerp(goal, up * .9).add(0, .28 * Math.sin(Math.PI * k), 0), size / Math.sqrt(pull), size * pull, size / Math.sqrt(pull), tumble(seed, t * .22), l);
                crater(b, from, f.n() > 0 ? 1.1 : .6, f.n() > 0 ? 7 : 5, f.n() > 0 ? .42 : .28, t, life + 3, l, seed);
                shards(b, from, f.n() > 0 ? 8 : 4, .15, .3, .13, from.y, t, 10, l, seed);
            }
            case ROCK -> {
                double far = from.distanceTo(to);
                if (far < .1 || t > life) return;
                Vec3 d = to.subtract(from).scale(1 / far), at = from.lerp(to, t / life);
                double size = (f.n() & 2) != 0 ? 1.65 : (f.n() & 1) != 0 ? .5 : .82, pull = 1 + .5 * (1 - span(t, 0, 4));
                var q = new Quaternionf().rotationTo(0, 1, 0, (float) d.x, (float) d.y, (float) d.z).rotateY((float) (t * .5));
                block(b, at, size / Math.sqrt(pull), size * pull, size / Math.sqrt(pull), q.mul(tumble(seed, Math.max(0, t - 2) * .32)), light(at));
            }
            case BURST -> {
                boolean big = (f.n() & 2) != 0;
                shards(b, from, big ? 22 : 9, big ? .46 : .28, big ? .5 : .26, big ? .38 : .21, from.y - 6, t, life, light(from), seed);
            }
            case GATHER -> {
                if (actor == null) return;
                Vec3 o = actor.getPosition(partial);
                int l = light(o), count = f.n() > 0 ? 22 : 12;
                // As pedrinhas do chao ficam leves antes de tudo cair.
                for (int i = 0; i < count; i++) {
                    double late = chance(seed, i) * life * .5, k = (t - late) / (life - late);
                    if (k <= 0) continue;
                    double w = i * 2.39996 + k * 1.1, r = to.x * (.25 + .5 * chance(seed, i + 30)), size = (.10 + .24 * chance(seed, i + 60)) * Math.min(1, k * 5);
                    block(b, o.add(polar(w, r, k * k * (1.2 + 2.2 * chance(seed, i + 90)))), size, size, size, tumble(seed + i, t * .09 + i), l);
                }
            }
            case AWAKEN -> {
                int l = light(from);
                for (int i = 0; i < 12; i++) {
                    Vec3 d = polar(i * Math.TAU / 12, 1, 0);
                    boolean tall = i % 3 == 0;
                    slab(b, from.add(d.scale(tall ? 4.6 : 3.5)), d, tall ? .28 : .46, tall ? 1.05 : .8, tall ? 4.2 : 2.1, pop((t - (tall ? 1.4 : .5)) / 4) * sink(t, life, 14), l, i * .7);
                }
                shards(b, from.add(0, .4, 0), 24, .5, .7, .3, from.y, t, 30, l, seed);
            }
            case FALLEN -> {
                Vec3 d = to.subtract(from).normalize(), x = side(d);
                double far = from.distanceTo(to);
                int l = light(to.add(0, .5, 0));
                // Em primeira pessoa ele esta bem na ponta: nenhuma laje nasce na cara dele.
                double end = actor == MC.player && SkillEffects.firstPerson() ? far - 3.2 : far;
                for (int i = 0; i * 1.05 < end; i++) for (int way = -1; way <= 1; way += 2) {
                    int j = i * 2 + (way + 1) / 2;
                    double own = .62 + .5 * chance(seed, j);
                    slab(b, from.add(d.scale(i * 1.05 + .4)).add(x.scale(way * (1.15 + .5 * chance(seed, j + 99)))), x.scale(way), .5 + .35 * chance(seed, j + 60), own, own * 1.35,
                            .72 * pop((t - (far - i) * .06) / 3) * sink(t, life, 12), l, chance(seed, j + 30) * 3);
                }
                crater(b, to, COLUMN_TIP * .85, 15, 1.25, t, life, l, seed);
                shards(b, to.add(0, .3, 0), 24, .6, .85, .4, to.y, t, 34, l, seed);
                for (int i = 1; i < 5; i++) shards(b, from.lerp(to, i / 5.0), 5, .3, .55, .28, from.y, t, 24, l, seed + i);
            }
            default -> {}
        }
    }

    // ---------------------------------------------------------------- o bastao fora da mao

    private static Quaternionf along(Vec3 d) { return new Quaternionf().rotationTo(0, 0, -1, (float) d.x, (float) d.y, (float) d.z); }

    /** Onde esta o bastao jogado, e para onde a ponta dele aponta. */
    static Vec3[] thrown(Fx f, Entity actor, double t, float partial) {
        Vec3 from = f.from(), to = f.n() == 2 && actor != null ? chest(actor, partial).add(0, .25, 0) : f.to();
        double k = Math.clamp(t / f.duration(), 0, 1);
        Vec3 d = to.subtract(from), x = side(d.lengthSqr() < .01 ? UP : d), fore = d.multiply(1, 0, 1).lengthSqr() < .01 ? UP.cross(x) : d.multiply(1, 0, 1).normalize();
        Vec3 at = from.lerp(to, k).add(0, (f.n() == 2 ? .9 : f.n() == 1 ? .35 : 0) * Math.sin(Math.PI * k), 0);
        double w = (f.start() + t) * 1.15;
        return new Vec3[]{at, turn(fore, UP, -w)};
    }

    private static void flying(Fx f, Entity actor, double t, double now, float partial) {
        var k = actor == null ? null : BastaoClient.state(actor);
        if (actor == null || actor instanceof Player && (k == null || !k.thrown() && t > 1.5)) return;
        var at = thrown(f, actor, t, partial);
        double length = f.awake() ? 42 : 34;
        if (f.n() == 0) length = Math.min(length, 24 + t * 6);
        pose.pushPose();
        pose.translate(at[0].x, at[0].y, at[0].z);
        pose.mulPose(along(at[1]));
        pose.scale(1.15f, 1.15f, 1.15f);
        BastaoModel.staff(pose, buffers, light(at[0]), length, 0, BastaoModel.glow(f.awake()));
        pose.popPose();
        double half = length * 1.15 / 32;
        BastaoModel.note(-actor.getId() - 1, at[0].add(at[1].scale(half)), at[0].subtract(at[1].scale(half)), now);
    }

    // ---------------------------------------------------------------- o bastao gigante

    /** Quanto a coluna ja tombou, de 0 a 90 graus em radianos. Igual a BastaoSkills.riding. */
    static double lean(double t) {
        double k = Math.clamp(t / (FALL_AT - AIM_TO), 0, 1);
        return Math.PI / 2 * k * k * (1.25 - .25 * k);
    }

    private static void giants(double now, float partial) {
        for (var it = GIANTS.entrySet().iterator(); it.hasNext(); ) {
            Fx f = it.next().getValue();
            double t = now - f.start();
            Entity actor = level.getEntity(f.actor());
            var k = actor == null ? null : BastaoClient.state(actor);
            if (k == null || t < -20 || f.kind() == Effect.FALLEN && t >= SHRINK_TO - FALL_AT || t > 40 && f.kind() != Effect.FALLEN || t > 2 && k.action() != COLUMN) {
                it.remove();
                continue;
            }
            if (t < 0) continue;
            Vec3 foot = f.from(), way = UP;
            double high, thick;
            if (f.kind() == Effect.COLUMN) {
                double age = t + DRIVE_AT, grown = ease((age - GROW_FROM) / (GROW_TO - GROW_FROM));
                // Quem esta em cima manda: a coluna acaba sempre nos pes dele.
                Vec3 rider = actor.getPosition(partial).subtract(foot);
                high = rider.horizontalDistance() < 2 && t > 3 ? Math.max(1.2, rider.y - .02) : Math.max(1.2, f.to().x * grown);
                // Ele engorda num tranco e so depois estica.
                thick = 1 + 9 * pop((t - 1) / 7);
            } else {
                Vec3 flat = f.kind() == Effect.TOPPLE ? f.to() : f.to().subtract(foot);
                high = flat.length();
                thick = 10;
                double w = Math.PI / 2;
                if (f.kind() == Effect.TOPPLE) {
                    Vec3 rider = actor.getPosition(partial).subtract(foot);
                    double along = rider.dot(flat.normalize());
                    w = Math.hypot(along, rider.y) > high * .6 && rider.y > -1 ? Math.clamp(Math.atan2(along, Math.max(0, rider.y)), 0, Math.PI / 2) : lean(t);
                }
                way = flat.normalize().scale(Math.sin(w)).add(0, Math.cos(w), 0);
                if (f.kind() == Effect.TOPPLE) foot = foot.add(0, .35 * Math.sin(w), 0);
                else {
                    double shrink = ease((t - 4) / (SHRINK_TO - FALL_AT - 4));
                    Vec3 hand = chest(actor, partial);
                    Vec3 tail = foot.add(0, .35 + .25 * Math.max(0, 1 - t / 2), 0), tip = tail.add(way.scale(high));
                    tail = tail.lerp(hand, shrink);
                    tip = tip.lerp(hand.add(way.scale(.5)), shrink);
                    high = tail.distanceTo(tip);
                    foot = tail;
                    thick = 1 + 9 * (1 - shrink);
                }
            }
            double deep = f.kind() == Effect.COLUMN ? 1.2 : f.kind() == Effect.TOPPLE ? .8 : 0;
            Vec3 middle = foot.add(way.scale((high - deep) / 2));
            pose.pushPose();
            pose.translate(middle.x, middle.y, middle.z);
            pose.mulPose(along(way));
            pose.scale((float) thick, (float) thick, (float) thick);
            BastaoModel.staff(pose, buffers, light(foot.add(way.scale(high)).add(0, .6, 0)), (high + deep) * 16 / thick, 0, 0xffffffff, .05);
            pose.popPose();
        }
    }

    // ---------------------------------------------------------------- escudo e obra

    private static void plates(double now, float partial) {
        for (var it = PLATED.entrySet().iterator(); it.hasNext(); ) {
            var plate = it.next().getValue();
            Fx f = plate.f;
            if (now > f.start() + f.duration() || now < f.start() - 20) {
                it.remove();
                continue;
            }
            if (!(level.getEntity(f.actor()) instanceof LivingEntity e) || !e.isAlive()) continue;
            boolean own = e == MC.player && SkillEffects.firstPerson();
            Vec3 o = e.getPosition(partial);
            BlockState s = Block.stateById(f.block());
            int l = light(o.add(0, 1, 0));
            double up = pop((now - plate.born) / 7), fade = span(f.start() + f.duration() - now, 0, 8);
            for (int i = 0; i < f.n(); i++) {
                double w = slot(i, now), r = (own ? 1.45 : e.getBbWidth() * .5 + .85) * (.4 + .6 * up) + .05 * Math.sin(now * .13 + i);
                Vec3 at = o.add(polar(w, r, (own ? .42 : e.getBbHeight() * .5) * up + .12 * Math.sin(now * .17 + i * 1.7)));
                block(s, at, .64 * fade, .84 * fade, .26 * fade, new Quaternionf().rotationY((float) (Math.PI / 2 - w)).rotateZ((float) (.12 * Math.sin(now * .1 + i))), l);
            }
        }
    }

    static double slot(int i, double now) { return now * .075 + i * Math.TAU / 6; }

    static Fx shield(Entity e) {
        var plate = PLATED.get(e.getId());
        return plate == null ? null : plate.f;
    }

    /** A obra sobe do chao ja montada, de baixo para cima, e volta para ele. Os blocos de verdade entram no lugar quando ela para. */
    private static void rise(Work w, double t) {
        if (t < 0 || w.cells().isEmpty()) return;
        Set<BlockPos> all = new HashSet<>(w.cells());
        double x = 0, z = 0;
        int base = Integer.MAX_VALUE;
        for (var c : w.cells()) {
            x += c.getX();
            z += c.getZ();
            base = Math.min(base, c.getY());
        }
        x /= w.cells().size();
        z /= w.cells().size();
        int light = light(new Vec3(x + .5, base + w.high() + .5, z + .5));
        boolean tower = w.high() > WALL_HIGH;
        // O corpo chega na tela um pouco depois do bloco: o topo espera os pes de quem sobe, senao ele entra na camera.
        double wait = 0;
        if (tower && !w.down() && t < w.ticks() + 6) for (var rider : level.players()) {
            Vec3 at = rider.getPosition(MC.getTimer().getGameTimeDeltaPartialTick(false));
            if (Math.abs(at.x - x - .5) > 1.6 || Math.abs(at.z - z - .5) > 1.6) continue;
            double top = base + w.high() * Math.min(1, t / w.ticks());
            if (at.y < top && at.y > top - 3) wait = Math.max(wait, top - at.y + .02);
        }
        for (int i = 0; i < w.cells().size(); i++) {
            var c = w.cells().get(i);
            boolean hidden = true;
            for (var d : Direction.values()) if (!all.contains(c.relative(d))) { hidden = false; break; }
            if (hidden) continue;
            BlockState s = Block.stateById(w.blocks()[i]);
            double late = tower ? 0 : Math.hypot(c.getX() - x, c.getZ() - z) * .45, k = tower ? Math.min(1, t / w.ticks()) : pop((t - late) / Math.max(1, w.ticks() - late)), y;
            if (w.down()) y = -(w.high() + .5) * Math.pow(Math.clamp((t - chance(7, i) * 1.5) / w.ticks(), 0, 1), 2);
            else {
                if (t >= w.ticks() && (t > w.ticks() + 6 || !level.getBlockState(c).isAir())) continue;
                y = w.high() * (k - 1) - wait;
            }
            if (c.getY() + y < base - 1.1) continue;
            pose.pushPose();
            pose.translate(c.getX(), c.getY() + y, c.getZ());
            MC.getBlockRenderer().renderSingleBlock(s, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }

    /** Quem levou a estaca desperta esta enterrado ate o peito. */
    private static void lower(RenderLivingEvent.Pre<?, ?> event) {
        lowered = false;
        if (SUNK.isEmpty() || MC.level == null || event.isCanceled()) return;
        var f = SUNK.get(event.getEntity().getId());
        if (f == null) return;
        double t = MC.level.getGameTime() + (double) event.getPartialTick() - f.start(), down = pop(t / 2.5) * (1 - span(t, f.duration() - .5, f.duration() + .8));
        if (down <= 0 || t < 0) return;
        event.getPoseStack().pushPose();
        event.getPoseStack().translate(0, -down * event.getEntity().getBbHeight() * .68, 0);
        lowered = true;
    }
}
