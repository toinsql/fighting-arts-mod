package fightingarts;

import fightingarts.ArtKit.Blow;
import fightingarts.MasterNetwork.Fx.Kind;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import static fightingarts.BossArts.*;

/** Yo-yo. The duel is a man who never grew out of a toy. The full strength is the wind that used to play with him. */
final class YoyoArts {
    private YoyoArts() {}
    static final int MOON = 0, TORNADO = 1;
    static final int ROLL = 0, GUST = 1, SWOOP = 2;
    static final int SPINNER = 0, FEATHER = 1, BUD = 2;

    // ------------------------------------------------------------------ the boy of sixty

    /** Five steps away is still close enough. And what went out comes back. */
    private static final BossArt WALK_AROUND = new ArtKit.Row("volta_ao_mundo", 9, 12, 170, 1, 1, CombatSounds.YO_THROW, CombatSounds.YO_UP,
            new Blow(13, "=hit1@3", 0, 4.6, 90, 4, 13), new Blow(25, "=hit2@3", 0, 4.6, 90, 4, 13), new Blow(53, "=hit3@5", 0, 5.2, 110, 9, 48)) {
        @Override void struck(MasterGoal g, Blow b, int i) {
            Vec3 f = g.flat(), at = g.mob.position();
            // Nine ticks later it runs back over the same line.
            g.fx(Kind.BEAM, at.add(f), at.add(f.scale(b.reach() + .6)), .5, ROLL, 16, false);
            if (b.damage() > 7) g.later(6, () -> g.beam(at, floor(g, at.add(f.scale(13))), 1.1, 6, 12, ROLL));
        }
    };

    /** It sleeps, it hums, and it walks over the sand to you. */
    private static final BossArt DOGS = new BossArt("passeio", 3, 26, 11, 190, 1, 1) {
        @Override void begin(MasterGoal g) { g.pose("=skill2@5", 0, 14, 30); g.glint(14, true); g.sound(CombatSounds.YO_ROLL.get(), 2, .9f); }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            int n = 2 + g.boss.phase(), each = 17;
            for (int i = 0; i < n; i++) if (t == 2 + i * each) {
                Vec3 way = g.towards(ahead(g, g.enemy, 6)), to = floor(g, g.mob.position().add(way.scale(g.mob.distanceTo(g.enemy) + 2)));
                if (i > 0) g.pose("=skill2@5", 0, 14, 30);
                g.beam(g.mob.position(), to, 1.1, 6, 20, ROLL);
                // At the end it jumps.
                g.later(6, () -> ArtKit.spot(g, to, 2.4, 22, 8, TORNADO, 10, CombatSounds.YO_UP));
            }
            return t < n * each + 30;
        }
    }.reaches().stubborn();

    /** A shield that turns, and then the shield is thrown at you. */
    private static final BossArt HELIX = new BossArt("helice", 0, 12, 10, 240, 1, 1) {
        @Override void begin(MasterGoal g) { g.pose("=skill1@5", 0, 16, 60); g.sound(CombatSounds.YO_WHIRL.get(), 2, .9f); g.fx(Kind.CIRCLE, g.mob.position(), g.mob.position(), 3.3, 1, 16, true); }
        @Override boolean run(MasterGoal g, int t) {
            if (t >= 16 && t < 52) {
                g.glide(g.towards(g.enemy.position()), .2);
                if (t % 6 == 4) { g.fx(Kind.FIELD, g.mob.position(), g.mob.position(), 3.2, 0, 7, true); g.disc(g.mob.position(), 3.2, 4, true, 3); g.sound(CombatSounds.YO_WHIRL.get(), 1.4f, 1.1f); }
            }
            if (t == 52) { g.pose("=hurl@3", 0, 10, 26); g.glint(10, false); }
            if (t == 60) g.locked = true;
            if (t == 62) {
                g.worth = 24;
                g.sound(CombatSounds.FUNNEL.get(), 2, 1);
                for (int i = -1; i <= 1; i++) g.crescent(g.mob.position().add(g.flat()).add(0, .1, 0), g.flat().yRot(i * .5f), .95, 2.2, 7, 24);
            }
            return t < 78;
        }
    }.breaks().stubborn();

    /** Small ones from every pocket. They all have a string, so they all turn. */
    private static final BossArt POCKETS = new ArtKit.Volley("bolsos", 3, 11, 210, 1, 1, 12, 5, "=skill3@6") {
        @Override int many(MasterGoal g) { return 6 + 3 * g.boss.phase(); }
        @Override void start(MasterGoal g) { g.glint(12, false); g.sound(CombatSounds.LASSO_THROW.get(), 2, 1); }
        @Override void send(MasterGoal g, int i) {
            var prey = g.boss.prey();
            if (prey.isEmpty()) return;
            int s = i % 2 == 0 ? 1 : -1;
            ServerPlayer aim = prey.get(i % prey.size());
            g.sound(CombatSounds.YO_THROW.get(), 1.5f, 1 + .04f * i);
            g.hunt(aim, ArtKit.hand(g, s), g.towards(aim.position()).yRot(s * (.7f + .12f * (i % 4))).add(0, .15, 0).normalize().scale(.66), .32, 4.5, .1, 46, SPINNER, null);
            if (i == 6) g.pose("=skill3@6", 0, 6, 50);
        }
    };

    private static void moon(MasterGoal g, Vec3 at, double r, int warn, int grind) {
        ArtKit.spot(g, at, r, warn, 9, MOON, grind, CombatSounds.MOON_LAND);
        for (int i = 2; i < grind; i++) {
            int q = i;
            g.later(warn + i, () -> {
                for (ServerPlayer p : g.boss.prey()) {
                    Vec3 to = at.subtract(p.position()).multiply(1, 0, 1);
                    if (to.length() > 9 || to.length() < .5) continue;
                    p.push(to.normalize().x * .05, 0, to.normalize().z * .05);
                    p.hurtMarked = true;
                    if (q % 9 == 0 && to.length() < r * .6) g.hit(p, 4, true, at);
                }
            });
        }
        g.later(warn + grind - 16, () -> g.fx(Kind.CIRCLE, at, at, r + 1, 1, 16, true));
        g.later(warn + grind, () -> {
            g.level.playSound(null, at.x, at.y, at.z, CombatSounds.MOON_BURST.get(), net.minecraft.sounds.SoundSource.HOSTILE, 3, 1);
            g.fx(Kind.CRASH, at, at, r + 1, 1, 18, true);
            g.fx(Kind.QUAKE, at, at, 1, 1, 10, false);
            g.disc(at, r + 1, 10, true, 4);
        });
    }

    /** The string winds and winds until it is a moon, and a moon is heavy. */
    private static final BossArt MOONS = new BossArt("lua_de_linha", 3, 26, 10, 320, 1, 1) {
        @Override void begin(MasterGoal g) { g.pose("=skill5@20", 0, 28, 62); g.sound(CombatSounds.MOON_UP.get(), 2.4f, 1); }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            if (t == 4) moon(g, ahead(g, g.enemy, 8), 3.8, 28, 34);
            if (t == 34 && g.boss.phase() > 1) moon(g, ahead(g, g.enemy, 10), 3.8, 28, 30);
            return t < (g.boss.phase() > 1 ? 82 : 66);
        }
    }.reaches().stubborn();

    /** The eye of it is a good place. The only one. */
    private static final BossArt EYE = new BossArt("olho_do_furacao", 0, 30, 10, 420, 3, 2) {
        @Override void begin(MasterGoal g) { g.pose(g.boss.beast() ? "empinar" : "=skill6@10", 0, 20, 130); g.sound(CombatSounds.STORM_SPIN.get(), 3, .8f); g.call(10, 40); }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            boolean full = g.boss.form() == 1;
            if (t == 2) {
                Vec3 d = g.enemy.position().subtract(g.boss.trial.middle());
                g.spotlight(Math.atan2(d.z, d.x) + .4, (full ? .03 : .022) * g.side, 9, full ? 3 : 3.4, 32, 130, 6);
            }
            if (t == 54 || t == 90) g.pose(g.boss.beast() ? "empinar" : "=skill6@10", 0, 4, 44);
            if (t > 36 && t < 124 && t % (full ? 15 : 22) == 0) { Vec3 from = g.mob.position().add(0, 2, 0); for (int i = -1; i <= 1; i++) g.shot(from, ArtKit.aim(g, from, ahead(g, g.enemy, 6), .8).yRot(.35f * i), .3, 4, 30, full ? FEATHER : SPINNER, false); g.sound(CombatSounds.FEATHER_SHOT.get(), 1.6f, 1); }
            if (t % 24 == 0) g.sound(CombatSounds.STORM_SPIN.get(), 2, 1);
            if (t == 126) winded(g);
            return t < 126;
        }
    }.reaches().stubborn();

    // ------------------------------------------------------------------ the king of the griffins

    /** Claw, claw, wing. */
    private static final BossArt CLAWS = new ArtKit.Row("garras", 10, 13, 130, 2, 1, CombatSounds.WING_BEAT, CombatSounds.GRIFFIN_CRASH,
            new Blow(15, "garra_d", 0, 5, 120, 6, 14), new Blow(25, "garra_e", 0, 5, 120, 6, 14), new Blow(35, "garra_d", 0, 5, 120, 6, 14), new Blow(62, "esmagar", 0, 6, 150, 12, 56)) {
        @Override void struck(MasterGoal g, Blow b, int i) {
            g.crescent(g.mob.position().add(g.flat().scale(1.5)).add(0, .1, 0), g.flat(), 1, b.damage() > 7 ? 3.2 : 2, 5, 18);
            if (b.damage() > 7) { g.shock(g.mob.position(), 14, .62, 7); g.fx(Kind.QUAKE, g.mob.position(), g.mob.position(), 1, 1, 10, false); }
        }
    };

    /** A king is heavy. After a great flight he needs air, and that is the time of the one on the ground: every blow counts for more. */
    private static void winded(MasterGoal g) {
        int free = 62 - 12 * (g.boss.phase() - 1);
        g.quiet = g.now() + free;
        g.pose("ofegar", 0, 8, free);
        g.sound(CombatSounds.GRIFFIN_CRY.get(), 2, .55f);
    }

    /** From one end of the sky to the other, and you are in the middle. */
    private static final BossArt DIVE = new BossArt("rasante", 0, 30, 12, 200, 2, 1) {
        @Override void begin(MasterGoal g) { g.pose("decolar", 0, 12, 22); g.sound(CombatSounds.GRIFFIN_CRY.get(), 3, .9f); g.heading = dir(g.roll(63) / 10.); }
        @Override boolean run(MasterGoal g, int t) {
            int runs = 2 + g.boss.phase(), each = 31, warn = 21, k = (t - 15) % each, i = (t - 15) / each;
            g.mob.setNoGravity(true);
            g.mob.fallDistance = 0;
            if (t < 15) { g.mob.setDeltaMovement(0, .55, 0); return true; }
            if (i >= runs) {
                // Down again, in front of you.
                if (k == 0) { g.from = g.mob.position(); g.mark = floor(g, g.mob.position()); g.pose("pousar", 0, 10, 20); }
                Vec3 at = g.from.lerp(g.mark, Math.min(1, k / 10.));
                g.mob.setPos(at.x, at.y, at.z);
                g.mob.setDeltaMovement(Vec3.ZERO);
                if (k == 15) winded(g);
                return k < 16;
            }
            if (k == 0) {
                g.locked = false;
                Vec3[] way = ArtKit.chord(g, ahead(g, g.enemy, 8), g.heading.yRot(i * 2.3f));
                g.from = way[0]; g.mark = way[1];
                g.heading = way[1].subtract(way[0]).normalize();
                g.fx(Kind.LANE, g.from, g.mark, 1, 2.1, warn, true);
                if (g.boss.phase() > 1) { Vec3[] b = ArtKit.chord(g, g.enemy.position(), g.heading.yRot(1.57f)); g.later(4, () -> g.beam(b[0], b[1], 1.5, 8, warn, GUST)); }
            }
            if (k < warn) {
                Vec3 wait = g.from.subtract(g.heading.scale(3)).add(0, 7 - 4.5 * k / warn, 0);
                g.mob.setPos(g.mob.position().lerp(wait, .3));
                g.mob.setDeltaMovement(Vec3.ZERO);
                g.mob.setYRot((float) Math.toDegrees(Math.atan2(g.heading.z, g.heading.x)) - 90);
                g.locked = true;
                if (k == warn - 8) g.pose("mergulho", 0, 8, 20);
                return true;
            }
            if (k == warn) { g.sound(CombatSounds.GRIFFIN_DIVE.get(), 3, 1); g.fx(Kind.BEAM, g.from, g.mark, 2.1, SWOOP, 20, true); g.fx(Kind.QUAKE, g.enemy.position(), g.enemy.position(), .8, 1, 8, false); g.struck.clear(); }
            if (k <= warn + 6) {
                Vec3 a = g.from.lerp(g.mark, (k - warn) / 7.), b = g.from.lerp(g.mark, (k - warn + 1) / 7.);
                g.mob.setPos(b.x, b.y + .8, b.z);
                g.lane(a, b, 2.1, 11, true);
            } else g.mob.setDeltaMovement(g.heading.scale(.2).add(0, .7, 0));
            return true;
        }
    }.reaches().stubborn();

    /** He shakes himself. */
    private static final BossArt FEATHERS = new ArtKit.Volley("penas", 3, 12, 180, 2, 1, 16, 11, "bater") {
        @Override boolean again() { return true; }
        @Override int many(MasterGoal g) { return 4 + 2 * g.boss.phase(); }
        @Override void start(MasterGoal g) { g.glint(16, false); g.sound(CombatSounds.WING_BEAT.get(), 3, .8f); }
        @Override void send(MasterGoal g, int i) {
            Vec3 from = g.mob.position().add(0, 2.6, 0).add(g.flat());
            Vec3 way = ArtKit.aim(g, from, ahead(g, g.enemy, 4), 1.05);
            int n = 7;
            // Even fans and odd fans: there is a hole where the last one had a feather.
            for (int k = 0; k < n; k++) g.shot(from, way.yRot((float) ((k - (n - 1) / 2. + (i % 2) * .5) * .19)), .24, 4, 28, FEATHER, false);
            g.sound(CombatSounds.FEATHER_SHOT.get(), 2.2f, .9f + .04f * i);
        }
    };

    /** One beat of the wings is a wall. There is always a hole, because he is fair. */
    private static final BossArt GALE = new BossArt("vendaval", 0, 30, 11, 280, 2, 1) {
        @Override void begin(MasterGoal g) { g.pose("bater", 0, 20, 30); g.sound(CombatSounds.GALE_UP.get(), 3, .8f); g.heading = g.towards(g.enemy.position()); }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            int n = 3 + g.boss.phase(), each = 22;
            for (int i = 0; i < n; i++) if (t == 2 + i * each) {
                boolean low = i % 3 == 2;
                Vec3 way = g.heading.yRot(i % 2 * 1.57f), aside = new Vec3(-way.z, 0, way.x);
                double at = g.enemy.position().subtract(g.boss.trial.middle()).dot(aside) + (g.roll(2) * 2 - 1) * (4 + g.roll(3));
                g.wall(way, Math.clamp(at, -11, 11), low ? 0 : 2.1, .74, 8, 22);
                g.later(22, () -> g.sound(CombatSounds.TORNADO.get(), 2.4f, 1));
                if (i > 0) g.pose("bater", i % 2, 20, 30);
            }
            if (t == n * each + 18) winded(g);
            return t < n * each + 18;
        }
    }.reaches().stubborn();

    /** They dance. Between two dancers there is always a way. */
    private static final BossArt DANCERS = new BossArt("cirandas", 0, 30, 10, 360, 2, 1) {
        @Override void begin(MasterGoal g) { g.pose("empinar", 0, 20, 60); g.sound(CombatSounds.TORNADO.get(), 3, .7f); }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            Vec3 mid = g.boss.trial.middle();
            if (t == 4) {
                double a = g.roll(63) / 10.;
                int n = 4 + g.boss.phase();
                for (int i = 0; i < n; i++) {
                    // They walk a circle that opens and closes.
                    for (int k = 0; k < 9; k++) {
                        double w = a + i * Math.TAU / n + k * .3 * g.side, r = 9 + 5 * Math.sin(k * .8 + i * Math.PI);
                        Vec3 at = mid.add(dir(w).scale(r));
                        int q = k;
                        g.later(k * 12, () -> g.field(at, 2, q == 0 ? 22 : 14, 15, 5, 6, 1));
                    }
                }
            }
            if (t > 40 && t % 26 == 0 && t < 120) { g.pose("bater", 0, 12, 22); g.glint(12, false); g.later(12, () -> { Vec3 from = g.mob.position().add(0, 2.6, 0); for (int i = -2; i <= 2; i++) g.shot(from, ArtKit.aim(g, from, ahead(g, g.enemy, 4), 1).yRot(i * .22f), .24, 4, 28, FEATHER, false); }); }
            return t < 138;
        }
    }.reaches().stubborn();

    /** He lets himself fall. */
    private static final BossArt PLUNGE = new ArtKit.Hops("queda_do_rei", 11, 240, 2, 1, 29, 12, 4.8, 12) {
        @Override int hops(MasterGoal g) { return 1 + g.boss.phase(); }
        @Override void leap(MasterGoal g, int i) { g.pose("decolar", 0, 10, 24); g.sound(CombatSounds.GRIFFIN_CRY.get(), 3, .8f + .1f * i); }
        @Override void over(MasterGoal g, int i) { g.pose("mergulho", 0, 3, 6); g.later(4, () -> g.pose("pousar", 0, 1, 14)); }
        @Override void land(MasterGoal g, int i) {
            g.sound(CombatSounds.GRIFFIN_CRASH.get(), 4, .9f);
            g.fx(Kind.QUAKE, g.mark, g.mark, 1.5, 1, 14, false);
            g.shock(g.mark, 16, .6, 7);
            double a = g.roll(63) / 10.;
            for (int k = 0; k < 8; k++) g.shot(g.mark.add(0, 1, 0), dir(a + k * Math.TAU / 8).scale(.6), .26, 4, 26, FEATHER, false);
        }
    };

    /** The last toy: the whole sky on one string. */
    private static final BossArt WHOLE_SKY = new BossArt("o_ceu_inteiro", 0, 99, 0, 0, 2, 3) {
        @Override void begin(MasterGoal g) {
            g.mob.setPos(g.boss.trial.middle());
            g.pose("empinar", 0, 24, 90);
            g.sound(CombatSounds.GRIFFIN_CRY.get(), 5, .6f);
            g.fx(Kind.RISE, g.mob.position(), g.mob.position(), 12, 1, 24, false);
        }
        @Override boolean run(MasterGoal g, int t) {
            Vec3 mid = g.boss.trial.middle();
            g.mob.setDeltaMovement(Vec3.ZERO);
            if (t == 20) { Vec3 d = g.enemy.position().subtract(mid); g.spotlight(Math.atan2(d.z, d.x) + .5, .034 * g.side, 9.5, 3, 34, 170, 7); g.call(10, 40); }
            if (t > 60 && t < 180) {
                if (t % 26 == 0) { g.pose("bater", 0, 10, 22); for (int i = 0; i < 12; i++) g.shot(mid.add(0, 1, 0), dir(t * .07 + i * Math.TAU / 12).scale(.6), .24, 4, 30, FEATHER, false); g.sound(CombatSounds.FEATHER_SHOT.get(), 2.4f, 1); }
                if (t % 52 == 0) g.shock(mid, 18, .6, 6);
            }
            if (t == 204) for (int i = 0; i < 4; i++) { int q = i; g.later(i * 24, () -> { g.pose("bater", q % 2, 20, 26); g.wall(dir(q * Math.PI / 2), Math.clamp(g.enemy.position().subtract(mid).dot(new Vec3(-dir(q * Math.PI / 2).z, 0, dir(q * Math.PI / 2).x)) + (q % 2 == 0 ? 5 : -5), -11, 11), 2.1, .8, 9, 22); g.later(22, () -> g.sound(CombatSounds.TORNADO.get(), 3, .9f)); }); }
            if (t == 340) {
                // And then he lets it fall.
                g.pose("erguer", 0, 30, 90);
                g.sound(CombatSounds.MOON_UP.get(), 5, .5f);
                moon(g, mid, 8, 46, 40);
            }
            if (t == 386) { g.sound(CombatSounds.MOON_FALL.get(), 5, .5f); g.fx(Kind.QUAKE, mid, mid, 1.8, 1, 18, false); g.shock(mid, 18, .55, 8); }
            return t < 448;
        }
    }.stubborn();

    private static void sky(MasterGoal g) {
        for (ServerPlayer p : g.boss.prey()) {
            g.bolt(ahead(g, p, 9), 24, 1.9, 6);
            g.field(floor(g, p.position().add(dir(g.roll(63) / 10.).scale(5 + g.roll(5)))), 1.9, 24, 26, 7, 5, 1);
        }
    }

    static final Moves MOVES = new Moves(List.of(new Duel(FEINT), new Duel(FALL), WALK_AROUND, DOGS, HELIX, POCKETS, MOONS, EYE, CLAWS, DIVE, FEATHERS, GALE, DANCERS, PLUNGE), WHOLE_SKY, YoyoArts::sky);
}
