package fightingarts;

import fightingarts.ArtKit.Blow;
import fightingarts.MasterNetwork.Fx.Kind;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import static fightingarts.BossArts.*;

/** Bastao. The duel is a hermit with a stick. The full strength is the mountain he has been talking to. */
final class BastaoArts {
    private BastaoArts() {}
    static final int PILLAR = 0, SHELTER = 1;
    static final int ROCKS = 0, COLUMN = 1, STAFF = 2;
    static final int BOULDER = 0, STICK = 1, PEBBLE = 2;

    // ------------------------------------------------------------------ the hermit

    private static final BossArt THREE_TAPS = new ArtKit.Row("tres_toques", 7, 12, 180, 1, 1, CombatSounds.STAFF_SWING, CombatSounds.STAFF_SLAM,
            new Blow(13, "=hit1@3", 0, 3.5, 130, 4, 14), new Blow(22, "=hit2@3", 0, 3.5, 130, 4, 14), new Blow(31, "=hit1@3", 0, 3.5, 130, 4, 14), new Blow(56, "=hit3@6", 0, 4.2, 90, 10, 50)) {
        @Override void struck(MasterGoal g, Blow b, int i) { if (b.damage() > 7) { Vec3 at = g.mob.position().add(g.flat()); g.beam(at, floor(g, at.add(g.flat().scale(14))), 1.2, 7, 12, ROCKS); } }
    };

    /** The stick stands, he goes around it, and the mountain answers in rings. */
    private static final BossArt MAST = new BossArt("giro_no_mastro", 0, 9, 11, 220, 1, 1) {
        @Override void begin(MasterGoal g) { g.pose("=skill1_awake@9", 0, 18, 48); g.fx(Kind.CIRCLE, g.mob.position(), g.mob.position(), 3.4, 1, 18, true); g.sound(CombatSounds.POLE_PLANT.get(), 2, .9f); g.mark = g.mob.position(); }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            for (int i = 0; i < 3; i++) if (t == 18 + i * 7) { g.sound(CombatSounds.POLE_KICK.get(), 1.8f, .9f + .1f * i); g.disc(g.mark, 3.4, 5, true, 3); g.fx(Kind.SWEEP, g.mark, g.flat(), 3.4, 1, 7, true); }
            int rings = 1 + g.boss.phase();
            for (int i = 0; i < rings; i++) if (t == 14 + i * 12) { int q = i; g.band(g.mark, 3.4 + q * 3, 6.4 + q * 3, 22, 7); g.later(22, () -> g.sound(CombatSounds.STONE_RISE.get(), 2, .8f + .1f * q)); }
            return t < 62;
        }
    }.breaks().stubborn();

    /** It hits the floor, it hits you, it hits the rim, and it comes back to the hand. */
    private static final BossArt SKIP = new BossArt("quique", 4, 24, 11, 190, 1, 1) {
        @Override void begin(MasterGoal g) { g.pose("=skill2@6", 0, 16, 30); g.glint(16, true); }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            if (t == 4) {
                Vec3 was = g.mob.position();
                int n = 3 + g.boss.phase();
                for (int i = 0; i <= n; i++) {
                    Vec3 from = was, to = i == n ? g.mob.position() : i == 0 ? ahead(g, g.enemy, 7) : floor(g, g.enemy.position().add(dir(g.roll(63) / 10.).scale(5 + g.roll(5))));
                    g.later(i * 7, () -> { g.beam(from, to, .9, 7, 18, STAFF); g.later(18, () -> g.level.playSound(null, to.x, to.y, to.z, CombatSounds.STAFF_BOUNCE.get(), net.minecraft.sounds.SoundSource.HOSTILE, 2, 1)); });
                    was = to;
                }
                g.beat = n * 7 + 24;
            }
            if (t == g.beat) { g.pose("=hit2@3", 0, 3, 12); g.sound(CombatSounds.STAFF_CATCH.get(), 2, 1); }
            return t < g.beat + 12 || t < 8;
        }
    }.reaches().stubborn();

    private static final BossArt PILE = new ArtKit.Hops("bate_estaca", 11, 190, 1, 1, 23, 6, 3, 9) {
        @Override int hops(MasterGoal g) { return 1 + g.boss.phase(); }
        @Override void leap(MasterGoal g, int i) { g.pose("=leap@4", 0, 5, 20); g.sound(CombatSounds.VAULT.get(), 1.8f, .9f); }
        @Override void over(MasterGoal g, int i) { g.pose("=dive_land@2", 0, 3, 14); }
        @Override void land(MasterGoal g, int i) {
            g.sound(CombatSounds.PILE_HIT.get(), 2, .9f);
            // First the stick, then what was under it.
            Vec3 at = g.mark;
            g.later(4, () -> ArtKit.spot(g, at, 4.2, 20, 8, PILLAR, 10, CombatSounds.ERUPT));
        }
    };

    /** Blocks jump out of the ground, and he has a good eye. */
    private static final BossArt QUARRY = new ArtKit.Volley("pedreira", 4, 11, 210, 1, 1, 12, 9, "=hit2@3") {
        @Override boolean again() { return true; }
        @Override int many(MasterGoal g) { return 4 + g.boss.phase(); }
        @Override void start(MasterGoal g) { g.sound(CombatSounds.BLOCK_POP.get(), 2, .9f); g.glint(12, false); }
        @Override void send(MasterGoal g, int i) {
            boolean big = i == many(g) - 1;
            Vec3 from = ArtKit.hand(g, 1);
            g.worth = big ? 40 : 12;
            g.sound(CombatSounds.BLOCK_BAT.get(), 1.8f, big ? .7f : 1);
            g.shot(from, ArtKit.aim(g, from, ahead(g, g.enemy, 5), big ? .9 : 1.15), big ? .9 : .42, big ? 9 : 5, 30, big ? BOULDER : PEBBLE, false);
            if (!big) g.glint(9, false);
        }
    };

    /** Walls come out of the sand and walk. He left a door in each. */
    private static final BossArt WORKS = new BossArt("obra", 0, 30, 9, 330, 1, 2) {
        @Override void begin(MasterGoal g) { g.pose("=skill6@8", 0, 16, 50); g.sound(CombatSounds.WALL_RISE.get(), 2.6f, .7f); g.heading = g.towards(g.enemy.position()); }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            for (int i = 0; i < 3; i++) if (t == 3 + i * 26) walls(g, g.heading.yRot(i * 1.57f), .62, 9, 26);
            return t < 96;
        }
    }.reaches().stubborn();

    private static void walls(MasterGoal g, Vec3 way, double speed, double damage, int warn) {
        Vec3 aside = new Vec3(-way.z, 0, way.x);
        double at = g.enemy.position().subtract(g.boss.trial.middle()).dot(aside) + (g.roll(2) * 2 - 1) * (4 + g.roll(3));
        g.wall(way, Math.clamp(at, -11, 11), 2, speed, damage, warn);
        g.later(warn, () -> g.sound(CombatSounds.TOWER_RISE.get(), 2, .8f));
    }

    // ------------------------------------------------------------------ the mountain

    /** An open hand, and then the other one. */
    private static final BossArt PALMS = new BossArt("palma", 0, 14, 13, 130, 2, 1) {
        @Override void begin(MasterGoal g) { g.sound(CombatSounds.CRUST_LOCK.get(), 3, .5f); }
        @Override boolean run(MasterGoal g, int t) {
            int times = 2 + g.boss.phase(), each = g.boss.phase() > 1 ? 25 : 30, warn = each - 6, k = (t - 1) % each, i = (t - 1) / each;
            if (i >= times) return k < 14;
            if (k == 0) {
                g.locked = false;
                g.mark = floor(g, ahead(g, g.enemy, 5));
                Vec3 d = g.mark.subtract(g.mob.position()).multiply(1, 0, 1);
                // His arm has an end.
                if (d.length() > 7.5) g.mark = floor(g, g.mob.position().add(d.normalize().scale(7.5)));
                g.pose(i % 2 == 0 ? "palma_d" : "palma_e", 0, warn, warn + 8);
                g.fx(Kind.CIRCLE, g.mark, g.mark, 3.8, 1, warn, true);
            }
            if (k == warn - 8) g.locked = true;
            if (k == warn) {
                g.sound(CombatSounds.EARTH_CRUSH.get(), 3, .7f);
                g.fx(Kind.CRASH, g.mark, g.mark, 3.8, 1, 18, true);
                g.fx(Kind.QUAKE, g.mark, g.mark, 1.2, 1, 10, false);
                g.disc(g.mark, 3.8, 11, true, 3);
                if (i == times - 1 || g.boss.phase() > 1) g.shock(g.mark, 14, .6, 7);
            }
            return true;
        }
    }.slow().stubborn();

    /** He wipes the table. */
    private static final BossArt SWIPE = new BossArt("varrer", 0, 15, 11, 200, 2, 1) {
        @Override void begin(MasterGoal g) { g.pose("varrer", 0, 24, 62); g.glint(24, true); g.sound(CombatSounds.COLUMN_GROW.get(), 2.6f, .7f); }
        @Override boolean run(MasterGoal g, int t) {
            if (t < 20) { if (g.gap() > 4) g.glide(g.towards(g.enemy.position()), .16); return true; }
            g.locked = true;
            if (t == 24) {
                double a = Math.atan2(g.flat().z, g.flat().x);
                // The pillar runs over the sand on one side and back again.
                g.arm(g.mob.position(), a - 1.9, .135, 14, .8, 11, 28, false);
                g.sound(CombatSounds.COLUMN_FALL.get(), 3, .9f);
                g.later(33, () -> { g.arm(g.mob.position(), a + 1.9, -.15, 15, .8, 11, 26, false); g.pose("varrer_volta", 1, 2, 28); g.sound(CombatSounds.COLUMN_FALL.get(), 3, 1); });
            }
            return t < 92;
        }
    }.stubborn();

    /** Pieces of himself. He can spare them, and a good arm can send them back. */
    private static final BossArt THROW = new ArtKit.Volley("arremesso", 5, 12, 180, 2, 1, 20, 19, "arremessar") {
        @Override boolean again() { return true; }
        @Override int many(MasterGoal g) { return 2 + g.boss.phase(); }
        @Override void start(MasterGoal g) { g.glint(20, false); g.sound(CombatSounds.BOULDER_POP.get(), 2.6f, .7f); }
        @Override void send(MasterGoal g, int i) {
            Vec3 from = g.mob.position().add(g.flat().scale(2)).add(0, 4.4, 0), to = ahead(g, g.enemy, 7);
            g.worth = 60;
            g.sound(CombatSounds.STAFF_THROW.get(), 2.6f, .6f);
            double speed = .95;
            int fly = (int) (to.add(0, 1, 0).distanceTo(from) / speed);
            g.shot(from, ArtKit.aim(g, from, to, speed), 1.15, 11, fly, BOULDER, false);
            g.later(fly, () -> {
                // It breaks, and the pieces go on.
                g.level.playSound(null, to.x, to.y, to.z, CombatSounds.BOULDER_BURST.get(), net.minecraft.sounds.SoundSource.HOSTILE, 2.6f, .8f);
                g.fx(Kind.CRASH, to, to, 2.2, 1, 16, true);
                double a = g.roll(63) / 10.;
                for (int k = 0; k < 6; k++) g.shot(to.add(0, .8, 0), dir(a + k * Math.TAU / 6).scale(.55), .35, 5, 20, PEBBLE, false);
            });
            if (i < many(g) - 1) g.glint(19, false);
        }
    };

    /** The ground does what he thinks. */
    private static final BossArt RIDGES = new BossArt("cordilheira", 0, 30, 11, 260, 2, 1) {
        @Override void begin(MasterGoal g) { g.pose("cravar", 0, 22, 60); g.sound(CombatSounds.STONE_RISE.get(), 3, .6f); }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            int waves = 1 + g.boss.phase(), each = 30;
            for (int w = 0; w < waves; w++) if (t == 2 + w * each) {
                double a = Math.atan2(g.enemy.getZ() - g.mob.getZ(), g.enemy.getX() - g.mob.getX()) + (w % 2) * .31;
                for (int i = 0; i < 10; i++) { Vec3 way = dir(a + i * Math.TAU / 10), edge = ArtKit.chord(g, g.mob.position(), way)[1]; g.beam(g.mob.position().add(way.scale(1.5)), edge, 1.1, 9, 22, ROCKS); }
                g.later(22, () -> { g.sound(CombatSounds.ERUPT.get(), 3, .8f); g.fx(Kind.QUAKE, g.mob.position(), g.mob.position(), 1, 1, 10, false); });
                if (w > 0) g.pose("cravar", 0, 22, 50);
            }
            return t < waves * each + 24;
        }
    }.reaches().stubborn();

    /** Put your ear to the floor. It beats twice and rests, twice and rests, and each beat runs over the sand. */
    private static final BossArt HEART = new BossArt("batimento", 0, 30, 11, 300, 2, 1) {
        @Override void begin(MasterGoal g) { g.pose("coracao", 0, 20, 40 + 4 * 34); g.sound(CombatSounds.CRUST_HEAVY.get(), 3, .5f); g.call(9, 30); }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            int beats = 3 + g.boss.phase(), rest = g.boss.phase() > 1 ? 27 : 34, k = t - 22, i = k / rest;
            if (k < 0) return true;
            if (i < beats && (k % rest == 0 || k % rest == 12)) {
                boolean first = k % rest == 0;
                g.sound(SoundEvents.WARDEN_HEARTBEAT, 5, first ? .8f : 1);
                g.fx(Kind.QUAKE, g.mob.position(), g.mob.position(), first ? .8 : .6, 1, 6, false);
                g.shock(g.mob.position(), 20, first ? .62 : .7, 7);
            }
            // In the rest it is not safe either.
            if (i < beats && k % rest == 18) ArtKit.spot(g, ahead(g, g.enemy, 9), 2.4, 20, 7, PILLAR, 12, CombatSounds.STONE_RISE);
            return k < beats * rest + 16;
        }
    }.reaches().stubborn();

    /** A mountain that jumps. */
    private static final BossArt LEAP = new ArtKit.Hops("salto_da_serra", 11, 240, 2, 1, 27, 8, 4.8, 12) {
        @Override int hops(MasterGoal g) { return 1 + g.boss.phase(); }
        @Override void leap(MasterGoal g, int i) { g.pose("pular", 0, 27, 36); g.sound(CombatSounds.EARTH_GRAB.get(), 3, .6f); }
        @Override void land(MasterGoal g, int i) { g.sound(CombatSounds.COLUMN_HIT.get(), 4, .8f); g.fx(Kind.QUAKE, g.mark, g.mark, 1.6, 1, 14, false); g.shock(g.mark, 16, .58, 8); }
    };

    /** Everything loose comes down. What he raised before stays, and behind it there is room for one. */
    private static final BossArt SLIDE = new BossArt("avalanche", 0, 30, 10, 420, 2, 2) {
        @Override void begin(MasterGoal g) { g.pose("erguer", 0, 30, 130); g.sound(CombatSounds.TOWER_RISE.get(), 4, .6f); }
        @Override boolean run(MasterGoal g, int t) {
            Vec3 mid = g.boss.trial.middle();
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            for (int w = 0; w < 2; w++) if (t == 4 + w * 62) {
                int warn = 46 - w * 6;
                List<Vec3> safe = new ArrayList<>();
                double a = g.roll(63) / 10.;
                for (int i = 0; i < 3; i++) safe.add(mid.add(dir(a + i * Math.TAU / 3).scale(10)));
                for (Vec3 s : safe) g.prop(s.add(mid.subtract(s).normalize().scale(2.4)), 2, SHELTER, 10, warn + 14);
                g.reap(safe, 2.2, warn, 15);
                g.later(warn, () -> { g.sound(CombatSounds.COLUMN_HIT.get(), 5, .6f); ArtKit.boom(g, .5f); });
                // Little stones first.
                for (int i = 0; i < 5; i++) g.later(8 + i * 6, () -> g.bolt(ahead(g, g.enemy, 10), 20, 1.8, 5));
            }
            return t < 124;
        }
    }.reaches().stubborn();

    /** The staff he made for himself is as high as the sky. It falls like the hand of a clock. */
    private static final BossArt PILLAR_OF_THE_WORLD = new BossArt("coluna_do_mundo", 0, 99, 0, 0, 2, 3) {
        @Override void begin(MasterGoal g) {
            g.mob.setPos(g.boss.trial.middle());
            g.pose("erguer", 0, 24, 60);
            g.sound(CombatSounds.BASTAO_AWAKEN.get(), 4, .5f);
            g.fx(Kind.RISE, g.mob.position(), g.mob.position(), 12, 1, 24, false);
        }
        @Override boolean run(MasterGoal g, int t) {
            Vec3 mid = g.boss.trial.middle();
            g.mob.setDeltaMovement(Vec3.ZERO);
            for (int i = 0; i < 6; i++) if (t == 30 + i * 27) {
                Vec3 way = g.towards(ahead(g, g.enemy, 7));
                g.pose("coluna", i % 2, 24, 30);
                // First one, then it falls to both sides, then in a cross.
                int n = i < 2 ? 1 : i < 4 ? 2 : 4;
                for (int k = 0; k < n; k++) { Vec3 w = way.yRot((float) (k * Math.TAU / n)); g.beam(mid, mid.add(w.scale(17.4)), 2.1, 12, 24, COLUMN); }
                g.later(24, () -> { g.sound(CombatSounds.COLUMN_HIT.get(), 4, .8f); g.fx(Kind.QUAKE, mid, mid, 1.3, 1, 12, false); });
            }
            for (int i = 0; i < 4; i++) if (t == 206 + i * 20) {
                ArtKit.rings(g, mid, 3.6, 5, i & 1, 22, 8);
                g.later(22, () -> g.sound(CombatSounds.STONE_RISE.get(), 3, .7f));
                if (i % 2 == 0) g.pose("cravar", 0, 22, 36);
            }
            for (int i = 0; i < 4; i++) if (t == 306 + i * (24 - 3 * i)) { g.sound(SoundEvents.WARDEN_HEARTBEAT, 6, .7f + .1f * i); g.shock(mid, 20, .62 + .05 * i, 8); g.fx(Kind.QUAKE, mid, mid, 1, 1, 6, false); if (i == 0) g.pose("coracao", 0, 4, 80); }
            if (t == 386) {
                g.pose("erguer", 0, 44, 62);
                g.sound(CombatSounds.COLUMN_GROW.get(), 5, .5f);
                List<Vec3> safe = new ArrayList<>();
                for (ServerPlayer p : g.boss.prey()) { Vec3 d = p.position().subtract(mid).multiply(1, 0, 1); safe.add(mid.add(dir((d.lengthSqr() < 1 ? 0 : Math.atan2(d.z, d.x)) + (g.roll(2) * 2 - 1) * 1.3).scale(11))); }
                for (Vec3 s : safe) g.prop(s.add(mid.subtract(s).normalize().scale(2.4)), 2, SHELTER, 8, 56);
                g.reap(safe, 2.2, 44, 17);
                g.later(44, () -> ArtKit.boom(g, .4f));
            }
            return t < 452;
        }
    }.stubborn();

    private static void sky(MasterGoal g) {
        for (ServerPlayer p : g.boss.prey()) {
            g.bolt(ahead(g, p, 9), 25, 2, 6);
            for (int i = 0; i < 2; i++) g.bolt(floor(g, p.position().add(dir(g.roll(63) / 10.).scale(4 + g.roll(7)))), 27 + 5 * i, 2, 6);
        }
    }

    static final Moves MOVES = new Moves(List.of(new Duel(FEINT), new Duel(FALL), THREE_TAPS, MAST, SKIP, PILE, QUARRY, WORKS, PALMS, SWIPE, THROW, RIDGES, HEART, LEAP, SLIDE), PILLAR_OF_THE_WORLD, BastaoArts::sky);
}
