package fightingarts.client;

import fightingarts.Bodies;
import fightingarts.CombatFeedback;
import fightingarts.CombatPresentationConfig;
import fightingarts.CombatSounds;
import fightingarts.client.fx.CombatFx;
import fightingarts.client.fx.Cell;
import fightingarts.client.fx.Pen;
import fightingarts.client.fx.Ramp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Quaternionf;

/** What a blow does to the one it hits: the body gives a little, and a wall behind it cracks. Only pictures and sounds. */
final class BodyJuice {
    private static final Minecraft MC = Minecraft.getInstance();
    /** Ticks until the body has its shape again. */
    private static final double LIFE = 8;
    private static final int CRACK_TICKS = 50;

    /** @param turn where the blow went, as an angle around the body */
    private record Dent(double start, float turn, double force) {}

    private record Crack(int id, BlockPos pos, int stage, long born) {}

    private static final Map<UUID, Dent> DENTS = new HashMap<>();
    private static final List<Crack> CRACKS = new ArrayList<>();
    private static int cracks;
    private static boolean bent;

    private BodyJuice() {}

    static void install() {
        // After the lean of a slide, so that the body is pressed in its own axes.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, BodyJuice::press);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, BodyJuice::release);
    }

    static void clear() {
        DENTS.clear();
        CRACKS.clear();
    }

    private static double time() { return MC.level.getGameTime() + (double) MC.getTimer().getGameTimeDeltaPartialTick(false); }

    // ---------------------------------------------------------------- the body

    static void dent(CombatFeedback.Cue cue) {
        if (cue.target() == null || !CombatPresentationConfig.BODY_SQUASH.get()) return;
        double force = switch (cue.kind()) {
            case CONTACT -> .045 + .03 * CombatContactWorld.strength(cue);
            case HEAVY, COUNTER -> .095;
            case WALL -> .12;
            default -> 0;
        };
        if (force == 0) return;
        double now = time();
        var old = DENTS.get(cue.target());
        // Many small blows in a row do not shake the body, the one that is running ends first.
        if (old != null && now - old.start < 2.5 && force <= old.force * 1.1) return;
        if (DENTS.size() > 64) DENTS.clear();
        DENTS.put(cue.target(), new Dent(now, (float) Math.atan2(cue.direction().x, cue.direction().z), force));
    }

    /** 1 is pressed, below 0 is stretched: in at once, out past its shape a little, and home. */
    static double wave(double t) {
        if (t < 0 || t >= LIFE) return 0;
        return t < .8 ? t / .8 : Math.cos((t - .8) * 1.15) * Math.exp(-(t - .8) * .52);
    }

    private static void press(RenderLivingEvent.Pre<?, ?> event) {
        bent = false;
        if (DENTS.isEmpty() || MC.level == null) return;
        LivingEntity body = event.getEntity();
        var dent = DENTS.get(body.getUUID());
        if (dent == null) return;
        // The body holds still during an impact frame, and gives when it is let go.
        double t = ImpactFrames.shown(time()) - dent.start, k = wave(t) * dent.force;
        if (t >= LIFE) {
            DENTS.remove(body.getUUID());
            return;
        }
        if (Math.abs(k) < .002 || event.isCanceled()) return;
        if (Bodies.unshaken(body) || body.getBbWidth() > 2) k *= .4;
        bent = true;
        var pose = event.getPoseStack();
        pose.pushPose();
        pose.mulPose(new Quaternionf().rotationY(dent.turn));
        // Flat along the blow, a little wider and higher across it. The feet stay on the floor.
        pose.scale((float) (1 + k * .55), (float) (1 + k * .30), (float) (1 - k));
        pose.mulPose(new Quaternionf().rotationY(-dent.turn));
    }

    private static void release(RenderLivingEvent.Post<?, ?> event) {
        if (!bent) return;
        bent = false;
        event.getPoseStack().popPose();
    }

    // ---------------------------------------------------------------- the wall

    static void wall(CombatFeedback.Cue cue) {
        var level = MC.level;
        Vec3 at = cue.point(), out = cue.direction();
        double force = Math.clamp((cue.value() - .25) / .5, .25, 1), light = FxStage.light(at.add(out.scale(.4)));
        long seed = cue.sequence();
        dent(cue);
        level.playLocalSound(at.x, at.y, at.z, CombatSounds.WALL.get(), SoundSource.PLAYERS, (float) (.55 + .45 * force), (float) (1.12 - .2 * force), false);
        FxStage.play(at, 26, (p, t) -> crash(p, at.add(out.scale(.03)), out, force, light, t, seed));
        var face = Direction.getNearest(out.x, out.y, out.z);
        BlockPos middle = BlockPos.containing(at.subtract(out.scale(.1)));
        var block = level.getBlockState(middle);
        if (block.isAir()) return;
        level.playLocalSound(at.x, at.y, at.z, block.getSoundType(level, middle, null).getBreakSound(), SoundSource.BLOCKS, .8f, .7f, false);
        if (CombatPresentationConfig.PROFILE.get() == CombatPresentationConfig.Profile.OFF) return;
        var dust = new BlockParticleOption(ParticleTypes.BLOCK, block);
        var random = level.random;
        for (int i = 0; i < 10 + (int) (16 * force); i++)
            level.addParticle(dust, at.x + (1 - Math.abs(out.x)) * (random.nextDouble() - .5) * 1.3, at.y + (random.nextDouble() - .5) * 1.5,
                    at.z + (1 - Math.abs(out.z)) * (random.nextDouble() - .5) * 1.3, out.x * .18 + (random.nextDouble() - .5) * .14, .08 + random.nextDouble() * .16,
                    out.z * .18 + (random.nextDouble() - .5) * .14);
        // The cracks of the game itself, deep in the middle. They heal, because nothing is broken.
        var side = face.getClockWise();
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) {
            int depth = (int) Math.round(3 + 5 * force) - 3 * (Math.abs(x) + Math.abs(y));
            if (depth < 0) continue;
            BlockPos pos = middle.relative(side, x).above(y);
            if (!level.getBlockState(pos).isCollisionShapeFullBlock(level, pos)) continue;
            CRACKS.removeIf(old -> {
                if (!old.pos.equals(pos)) return false;
                level.destroyBlockProgress(old.id, pos, -1);
                return true;
            });
            var crack = new Crack(-770000 - Math.floorMod(cracks++, 4096), pos, depth, level.getGameTime());
            CRACKS.add(crack);
            level.destroyBlockProgress(crack.id, pos, depth);
        }
    }

    /** The cracks close from the edge to the middle. */
    static void tick() {
        if (MC.level == null || CRACKS.isEmpty()) return;
        long now = MC.level.getGameTime();
        CRACKS.removeIf(crack -> {
            long age = now - crack.born;
            int stage = age < CRACK_TICKS / 2 ? crack.stage : crack.stage - (int) ((age - CRACK_TICKS / 2) / 3);
            boolean over = stage < 0 || age < 0 || MC.level.getBlockState(crack.pos).isAir();
            MC.level.destroyBlockProgress(crack.id, crack.pos, over ? -1 : stage);
            return over;
        });
    }

    /** A ring that lies on the wall, dust that rolls along it, and pieces that fall out. */
    private static void crash(Pen p, Vec3 at, Vec3 out, double force, double light, double t, long seed) {
        Vec3 x = Pen.side(out), y = x.cross(out);
        double k = t / 9;
        if (t < 4) {
            p.ink(Ramp.WHITE, 1, Pen.ease(t / 4) * .9).seed(seed);
            p.board(Cell.BURST_BIG, Math.min(7, (int) (t * 1.8)), at.add(out.scale(.25)), .9 + .6 * force, seed % 6);
        }
        if (k < 1) {
            p.ink(Ramp.AIR, 1, Pen.ease(k) * .97).seed(seed);
            p.ring(at, x, y, .35 + (1.3 + 1.1 * force) * Pen.out(k), .20 * (1 - k) + .03);
            p.ink(Ramp.DUSTY, .9, Pen.ease(k)).place(light).seed(seed + 2);
            p.ring(at, x, y, .25 + (.9 + .8 * force) * Pen.out(k), .26 * (1 - k) + .03);
        }
        p.ink(Ramp.DUSTY).place(light);
        int puffs = 7 + (int) (6 * force);
        for (int i = 0; i < puffs; i++) {
            double own = (t - .5 * Pen.chance(seed, i)) / (14 + 9 * Pen.chance(seed, i + 30));
            if (own <= 0 || own >= 1) continue;
            double a = Math.TAU * (i + Pen.chance(seed, i + 60)) / puffs, far = (.35 + (.9 + .7 * force) * Pen.out(own)) * (.7 + .5 * Pen.chance(seed, i + 90));
            Cell c = i % 2 == 0 ? Cell.DUST_0 : Cell.PUFF_1;
            p.board(Pen.Sink.SMOKE, c, Math.min(7, (int) (own * 8)), at.add(x.scale(Math.cos(a) * far)).add(y.scale(Math.sin(a) * far)).add(out.scale(.2 + .55 * Pen.out(own))).add(0, -.25 * own * own, 0),
                    (.28 + .34 * Pen.out(own)) * (.75 + .5 * force), 0);
        }
        CombatFx.bits(p, Pen.Sink.SMOKE, Cell.ROCK, at.add(out.scale(.15)), out.add(0, .35, 0), 1.0, 8 + (int) (10 * force), 1.5 + 1.3 * force, t, 18, .085, 1.5, seed);
    }
}
