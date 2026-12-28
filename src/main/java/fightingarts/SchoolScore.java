package fightingarts;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The pose compiler reads this same score. Times are absolute ticks from key-down. */
final class SchoolScore {
    record Beat(int length, int tick, char gesture, double reach, double width, double damage) {}
    private final Map<String, List<Beat>> clips = new HashMap<>();

    SchoolScore(String name) {
        try (var in = new BufferedReader(new InputStreamReader(SchoolScore.class.getResourceAsStream(
                "/assets/fightingarts/styles/" + name + "_score.csv"), StandardCharsets.UTF_8))) {
            in.readLine();
            for (String line; (line = in.readLine()) != null;) {
                String[] row = line.split(",");
                clips.computeIfAbsent(row[0], k -> new ArrayList<>()).add(new Beat(Integer.parseInt(row[1]),
                        Integer.parseInt(row[2]), row[3].charAt(0), Double.parseDouble(row[4]),
                        Double.parseDouble(row[5]), Double.parseDouble(row[6])));
            }
        } catch (java.io.IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    List<Beat> beats(int action, int combo, boolean awake) {
        return clips.get(action == 10 ? "hit" + combo : "skill" + action + (awake && action <= 3 ? "_awake" : ""));
    }

    int release(int action, int combo, boolean awake) {
        if (action == 0 || action == 4 || action == 7 || action > 10) return Integer.MAX_VALUE;
        return beats(action, combo, awake).getLast().tick + (action == 10 ? 2 : 3);
    }
}

