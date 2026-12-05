package fightingarts.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.IOException;
import java.io.UncheckedIOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

/** One material on the vanilla item mesh, including its extruded edges. */
final class MatterBladeMaterial extends RenderType {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final ResourceLocation SPRITE = ResourceLocation.withDefaultNamespace("item/iron_sword");
    private static ShaderInstance shader;
    private static final RenderType BLADE = create("matter_iron_edge", DefaultVertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS, 1536, true, false, CompositeState.builder()
                    .setShaderState(new ShaderStateShard(MatterBladeMaterial::material))
                    .setTextureState(new TextureStateShard(TextureAtlas.LOCATION_BLOCKS, false, false))
                    .setCullState(NO_CULL)
                    .setLightmapState(LIGHTMAP)
                    .setOverlayState(OVERLAY)
                    .createCompositeState(true));

    private MatterBladeMaterial() {
        super("matter_iron_edge", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS,
                1536, true, false, () -> {}, () -> {});
    }

    static void register(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(),
                    ResourceLocation.fromNamespaceAndPath("fightingarts", "matter_iron_edge"),
                    DefaultVertexFormat.NEW_ENTITY), loaded -> shader = loaded);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static ShaderInstance material() {
        var sprite = MC.getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(SPRITE);
        shader.safeGetUniform("IronSprite").set(sprite.getU0(), sprite.getV0(),
                1 / (sprite.getU1() - sprite.getU0()), 1 / (sprite.getV1() - sprite.getV0()));
        return shader;
    }

    static boolean draw(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, ItemStack item) {
        if (shader == null) return false;
        var renderer = MC.getItemRenderer();
        var model = renderer.getModel(item, player.level(), player, 0);
        var mesh = ItemRenderer.getFoilBuffer(buffers, BLADE, true, item.hasFoil());
        pose.pushPose();
        pose.translate(-.5, -.5, -.5);
        renderer.renderModelLists(model, item, light, OverlayTexture.NO_OVERLAY, pose, mesh);
        pose.popPose();
        return true;
    }
}
