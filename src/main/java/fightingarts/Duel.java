package fightingarts;

/** A move that is only for the master as a person, and not for what the master becomes. */
final class Duel extends BossArt {
    private final BossArt real;
    Duel(BossArt real) {
        super(real.id, real.min, real.max, real.weight, real.rest, 1, 1);
        this.real = real;
        breaks = real.breaks;
        slow = real.slow;
        reaches = real.reaches;
        stubborn = real.stubborn;
    }
    @Override boolean fits(int form, int now) { return form == 0 && real.fits(0, now); }
    @Override void begin(MasterGoal g) { real.begin(g); }
    @Override boolean run(MasterGoal g, int t) { return real.run(g, t); }
}
