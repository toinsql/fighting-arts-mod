package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import fightingarts.GhostEntity;
import fightingarts.Nunchaku;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** O clone: a pele do dono, a mesma armadura, as mesmas poses e a mesma arma. So o dono ve o brilho que entrega quem e falso. */
final class GhostRenderer extends LivingEntityRenderer<GhostEntity, PlayerModel<GhostEntity>> {
    private final PlayerModel<GhostEntity> wide, slim;
    /** O que cada clone esta fazendo neste quadro, para a arma seguir a mesma pose. */
    private static final Map<GhostEntity, Act> ACTS = new WeakHashMap<>();

    private record Act(AnimationRenderer.Clip clip, double time, boolean loop, AnimationRenderer.Pose pose) {}

    GhostRenderer(EntityRendererProvider.Context context) {
        super(context, new Body(context.bakeLayer(ModelLayers.PLAYER), false), .5f);
        wide = model;
        slim = new Body(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        addLayer(new HumanoidArmorLayer<>(this, new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), context.getModelManager()));
        addLayer(new Weapon(this));
    }

    private static PlayerSkin skin(GhostEntity ghost) { return ghost.owner() instanceof AbstractClientPlayer p ? p.getSkin() : DefaultPlayerSkin.get(ghost.getUUID()); }

    @Override public ResourceLocation getTextureLocation(GhostEntity ghost) { return skin(ghost).texture(); }

    @Override public void render(GhostEntity ghost, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        // O clone que nasce no lugar do dono nao pode tapar a camera dele.
        var mc = Minecraft.getInstance();
        if (ghost.owner() == mc.player && mc.options.getCameraType().isFirstPerson() && ghost.distanceToSqr(mc.player) < 1.1) return;
        model = skin(ghost).model() == PlayerSkin.Model.SLIM ? slim : wide;
        ACTS.put(ghost, act(ghost, partial));
        super.render(ghost, yaw, partial, pose, buffers, light);
    }

    private static Act act(GhostEntity ghost, float partial) {
        double now = ghost.level().getGameTime() + (double) partial;
        String name = null;
        double t = 0;
        if (ghost.blow() > 0) {
            t = (now - ghost.blowAt()) / 20;
            name = "hit" + ghost.blow();
            if (t < 0 || t >= NunchakuAnimation.raw(name).length()) name = null;
        }
        float walk = ghost.walkAnimation.speed(partial);
        boolean loop = name == null;
        if (loop) {
            name = walk > .12f ? "walk" : "idle";
            var clip = NunchakuAnimation.raw(name);
            // Dois passos por volta, como nas pernas do jogo.
            t = walk > .12f ? ghost.walkAnimation.position(partial) * .6662 / Math.TAU * clip.length() : (now + ghost.getId() * 7) / 20;
            t = ((t % clip.length()) + clip.length()) % clip.length();
        }
        var clip = NunchakuAnimation.raw(name);
        var pose = loop ? clip.sample(t) : clip.sampleOnce(t);
        // O golpe passa para o passo sem salto.
        if (!loop && t > clip.length() - .15) pose = pose.mix(NunchakuAnimation.raw("idle").sample(now / 20), (float) ((t - clip.length() + .15) / .15));
        return new Act(clip, t, loop, pose);
    }

    @Override protected void scale(GhostEntity ghost, PoseStack pose, float partial) {
        // Nasce esticado e assenta.
        double age = ghost.level().getGameTime() + (double) partial - ghost.birth(), k = Math.exp(-age * .45) * Math.cos(age * .8);
        pose.scale(.9375f * (float) (1 - .3 * k), .9375f * (float) (1 + .25 * k), .9375f * (float) (1 - .3 * k));
    }

    @Override protected boolean shouldShowName(GhostEntity ghost) {
        var mc = Minecraft.getInstance();
        return ghost.owner() != mc.player && ghost.owner() instanceof AbstractClientPlayer p && !p.isDiscrete() && Minecraft.renderNames() && ghost.distanceToSqr(mc.player) < 64 * 64;
    }

    /** O corpo do jogador com a pose do estilo. */
    private static final class Body extends PlayerModel<GhostEntity> {
        Body(net.minecraft.client.model.geom.ModelPart root, boolean slim) { super(root, slim); }

        @Override public void setupAnim(GhostEntity ghost, float swing, float amount, float age, float yaw, float pitch) {
            super.setupAnim(ghost, swing, amount, age, yaw, pitch);
            var act = ACTS.get(ghost);
            if (act == null) return;
            head.xRot = pitch * Mth.DEG_TO_RAD;
            head.yRot = yaw * Mth.DEG_TO_RAD;
            AnimationRenderer.apply(this, act.pose, true, NunchakuAnimation.rig());
            hat.copyFrom(head);
            jacket.copyFrom(body);
            leftSleeve.copyFrom(leftArm);
            rightSleeve.copyFrom(rightArm);
            leftPants.copyFrom(leftLeg);
            rightPants.copyFrom(rightLeg);
        }
    }

    private static final class Weapon extends RenderLayer<GhostEntity, PlayerModel<GhostEntity>> {
        Weapon(RenderLayerParent<GhostEntity, PlayerModel<GhostEntity>> parent) { super(parent); }

        @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, GhostEntity ghost, float swing, float amount, float partial, float age, float yaw, float pitch) {
            var act = ACTS.get(ghost);
            if (act == null) return;
            NunchakuModel.ghost(pose, buffers, light, getParentModel(), skin(ghost).model() == PlayerSkin.Model.SLIM, act.pose, act.clip, act.time, act.loop, Nunchaku.sample());
            // So o dono ve a alma por baixo da pele.
            if (ghost.owner() != Minecraft.getInstance().player) return;
            var veil = buffers.getBuffer(RenderType.entityTranslucentEmissive(skin(ghost).texture()));
            getParentModel().renderToBuffer(pose, veil, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0x4881e9cb);
        }
    }
}
