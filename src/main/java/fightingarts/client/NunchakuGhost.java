package fightingarts.client;

import fightingarts.client.fx.Pen;
import fightingarts.client.fx.Ramp;
import java.util.Map;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Um fantasma com a pose de um clipe: corpo de alma, nunchaku na mao, e a barra da roupa que se desfaz em fumaca. */
record NunchakuGhost(Vec3 feet, Vec3 ahead, Map<String, Matrix4f> bones, Vector3f free) {
    private static final double SIZE = .9375 / 16;
    private static final double[][] BOXES = {{-4, 24, -4, 4, 32, 4}, {-4, 12, -2, 4, 24, 2}, {4, 12, -2, 8, 24, 2}, {-8, 12, -2, -4, 24, 2}, {0, 0, -2, 4, 12, 2}, {-4, 0, -2, 0, 12, 2}};
    private static final String[] NAMES = {"head", "torso", "right_arm", "left_arm", "right_leg", "left_leg"};

    /** @param t segundo do clipe @param ahead para onde o corpo olha */
    static NunchakuGhost of(String clip, double t, Vec3 feet, Vec3 ahead) {
        var motion = NunchakuAnimation.raw(clip);
        var pose = motion.sampleOnce(t);
        return new NunchakuGhost(feet, Pen.flat(ahead), NunchakuAnimation.bones(pose), NunchakuAnimation.free(pose));
    }

    private Vec3 at(Matrix4f m, double x, double y, double z) {
        var v = m.transformPosition(new Vector3f((float) x, (float) y, (float) z));
        return feet.add(Pen.side(ahead).scale(v.x * SIZE)).add(0, v.y * SIZE, 0).subtract(ahead.scale(v.z * SIZE));
    }

    private Vec3 way(Matrix4f m, double x, double y, double z) {
        var v = m.transformDirection(new Vector3f((float) x, (float) y, (float) z));
        return Pen.side(ahead).scale(v.x * SIZE).add(0, v.y * SIZE, 0).subtract(ahead.scale(v.z * SIZE));
    }

    /** A ponta do bastao solto, para rastros. */
    Vec3 tip() {
        var m = bones.get("right_item");
        return at(m, free.x * 12, free.y * 12, free.z * 12 - 7.2);
    }

    /** @param gone quanto ja se desfez, de 0 a 1 */
    void draw(Pen p, boolean awake, double alpha, double gone, long seed) {
        if (gone >= 1 || alpha <= .01) return;
        Ramp body = awake ? Ramp.SOUL : Ramp.PEARL;
        for (int i = 0; i < NAMES.length; i++) {
            var m = bones.get(NAMES[i]);
            double[] b = BOXES[i];
            float[] o = NunchakuAnimation.origin(NAMES[i]);
            // As pernas somem antes: fantasma nao tem pe.
            p.ink(body, alpha, Math.min(1, gone + (i > 3 ? .22 : 0))).seed(seed + i);
            p.box(at(m, (b[0] + b[3]) / 2 - o[0], (b[1] + b[4]) / 2 - o[1], (b[2] + b[5]) / 2 - o[2]),
                    way(m, (b[3] - b[0]) / 2, 0, 0), way(m, 0, (b[4] - b[1]) / 2, 0), way(m, 0, 0, (b[5] - b[2]) / 2));
        }
        var head = bones.get("head");
        p.ink(Ramp.INK, alpha, gone);
        for (int s = -1; s <= 1; s += 2) p.box(at(head, s * 1.9, 3.6, -4.05), way(head, .95, 0, 0), way(head, 0, 1.2, 0), way(head, 0, 0, .12));
        var hand = bones.get("right_item");
        p.ink(Ramp.WHITE, alpha, gone).seed(seed + 9);
        Vec3 chain = at(hand, 0, 0, -7.2), root = at(hand, free.x * 2.8, free.y * 2.8, free.z * 2.8 - 7.6), end = tip();
        stick(p, at(hand, 0, 0, 2.6), chain);
        stick(p, root, end);
        p.streak(chain, root, .03);
    }

    private static void stick(Pen p, Vec3 a, Vec3 b) {
        Vec3 d = b.subtract(a).normalize(), x = Pen.side(d), y = d.cross(x);
        p.box(a.lerp(b, .5), x.scale(.05), y.scale(.05), b.subtract(a).scale(.5));
    }
}
