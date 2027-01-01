package fightingarts;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The own sounds of the styles. tools/art/sons.py builds the files and says where every recording comes from.
 * All of them already have the loudness they need, so 1 is the normal volume. More only carries a sound further.
 */
public final class CombatSounds {
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, FightingArts.MOD_ID);
    private static final Map<String, Supplier<SoundEvent>> FRAMES = new HashMap<>();

    // <sons>
    /** Every style: what passes, what lands, the ground, the walls and the defence. */
    public static final Supplier<SoundEvent> SWING_BLADE = sound("swing_blade"), SWING_HEAVY = sound("swing_heavy"), SWING_KICK = sound("swing_kick"),
            SWING_LIGHT = sound("swing_light"), SWING_PAPER = sound("swing_paper"), HIT_BLADE = sound("hit_blade"), HIT_FIST = sound("hit_fist"),
            HIT_KICK = sound("hit_kick"), HIT_WOOD = sound("hit_wood"), HIT_CRYSTAL = sound("hit_crystal"), HIT_ARROW = sound("hit_arrow"),
            HIT_PAPER = sound("hit_paper"), HIT_BAMBOO = sound("hit_bamboo"), HIT_FIRE = sound("hit_fire"), HIT_HEAVY = sound("hit_heavy"),
            KNOCK = sound("knock"), SLAM = sound("slam"), BLAST = sound("blast"), WALL = sound("wall"), GUARD = sound("guard"), PARRY = sound("parry"),
            DASH = sound("dash"), LEAP = sound("leap"), DIVE = sound("dive"), LAND = sound("land"), FINAL = sound("final");
    /** Santoryu: three swords, a beast, a demon, a storm and the dragons. */
    public static final Supplier<SoundEvent> DRAGON_WAKE = sound("dragon_wake"), DRAGON_ROAR = sound("dragon_roar"), DRAGON_PASS = sound("dragon_pass"),
            DRAGON_BITE = sound("dragon_bite"), DRAGON_CRASH = sound("dragon_crash"), FANG = sound("fang"), FANG_GO = sound("fang_go"),
            BLADE_WAVE = sound("blade_wave"), MOON_CUT = sound("moon_cut"), MOON_ECHO = sound("moon_echo"), DEMON_WIND = sound("demon_wind"),
            DEMON_CUT = sound("demon_cut"), DEMON_THUNDER = sound("demon_thunder"), CRANE = sound("crane"), STORM_RUN = sound("storm_run"),
            STORM_STEP = sound("storm_step"), STORM_CUT = sound("storm_cut"), EYE_OPEN = sound("eye_open"), EYE_CLOSE = sound("eye_close"),
            THREE_SWORDS = sound("three_swords"), SANTORYU_AWAKEN = sound("santoryu_awaken"), SANTORYU_CHARGE = sound("santoryu_charge");
    // </sons>

    /** One for every series of ImpactFrames, cut at the times of its drawings. */
    static {
        plates("light_a"); plates("light_b"); plates("medium_a"); plates("medium_b"); plates("medium_c"); plates("heavy_a"); plates("heavy_b"); plates("cut"); plates("silence");
    }

    private CombatSounds() {}

    private static Supplier<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, name)));
    }

    private static void plates(String series) { FRAMES.put(series, sound("frame_" + series)); }

    /** What an impact frame sounds like, by the name of its series. */
    public static SoundEvent frame(String series) { return FRAMES.get(series).get(); }

    static void register(IEventBus bus) { SOUNDS.register(bus); }

    /** Everybody near hears it at that place. */
    public static void play(Entity actor, Vec3 at, Supplier<SoundEvent> sound, float volume, float pitch) {
        actor.level().playSound(null, at.x, at.y, at.z, sound.get(), actor instanceof Player ? SoundSource.PLAYERS : SoundSource.HOSTILE, volume, Math.clamp(pitch, .5f, 2));
    }

    /** What the weapon of a style sounds like on its way. */
    public static SoundEvent swing(StyleId style) {
        return (switch (style) {
            case ENXADA -> SWING_HEAVY;
            case KUNGFU, FLOWERY, DIABLE -> SWING_KICK;
            case TEATRO -> SWING_PAPER;
            case ESGRIMA -> SWING_LIGHT;
            default -> SWING_BLADE;
        }).get();
    }

    /** What the blows of a style sound like. */
    public static SoundEvent hit(StyleId style, boolean awakened) {
        return (switch (style) {
            case SANTORYU, ESGRIMA, SAQUE -> HIT_BLADE;
            case ENXADA -> HIT_WOOD;
            case MATERIA -> HIT_CRYSTAL;
            case KUNGFU -> HIT_FIST;
            case HIGHWOOD -> HIT_ARROW;
            case TEATRO -> HIT_PAPER;
            case FLOWERY -> HIT_BAMBOO;
            case DIABLE -> awakened ? HIT_FIRE : HIT_KICK;
        }).get();
    }
}
