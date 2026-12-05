package fightingarts;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** Shared clock for authored poses, blade transfers and server-side transitions. */
public final class MatterAnimationTiming {
    public static final double DRAW = .625;
    public static final double COMMON_THROW = 1.95833;
    public static final double COMMON_CATCH = 3.20833;
    public static final double UPGRADE_THROW = .41667;
    public static final double UPGRADE_CATCH = 1.66667;
    public static final double LEFT_AWAKEN_THROW = .29167;
    public static final double RIGHT_AWAKEN_THROW = .41667;
    public static final double CUT_CATCH = 3.29167;
    public static final double MATTER_CATCH = 7.375;
    public static final double MATTER_BLADE_LIGHTNING = .88;
    public static final double HIT_THROW = .16667;
    public static final double HIT_CATCH = 1.125;
    public static final int HIT_RELEASE_TICK = ticks(HIT_THROW);
    public static final int HIT_FLIGHT_TICKS = 14;
    public static final int HIT_IMPACT_RETURN_TICKS = 4;
    public static final double ANGEL_PREPARE = 6;
    public static final int ANGEL_FORM_TICKS = 200;
    private static final double CUT_CAMERA_HOLD = 1.45;
    private static final double MATTER_CAMERA_HOLD = 1;
    private static final JsonObject DURATIONS = load();

    private MatterAnimationTiming() {}

    public static String clip(String phase, StyleMode mode, boolean matter) {
        return switch (phase) {
            case StyleService.SIMPLE_DRAWING -> "enter_mode_simple";
            case "DRAWING" -> "enter_mode_common";
            case "UPGRADING" -> "enter_mode_common2";
            case "SHEATHING" -> mode == StyleMode.SIMPLE ? "exit_mode_simple" : "exit_mode";
            case StyleService.AWAKENING -> matter ? "enter_mode_full_matter" : "enter_mode_full_all_cuts";
            default -> null;
        };
    }

    public static double seconds(String clip) {
        return DURATIONS.get(clip).getAsDouble();
    }

    public static String hitClip(int combo, boolean firstPerson) {
        return (firstPerson ? "fp_hitcombo" : "hit_combo") + combo;
    }

    public static int ticks(double seconds) {
        return (int)Math.ceil(seconds * 20);
    }

    public static int awakeningWaveTick(boolean matter) {
        return ticks(matter ? 3.92 : CUT_CATCH);
    }

    static int phaseTicks(String phase, StyleMode mode, boolean matter) {
        double duration = phaseSeconds(phase, mode, matter);
        return Double.isFinite(duration) ? ticks(duration) : Integer.MAX_VALUE;
    }

    public static double phaseSeconds(String phase, StyleMode mode, boolean matter) {
        String clip = clip(phase, mode, matter);
        if (clip == null) return Double.POSITIVE_INFINITY;
        double hold = switch (phase) {
            case "DRAWING", "UPGRADING" -> EnxadaAnimationTiming.CINEMATIC_HOLD;
            case StyleService.AWAKENING -> matter ? MATTER_CAMERA_HOLD : CUT_CAMERA_HOLD;
            default -> 0;
        };
        return seconds(clip) + hold;
    }

    public static boolean drawn(StyleState state, double age) {
        return switch (state.phase()) {
            case "OFF" -> false;
            case StyleService.SIMPLE_DRAWING, "DRAWING" -> age >= DRAW;
            case "SHEATHING" -> age < (state.mode() == StyleMode.SIMPLE ? .375 : 1.33333);
            default -> true;
        };
    }

    public static boolean cinematicBlade(String phase, boolean matter, boolean left, double age) {
        return age >= cinematicRelease(phase, left) && age < cinematicCatch(phase, matter);
    }

    public static double cinematicRelease(String phase, boolean left) {
        return switch (phase) {
            case "DRAWING" -> COMMON_THROW;
            case "UPGRADING" -> UPGRADE_THROW;
            case StyleService.AWAKENING -> left ? LEFT_AWAKEN_THROW : RIGHT_AWAKEN_THROW;
            default -> Double.POSITIVE_INFINITY;
        };
    }

    public static double cinematicCatch(String phase, boolean matter) {
        return switch (phase) {
            case "DRAWING" -> COMMON_CATCH;
            case "UPGRADING" -> UPGRADE_CATCH;
            case StyleService.AWAKENING -> matter ? MATTER_CATCH : CUT_CATCH;
            default -> Double.NEGATIVE_INFINITY;
        };
    }

    public static double lift(double seconds) {
        return 5.25 * ease((seconds - 4.79) / (7.35 - 4.79))
                * (1 - ease((seconds - 10) / 3.8));
    }

    public static double ease(double progress) {
        double t = Math.clamp(progress, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static JsonObject load() {
        try (var stream = MatterAnimationTiming.class.getResourceAsStream("/assets/fightingarts/styles/matter_timing.json")) {
            if (stream == null) throw new IllegalStateException("Matter animation timings are missing");
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read Matter animation timings", exception);
        }
    }
}
