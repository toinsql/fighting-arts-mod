package fightingarts.client;

import fightingarts.Boxe;
import fightingarts.Bastao;
import fightingarts.CombatFeedback;
import fightingarts.CombatFeedback.Kind;
import fightingarts.Diable;
import fightingarts.Esgrima;
import fightingarts.Flowery;
import fightingarts.Highwood;
import fightingarts.KungFu;
import fightingarts.MatterAnimationTiming;
import fightingarts.Pistolas;
import fightingarts.Saque;
import fightingarts.StyleId;
import fightingarts.StyleMode;
import fightingarts.Yoyo;
import fightingarts.StyleState;
import fightingarts.Nunchaku;
import fightingarts.Teatro;
import fightingarts.client.CombatCamera.Beat;
import fightingarts.client.CombatCamera.Hold;
import fightingarts.client.CombatCamera.Push;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

/**
 * Which way the camera goes in every blow and skill. A new style only needs its ticks here. Everything is built from a
 * few words: a cut goes to a side, a chop and a slam go down, an uppercut goes up, a thrust goes in, a shot kicks back,
 * a rush leaves the camera behind, and a charge leans in before all of them.
 */
final class CameraMoves {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final int LEFT = -1, RIGHT = 1;

    private CameraMoves() {}

    /** What the own fighter does now. Key 0 is nothing. */
    record Act(StyleId style, int key, int step, long start, boolean awake, boolean fist) {
        static final Act NONE = new Act(StyleId.SANTORYU, 0, 0, 0, false, false);

        boolean same(Act o) { return key == o.key && (key == 0 || style == o.style && start == o.start); }
    }

    record Plan(List<Beat> beats, List<Hold> holds) {}

    private static int hoeKey, kicks;
    private static long hoeStart, kickStart;

    static Act local() {
        var s = StyleClient.local();
        var me = MC.player;
        if (s == null || me == null || !s.phase().equals("ACTIVE")) return Act.NONE;
        boolean awake = s.mode() == StyleMode.AWAKENED;
        return switch (s.style()) {
            case SANTORYU -> {
                var k = SkillHud.local();
                yield k == null || k.skill() <= 0 ? Act.NONE : new Act(s.style(), k.skill(), 0, k.start(), awake, false);
            }
            case ENXADA -> {
                // This one tells what runs, but not since when.
                int key = EnxadaClient.running();
                if (key != hoeKey) hoeStart = MC.level.getGameTime();
                hoeKey = key;
                yield key == 0 ? Act.NONE : new Act(s.style(), key, 0, hoeStart, awake, false);
            }
            case MATERIA -> {
                var k = MatterClient.local();
                yield k == null || k.action() <= 0 ? Act.NONE : new Act(s.style(), k.action(), 0, k.start(), awake, false);
            }
            case KUNGFU -> {
                var k = KungFuClient.state(me);
                yield k == null || k.action() == 0 || k.action() >= KungFu.BASIC ? Act.NONE : new Act(s.style(), k.action(), 0, k.start(), awake, k.fist());
            }
            case HIGHWOOD -> {
                var k = HighwoodClient.state(me);
                yield k == null || k.action() == 0 ? Act.NONE : new Act(s.style(), k.action(), 0, k.start(), awake, k.fan());
            }
            case NUNCHAKU -> {
                var k = NunchakuClient.state(me);
                yield k == null || k.action() == 0 || k.action() == fightingarts.Nunchaku.BASIC ? Act.NONE : new Act(s.style(), k.action(), k.combo(), k.start(), awake, false);
            }
            case BOXE -> {
                var k = BoxeClient.state(me);
                yield k == null || k.action() == 0 || k.action() == fightingarts.Boxe.BASIC ? Act.NONE : new Act(s.style(), k.action(), k.combo(), k.start(), awake, false);
            }
            case PISTOLAS -> {
                var k = PistolasClient.state(me);
                yield k == null || k.action() == 0 || k.action() == fightingarts.Pistolas.BASIC ? Act.NONE : new Act(s.style(), k.action(), k.combo(), k.start(), awake, false);
            }
            case BASTAO -> {
                var k = BastaoClient.state(me);
                yield k == null || k.action() == 0 || k.action() == Bastao.BASIC ? Act.NONE : new Act(s.style(), k.action(), k.combo(), k.start(), awake, false);
            }
            case YOYO -> {
                var k = YoyoClient.state(me);
                yield k == null || k.action() == 0 || k.action() == fightingarts.Yoyo.BASIC ? Act.NONE : new Act(s.style(), k.action(), k.combo(), k.start(), awake, false);
            }
            case ESGRIMA -> {
                var k = EsgrimaClient.state(me);
                yield k == null || k.action() == 0 || k.action() == Esgrima.BASIC ? Act.NONE : new Act(s.style(), k.action(), k.combo(), k.start(), awake, false);
            }
            case SAQUE -> {
                var k = SaqueClient.state(me);
                yield k == null || k.action() == 0 || k.action() == Saque.BASIC ? Act.NONE : new Act(s.style(), k.action(), k.combo(), k.start(), awake, false);
            }
            case TEATRO -> {
                var k = TeatroClient.state(me);
                yield k == null || k.action() == 0 || k.action() == Teatro.BASIC ? Act.NONE : new Act(s.style(), k.action(), k.combo(), k.start(), awake, false);
            }
            case FLOWERY -> {
                var k = FloweryClient.state(me);
                yield k == null || k.action() == 0 || k.action() == Flowery.BASIC ? Act.NONE : new Act(s.style(), k.action(), k.combo(), k.start(), awake, false);
            }
            case DIABLE -> {
                var k = DiableClient.state(me);
                if (k == null || k.action() == 0 || k.action() == Diable.BASIC) yield Act.NONE;
                // Every kick against the air is a push of its own inside the same leap.
                boolean leap = k.action() == Diable.LEAP;
                int kick = leap ? k.combo() : 0;
                if (kick != kicks) kickStart = MC.level.getGameTime();
                kicks = kick;
                yield new Act(s.style(), k.action(), kick, kick > 0 ? kickStart : k.start(), awake, false);
            }
        };
    }

    // ---------------------------------------------------------------- the words

    /** Collects the pushes of one blow or skill. Times are ticks since it began and forces are 1 for an ordinary blow. */
    private static final class Book {
        final List<Beat> beats = new ArrayList<>();
        final List<Hold> holds = new ArrayList<>();

        private Book beat(double at, double attack, double fall, double force, double yaw, double pitch, double roll, double fov, double back, double side, double rise) {
            beats.add(new Beat(at, attack, fall, new Push(yaw, pitch, roll, fov, back, side, rise).times(force)));
            return this;
        }

        /** The camera winds up against the blow for a moment. Only when there is time for it. */
        private void wind(double at, double force, double yaw, double pitch, double back) {
            if (at >= 2) beat(at - 2.4, .9, 1.3, force, yaw, pitch, 0, .6, back, 0, 0);
        }

        Book sweep(double at, int to, double force) {
            wind(at, force, -.8 * to, 0, .05);
            return beat(at, .8, 2.9 + force, force, 2.1 * to, .15, -1.7 * to, -1.1, -.05, .10 * to, 0);
        }

        Book chop(double at, double force) {
            wind(at, force, 0, -.9, .08);
            return beat(at, .7, 3.0 + force, force, 0, 2.2, 0, -1.5, -.12, 0, -.05);
        }

        Book upper(double at, double force) {
            wind(at, force, 0, .7, .05);
            return beat(at, .8, 3.4 + force, force, 0, -2.4, 0, -.8, .12, 0, .12);
        }

        Book thrust(double at, double force) {
            wind(at, force, 0, 0, .12);
            return beat(at, .6, 2.8 + force, force, 0, .35, 0, -2.9, -.30, 0, 0);
        }

        Book slam(double at, double force) {
            beat(at, .45, 2.6 + force, force, 0, 2.7, .5, 2.2, .10, 0, -.13);
            return beat(at + 2.6, 1.1, 2.6, force, 0, -.8, -.2, 0, 0, 0, .04);
        }

        Book shot(double at, double force) { return beat(at, .35, 3.2 + force, force, 0, -1.5, .3, 2.6, .22, 0, 0); }

        Book blast(double at, double force) { return beat(at, .6, 4.5 + force, force, 0, -1.0, 0, 6.5, .60, 0, .05); }

        /** The fighter shoots ahead and the camera catches up. */
        Book rush(double at, double ticks, double force) { return beat(at, 1.0, 1.6 + ticks * .45, force, 0, .3, 0, 7, .62, 0, 0); }

        Book charge(double from, double to, double force) {
            holds.add(new Hold(from, to, Math.max(2, (to - from) * .8), 1.2, new Push(0, .4, 0, -4.5, -.34, 0, 0).times(force)));
            return this;
        }

        /** Takes a step back to show all of it. */
        Book wide(double from, double to, double force) {
            holds.add(new Hold(from, to, 5, 6, new Push(0, .8, 0, 4.5, .85, 0, .18).times(force)));
            return this;
        }

        /** Many blows, one side after the other. */
        Book flurry(double from, double step, int count, double force) {
            for (int i = 0; i < count; i++) {
                int to = i % 2 == 0 ? RIGHT : LEFT;
                beat(from + i * step, .5, Math.min(3, step * .9 + .6), force, 1.3 * to, i % 3 == 0 ? .6 : -.25, -1.3 * to, -.8, -.03, .05 * to, 0);
            }
            return this;
        }

        Plan plan() { return new Plan(List.copyOf(beats), List.copyOf(holds)); }
    }

    private static final int ALWAYS = 100000;

    // ---------------------------------------------------------------- ordinary blows

    static List<Beat> swing(StyleState s) {
        var b = new Book();
        int n = s.combo();
        switch (s.style()) {
            case SANTORYU -> { if (n == 3) b.chop(2.2, 1.2).sweep(2.6, RIGHT, .5); else b.sweep(1.4, n == 1 ? LEFT : RIGHT, 1); }
            case ENXADA -> { if (n == 1) b.sweep(1.8, LEFT, 1.25); else b.chop(.8, 1.35); }
            case MATERIA -> { if (n == 3) b.shot(MatterAnimationTiming.HIT_RELEASE_TICK, 1).thrust(MatterAnimationTiming.HIT_RELEASE_TICK + .5, .5);
                else b.sweep(MatterAnimationTiming.HIT_RELEASE_TICK, n == 1 ? LEFT : RIGHT, .9); }
            case KUNGFU -> {
                var k = KungFuClient.state(MC.player);
                if (k != null && k.fist()) b.thrust(2.6, .8).sweep(2.6, n % 2 == 1 ? LEFT : RIGHT, .35);
                else b.sweep(2.4, n % 2 == 1 ? LEFT : RIGHT, 1);
            }
            case HIGHWOOD -> {}
            case ESGRIMA -> { if (n == 3) b.sweep(1.6, RIGHT, 1.25); else b.thrust(1.2, n == 1 ? .9 : 1.1); }
            case BASTAO -> { if (n == 1) b.sweep(3, LEFT, 1); else if (n == 2) b.sweep(3, RIGHT, 1.05); else b.chop(6, 1.15).slam(6.2, .8); }
            case SAQUE -> { if (n == 1) b.sweep(1.6, RIGHT, 1); else if (n == 2) b.sweep(1.6, RIGHT, .8).upper(1.6, .5); else b.chop(3.4, 1.1).sweep(7, RIGHT, .9); }
            case NUNCHAKU -> { if (n == 3) b.chop(3.8, 1.1); else b.sweep(1.8, n == 1 ? LEFT : RIGHT, .85); }
            case TEATRO -> { if (n == 3) b.thrust(4.6, 1.1).upper(4.6, .4); else b.sweep(2.6, n == 1 ? LEFT : RIGHT, .9); }
            case FLOWERY -> { if (n == 3) b.rush(3, 3, .5).thrust(4.8, 1); else b.sweep(2.6, n == 1 ? LEFT : RIGHT, 1); }
            case BOXE -> { if (n == 1) b.thrust(2.8, .9).sweep(2.8, RIGHT, .3); else if (n == 2) b.sweep(2.8, LEFT, .9).thrust(2.8, .6); else b.upper(4.6, 1.3).sweep(4.6, LEFT, .3); }
            case PISTOLAS -> { if (n == 3) b.shot(3, 1.05); else b.shot(2, .6).beat(2, .5, 3, .6, 0, 0, n == 1 ? -1.2 : 1.2, 0, 0, 0, 0); }
            case YOYO -> { if (n == 3) b.thrust(Yoyo.BLOW_AT[3], 1.15).beat(Yoyo.BACK_AT, .8, 3.5, .8, -1.2, .4, 1.6, 2.2, .16, 0, 0); else b.sweep(Yoyo.BLOW_AT[n], n == 1 ? LEFT : RIGHT, 1); }
            case DIABLE -> { if (n == 1) b.sweep(2.6, LEFT, 1); else if (n == 2) b.sweep(2.6, LEFT, .7).upper(2.6, .8); else b.sweep(4.5, LEFT, 1.5); }
            // A new style starts with this. Give it its own ticks when its blows have theirs.
            default -> { if (n == 3) b.chop(4.5, 1.2); else b.sweep(2.6, n == 1 ? LEFT : RIGHT, 1); }
        }
        return b.beats;
    }

    // ---------------------------------------------------------------- impact frames

    /** The push after the drawings. Down for a slam, out for a burst, in for a straight blow. */
    static List<Beat> frame(CombatFeedback.Cue cue, double side) {
        var b = new Book();
        double force = cue.value() >= 1 ? 1.5 : 1.05;
        if (cue.direction().y < -.7) b.slam(0, force);
        else switch (cue.kind()) {
            case CHOP -> b.slam(0, .9);
            case CHOP_FINISH -> b.slam(0, 1.3);
            case CHARGE -> b.rush(0, 3, .35 * force).thrust(.6, force);
            case DRAGON, CROSS -> b.blast(0, force);
            case ANGEL -> b.shot(0, 1.4);
            case VENDAVAL -> { if (cue.style() == StyleId.HIGHWOOD) b.shot(0, 1.8).blast(0, .7); }
            case SILENCE -> b.thrust(0, 1.5).blast(1.5, .6);
            default -> {}
        }
        if (cue.kind() != Kind.VENDAVAL && Math.abs(side) > .25) b.beat(0, .6, 4, force, 1.2 * side, 0, -1.3 * side, 0, 0, 0, 0);
        return b.beats;
    }

    // ---------------------------------------------------------------- skills

    /** Skills with an impact frame only need what comes before it, the frame brings its own push. */
    static Plan plan(Act a) {
        var b = new Book();
        int w = a.awake() ? 1 : 0;
        switch (a.style()) {
            case SANTORYU -> {
                switch (a.key()) {
                    case 1 -> b.charge(3, 15, 1);
                    case 2 -> { b.chop(3, 1.5); if (a.awake()) b.slam(23, .8); }
                    case 5 -> b.wide(0, ALWAYS, .6);
                    case 7 -> b.charge(12, 39, 1.4).blast(40, 1.4).wide(44, 80, .6);
                    default -> {}
                }
            }
            case ENXADA -> {
                switch (a.key()) {
                    case 1, 4, 7 -> b.wide(0, ALWAYS, .5);
                    case 2 -> b.sweep(3, LEFT, 1.5).chop(3, .5);
                    case 3 -> b.upper(1, .7);
                    case 5 -> b.slam(6, 1).upper(12, .9);
                    case 6 -> b.slam(8, .8);
                    case 10 -> b.wide(0, 24, .7).flurry(4, 5, 4, .45).upper(24, 1.5);
                    default -> {}
                }
            }
            case MATERIA -> {
                switch (a.key()) {
                    case 1 -> { b.shot(4, .9).slam(18, .7); if (a.awake()) b.slam(25, .9); }
                    case 2 -> b.shot(4, .6).thrust(13, .9);
                    case 3 -> b.wide(0, ALWAYS, .8).flurry(4, 10, 10, .5);
                    case 6 -> b.charge(1, 8, .7).sweep(9, RIGHT, 1.7);
                    case 7 -> b.charge(1, 9, .8).shot(5, .7);
                    default -> {}
                }
            }
            case KUNGFU -> {
                switch (a.key()) {
                    case 1 -> b.flurry(3, 4, 50, a.fist() ? .6 : .75).charge(0, ALWAYS, .5);
                    case 2 -> { if (a.fist()) b.charge(0, 3, .5); }
                    case 3 -> { if (a.fist()) b.shot(4, 1); else b.upper(1.5, .5).chop(4, 1); }
                    case 4 -> b.upper(0, .8);
                    case 5 -> b.slam(5, .8);
                    case 6 -> { if (a.fist()) b.flurry(2, 2, 90, .4); else b.charge(0, 24, .6).upper(12, 1); }
                    default -> {}
                }
            }
            case HIGHWOOD -> {
                switch (a.key()) {
                    case Highwood.RELEASE -> b.shot(0, a.fist() ? 1.5 : 1.1);
                    case 5 -> b.upper(17, 1.1);
                    case 7 -> b.charge(20, 59, 1.3);
                    default -> {}
                }
            }
            case ESGRIMA -> {
                switch (a.key()) {
                    case Esgrima.THROW -> b.shot(3, .7);
                    case Esgrima.PIERCE -> b.charge(2, 10, 1);
                    case Esgrima.CUT -> b.sweep(5, LEFT, 1.4);
                    case Esgrima.LEAP -> b.upper(0, .7);
                    case Esgrima.REQUIEM -> b.wide(4, 42, 1).sweep(13, LEFT, 1.1).sweep(22, RIGHT, 1.2);
                    case Esgrima.DIVE_LAND -> b.slam(0, .8);
                    case Esgrima.HUSH -> b.charge(2, Esgrima.HUSH_AT, .9).blast(Esgrima.HUSH_AT, 1);
                    case Esgrima.FINALE -> b.charge(4, Esgrima.FINALE_CLICK, 1.2);
                    default -> {}
                }
            }
            case BASTAO -> {
                switch (a.key()) {
                    case Bastao.POLE -> {
                        b.slam(Bastao.POLE_PLANT, .5);
                        for (int i = 0; i < Bastao.POLE_AT[w].length - 1; i++) b.sweep(Bastao.POLE_AT[w][i], LEFT, .8 + .15 * i);
                        b.charge(Bastao.POLE_AT[w][Bastao.POLE_AT[w].length - 2] + 1, Bastao.POLE_AT[w][Bastao.POLE_AT[w].length - 1], .7);
                    }
                    case Bastao.SKIP -> b.shot(Bastao.SKIP_AT, .7);
                    case Bastao.CATCH -> { if (a.step() > 0) b.charge(1, Bastao.CRUSH_AT, .7); else b.thrust(0, .5); }
                    case Bastao.PILE -> { b.upper(Bastao.PILE_JUMP, .8).charge(Bastao.PILE_TOP - 2, Bastao.PILE_AT, .8); if (a.awake()) b.charge(Bastao.PILE_AT + 4, Bastao.PILE_ERUPT, .9); }
                    case Bastao.LEAP -> b.upper(0, .9);
                    case Bastao.DIVE_LAND -> b.slam(0, 1);
                    case Bastao.QUARRY -> { for (int i = 0; i < 5; i++) b.sweep(Bastao.QUARRY_AT[i], i % 2 == 0 ? LEFT : RIGHT, .8 + .08 * i); b.charge(Bastao.QUARRY_AT[4] + 3, Bastao.QUARRY_AT[5], 1); }
                    case Bastao.BUILD -> {
                        if (a.step() == Bastao.WALL) b.charge(2, Bastao.WALL_AT, .7);
                        else if (a.step() == Bastao.TOWER) b.slam(Bastao.TOWER_AT, .8).wide(Bastao.TOWER_AT, Bastao.TOWER_AT + Bastao.TOWER_HIGH, .8).slam(Bastao.TOWER_AT + Bastao.TOWER_HIGH, .6);
                        else b.slam(Bastao.SHIELD_AT, .7);
                    }
                    case Bastao.COLUMN -> b.charge(4, Bastao.DRIVE_AT, 1).wide(Bastao.GROW_FROM, Bastao.AIM_TO + 6, 1.3).charge(Bastao.AIM_TO, Bastao.FALL_AT, 1.2);
                    default -> {}
                }
            }
            case SAQUE -> {
                switch (a.key()) {
                    case Saque.RUSH -> b.rush(Saque.RUSH_AT, 4, 1).charge(Saque.RUSH_AT + 4, Saque.RUSH_CLICK, .5);
                    case Saque.RETREAT -> {
                        b.sweep(Saque.FRONT_AT, RIGHT, .9).shot(Saque.BACK_AT + 1, .8).sweep(Saque.BEHIND_AT, LEFT, 1.1);
                        if (a.awake()) for (int i = 0; i < Saque.SHAPE_AT.length; i++) b.sweep(Saque.SHAPE_AT[i], i % 2 == 0 ? LEFT : RIGHT, .55 + .15 * i);
                    }
                    case Saque.STOMP -> {
                        b.upper(Saque.UP_AT, 1.1);
                        for (int i = 0; i < (a.awake() ? 3 : 1); i++) b.slam(Saque.STOMP_AT[i], 1 + .25 * i);
                    }
                    case Saque.EXIT -> b.sweep(Saque.EXIT_AT, RIGHT, 1.3);
                    case Saque.ZIGZAG -> b.wide(1, Saque.ZIG_CLICK, .7).flurry(Saque.ZIG_FROM, Saque.ZIG_EVERY, Saque.ZIGS + 1, 1).charge(18, Saque.ZIG_CLICK, .8);
                    case Saque.FANGS -> b.sweep(Saque.FANGS_AT, RIGHT, .9).charge(Saque.FANGS_AT + 2, Saque.BITE_AT, 1);
                    case Saque.LAND -> b.slam(0, .6);
                    default -> {}
                }
            }
            case NUNCHAKU -> {
                switch (a.key()) {
                    case Nunchaku.MILL -> b.flurry(2, Nunchaku.MILL_STEP, 12, .4);
                    case Nunchaku.CYCLONE -> {
                        b.wide(2, Nunchaku.CYCLONE_OUT[w], .8);
                        if (a.awake()) for (int at : Nunchaku.DRAG_AT) b.slam(at, .8);
                        b.blast(Nunchaku.CYCLONE_OUT[w], .7);
                    }
                    case Nunchaku.STOMP -> {
                        b.chop(Nunchaku.STRIKE_AT, .8).slam(Nunchaku.STOMP_AT, 1);
                        if (a.awake()) {
                            for (int at : Nunchaku.ECHO_STOMPS) b.slam(at, .5);
                            b.wide(Nunchaku.STOMP_AT + 2, Nunchaku.FOOT_AT + 12, .8).slam(Nunchaku.FOOT_AT, 1.7);
                        }
                    }
                    case Nunchaku.LEAP -> b.upper(0, .7);
                    case Nunchaku.WORM -> b.slam(Nunchaku.PORTAL_AT, .7).upper(Nunchaku.BITE_AT, .9).wide(Nunchaku.BITE_AT, 27, .5);
                    case Nunchaku.CLONES -> b.charge(0, Nunchaku.VANISH_AT, .5).wide(Nunchaku.VANISH_AT, 17, .5);
                    case Nunchaku.LINK -> {
                        b.wide(4, 78, 1.6).upper(Nunchaku.LINK_JOIN, .9);
                        for (int i = 0; i < 3; i++) b.sweep(Nunchaku.LINK_SWEEP[i], LEFT, 1);
                        b.slam(Nunchaku.LINK_CRASH, 2);
                    }
                    case Nunchaku.DIVE_LAND -> b.slam(0, .8);
                    default -> {}
                }
            }
            case TEATRO -> {
                switch (a.key()) {
                    case Teatro.KICK -> {
                        if (a.awake()) for (int i = 0; i < 3; i++) b.sweep(Teatro.CLONE_AT[i] + 3, i % 2 == 0 ? LEFT : RIGHT, .6);
                        b.charge(0, Teatro.KICK_FROM[w], .6).rush(Teatro.KICK_FROM[w], 7, 1);
                    }
                    case Teatro.DOUBLE -> b.upper(5, .7);
                    case Teatro.WALL -> { for (int i = 0; i <= w * 2; i++) b.slam(6 + Teatro.FALL + i * Teatro.DOMINO, .9 + .15 * i); }
                    case Teatro.LEAP -> b.upper(0, .7);
                    case Teatro.CAST -> b.wide(4, 52, .7).flurry(Teatro.CAST_FROM + 3, Teatro.CAST_STEP, 6, 1);
                    case Teatro.SIGN -> b.thrust(7, .7);
                    case Teatro.STAGE -> { b.wide(10, 80, 1); for (int i = 0; i < 3; i++) b.sweep(Teatro.STAGE_AT[i], i % 2 == 0 ? LEFT : RIGHT, 1.1); }
                    case Teatro.DIVE_LAND -> b.slam(0, .8);
                    case Teatro.CAST_KICK -> b.thrust(3, 1);
                    default -> {}
                }
            }
            case FLOWERY -> {
                switch (a.key()) {
                    case Flowery.JARONA -> { int from = Flowery.TAKEOFF[a.step() == 0 ? 0 : 1]; b.charge(0, from, .8).rush(from, Flowery.FLIGHT, 1.1); }
                    case Flowery.BAMBOO -> { for (int i = 0; i < Flowery.BAMBOO_ROWS; i++) b.beat(Flowery.BAMBOO_AT + i * Flowery.BAMBOO_STEP, .5, 1.8, .7, 0, i % 2 == 0 ? 1.4 : -1.1, i % 2 == 0 ? .6 : -.6, 1, .08, 0, 0); }
                    case Flowery.THORNS -> { if (a.awake()) for (int i = 0; i < Flowery.VINE_HITS; i++) b.upper(8 + i * Flowery.VINE_STEP, .6); else b.slam(Flowery.THORNS_AT, .7).thrust(Flowery.THORNS_AT + 9, .9); }
                    case Flowery.LEAP -> b.upper(0, .8);
                    case Flowery.FRIENDS -> { b.wide(6, 76, .6); for (int i = 0; i < Flowery.FRIEND_AT.length; i++) b.sweep(Flowery.FRIEND_AT[i], i % 2 == 0 ? LEFT : RIGHT, .55); }
                    case Flowery.COPIES -> { b.wide(6, 52, .8); for (int i = 0; i < Flowery.COPY_AT.length; i++) b.sweep(Flowery.COPY_AT[i] + 4, i % 2 == 0 ? LEFT : RIGHT, 1); b.blast(Flowery.FAN_AT, 1); }
                    case Flowery.LAST -> { b.wide(20, 96, 1); for (int i = 0; i < 6; i++) b.sweep(Flowery.LAST_AT[i], i % 2 == 0 ? LEFT : RIGHT, .9 + .12 * i); }
                    case Flowery.DIVE_LAND, Flowery.SKID -> b.slam(0, .7);
                    case Flowery.PLUNGE -> b.charge(4, Flowery.PLUNGE_AT, 1).slam(Flowery.PLUNGE_AT, 1.6);
                    default -> {}
                }
            }
            case DIABLE -> {
                switch (a.key()) {
                    case Diable.MOUTON -> b.sweep(Diable.MOUTON_AT[w][0], LEFT, .9).upper(Diable.MOUTON_AT[w][1], .7).charge(Diable.MOUTON_AT[w][1] + 2, Diable.MOUTON_AT[w][2], .8).thrust(Diable.MOUTON_AT[w][2], 1.2);
                    case Diable.CONCASSE -> b.upper(Diable.CONCASSE_UP, 1.3).charge(Diable.CONCASSE_UP + 3, Diable.CONCASSE_DOWN[w], .5);
                    case Diable.HACHIS -> b.charge(1, Diable.HACHIS_END[w], .6).flurry(Diable.HACHIS_AT, Diable.HACHIS_STEP, Diable.HACHIS_KICKS[w], .7).thrust(Diable.HACHIS_END[w], 1.6);
                    case Diable.LEAP -> b.upper(0, a.step() == 0 ? .7 : .55);
                    case Diable.PARTY -> b.wide(2, Diable.PARTY_END, 1.1).flurry(Diable.PARTY_AT, Diable.PARTY_STEP, Diable.PARTY_KICKS, 1);
                    case Diable.WHEEL -> b.upper(Diable.WHEEL_UP, 1).flurry(Diable.WHEEL_AT, Diable.WHEEL_STEP, Diable.WHEEL_KICKS, .7).charge(19, Diable.GRILL_AT, .7);
                    case Diable.IFRIT -> { for (int i = 0; i < Diable.PASS_AT.length; i++) b.sweep(Diable.PASS_AT[i], i % 2 == 0 ? LEFT : RIGHT, 1.2 + .2 * i); }
                    case Diable.DIVE_LAND -> b.slam(0, .9);
                    default -> {}
                }
            }
            case BOXE -> {
                switch (a.key()) {
                    case Boxe.RISE -> b.slam(1, .5).upper(Boxe.RISE_AT, 1.7).sweep(Boxe.RISE_AT + 4, LEFT, .8).wide(Boxe.RISE_AT, 30, .7);
                    case Boxe.RISE_LAND -> b.slam(0, .7);
                    case Boxe.GATLING -> b.charge(1, Boxe.GATLING_END, .7).flurry(Boxe.GATLING_AT, Boxe.GATLING_STEP, Boxe.GATLING_BLOWS, .8).thrust(Boxe.GATLING_END, 1.5);
                    case Boxe.KNEE -> { b.charge(1, Boxe.KNEE_AT, .7).slam(Boxe.GRAB_AT + 1, .6).upper(Boxe.KNEE_AT, 1.2); if (a.awake()) b.upper(Boxe.KNEE2_AT, 1).charge(Boxe.KNEE2_AT + 3, Boxe.PALM_AT, 1); }
                    case Boxe.DASH -> b.slam(.5, .4).rush(1, 10, 1.1);
                    case Boxe.SMASH -> b.thrust(Boxe.SMASH_AT, 1.2);
                    case Boxe.GAZELLE -> b.upper(1, .6).sweep(Boxe.GAZELLE_AT, LEFT, 1.5);
                    case Boxe.HADOUKEN -> b.charge(2, Boxe.WAVE_AT, 1.2);
                    case Boxe.QUAKE -> b.charge(1, Boxe.CRACK_AT, 1.1).sweep(4, RIGHT, .5);
                    case Boxe.PHOENIX -> b.slam(5, .6).wide(8, 64, 1.2).upper(Boxe.WINGS_AT, 1.1).upper(44, .9).slam(Boxe.FALL_AT + 1, .8);
                    default -> {}
                }
            }
            case PISTOLAS -> {
                switch (a.key()) {
                    case Pistolas.SHOT -> { if (a.awake()) b.charge(1, Pistolas.BEAM_FROM, 1).shot(Pistolas.BEAM_FROM, 1.5).charge(Pistolas.BEAM_FROM + 2, Pistolas.BEAM_END, .5); else b.charge(1, Pistolas.SHOT_AT, .8); }
                    case Pistolas.RICOCHET -> { b.sweep(5, LEFT, .9); if (a.awake()) b.sweep(10, RIGHT, .9).upper(15, .7); }
                    case Pistolas.ANSWER -> { if (a.awake()) for (int i = 0; i < Pistolas.COINS; i++) b.upper(Pistolas.COIN_AT[i], .55 + .15 * i); else b.shot(Pistolas.ANSWER_AT, .9).sweep(Pistolas.ANSWER_AT + 2, RIGHT, .7); }
                    case Pistolas.UZI -> { for (int t = Pistolas.UZI_FROM, i = 0; t <= Pistolas.UZI_TO; t += 2, i++) b.beat(t, .3, 1.5, .28 + .05 * w, (i % 3 - 1) * .8, -.7, i % 2 == 0 ? .7 : -.7, .5, .05, 0, 0); }
                    case Pistolas.COOL -> { if (a.awake()) b.blast(Pistolas.STEAM_AT, .8); }
                    case Pistolas.RECOIL -> b.shot(Pistolas.RECOIL_AT, 1.3).blast(Pistolas.RECOIL_AT, .5);
                    case Pistolas.LAND -> b.slam(0, .6);
                    case Pistolas.PERFECT -> b.thrust(1, .6);
                    case Pistolas.VIPERS -> { for (int i = 0; i < 6; i++) b.shot(Pistolas.VIPER_AT[i], .55 + .08 * i).beat(Pistolas.VIPER_AT[i], .5, 3, .6, i % 2 == 0 ? 1 : -1, 0, i % 2 == 0 ? -1.3 : 1.3, 0, 0, 0, 0); b.charge(28, Pistolas.BURST_AT, .5); }
                    case Pistolas.BROOD -> b.charge(1, Pistolas.BROOD_AT, 1.1).charge(Pistolas.BROOD_AT + 12, Pistolas.SQUEEZE_AT, .5).thrust(Pistolas.SQUEEZE_AT, .9);
                    case Pistolas.BOIUNA -> b.slam(1, .5).upper(7, .8).wide(Pistolas.RISE_AT, Pistolas.CHARGE_AT + 4, 1.1).charge(Pistolas.CHARGE_AT + 4, Pistolas.CANNON_AT, 1.4);
                    default -> {}
                }
            }
            case YOYO -> {
                switch (a.key()) {
                    case Yoyo.SLEEP -> b.charge(2, Yoyo.SLEEP_TICKS, .45);
                    case Yoyo.RETURN -> b.beat(Yoyo.RETURN_AT, .8, 4, 1, .8, -.6, 1.2, 2.6, .22, 0, 0);
                    case Yoyo.SHIELD -> { b.charge(1, Yoyo.SHIELD_TO, .6); for (int t = Yoyo.SHIELD_FROM, i = 0; t < Yoyo.SHIELD_TO; t += Yoyo.SHIELD_EVERY, i++) b.beat(t, .6, 3, .32, i % 2 == 0 ? .5 : -.5, 0, i % 2 == 0 ? 1.1 : -1.1, .5, 0, 0, 0); }
                    case Yoyo.GUST -> { if (a.awake()) b.blast(Yoyo.GUST_AT, 1.1).upper(Yoyo.GUST_AT, .7); else b.shot(Yoyo.GUST_AT, 1); }
                    case Yoyo.WALK -> b.chop(3, .8).charge(Yoyo.WALK_FROM, Yoyo.WALK_TO, .5);
                    case Yoyo.UP -> b.upper(Yoyo.UP_AT, a.awake() ? 1.5 : 1.25);
                    case Yoyo.LASSO -> { b.beat(2, 1.2, 3, .6, -1, -.4, 1, 0, .08, 0, 0).thrust(Yoyo.THROW_AT, 1); if (a.awake()) b.charge(1, Yoyo.THROW_AT, .9); }
                    case Yoyo.HELD -> b.charge(0, Yoyo.HELD_TICKS, .6);
                    case Yoyo.HURL -> { if (a.step() == 1) b.beat(Yoyo.HURL_AT, .7, 4, 1.2, 0, -.7, .6, 3.2, .32, 0, 0); else b.sweep(Yoyo.HURL_AT, RIGHT, 1.3).upper(Yoyo.HURL_AT, .5); }
                    case Yoyo.PLANT -> b.sweep(Yoyo.PLANT_AT, RIGHT, .5);
                    case Yoyo.HOOKED -> b.thrust(a.step(), .8);
                    case Yoyo.LEAP -> b.upper(1, .7);
                    case Yoyo.DIVE_LAND -> b.slam(0, 1);
                    case Yoyo.MOON -> {
                        b.upper(Yoyo.MOON_UP - 3, 1).wide(Yoyo.MOON_UP, Yoyo.MOON_BURST, .9).slam(Yoyo.MOON_AT, 1.9);
                        for (int t = Yoyo.MOON_AT + Yoyo.MOON_EVERY, i = 0; t < Yoyo.MOON_BURST; t += Yoyo.MOON_EVERY, i++) b.beat(t, .5, 2.4, .4 + .08 * i, i % 2 == 0 ? .8 : -.8, .5, i % 2 == 0 ? 1 : -1, .4, 0, 0, 0);
                        b.blast(Yoyo.MOON_BURST, 1.7);
                    }
                    case Yoyo.STORM -> {
                        b.charge(1, Yoyo.STORM_FROM, .8).wide(Yoyo.STORM_FROM, Yoyo.STORM_END, 1);
                        for (int i = 0; i < Yoyo.STORM_HITS; i++) b.sweep(Yoyo.STORM_FROM + i * Yoyo.STORM_EVERY, LEFT, .55 + .08 * i);
                        b.blast(Yoyo.STORM_END, 1.5).upper(Yoyo.STORM_END, .9);
                    }
                    case Yoyo.GRIFFIN -> b.wide(4, Yoyo.MOUNT_AT, .8).upper(Yoyo.MOUNT_AT - 4, .8);
                    case Yoyo.RIDE -> { for (int t = 4; t < Yoyo.RIDE_TICKS; t += 12) b.beat(t, 2, 6, .5, 0, -.8, 0, 1.2, .1, 0, .08); }
                    case Yoyo.PLUNGE -> b.rush(0, Yoyo.PLUNGE_TICKS, 1.3);
                    case Yoyo.CRASH -> b.slam(0, 2.2).blast(1, 1.5);
                    default -> {}
                }
            }
            // Without an entry the impact frames and the blows that land still move the camera.
            default -> {}
        }
        return b.plan();
    }
}
