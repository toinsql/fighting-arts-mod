package fightingarts;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The space that an ordinary blow covers in front of the player. Every weapon has its own. Plants never stop it. */
final class BasicArea {
    private BasicArea() {}

    private enum From { RIGHT, LEFT, BOTH, FRONT }

    enum Blow {
        SWORD_RIGHT(3, 75, 18, From.RIGHT),
        SWORD_LEFT(3, 75, 18, From.LEFT),
        SWORDS_CROSSED(3.4, 85, 24, From.BOTH),
        HOE_ACROSS(3.2, 90, 12, From.RIGHT),
        HOE_DOWN(3.6, 32, 40, From.FRONT),
        PUNCH(3, 24, 14, From.FRONT),
        KICK(3, 62, 20, From.FRONT),
        RAPIER(4.1, 17, 12, From.FRONT),
        SABRE(3.5, 82, 18, From.LEFT),
        SAQUE_1(3.4, 78, 18, From.LEFT),
        SAQUE_2(3.4, 62, 30, From.LEFT),
        SAQUE_3(3.7, 34, 42, From.FRONT),
        SAQUE_4(3.7, 88, 18, From.LEFT),
        TEATRO_1(3.2, 70, 18, From.RIGHT),
        TEATRO_2(3.2, 70, 18, From.LEFT),
        TEATRO_3(3.6, 60, 26, From.FRONT),
        FLOWERY_1(3.2, 70, 18, From.RIGHT),
        FLOWERY_2(3.2, 70, 18, From.LEFT),
        FLOWERY_3(3.6, 60, 26, From.FRONT),
        DIABLE_1(3.2, 70, 18, From.RIGHT),
        DIABLE_2(3.2, 70, 26, From.RIGHT),
        DIABLE_3(3.5, 110, 24, From.RIGHT),
        NUNCHAKU_1(2.7, 75, 20, From.RIGHT),
        NUNCHAKU_2(2.7, 75, 20, From.LEFT),
        NUNCHAKU_3(2.9, 60, 34, From.FRONT),
        BOXE_1(3.2, 70, 18, From.RIGHT),
        BOXE_2(3.2, 70, 18, From.LEFT),
        BOXE_3(3.6, 60, 26, From.FRONT),
        PISTOLAS_1(3.2, 70, 18, From.RIGHT),
        PISTOLAS_2(3.2, 70, 18, From.LEFT),
        PISTOLAS_3(3.6, 60, 26, From.FRONT),
        BASTAO_1(4.1, 78, 14, From.RIGHT),
        BASTAO_2(4.1, 78, 14, From.LEFT),
        BASTAO_3(4.4, 26, 30, From.FRONT),
        YOYO_1(5.2, 62, 14, From.RIGHT),
        YOYO_2(5.2, 62, 14, From.LEFT),
        YOYO_3(7.2, 13, 12, From.FRONT),
        YOYO_GALE_1(6.6, 66, 15, From.RIGHT),
        YOYO_GALE_2(6.6, 66, 15, From.LEFT),
        YOYO_GALE_3(9, 15, 12, From.FRONT);

        final double reach, half, rise;
        private final From from;

        /** @param half reach to each side of the aim and @param rise how the space opens up and down, both in degrees */
        Blow(double reach, double half, double rise, From from) {
            this.reach = reach;
            this.half = half;
            this.rise = Math.tan(Math.toRadians(rise));
            this.from = from;
        }

        static Blow yoyo(int combo, boolean gale) {
            return values()[(gale ? YOYO_GALE_1 : YOYO_1).ordinal() + combo - 1];
        }

        static Blow sword(int combo) {
            return combo == 1 ? SWORD_RIGHT : combo == 2 ? SWORD_LEFT : SWORDS_CROSSED;
        }

        /** Whether the weapon already passed over some part of the arc from angle a to angle b. Right is positive. */
        private boolean passed(double a, double b, double progress) {
            double front = half - 2 * half * progress;
            return a <= half && b >= -half && (progress >= 1 || switch (from) {
                case RIGHT -> b >= front;
                case LEFT -> a <= -front;
                case BOTH -> Math.max(b, -a) >= half * (1 - progress);
                case FRONT -> true;
            });
        }
    }

    /**
     * Who the blow reaches, the one in the aim first.
     *
     * @param progress share of the arc that the weapon already travelled, 0 to 1
     * @param done     who this blow already hit
     */
    static List<LivingEntity> reached(ServerPlayer player, Blow blow, double progress, Set<UUID> done) {
        double near = blow.reach + 2;
        return Bodies.near(player, player.getBoundingBox().inflate(near), target ->
                CombatTargets.valid(player, target) && !done.contains(target.getUUID()) && !target.isPassengerOfSameVehicle(player)
                        && (aimed(player, target, blow.reach) || !spared(player, target) && covers(player, Bodies.box(target), blow, progress))
                        && open(player, target)).stream()
                .sorted(Comparator.comparing((LivingEntity target) -> !aimed(player, target, blow.reach))
                        .thenComparingDouble(target -> Bodies.distanceToSqr(player, target))).toList();
    }

    /**
     * The weapon reaches the end of its arc some ticks later than the next blow reaches the start. Whoever stood there
     * would still be shielded by the last blow of the same player and lose this one.
     */
    static void ready(ServerPlayer player, LivingEntity target) {
        var last = target.getLastDamageSource();
        if (target.invulnerableTime > 10 && target.invulnerableTime <= 13 && last != null && last.getEntity() == player)
            target.invulnerableTime = 10;
    }

    /** The own mount never takes a blow. The own pets and decorations only take one that aims at them. */
    static boolean spared(ServerPlayer player, LivingEntity target) {
        return target.isPassengerOfSameVehicle(player) || target instanceof ArmorStand
                || target instanceof OwnableEntity pet && player.getUUID().equals(pet.getOwnerUUID());
    }

    static boolean aimed(ServerPlayer player, LivingEntity target, double reach) {
        return aimed(player, Bodies.box(target).inflate(target.getPickRadius() + .1), reach);
    }

    private static boolean aimed(ServerPlayer player, AABB box, double reach) {
        Vec3 eye = player.getEyePosition();
        return box.contains(eye) || box.clip(eye, eye.add(player.getLookAngle().scale(reach))).isPresent();
    }

    private static boolean covers(ServerPlayer player, AABB box, Blow blow, double progress) {
        Vec3 feet = player.position();
        double eye = player.getEyeY();
        double dx = Math.clamp(feet.x, box.minX, box.maxX) - feet.x, dz = Math.clamp(feet.z, box.minZ, box.maxZ) - feet.z;
        double flat = Math.sqrt(dx * dx + dz * dz);
        double gap = Math.max(0, Math.max(box.minY - eye, feet.y + .3 - box.maxY));
        if (flat * flat + gap * gap > blow.reach * blow.reach) return false;

        // The band follows the aim up and down and opens with the distance.
        double middle = eye - .5 + flat * Math.tan(Math.toRadians(Mth.clamp(-player.getXRot(), -70, 70)));
        double open = .8 + flat * blow.rise;
        if (box.minY > middle + open || box.maxY < middle - open) return false;
        if (flat < 1e-4) return true;

        Vec3 center = box.getCenter();
        double bearing = angle(center.x - feet.x, center.z - feet.z);
        double turn = Mth.wrapDegrees(bearing - player.getYRot()), least = turn, most = turn;
        for (int corner = 0; corner < 4; corner++) {
            double at = turn + Mth.wrapDegrees(angle(((corner & 1) == 0 ? box.minX : box.maxX) - feet.x,
                    ((corner & 2) == 0 ? box.minZ : box.maxZ) - feet.z) - bearing);
            least = Math.min(least, at);
            most = Math.max(most, at);
        }
        return blow.passed(least, most, progress);
    }

    /** The same blow breaks the crystals and orbs of a boss fight. */
    static boolean smash(ServerPlayer player, Blow blow, double progress, float damage, Set<UUID> done) {
        return Bodies.smash(player, player.getBoundingBox().inflate(blow.reach + 2),
                box -> aimed(player, box, blow.reach) || covers(player, box, blow, progress), damage, done);
    }

    /** Yaw of a direction. It grows to the right of the player. */
    private static double angle(double x, double z) {
        return Math.toDegrees(Math.atan2(-x, z));
    }

    /** Only blocks with a body stop a blow, so grass, bushes and crops let it through. */
    private static boolean open(ServerPlayer player, LivingEntity target) {
        AABB box = Bodies.box(target);
        Vec3 eye = player.getEyePosition(), center = box.getCenter();
        return clear(player, eye, center) || clear(player, eye, new Vec3(center.x, box.maxY - .1, center.z));
    }

    private static boolean clear(ServerPlayer player, Vec3 from, Vec3 to) {
        return player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                .getType() == HitResult.Type.MISS;
    }
}
