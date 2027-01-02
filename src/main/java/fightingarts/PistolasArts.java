package fightingarts;

import fightingarts.ArtKit.Blow;
import fightingarts.MasterNetwork.Fx.Kind;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import static fightingarts.BossArts.*;

/** Two pistols and a very old snake. She never hurries, and she always has one bullet more than you counted. */
final class PistolasArts {
    private PistolasArts() {}
    static final int COIN = 0, JAWS = 1;
    /** Beams: what her guns do, and what the snake does. */
    static final int GUN = 0, SNAKE = 1, CANNON = 2;
    /** Shots. */
    static final int BULLET = 0, FANG = 1;

    private static void fire(MasterGoal g, int side, Vec3 at, double speed, double damage, int kind) {
        Vec3 from = ArtKit.hand(g, side);
        g.shot(from, ArtKit.aim(g, from, at, speed), .22, damage, (int) (34 / speed), kind, false);
    }

    /** Barrel, elbow, heel, and the gun goes off in between. */
    private static class Kata extends ArtKit.Row {
        Kata(String id, int forms, Blow... blows) { super(id, 8, 12, 170, forms, 1, CombatSounds.GUN_SHOT, CombatSounds.GUN_BOTH, blows); }
        @Override void struck(MasterGoal g, Blow b, int i) {
            Vec3 f = g.flat();
            // Who steps back from the blow is met by what came out of it.
            for (int k = b.damage() > 7 ? -1 : 0; k <= (b.damage() > 7 ? 1 : 0); k++)
                g.shot(ArtKit.hand(g, i % 2 == 0 ? 1 : -1), f.yRot(.24f * k).scale(1.5), .2, 4, 16, BULLET, false);
        }
    }
    private static final BossArt KATA = new Kata("gun_kata", 1,
            new Blow(13, "=hit1@2", 0, 3, 110, 4, 14), new Blow(20, "=hit2@2", 0, 3, 110, 4, 14), new Blow(46, "=hit3@3", 0, 3.6, 130, 8, 46));
    private static final BossArt KATA_FULL = new Kata("danca_da_vibora", 2,
            new Blow(11, "=hit1@2", 0, 3.4, 120, 4, 11), new Blow(17, "=hit2@2", 0, 3.4, 120, 4, 11), new Blow(23, "=hit1@2", 0, 3.4, 120, 4, 11), new Blow(44, "=hit3@3", 0, 4, 140, 8, 24),
            new Blow(51, "=hit2@2", 0, 3.4, 120, 4, 11), new Blow(57, "=hit1@2", 0, 3.4, 120, 4, 11), new Blow(84, "=hit3@3", 0, 4.4, 150, 12, 60));

    /** A fan of five, then the same fan between the first. */
    private static final BossArt FAN = new ArtKit.Volley("leque", 4, 10, 160, 3, 1, 12, 13, "=skill2@4") {
        @Override boolean again() { return true; }
        @Override int many(MasterGoal g) { return 2 + g.boss.phase() + g.boss.form(); }
        @Override void start(MasterGoal g) { g.glint(12, false); g.sound(CombatSounds.GUN_SPIN.get(), 1.4f, 1); }
        @Override void send(MasterGoal g, int i) {
            Vec3 from = ArtKit.hand(g, i % 2 == 0 ? 1 : -1), way = ArtKit.aim(g, from, ahead(g, g.enemy, 4), 1.15);
            int n = 5 + 2 * g.boss.form();
            for (int k = 0; k < n; k++) g.shot(from, way.yRot((float) ((k - (n - 1) / 2.) * .17 + (i % 2) * .085)), .2, 4, 30, BULLET, false);
            g.sound(CombatSounds.GUN_RICOCHET.get(), 1.6f, .95f + .05f * i);
            if (i < many(g) - 1) g.glint(13, false);
        }
    };

    /** Nobody moves. She smiles, the hat shades her eyes, and only when the light runs along the barrel it has begun. */
    private static final BossArt NOON = new BossArt("meio_dia", 4, 30, 10, 300, 3, 1) {
        private int draws(MasterGoal g) { return g.boss.form() + g.boss.phase(); }
        @Override void begin(MasterGoal g) { g.beat = 0; ready(g, 0); }
        private void ready(MasterGoal g, int t) {
            g.locked = false;
            g.from = new Vec3(t + 30 + g.roll(5) * 9, 0, 0);
            g.pose("=flair@17", 0, 17, (int) (g.from.x - t));
            g.sound(CombatSounds.HOLSTER.get(), 2, .9f);
            g.call(7, (int) (g.from.x - t) - 12);
        }
        @Override boolean run(MasterGoal g, int t) {
            int left = (int) g.from.x - t;
            if (g.beat >= draws(g)) return left > -18;
            if (left > 13) {
                Vec3 to = g.towards(g.enemy.position());
                g.glide(new Vec3(-to.z, 0, to.x).scale(g.side), .09);
            } else g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            if (left == 12) { g.pose("=skill1@9", 0, 12, 26); g.glint(12, false); g.call(8, 16); g.sound(SoundEvents.BELL_BLOCK, 2.4f, 1.5f); }
            if (left == 1) g.locked = true;
            if (left == 0) {
                g.worth = 52;
                Vec3 from = ArtKit.hand(g, 1);
                g.sound(CombatSounds.GUN_BOTH.get(), 2.4f, .8f);
                g.shot(from, ArtKit.aim(g, from, g.enemy.position(), 2.1), .42, 13, 17, FANG, false);
                g.fx(Kind.QUAKE, g.mob.position(), g.mob.position(), .6, 1, 6, false);
                if (++g.beat < draws(g)) g.later(8, () -> { if (g.beat < draws(g)) ready(g, t + 8); });
                else g.from = new Vec3(t, 0, 0);
            }
            return true;
        }
    }.stubborn().reaches();

    /** The sand is a drum with six chambers. Five are loaded, and she always tells which one is not. */
    private static final BossArt DRUM = new BossArt("tambor", 0, 30, 10, 330, 3, 1) {
        @Override void begin(MasterGoal g) { g.beat = g.roll(6); g.pose("=dash", 0, 2, 12); }
        @Override boolean run(MasterGoal g, int t) {
            Vec3 mid = g.boss.trial.middle(), to = mid.subtract(g.mob.position()).multiply(1, 0, 1);
            int spins = 2 + g.boss.phase() + g.boss.form(), warn = g.boss.form() == 1 ? 27 : 34, each = warn + 7, k = t - 13, i = k / each;
            g.mob.setDeltaMovement(t < 13 ? to.scale(.25) : new Vec3(0, g.mob.getDeltaMovement().y, 0));
            if (k < 0) return true;
            if (i >= spins) return k % each < 12;
            if (k % each == 0) {
                int was = g.beat;
                // Never the same chamber twice, and far enough to have to run.
                g.beat = (was + 2 + g.roll(3)) % 6;
                g.pose("=flair@17", 0, warn - 6, warn - 5);
                g.sound(CombatSounds.GUN_SPIN.get(), 2.4f, .7f + .06f * i);
                g.drum(mid, i % 2 * Math.PI / 6, 6, g.beat, 17, warn, 9);
                g.later(warn - 5, () -> g.sound(CombatSounds.MAG_IN.get(), 2.4f, .8f));
                g.later(warn, () -> {
                    g.sound(CombatSounds.GUN_HEAVY.get(), 2.6f, .8f);
                    g.fx(Kind.QUAKE, mid, mid, .8, 1, 8, false);
                });
                if (g.boss.form() == 1 && g.boss.phase() > 1) g.later(8, () -> { for (int s = -1; s <= 1; s += 2) fire(g, s, ahead(g, g.enemy, 6), .8, 4, BULLET); });
            }
            if (k % each == warn - 5) g.pose("=hit3@3", 0, 5, 12);
            return true;
        }
    }.reaches().stubborn();

    /** Four coins go up. The bullet knows the way between them. */
    private static final BossArt COINS = new BossArt("caminho_das_moedas", 3, 30, 10, 230, 3, 1) {
        @Override void begin(MasterGoal g) { g.pose("=skill2_awake@6", 0, 8, 20); g.sound(CombatSounds.COIN_TOSS.get(), 2, 1); }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            int rounds = 1 + g.boss.phase() / 2 + g.boss.form(), each = 46, k = (t - 1) % each, i = (t - 1) / each;
            if (i >= rounds) return k < 12;
            if (k == 2) {
                int n = 4 + g.boss.form() + g.boss.phase();
                Vec3 was = g.mob.position();
                double a = g.roll(63) / 10.;
                g.pose("=skill2b@4", 0, 24, 36);
                g.glint(24, true);
                for (int c = 0; c < n; c++) {
                    boolean prey = c % 2 == 1;
                    // Every second coin hangs behind somebody.
                    Vec3 at = prey ? floor(g, ahead(g, g.enemy, 8).add(dir(a + c * 2.1).scale(3.5))) : floor(g, g.boss.trial.middle().add(dir(a + c * 2.4).scale(12)));
                    Vec3 from = was;
                    g.prop(at, .5, COIN, 12 + c * 3, 20);
                    g.later(6 + c * 3, () -> {
                        g.beam(from, at, .9, 8, 20, GUN);
                        g.later(20, () -> g.level.playSound(null, at.x, at.y, at.z, CombatSounds.COIN_HIT.get(), net.minecraft.sounds.SoundSource.HOSTILE, 2, .9f));
                    });
                    was = at;
                }
            }
            return true;
        }
    }.reaches().stubborn();

    /** The floor throws her, the sky gives her back. */
    private static final BossArt RECOIL = new ArtKit.Hops("coice", 11, 200, 3, 1, 23, 7, 2.9, 8) {
        @Override int hops(MasterGoal g) { return 1 + g.boss.phase() + g.boss.form(); }
        @Override void leap(MasterGoal g, int i) {
            g.pose("=leap@2", 0, 4, 20);
            g.sound(CombatSounds.GUN_RECOIL.get(), 2, .9f);
            g.fx(Kind.CRASH, g.mob.position(), g.mob.position(), 1.4, 1, 12, false);
            // On the way up she fires between her own feet.
            for (int k = 0; k < 2 + g.boss.form(); k++) g.later(8 + k * 4, () -> { for (int s = -1; s <= 1; s += 2) { Vec3 from = ArtKit.hand(g, s); g.shot(from, ArtKit.aim(g, from, ahead(g, g.enemy, 8).add(dir(g.roll(63) / 10.).scale(1.6)), 1.3), .2, 4, 26, BULLET, false); } g.sound(CombatSounds.GUN_SHOT.get(), 1.4f, 1.1f); });
        }
        @Override void over(MasterGoal g, int i) { g.pose("=dive_land@2", 0, 3, 14); }
        @Override void land(MasterGoal g, int i) { g.sound(CombatSounds.GUN_BURST.get(), 1.8f, .9f); if (i == hops(g) - 1) g.shock(g.mark, 13, .6, 6); }
    };

    /** Six of them, each with its own idea. Turn them away or make them miss. */
    private static final BossArt VIPERS = new ArtKit.Volley("seis_viboras", 3, 10, 260, 3, 1, 10, 4, "=skill5@8") {
        @Override int many(MasterGoal g) { return 4 + 2 * g.boss.phase() + 3 * g.boss.form(); }
        @Override void start(MasterGoal g) { g.sound(CombatSounds.SNAKE_HISS.get(), 2, .8f); }
        @Override void send(MasterGoal g, int i) {
            var prey = g.boss.prey();
            if (prey.isEmpty()) return;
            int s = i % 2 == 0 ? 1 : -1;
            ServerPlayer aim = prey.get(i % prey.size());
            g.sound(CombatSounds.VIPER_SHOT.get(), 1.5f, .9f + .04f * (i % 5));
            g.hunt(aim, ArtKit.hand(g, s), g.towards(aim.position()).yRot(s * (.9f + .15f * (i % 4))).add(0, .25, 0).normalize().scale(.6), .3, 5, .12, 58, FANG, at -> {
                g.fx(Kind.CRASH, at, at, 1, 1, 12, false);
                g.level.playSound(null, at.x, at.y, at.z, CombatSounds.VIPER_STICK.get(), net.minecraft.sounds.SoundSource.HOSTILE, 1.4f, 1);
            });
        }
    };

    /** She turns on one heel with both arms open and does not let go of the trigger. Walk with it, not against it. */
    private static final BossArt CAROUSEL = new BossArt("carrossel", 0, 30, 9, 360, 3, 2) {
        @Override void begin(MasterGoal g) { g.pose("=skill3_awake@6", 0, 20, 110); g.glint(20, true); g.sound(CombatSounds.UZI_TURN.get(), 2, .8f); g.heading = g.towards(g.enemy.position()).yRot(1.57f); }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            if (t < 20) return true;
            int arms = 2 + g.boss.form();
            double turn = (t - 20) * .052 * g.side;
            if (t < 104) {
                g.mob.setYRot(g.mob.getYRot() + 9 * g.side);
                if (t % 3 == 0) {
                    for (int i = 0; i < arms; i++) {
                        Vec3 way = g.heading.yRot((float) (turn + i * Math.TAU / arms));
                        g.shot(g.mob.position().add(way).add(0, 1.15, 0), way.scale(.8), .22, 4, 24, BULLET, false);
                    }
                    g.sound(CombatSounds.GUN_UZI.get(), 1.3f, .95f + .1f * (t % 2));
                }
            }
            if (t == 106) { g.pose("=hit3@3", 0, 8, 20); g.glint(8, true); }
            if (t == 114) { g.sound(CombatSounds.GUN_BURST.get(), 2, .8f); g.shock(g.mob.position(), 15, .62, 7); }
            return t < 128;
        }
    }.stubborn().reaches();

    /** The sand grows longer than it was. She is out there, and then she is here. */
    private static final BossArt BOIUNA = new BossArt("boiuna", 0, 30, 11, 340, 2, 1) {
        @Override void begin(MasterGoal g) { g.pose("=skill6@14", 0, 18, 120); g.sound(CombatSounds.BOIUNA_RISE.get(), 3, .7f); g.fx(Kind.QUAKE, g.mob.position(), g.mob.position(), .6, 1, 20, false); g.heading = dir(g.roll(63) / 10.); }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            int runs = 3 + g.boss.phase(), step = 22;
            for (int i = 0; i < runs; i++) if (t == 8 + i * step) {
                Vec3[] way = ArtKit.chord(g, ahead(g, g.enemy, 8), g.heading.yRot(i * 2.2f));
                g.beam(way[i % 2], way[1 - i % 2], 1.9, 10, 24, SNAKE);
                g.later(24, () -> { g.sound(CombatSounds.SNAKE_RUSH.get(), 2.6f, .6f); g.fx(Kind.QUAKE, way[0], way[0], .7, 1, 8, false); });
            }
            int end = 8 + runs * step + 6;
            if (t == end) { g.pose("=skill7@24", 0, 26, 40); g.mark = ahead(g, g.enemy, 7); ArtKit.spot(g, g.mark, 4.6, 27, 13, JAWS, 20, CombatSounds.BOIUNA_BITE); }
            return t < end + 44;
        }
    }.reaches().stubborn();

    private static void cannon(MasterGoal g, int warn) {
        Vec3 way = g.towards(ahead(g, g.enemy, 6));
        g.heading = way;
        g.locked = true;
        g.mark = ArtKit.chord(g, g.mob.position(), way)[1];
        g.beam(g.mob.position(), g.mark, 3.2, 14, warn, CANNON);
        g.later(warn, () -> { g.sound(CombatSounds.BOIUNA_FIRE.get(), 4, .8f); g.fx(Kind.QUAKE, g.mark, g.mark, 1.6, 1, 16, false); });
    }

    /** All six, the snake, the sun straight above, and the one bullet she had kept for a better day. */
    private static final BossArt LAST_BULLET = new BossArt("ultima_bala", 0, 99, 0, 0, 2, 3) {
        @Override void begin(MasterGoal g) {
            g.mob.setPos(g.boss.trial.middle());
            g.pose("=skill7@24", 0, 24, 46);
            g.sound(CombatSounds.BOIUNA_RISE.get(), 4, .6f);
            g.fx(Kind.RISE, g.mob.position(), g.mob.position(), 10, 1, 24, false);
            g.beat = g.roll(6);
        }
        @Override boolean run(MasterGoal g, int t) {
            Vec3 mid = g.boss.trial.middle();
            g.mob.setDeltaMovement(Vec3.ZERO);
            // The drum turns faster each time, and between two chambers the snake passes.
            int[] at = {26, 60, 91, 119, 145, 169};
            for (int i = 0; i < at.length; i++) if (t == at[i]) {
                int warn = 30 - i * 2;
                g.beat = (g.beat + 2 + g.roll(3)) % 6;
                g.drum(mid, i * .4, 6, g.beat, 17, warn, 9);
                g.pose("=flair@17", 0, warn - 5, warn + 2);
                g.sound(CombatSounds.GUN_SPIN.get(), 3, .7f + .08f * i);
                g.later(warn, () -> { g.sound(CombatSounds.GUN_HEAVY.get(), 3, .8f); g.fx(Kind.QUAKE, mid, mid, .9, 1, 8, false); });
            }
            for (int i = 0; i < 3; i++) {
                int k = t - 206 - i * 62;
                if (k == 0) { g.locked = false; g.pose("=skill7@46", 0, 36, 50); g.sound(CombatSounds.BOIUNA_CHARGE.get(), 3, .8f + .1f * i); }
                if (k == 4) cannon(g, 32);
                if (k == 40) ArtKit.spot(g, ahead(g, g.enemy, 6), 5, 22, 12, JAWS, 18, CombatSounds.BOIUNA_BITE);
            }
            int noon = 396;
            if (t == noon) { g.locked = false; g.pose("=flair@17", 0, 17, 52); g.call(7, 44); g.sound(CombatSounds.HOLSTER.get(), 3, .8f); }
            if (t == noon + 44) { g.pose("=skill1@9", 0, 14, 40); g.glint(14, false); g.call(8, 18); g.sound(SoundEvents.BELL_BLOCK, 3, 1.5f); }
            if (t == noon + 58) {
                g.worth = 90;
                Vec3 from = ArtKit.hand(g, 1);
                g.sound(CombatSounds.GUN_BOTH.get(), 4, .6f);
                g.fx(Kind.QUAKE, mid, mid, 1.2, 1, 12, false);
                g.shot(from, ArtKit.aim(g, from, g.enemy.position(), 1.9), .6, 16, 19, FANG, false);
            }
            return t < noon + 90;
        }
    }.stubborn();

    /** Brass and lead come down again. */
    private static void sky(MasterGoal g) {
        for (ServerPlayer p : g.boss.prey()) {
            g.bolt(ahead(g, p, 9), 24, 1.9, 6);
            g.bolt(floor(g, p.position().add(dir(g.roll(63) / 10.).scale(4 + g.roll(7)))), 29, 1.9, 6);
        }
        if (g.roll(3) == 0) ArtKit.spot(g, ahead(g, g.enemy, 10), 3, 30, 8, JAWS, 14, CombatSounds.SNAKE_BITE);
    }

    static final Moves MOVES = new Moves(List.of(FEINT, KATA, KATA_FULL, FAN, NOON, DRUM, COINS, RECOIL, VIPERS, CAROUSEL, BOIUNA), LAST_BULLET, PistolasArts::sky);
}
