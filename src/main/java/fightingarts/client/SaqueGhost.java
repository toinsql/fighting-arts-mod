package fightingarts.client;

import fightingarts.client.fx.Pen;
import fightingarts.client.fx.Ramp;
import java.util.Map;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** O vulto: a pose que o corpo tinha num instante, preta com brasa nas bordas, que se desfaz sozinha. */
record SaqueGhost(Vec3 feet, Vec3 ahead, Map<String, Matrix4f> bones) {
    /** Blocos em cada unidade do desenho do jogador. */
    private static final double SIZE = .9375 / 16;
    private static final double[][] BOXES = {{-4, 24, -4, 4, 32, 4}, {-4, 12, -2, 4, 24, 2}, {4, 12, -2, 8, 24, 2}, {-8, 12, -2, -4, 24, 2}, {0, 0, -2, 4, 12, 2}, {-4, 0, -2, 0, 12, 2}};
    private static final String[] NAMES = {"head", "torso", "right_arm", "left_arm", "right_leg", "left_leg"};

    /** @return null se o corpo ainda nao foi desenhado */
    static SaqueGhost of(LivingEntity body, Vec3 feet, float yaw) {
        var bones = body instanceof AbstractClientPlayer p ? SaqueAnimation.bones(p) : MobPresentation.bones(body);
        return bones == null ? null : new SaqueGhost(feet, Vec3.directionFromRotation(0, yaw), bones);
    }

    /** Um ponto da cabeca, do meio do pescoco para cima, em pixels do modelo. */
    Vec3 head(double up) { return at(bones.get("head"), 0, up, 0); }

    /** Para onde o alto da cabeca aponta. */
    Vec3 crown() { return way(bones.get("head"), 0, 1, 0).normalize(); }

    private Vec3 at(Matrix4f m, double x, double y, double z) {
        var v = m.transformPosition(new Vector3f((float) x, (float) y, (float) z));
        return feet.add(Pen.side(ahead).scale(v.x * SIZE)).add(0, v.y * SIZE, 0).subtract(ahead.scale(v.z * SIZE));
    }

    private Vec3 way(Matrix4f m, double x, double y, double z) {
        var v = m.transformDirection(new Vector3f((float) x, (float) y, (float) z));
        return Pen.side(ahead).scale(v.x * SIZE).add(0, v.y * SIZE, 0).subtract(ahead.scale(v.z * SIZE));
    }

    /** @param gone quanto ele ja se desfez, de 0 a 1 @param grow aumenta o corpo um pouco, para a casca de brasa */
    void draw(Pen p, double alpha, double gone, long seed) {
        if (gone >= 1) return;
        for (int shell = 0; shell < 2; shell++) {
            // A casca vermelha some primeiro e fica so a sombra.
            p.ink(shell == 0 ? Ramp.VOID : Ramp.CRIMSON, alpha, shell == 0 ? gone : Math.min(1, .52 + gone * .6)).seed(seed + shell);
            double more = shell == 0 ? 0 : .35;
            for (int i = 0; i < NAMES.length; i++) {
                var m = bones.get(NAMES[i]);
                double[] b = BOXES[i];
                float[] o = SaqueAnimation.origin(NAMES[i]);
                p.box(at(m, (b[0] + b[3]) / 2 - o[0], (b[1] + b[4]) / 2 - o[1], (b[2] + b[5]) / 2 - o[2]),
                        way(m, (b[3] - b[0]) / 2 + more, 0, 0), way(m, 0, (b[4] - b[1]) / 2 + more, 0), way(m, 0, 0, (b[5] - b[2]) / 2 + more));
            }
        }
    }
}
