package fightingarts.client;

import fightingarts.CombatFeedback;
import fightingarts.CombatPresentationConfig;
import fightingarts.CombatSounds;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The last enemy of a fight falls slowly. Only the picture of the one who struck slows down: the falling body, the own
 * pose and the effects. The game goes on at its own pace, the player keeps every control, and nobody else sees it.
 */
public final class FinalBlow {
    private static final Minecraft MC = Minecraft.getInstance();
    /** Ticks of slow motion, how slow, and how long the picture needs to catch up. All of it ends within one second. */
    private static final double SLOW = 7, RATE = .22, CATCH_UP = 6;
    /** A dead body leaves the world after twenty ticks. */
    private static final double GONE = 19;
    /** A fighter who steps into the blow would stand inside the slow body. It keeps this distance, in blocks. */
    private static final double ROOM = 2.9, ROOM_TICKS = 3;

    private static UUID body;
    private static double zero, slowFrom = Double.NaN, slow, end;
    private static final List<Vec3> PATH = new ArrayList<>();
    private static long first;
    private static Vec3 way = Vec3.ZERO;
    private static double near;

    private FinalBlow() {}

    static void clear() {
        body = null;
        slowFrom = Double.NaN;
        PATH.clear();
    }

    private static double time() { return MC.level.getGameTime() + (double) MC.getTimer().getGameTimeDeltaPartialTick(false); }

    static void begin(CombatFeedback.Cue cue) {
        if (MC.level == null || MC.player == null || cue.target() == null || !CombatPresentationConfig.FINAL_BLOW.get()
                || CombatFeedbackClient.cameraScale() == 0) return;
        clear();
        body = cue.target();
        zero = time();
        first = MC.level.getGameTime();
        way = cue.direction().multiply(1, 0, 1).normalize();
        near = -1;
        tick();
    }

    /** Once for every picture of the world. The slow motion waits for the end of an impact frame. */
    static void update(boolean frameWaits) {
        if (body == null) return;
        if (MC.level == null || MC.player == null || !MC.player.isAlive()) {
            clear();
            return;
        }
        double now = time();
        if (Double.isNaN(slowFrom)) {
            if (frameWaits) {
                if (now - zero > GONE) clear();
                return;
            }
            slowFrom = now;
            double room = zero + GONE - now;
            slow = Math.min(SLOW, room * .5);
            end = Math.min(now + slow + CATCH_UP, zero + GONE);
            if (slow < 2) {
                clear();
                return;
            }
            Vec3 at = MC.player.getEyePosition();
            MC.level.playLocalSound(at.x, at.y, at.z, CombatSounds.FINAL.get(), SoundSource.PLAYERS, .9f, 1, false);
            // In towards it, a little low, and out again with the time.
            CombatCamera.hold(new CombatCamera.Hold(0, end - now, 2.2, CATCH_UP, new CombatCamera.Push(0, -1.2, 1.6, -11, -.75, .10, -.12)), now);
            ComboHud.finish();
        }
        if (now >= end) clear();
    }

    /** After every tick: where the body is now. Its path is drawn later and slower. */
    static void tick() {
        if (body == null || MC.level == null || MC.isPaused()) return;
        Entity fallen = fallen();
        if (PATH.isEmpty()) {
            if (fallen == null) return;
            PATH.add(new Vec3(fallen.xo, fallen.yo, fallen.zo));
        }
        PATH.add(fallen == null ? PATH.getLast() : fallen.position());
    }

    private static Entity fallen() {
        for (Entity entity : MC.level.entitiesForRendering()) if (entity.getUUID().equals(body)) return entity;
        return null;
    }

    /** The time that the slow part of the picture shows. Always the same as the given one outside of a slow motion. */
    static double shown(double now) {
        if (body == null || Double.isNaN(slowFrom) || now < zero || now >= end) return now;
        double rested = zero, turn = slowFrom + slow, slowest = rested + slow * RATE;
        if (now < turn) return rested + Math.max(0, now - slowFrom) * RATE;
        double k = (now - turn) / (end - turn);
        // Leaves with the slow pace and arrives with the true one.
        double span = end - turn, rise = end - slowest;
        double a = RATE * span, b = span;
        double h = k * k * (3 - 2 * k) * rise + k * (1 - k) * (1 - k) * a - k * k * (1 - k) * b;
        return Math.min(now, slowest + h);
    }

    /** The light of the blow slows down only half as much, or it would hide the body that falls. */
    static double light(double now) { return (now + shown(now)) / 2; }

    /** Whether the pose of the own fighter belongs to the blow that is shown, and not to one that came after it. */
    static boolean holds(double start) { return body != null && start <= zero + 1; }

    private static boolean is(Entity entity) { return body != null && !Double.isNaN(slowFrom) && entity.getUUID().equals(body); }

    /** How far from its true place the falling body is drawn, or null when it is not this one. */
    static Vec3 shift(Entity entity, float partial) {
        if (!is(entity) || PATH.isEmpty()) return null;
        // A tick that runs is drawn between the last place and this one, as the game does it.
        double back = Math.clamp(shown(time()) - first, 0, PATH.size() - 1.001);
        int i = (int) back;
        Vec3 seen = PATH.get(i).lerp(PATH.get(Math.min(i + 1, PATH.size() - 1)), back - i);
        Vec3 eye = MC.player.getPosition(partial);
        double along = seen.subtract(eye).multiply(1, 0, 1).dot(way);
        if (near < 0) near = Math.min(ROOM, along);
        double k = Math.clamp((time() - slowFrom) / ROOM_TICKS, 0, 1);
        double least = near + (ROOM - near) * k * (2 - k);
        // Home again together with the time. The true body is usually further away by then.
        double late = Math.clamp((end - time()) / CATCH_UP, 0, 1);
        if (along < least) seen = seen.add(way.scale((least - along) * late));
        Vec3 off = seen.subtract(entity.getPosition(partial));
        return off.lengthSqr() > 64 ? Vec3.ZERO : off;
    }

    /** The partial tick with which a dying body tips over. */
    public static float falling(LivingEntity entity, float partial) {
        if (!is(entity)) return partial;
        double now = time(), late = now - shown(now);
        return (float) Math.max(1 - entity.deathTime, partial - late);
    }
}
