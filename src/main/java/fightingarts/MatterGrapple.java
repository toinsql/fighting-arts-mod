package fightingarts;

import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Rope length and velocity constraints shared by server authority and client movement. */
public final class MatterGrapple {
    public static final double RANGE = 40;
    public static final double REST_LENGTH = 1.12;
    public static final double MANUAL_ROPE_SPEED = .22;
    public static final double LAUNCH_SPEED = 4.95;
    public static final int AUTO_REEL_TICKS = 7;
    private static final double RELEASE_JUMP_BONUS = .125; // Two-block apex at normal jump strength and gravity.
    public static final double PULL_JUMP = .685;
    public static final int PULL_JUMP_TICKS = 9;
    public static final int REEL_DOUBLE_TAP_TICKS = 8;
    public static final double RIDE_JUMP = .815;
    public static final int RIDE_FORWARD = 1, RIDE_BACK = 2, RIDE_JUMP_KEY = 4;

    private MatterGrapple() {}

    public static Vec3 harness(Player player) {
        return player.position().add(0, player.getBbHeight() * .71, 0);
    }

    public static double reelSpeed(StyleMode mode) {
        return switch (mode) {
            case SIMPLE -> .87;
            case COMMON -> 1.59;
            case AWAKENED -> 2.49;
            default -> 0;
        };
    }

    public static double length(double previous, StyleMode mode, boolean automatic, int controls) {
        if ((controls & MatterNetwork.DESCEND) != 0) return Math.min(RANGE, previous + MANUAL_ROPE_SPEED);
        if ((controls & MatterNetwork.CLIMB) != 0) return Math.max(REST_LENGTH, previous - MANUAL_ROPE_SPEED);
        if (automatic) return Math.max(REST_LENGTH, previous - reelSpeed(mode));
        return previous;
    }

    public static Vec3 tension(Vec3 position, Vec3 velocity, Vec3 anchor, double length) {
        Vec3 inward = anchor.subtract(position);
        double distance = inward.length();
        if (distance < 1e-5) return velocity;
        inward = inward.scale(1 / distance);
        double radialSpeed = velocity.dot(inward);
        double extension = Math.max(distance, distance - radialSpeed) - length;
        if (extension <= 0) return velocity;
        // Correct only the radial component. Gravity, input and collisions still run in travel().
        double impulse = Math.min(1.65, Math.max(0, extension * .34 - radialSpeed * .46));
        return velocity.add(inward.scale(impulse));
    }

    public static Vec3 swingInput(Player player, Vec3 anchor, Vec3 velocity, float forward, float strafe) {
        Vec3 radial = anchor.subtract(harness(player)).normalize();
        Vec3 heading = Vec3.directionFromRotation(0, player.getYRot());
        Vec3 wish = heading.scale(forward).add(new Vec3(heading.z, 0, -heading.x).scale(strafe)).normalize();
        Vec3 tangent = wish.subtract(radial.scale(wish.dot(radial)));
        Vec3 swinging = velocity.subtract(radial.scale(velocity.dot(radial)));
        double speed = swinging.length();
        double along = Math.max(0, swinging.normalize().dot(tangent.normalize()));
        double pump = along * Math.clamp(speed / 1.4, 0, 1);
        return tangent.scale((.072 + .063 * pump) * Math.clamp(1 - speed / 3.4, 0, 1));
    }

    public static Vec3 jump(Vec3 velocity, double strength) {
        return new Vec3(velocity.x, Math.max(velocity.y, strength + RELEASE_JUMP_BONUS), velocity.z);
    }

    static int safeReleaseFall(Vec3 measuredMotion, Vec3 launch, boolean slingshotBoost) {
        if (measuredMotion.horizontalDistanceSqr() < 1.25 * 1.25) return 0;
        return slingshotBoost && launch.horizontalDistanceSqr() >= 2 * 2 && launch.y >= .85 ? 30 : 25;
    }

    public static Vec3 pullJump(Vec3 velocity) {
        return new Vec3(velocity.x, Math.max(velocity.y, PULL_JUMP), velocity.z);
    }

    static Slingshot prepareSlingshot(long now, Vec3 origin, Vec3 right, Vec3 left) {
        Vec3 a = right == null ? null : right.subtract(origin);
        Vec3 b = left == null ? null : left.subtract(origin);
        if (a == null && b == null) return null;
        double alignment = a == null || b == null ? 1 : a.normalize().dot(b.normalize());
        if (alignment < .15) return null;
        Vec3 middle = a == null ? b : b == null ? a : a.lerp(b, .5);
        if (middle.horizontalDistance() < 5) return null;
        Vec3 direction = middle.normalize();
        double firstAnchor = Math.min(a == null ? Double.POSITIVE_INFINITY : a.dot(direction),
                b == null ? Double.POSITIVE_INFINITY : b.dot(direction));
        if (firstAnchor < 5) return null;
        int arms = (a == null ? 0 : 1) | (b == null ? 0 : 2);
        double pull = arms == 3 ? .50 + (1 - alignment) * .33 : .41;
        return new Slingshot(now, origin, direction, firstAnchor - REST_LENGTH, pull, arms);
    }

    public record Slingshot(long start, Vec3 origin, Vec3 direction, double travel, double pull, int arms) {
        private int driveTicks() { return Math.max(14, (int)Math.ceil(travel * .85) + 8); }

        public boolean expired(long now) { return now - start > driveTicks() + 5; }

        public boolean reeling(long now, Vec3 at) {
            return now - start < driveTicks() && progress(at) < .995;
        }

        public double reel(long now, Vec3 at, int arm, double ordinary, double previous) {
            return (arms & 1 << arm) != 0 && reeling(now, at)
                    ? Math.max(REST_LENGTH, previous - (2.85 + .045 * travel + .85 * progress(at))) : ordinary;
        }

        public Vec3 accelerate(long now, Vec3 at, Vec3 velocity) {
            if (!reeling(now, at)) return velocity;
            double spool = Math.clamp((now - start + 1) / 5.0, .25, 1);
            double drive = pull * spool * (.75 + travel * .028) * (1 + .60 * progress(at));
            double speedLimit = (arms == 3 ? 3.00 : 2.60) + .085 * travel;
            double impulse = Math.clamp(speedLimit - velocity.dot(direction), 0, drive);
            return velocity.add(direction.scale(impulse));
        }

        public boolean releaseReady(long now, Vec3 velocity) {
            return now - start >= 4 && !expired(now) && velocity.dot(direction) >= .78;
        }

        public Vec3 release(long now, Vec3 velocity, double jumpStrength) {
            Vec3 motion = jump(velocity, jumpStrength);
            if (!releaseReady(now, velocity)) return motion;
            double speed = velocity.dot(direction);
            double speedLimit = 3.80 + .10 * travel;
            double gain = Math.min(Math.max(0, speedLimit - speed), speed * (arms == 3 ? .55 : .43));
            return motion.add(direction.scale(gain));
        }

        public double progress(Vec3 at) {
            return Math.clamp(at.subtract(origin).dot(direction) / travel, 0, 1);
        }
    }

    static boolean wouldDragOnGround(Player player, Vec3 velocity, Vec3 pulled) {
        Vec3 pull = pulled.subtract(velocity).multiply(1, 0, 1);
        if (!player.onGround() || pulled.y > .12 || pull.horizontalDistanceSqr() < .18 * .18) return false;
        Vec3 along = pull.normalize().scale(1.2);
        var box = player.getBoundingBox();
        var allowed = Entity.collideBoundingBox(player, along, box, player.level(), List.of());
        if (allowed.dot(along) < 1.0) return false;
        var feet = new AABB(box.minX + .05, box.minY - .20, box.minZ + .05,
                box.maxX - .05, box.minY, box.maxZ - .05);
        return player.level().getBlockCollisions(player, feet.move(along.scale(.5))).iterator().hasNext()
                && player.level().getBlockCollisions(player, feet.move(along)).iterator().hasNext();
    }

    public static Vec3 tensionDuringPull(Vec3 position, Vec3 velocity, Vec3 anchor, double length, boolean hopping) {
        Vec3 constrained = tension(position, velocity, anchor, length);
        // Keep the hop's vertical arc while the rope pulls the player forward.
        return hopping ? new Vec3(constrained.x, velocity.y, constrained.z) : constrained;
    }

    /** Minimum additional length on each rope when two anchors are pulled apart. */
    public static double sharedSlack(Vec3 right, double rightLength, Vec3 left, double leftLength) {
        return Math.max(0, (right.distanceTo(left) - rightLength - leftLength) * .5);
    }

    public static double sag(double span, double length) {
        return length > 0 ? Math.clamp((length - span) * .45, .03, .62) : Math.clamp(span * .12, .09, .64);
    }

    public static Vec3 point(Vec3 hand, Vec3 anchor, double sag, double progress) {
        return hand.lerp(anchor, progress).add(0, -sag * 4 * progress * (1 - progress), 0);
    }

    public static Vec3 chainHand(Player owner, int arm) {
        Vec3 ahead = Vec3.directionFromRotation(0, owner.yBodyRot);
        Vec3 side = new Vec3(-ahead.z, 0, ahead.x);
        return owner.position().add(0, owner.getBbHeight() * .67, 0)
                .add(side.scale(arm == 0 ? .43 : -.43)).add(ahead.scale(.14));
    }

    public static Vec3 pinnedPommel(Vec3 blade, Vec3 direction) {
        return blade.subtract(direction.normalize().scale(.925 * Math.sqrt(2) * .75));
    }

    public record Chain(Vec3 start, Vec3 end, double length) {
        public double span() { return start.distanceTo(end); }

        public Vec3 point(double progress) {
            return MatterGrapple.point(start, end, sag(span(), length), progress);
        }

        public double grab(Vec3 eye, Vec3 sight) {
            int sections = Math.clamp((int)Math.ceil(span() * 3), 4, 125);
            double nearest = Double.POSITIVE_INFINITY;
            double caught = -1;
            Vec3 previous = start;
            for (int i = 1; i <= sections; i++) {
                Vec3 next = point(i / (double)sections);
                var contact = new net.minecraft.world.phys.AABB(previous, next).inflate(.34).clip(eye, sight);
                if (contact.isPresent() && eye.distanceToSqr(contact.get()) < nearest) {
                    nearest = eye.distanceToSqr(contact.get());
                    Vec3 segment = next.subtract(previous);
                    double offset = contact.get().subtract(previous).dot(segment) / Math.max(.001, segment.lengthSqr());
                    caught = (i - 1 + Math.clamp(offset, 0, 1)) / sections;
                }
                previous = next;
            }
            return caught < 0 ? caught : clampProgress(caught);
        }

        public Vec3 feet(Player rider, double progress) {
            return point(progress).add(0, -rider.getBbHeight() - .24, 0);
        }

        public double travel(Player rider, double progress, int keys) {
            int input = ((keys & RIDE_FORWARD) != 0 ? 1 : 0) - ((keys & RIDE_BACK) != 0 ? 1 : 0);
            Vec3 direction = end.subtract(start).normalize();
            double sign = rider.getLookAngle().dot(direction) < -.11 ? -1 : 1;
            return clampProgress(progress + input * sign * .28 / Math.max(.6, span()));
        }

        public Vec3 rideMotion(Player rider, double progress) {
            Vec3 displacement = feet(rider, progress).subtract(rider.position());
            if (displacement.lengthSqr() > 1.8) displacement = displacement.normalize().scale(Math.sqrt(1.8));
            return displacement.scale(.63);
        }

        private double clampProgress(double progress) {
            double edge = Math.min(.19, .34 / Math.max(.34, span()));
            return Math.clamp(progress, edge, 1 - edge);
        }
    }
}
