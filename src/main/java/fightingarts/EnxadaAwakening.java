package fightingarts;

/** Shared clock for the Enxada awakening choreography. */
public final class EnxadaAwakening {
    public static final int CONTROL_TICKS = EnxadaAnimationTiming.cinematicTicks("enter_mode_full");
    public static final double EFFECT_END = CONTROL_TICKS / 20.0 + 1;
    public static final double LIFT_START = 3.08;
    public static final double BEAM_START = 5.25;
    public static final double DESCENT_START = 7;
    public static final double BEAM_END = DESCENT_START;
    public static final double LANDING = EnxadaAnimationTiming.seconds("enter_mode_full");
    public static final int IMPACT_TICK = 105;
    public static final double[] PULSES = {
            1.58, 2.54, 3.08, 3.42, 3.67, 3.92, 4.04, 4.17,
            4.29, 4.42, 4.58, 4.67, 4.79, 4.92, 5.04, 5.17
    };

    private EnxadaAwakening() {}

    public static double seconds(double ticks) { return Math.max(0, ticks) / 20; }

    public static double ease(double progress) {
        double t = Math.clamp(progress, 0, 1);
        return t * t * (3 - 2 * t);
    }

    public static double height(double age) {
        if (age <= 4.79) return 8 * ease((age - LIFT_START) / (4.79 - LIFT_START));
        if (age <= DESCENT_START) return 8;
        return 8 * (1 - ease((age - DESCENT_START) / Math.max(.05, LANDING - DESCENT_START)));
    }
}
