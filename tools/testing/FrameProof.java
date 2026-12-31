package fightingarts;

import com.mojang.blaze3d.platform.NativeImage;
import fightingarts.client.CombatFeedbackClient;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.client.Screenshot;

/** Reads the drawing of an impact frame that is on the screen: pure ink and paper, and still while the same drawing lasts. */
final class FrameProof {
    static final Set<String> SEEN = new TreeSet<>();
    private static final Set<String> TWO = Set.of("white", "black", "bodies", "rays", "streaks", "burst", "crown", "tones", "cut", "glass");
    private static final Set<String> GREYS = Set.of("sketch", "negative");
    private static String last = "";
    private static long hash;
    static int replays;
    private static long began;

    private FrameProof() {}

    static String kind() {
        String plate = CombatFeedbackClient.plate();
        return plate.isEmpty() ? "" : plate.substring(3);
    }

    /** A drawing with both ink and paper on it. */
    static boolean drawn() { return TWO.contains(kind()) && !kind().equals("white") && !kind().equals("black"); }

    /** The name of the drawing, or nothing while the game goes on. */
    static String read() {
        String plate = CombatFeedbackClient.plate();
        if (plate.isEmpty()) return last = "";
        String kind = kind();
        try (NativeImage image = Screenshot.takeScreenshot(CombatFeedbackClient.picture())) {
            long now = 1;
            boolean dark = false, light = false;
            for (int y = 0; y < image.getHeight(); y += 2) for (int x = 0; x < image.getWidth(); x += 2) {
                int c = image.getPixelRGBA(x, y) & 0xffffff;
                now = now * 31 + c;
                dark |= c == 0;
                light |= c == 0xffffff;
                if (TWO.contains(kind) && c != 0 && c != 0xffffff || GREYS.contains(kind) && ((c & 255) != (c >> 8 & 255) || (c & 255) != (c >> 16)))
                    throw new AssertionError("FA-FRAME FAIL " + plate + " has the colour #" + Integer.toHexString(c));
            }
            if (drawn() && !(dark && light)) throw new AssertionError("FA-FRAME FAIL " + plate + " is empty");
            if (plate.equals(last)) {
                if (hash != now) throw new AssertionError("FA-FRAME FAIL " + plate + " moved while it was on the screen");
                replays++;
            }
            last = plate;
            hash = now;
        }
        long time = System.nanoTime();
        if (plate.startsWith("00")) began = time;
        System.out.printf("FA-FRAME-TIME %s at %d ms%n", plate, (time - began) / 1_000_000);
        if (SEEN.add(kind)) System.out.println("FA-FRAME " + plate + " of " + SEEN);
        return plate;
    }
}
