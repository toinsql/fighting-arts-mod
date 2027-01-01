package fightingarts;

import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;

/** What a style sounds like while it is drawn, put away and awakened. The ticks are those of the scenes. */
final class StyleVoices {
    private StyleVoices() {}

    static void scene(ServerPlayer p, StyleId style, String phase, StyleMode mode, long age) {
        boolean awakening = phase.equals(StyleService.AWAKENING), away = phase.equals("SHEATHING"), simple = phase.equals(StyleService.SIMPLE_DRAWING);
        if (phase.equals("ACTIVE")) return;
        switch (style) {
            case SANTORYU -> {
                if (awakening) {
                    if (age == 2) say(p, CombatSounds.SANTORYU_CHARGE, 2, 1);
                    if (age == StyleService.AWAKEN_IMPACT_TICKS) say(p, CombatSounds.SANTORYU_AWAKEN, 3, 1);
                } else if (age == (simple ? 5 : away ? 9 : 14)) say(p, CombatSounds.THREE_SWORDS, 1, away ? .86f : simple ? 1.1f : 1);
            }
            default -> {}
        }
    }

    private static void say(ServerPlayer p, Supplier<SoundEvent> sound, float volume, float pitch) {
        CombatSounds.play(p, p.position(), sound, volume, pitch);
    }
}
