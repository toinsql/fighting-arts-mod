package fightingarts;

/** The server and all Matter HUD states display the same costs and cooldowns. */
public record MatterSkillSpec(int cost, int cooldownSeconds, boolean sustained, String icon, Aim aim) {
    public enum Aim { NONE, ENTITY, REBUILD, DOMAIN, MARK }
    private static final MatterSkillSpec RECALL = new MatterSkillSpec(75, 10, false, "eye", Aim.MARK);

    private static final MatterSkillSpec[] IRON = {
            new MatterSkillSpec(45, 15, false, "spark", Aim.NONE),
            new MatterSkillSpec(35, 10, false, "blade", Aim.ENTITY),
            new MatterSkillSpec(20, 25, true, "saw", Aim.NONE),
            new MatterSkillSpec(15, 0, false, "hook", Aim.NONE),
            new MatterSkillSpec(35, 30, false, "slash", Aim.NONE),
            RECALL,
            new MatterSkillSpec(75, 30, false, "slash", Aim.NONE)
    };

    private static final MatterSkillSpec[] PEARL = {
            IRON[0],
            new MatterSkillSpec(35, 10, false, "hand", Aim.ENTITY),
            IRON[2],
            new MatterSkillSpec(200, 0, false, "wing", Aim.NONE),
            new MatterSkillSpec(45, 3, false, "rebuild", Aim.REBUILD),
            RECALL,
            new MatterSkillSpec(200, 95, false, "halo", Aim.DOMAIN)
    };

    public static MatterSkillSpec get(int skill, boolean pearl) {
        return (pearl ? PEARL : IRON)[skill - 1];
    }

    public static int skillForSlot(int slot, StyleMode mode, boolean pearl) {
        if (mode == StyleMode.AWAKENED && !pearl) return cutSlot(slot);
        if (!pearl) return slot;
        return switch (slot) {
            case 4 -> 5;
            case 5 -> 6;
            case 6 -> 4;
            default -> slot;
        };
    }

    public static int slotForSkill(int skill, StyleMode mode, boolean pearl) {
        if (mode == StyleMode.AWAKENED && !pearl) return cutSlot(skill);
        if (!pearl) return skill;
        return switch (skill) {
            case 4 -> 6;
            case 5 -> 4;
            case 6 -> 5;
            default -> skill;
        };
    }

    private static int cutSlot(int slot) {
        return switch (slot) {
            case 5 -> 6;
            case 6 -> 5;
            default -> slot;
        };
    }
}
