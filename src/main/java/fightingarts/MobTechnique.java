package fightingarts;

import java.util.List;

/** Mob adaptations. Windup is visible and interruptible. Ranges include a lunge where applicable. */
record MobTechnique(String id, int slot, int cost, int cooldown, int windup, double range,
                    float damage, Effect effect, boolean ultimate) {
    enum Effect {
        STRIKE, RUSH, SWEEP, BREAK, LEAP, FLURRY, FOCUS, DRAGON, BLEED, ROOT, BURROW, FIELD,
        RAVEN, SPARK, PULL, SPIN, RECALL, DOMAIN, THROW, PUSH, STUN, WAVE, MIST, POOL, RAIN,
        FAN, ELEMENT, BOUNCE, MARK, PIERCE, GIANT, SLEEP, SILENCE
    }

    private static MobTechnique move(String id, int slot, int cost, int cooldown, int windup,
                                     double range, float damage, Effect effect) {
        return new MobTechnique(id, slot, cost, cooldown, windup, range, damage, effect, slot >= 5);
    }

    static final MobTechnique BASIC = move("basic", 0, 0, 14, 5, 2.85, 4, Effect.STRIKE);
    static final MobTechnique BOW = move("bow", 0, 0, 23, 9, 20, 4, Effect.WAVE);
    static final List<MobTechnique> SWORDS = List.of(BASIC,
            move("presas",1,25,200,10,8,8,Effect.RUSH),
            move("lua",2,15,300,4,5,7,Effect.SWEEP),
            move("vendaval",3,75,800,16,10,13,Effect.BREAK),
            move("garca",4,20,60,4,8,5,Effect.LEAP),
            move("tempestade",5,25,400,5,7,6,Effect.FLURRY),
            move("olho",6,15,600,3,16,0,Effect.FOCUS),
            move("tres_mares",7,125,1800,18,20,19,Effect.DRAGON));
    static final List<MobTechnique> FARM = List.of(BASIC,
            move("corrida",1,10,300,6,8,5,Effect.RUSH),
            move("ceifa",2,30,200,5,3,6,Effect.BLEED),
            move("colheita",3,50,300,7,6,10,Effect.LEAP),
            move("deslize",4,15,80,3,6,4,Effect.RUSH),
            move("raizes",5,75,400,8,14,6,Effect.ROOT),
            move("enterrar",6,50,400,9,12,7,Effect.BURROW),
            move("campo",7,125,700,13,20,6,Effect.FIELD),
            move("corvo",8,15,160,6,18,5,Effect.RAVEN));
    static final List<MobTechnique> BLADES = List.of(BASIC,
            move("faisca",1,45,300,7,5,8,Effect.SPARK),
            move("corrente",2,35,200,5,8,8,Effect.PULL),
            move("giro",3,30,500,6,5,6,Effect.SPIN),
            move("gancho",4,15,60,4,10,4,Effect.RUSH),
            move("retorno",5,75,200,3,15,0,Effect.RECALL),
            move("diagonal",6,35,600,10,20,16,Effect.PIERCE),
            move("dominio",7,75,600,12,10,9,Effect.DOMAIN));
    static final List<MobTechnique> FISTS = List.of(BASIC,
            move("barragem",1,15,200,4,3,5,Effect.FLURRY),
            move("chave",2,65,240,6,4,10,Effect.THROW),
            move("palma",2,55,300,5,3,10,Effect.PUSH),
            move("calcanhar",3,50,200,4,3,10,Effect.STUN),
            move("onda",3,35,120,7,14,11,Effect.WAVE),
            move("acrobacia",4,15,100,3,7,4,Effect.LEAP),
            new MobTechnique("afogamento",5,75,300,6,15,4,Effect.MIST,false),
            new MobTechnique("poca",5,75,300,8,14,5,Effect.POOL,false),
            move("dragoes",6,175,600,12,24,10,Effect.DRAGON),
            move("chuva_punhos",6,25,400,5,15,4,Effect.RAIN));
    static final List<MobTechnique> ARCHER = List.of(BOW,
            move("leque",1,30,300,7,18,8,Effect.FAN),
            move("elemental",2,25,240,6,18,6,Effect.ELEMENT),
            move("ricochete",3,40,160,6,18,7,Effect.BOUNCE),
            move("corda",4,15,60,3,8,0,Effect.RECALL),
            move("chuva_flechas",5,75,600,10,20,5,Effect.RAIN),
            move("marca",6,100,1200,4,24,0,Effect.MARK),
            move("suprema",7,125,600,18,25,21,Effect.PIERCE));
    static final List<MobTechnique> RAPIER = List.of(BASIC,
            move("bainha",1,20,60,5,9,5,Effect.STUN),
            move("pauta",2,55,280,10,15,12,Effect.PIERCE),
            move("nevoa",3,35,150,6,19,8,Effect.WAVE),
            move("salto",4,20,90,4,8,6,Effect.LEAP),
            move("alma",5,90,440,6,14,0,Effect.GIANT),
            move("cantiga",6,60,440,9,10,2,Effect.SLEEP),
            move("silencio",7,180,1800,13,12,15,Effect.SILENCE));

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
        };
    }
}
