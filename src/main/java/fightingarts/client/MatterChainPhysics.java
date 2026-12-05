package fightingarts.client;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.phys.Vec3;

/** Visual simulation for the short chain between an arm and a carried blade. */
final class MatterChainPhysics {
    private static final int LINKS = 16;
    private static final Map<UUID, Rope[]> ROPES = new HashMap<>();

    private MatterChainPhysics() {}

    static void clear() { ROPES.clear(); }

    static void discardStale(double now) {
        ROPES.values().removeIf(pair -> (pair[0] == null || now - pair[0].time > 8)
                && (pair[1] == null || now - pair[1].time > 8));
    }

    static Vec3[] held(UUID actor, int blade, Vec3 wrist, Vec3 pommel, Vec3 base, Vec3 ahead, double height,
                       double now, boolean stowed) {
        Rope[] pair = ROPES.computeIfAbsent(actor, ignored -> new Rope[2]);
        Rope rope = pair[blade];
        if (rope == null || now - rope.time > 2 || wrist.distanceToSqr(rope.points[0]) > 4) {
            rope = new Rope(wrist, pommel, ahead, now, stowed);
            pair[blade] = rope;
        }
        rope.step(wrist, pommel, base, ahead, height, now, stowed);
        return rope.points;
    }

    static Vec3 clearBody(Vec3 point, Vec3 base, Vec3 ahead, double height, boolean behind) {
        Vec3 relative = point.subtract(base);
        if (relative.y < .09 || relative.y > height * .80) return point;
        Vec3 side = new Vec3(-ahead.z, 0, ahead.x);
        double x = relative.dot(side), z = relative.dot(ahead);
        double width = relative.y > height * .42 ? .32 : .29;
        double depth = .19;
        if (Math.abs(x) >= width || Math.abs(z) >= depth) return point;
        double sideGap = width - Math.abs(x), depthGap = depth - Math.abs(z);
        if (!behind && sideGap < depthGap)
            return point.add(side.scale(Math.copySign(sideGap, x)));
        return point.add(ahead.scale((behind ? -depth : Math.copySign(depth, z)) - z));
    }

    private static final class Rope {
        final Vec3[] points = new Vec3[LINKS + 1];
        final Vec3[] previous = new Vec3[LINKS + 1];
        double time;

        Rope(Vec3 wrist, Vec3 pommel, Vec3 ahead, double now, boolean stowed) {
            time = now;
            for (int i = 0; i <= LINKS; i++) {
                double t = i / (double)LINKS;
                double arc = 4 * t * (1 - t);
                Vec3 p = wrist.lerp(pommel, t).add(0, -.19 * arc, 0);
                points[i] = previous[i] = stowed ? p.subtract(ahead.scale(.36 * arc)) : p;
            }
        }

        void step(Vec3 wrist, Vec3 pommel, Vec3 base, Vec3 ahead, double height, double now, boolean stowed) {
            double dt = Math.clamp(now - time, 0, 1);
            time = now;
            if (dt > 0) {
                double damping = Math.pow(.38, dt);
                for (int i = 1; i < LINKS; i++) {
                    Vec3 p = points[i];
                    Vec3 momentum = p.subtract(previous[i]).scale(damping);
                    points[i] = p.add(momentum).add(0, -.045 * dt * dt, 0);
                    previous[i] = p;
                }
            }

            points[0] = wrist;
            points[LINKS] = pommel;
            double segment = (wrist.distanceTo(pommel) + (stowed ? .47 : .22)) / LINKS;
            for (int pass = 0; pass < 9; pass++) {
                for (int j = 0; j < LINKS; j++) {
                    int a = pass % 2 == 0 ? j : LINKS - 1 - j, b = a + 1;
                    Vec3 gap = points[b].subtract(points[a]);
                    double length = gap.length();
                    if (length < 1e-5) continue;
                    Vec3 correction = gap.scale((length - segment) / length);
                    if (a != 0) points[a] = points[a].add(correction.scale(b == LINKS ? 1 : .5));
                    if (b != LINKS) points[b] = points[b].subtract(correction.scale(a == 0 ? 1 : .5));
                }
                for (int i = 1; i < LINKS; i++)
                    points[i] = clearBody(points[i], base, ahead, height, stowed);
            }
        }
    }
}
