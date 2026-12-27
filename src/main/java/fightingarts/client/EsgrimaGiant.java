package fightingarts.client;

import fightingarts.client.fx.Cell;
import fightingarts.client.fx.Pen;
import fightingarts.client.fx.Ramp;
import java.util.Map;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The soul of the fencer, as high as a house: bones of ice, a hat with a feather, a cape and a long blade. It has no
 * animation of its own. Its bones are those of the fifth skill's clip, so both strike in the same moment.
 */
final class EsgrimaGiant {
    /** Blocks to one unit of the rig. The fighter has 32 units. */
    private static final double SIZE = .235;

    private final Pen p;
    private final Map<String, Matrix4f> bones;
    private final Vec3 base, ahead, right;
    private final double t, alpha, gone;
    private final long seed;

    private EsgrimaGiant(Pen p, Map<String, Matrix4f> bones, Vec3 base, Vec3 ahead, double t, double alpha, double gone, long seed) {
        this.p = p;
        this.bones = bones;
        this.base = base;
        this.ahead = ahead;
        this.right = Pen.side(ahead);
        this.t = t;
        this.alpha = alpha;
        this.gone = gone;
        this.seed = seed;
    }

    static void draw(Pen p, Entity actor, double t, double life, boolean own, long seed) {
        Vec3 feet = actor.getPosition(p.partial()), ahead = Vec3.directionFromRotation(0, actor.getViewYRot(p.partial()));
        double up = Pen.out((t - 1) / 9), leave = Pen.ease((t - life + 11) / 11);
        Vec3 base = feet.subtract(ahead.scale(1.9)).add(0, -7 * (1 - up) + 1.2 * leave, 0);
        // The big body is a moment later than the small one.
        var bones = EsgrimaAnimation.bones("requiem", Math.max(0, t / 20 - .02));
        new EsgrimaGiant(p, bones, base, ahead, t, own ? .80 : .92, leave, seed).body(feet, up);
    }

    private Vec3 at(Matrix4f m, double x, double y, double z) {
        var v = m.transformPosition(new Vector3f((float) x, (float) y, (float) z));
        return base.add(right.scale(v.x * SIZE)).add(0, v.y * SIZE, 0).subtract(ahead.scale(v.z * SIZE));
    }

    private Vec3 way(Matrix4f m, double x, double y, double z) {
        var v = m.transformDirection(new Vector3f((float) x, (float) y, (float) z));
        return right.scale(v.x * SIZE).add(0, v.y * SIZE, 0).subtract(ahead.scale(v.z * SIZE));
    }

    private void ink(Ramp ramp, double shade, double light) {
        p.ink(ramp, alpha, gone).shade(shade).seed(seed);
        if (light < 1) p.place(light);
    }

    /** A box between two corners, given where they are while the rig stands straight. */
    private void box(String bone, double x0, double y0, double z0, double x1, double y1, double z1) {
        var m = bones.get(bone);
        float[] o = bone.endsWith("item") ? new float[3] : EsgrimaAnimation.origin(bone);
        p.box(at(m, (x0 + x1) / 2 - o[0], (y0 + y1) / 2 - o[1], (z0 + z1) / 2 - o[2]),
                way(m, (x1 - x0) / 2, 0, 0), way(m, 0, (y1 - y0) / 2, 0), way(m, 0, 0, (z1 - z0) / 2));
    }

    private void body(Vec3 feet, double up) {
        cloak();
        // Ribs around a spine
        ink(Ramp.PEARL, .20, 1);
        box("torso", -.9, 11.4, .1, .9, 23, 1.7);
        box("torso", -.8, 15, -2.4, .8, 22.4, -1.5);
        for (int i = 0; i < 5; i++) {
            double y = 14.6 + i * 1.65, w = 3.0 + .32 * i;
            for (int s = -1; s <= 1; s += 2) {
                box("torso", Math.min(s * .7, s * w), y, -2.2, Math.max(s * .7, s * w), y + .75, -1.5);
                box("torso", Math.min(s * w, s * (w + .7)), y + .1, -2.0, Math.max(s * w, s * (w + .7)), y + .85, 1.5);
                box("torso", Math.min(s * .7, s * w), y + .3, 1.0, Math.max(s * .7, s * w), y + 1.05, 1.6);
            }
        }
        box("torso", -3, 10.8, -1.4, 3, 12.4, 1.5);
        // The ruff of an old portrait
        ink(Ramp.PEARL, .08, .97);
        box("torso", -3.6, 22.8, -2.9, 3.6, 24, 2.8);
        for (int s = -1; s <= 1; s += 2) arm(s);
        head();
        blade();
        // Below the belt there is only the soul.
        p.ink(Ramp.ICE, alpha * .9, Math.max(gone, .10)).seed(seed + 4);
        Vec3 belt = at(bones.get("torso"), 0, -.6, 0), root = feet.subtract(ahead.scale(1.3));
        p.water(k -> root.lerp(belt, k).add(right.scale(.35 * Math.sin(k * 5 + p.now * .25) * (1 - k))), k -> .18 + .62 * k * up, 9);
        for (int i = 0; i < 13; i++) {
            double k = (p.now * .045 + i * .381) % 1, w = i * 2.4;
            Vec3 at = root.lerp(belt, .1 + .9 * k).add(Pen.polar(w, .95 - .35 * k, 0));
            p.ink(i % 4 == 0 ? Ramp.THUNDER : Ramp.ICE, alpha * Math.sin(Math.PI * k), gone).seed(seed + i);
            p.board(i % 2 == 0 ? Cell.FLAME_0 : Cell.FLAME_1, p.loop(Cell.FLAME_0, .45, i), at, .75 - .25 * k, 0);
        }
        p.ink(Ramp.THUNDER, .7, Math.max(gone, Pen.ease((t - 30) / 20) * .6)).place(.97).shade(-.22).seed(seed);
        p.floor(Cell.SEAL_STAVE, 0, feet.subtract(ahead.scale(.8)), 3.2 * up, p.now * .02);
    }

    private void arm(int s) {
        String bone = s > 0 ? "right_arm" : "left_arm";
        java.util.function.BiConsumer<double[], double[]> part = (a, b) -> box(bone, Math.min(s * a[0], s * b[0]), a[1], a[2], Math.max(s * a[0], s * b[0]), b[1], b[2]);
        ink(Ramp.PEARL, .20, 1);
        part.accept(new double[]{5.3, 17.2, -.7}, new double[]{6.7, 21.6, .7});
        part.accept(new double[]{5.0, 16.2, -1}, new double[]{7.0, 17.6, 1});
        part.accept(new double[]{5.0, 12.8, -.5}, new double[]{5.7, 16.3, .4});
        part.accept(new double[]{6.2, 12.8, -.4}, new double[]{6.9, 16.3, .5});
        part.accept(new double[]{4.7, 11.4, -1.1}, new double[]{7.3, 13.0, 1.1});
        for (int i = 0; i < 4; i++) part.accept(new double[]{4.75 + i * .66, 10.4, -1.5}, new double[]{5.25 + i * .66, 11.6, -.5});
        ink(Ramp.MOON, -.12, .97);
        part.accept(new double[]{3.8, 21.4, -2.6}, new double[]{8.6, 24.6, 2.6});
        part.accept(new double[]{4.4, 13.9, -1.7}, new double[]{7.6, 15.6, 1.7});
        ink(Ramp.GOLD, 0, .97);
        part.accept(new double[]{3.7, 20.8, -2.7}, new double[]{8.7, 21.5, 2.7});
        part.accept(new double[]{4.3, 13.5, -1.8}, new double[]{7.7, 14.0, 1.8});
    }

    private void head() {
        ink(Ramp.PEARL, .26, 1);
        box("head", -3.4, 27, -3.6, 3.4, 31.4, 3.4);
        box("head", -2.8, 25.4, -3.5, 2.8, 27.1, .6);
        // The jaw falls open when the blade comes down.
        double bite = .5 + 1.2 * Pen.ease((t - 24) / 5) * (1 - Pen.ease((t - 34) / 6));
        box("head", -2.3, 23.7 - bite, -3.3, 2.3, 24.8 - bite, .4);
        for (int i = 0; i < 5; i++) box("head", -2.1 + i * .9, 24.9, -3.6, -1.5 + i * .9, 25.6, -3.1);
        ink(Ramp.INK, -.3, .97);
        box("head", -2.7, 27.4, -3.8, -.7, 29.3, -3.4);
        box("head", .7, 27.4, -3.8, 2.7, 29.3, -3.4);
        box("head", -.4, 26.2, -3.75, .4, 27.2, -3.4);
        var m = bones.get("head");
        for (int s = -1; s <= 1; s += 2) {
            p.ink(Ramp.THUNDER, 1, gone).seed(seed + s);
            p.board(Cell.FLAME_0, p.loop(Cell.FLAME_0, .5, s), at(m, s * 1.7, 4.9, -4.2), .42, 0);
            p.ink(Ramp.WHITE, 1, gone);
            p.board(Cell.GLOW, 0, at(m, s * 1.7, 4.3, -4.3), .16, 0);
        }
        // Hat and feather
        ink(Ramp.MOON, -.14, .97);
        box("head", -6.8, 31.1, -6.4, 6.8, 31.8, 6.4);
        box("head", -7.4, 31.6, -4.6, -6.6, 33.2, 4.6);
        box("head", -3.9, 31.8, -3.9, 3.9, 35.2, 3.9);
        ink(Ramp.GOLD, 0, .97);
        box("head", -4.1, 31.8, -4.1, 4.1, 32.7, 4.1);
        ink(Ramp.PEARL, .12, 1);
        for (int i = 0; i < 7; i++) {
            double k = i / 6.0, sway = .5 * Math.sin(p.now * .3 - i * .6) * k;
            double x = 4 + 1.2 * k + sway, y = 33 + 3.6 * Math.sin(k * 2.2), z = -2 + 9 * k, w = .9 - .5 * Math.abs(k - .4);
            box("head", x - .25, y - w, z - .8, x + .25, y + w, z + .9);
        }
    }

    private void blade() {
        ink(Ramp.INK, 0, .97);
        box("right_item", -.55, -.55, -2.6, .55, .55, 3);
        ink(Ramp.GOLD, .05, .98);
        box("right_item", -2.1, -2.1, -3.2, 2.1, 2.1, -2.6);
        box("right_item", -.8, -.8, 3, .8, .8, 4);
        box("right_item", -.3, -2.6, -2.8, .3, -2, 2.6);
        ink(Ramp.FOAM, .12, 1);
        box("right_item", -.35, -.85, -19, .35, .85, -3.2);
        box("right_item", -.25, -.5, -20.6, .25, .5, -19);
        ink(Ramp.WHITE, 0, 1);
        box("right_item", -.42, -.18, -19.4, .42, .18, -3.2);
    }

    /** Eight strips of cloth that hang from the shoulders and lag behind the turn of the trunk. */
    private void cloak() {
        var late = EsgrimaAnimation.bones("requiem", Math.max(0, t / 20 - .10)).get("torso");
        var now = bones.get("torso");
        for (int i = 0; i < 8; i++) {
            Vec3[] last = null;
            for (int j = 0; j <= 5; j++) {
                double k = j / 5.0, wave = .9 * Math.sin(p.now * .22 + i * .9 - j * .8) * k, spread = 1 + .35 * k;
                double y = 11.6 - 19 * k * (i % 2 == 0 ? 1 : .9), z = 2.6 + 3.2 * k + wave;
                Vec3 a = at(now, (-7 + i * 1.75) * spread, y, z).lerp(at(late, (-7 + i * 1.75) * spread, y, z), k);
                Vec3 b = at(now, (-5.25 + i * 1.75) * spread, y, z).lerp(at(late, (-5.25 + i * 1.75) * spread, y, z), k);
                if (last != null) {
                    p.ink(i % 4 == 3 ? Ramp.THUNDER : Ramp.MOON, alpha, Math.max(gone, .55 * Pen.ease((k - .55) / .45))).place(.97).shade(-.20 - .1 * k).seed(seed + i);
                    p.slab(last[0], last[1], b, a, ahead.scale(-1).add(right.scale(wave * .3)).normalize());
                }
                last = new Vec3[]{a, b};
            }
        }
    }
}
