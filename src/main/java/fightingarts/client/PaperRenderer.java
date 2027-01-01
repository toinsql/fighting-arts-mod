package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fightingarts.Flowery;
import fightingarts.PaperEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

/** O duble e a parede em pe. Nenhum dos dois faz sombra: e assim que se descobre que sao falsos. O sol e desenhado com o palco. */
final class PaperRenderer extends EntityRenderer<PaperEntity> {
    PaperRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    @Override public ResourceLocation getTextureLocation(PaperEntity paper) { return PaperStage.SHEET; }

    @Override public void render(PaperEntity paper, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        double now = paper.level().getGameTime() + (double) partial, t = now - paper.birth();
        if (paper.kind() == PaperEntity.WALL) {
            if (paper.piece() != 0) return;
            double up = PaperStage.pop(t / 5);
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(180 - paper.getYRot()));
            pose.mulPose(Axis.XP.rotationDegrees((float) (1.2 * Math.sin(now * .13) + 9 * Math.sin(t * .8) * Math.max(0, 1 - t / 14))));
            PaperStage.piece(pose, buffers, Paper.WALL, (float) Flowery.WALL_WIDE, (float) (Flowery.WALL_HIGH * up), .14f, light, -1);
            pose.popPose();
            return;
        }
        if (paper.kind() != PaperEntity.DOUBLE) return;
        var owner = paper.owner();
        // Ele nasce onde o dono estava: em primeira pessoa taparia a tela inteira.
        if (owner == Minecraft.getInstance().player && paper.position().add(0, 1.4, 0).distanceToSqr(entityRenderDispatcher.camera.getPosition()) < 1.1) return;
        float up = (float) Math.max(.02, PaperStage.pop((t + 1) / 5)), turn = 180 - paper.getViewYRot(partial);
        pose.pushPose();
        if (owner instanceof AbstractClientPlayer p) {
            double act = (now - paper.actAt()) / 20;
            var clip = FloweryAnimation.raw(paper.act() == 1 ? "walk" : paper.act() == 2 ? "hit1" : paper.act() == 3 ? "hit2" : "idle");
            var frame = paper.act() >= 2 ? clip.sampleOnce(act) : clip.sample(now / 20);
            pose.mulPose(Axis.YP.rotationDegrees(turn + (paper.awake() ? 0 : (float) (4 * Math.sin(now * .09)))));
            pose.mulPose(Axis.XP.rotationDegrees((float) (7 * Math.sin(t * .9) * Math.max(0, 1 - t / 12))));
            pose.scale(1, up, 1);
            PaperFigure.draw(pose, buffers, PaperFigure.Look.of(p, frame, FloweryAnimation.RIG), light);
            if (paper.act() >= 2) FloweryModel.toy(pose, buffers, paper.act() == 2 ? "hit1" : "hit2", act, frame, light);
        } else if (owner instanceof Mob mob && mob.isAlive()) {
            // O duble de uma criatura e ela mesma, achatada.
            float body = 180 - mob.yBodyRot;
            pose.mulPose(Axis.YP.rotationDegrees(turn));
            pose.scale(1, up, .14f);
            pose.mulPose(Axis.YP.rotationDegrees(-body));
            Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(mob).render(mob, mob.getYRot(), partial, pose, buffers, light);
        }
        pose.popPose();
    }
}
