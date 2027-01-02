package fightingarts;

import fightingarts.MasterNetwork.Fx.Kind;
import java.util.function.ToIntFunction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import static fightingarts.BossArts.*;

/** Shapes of great moves that come back in many styles: a row of blows, a run through the arena, jumps onto the prey, a volley. */
final class ArtKit {
    private ArtKit() {}

    /** at: tick of the blow. pose: what the body does towards it. worth: how much a parry breaks. */
    record Blow(int at, String pose, int step, double reach, double degrees, double damage, double worth) {}

    /** Gold blows one after the other. The wait before each is the whole secret. */
    static class Row extends BossArt {
        private final Blow[] blows;
        private final java.util.function.Supplier<SoundEvent> light, heavy;
        Row(String id, double max, double weight, int rest, int forms, int phase, java.util.function.Supplier<SoundEvent> light, java.util.function.Supplier<SoundEvent> heavy, Blow... blows) {
            super(id, 0, max, weight, rest, forms, phase);
            this.blows = blows;
            this.light = light;
            this.heavy = heavy;
            stubborn();
            slow();
        }
        private void ready(MasterGoal g, int t) {
            Blow b = blows[g.beat];
            g.pose(b.pose, b.step, b.at - t, b.at - t + (g.beat == blows.length - 1 ? 16 : 8));
            g.glint(b.at - t, false);
        }
        @Override void begin(MasterGoal g) { ready(g, 0); }
        @Override boolean run(MasterGoal g, int t) {
            if (g.beat >= blows.length) return t < blows[blows.length - 1].at + 18;
            Blow b = blows[g.beat];
            int left = b.at - t;
            g.locked = left <= 2;
            g.worth = b.worth;
            if (left <= 9 && left > 1 && g.gap() > b.reach * .45) g.glide(g.towards(g.enemy.position()), g.gap() > 3 ? .66 : .36);
            if (left > 0) return true;
            boolean big = b.damage > 7;
            g.sound((big ? heavy : light).get(), 1.3f, big ? .8f : .95f + .04f * g.beat);
            g.fx(Kind.SWEEP, g.mob.position(), g.flat(), b.reach, g.beat % 2 == 0 ? 1 : -1, 8, false);
            struck(g, b, g.beat);
            g.cut(b.reach, b.degrees, b.damage, false);
            if (++g.beat < blows.length) ready(g, t);
            return true;
        }
        /** More that happens with a blow. */
        void struck(MasterGoal g, Blow b, int i) {}
    }

    /** Runs through the prey, more than once. The lane is red: step aside. */
    abstract static class Dash extends BossArt {
        final double half, damage;
        final int warn, move;
        Dash(String id, double weight, int rest, int forms, int phase, int warn, int move, double half, double damage) {
            super(id, 2, 30, weight, rest, forms, phase);
            this.half = half;
            this.damage = damage;
            this.warn = warn;
            this.move = move;
            reaches();
            stubborn();
        }
        abstract int passes(MasterGoal g);
        abstract void ready(MasterGoal g, int i);
        abstract void go(MasterGoal g, int i);
        void done(MasterGoal g, int i) {}
        double over(MasterGoal g) { return 7; }
        @Override boolean run(MasterGoal g, int t) {
            int each = warn + move + 4, i = (t - 1) / each, k = (t - 1) % each;
            if (i >= passes(g)) { g.locked = false; return k < 12; }
            if (k == 0) { g.locked = false; ready(g, i); }
            if (k == 3) {
                Vec3 way = g.towards(ahead(g, g.enemy, 5 + warn * .15));
                g.heading = way;
                g.struck.clear();
                g.from = g.mob.position();
                g.mark = floor(g, g.from.add(way.scale(Math.min(24, g.mob.distanceTo(g.enemy) + over(g)))));
                g.locked = true;
                g.mob.setYRot((float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90);
                g.fx(Kind.LANE, g.from, g.mark, 1, half, warn - 3, true);
            }
            if (k == warn) { go(g, i); g.fx(Kind.CROSSING, g.from, g.mark, 1, half, 14, true); }
            if (k >= warn && k < warn + move) {
                Vec3 a = g.from.lerp(g.mark, (k - warn) / (double) move), b = g.from.lerp(g.mark, (k - warn + 1) / (double) move);
                g.mob.setPos(b.x, b.y, b.z);
                g.mob.setDeltaMovement(Vec3.ZERO);
                g.lane(a, b, half, damage, true);
            }
            if (k == warn + move) done(g, i);
            return true;
        }
    }

    /** Up, and down on the prey, more than once. */
    abstract static class Hops extends BossArt {
        final double radius, damage, high;
        final int flight;
        Hops(String id, double weight, int rest, int forms, int phase, int flight, double high, double radius, double damage) {
            super(id, 2, 26, weight, rest, forms, phase);
            this.flight = flight;
            this.high = high;
            this.radius = radius;
            this.damage = damage;
            reaches();
            stubborn();
        }
        abstract int hops(MasterGoal g);
        abstract void leap(MasterGoal g, int i);
        void over(MasterGoal g, int i) {}
        abstract void land(MasterGoal g, int i);
        @Override boolean run(MasterGoal g, int t) {
            int each = flight + 8, k = (t - 1) % each, i = (t - 1) / each;
            if (i >= hops(g)) return k < 12;
            if (k == 0) {
                g.from = g.mob.position();
                g.mark = floor(g, ahead(g, g.enemy, 6));
                g.fx(Kind.CIRCLE, g.mark, g.mark, radius, 1, flight, true);
                leap(g, i);
            }
            if (k == flight - 3) over(g, i);
            if (k >= 3 && k <= flight) {
                double u = (k - 3.) / (flight - 3);
                Vec3 at = g.from.lerp(g.mark, u);
                g.mob.setNoGravity(true);
                g.mob.setPos(at.x, at.y + Math.sin(Math.pow(u, 1.4) * Math.PI) * high, at.z);
                g.mob.setDeltaMovement(Vec3.ZERO);
                g.mob.fallDistance = 0;
            }
            if (k == flight) {
                g.mob.setNoGravity(false);
                g.fx(Kind.CRASH, g.mark, g.mark, radius, 1, 18, true);
                g.fx(Kind.QUAKE, g.mark, g.mark, .9, 1, 10, false);
                g.disc(g.mark, radius, damage, true, 3);
                land(g, i);
            }
            return true;
        }
    }

    /** Keeps its place and sends something every few ticks. */
    abstract static class Volley extends BossArt {
        final int first, step;
        final String pose;
        Volley(String id, double min, double weight, int rest, int forms, int phase, int first, int step, String pose) {
            super(id, min, 30, weight, rest, forms, phase);
            this.first = first;
            this.step = step;
            this.pose = pose;
            reaches();
            stubborn();
        }
        abstract int many(MasterGoal g);
        abstract void send(MasterGoal g, int i);
        /** The body does its move again with each shot. */
        boolean again() { return false; }
        void start(MasterGoal g) {}
        @Override void begin(MasterGoal g) { g.pose(pose, 0, first, again() ? first + 8 : first + step * many(g) + 10); start(g); }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            int n = many(g);
            if (t >= first && (t - first) % step == 0 && (t - first) / step < n) {
                int i = (t - first) / step;
                send(g, i);
                if (again() && i < n - 1 && step > 4) g.pose(pose, i + 1 & 1, step, step + 8);
            }
            return t < first + n * step + 12;
        }
    }

    /** The whole way over the sand that runs through this place. */
    static Vec3[] chord(MasterGoal g, Vec3 at, Vec3 way) {
        Vec3 mid = g.boss.trial.middle(), d = at.subtract(mid).multiply(1, 0, 1);
        double along = d.dot(way), half = Math.sqrt(Math.max(1, 17.2 * 17.2 - d.lengthSqr() + along * along));
        Vec3 foot = mid.add(d).subtract(way.scale(along));
        return new Vec3[]{foot.subtract(way.scale(half)), foot.add(way.scale(half))};
    }

    /** Something comes up or down right here. What it is, the style draws. */
    static void spot(MasterGoal g, Vec3 at, double r, int warn, double damage, int variant, int stay, java.util.function.Supplier<SoundEvent> sound) {
        g.fx(Kind.CIRCLE, at, at, r, 1, warn, true);
        g.prop(at, r, variant, warn, stay);
        g.later(warn, () -> {
            g.level.playSound(null, at.x, at.y, at.z, sound.get(), net.minecraft.sounds.SoundSource.HOSTILE, 2, .9f);
            g.disc(at, r, damage, true, 3);
        });
    }

    /** From a hand of the master to the chest of the prey. */
    static Vec3 aim(MasterGoal g, Vec3 from, Vec3 at, double speed) { return at.add(0, 1, 0).subtract(from).normalize().scale(speed); }
    static Vec3 hand(MasterGoal g, int side) {
        Vec3 f = g.flat();
        return g.mob.position().add(f.scale(.9)).add(new Vec3(-f.z, 0, f.x).scale(.4 * side)).add(0, g.mob.getBbHeight() * .68, 0);
    }

    static void boom(MasterGoal g, float pitch) { g.sound(SoundEvents.GENERIC_EXPLODE.value(), 1.4f, pitch); }

    /** Rings of the floor, each in its turn: the cold one is the one that burnt last. */
    static void rings(MasterGoal g, Vec3 mid, double wide, int count, int odd, int warn, double damage) {
        for (int i = 0; i < count; i++) if ((i & 1) == odd) g.band(mid, i * wide, (i + 1) * wide, warn, damage);
    }
}
