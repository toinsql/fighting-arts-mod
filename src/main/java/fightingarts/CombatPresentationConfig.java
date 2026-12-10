package fightingarts;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class CombatPresentationConfig {
    public enum Profile { STANDARD, REDUCED, OFF }

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.EnumValue<Profile> PROFILE;
    public static final ModConfigSpec.DoubleValue CAMERA;
    public static final ModConfigSpec.BooleanValue IMPACT_FRAMES;
    public static final ModConfigSpec.BooleanValue POST_PROCESSING;

    static {
        var builder = new ModConfigSpec.Builder();
        PROFILE = builder.translation("fightingarts.config.profile").defineEnum("profile", Profile.STANDARD);
        CAMERA = builder.translation("fightingarts.config.camera").defineInRange("camera", 1.0, 0.0, 1.0);
        IMPACT_FRAMES = builder.translation("fightingarts.config.impactFrames").define("impactFrames", true);
        POST_PROCESSING = builder.translation("fightingarts.config.postProcessing").define("postProcessing", true);
        SPEC = builder.build();
    }

    private CombatPresentationConfig() {}
}
