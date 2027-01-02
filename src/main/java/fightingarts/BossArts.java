package fightingarts;

import java.util.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import fightingarts.MasterNetwork.Fx.Kind;

/** The great moves. The first three belong to every style, so a new master can fight before it has moves of its own. */
final class BossArts {
    private BossArts() {}

    /** Shoulders lie: the blow starts, stops, and comes from the other side. */
    static final BossArt FEINT = new BossArt("finta", 1, 5, 7, 130, 3, 1) {
        @Override void begin(MasterGoal g) { g.pose("basic", 0, 16, 18); g.glint(12, false); }
        @Override boolean run(MasterGoal g, int t) {
            if (t == 7) {
                g.side = -g.side;
                g.heading = g.towards(g.enemy.position()).yRot((float) Math.toRadians(68 * g.side));
                g.pose("dash", 0, 2, 7);
                g.sound(CombatSounds.DASH.get(), 1, 1);
            }
            if (t > 7 && t < 13) g.glide(g.heading, .75);
            if (t == 13) { g.pose("basic", 1, 8, 16); g.glint(8, false); g.worth = 34; }
            if (t > 14 && t < 21 && g.gap() > 1.4) g.glide(g.towards(g.enemy.position()), .42);
            if (t == 18) g.locked = true;
            if (t == 21) { g.cut(3, 130, 6, false); g.fx(Kind.SWEEP, g.mob.position(), g.flat(), 3, 1, 8, false); }
            return t < 30;
        }
    }.slow();

    /** Gathers itself and throws off whoever clings to it. */
    static final BossArt THROW_OFF = new BossArt("repelir", 0, 99, 0, 0, 2, 1) {
        private double r(MasterGoal g) { return 3.4 + g.extra(); }
        @Override void begin(MasterGoal g) {
            g.pose("repelir", 0, 18, 30);
            g.fx(Kind.CIRCLE, g.mob.position(), g.mob.position(), r(g), 1, 18, true);
            g.sound(cry(g.style), 1.6f, .7f);
        }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            if (t == 18) {
                g.fx(Kind.CRASH, g.mob.position(), g.mob.position(), r(g), 1, 18, true);
                g.disc(g.mob.position(), r(g), 7, true, 4);
                for (ServerPlayer p : g.boss.prey()) {
                    if (p.distanceTo(g.mob) > r(g) + 1) continue;
                    Vec3 away = g.towards(p.position());
                    p.setDeltaMovement(away.x * 1.1, .35, away.z * 1.1);
                    p.hurtMarked = true;
                }
            }
            return t < 28;
        }
    }.stubborn();

    /** Gets out of a row of blows. */
    static final BossArt ESCAPE = new BossArt("escapar", 0, 99, 0, 0, 3, 1) {
        @Override void begin(MasterGoal g) {
            g.heading = g.towards(g.enemy.position()).scale(-1).yRot((float) Math.toRadians(35 * (g.roll(2) * 2 - 1)));
            g.pose("dash", 0, 2, 9);
            g.sound(CombatSounds.DASH.get(), 1, .9f);
            CombatFeedback.mob(g.mob, g.style, CombatFeedback.Kind.DASH_START, g.mob.position(), g.heading);
        }
        @Override boolean run(MasterGoal g, int t) {
            if (t < 7) g.glide(g.heading, .95);
            return t < 11;
        }
    };

    /** In the middle of the prey's row the blade comes up, and the answer follows at once. */
    static final BossArt RIPOSTE = new BossArt("resposta", 0, 99, 0, 0, 3, 1) {
        @Override void begin(MasterGoal g) {
            g.guardStart = g.now();
            g.guardUntil = g.now() + 8;
            g.parryUntil = 0;
            g.pose("guard", 0, 0, 8);
            g.sound(CombatSounds.GUARD.get(), 1.2f, .8f);
        }
        @Override boolean run(MasterGoal g, int t) {
            if (t == 7) { g.pose("basic", 1, 9, 18); g.glint(9, false); g.worth = 36; }
            if (t > 8 && t < 15 && g.gap() > 1.2) g.glide(g.towards(g.enemy.position()), .5);
            if (t == 14) g.locked = true;
            if (t == 16) {
                g.sound(CombatSounds.SWING_HEAVY.get(), 1.1f, .9f);
                g.cut(3.4, 150, 7, false);
                g.fx(Kind.SWEEP, g.mob.position(), g.flat(), 3.4, -1, 8, false);
            }
            return t < 24;
        }
    };

    /** The whole floor is cut into strips, then across. There is always a place to stand, but never the same one. */
    static final BossArt THOUSAND = new BossArt("mil_cortes", 0, 99, 9, 340, 3, 2) {
        @Override void begin(MasterGoal g) { g.heading = g.towards(g.enemy.position()).yRot(.4f * (g.roll(3) - 1)); }
        @Override boolean run(MasterGoal g, int t) {
            int waves = g.boss.form() == 0 ? 2 : 3, step = g.boss.form() == 0 ? 26 : 20, warn = g.boss.form() == 0 ? 26 : 22;
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            for (int w = 0; w < waves; w++) {
                if (t != 4 + w * step) continue;
                g.pose(w % 2 == 0 ? heavy(g.style) : "basic", w % 2, warn, warn + 12);
                g.glint(warn, true);
                g.sound(cry(g.style), 1.5f, .7f + .12f * w);
                Vec3 way = g.heading.yRot((float) Math.toRadians(w == 0 ? 0 : w == 1 ? 90 : 45)), aside = new Vec3(-way.z, 0, way.x);
                Vec3 mid = g.boss.trial.middle(), to = g.enemy.position().subtract(mid);
                // One of the strips always runs over the prey.
                double over = to.dot(aside), gap = 5.4, first = over - gap * Math.floor((over + 14) / gap);
                for (double x = first; x < 15; x += gap) {
                    double half = Math.sqrt(Math.max(0, 17.5 * 17.5 - x * x));
                    if (half < 4) continue;
                    Vec3 a = mid.add(aside.scale(x)).subtract(way.scale(half)), b = mid.add(aside.scale(x)).add(way.scale(half));
                    g.fx(Kind.LANE, a, b, 1, 1.35, warn, true);
                    g.later(warn, () -> {
                        g.fx(Kind.CROSSING, a, b, 1, 1.35, 14, true);
                        g.lane(a, b, 1.35, 8, true);
                    });
                }
                g.later(warn, () -> g.sound(slash(g.style), 2.2f, .7f));
            }
            return t < 4 + (waves - 1) * step + warn + 12;
        }
    }.reaches().stubborn();

    /** Up, out of sight, and down where the prey stands. */
    static final BossArt FALL = new BossArt("queda", 4, 16, 9, 260, 3, 2) {
        @Override void begin(MasterGoal g) {
            g.pose(jump(g.style), 0, 9, 46);
            g.sound(g.style == StyleId.SANTORYU ? CombatSounds.CRANE.get() : CombatSounds.LEAP.get(), 1.6f, .8f);
        }
        @Override boolean run(MasterGoal g, int t) {
            var mob = g.mob;
            if (t == 6) { mob.setNoGravity(true); g.fx(Kind.FOLLOW, g.enemy.position(), g.enemy.position(), 3.6, g.enemy.getId(), 30, true); }
            if (t >= 6 && t < 16) mob.setDeltaMovement(0, 1.25, 0);
            if (t >= 16 && t < 30) {
                // High above, it slides over the prey.
                g.mark = g.enemy.position();
                Vec3 up = g.mark.add(0, 13, 0).subtract(mob.position());
                mob.setDeltaMovement(up.scale(.35));
            }
            if (t == 30) g.mark = floor(g, g.mark);
            if (t >= 30 && t < 36) mob.setDeltaMovement(Vec3.ZERO);
            if (t == 33) { g.pose(slam(g.style), 0, 3, 24); g.locked = true; }
            if (t >= 36 && t < 41) {
                Vec3 down = g.mark.subtract(mob.position());
                mob.setDeltaMovement(down.scale(t == 40 ? 1 : .55));
                mob.fallDistance = 0;
            }
            if (t == 41) {
                mob.setNoGravity(false);
                mob.setDeltaMovement(Vec3.ZERO);
                mob.moveTo(g.mark.x, g.mark.y, g.mark.z, mob.getYRot(), mob.getXRot());
                g.fx(Kind.CRASH, g.mark, g.mark, 3.6, 1, 20, true);
                g.fx(Kind.QUAKE, g.mark, g.mark, 1, 1, 12, false);
                g.sound(SoundEvents.GENERIC_EXPLODE.value(), 1.4f, .8f);
                g.disc(g.mark, 3.6, 10, true, 3);
                if (g.boss.form() == 1) g.shock(g.mark, 13, .62, 6);
            }
            return t < 62;
        }
    }.reaches().stubborn();

    static Vec3 floor(MasterGoal g, Vec3 at) {
        Vec3 in = g.boss.trial == null ? at : g.boss.trial.clamp(at);
        return new Vec3(in.x, g.boss.trial == null ? g.mob.getY() : g.boss.trial.floor(), in.z);
    }

    // ------------------------------------------------------------------ how each style does it

    /** The widest swing. */
    static String heavy(StyleId style) {
        return switch (style) {
            case SANTORYU -> "lua";
            case ENXADA -> "ceifa";
            case MATERIA -> "retorno";
            case KUNGFU -> "calcanhar";
            case HIGHWOOD -> "bow";
            case ESGRIMA -> "nevoa";
            case SAQUE -> "iai";
            case TEATRO -> "=hit3@" + Teatro.BLOW_AT[3];
            case FLOWERY -> "=hit3@" + Flowery.BLOW_AT[3];
            case DIABLE -> "=hit3@" + Diable.BLOW_AT[3];
            case NUNCHAKU -> "=hit3@" + Nunchaku.BLOW_AT[3];
            case BOXE -> "=hit3@" + Boxe.BLOW_AT[3];
            case PISTOLAS -> "=hit3@" + Pistolas.BLOW_AT[3];
            case BASTAO -> "=hit3@" + Bastao.BLOW_AT[3];
            case YOYO -> "=hit3@" + Yoyo.BLOW_AT[3];
        };
    }

    static String jump(StyleId style) {
        return switch (style) {
            case SANTORYU -> "garca";
            case ENXADA, MATERIA, KUNGFU, HIGHWOOD -> "=jump@3";
            default -> "=leap@4";
        };
    }

    static String slam(StyleId style) {
        return switch (style) {
            case SANTORYU -> "presas";
            case ENXADA -> "colheita";
            case MATERIA, KUNGFU -> "=hit_falling@4";
            case HIGHWOOD -> "=fall_ground@2";
            default -> "=dive_land@2";
        };
    }

    static net.minecraft.sounds.SoundEvent cry(StyleId style) {
        return (switch (style) {
            case SANTORYU -> CombatSounds.THREE_SWORDS;
            case ENXADA -> CombatSounds.CROW_CALL;
            case MATERIA -> CombatSounds.CHAIN_WHIRL;
            case KUNGFU -> CombatSounds.KATA;
            case HIGHWOOD -> CombatSounds.GALE_CHARGE;
            case ESGRIMA -> CombatSounds.VIOLIN_NOTE;
            case SAQUE -> CombatSounds.COIL;
            case TEATRO -> CombatSounds.STAGE_BELL;
            case FLOWERY -> CombatSounds.PETAL_BELL;
            case DIABLE -> CombatSounds.SHOE_TAP;
            case NUNCHAKU -> CombatSounds.CHUCK_RATTLE;
            case BOXE -> CombatSounds.GLOVE_TAP;
            case PISTOLAS -> CombatSounds.GUN_SPIN;
            case BASTAO -> CombatSounds.STAFF_TAP;
            case YOYO -> CombatSounds.YO_HUM;
        }).get();
    }

    static net.minecraft.sounds.SoundEvent slash(StyleId style) {
        return (switch (style) {
            case SANTORYU -> CombatSounds.FANG;
            case ENXADA -> CombatSounds.HARVEST_WAVE;
            case MATERIA -> CombatSounds.CROSS_CUT;
            case KUNGFU -> CombatSounds.WATER_WAVE;
            case HIGHWOOD -> CombatSounds.GALE_SHOT;
            case ESGRIMA -> CombatSounds.BLADE_WAVE;
            case SAQUE -> CombatSounds.DEEP_CUT;
            case TEATRO -> CombatSounds.PAPER_KICK;
            case FLOWERY -> CombatSounds.PETAL_FAN;
            case DIABLE -> CombatSounds.FLAME_SLASH;
            case NUNCHAKU -> CombatSounds.LINK_SWEEP;
            case BOXE -> CombatSounds.GLOVE_BOOM;
            case PISTOLAS -> CombatSounds.GUN_BOTH;
            case BASTAO -> CombatSounds.STAFF_SLAM;
            case YOYO -> CombatSounds.TORNADO;
        }).get();
    }

    // ------------------------------------------------------------------ the three swords

    private static final int[][] NINE = {{12, 0}, {20, 1}, {28, 0}, {45, 1}, {52, 0}, {59, 1}, {80, 0}, {87, 1}, {104, 2}};
    private static final int[][] SIX = {{12, 0}, {20, 1}, {28, 0}, {46, 1}, {53, 0}, {70, 2}};

    /** Three swords strike three times. The rhythm breaks twice, and who knows it turns the last blow away. */
    private static final BossArt NINE_CUTS = new BossArt("nove_cortes", 0, 7, 11, 240, 3, 1) {
        private int[][] row(MasterGoal g) { return g.boss.form() == 0 && g.boss.phase() == 1 ? SIX : NINE; }
        @Override void begin(MasterGoal g) { g.pose("basic", 0, 12, 20); g.glint(12, false); g.sound(CombatSounds.THREE_SWORDS.get(), 1.4f, .8f); }
        @Override boolean run(MasterGoal g, int t) {
            int[][] row = row(g);
            if (g.beat >= row.length) return t < row[row.length - 1][0] + 16;
            int at = row[g.beat][0];
            boolean last = g.beat == row.length - 1;
            g.locked = at - t <= 2;
            if (at - t <= 8 && at - t > 1 && g.gap() > 1.3) g.glide(g.towards(g.enemy.position()), g.gap() > 3 ? .62 : .34);
            g.worth = last ? 52 : 13;
            if (t == at) {
                g.sound(last ? CombatSounds.SWING_HEAVY.get() : CombatSounds.SWING_BLADE.get(), 1, last ? .7f : .95f + .05f * g.beat);
                g.fx(Kind.SWEEP, g.mob.position(), g.flat(), last ? 4.2 : 3, g.beat % 2 == 0 ? 1 : -1, 8, false);
                g.cut(last ? 4 : 3, last ? 110 : 150, last ? 9 : 3.6, false);
                if (g.boss.form() == 1 && g.boss.phase() >= 2 && g.beat % 3 == 1) g.phantom(8);
                g.beat++;
                if (g.beat < row.length) {
                    int wait = row[g.beat][0] - t;
                    boolean end = g.beat == row.length - 1;
                    g.pose(end ? "lua" : "basic", row[g.beat][1] % 2, wait, wait + (end ? 15 : 8));
                    g.glint(wait, false);
                }
            }
            return true;
        }
    }.stubborn().slow();

    /** The moon leaves the blade and runs over the sand. */
    private static final BossArt BROKEN_MOON = new BossArt("lua_partida", 4, 20, 10, 170, 3, 1) {
        @Override void begin(MasterGoal g) { g.pose("lua", 0, 15, 30); g.glint(15, false); }
        @Override boolean run(MasterGoal g, int t) {
            int waves = g.boss.form() == 0 ? g.boss.phase() : 3;
            int step = 13;
            for (int i = 0; i < waves; i++) {
                int at = 15 + i * step;
                if (i > 0 && t == at - step + 3) { g.pose(i % 2 == 0 ? "lua" : "basic", i % 2, step - 3, step + 12); g.glint(step - 3, false); }
                if (t == at - 2) g.locked = true;
                if (t == at + 1) g.locked = false;
                if (t != at) continue;
                Vec3 way = g.towards(g.enemy.position().add(g.enemy.getDeltaMovement().multiply(4, 0, 4)));
                double high = g.boss.form() == 1 ? 1 : 0;
                Vec3 from = g.mob.position().add(way.scale(1 + high)).add(0, .1, 0);
                g.sound(CombatSounds.FANG.get(), 1.4f, .8f + .1f * i);
                g.crescent(from, way, 1.05, 2.1 + high, 7, 26);
                if (g.boss.form() == 1 && i == waves - 1) {
                    g.crescent(from, way.yRot(.42f), 1.05, 2.6, 6, 24);
                    g.crescent(from, way.yRot(-.42f), 1.05, 2.6, 6, 24);
                }
            }
            return t < 15 + (waves - 1) * step + 16;
        }
    }.reaches();

    /** One step through the whole arena. The cut comes after the body has passed. */
    private static final BossArt CROSSING = new BossArt("travessia", 3, 24, 9, 210, 3, 1) {
        private int lines(MasterGoal g) { return g.boss.form() == 0 ? g.boss.phase() : 2 + g.boss.phase(); }
        @Override void begin(MasterGoal g) { g.beat = 0; }
        @Override boolean run(MasterGoal g, int t) {
            int warn = g.boss.form() == 0 ? 20 : 15, each = warn + 7;
            int i = (t - 1) / each, k = (t - 1) % each;
            if (i >= lines(g)) return k < 14;
            if (k == 0) {
                g.locked = false;
                g.pose("presas", 0, warn, warn + 10);
            }
            if (k == 5) {
                Vec3 way = g.towards(g.enemy.position().add(g.enemy.getDeltaMovement().multiply(5, 0, 5)));
                g.heading = way;
                g.mark = floor(g, g.mob.position().add(way.scale(Math.min(18, g.mob.distanceTo(g.enemy) + 7))));
                g.locked = true;
                g.mob.setYRot((float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90);
                g.fx(Kind.LANE, g.mob.position(), g.mark, 1, 1.3, warn - 5, true);
            }
            if (k == warn) {
                Vec3 from = g.mob.position();
                g.mob.moveTo(g.mark.x, g.mark.y, g.mark.z, g.mob.getYRot(), 0);
                g.mob.setDeltaMovement(Vec3.ZERO);
                g.fx(Kind.CROSSING, from, g.mark, 1, 1.3, 14, true);
                g.sound(CombatSounds.FANG.get(), 1.8f, .7f);
                g.lane(from, g.mark, 1.3, 9, true);
            }
            return true;
        }
    }.reaches().stubborn();

    /** Wind pulls in, and what it has pulled in is cut. */
    private static final BossArt DEMON_WIND = new BossArt("vendaval_rei", 0, 11, 8, 420, 3, 2) {
        @Override void begin(MasterGoal g) {
            g.pose("vendaval", 0, 43, 62);
            g.sound(CombatSounds.STORM_RUN.get(), 1.5f, .7f);
            g.fx(Kind.CIRCLE, g.mob.position(), g.mob.position(), 5.2 + g.boss.form(), 1, 43, true);
            PacketDistributor.sendToPlayersTrackingEntity(g.mob, new SantoryuSkills.Effect(SantoryuSkills.WIND, g.mob.position(), g.flat(), g.mob.getId()));
        }
        @Override boolean run(MasterGoal g, int t) {
            double radius = 5.2 + g.boss.form();
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            if (t > 8 && t < 40) for (ServerPlayer p : g.boss.prey()) {
                Vec3 to = g.mob.position().subtract(p.position()).multiply(1, 0, 1);
                if (to.length() > 14 || to.length() < 1.5) continue;
                // Running gets out of it, standing does not.
                p.push(to.normalize().x * .055, 0, to.normalize().z * .055);
                p.hurtMarked = true;
            }
            if (t == 43) {
                g.sound(SoundEvents.TRIDENT_THUNDER.value(), 1.2f, 1.2f);
                g.fx(Kind.CRASH, g.mob.position(), g.mob.position(), radius, 1, 20, true);
                g.fx(Kind.QUAKE, g.mob.position(), g.mob.position(), 1, 1, 10, false);
                g.disc(g.mob.position(), radius, 12, true, 4);
            }
            return t < 62;
        }
    }.breaks().stubborn();

    /** Three blades go into the floor and the sea comes up three times. */
    private static final BossArt THREE_TIDES = new BossArt("mare_tripla", 0, 15, 10, 330, 2, 1) {
        @Override void begin(MasterGoal g) { g.pose("tres_mares", 0, 22, 66); }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            if (t == 4) g.fx(Kind.CIRCLE, g.mob.position(), g.mob.position(), 3, 1, 18, true);
            if (t == 22 || t == 36 || t == 46) {
                g.sound(SoundEvents.GENERIC_EXPLODE.value(), 1.2f, 1.1f);
                g.sound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.6f, .7f);
                g.fx(Kind.QUAKE, g.mob.position(), g.mob.position(), .8, 1, 8, false);
                if (t == 22) { g.fx(Kind.CRASH, g.mob.position(), g.mob.position(), 3, 1, 20, true); g.disc(g.mob.position(), 3, 9, true, 3); }
                g.shock(g.mob.position(), 19, t == 36 ? .78 : .58, 7);
            }
            return t < 68;
        }
    }.stubborn();

    /** The blades of all who came before fall from the sky, and in the end they answer all at once. */
    private static final BossArt SWORD_RAIN = new BossArt("chuva_laminas", 0, 99, 12, 420, 2, 2) {
        private static final int WARN = 22;
        @Override void begin(MasterGoal g) {
            g.pose("tres_mares", 0, 24, 112);
            g.sound(CombatSounds.THREE_SWORDS.get(), 2, .5f);
            g.fx(Kind.QUAKE, g.mob.position(), g.mob.position(), .6, 1, 20, false);
        }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            for (int w = 0; w < 3; w++) {
                if (t != 10 + w * 18) continue;
                List<Vec3> spots = new ArrayList<>();
                for (ServerPlayer p : g.boss.prey()) {
                    Vec3 at = p.position().add(p.getDeltaMovement().multiply(8, 0, 8));
                    spots.add(floor(g, at));
                    double turn = g.mob.getRandom().nextDouble() * Math.TAU;
                    for (int i = 0; i < 3 && spots.size() < 9; i++) spots.add(floor(g, at.add(Math.cos(turn + i * Math.TAU / 3) * 4.4, 0, Math.sin(turn + i * Math.TAU / 3) * 4.4)));
                }
                int burst = 10 + 2 * 18 + WARN + 30 - t;
                for (Vec3 at : spots) {
                    g.fx(Kind.CIRCLE, at, at, 1.7, 1, WARN, true);
                    g.fx(Kind.BLADE, at, at, 6.5, burst - WARN, WARN, true);
                    g.later(WARN, () -> g.disc(at, 1.7, 8, true, 4));
                    g.later(burst - 20, () -> g.fx(Kind.CIRCLE, at, at, 2.5, 1, 20, true));
                    g.later(burst, () -> { g.fx(Kind.CRASH, at, at, 2.5, 1, 20, true); g.disc(at, 2.5, 8, true, 3); });
                }
                g.later(WARN, () -> { g.sound(CombatSounds.SWING_HEAVY.get(), 2, .5f); g.sound(SoundEvents.ANVIL_LAND, .7f, .6f); });
                if (w == 2) g.later(burst, () -> g.sound(SoundEvents.GENERIC_EXPLODE.value(), 2, .8f));
            }
            return t < 112;
        }
    }.reaches().stubborn();

    /**
     * The last technique, three times and each time with more heads. Every head first marks where it comes down. It may be
     * turned away with the blade or dodged, but not outrun.
     */
    private static final BossArt DRAGON = new BossArt("dragao_final", 0, 99, 0, 0, 2, 3) {
        private static final int WIND = 40, GAP = 74;
        @Override void begin(MasterGoal g) {
            g.beat = 0;
            g.sound(CombatSounds.DRAGON_WAKE.get(), 3, .8f);
        }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            if (t <= 16) {
                // To the middle first: everybody shall see it.
                Vec3 to = g.boss.trial.middle().subtract(g.mob.position()).multiply(1, 0, 1);
                if (t == 1) g.pose("dash", 0, 2, 16);
                g.mob.setDeltaMovement(to.scale(.22).add(0, g.mob.getDeltaMovement().y, 0));
                return true;
            }
            int k = (t - 17) % GAP, wave = (t - 17) / GAP;
            if (wave >= 3) {
                return k < 30;
            }
            if (k == 0) {
                g.pose("tres_mares", 0, WIND, WIND + 26);
                g.sound(CombatSounds.DRAGON_WAKE.get(), 3, .8f + .12f * wave);
                g.fx(Kind.QUAKE, g.mob.position(), g.mob.position(), .7, 1, WIND, false);
            }
            for (int head = 0; head <= wave; head++) if (k == WIND + head * 11) fly(g, head, wave);
            return true;
        }
    }.stubborn();

    private static int flights = 1_000_000_000;

    private static void fly(MasterGoal g, int head, int wave) {
        List<ServerPlayer> prey = g.boss.prey();
        if (prey.isEmpty()) return;
        ServerPlayer aim = prey.get(head % prey.size());
        int id = ++flights;
        Vec3 look = g.towards(aim.position());
        Vec3 side = new Vec3(-look.z, 0, look.x).scale(head == 0 ? 0 : head == 1 ? 1 : -1);
        Vec3 start = g.mob.position().subtract(look.scale(3)).add(side.scale(4)).add(0, -.8, 0);
        Vec3 crest = g.mob.position().add(side.scale(6.5)).add(0, 8.5, 0);
        send(g, new SantoryuSkills.Effect(SantoryuSkills.DRAGON, start, aim.position(), id));
        g.sound(CombatSounds.DRAGON_ROAR.get(), 3.5f, .9f + .1f * head);
        Vec3[] at = {start, Vec3.ZERO};
        boolean[] over = {false};
        Set<UUID> met = new HashSet<>();
        int rise = 13, dive = 34;
        for (int i = 1; i <= rise + dive; i++) {
            int n = i;
            g.later(i, () -> {
                if (over[0]) return;
                Vec3 from = at[0], to;
                if (n <= rise) {
                    double t = n / (double) rise;
                    to = start.lerp(crest, t).add(look.scale(-2.5 * Math.sin(t * Math.PI)));
                    if (n == rise - 4) g.fx(Kind.HEAD, aim.position(), aim.position(), 2.1, aim.getId(), 14, false);
                } else {
                    Vec3 want = aim.getBoundingBox().getCenter().subtract(from).normalize();
                    Vec3 dir = at[1].equals(Vec3.ZERO) ? want : n < rise + 13 ? DragonFlight.steer(at[1], want) : at[1];
                    at[1] = dir;
                    to = from.add(dir.scale(1.15 + wave * .1));
                }
                at[0] = to;
                send(g, new SantoryuSkills.Effect(SantoryuSkills.DRAGON_STEP, from, to, id));
                boolean floor = n > rise && to.y < g.boss.trial.floor() - .2;
                for (ServerPlayer p : g.boss.prey()) {
                    if (n <= rise || met.contains(p.getUUID())) continue;
                    var box = p.getBoundingBox().inflate(1.15);
                    if (!box.contains(to) && box.clip(from, to).isEmpty()) continue;
                    met.add(p.getUUID());
                    boolean guarded = StyleDefense.guarding(p);
                    if (!g.hit(p, 12, false, from.subtract(at[1].scale(2))) && guarded) {
                        // A head that meets the blade breaks on it.
                        g.sound(CombatSounds.PARRY.get(), 2, .7f);
                        over[0] = true;
                    }
                }
                if (over[0] || floor || n == rise + dive) {
                    over[0] = true;
                    send(g, new SantoryuSkills.Effect(SantoryuSkills.DRAGON_IMPACT, to, at[1], id));
                    g.level.playSound(null, to.x, to.y, to.z, CombatSounds.DRAGON_CRASH.get(), net.minecraft.sounds.SoundSource.HOSTILE, 2.5f, 1);
                    g.fx(Kind.QUAKE, to, to, .8, 1, 10, false);
                }
            });
        }
    }

    private static void send(MasterGoal g, CustomPacketPayload packet) { PacketDistributor.sendToPlayersTrackingEntity(g.mob, packet); }

    private static void storm(MasterGoal g) {
        for (ServerPlayer p : g.boss.prey()) {
            Vec3 at = floor(g, p.position().add(p.getDeltaMovement().multiply(9, 0, 9)));
            g.bolt(at, 24, 1.9, 6);
            for (int i = 0; i < 2; i++) {
                double a = g.mob.getRandom().nextDouble() * Math.TAU, r = 4 + g.mob.getRandom().nextDouble() * 8;
                g.bolt(floor(g, p.position().add(Math.cos(a) * r, 0, Math.sin(a) * r)), 24 + i * 5, 1.9, 6);
            }
        }
    }

    /** Everything one style brings to the sand. */
    record Moves(List<BossArt> arts, BossArt last, java.util.function.Consumer<MasterGoal> weather) {}

    private static final Map<StyleId, Moves> ALL = new EnumMap<>(StyleId.class);

    static Moves moves(StyleId style) {
        return ALL.computeIfAbsent(style, s -> switch (s) {
            case SANTORYU -> new Moves(List.of(FEINT, FALL, THOUSAND, NINE_CUTS, BROKEN_MOON, CROSSING, DEMON_WIND, THREE_TIDES, SWORD_RAIN), DRAGON, BossArts::storm);
            case ENXADA -> EnxadaArts.MOVES;
            case DIABLE -> DiableArts.MOVES;
            case NUNCHAKU -> NunchakuArts.MOVES;
            case BOXE -> BoxeArts.MOVES;
            case PISTOLAS -> PistolasArts.MOVES;
            case BASTAO -> BastaoArts.MOVES;
            case YOYO -> YoyoArts.MOVES;
            case KUNGFU -> KungFuArts.MOVES;
            case HIGHWOOD -> HighwoodArts.MOVES;
            case ESGRIMA -> EsgrimaArts.MOVES;
            case SAQUE -> SaqueArts.MOVES;
            case TEATRO -> TeatroArts.MOVES;
            case MATERIA -> MateriaArts.MOVES;
            case FLOWERY -> FloweryArts.MOVES;
        });
    }

    static List<BossArt> of(StyleId style) { return moves(style).arts; }
    /** What the full strength keeps for the end. */
    static BossArt last(StyleId style) { return moves(style).last; }
    /** What the sky does while the full strength is awake. */
    static void weather(MasterGoal g) { moves(g.style).weather.accept(g); }

    /** Where a prey will be in some ticks, still on the sand. */
    static Vec3 ahead(MasterGoal g, net.minecraft.world.entity.LivingEntity p, double ticks) {
        Vec3 v = p.getDeltaMovement();
        return floor(g, p.position().add(v.x * ticks, 0, v.z * ticks));
    }

    /** A spot at random on the sand. */
    static Vec3 anywhere(MasterGoal g, double far) {
        double a = g.mob.getRandom().nextDouble() * Math.TAU, r = far * Math.sqrt(g.mob.getRandom().nextDouble());
        return g.boss.trial.middle().add(Math.cos(a) * r, 0, Math.sin(a) * r);
    }

    static Vec3 dir(double radians) { return new Vec3(Math.cos(radians), 0, Math.sin(radians)); }
}
