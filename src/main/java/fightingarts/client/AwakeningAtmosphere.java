package fightingarts.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Combines local awakening scenes for sky, clouds, fog and the world lightmap. */
public final class AwakeningAtmosphere {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final List<Source> SOURCES = new ArrayList<>();
    private static final Sample CLEAR = new Sample(Vec3.ZERO, 0, 0);

    private AwakeningAtmosphere() {}

    static void install() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, AwakeningAtmosphere::fog);
    }

    @FunctionalInterface
    interface Source {
        Sample sample(Vec3 viewer, float partial);
    }

    static void register(Source source) {
        SOURCES.add(source);
    }

    record Profile(Vec3 tint, double radius, double feather) {
        double influence(double distance) {
            return AwakeningEffects.ease((radius - distance) / feather);
        }

        Sample sample(double darkness, double hue) {
            return darkness > 0 ? new Sample(tint, darkness, hue) : CLEAR;
        }
    }

    record Sample(Vec3 tint, double darkness, double hue) {
        Sample strongest(Sample other) {
            if (other.darkness > darkness || (other.darkness == darkness && other.hue > hue)) return other;
            return this;
        }

        Vec3 color(Vec3 original) {
            return darkness == 0 ? original : original.lerp(original.scale(.22).lerp(tint, hue), darkness);
        }
    }

    private static Sample sample(Vec3 position, float partial) {
        if (MC.level == null) return CLEAR;
        Sample sample = CLEAR;
        for (Source source : SOURCES) sample = sample.strongest(source.sample(position, partial));
        return sample;
    }

    public static Vec3 sky(Vec3 original, float partial) {
        return MC.player == null ? original : skyAt(original, MC.player.getPosition(partial), partial);
    }

    public static Vec3 skyAt(Vec3 original, Vec3 viewer, float partial) {
        return sample(viewer, partial).color(original);
    }

    public static double lightDarkness(float partial) {
        return MC.player == null ? 0 : lightDarknessAt(MC.player.getPosition(partial), partial);
    }

    public static double lightDarknessAt(Vec3 viewer, float partial) {
        return sample(viewer, partial).darkness();
    }

    public static int darkenLight(int color, double darkness) {
        if (darkness <= 0) return color;
        int red = (int)((color & 255) * (1 - darkness * .53));
        int green = (int)((color >>> 8 & 255) * (1 - darkness * .62));
        int blue = (int)((color >>> 16 & 255) * (1 - darkness * .69));
        return color & 0xff000000 | blue << 16 | green << 8 | red;
    }

    private static void fog(ViewportEvent.ComputeFogColor event) {
        Vec3 color = sky(new Vec3(event.getRed(), event.getGreen(), event.getBlue()), (float)event.getPartialTick());
        event.setRed((float)color.x);
        event.setGreen((float)color.y);
        event.setBlue((float)color.z);
    }
}
