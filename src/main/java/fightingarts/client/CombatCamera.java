package fightingarts.client;

import fightingarts.CombatFeedback;
import fightingarts.CombatFeedback.Kind;
import fightingarts.StyleId;
import fightingarts.StyleState;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * The camera goes along with every blow: to the side of a cut, down with a slam, forward with a thrust, back with a
 * shot, and then softly home. Nothing here shakes. Each move is a short push with a known shape, so the picture is the
 * same at every frame rate. Only the view moves, the aim stays where the player holds it.
 */
public final class CombatCamera {
    private static final Minecraft MC = Minecraft.getInstance();
    /** Rotation in first person, where the whole world turns and the crosshair has to stay useful. */
    private static final double EYES = .85;
    /** How far all of it goes. The view and the distance have their own measure. */
    private static final double GAIN = 1.25;
    /** A skill that is this late is not worth a push any more, in ticks. */
    private static final double LATE = 3;

    /** Degrees to the right, down, to the left shoulder and of view; then blocks back, to the right and up. */
    record Push(double yaw, double pitch, double roll, double fov, double back, double side, double rise) {
        static final Push NONE = new Push(0, 0, 0, 0, 0, 0, 0);

        Push plus(Push o, double k) {
            return new Push(yaw + o.yaw * k, pitch + o.pitch * k, roll + o.roll * k, fov + o.fov * k, back + o.back * k, side + o.side * k, rise + o.rise * k);
        }

        Push times(double k) { return NONE.plus(this, k); }
    }

    /** One push: when it starts, how fast it comes and how slowly it goes, all in ticks. */
    record Beat(double at, double attack, double fall, Push push) {
        /** 0, quickly up to 1, softly back to 0. */
        double shape(double t) {
            if (t <= 0) return 0;
            double top = attack * Math.log(1 + fall / attack);
            return wave(t) / wave(top);
        }

        private double wave(double t) { return (1 - Math.exp(-t / attack)) * Math.exp(-t / fall); }

        boolean over(double t) { return t > attack + fall * 6; }
    }

    /** Something that lasts: a spin, a run, a long breath before the blow. */
    record Hold(double from, double to, double in, double out, Push push) {
        double shape(double t) { return Math.min(ease((t - from) / in), ease((to - t) / out)); }
    }

    private static final class Playing {
        final Beat beat;
        final double start;

        Playing(Beat beat, double start) {
            this.beat = beat;
            this.start = start;
        }
    }

    private static final class Lasting {
        final Hold hold;
        /** Game time of its zero, and when the skill was left, in the time of this camera. */
        final double zero;
        double left = Double.POSITIVE_INFINITY;

        Lasting(Hold hold, double zero) {
            this.hold = hold;
            this.zero = zero;
        }
    }

    private record Waiting(Beat beat, double due, boolean skill) {}

    private static final List<Playing> PLAYING = new ArrayList<>();
    private static final List<Lasting> LASTING = new ArrayList<>();
    private static final List<Waiting> WAITING = new ArrayList<>();
    private static ClientLevel world;
    private static CameraMoves.Act act = CameraMoves.Act.NONE;
    /** The clock of the camera rests with the picture during an impact frame. */
    private static double clock, before = Double.NaN, touched = -99, touch;
    private static boolean rested;
    private static Push now = Push.NONE;

    private CombatCamera() {}

    static double ease(double t) {
        double u = Math.clamp(t, 0, 1);
        return u * u * (3 - 2 * u);
    }

    private static double time() { return MC.level.getGameTime() + (double) MC.getTimer().getGameTimeDeltaPartialTick(false); }

    static void clear() {
        PLAYING.clear();
        LASTING.clear();
        WAITING.clear();
        act = CameraMoves.Act.NONE;
        now = Push.NONE;
        before = Double.NaN;
        touched = -99;
    }

    /** The picture stands still. */
    static void rest() { rested = true; }

    /** Once for every picture of the world, before the camera is placed. */
    static void update(boolean frameWaits) {
        if (world != MC.level) {
            world = MC.level;
            clear();
        }
        if (world == null || MC.player == null) return;
        double time = time(), passed = Double.isNaN(before) ? 0 : Math.clamp(time - before, 0, 12);
        before = time;
        if (rested) passed = Math.min(passed, .4);
        rested = false;
        clock += passed;
        double step = passed;
        follow(time);
        // What happened while the picture stood still starts when it goes on.
        if (!frameWaits) WAITING.removeIf(w -> {
            if (w.due > time) return false;
            double late = Math.min(time - w.due, step);
            PLAYING.add(new Playing(w.beat, clock - late));
            return true;
        });
        Push sum = Push.NONE;
        for (var it = PLAYING.iterator(); it.hasNext(); ) {
            var p = it.next();
            double t = clock - p.start;
            if (p.beat.over(t)) it.remove();
            else sum = sum.plus(p.beat.push, p.beat.shape(t));
        }
        for (var it = LASTING.iterator(); it.hasNext(); ) {
            var l = it.next();
            double t = time - l.zero, rest = 1 - ease((clock - l.left) / l.hold.out);
            if (t >= l.hold.to || rest <= 0) it.remove();
            else sum = sum.plus(l.hold.push, Math.max(0, l.hold.shape(t)) * rest);
        }
        now = new Push(soft(sum.yaw * GAIN, 5), soft(sum.pitch * GAIN, 6), soft(sum.roll * GAIN, 5), soft(sum.fov, 15), soft(sum.back, 1.7), soft(sum.side * GAIN, .6), soft(sum.rise * GAIN, .6));
    }

    /** Many pushes at once lean against a limit instead of adding up. */
    private static double soft(double v, double limit) { return limit * Math.tanh(v / limit); }

    static void play(Beat beat, double due) { WAITING.add(new Waiting(beat, due, false)); }

    static void hold(Hold hold, double zero) { LASTING.add(new Lasting(hold, zero)); }

    /** Starts what belongs to the skill that runs now and drops what the last one did not get to. */
    private static void follow(double time) {
        var next = CameraMoves.local();
        if (next.same(act)) return;
        act = next;
        WAITING.removeIf(w -> w.skill);
        for (var l : LASTING) l.left = Math.min(l.left, clock);
        if (next.key() == 0) return;
        var plan = CameraMoves.plan(next);
        for (Beat beat : plan.beats()) if (next.start() + beat.at > time - LATE) WAITING.add(new Waiting(beat, next.start() + beat.at, true));
        for (Hold hold : plan.holds()) LASTING.add(new Lasting(hold, next.start()));
    }

    /** An ordinary blow of the own fighter begins. */
    static void swing(StyleState old, StyleState s) {
        if (MC.level == null || MC.player == null || !s.playerId().equals(MC.player.getUUID()) || s.combo() == 0 || !s.phase().equals("ACTIVE")
                || old != null && old.comboStart() == s.comboStart()) return;
        for (Beat beat : CameraMoves.swing(s)) play(beat, s.comboStart() + beat.at);
    }

    /** The blow lands. One blow on many enemies is one push. */
    static void contact(CombatFeedback.Cue cue) {
        double time = time(), force = switch (cue.kind()) {
            case COUNTER -> 1.25;
            case HEAVY -> .8 + .35 * CombatContactWorld.strength(cue);
            case CONTACT -> .35 + .5 * CombatContactWorld.strength(cue);
            default -> 0;
        };
        if (force == 0 || time - touched < 1.5 && force <= touch * 1.2) return;
        touched = time;
        touch = force;
        boolean heavy = cue.kind() != Kind.CONTACT;
        Vec3 d = cue.direction();
        double side = across(d);
        play(new Beat(0, heavy ? .45 : .35, heavy ? 2.6 : 1.5,
                new Push(.55 * side, .30 - 1.1 * d.y, -.45 * side, -1.9, -.13, 0, 0).times(force)), time);
        if (cue.kind() == Kind.COUNTER) play(new Beat(0, .6, 4, new Push(0, 0, 0, -3, -.25, 0, 0)), time);
    }

    /** The guard holds or answers. */
    static void guard(CombatFeedback.Cue cue, boolean own) {
        double time = time(), side = across(cue.direction());
        if (cue.kind() == Kind.PARRY && own) {
            play(new Beat(0, .4, 3.2, new Push(1.2 * side, -.7, -1.5 * side, -4.5, -.38, 0, 0)), time);
        } else {
            double k = cue.kind() == Kind.PARRY ? 1.5 : .8;
            play(new Beat(0, .4, 2.4, new Push(.9 * side, own ? -.9 : -1.3, -1.1 * side, 1.6, .22, 0, .03).times(k)), time);
        }
    }

    /** A blow that hits the own fighter throws the head to where it goes. */
    static void struck(CombatFeedback.Cue cue, double strength) {
        double side = across(cue.direction()), ahead = along(cue.direction());
        play(new Beat(0, .4, 2.2 + 1.6 * strength, new Push(2.4 * side, -1.9 * ahead, -2.2 * side, 2.2, .10, 0, 0).times(.45 + .75 * strength)), time());
    }

    /** The greatest blows, right after their impact frame. */
    static void frame(CombatFeedback.Cue cue) {
        for (Beat beat : CameraMoves.frame(cue, across(cue.direction()))) play(beat, time() + beat.at);
    }

    /** The body meets a wall: a knock that goes into the wall. */
    static void wall(CombatFeedback.Cue cue, boolean victim) {
        double k = Math.clamp(cue.value() * 1.7, .4, 1.1) * (victim ? 1.5 : 1), side = across(cue.direction().scale(-1));
        play(new Beat(0, .4, 3.4, new Push(1.1 * side, .9, -1.2 * side, -1.6, -.12, 0, -.06).times(k)), time());
    }

    static void dash(CombatFeedback.Cue cue) {
        double side = across(cue.direction()), ahead = along(cue.direction());
        play(new Beat(0, .9, 3.2, new Push(.4 * side, .5 * ahead, -2.0 * side, 6, .42, -.26 * side, -.05)), time());
    }

    /** -1 for something that goes to the left of the view, 1 to the right. */
    static double across(Vec3 way) {
        var camera = MC.gameRenderer.getMainCamera();
        return Math.clamp(-way.dot(new Vec3(camera.getLeftVector())), -1, 1);
    }

    private static double along(Vec3 way) { return Math.clamp(way.dot(new Vec3(MC.gameRenderer.getMainCamera().getLookVector())), -1, 1); }

    // ---------------------------------------------------------------- the picture

    private static boolean still() { return now == Push.NONE || MC.getCameraEntity() != MC.player; }

    static void angles(ViewportEvent.ComputeCameraAngles event) {
        if (still()) return;
        var type = MC.options.getCameraType();
        double k = CombatFeedbackClient.cameraScale() * MC.options.damageTiltStrength().get() * (type.isFirstPerson() ? EYES : 1);
        if (k == 0) return;
        // Seen from the front, left and right change places.
        double side = type == CameraType.THIRD_PERSON_FRONT ? -1 : 1;
        event.setYaw(event.getYaw() + (float) (now.yaw * k * side));
        event.setPitch(Mth.clamp(event.getPitch() + (float) (now.pitch * k), -90, 90));
        event.setRoll(event.getRoll() + (float) (now.roll * k * side));
    }

    static void fov(ViewportEvent.ComputeFov event) {
        if (still() || !event.usedConfiguredFov()) return;
        event.setFOV(event.getFOV() + now.fov * CombatFeedbackClient.cameraScale() * MC.options.fovEffectScale().get());
    }

    /** Where the camera behind the player moves to: blocks back, to the right and up. Null when it stays. */
    public static double[] shift() {
        if (still() || MC.options.getCameraType().isFirstPerson()) return null;
        double k = CombatFeedbackClient.cameraScale();
        if (k == 0 || Math.abs(now.back) + Math.abs(now.side) + Math.abs(now.rise) < 1e-3) return null;
        double side = MC.options.getCameraType() == CameraType.THIRD_PERSON_FRONT ? -1 : 1;
        return new double[]{now.back * k, now.side * k * side, now.rise * k};
    }

    /** What the camera does now, for the tests: yaw, pitch, roll, view, back, side and rise. */
    public static double[] reading() { return new double[]{now.yaw, now.pitch, now.roll, now.fov, now.back, now.side, now.rise}; }

    static StyleId style() { return act.style(); }
}
