package fightingarts;

import net.minecraft.world.phys.Vec3;

public final class MatterSpin {
    public static final double RADIUS = 5;
    public static final double ANGULAR_SPEED = .68;

    private MatterSpin() {}

    public static double angle(double age) { return age * ANGULAR_SPEED; }

    public static Vec3 blade(Vec3 feet, double age, int blade, double reach) {
        double angle = angle(age) + blade * Math.PI;
        double radius = .60 + (RADIUS - .60) * reach;
        return feet.add(Math.cos(angle) * radius, 1.07 + Math.sin(angle * 2) * .12 * reach, Math.sin(angle) * radius);
    }

    public static double extend(double age) {
        double time = Math.clamp(age / 7, 0, 1);
        return time * time * (3 - 2 * time);
    }
}
