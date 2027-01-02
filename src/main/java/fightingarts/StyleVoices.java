package fightingarts;

import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * What a style sounds like while it is drawn, put away and awakened, and the voice of every effect that a style already
 * sends to the clients. A skill sounds like the thing it is.
 */
final class StyleVoices {
    private StyleVoices() {}

    /** The strength gathers before the awakening breaks out. These are the ticks of the recordings. */
    private static final int GATHER = 58;

    static void scene(ServerPlayer p, StyleId style, String phase, StyleMode mode, long age) {
        if (phase.equals("ACTIVE")) return;
        boolean away = phase.equals("SHEATHING"), simple = phase.equals(StyleService.SIMPLE_DRAWING);
        if (phase.equals(StyleService.AWAKENING)) {
            switch (style) {
                case SANTORYU -> awakening(p, age, StyleService.AWAKEN_IMPACT_TICKS, CombatSounds.SANTORYU_CHARGE, CombatSounds.SANTORYU_AWAKEN);
                case ENXADA -> {
                    awakening(p, age, EnxadaAwakening.IMPACT_TICK, CombatSounds.ENXADA_CHARGE, CombatSounds.ENXADA_AWAKEN);
                    // Every pulse pulls a root out of the ground, faster and faster, and he comes down at the end.
                    for (int i = 0; i < EnxadaAwakening.PULSES.length; i++)
                        if (age == Math.round(EnxadaAwakening.PULSES[i] * 20)) say(p, CombatSounds.ROOT_GRAB, 2, .78f + .03f * i);
                    if (age == Math.round(EnxadaAwakening.LANDING * 20)) say(p, CombatSounds.SLAM, 2, .85f);
                }
                case MATERIA -> {
                    awakening(p, age, MatterAnimationTiming.awakeningWaveTick(MatterSkills.matter(p)), CombatSounds.MATERIA_CHARGE, CombatSounds.MATERIA_AWAKEN);
                    // The one with wings is a long scene: they lift the body, the blades land, the iron turns into matter.
                    if (MatterSkills.matter(p)) {
                        if (age == 97) say(p, CombatSounds.MATTER_RISE, 2, 1);
                        if (age == MatterAnimationTiming.ticks(MatterAnimationTiming.MATTER_CATCH)) say(p, CombatSounds.MATTER_STORM, 4, 1);
                        if (age == 202) say(p, CombatSounds.MATTER_FORM, 3, 1);
                        if (age == 310) say(p, CombatSounds.ANGEL_RISE, 4, .92f);
                    }
                }
                case KUNGFU -> awakening(p, age, KungFu.IMPACT, CombatSounds.KUNGFU_CHARGE, CombatSounds.KUNGFU_AWAKEN);
                // The bird falls first.
                case HIGHWOOD -> {
                    if (age == 69) say(p, CombatSounds.HIGHWOOD_CHARGE, 2, 1);
                    if (age == 109) say(p, CombatSounds.HIGHWOOD_AWAKEN, 4, 1);
                }
                case ESGRIMA -> awakening(p, age, Esgrima.IMPACT, CombatSounds.ESGRIMA_CHARGE, CombatSounds.ESGRIMA_AWAKEN);
                case SAQUE -> awakening(p, age, Saque.IMPACT, CombatSounds.SAQUE_CHARGE, CombatSounds.SAQUE_AWAKEN);
                case TEATRO -> awakening(p, age, Teatro.IMPACT, CombatSounds.TEATRO_CHARGE, CombatSounds.TEATRO_AWAKEN);
                case FLOWERY -> awakening(p, age, Flowery.IMPACT, CombatSounds.FLOWERY_CHARGE, CombatSounds.FLOWERY_AWAKEN);
                case NUNCHAKU -> awakening(p, age, Nunchaku.IMPACT, CombatSounds.NUNCHAKU_CHARGE, CombatSounds.NUNCHAKU_AWAKEN);
                case BOXE -> awakening(p, age, Boxe.IMPACT, CombatSounds.BOXE_CHARGE, CombatSounds.BOXE_AWAKEN);
                case PISTOLAS -> awakening(p, age, Pistolas.IMPACT, CombatSounds.PISTOLAS_CHARGE, CombatSounds.PISTOLAS_AWAKEN);
                case BASTAO -> awakening(p, age, Bastao.IMPACT, CombatSounds.BASTAO_CHARGE, CombatSounds.BASTAO_AWAKEN);
                case YOYO -> awakening(p, age, Yoyo.IMPACT, CombatSounds.YOYO_CHARGE, CombatSounds.YOYO_AWAKEN);
                case DIABLE -> awakening(p, age, Diable.IMPACT, CombatSounds.DIABLE_CHARGE, CombatSounds.DIABLE_AWAKEN);
            }
            return;
        }
        float pitch = away ? .88f : simple ? 1.1f : 1;
        switch (style) {
            case SANTORYU -> { if (age == (simple ? 5 : away ? 9 : 14)) say(p, CombatSounds.THREE_SWORDS, 1, pitch); }
            case ENXADA -> { if (age == (simple ? 4 : 8)) say(p, CombatSounds.HOE_TAKE, 1, pitch); }
            case MATERIA -> { if (away && age == 6 || simple && age == 4) say(p, CombatSounds.CHAIN_CATCH, 1, pitch); }
            case HIGHWOOD -> { if (age == 6) say(p, CombatSounds.ARROW_TAKE, 1, pitch); }
            case KUNGFU -> { if (away && age == 6) say(p, CombatSounds.KATA, 1, pitch); }
            case ESGRIMA -> { if (away && age == 8) say(p, CombatSounds.CANE_CLICK, 1, 1); }
            case SAQUE -> { if (away && age == 8) say(p, CombatSounds.SHEATH_SNAP, 1, 1); }
            case TEATRO -> { if (away && age == 6) say(p, CombatSounds.PAGE_FLIP, 1, pitch); }
            case FLOWERY -> { if (away && age == 6) say(p, CombatSounds.PETAL_SKIP, 1, pitch); }
            case BOXE -> { if (away && age == 6) say(p, CombatSounds.GLOVE_TAP, 1, pitch); }
            case DIABLE -> { if (away && age == 6) say(p, CombatSounds.SHOE_TAP, 1, pitch); }
            case NUNCHAKU -> { if (away && age == 8) say(p, CombatSounds.CHUCK_RATTLE, 1, pitch); }
            case PISTOLAS -> { if (away && age == 5) say(p, CombatSounds.GUN_SPIN, 1, 1); if (away && age == 17) say(p, CombatSounds.HOLSTER, 1, .9f); }
            default -> {}
        }
    }

    private static void awakening(ServerPlayer p, long age, int impact, Supplier<SoundEvent> gather, Supplier<SoundEvent> out) {
        if (age == Math.max(1, impact - GATHER)) say(p, gather, 3, 1);
        if (age == impact) say(p, out, 4, 1);
    }

    static void enxada(ServerPlayer p, EnxadaNetwork.Visual type, Vec3 at, int duration, int data) {
        if (duration <= 0) {
            if (type == EnxadaNetwork.Visual.BURIED) CombatSounds.play(p, at, CombatSounds.UNEARTH, 1, 1);
            return;
        }
        Supplier<SoundEvent> sound = switch (type) {
            case BLOOM -> CombatSounds.BLOOM;
            case SLASH -> CombatSounds.HOE_CUT;
            case CHOP -> CombatSounds.HOE_CHOP;
            case THORNS -> CombatSounds.THORNS;
            case ROOT -> data == 2 ? CombatSounds.ROOT_GRAB : null;
            case BURIED -> CombatSounds.BURY;
            case GRABBED -> CombatSounds.HOE_HOOK;
            case SLIDING -> CombatSounds.FURROW;
            case FOG -> data > 0 && data % 60 == 0 ? CombatSounds.CROW_CALL : null;
            case FOG_END -> CombatSounds.FOG_END;
            case SMOKE -> data == 1 ? CombatSounds.CROW_FLUTTER : null;
            case ANIMATION -> data == EnxadaNetwork.Animation.VINES.ordinal() ? CombatSounds.ROOTS
                    : data == EnxadaNetwork.Animation.CHARGE.ordinal() ? CombatSounds.HOE_RUSH : null;
            default -> null;
        };
        if (sound != null) CombatSounds.play(p, at, sound, 1, type == EnxadaNetwork.Visual.CHOP ? 1 + .05f * data : 1);
    }

    static void kungfu(ServerPlayer p, KungFu.Effect type, LivingEntity target, int ticks, Vec3 at) {
        Supplier<SoundEvent> sound = switch (type) {
            case HEEL -> CombatSounds.HEEL;
            case PALM -> CombatSounds.IRON_PALM;
            case WALL -> CombatSounds.WALL;
            case PIN -> CombatSounds.WATER_PIN;
            case SLAM -> CombatSounds.HEAD_SLAM;
            case DROWN -> CombatSounds.DROWN;
            case DRAGONS -> CombatSounds.WATER_DRAGONS;
            case POOL -> CombatSounds.POOL;
            case RISE -> CombatSounds.POOL_BITE;
            case JUMP -> ticks > 10 ? CombatSounds.WATER_LEAP : CombatSounds.LEAP;
            default -> null;
        };
        if (sound == null) return;
        boolean far = type == KungFu.Effect.DRAGONS || type == KungFu.Effect.POOL;
        CombatSounds.play(p, type == KungFu.Effect.DROWN && target != null ? target.position() : at, sound, far ? 2 : 1, 1);
    }

    static void matter(ServerPlayer p, MatterNetwork.Visual type, Vec3 at) {
        switch (type) {
            case CROSS -> CombatSounds.play(p, at, CombatSounds.CROSS_CUT, 2, 1);
            case HAND -> CombatSounds.play(p, at, CombatSounds.WARP_IN, 1, .85f);
            case LIGHTNING -> CombatSounds.play(p, at, CombatSounds.MATTER_BOLT, 2, 1);
            case FIRE -> CombatSounds.play(p, at, CombatSounds.WHITE_FIRE, 1, 1);
            case REBUILD -> CombatSounds.play(p, at, CombatSounds.REBUILD, 2, 1);
            case ANGEL_CHARGE -> CombatSounds.play(p, at, CombatSounds.ANGEL_CHARGE, 3, 1);
            case ANGEL -> CombatSounds.play(p, at, CombatSounds.ANGEL_RISE, 3, 1);
            case BOLT -> CombatSounds.play(p, p.getEyePosition(), CombatSounds.ANGEL_RAY, 2, 1);
            case IRON_ENTRY -> CombatSounds.play(p, at, CombatSounds.IRON_ENTRY, 1, 1);
            default -> {}
        }
    }

    /** The arrow lands, and every element in it answers. */
    static void highwood(ServerPlayer p, Vec3 at, int mask) {
        if ((mask & Highwood.FIRE) != 0) CombatSounds.play(p, at, CombatSounds.ARROW_FIRE, 1, 1);
        if ((mask & Highwood.ICE) != 0) CombatSounds.play(p, at, CombatSounds.ARROW_ICE, 1, 1);
        if ((mask & Highwood.WIND) != 0) CombatSounds.play(p, at, CombatSounds.ARROW_GUST, 1.5f, 1);
        if ((mask & Highwood.LIGHTNING) != 0) CombatSounds.play(p, at, CombatSounds.ARROW_BOLT, 2, 1);
        if ((mask & Highwood.WEB) != 0) CombatSounds.play(p, at, CombatSounds.ARROW_WEB, 1, 1);
    }

    /** A mob has the same voice as a player. */
    static void prepares(Mob mob, MobTechnique move) {
        if (move.id().equals("cantiga")) {
            CombatSounds.follow(mob, CombatSounds.VIOLIN_SONG, 1.5f);
            return;
        }
        Supplier<SoundEvent> sound = switch (move.id()) {
            case "tres_mares" -> CombatSounds.DRAGON_WAKE;
            case "suprema" -> CombatSounds.GALE_CHARGE;
            case "dragoes" -> CombatSounds.WATER_DRAGONS;
            case "chave" -> CombatSounds.LEAP;
            case "dominio" -> CombatSounds.ANGEL_CHARGE;
            case "alma" -> CombatSounds.SOUL_RISE;
            case "corte_rubro" -> CombatSounds.GLINT;
            case "iai", "recuo", "pisada", "viagem", "ziguezague" -> CombatSounds.COIL;
            case "jarona" -> CombatSounds.JARONA;
            case "mouton", "concasse", "hachis", "mesa_festa" -> CombatSounds.SPIN_UP;
            case "voadora" -> CombatSounds.PAPER_KICK;
            case "shoryuken", "joelhada" -> CombatSounds.GLOVE_HEAVY;
            case "investida" -> CombatSounds.DASH_LOW;
            case "tiro_duplo" -> CombatSounds.GUN_CHARGE;
            case "mini_uzi" -> CombatSounds.UZI_TURN;
            case "mastro" -> CombatSounds.POLE_PLANT;
            case "quique" -> CombatSounds.STAFF_THROW;
            case "estaca" -> CombatSounds.LEAP;
            case "helice" -> CombatSounds.YO_WHIRL;
            case "laco" -> CombatSounds.LASSO_THROW;
            default -> null;
        };
        if (sound != null) CombatSounds.play(mob, mob.position(), sound, 1, 1);
    }

    static void lands(Mob mob, StyleId style, MobTechnique move, boolean awake, Vec3 at) {
        int slot = move.slot();
        Supplier<SoundEvent> sound = switch (style) {
            case SANTORYU -> switch (slot) {
                case 1 -> CombatSounds.FANG_GO;
                case 2 -> CombatSounds.MOON_CUT;
                case 3 -> CombatSounds.DEMON_CUT;
                case 4 -> CombatSounds.CRANE;
                case 5 -> CombatSounds.STORM_RUN;
                case 6 -> CombatSounds.EYE_OPEN;
                case 7 -> CombatSounds.DRAGON_ROAR;
                default -> CombatSounds.SWING_BLADE;
            };
            case ENXADA -> switch (slot) {
                case 1, 4 -> CombatSounds.FURROW;
                case 2 -> CombatSounds.HOE_CUT;
                case 3 -> CombatSounds.HOE_CHOP;
                case 5 -> CombatSounds.ROOT_GRAB;
                case 6 -> CombatSounds.BURY;
                case 7 -> CombatSounds.FOG;
                case 8 -> CombatSounds.SCARECROW;
                default -> CombatSounds.SWING_HEAVY;
            };
            case MATERIA -> switch (slot) {
                case 1 -> CombatSounds.BLADE_CLASH;
                case 2 -> CombatSounds.CHAIN_PIN;
                case 3 -> CombatSounds.CROSS_CUT;
                case 4 -> CombatSounds.CHAIN_REEL;
                case 5 -> CombatSounds.MATTER_BOLT;
                case 6 -> CombatSounds.CRYSTAL_CUT;
                case 7 -> CombatSounds.ANGEL_RISE;
                default -> CombatSounds.CHAIN_THROW;
            };
            case KUNGFU -> switch (move.effect()) {
                case THROW -> CombatSounds.HEAD_SLAM;
                case PUSH -> CombatSounds.IRON_PALM;
                case STUN -> CombatSounds.HEEL;
                case WAVE -> CombatSounds.WATER_WAVE;
                case LEAP -> CombatSounds.WATER_LEAP;
                case MIST -> CombatSounds.DROWN;
                case POOL -> CombatSounds.POOL;
                case RAIN -> CombatSounds.WATER_BULLET;
                default -> awake ? CombatSounds.WATER_BLOW : CombatSounds.SWING_KICK;
            };
            case HIGHWOOD -> switch (slot) {
                case 2 -> CombatSounds.ARROW_FIRE;
                case 1 -> CombatSounds.BOW_FAN;
                case 4 -> CombatSounds.ROPE_SHOT;
                case 5 -> CombatSounds.ARROW_RAIN;
                case 6 -> CombatSounds.HAWK_MARK;
                case 7 -> CombatSounds.GALE_SHOT;
                default -> CombatSounds.BOW_SHOT;
            };
            case ESGRIMA -> switch (slot) {
                case 1 -> CombatSounds.GHOST_DASH;
                case 2 -> CombatSounds.PIERCE;
                case 3 -> CombatSounds.GHOST_WAVE;
                case 4 -> CombatSounds.GHOST_LEAP;
                case 5 -> CombatSounds.SOUL_CUT;
                // The song began with the move.
                case 6 -> null;
                case 7 -> CombatSounds.HUSH_OPEN;
                default -> CombatSounds.SWING_LIGHT;
            };
            case BOXE -> switch (slot) {
                case 1 -> awake ? CombatSounds.RISE_FIRE : CombatSounds.RISE;
                case 2 -> CombatSounds.GLOVE_SWING;
                case 3 -> CombatSounds.KNEE_CRACK;
                case 4 -> CombatSounds.GLOVE_BOOM;
                default -> CombatSounds.GLOVE_SWING;
            };
            case PISTOLAS -> switch (slot) {
                case 1 -> CombatSounds.GUN_HEAVY;
                case 2 -> CombatSounds.GUN_RICOCHET;
                case 3 -> CombatSounds.GUN_UZI;
                case 4 -> CombatSounds.GUN_RECOIL;
                default -> CombatSounds.GUN_SHOT;
            };
            case BASTAO -> switch (slot) {
                case 1 -> CombatSounds.POLE_KICK;
                case 2 -> CombatSounds.STAFF_BOUNCE;
                case 3 -> CombatSounds.PILE_HIT;
                case 4 -> CombatSounds.STAFF_SLAM;
                default -> CombatSounds.STAFF_SWING;
            };
            case YOYO -> switch (slot) {
                case 1 -> CombatSounds.YO_GRIND;
                case 2 -> CombatSounds.YO_UP;
                case 3 -> CombatSounds.LASSO_TUG;
                case 4 -> CombatSounds.SLAM;
                default -> CombatSounds.YO_THROW;
            };
            // Their own classes say it.
            default -> null;
        };
        if (sound != null) CombatSounds.play(mob, at, sound, slot == 7 ? 2 : 1, 1);
    }

    static void awakened(Mob mob, StyleId style) {
        Supplier<SoundEvent> sound = switch (style) {
            case SANTORYU -> CombatSounds.SANTORYU_AWAKEN;
            case ENXADA -> CombatSounds.ENXADA_AWAKEN;
            case MATERIA -> CombatSounds.MATERIA_AWAKEN;
            case KUNGFU -> CombatSounds.KUNGFU_AWAKEN;
            case BASTAO -> CombatSounds.BASTAO_AWAKEN;
            case HIGHWOOD -> CombatSounds.HIGHWOOD_AWAKEN;
            case ESGRIMA -> CombatSounds.ESGRIMA_AWAKEN;
            case BOXE -> CombatSounds.BOXE_AWAKEN;
            case PISTOLAS -> CombatSounds.PISTOLAS_AWAKEN;
            case YOYO -> CombatSounds.YOYO_AWAKEN;
            default -> null;
        };
        if (sound != null) CombatSounds.play(mob, mob.position(), sound, 2, 1);
    }

    private static void say(ServerPlayer p, Supplier<SoundEvent> sound, float volume, float pitch) {
        CombatSounds.play(p, p.position(), sound, volume, pitch);
    }
}
