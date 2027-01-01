package fightingarts.client;

import fightingarts.CombatFeedback.Cue;
import fightingarts.CombatPresentationConfig;
import fightingarts.CombatSounds;
import fightingarts.FightingArts;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

/**
 * The mix of a fight. An impact frame has a sound as strong and as long as its drawings, and the rest of the world steps
 * back while it lasts. Ten blows of one tick sound like a few and not like a wall of noise.
 */
public final class CombatMix {
    private static final Minecraft MC = Minecraft.getInstance();
    /** The world under a strong frame, and how long it takes to come back, by size. */
    private static final float[] LOW = {.72f, .40f, .18f};
    private static final double[] BACK = {.12, .30, .65};
    private static final int SAME = 3;
    private static final long CROWD = 90_000_000L;

    private static long from, until, back;
    private static float low = 1, shown = 1;
    private static final Map<ResourceLocation, ArrayDeque<Long>> CROWDED = new HashMap<>();

    private CombatMix() {}

    static void clear() {
        from = until = back = 0;
        low = 1;
        CROWDED.clear();
    }

    /**
     * The sound of the drawings that are about to appear.
     *
     * @param seen false when the player has the drawings turned off. The blow keeps a weight then, one step lighter
     */
    static void frame(Cue cue, ImpactFrames.Series series, ImpactFrames.Size size, double seconds, boolean seen) {
        int weight = size.ordinal();
        if (!seen && weight == 0) return;
        SoundEvent sound = seen ? CombatSounds.frame(series.sound()) : CombatSounds.frame(weight == 2 ? "medium_a" : "light_a");
        // On both ears and with no distance: the scene stopped for whoever hears this.
        MC.getSoundManager().play(new SimpleSoundInstance(sound.getLocation(), SoundSource.PLAYERS, 1, 1, RandomSource.create(cue.sequence()),
                false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
        if (!seen) return;
        long now = CombatFeedbackClient.CLOCK.getAsLong();
        from = now;
        until = now + (long) (seconds * 1e9);
        back = until + (long) (BACK[weight] * 1e9);
        low = LOW[weight];
    }

    /** How loud everything else is now. */
    public static float level() {
        if (back == 0 || !CombatPresentationConfig.FRAME_HUSH.get()) return 1;
        long now = CombatFeedbackClient.CLOCK.getAsLong();
        if (now < from || now >= back) return 1;
        if (now < until) return low;
        double t = (now - until) / (double) (back - until);
        return (float) (low + (1 - low) * t * t * (3 - 2 * t));
    }

    /** What one sound keeps of its volume. */
    public static float gain(SoundInstance sound) {
        float level = level();
        if (level == 1 || sound == null || spared(sound)) return 1;
        return level;
    }

    private static boolean spared(SoundInstance sound) {
        var source = sound.getSource();
        if (source == SoundSource.MASTER || source == SoundSource.VOICE) return true;
        return sound.getLocation().getNamespace().equals(FightingArts.MOD_ID) && sound.getLocation().getPath().startsWith("frame_");
    }

    /** Once for every picture: the sounds that are already playing follow the level. */
    static void update() {
        float now = level();
        if (Math.abs(now - shown) < .02f && (now != 1 || shown == 1)) return;
        shown = now;
        MC.getSoundManager().updateSourceVolume(SoundSource.PLAYERS, MC.options.getSoundSourceVolume(SoundSource.PLAYERS));
    }

    /** The bolts of the styles are marked as silent. The game would play the thunder anyway. */
    private static boolean ownBolt(SoundInstance sound) {
        return MC.level != null && !MC.level.getEntitiesOfClass(LightningBolt.class, AABB.ofSize(new Vec3(sound.getX(), sound.getY(), sound.getZ()), 2, 2, 2),
                Entity::isSilent).isEmpty();
    }

    /** The fourth of the same sound in one breath adds noise and no news. */
    static void crowd(PlaySoundEvent event) {
        var sound = event.getSound();
        if (sound == null) return;
        long now = CombatFeedbackClient.CLOCK.getAsLong();
        if (!sound.getLocation().getNamespace().equals(FightingArts.MOD_ID)) {
            // The bolt of a style has its own voice. The thunder of the game is as loud across the whole world.
            if (sound.getLocation().getPath().startsWith("entity.lightning_bolt") && ownBolt(sound)) event.setSound(null);
            return;
        }
        var times = CROWDED.computeIfAbsent(sound.getLocation(), id -> new ArrayDeque<>());
        while (!times.isEmpty() && (now - times.peekFirst() > CROWD || now < times.peekFirst())) times.removeFirst();
        if (times.size() >= SAME) event.setSound(null);
        else times.addLast(now);
    }
}
