package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import fightingarts.MatterNetwork;
import fightingarts.MatterRecall;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Tiles the actual player skin and animates its pieces on both sides of a recall. */
final class MatterDissolve {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Map<UUID, Scene> SCENES = new LinkedHashMap<>();
    private static final List<Cell> HEAD = headCells();
    private static final List<Cell> BODY = bodyCells();
    private static final int DURATION = Math.max(MatterRecall.ARRIVAL, MatterRecall.DEPARTURE + 8);

    private MatterDissolve() {}

    static void clear() { SCENES.clear(); }

    static void receive(MatterNetwork.RecallView view) {
        long now = MC.level.getGameTime();
        if (now - view.start() >= DURATION) return;
        Scene scene = SCENES.get(view.owner());
        if (scene != null && scene.view.start() == view.start()) {
            scene.previous = scene.view;
            scene.view = view;
            scene.lookAt = now;
            return;
        }
        var playerInfo = MC.getConnection().getPlayerInfo(view.owner());
        ResourceLocation texture = playerInfo == null ? DefaultPlayerSkin.get(view.owner()).texture() : playerInfo.getSkin().texture();
        SCENES.put(view.owner(), new Scene(view, texture, now));
        if (SCENES.size() > 16) SCENES.remove(SCENES.keySet().iterator().next());
    }

    static boolean replaces(int entity, double now) {
        for (Scene scene : SCENES.values()) {
            double age = now - scene.view.start();
            if (scene.view.entityId() == entity && age >= 0 && age < MatterRecall.ARRIVAL) return true;
        }
        return false;
    }

    static void render(PoseStack pose, MultiBufferSource buffers, double now, Vec3 viewer) {
        SCENES.values().removeIf(scene -> now - scene.view.start() >= DURATION);
        for (Scene scene : SCENES.values()) {
            double age = now - scene.view.start();
            if (age < 0) continue;
            float t = (float)Math.clamp((now - scene.lookAt) / 2, 0, 1);
            float yaw = Mth.rotLerp(t, scene.previous.headYaw(), scene.view.headYaw());
            float pitch = Mth.lerp(t, scene.previous.pitch(), scene.view.pitch());
            ResourceLocation skin = scene.skin;
            if (MC.level.getEntity(scene.view.entityId()) instanceof AbstractClientPlayer actor) {
                float partial = (float)(now - Math.floor(now));
                yaw = actor == MC.player ? actor.getViewYRot(partial) : Mth.rotLerp(partial, actor.yHeadRotO, actor.getYHeadRot());
                pitch = actor.getViewXRot(partial);
                skin = actor.getSkin().texture();
            }
            drawBody(pose, buffers, scene, skin, scene.view.from(), viewer, age, yaw, pitch, false);
            if (age < MatterRecall.ARRIVAL)
                drawBody(pose, buffers, scene, skin, scene.view.to(), viewer, age, yaw, pitch, true);
        }
    }

    private static void drawBody(PoseStack pose, MultiBufferSource buffers, Scene scene, ResourceLocation skin,
                                 Vec3 point, Vec3 viewer, double age, float yaw, float pitch, boolean arrival) {
        double distance = viewer.distanceToSqr(point);
        if (distance > 60 * 60) return;
        boolean firstPerson = scene.view.owner().equals(MC.player.getUUID())
                && MC.options.getCameraType().isFirstPerson() && distance <= 4;
        double p = AttackHotbar.ease(age / (arrival ? MatterRecall.ARRIVAL - 1.0 : MatterRecall.DEPARTURE - 1.0));
        double removed = arrival ? 1 - p : p;
        pose.pushPose();
        pose.translate(point.x, point.y, point.z);
        pose.mulPose(Axis.YP.rotationDegrees(180 - scene.view.bodyYaw()));
        if (!firstPerson) {
            int light = LevelRenderer.getLightColor(MC.level, BlockPos.containing(point.add(0, .9, 0)));
            drawSkin(pose, buffers, skin, BODY, removed, arrival, light);
            pose.pushPose();
            pose.translate(0, 1.5, 0);
            pose.mulPose(Axis.YP.rotationDegrees(-Mth.wrapDegrees(yaw - scene.view.bodyYaw())));
            pose.mulPose(Axis.XP.rotationDegrees(-pitch));
            pose.translate(0, -1.5, 0);
            int headLight = LevelRenderer.getLightColor(MC.level, BlockPos.containing(point.add(0, 1.72, 0)));
            drawSkin(pose, buffers, skin, HEAD, removed, arrival, headLight);
            drawFragments(pose, buffers, HEAD, removed, age, false, arrival);
            pose.popPose();
        }
        drawFragments(pose, buffers, BODY, removed, age, firstPerson, arrival);
        pose.popPose();
    }

    private static void drawSkin(PoseStack pose, MultiBufferSource buffers, ResourceLocation texture,
                                 List<Cell> cells, double removed, boolean arrival, int light) {
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(texture));
        for (Cell cell : cells) {
            double edge = cell.weight - removed;
            if (edge <= -.19) continue;
            float alpha = (float)Math.clamp((edge + .19) / .19, 0, 1);
            Vec3 offset = cell.drift.scale(Math.max(0, .13 - edge) * (arrival ? .61 : .84));
            vertex(pose, out, cell.a.add(offset), cell.u, cell.v, alpha, light, cell.normal);
            vertex(pose, out, cell.b.add(offset), cell.u2, cell.v, alpha, light, cell.normal);
            vertex(pose, out, cell.c.add(offset), cell.u2, cell.v2, alpha, light, cell.normal);
            vertex(pose, out, cell.d.add(offset), cell.u, cell.v2, alpha, light, cell.normal);
        }
    }

    private static void vertex(PoseStack pose, VertexConsumer out, Vec3 point, float u, float v,
                               float alpha, int light, Vec3 normal) {
        out.addVertex(pose.last(), (float)point.x, (float)point.y, (float)point.z)
                .setColor(255, 255, 255, Math.round(alpha * 255)).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(pose.last(), (float)normal.x, (float)normal.y, (float)normal.z);
    }

    private static void drawFragments(PoseStack pose, MultiBufferSource buffers, List<Cell> cells, double removed, double age,
                                      boolean firstPerson, boolean arrival) {
        VertexConsumer out = MatterLightMesh.layer(buffers, MatterClient.texture("white"));
        for (int i = 0; i < cells.size(); i += 6) {
            Cell cell = cells.get(i);
            double edge = removed - cell.weight;
            if (edge < -.10 || edge > .75) continue;
            Vec3 center = cell.a.lerp(cell.c, .5);
            if (firstPerson && center.y > 1.19) continue;
            double spread = .14 + .95 * Math.max(0, edge);
            center = center.add(cell.drift.scale(spread)).add(0, arrival ? -spread * .66 : spread * .52, 0);
            double size = (.025 + .045 * (1 - Math.abs(edge))) * (1 + .13 * Math.sin(age + i));
            float alpha = (float)(Math.clamp(1 - Math.abs(edge) * 1.5, 0, 1)
                    * (arrival ? 1 : 1 - AttackHotbar.ease((age - MatterRecall.DEPARTURE) / 7)));
            MatterLightMesh.box(pose, out, center.add(-size,-size,-size), center.add(size,size,size), alpha,
                    i % 18 == 0 ? 0xe0dfff : 0xffffff);
        }
    }

    private static List<Cell> headCells() {
        var result = new ArrayList<Cell>();
        part(result, -.25, 1.50, -.25, 0, 0, 8, 8, 8);
        return List.copyOf(result);
    }

    private static List<Cell> bodyCells() {
        var result = new ArrayList<Cell>();
        part(result, -.25, .75, -.125, 16, 16, 8, 12, 4);
        part(result, -.50, .74, -.125, 40, 16, 4, 12, 4);
        part(result, .25, .74, -.125, 32, 48, 4, 12, 4);
        part(result, -.25, 0, -.125, 0, 16, 4, 12, 4);
        part(result, 0, 0, -.125, 16, 48, 4, 12, 4);
        return List.copyOf(result);
    }

    private static void part(List<Cell> list, double x, double y, double z, int u, int v,
                             int width, int height, int depth) {
        double w = width / 16.0, h = height / 16.0, d = depth / 16.0;
        Vec3 a = new Vec3(x,y+h,z), b = a.add(w,0,0), c = b.add(0,0,d), e = a.add(0,0,d);
        Vec3 down = new Vec3(0,-h,0), right = new Vec3(w,0,0), far = new Vec3(0,0,d);
        face(list, a, right, down, u + depth, v + depth, width, height);
        face(list, c, right.scale(-1), down, u + depth * 2 + width, v + depth, width, height);
        face(list, e, far.scale(-1), down, u, v + depth, depth, height);
        face(list, b, far, down, u + depth + width, v + depth, depth, height);
        face(list, e, right, far.scale(-1), u + depth, v, width, depth);
        face(list, a.add(down), right, far, u + depth + width, v, width, depth);
    }

    private static void face(List<Cell> list, Vec3 origin, Vec3 x, Vec3 y, int u, int v, int w, int h) {
        int columns = w / 2, rows = h / 2;
        Vec3 normal = x.cross(y).normalize();
        for (int row = 0; row < rows; row++) for (int col = 0; col < columns; col++) {
            Vec3 a = origin.add(x.scale((double)col / columns)).add(y.scale((double)row / rows));
            Vec3 b = a.add(x.scale(1.0 / columns)), c = b.add(y.scale(1.0 / rows));
            Vec3 d = a.add(y.scale(1.0 / rows));
            double seed = list.size() * 2.399963;
            double weight = Math.clamp((1.90 - a.y) * .39 + .33 * (1 + Math.sin(seed * 1.13)) / 2, .03, .98);
            var drift = new Vec3(Math.cos(seed), Math.sin(seed * 2.7) * .26, Math.sin(seed));
            list.add(new Cell(a,b,c,d,(u+col*2+.028f)/64,(v+row*2+.028f)/64,
                    (u+col*2+1.972f)/64,(v+row*2+1.972f)/64,weight,drift,normal));
        }
    }

    private record Cell(Vec3 a, Vec3 b, Vec3 c, Vec3 d, float u, float v, float u2, float v2,
                        double weight, Vec3 drift, Vec3 normal) {}

    private static final class Scene {
        private final ResourceLocation skin;
        private MatterNetwork.RecallView previous;
        private MatterNetwork.RecallView view;
        private long lookAt;

        private Scene(MatterNetwork.RecallView view, ResourceLocation skin, long received) {
            this.view = this.previous = view;
            this.skin = skin;
            this.lookAt = received;
        }
    }
}
