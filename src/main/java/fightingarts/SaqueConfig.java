package fightingarts;

import net.neoforged.neoforge.common.ModConfigSpec;

/** O que o dono do servidor pode mudar na skill 7. Arquivo: serverconfig/fightingarts-saque.toml. */
public final class SaqueConfig {
    static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue CUTS, SHIPS;
    private static final ModConfigSpec.IntValue FAR, DEPTH, PIECE, SECONDS;

    static {
        var b = new ModConfigSpec.Builder();
        CUTS = b.comment("The seventh skill of the katana style really cuts blocks. Off: it only hurts.").define("cutBlocks", true);
        SHIPS = b.comment("It also cuts planks, logs and iron of ships (Sable). Toin's Sable Seas can rebuild them after the battle.").define("cutShips", true);
        FAR = b.comment("How far it reaches, in blocks.").defineInRange("reach", 40, 8, 64);
        DEPTH = b.comment("How many solid blocks in a row it goes through before a hill stops it.").defineInRange("depth", 16, 1, 64);
        PIECE = b.comment("Largest severed piece that falls, in blocks. Larger ones keep standing with the cut in them. 0 lets nothing fall.").defineInRange("largestPiece", 2400, 0, 6000);
        SECONDS = b.comment("Cooldown in seconds.").defineInRange("cooldown", 300, 5, 7200);
        SPEC = b.build();
    }

    private SaqueConfig() {}

    private static <T> T read(ModConfigSpec.ConfigValue<T> value) { return SPEC.isLoaded() ? value.get() : value.getDefault(); }

    static boolean cuts() { return read(CUTS); }
    static boolean ships() { return read(SHIPS); }
    public static int far() { return read(FAR); }
    static int depth() { return read(DEPTH); }
    static int piece() { return read(PIECE); }
    static int cooldown() { return read(SECONDS) * 20; }
}
