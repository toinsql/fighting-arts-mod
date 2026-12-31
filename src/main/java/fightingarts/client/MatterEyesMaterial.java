package fightingarts.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

/** Emissive skin texels and a depth-tested bloom mask from the same rendered head. */
public final class MatterEyesMaterial extends RenderType {
    private static final LinkedHashMap<Skin, RenderType> TYPES = new LinkedHashMap<>();
    private static final ArrayList<Emitter> EMITTERS = new ArrayList<>();
    private static ShaderInstance shader;
    private static boolean capturing;

    private MatterEyesMaterial() {
        super("matter_skin_eyes", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS,
                1536, true, false, () -> {}, () -> {});
    }

    static void register(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(),
                    ResourceLocation.fromNamespaceAndPath("fightingarts", "matter_skin_eyes"),
                    DefaultVertexFormat.NEW_ENTITY), loaded -> shader = loaded);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    public static RenderType skin(AbstractClientPlayer player, RenderType existing) {
        if (shader == null || existing == null || ShaderFrame.active()) return existing;
        float partial = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        int power = power(player, partial);
        return power > 0 ? layerFor(new Skin(player.getSkin().texture(), power, false)) : existing;
    }

    public static void capture(AbstractClientPlayer player, PlayerModel<?> model, PoseStack pose, float partial) {
        if (!capturing || ShaderFrame.shadow() || shader == null || player.isInvisible() || !model.head.visible || model.head.skipDraw
                || EMITTERS.size() >= 96) return;
        int power = power(player, partial);
        if (power <= 0 || player.distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()) > 32 * 32)
            return;
        var key = new Skin(player.getSkin().texture(), power, true);
        model.head.visit(pose, (transform, path, index, cube) -> EMITTERS.add(new Emitter(key, transform.copy(), cube)));
    }

    static boolean hasEmitters() { return !EMITTERS.isEmpty(); }

    static void beginEmitters() {
        EMITTERS.clear();
        capturing = true;
    }

    static void clearEmitters() {
        EMITTERS.clear();
        capturing = false;
    }

    static void drawEmitters(MultiBufferSource buffers) {
        for (var emitter : EMITTERS)
            emitter.cube.compile(emitter.pose, buffers.getBuffer(layerFor(emitter.skin)),
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
    }

    private static int power(AbstractClientPlayer player, float partial) {
        return Math.round(15 * MatterPunchy.eyeLight(player, partial));
    }

    private static RenderType layerFor(Skin key) {
        if (TYPES.size() >= 192 && !TYPES.containsKey(key)) TYPES.pollFirstEntry();
        return TYPES.computeIfAbsent(key, MatterEyesMaterial::layer);
    }

    private static RenderType layer(Skin skin) {
        return create("matter_skin_eyes", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS,
                1536, true, false, CompositeState.builder()
                        .setShaderState(new ShaderStateShard(() -> {
                            shader.safeGetUniform("EyePower").set(skin.power / 15f);
                            shader.safeGetUniform("EyeMask").set(skin.mask ? 1f : 0f);
                            shader.setSampler("SceneColor", skin.mask
                                    ? Minecraft.getInstance().getMainRenderTarget().getColorTextureId() : 0);
                            return shader;
                        }))
                        .setTextureState(new TextureStateShard(skin.texture, false, false))
                        .setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP)
                        .setOverlayState(OVERLAY)
                        .setLayeringState(skin.mask ? VIEW_OFFSET_Z_LAYERING : NO_LAYERING)
                        .setWriteMaskState(skin.mask ? COLOR_WRITE : COLOR_DEPTH_WRITE)
                        .createCompositeState(!skin.mask));
    }

    private record Skin(ResourceLocation texture, int power, boolean mask) {}
    private record Emitter(Skin skin, PoseStack.Pose pose, ModelPart.Cube cube) {}
}
