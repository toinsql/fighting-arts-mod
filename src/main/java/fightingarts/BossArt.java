package fightingarts;

/** One great move. The same object serves every fight, so what it remembers lives in the {@link MasterGoal}. */
abstract class BossArt {
    final String id;
    final double min, max, weight;
    final int rest;
    private final int forms, phase;
    /** What it is good against. */
    boolean breaks, slow, reaches;
    /** A parry does not end it. */
    boolean stubborn;
    /** Nothing reaches the body while it runs. */
    boolean away;

    /** forms: 1 duel, 2 full strength, 3 both. phase: the first in which it is used. */
    BossArt(String id, double min, double max, double weight, int rest, int forms, int phase) {
        this.id = id;
        this.min = min;
        this.max = max;
        this.weight = weight;
        this.rest = rest;
        this.forms = forms;
        this.phase = phase;
    }

    BossArt breaks() { breaks = true; return this; }
    BossArt slow() { slow = true; return this; }
    BossArt reaches() { reaches = true; return this; }
    BossArt stubborn() { stubborn = true; return this; }

    boolean fits(int form, int now) { return (forms & 1 << form) != 0 && now >= phase && weight > 0; }

    void begin(MasterGoal g) {}

    /** t starts at 1. @return whether it goes on */
    abstract boolean run(MasterGoal g, int t);
}
