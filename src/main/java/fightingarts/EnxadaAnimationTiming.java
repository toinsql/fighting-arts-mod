package fightingarts;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** Clip durations exported from the authored animation project. */
public final class EnxadaAnimationTiming {
    public static final double CINEMATIC_HOLD = 1.25;
    private static final JsonObject DURATIONS = load();

    private EnxadaAnimationTiming() {}

    public static String transition(String phase, StyleMode mode) {
        return switch (phase) {
            case "DRAWING" -> "enter_mode_common";
            case "UPGRADING" -> "enter_mode_common2";
            case StyleService.SIMPLE_DRAWING -> "enter_mode_simple";
            case StyleService.AWAKENING -> "enter_mode_full";
            case "SHEATHING" -> mode == StyleMode.SIMPLE ? "exit_mode_simple" : "exit_mode";
            default -> null;
        };
    }

    public static double seconds(String clip) {
        return DURATIONS.get(clip).getAsDouble();
    }

    public static int ticks(String clip) {
        return (int)Math.ceil(seconds(clip) * 20);
    }

    public static int cinematicTicks(String clip) {
        return (int)Math.ceil((seconds(clip) + CINEMATIC_HOLD) * 20);
    }

    private static JsonObject load() {
        try (var stream = EnxadaAnimationTiming.class.getResourceAsStream("/assets/fightingarts/styles/enxada_timing.json")) {
            if (stream == null) throw new IllegalStateException("Enxada animation timings are missing");
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read Enxada animation timings", exception);
        }
    }
}
