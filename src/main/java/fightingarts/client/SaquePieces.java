package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import fightingarts.Saque;
import fightingarts.SaqueFall;
import fightingarts.client.fx.Pen;
import fightingarts.client.fx.Ramp;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.common.NeoForge;

/** Os pedacos do mundo que a skill 7 soltou, enquanto caem. As faces sao escolhidas uma vez so, quando o pedaco chega. */
final class SaquePieces {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final List<Piece> PIECES = new ArrayList<>();
    /** Ticks em que o pedaco se desfaz enquanto os blocos do entulho aparecem. */
    private static final double CRUMBLE = 14;

    private record Face(BakedQuad quad, float r, float g, float b, int light) {}
    private record Cube(Vec3 at, double chance, List<Face> faces) {}
    private record Piece(SaqueFall fall, List<Cube> cubes, Vec3 middle, double wide) {}

    private SaquePieces() {}

    static void install() { NeoForge.EVENT_BUS.addListener(SaquePieces::render); }

    static void clear() { PIECES.clear(); }

    static int count() { return PIECES.size(); }

    static void add(Saque.Piece packet) {
        var level = MC.level;
        if (level == null) return;
        int n = packet.at().length;
        var inside = new java.util.HashMap<BlockPos, BlockState>(n * 2);
        for (int i = 0; i < n; i++) inside.put(packet.origin().offset(packet.offset(i)), Block.stateById(packet.states()[i]));
        int top = packet.origin().getY();
        for (BlockPos pos : inside.keySet()) top = Math.max(top, pos.getY());
        // O miolo do corte nunca viu luz. Ele fica com a luz de cima do pedaco.
        int open = LevelRenderer.getLightColor(level, packet.origin().atY(top + 1));
        var cubes = new ArrayList<Cube>();
        var random = RandomSource.create();
        Vec3 sum = Vec3.ZERO;
        double wide = 1;
        for (var entry : inside.entrySet()) {
            BlockPos pos = entry.getKey();
            BlockState state = entry.getValue();
            sum = sum.add(pos.getCenter());
            wide = Math.max(wide, Math.sqrt(pos.distSqr(packet.origin())));
            if (state.getRenderShape() != RenderShape.MODEL) continue;
            var model = MC.getBlockRenderer().getBlockModel(state);
            var faces = new ArrayList<Face>();
            for (int d = 0; d <= 6; d++) {
                Direction side = d == 6 ? null : Direction.from3DDataValue(d);
                if (side != null) {
                    var next = inside.get(pos.relative(side));
                    if (next != null && (next.canOcclude() && next.isCollisionShapeFullBlock(level, pos) || next.is(state.getBlock()) && state.skipRendering(next, side))) continue;
                }
                int near = side == null ? LevelRenderer.getLightColor(level, pos) : LevelRenderer.getLightColor(level, pos.relative(side));
                int light = LightTexture.pack(Math.max(LightTexture.block(near), LightTexture.block(open)), Math.max(LightTexture.sky(near), LightTexture.sky(open)));
                random.setSeed(state.getSeed(pos));
                for (BakedQuad quad : model.getQuads(state, side, random, ModelData.EMPTY, null)) {
                    int tint = quad.isTinted() ? MC.getBlockColors().getColor(state, level, pos, quad.getTintIndex()) : -1;
                    float shade = quad.isShade() ? .92f : 1;
                    faces.add(new Face(quad, (tint >> 16 & 255) / 255f * shade, (tint >> 8 & 255) / 255f * shade, (tint & 255) / 255f * shade, light));
                }
            }
            if (!faces.isEmpty()) cubes.add(new Cube(Vec3.atLowerCornerOf(pos), Pen.chance(pos.asLong(), 1), faces));
        }
        if (PIECES.size() >= 32) PIECES.removeFirst();
        var piece = new Piece(packet.fall(), cubes, sum.scale(1.0 / Math.max(1, n)), Math.min(12, wide));
        PIECES.add(piece);
        trail(piece, packet.number());
    }

    /** Poeira e brasa que escorrem do pedaco enquanto ele cai. */
    private static void trail(Piece piece, long seed) {
        var fall = piece.fall;
        double light = FxStage.light(piece.middle.add(0, piece.wide, 0));
        int count = (int) Math.min(12, 4 + piece.wide);
        FxStage.play(piece.middle, fall.end() + 8, (p, t) -> {
            for (int i = 0; i < count; i++) {
                double age = (t * .06 + Pen.chance(seed, i)) % 1;
                Vec3 at = fall.move(piece.middle.add(Pen.polar(i * 2.4, piece.wide * (.3 + .6 * Pen.chance(seed, i + 20)), -piece.wide * .3)), t);
                double hot = Pen.ease((t - fall.free() + 5) / 5);
                p.ink(Ramp.DUSTY, (.35 + .5 * hot) * Math.sin(Math.PI * age)).place(light);
                p.smoke(at.add(0, -1.6 * age, 0), .8, -.6, 2, .5 + .4 * hot, age, seed + i);
                if (t < fall.free() + 6 && i % 2 == 0) {
                    p.ink(Ramp.CRIMSON, 1 - Pen.ease((t - fall.free()) / 6)).seed(seed + i);
                    p.streak(at, at.add(0, -.5 - .3 * age, 0), .03);
                }
            }
        });
    }

    private static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || PIECES.isEmpty() || MC.level == null) return;
        double now = MC.level.getGameTime() + (double) event.getPartialTick().getGameTimeDeltaPartialTick(false);
        PIECES.removeIf(piece -> now - piece.fall.start() > piece.fall.end() + CRUMBLE || now < piece.fall.start() - 40);
        Vec3 eye = event.getCamera().getPosition();
        var buffers = MC.renderBuffers().bufferSource();
        var type = RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS);
        var out = buffers.getBuffer(type);
        var pose = new PoseStack();
        for (Piece piece : PIECES) {
            var fall = piece.fall;
            double t = Math.max(0, now - fall.start()), done = Math.max(0, t - fall.end()) / CRUMBLE, loose = Math.pow(fall.progress(t), 9);
            Vec3 shift = fall.pivot().add(fall.offset(Math.min(t, fall.end()))).subtract(eye);
            pose.pushPose();
            pose.translate(shift.x, shift.y, shift.z);
            pose.mulPose(new org.joml.Quaternionf(fall.rotation(t)));
            for (Cube cube : piece.cubes) {
                if (cube.chance < done * 1.1) continue;
                Vec3 at = cube.at.subtract(fall.pivot());
                pose.pushPose();
                // No fim os blocos se separam: e ali que ele desmorona.
                double apart = loose * .22 * cube.chance;
                pose.translate(at.x * (1 + apart * .3), at.y * (1 - apart * .25), at.z * (1 + apart * .3));
                for (Face f : cube.faces) out.putBulkData(pose.last(), f.quad, f.r, f.g, f.b, 1, f.light, OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }
            pose.popPose();
        }
        buffers.endBatch(type);
    }
}
