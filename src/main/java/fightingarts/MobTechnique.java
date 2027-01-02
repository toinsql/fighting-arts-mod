package fightingarts;

import java.util.List;

/** Mob adaptations. Windup is visible and interruptible. Ranges include a lunge where applicable. */
record MobTechnique(String id, int slot, int cost, int cooldown, int windup, double range,
                    float damage, Effect effect, boolean ultimate) {
    enum Effect {
        STRIKE, RUSH, SWEEP, BREAK, LEAP, FLURRY, FOCUS, DRAGON, BLEED, ROOT, BURROW, FIELD,
        RAVEN, SPARK, PULL, SPIN, RECALL, DOMAIN, THROW, PUSH, STUN, WAVE, MIST, POOL, RAIN,
        FAN, ELEMENT, BOUNCE, MARK, PIERCE, GIANT, SLEEP, SILENCE, BLINK, RETREAT, JAWS, CLEAVE, DECOY, CAST
    }

    private static MobTechnique move(String id, int slot, int cost, int cooldown, int windup,
                                     double range, float damage, Effect effect) {
        return new MobTechnique(id, slot, cost, cooldown, windup, range, damage, effect, slot >= 5);
    }

    static final MobTechnique BASIC = move("basic", 0, 0, 14, 5, 2.85, 4, Effect.STRIKE);
    static final MobTechnique BOW = move("bow", 0, 0, 23, 16, 20, 4, Effect.WAVE);
    static final List<MobTechnique> SWORDS = List.of(BASIC,
            move("presas",1,25,200,SantoryuSkills.DASH_PREPARATION_TICKS,8,8,Effect.RUSH),
            move("lua",2,15,300,3,5,7,Effect.SWEEP),
            move("vendaval",3,75,800,43,10,13,Effect.BREAK),
            move("garca",4,20,60,4,8,5,Effect.LEAP),
            move("tempestade",5,25,400,5,7,6,Effect.FLURRY),
            move("olho",6,15,600,3,16,0,Effect.FOCUS),
            move("tres_mares",7,125,1800,40,20,19,Effect.DRAGON));
    static final List<MobTechnique> FARM = List.of(BASIC,
            move("corrida",1,10,300,6,8,5,Effect.RUSH),
            move("ceifa",2,30,200,3,3,6,Effect.BLEED),
            move("colheita",3,50,300,8,6,10,Effect.LEAP),
            move("deslize",4,15,80,3,6,4,Effect.RUSH),
            move("raizes",5,75,400,8,14,6,Effect.ROOT),
            move("enterrar",6,50,400,8,12,7,Effect.BURROW),
            move("campo",7,125,700,13,20,6,Effect.FIELD),
            move("corvo",8,15,160,6,18,5,Effect.RAVEN));
    static final List<MobTechnique> BLADES = List.of(BASIC,
            move("faisca",1,45,300,10,5,8,Effect.SPARK),
            move("corrente",2,35,200,MatterAnimationTiming.HIT_RELEASE_TICK,8,8,Effect.PULL),
            move("giro",3,30,500,6,5,6,Effect.SPIN),
            move("gancho",4,15,60,MatterAnimationTiming.HIT_RELEASE_TICK,10,4,Effect.RUSH),
            move("retorno",5,75,200,3,15,0,Effect.RECALL),
            move("diagonal",6,35,600,18,20,16,Effect.PIERCE),
            move("dominio",7,75,600,MatterAnimationTiming.ticks(MatterAnimationTiming.ANGEL_PREPARE),10,9,Effect.DOMAIN));
    static final List<MobTechnique> FISTS = List.of(BASIC,
            move("barragem",1,15,200,3,3,5,Effect.FLURRY),
            move("chave",2,65,240,22,4,10,Effect.THROW),
            move("palma",2,55,300,3,3,10,Effect.PUSH),
            move("calcanhar",3,50,200,4,3,10,Effect.STUN),
            move("onda",3,35,120,4,14,11,Effect.WAVE),
            move("acrobacia",4,15,100,3,7,4,Effect.LEAP),
            new MobTechnique("afogamento",5,75,300,6,15,4,Effect.MIST,false),
            new MobTechnique("poca",5,75,300,8,14,5,Effect.POOL,false),
            move("dragoes",6,175,600,24,24,10,Effect.DRAGON),
            move("chuva_punhos",6,25,400,2,15,4,Effect.RAIN));
    static final List<MobTechnique> ARCHER = List.of(BOW,
            move("leque",1,30,300,16,18,8,Effect.FAN),
            move("elemental",2,25,240,16,18,6,Effect.ELEMENT),
            move("ricochete",3,40,160,16,18,7,Effect.BOUNCE),
            move("corda",4,15,60,3,8,0,Effect.RECALL),
            move("chuva_flechas",5,75,600,17,20,5,Effect.RAIN),
            move("marca",6,100,1200,4,24,0,Effect.MARK),
            move("suprema",7,125,600,60,25,21,Effect.PIERCE));
    static final List<MobTechnique> RAPIER = List.of(BASIC,
            move("bainha",1,20,60,5,9,5,Effect.STUN),
            move("pauta",2,55,280,11,15,12,Effect.PIERCE),
            move("nevoa",3,35,150,6,19,8,Effect.WAVE),
            move("salto",4,20,90,4,8,6,Effect.LEAP),
            move("alma",5,90,440,Esgrima.REQUIEM_AT[0],14,0,Effect.GIANT),
            move("cantiga",6,60,440,12,10,2,Effect.SLEEP),
            move("silencio",7,180,1800,Esgrima.HUSH_AT,12,15,Effect.SILENCE));

    /** Every one of them ends in another place than it began. The marks of SaqueMob say where. */
    static final List<MobTechnique> SHEATHED = List.of(BASIC,
            move("iai",1,25,90,6,10,8,Effect.BLINK),
            move("recuo",2,30,150,4,3.4,7,Effect.RETREAT),
            move("pisada",3,40,180,Saque.STOMP_AT[0],8,8,Effect.PUSH),
            move("viagem",4,20,160,5,14,3,Effect.BLINK),
            move("ziguezague",5,85,420,Saque.ZIG_FROM,12,3,Effect.BLINK),
            move("boca",6,70,440,12,14,5,Effect.JAWS),
            move("corte_rubro",7,180,1800,34,18,19,Effect.CLEAVE));

    /** Lies first, then the truth: the clicks leave petals, the kick collects them. */
    static final List<MobTechnique> PAPER = List.of(BASIC,
            move("voadora",1,25,130,9,9,7,Effect.RUSH),
            move("duble",2,35,220,4,6,0,Effect.DECOY),
            move("papelao",3,40,240,7,9,0,Effect.DECOY),
            move("nuvem",4,20,160,9,8,6,Effect.LEAP),
            move("elenco",5,85,460,12,11,3,Effect.CAST));

    /** The flash of white comes before every kick, so a guard raised in it throws the fighter down. */
    static final List<MobTechnique> GARDEN = List.of(BASIC,
            move("jarona",1,25,130,12,9,7,Effect.RUSH),
            move("bambuzal",2,35,240,9,8,0,Effect.DECOY),
            move("espinheiro",3,40,260,10,10,0,Effect.DECOY),
            move("vitoria_regia",4,20,160,9,8,6,Effect.LEAP),
            move("amigos",5,85,460,12,11,0,Effect.DECOY));

    /** What a new style's fighters use until the style writes a list of its own. Its clips are skill1, skill2, skill3, leap and hit1 to hit3. */
    static final List<MobTechnique> STARTER = List.of(BASIC,
            move("primeira",1,35,190,8,9,8,Effect.WAVE),
            move("segunda",2,50,280,11,10,11,Effect.PIERCE),
            move("terceira",3,45,260,11,4,8,Effect.BREAK),
            move("salto",4,20,120,9,8,6,Effect.LEAP));

    /** Short arms and heavy hands: he has to be close, and every one of them hurts. The clips are those of Boxe, at the same ticks. */
    static final List<MobTechnique> GLOVES = List.of(BASIC,
            move("shoryuken",1,35,210,Boxe.RISE_AT,3.4,9,Effect.BREAK),
            move("gatling",2,50,260,Boxe.GATLING_AT,3.4,3,Effect.FLURRY),
            move("joelhada",3,45,260,Boxe.KNEE_AT,3.2,8,Effect.STUN),
            move("investida",4,20,150,9,9,6,Effect.RUSH));

    /** Spins around the planted staff, bounces it off the floor and comes down with it. */
    static final List<MobTechnique> STAFF = List.of(BASIC,
            move("mastro",1,30,180,9,3.4,8,Effect.SPIN),
            move("quique",2,24,120,12,11,11,Effect.PIERCE),
            move("estaca",3,35,220,Bastao.PILE_AT,9,10,Effect.LEAP),
            move("salto",4,20,130,9,8,6,Effect.LEAP));

    /** They fight from five steps away: what comes close meets the spinning shield, and what runs comes back on the string. */
    static final List<MobTechnique> SPINNER = List.of(
            move("basic",0,0,15,5,5.2,3,Effect.WAVE),
            move("helice",1,35,190,Yoyo.SHIELD_FROM,3.8,2,Effect.SPIN),
            move("cachorro",2,40,220,Yoyo.UP_AT,7,8,Effect.THROW),
            move("laco",3,30,220,Yoyo.HURL_AT,11,1,Effect.PULL),
            move("salto",4,20,130,9,8,6,Effect.LEAP));

    /** Only kicks: in with three, down from the sky with the heel, and more legs than anyone has. */
    static final List<MobTechnique> KICKS = List.of(BASIC,
            move("mouton",1,30,150,17,8,8,Effect.RUSH),
            move("concasse",2,35,210,9,9,9,Effect.LEAP),
            move("hachis",3,35,220,5,4,2,Effect.FLURRY),
            move("passo_ceu",4,20,150,9,8,6,Effect.LEAP),
            move("mesa_festa",5,85,460,9,4.5,5,Effect.SPIN));

    /** They keep their distance: the recoil throws them away from whoever comes near. */
    static final List<MobTechnique> GUNNER = List.of(
            move("basic",0,0,16,6,17,3,Effect.WAVE),
            move("tiro_duplo",1,35,190,Pistolas.SHOT_AT,20,9,Effect.PIERCE),
            move("ricochete_duplo",2,40,240,Pistolas.ANSWER_AT,16,6,Effect.BOUNCE),
            move("mini_uzi",3,45,300,Pistolas.UZI_FROM,13,1.4f,Effect.FLURRY),
            move("coice",4,20,110,Pistolas.RECOIL_AT,5,5,Effect.RECALL));

    static int awakening(StyleId style) {
        String phase = StyleService.AWAKENING;
        StyleMode mode = StyleMode.AWAKENED;
        return switch (style) {
            case SANTORYU -> StyleService.AWAKEN_ENTRY_TICKS;
            case KUNGFU -> KungFu.duration(phase,mode);
            case ESGRIMA -> Esgrima.duration(phase,mode);
            case SAQUE -> Saque.duration(phase,mode);
            case NUNCHAKU -> Nunchaku.duration(phase,mode);
            case BOXE -> Boxe.duration(phase,mode);
            case PISTOLAS -> Pistolas.duration(phase,mode);
            case BASTAO -> Bastao.duration(phase,mode);
            case YOYO -> Yoyo.duration(phase,mode);
            case DIABLE -> Diable.duration(phase,mode);
            case FLOWERY -> Flowery.duration(phase,mode);
            case TEATRO -> Teatro.duration(phase,mode);
            case HIGHWOOD -> Highwood.duration(phase,mode);
            case ENXADA -> EnxadaAnimationTiming.cinematicTicks("enter_mode_full");
            case MATERIA -> MatterAnimationTiming.phaseTicks(phase,mode,true);
        };
    }

    boolean stanceBound() { return slot == 2 || slot == 3 || slot == 5 || slot == 6; }

    boolean allowed(StyleId style, boolean awake) {
        if (slot == 0) return true;
        var mode = awake ? StyleMode.AWAKENED : StyleMode.COMMON;
        return switch (style) {
            case KUNGFU -> KungFu.enabled(mode,slot);
            case ESGRIMA -> Esgrima.enabled(mode,slot);
            case SAQUE -> awake || slot <= Saque.VOYAGE;
            case NUNCHAKU -> slot <= 4;
            case BOXE -> slot <= 4;
            case PISTOLAS -> slot <= 4;
            case BASTAO -> slot <= 4;
            case YOYO -> slot <= 4;
            case DIABLE -> awake || slot <= Diable.LEAP;
            case FLOWERY -> awake || slot <= Flowery.LEAP;
            case TEATRO -> awake || slot <= Teatro.LEAP;
            default -> awake || !ultimate;
        };
    }

    int contactTick(StyleId style, int combo) {
        if (slot != 0) return windup;
        return switch (style) {
            case KUNGFU -> 3;
            case ESGRIMA -> 2;
            case SAQUE -> Saque.BLOW_AT[1+combo%3];
            case NUNCHAKU -> Nunchaku.BLOW_AT[1+combo%3];
            case BOXE -> Boxe.BLOW_AT[1+combo%3];
            case PISTOLAS -> 4 + Pistolas.BLOW_AT[1+combo%3];
            case BASTAO -> Bastao.BLOW_AT[1+combo%3];
            case YOYO -> Yoyo.BLOW_AT[1+combo%3];
            case DIABLE -> Diable.BLOW_AT[1+combo%3];
            case FLOWERY -> Flowery.BLOW_AT[1+combo%3];
            case TEATRO -> Teatro.BLOW_AT[1+combo%3];
            case MATERIA -> MatterAnimationTiming.HIT_RELEASE_TICK;
            default -> windup;
        };
    }

    // Time until the body is available again, including the follow-through.
    int duration(StyleId style, boolean awake, int combo) {
        // Reserve the full sequence even on a miss. A hit cannot shorten the recovery.
        int end = contactTick(style,combo);
        for (int pulse=0; ; pulse++) {
            int step = interval(pulse,awake);
            if (step <= 0) break;
            end += step;
        }
        return Math.max(end+1, recovery(style,awake,combo));
    }

    boolean airborne() { return effect == Effect.LEAP || id.equals("acrobacia"); }

    double reach(StyleId style) {
        return style==StyleId.MATERIA && slot==0 ? 5 : range;
    }

    private int recovery(StyleId style, boolean awake, int combo) {
        if (slot == 0) return switch (style) {
            case KUNGFU -> KungFu.RECOVERY;
            case ESGRIMA -> Esgrima.RECOVERY[1+combo%3];
            case SAQUE -> Saque.RECOVERY[1+combo%3];
            case NUNCHAKU -> Nunchaku.RECOVERY[1+combo%3];
            case BOXE -> Boxe.RECOVERY[1+combo%3];
            case PISTOLAS -> 8 + Pistolas.RECOVERY[1+combo%3];
            case BASTAO -> Bastao.RECOVERY[1+combo%3];
            case YOYO -> Yoyo.RECOVERY[1+combo%3];
            case DIABLE -> Diable.RECOVERY[1+combo%3];
            case FLOWERY -> Flowery.RECOVERY[1+combo%3];
            case TEATRO -> Teatro.RECOVERY[1+combo%3];
            case MATERIA -> MatterAnimationTiming.HIT_RELEASE_TICK + MatterAnimationTiming.HIT_FLIGHT_TICKS
                    + MatterAnimationTiming.ticks(MatterAnimationTiming.seconds(MatterAnimationTiming.hitClip(1+combo%3,false)+"_final"));
            case HIGHWOOD -> windup + Highwood.ticks("hit_final");
            default -> windup+6;
        };
        return switch (id) {
            case "presas" -> windup + 25;
            case "vendaval","raizes" -> 103;
            case "lua","ceifa","onda" -> 12;
            case "olho","calcanhar","pauta" -> 22;
            case "tres_mares" -> 41;
            case "enterrar" -> 25;
            case "chave" -> 33;
            case "palma" -> 15;
            case "afogamento","poca" -> 14;
            case "dragoes" -> 58;
            case "bainha" -> 13;
            case "nevoa" -> awake ? 23 : 16;
            case "alma" -> Esgrima.REQUIEM_TICKS;
            case "cantiga" -> 44;
            case "silencio" -> 17;
            case "chuva_flechas" -> Highwood.ticks("skill5");
            case "iai","recuo" -> 21;
            case "pisada" -> 24;
            case "ziguezague" -> 34;
            case "boca" -> 32;
            case "corte_rubro" -> 62;
            case "voadora" -> 26;
            case "mouton" -> 30;
            case "gatling", "joelhada" -> 34;
            case "hachis" -> 34;
            case "mesa_festa" -> 58;
            case "jarona" -> 30;
            case "helice" -> 32;
            case "cachorro", "laco" -> 20;
            case "bambuzal","espinheiro","amigos" -> 24;
            case "duble" -> 18;
            case "mini_uzi" -> 40;
            case "ricochete_duplo" -> 20;
            case "coice" -> 22;
            case "papelao" -> 22;
            case "suprema","leque","elemental","ricochete" -> windup + Highwood.ticks("hit_final");
            case "corrente" -> 26;
            case "faisca","gancho" -> 24;
            case "barragem","chuva_punhos","giro","tempestade" -> 32;
            default -> windup + (windup >= 10 ? 13 : 8);
        };
    }

    int interval(int pulse, boolean awake) {
        return switch (id) {
            case "barragem" -> pulse < 5 ? 4 : 0;
            case "gatling" -> pulse < 6 ? Boxe.GATLING_STEP : 0;
            case "hachis" -> pulse < 3 ? 4 : pulse == 3 ? 6 : 0;
            case "mini_uzi" -> pulse < 9 ? 3 : 0;
            case "chuva_punhos" -> pulse < 7 ? 2 : 0;
            case "dragoes" -> pulse == 0 ? 15 : pulse < KungFu.DRAGONS ? 7 : 0;
            case "cantiga" -> pulse < 2 ? 10 : 0;
            case "nevoa" -> awake && pulse < 2 ? 3 : 0;
            case "alma" -> pulse < 2 ? Esgrima.REQUIEM_AT[pulse+1]-Esgrima.REQUIEM_AT[pulse] : 0;
            case "viagem" -> pulse < 4 ? Saque.HOP : 0;
            case "ziguezague" -> pulse < 3 ? 4 : pulse == 3 ? 5 : 0;
            case "boca" -> pulse == 0 ? Saque.BITE_AT-Saque.FANGS_AT : 0;
            case "elenco" -> pulse < StyleCameo.TROUPE - 1 ? 4 : 0;
            case "helice" -> pulse < 4 ? Yoyo.SHIELD_EVERY : 0;
            case "ceifa" -> 0;
            default -> switch (effect) {
                case FLURRY, SPIN, RAIN, POOL, FIELD, RAVEN -> pulse < 2 ? 11 : 0;
                case MIST, DOMAIN -> pulse == 0 ? 11 : 0;
                default -> 0;
            };
        };
    }

    boolean fist() {
        return switch (id) {
            case "palma", "onda", "poca", "chuva_punhos" -> true;
            default -> false;
        };
    }

    // Held techniques pay only for the ticks they actually run.
    int debit(StyleId style, long age) {
        if (slot == 0) return age == 0 ? cost : 0;
        if (style == StyleId.KUNGFU && slot == 1)
            return MatterSkills.drainForTick(KungFu.move(false, 1).energy(), age);
        if (style == StyleId.MATERIA && slot == 3)
            return MatterSkills.drainForTick(MatterSkillSpec.get(3,false).cost(), age);
        if (id.equals("tempestade") || id.equals("deslize") || id.equals("corrida"))
            return age % 2 == 0 ? 1 : 0;
        if (age != 0) return 0;
        return switch (style) {
            case SANTORYU -> SantoryuSkills.COST[slot-1];
            case ESGRIMA -> Esgrima.move(slot).energy();
            case SAQUE, TEATRO -> cost;
            case NUNCHAKU -> cost;
            case BOXE -> cost;
            case PISTOLAS -> cost;
            case BASTAO -> cost;
            case YOYO -> cost;
            case DIABLE -> cost;
            case FLOWERY -> cost;
            case HIGHWOOD -> Highwood.COST[slot];
            case ENXADA -> EnxadaSkills.COST[slot-1];
            case KUNGFU -> KungFu.move(fist(),slot).energy();
            case MATERIA -> MatterSkillSpec.get(matterKey(),id.equals("dominio")).cost();
        };
    }

    private int matterKey() { return slot == 5 ? 6 : slot == 6 ? 5 : slot; }

    int lockTicks(StyleId style) {
        if (slot == 0) return cooldown;
        return switch (style) {
            case KUNGFU -> KungFu.move(fist(),slot).cooldown();
            case ESGRIMA -> Esgrima.move(slot).cooldown();
            case SAQUE, TEATRO -> cooldown;
            case NUNCHAKU -> cooldown;
            case BOXE -> cooldown;
            case PISTOLAS -> cooldown;
            case BASTAO -> cooldown;
            case YOYO -> cooldown;
            case DIABLE -> cooldown;
            case FLOWERY -> cooldown;
            case ENXADA -> EnxadaSkills.COOLDOWN[slot-1];
            case SANTORYU -> SantoryuSkills.COOLDOWN[slot-1];
            case MATERIA -> Math.max(1,20 * MatterSkillSpec.get(matterKey(),id.equals("dominio")).cooldownSeconds());
            case HIGHWOOD -> slot == 4 ? 20 : cooldown;
        };
    }

    static List<MobTechnique> kit(StyleId style) {
        return switch (style) {
            case SANTORYU -> SWORDS;
            case MATERIA -> BLADES;
            case ENXADA -> FARM;
            case KUNGFU -> FISTS;
            case HIGHWOOD -> ARCHER;
            case ESGRIMA -> RAPIER;
            case SAQUE -> SHEATHED;
            case NUNCHAKU -> STARTER;
            case BOXE -> GLOVES;
            case PISTOLAS -> GUNNER;
            case BASTAO -> STAFF;
            case YOYO -> SPINNER;
            case DIABLE -> KICKS;
            case FLOWERY -> GARDEN;
            case TEATRO -> PAPER;
        };
    }
}
