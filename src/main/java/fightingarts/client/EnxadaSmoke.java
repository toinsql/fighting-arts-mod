package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

final class EnxadaSmoke {
    private static final ResourceLocation SOLID = EnxadaClient.texture("white");
    private static final int RINGS = 26;
    private static final int SIDES = 88;

    /** The soft outside of the fogs seen in this frame. The effect stage draws it after the world. */
    static final java.util.List<Plume> PLUMES = new java.util.ArrayList<>();

    record Plume(Vec3 at, double size, double opacity, boolean dark, int kind) {}

    private EnxadaSmoke() {}

    record Volume(Vec3 center, double radius, double growth, double time) {
        boolean contains(Vec3 point) {
            return edgeDistance(point) > 0;
        }

        double edgeDistance(Vec3 point) {
            Vec3 relative = point.subtract(center);
            double height = (relative.y / growth + 6) / 17;
            if (height <= 0 || height >= 1) return 0;
            double radial = width(Math.atan2(relative.z, relative.x), height) - relative.horizontalDistance();
            return Math.min(radial, Math.min(height, 1 - height) * 17 * growth);
        }

        private double width(double angle, double height) {
            double cap = Math.max(0, Math.max((.31 - height) / .31, (height - .53) / .47));
            double lobes = .043 * Math.sin(angle * 9 + height * 20 - time * .042)
                    + .021 * Math.sin(angle * 17 - height * 19 + time * .031);
            return radius * Math.sqrt(Math.max(0, 1 - cap * cap)) * (.968 + lobes);
        }

        private Vec3 surface(double angle, double height, double offset) {
            double width = width(angle, height) + offset * growth;
            return center.add(Math.cos(angle) * width, (height * 17 - 6) * growth, Math.sin(angle) * width);
        }

        void render(PoseStack pose, MultiBufferSource buffers, Vec3 eye, long seed) {
            // Seal both the roof and underside. The soft plumes are decoration and never provide the occlusion.
            var core = buffers.getBuffer(RenderType.entityCutoutNoCull(SOLID));
            Vec3[][] rings = new Vec3[RINGS + 1][SIDES];
            int[][] tints = new int[RINGS + 1][SIDES];
            for (int row = 0; row <= RINGS; row++) {
                double height = row / (double)RINGS;
                for (int i = 0; i < SIDES; i++) {
                    double angle = i * Math.TAU / SIDES;
                    Vec3 point = surface(angle, height, 0);
                    rings[row][i] = point;
                    double billows = Math.sin(point.x * .73 + point.z * .52 - time * .075
                            + Math.sin(point.y * 1.3 + point.z * .68)) * .54
                            + Math.sin(point.z * 1.56 - point.x * 1.14 + point.y * 2.31 + time * .035) * .28
                            + Math.sin(point.x * 3.7 + point.z * 2.9 - point.y * 3.2) * .18;
                    int light = (int)Math.clamp(5 + height * 17 + billows * 12, 0, 33);
                    tints[row][i] = (24 + light) << 16 | (35 + light) << 8 | (22 + light * 4 / 5);
                }
            }
            for (int row = 0; row < RINGS; row++) {
                for (int i = 0; i < SIDES; i++) {
                    int next = (i + 1) % SIDES;
                    EnxadaMesh.vertex(pose, core, rings[row][i], 0, 0, 1, tints[row][i]);
                    EnxadaMesh.vertex(pose, core, rings[row][next], 0, 0, 1, tints[row][next]);
                    EnxadaMesh.vertex(pose, core, rings[row + 1][next], 0, 0, 1, tints[row + 1][next]);
                    EnxadaMesh.vertex(pose, core, rings[row + 1][i], 0, 0, 1, tints[row + 1][i]);
                }
            }
            var random = RandomSource.create(seed);
            for (int row = 0; row < 5; row++) {
                int count = 46 - row * 6;
                for (int i = 0; i < count; i++) {
                    double angle = (i + random.nextDouble() * .85 + row * .35) * Math.TAU / count;
                    double wave = random.nextDouble() * Math.TAU;
                    double height = .32 + row * .142 + .09 * random.nextDouble();
                    double size = (1.8 + random.nextDouble() * 1.6) * growth;
                    double depth = .8 + random.nextDouble() * 1.55 + .48 * Math.sin(time * .066 + wave);
                    int frame = random.nextInt(4);
                    Vec3 point = surface(angle + time * .0028, height + .029 * Math.sin(time * .082 + wave), depth);
                    double distance = point.distanceTo(eye);
                    if (distance < .6) continue;
                    float opacity = (float)(Math.min(1, growth * 2.5)
                            * (.76 + .14 * Math.sin(time * .066 + wave)) * Math.clamp((distance - .55) / 1.45, 0, 1));
                    PLUMES.add(new Plume(point, size * .62, opacity, row < 2, frame + i * 4));
                }
            }
        }
    }
}
