package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import fightingarts.MatterDomainEffects;
import fightingarts.MatterNetwork;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

final class MatterDomainPanel {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final ResourceLocation SLOT_ART =
            ResourceLocation.withDefaultNamespace("textures/gui/sprites/container/slot.png");
    private static final double SLOT = .235, WIDTH = SLOT * 9, HEIGHT = SLOT * 5;
    private static final int LEFT = -2, RIGHT = -3, NO_HOVER = -1;
    private static List<Holder.Reference<MobEffect>> effects;
    private static int page = -1;

    private MatterDomainPanel() {}

    static void clear() { page = -1; }

    static void click() {
        var target = target();
        if (target == null) return;
        var state = MatterClient.domainItems();
        int hover = selection(target, state, MC.getTimer().getGameTimeDeltaPartialTick(false));
        if (hover == LEFT || hover == RIGHT) {
            int step = hover == LEFT ? -1 : 1;
            int first = state.items().isEmpty() ? 1 : 0;
            int pages = effects().size() + 1 - first;
            if (pages != 0) page = first + Math.floorMod(current(state) - first + step, pages);
        } else if (hover >= 0) MatterNetwork.input(MatterNetwork.CHOOSE, hover);
    }

    static void render(PoseStack pose, MultiBufferSource buffers, Entity target, float partial) {
        if (target() != target) return;
        var state = MatterClient.domainItems();
        int current = current(state);
        int hovered = selection(target, state, partial);
        Vec3 center = center(target, partial);
        pose.pushPose();
        pose.translate(center.x, center.y, center.z);
        pose.mulPose(MC.gameRenderer.getMainCamera().rotation());
        double header = current == 0 ? .15 : 0;
        bevel(pose, buffers, 0, header / 2, WIDTH + .15, HEIGHT + .29 + header, -.023, 0xc6c6c6);
        if (current == 0) {
            var title = Component.translatable("container.inventory");
            double scale = .014;
            label(pose, buffers, title, -WIDTH / 2 + .032 + MC.font.width(title) * scale / 2,
                    HEIGHT / 2 + .087, scale, 0xff404040);
        }
        if (current == 0) inventory(pose, buffers, state, hovered);
        else effect(pose, buffers, current - 1, hovered);
        arrow(pose, buffers, -1, hovered == LEFT);
        arrow(pose, buffers, 1, hovered == RIGHT);
        pose.popPose();
    }

    private static List<Holder.Reference<MobEffect>> effects() {
        if (effects == null) effects = MatterDomainEffects.harmful();
        return effects;
    }

    private static int current(MatterNetwork.DomainItems state) {
        return page < 0 ? (state.items().isEmpty() ? 1 : 0) : page;
    }

    private static Entity target() {
        var view = MatterClient.domain();
        var items = MatterClient.domainItems();
        if (MC.level == null || MC.player == null || view == null || view.stage() != 2 || view.role() != 1
                || items == null || items.used() || !MatterClient.blackSky()) return null;
        return MC.level.getEntity(view.target());
    }

    private static Vec3 center(Entity target, float partial) {
        return target.getPosition(partial).add(0, target.getBbHeight() + .88, 0);
    }

    private static int selection(Entity target, MatterNetwork.DomainItems state, float partial) {
        var camera = MC.gameRenderer.getMainCamera();
        Vec3 ray = new Vec3(camera.getLookVector());
        Vec3 right = new Vec3(camera.rotation().transform(new Vector3f(1, 0, 0)));
        Vec3 up = new Vec3(camera.rotation().transform(new Vector3f(0, 1, 0)));
        Vec3 normal = right.cross(up);
        double span = normal.dot(ray);
        if (Math.abs(span) < .0001) return NO_HOVER;
        Vec3 center = center(target, partial);
        double distance = normal.dot(center.subtract(camera.getPosition())) / span;
        if (distance <= 0 || distance > 12) return NO_HOVER;
        Vec3 offset = camera.getPosition().add(ray.scale(distance)).subtract(center);
        double x = offset.dot(right), y = offset.dot(up);
        double outer = WIDTH / 2 + .22;
        if (Math.abs(y) < .19 && Math.abs(Math.abs(x) - outer) < .17) return x < 0 ? LEFT : RIGHT;
        if (Math.abs(x) >= WIDTH / 2 || Math.abs(y) >= HEIGHT / 2) return NO_HOVER;
        int page = current(state);
        if (page > 0) return MatterDomainEffects.INVENTORY_SLOTS + page - 1;
        int column = (int)((x + WIDTH / 2) / SLOT);
        int row = (int)((HEIGHT / 2 - y) / SLOT);
        int slot = row * 9 + column;
        return slot < state.items().size() && !state.items().get(slot).isEmpty() ? slot : NO_HOVER;
    }

    private static void inventory(PoseStack pose, MultiBufferSource buffers, MatterNetwork.DomainItems state, int hover) {
        for (int slot = 0; slot < state.items().size(); slot++) {
            var item = state.items().get(slot);
            double x = (slot % 9 - 4) * SLOT, y = (2 - slot / 9) * SLOT;
            slot(pose, buffers, x, y, SLOT, slot == hover);
            if (item.isEmpty()) continue;
            pose.pushPose();
            pose.translate(x, y, .031);
            pose.scale(.167f, .167f, .167f);
            MC.gameRenderer.itemInHandRenderer.renderItem(MC.player, item, ItemDisplayContext.GUI, false, pose, buffers,
                    LightTexture.FULL_BRIGHT);
            pose.popPose();
            if (item.getCount() > 1) label(pose, buffers, Component.literal(Integer.toString(item.getCount())),
                    x + .058, y - .071, .008, 0xfffff5fa);
        }
        if (hover >= 0 && hover < state.items().size())
            label(pose, buffers, state.items().get(hover).getHoverName(), 0, -HEIGHT / 2 - .20, .017, 0xfffff5ff);
    }

    private static void effect(PoseStack pose, MultiBufferSource buffers, int index, int hover) {
        if (index < 0 || index >= effects().size()) return;
        var effect = effects().get(index);
        boolean pointed = hover == index + MatterDomainEffects.INVENTORY_SLOTS;
        slot(pose, buffers, 0, .13, .57, pointed);
        var sprite = MC.getMobEffectTextures().get(effect);
        var out = MatterLightMesh.layer(buffers, sprite.atlasLocation());
        MatterLightMesh.vertex(pose, out, new Vec3(-.20,-.07,.018), sprite.getU0(), sprite.getV1(), 1, 0xffffff);
        MatterLightMesh.vertex(pose, out, new Vec3(.20,-.07,.018), sprite.getU1(), sprite.getV1(), 1, 0xffffff);
        MatterLightMesh.vertex(pose, out, new Vec3(.20,.33,.018), sprite.getU1(), sprite.getV0(), 1, 0xffffff);
        MatterLightMesh.vertex(pose, out, new Vec3(-.20,.33,.018), sprite.getU0(), sprite.getV0(), 1, 0xffffff);
        label(pose, buffers, effect.value().getDisplayName(), 0, -.31, .022, 0xff383838);
        label(pose, buffers, Component.literal("30 s"), 0, -.47, .015, 0xff555555);
    }

    private static void arrow(PoseStack pose, MultiBufferSource buffers, int side, boolean hover) {
        double x = side * (WIDTH / 2 + .22);
        bevel(pose, buffers, x, 0, .30, .32, 0, hover ? 0xe1e1e1 : 0x9d9d9d);
        label(pose, buffers, Component.literal(side < 0 ? "<" : ">"), x, -.01, .026, 0xff292929);
    }

    private static void bevel(PoseStack pose, MultiBufferSource buffers, double x, double y,
                               double width, double height, double z, int fill) {
        colored(pose, buffers, x, y, width, height, z, 1, 0x090909);
        colored(pose, buffers, x, y, width - .031, height - .031, z + .002, 1, 0x555555);
        colored(pose, buffers, x - .012, y + .012, width - .056, height - .056, z + .004, 1, 0xffffff);
        colored(pose, buffers, x, y, width - .068, height - .068, z + .007, 1, fill);
    }

    private static void slot(PoseStack pose, MultiBufferSource buffers, double x, double y, double width, boolean hovered) {
        double h = width / 2;
        var out = MatterLightMesh.layer(buffers, SLOT_ART);
        MatterLightMesh.quad(pose, out, new Vec3(x-h,y-h,0), new Vec3(x+h,y-h,0),
                new Vec3(x+h,y+h,0), new Vec3(x-h,y+h,0), 1, 0xffffff);
        if (hovered) colored(pose, buffers, x, y, width * .87, width * .87, .009, .27f, 0xffffff);
    }

    private static void label(PoseStack pose, MultiBufferSource buffers, Component name, double x, double y,
                              double scale, int color) {
        pose.pushPose();
        pose.translate(x, y, .065);
        pose.scale((float)scale, (float)-scale, (float)scale);
        var font = MC.font;
        font.drawInBatch(name, -font.width(name) / 2f, -font.lineHeight / 2f, color, false,
                pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    private static void colored(PoseStack pose, MultiBufferSource buffers, double x, double y, double w, double h,
                                double z, float opacity, int tint) {
        Vec3 a = new Vec3(x - w / 2, y - h / 2, z), b = new Vec3(x + w / 2, y + h / 2, z);
        var layer = MatterLightMesh.layer(buffers, MatterClient.texture("white"));
        MatterLightMesh.quad(pose, layer, a, new Vec3(b.x, a.y, z), b, new Vec3(a.x, b.y, z), opacity, tint);
    }
}
