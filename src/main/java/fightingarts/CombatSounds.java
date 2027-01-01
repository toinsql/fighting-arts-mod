package fightingarts;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The own sounds of the combat. tools/art/sons.py makes the files out of nothing but arithmetic, so there is no licence to keep. */
public final class CombatSounds {
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, FightingArts.MOD_ID);

    /** A weapon, a leg or a sheet of cardboard that passes through the air. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SWING_BLADE = sound("swing_blade"), SWING_HEAVY = sound("swing_heavy"),
            SWING_KICK = sound("swing_kick"), SWING_LIGHT = sound("swing_light"), SWING_PAPER = sound("swing_paper");
    /** A blow that lands, by what it lands with. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HIT_BLADE = sound("hit_blade"), HIT_FIST = sound("hit_fist"), HIT_KICK = sound("hit_kick"),
            HIT_WOOD = sound("hit_wood"), HIT_CRYSTAL = sound("hit_crystal"), HIT_ARROW = sound("hit_arrow"), HIT_PAPER = sound("hit_paper"),
            HIT_BAMBOO = sound("hit_bamboo"), HIT_FIRE = sound("hit_fire");
    /** The weight below a heavy blow, a push, the ground, an explosion and a wall. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HIT_HEAVY = sound("hit_heavy"), KNOCK = sound("knock"), SLAM = sound("slam"),
            BLAST = sound("blast"), WALL = sound("wall");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUARD = sound("guard"), PARRY = sound("parry"), DASH = sound("dash"),
            FRAME = sound("frame"), FINAL = sound("final"), COMBO = sound("combo");

    private CombatSounds() {}

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, name)));
    }

    static void register(IEventBus bus) { SOUNDS.register(bus); }

    /** What the weapon of a style sounds like on its way. */
    public static SoundEvent swing(StyleId style) {
        return switch (style) {
            case ENXADA -> SWING_HEAVY.get();
            case KUNGFU, FLOWERY, DIABLE -> SWING_KICK.get();
            case TEATRO -> SWING_PAPER.get();
            case ESGRIMA -> SWING_LIGHT.get();
            default -> SWING_BLADE.get();
        };
    }

    /** What the blows of a style sound like. */
    public static SoundEvent hit(StyleId style, boolean awakened) {
        return switch (style) {
            case SANTORYU, ESGRIMA, SAQUE -> HIT_BLADE.get();
            case TROVOADA -> HIT_BLADE.get();
            case ENXADA -> HIT_WOOD.get();
            case MATERIA -> HIT_CRYSTAL.get();
            case KUNGFU -> HIT_FIST.get();
            case HIGHWOOD -> HIT_ARROW.get();
            case TEATRO -> HIT_PAPER.get();
            case FLOWERY -> HIT_BAMBOO.get();
            case DIABLE -> awakened ? HIT_FIRE.get() : HIT_KICK.get();
        };
    }
}
