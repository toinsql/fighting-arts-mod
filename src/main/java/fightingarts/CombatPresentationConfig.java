package fightingarts;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class CombatPresentationConfig {
    public enum Profile { STANDARD, REDUCED, OFF }

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.EnumValue<Profile> PROFILE;
    public static final ModConfigSpec.DoubleValue CAMERA;
    public static final ModConfigSpec.BooleanValue IMPACT_FRAMES;
    public static final ModConfigSpec.BooleanValue CALM_FRAMES;
    public static final ModConfigSpec.BooleanValue POST_PROCESSING;
    public static final ModConfigSpec.BooleanValue FINAL_BLOW;
    public static final ModConfigSpec.BooleanValue BODY_SQUASH;
    public static final ModConfigSpec.BooleanValue FRAME_HUSH;

    static {
        var builder = new ModConfigSpec.Builder();
        PROFILE = builder.translation("fightingarts.config.profile").defineEnum("profile", Profile.STANDARD);
        CAMERA = builder.translation("fightingarts.config.camera").defineInRange("camera", 1.0, 0.0, 1.0);
        IMPACT_FRAMES = builder.translation("fightingarts.config.impactFrames").define("impactFrames", true);
        CALM_FRAMES = builder.translation("fightingarts.config.calmFrames")
                .comment("One still picture instead of the black and white flashes. Also on when the game hides lightning flashes.")
                .define("calmFrames", false);
        POST_PROCESSING = builder.translation("fightingarts.config.postProcessing").define("postProcessing", true);
        FINAL_BLOW = builder.translation("fightingarts.config.finalBlow").comment("The last enemy of a fight falls in slow motion.").define("finalBlow", true);
        BODY_SQUASH = builder.translation("fightingarts.config.bodySquash").comment("Bodies give a little when they are hit.").define("bodySquash", true);
        FRAME_HUSH = builder.translation("fightingarts.config.frameHush").comment("The other sounds step back while an impact frame stands.").define("frameHush", true);
        SPEC = builder.build();
    }

    private CombatPresentationConfig() {}
}
