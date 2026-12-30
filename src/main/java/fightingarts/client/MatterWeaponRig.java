package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import fightingarts.MatterAnimationTiming;
import fightingarts.MatterNetwork;
import fightingarts.StyleMode;
import fightingarts.StyleState;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The same model-space attachment locates the physical grip and the chain's pommel. */
final class MatterWeaponRig {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final double GRIP = SwordModel.GRIP_COORDINATE;
    static final double POMMEL = -.455;
    private static final Map<UUID, Anchors> ANCHORS = new HashMap<>();
    private static final Vec3[] FP_WRISTS = new Vec3[2];
    private static final Vector3f[] FP_SCREEN_WRISTS = new Vector3f[2];
    private static final Vec3[] FP_CHAIN_JOINS = new Vec3[2];
    private static final Quaternionf FP_VIEW = new Quaternionf();
    private static final Matrix4f WORLD_VIEW = new Matrix4f();
    private static final Matrix4f INVERSE_WORLD_VIEW = new Matrix4f();

    private MatterWeaponRig() {}

    static void clear() {
        ANCHORS.clear();
        java.util.Arrays.fill(FP_WRISTS, null);
        java.util.Arrays.fill(FP_SCREEN_WRISTS, null);
        java.util.Arrays.fill(FP_CHAIN_JOINS, null);
    }

    static void worldProjection(Matrix4f projection, Matrix4f view) {
        WORLD_VIEW.set(projection).mul(view);
        INVERSE_WORLD_VIEW.set(WORLD_VIEW).invert();
        java.util.Arrays.fill(FP_CHAIN_JOINS, null);
    }

    static void firstPersonChainJoin(int arm, Vec3 point) { FP_CHAIN_JOINS[arm] = point; }

    static Vec3 firstPersonWrist(int index, net.minecraft.client.Camera camera) {
        Vec3 position = FP_WRISTS[index];
        if (position == null) return null;
        // Undo the old view rotation before projecting the cached hand into this frame.
        var turn = new Quaternionf(camera.rotation()).mul(new Quaternionf(FP_VIEW).conjugate());
        Vector3f world = turn.transform(position.toVector3f());
        Vector3f screen = FP_SCREEN_WRISTS[index];
        if (screen != null) {
            // The hand and world can use different FOVs. Match screen position while keeping world depth.
            float depth = WORLD_VIEW.transformProject(new Vector3f(world)).z;
            world = INVERSE_WORLD_VIEW.transformProject(new Vector3f(screen.x, screen.y, depth));
        }
        return camera.getPosition().add(new Vec3(world));
    }

    static void firstPerson(RenderHandEvent event, AbstractClientPlayer player, StyleState style) {
        if (!(MC.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) return;
        var model = renderer.getModel();
        var buffers = event.getMultiBufferSource();
        var skinType = RenderType.entityCutoutNoCull(player.getSkin().texture());
        var animated = MatterAnimation.frame(player, style, event.getPartialTick(), true);
        if (animated == null) return;
        var status = MatterClient.status(player.getUUID());
        float partial = event.getPartialTick();
        double age = MatterAnimation.age(player, style, partial);
        double now = player.level().getGameTime() + (double)partial;
        FP_VIEW.set(MC.gameRenderer.getMainCamera().rotation());
        var handProjection = new Matrix4f(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrix());
        PoseStack pose = event.getPoseStack();
        boolean slim = player.getSkin().model() == PlayerSkin.Model.SLIM;
        Vec3[] pommels = new Vec3[2];
        for (int i = 0; i < 2; i++) {
            boolean left = i == 1;
            String side = left ? "left" : "right";
            var eating = left && style.phase().equals("ACTIVE") && (MatterAnimation.attackArms(status) & 2) == 0
                    ? ConsumableClient.frame(player, partial) : null;
            if (eating != null) {
                FP_WRISTS[i] = null;
                FP_SCREEN_WRISTS[i] = null;
                FirstPersonStyleRenderer.renderConsumable(MC, player, model, event, eating);
                continue;
            }
            String armName = side + "_arm";
            float[] arm = animated.transform(armName);
            float[] pivot = MatterAnimation.origin(armName);
            var rotation = new Quaternionf().rotationZYX(arm[5] * Mth.DEG_TO_RAD, arm[4] * Mth.DEG_TO_RAD, arm[3] * Mth.DEG_TO_RAD);
            Vec3 anchor = MatterClient.hookAnchor(player, i);
            var camera = MC.gameRenderer.getMainCamera();
            Vec3 offset = anchor == null ? Vec3.ZERO : anchor.subtract(camera.getPosition()).normalize();
            if (offset.lengthSqr() > .01) {
                var target = new Vector3f((float)-offset.dot(new Vec3(camera.getLeftVector())),
                        (float)offset.dot(new Vec3(camera.getUpVector())), (float)-offset.dot(new Vec3(camera.getLookVector()))).normalize();
                var current = rotation.transform(new Vector3f(0, -1, 0));
                var turn = new Quaternionf().rotationTo(current, target).mul(rotation);
                double clock = now - status.hook(i).start();
                rotation.slerp(turn, (float)MatterAnimationTiming.ease((clock - 2) / 6) * .86f);
            }
            double x = (pivot[0] + arm[0] - Math.signum(pivot[0]) * 1.4) / 16;
            double y = (pivot[1] + arm[1] - 28.35) / 16;
            double z = (pivot[2] + arm[2] - 3.25) / 16;
            if (anchor != null) y -= .09;
            var forearm = rotation.transform(new Vector3f(0, -.34f, 0));
            // Keep the elbow near the lower edge. Translate the blade with the arm so
            // a wide gesture never shifts the grip or its chain away from the wrist.
            if (z + forearm.z < -.10)
                y -= Math.clamp(y + forearm.y - (z + forearm.z) * .61, 0, .26);
            pose.pushPose();
            pose.translate(x, y, z);
            pose.mulPose(rotation);
            pose.scale(arm[6], arm[7], arm[8]);
            pose.pushPose();
            pose.scale(1, -1, 1);
            var skin = buffers.getBuffer(skinType);
            FirstPersonStyleRenderer.renderDetached(left ? model.leftArm : model.rightArm, pose, skin, event.getPackedLight());
            FirstPersonStyleRenderer.renderDetached(left ? model.leftSleeve : model.rightSleeve, pose, skin, event.getPackedLight());
            var wrap = cuff(pose, Vec3.ZERO, left ? 1 : -1, slim, true);
            FP_WRISTS[i] = wrap[wrap.length - 1];
            FP_SCREEN_WRISTS[i] = handProjection.transformProject(FP_WRISTS[i].toVector3f());
            double glow = MatterCinematic.handLight(player, style, age);
            if (glow > 0) MatterCinematic.hand(pose, buffers, !left, slim, glow);
            pose.popPose();
            MatterVisuals.chain(new PoseStack(), buffers, wrap, MatterVisuals.CUFF_LINK_WIDTH);
            if (MatterAnimationTiming.drawn(style, age) && MatterClient.blade(player.getUUID(), i, partial) == null) {
                var itemPose = heldPose(animated, side);
                Matrix4f local = MatterAnimation.bone(itemPose, armName).invert()
                        .mul(MatterAnimation.bone(itemPose, "espada_" + side + "_item_AJUSTE"));
                if (slim) local.m30(local.m30() + SwordModel.slimHandOffset(player, left));
                applyBone(pose, local);
                pommels[i] = locate(pose, Vec3.ZERO, POMMEL, POMMEL, 0);
                draw(pose, buffers, event.getPackedLight(), player, style.swords().get(i), ItemDisplayContext.NONE, false, partial);
            }
            pose.popPose();
        }
        for (int i = 0; i < 2; i++) {
            Vec3 wrist = FP_WRISTS[i];
            if (wrist == null) continue;
            if (FP_CHAIN_JOINS[i] != null) {
                Vec3 relative = FP_CHAIN_JOINS[i].subtract(MC.gameRenderer.getMainCamera().getPosition());
                Vector3f join = WORLD_VIEW.transformProject(relative.toVector3f());
                join.z = handProjection.transformProject(relative.toVector3f()).z;
                Vec3 end = new Vec3(new Matrix4f(handProjection).invert().transformProject(join));
                MatterVisuals.heldChain(new PoseStack(), buffers, wrist, end, Vec3.ZERO, .014);
            } else if (pommels[i] != null) {
                MatterVisuals.heldChain(new PoseStack(), buffers, wrist, pommels[i], Vec3.ZERO, .075);
            }
        }
    }

    static Anchors anchors(UUID owner, double clock) {
        var anchors = ANCHORS.get(owner);
        return anchors != null && Math.abs(anchors.tick - clock) < 3 ? anchors : null;
    }

    static Vec3 cinematicPoint(AbstractClientPlayer actor, int hand, float partial) {
        var anchors = anchors(actor.getUUID(), actor.level().getGameTime() + (double)partial);
        return anchors == null ? null : anchors.pommels()[hand];
    }

    static void mob(PoseStack pose, MultiBufferSource buffers, int light, net.minecraft.world.entity.LivingEntity actor,
                    ModelPart[] parts, AnimationRenderer.Pose frame, ItemStack sword, fightingarts.MobFrame f, double now) {
        for (int i=0;i<2;i++) {
            if ((i==0 ? f.right() : f.left())!=null) continue;
            String side = i==0 ? "right" : "left";
            double age=(now-f.start())/20;
            if ("awaken".equals(f.action()) && now<f.end() &&
                    MatterAnimationTiming.cinematicBlade(fightingarts.StyleService.AWAKENING,true,i==1,age)) {
                var matrix=cinematicTransform(fightingarts.StyleService.AWAKENING,StyleMode.AWAKENED,side,i==1,true,age);
                pose.pushPose();
                applyBone(pose,new Matrix4f().translation(0,24,0).rotateZ((float)Math.PI).mul(matrix));
                MC.gameRenderer.itemInHandRenderer.renderItem(actor,sword,ItemDisplayContext.NONE,false,pose,buffers,light);
                pose.popPose();
                continue;
            }
            var held = heldPose(frame,side);
            var local = MatterAnimation.bone(held,side+"_arm").invert()
                    .mul(MatterAnimation.bone(held,"espada_"+side+"_item_AJUSTE"));
            pose.pushPose();
            parts[2+i].translateAndRotate(pose);
            applyBone(pose,new Matrix4f().rotateZ((float)Math.PI).mul(local));
            MC.gameRenderer.itemInHandRenderer.renderItem(actor,sword,ItemDisplayContext.NONE,false,pose,buffers,light);
            pose.popPose();
        }
    }

    static void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       PlayerModel<AbstractClientPlayer> model, StyleState style, MatterNetwork.Status status,
                       double now, float partial) {
        Vec3 camera = MC.gameRenderer.getMainCamera().getPosition();
        boolean slim = player.getSkin().model() == PlayerSkin.Model.SLIM;
        double age = MatterAnimation.age(player, style, partial);
        boolean held = MatterAnimationTiming.drawn(style, age);
        boolean matter = MatterAnimation.matter(player);
        var animated = MatterAnimation.frame(player, style, partial, false);
        Vec3[] pommels = new Vec3[2];
        Vec3[][] cuffs = new Vec3[2][];
        var meal = held && (MatterAnimation.attackArms(status) & 2) == 0 ? ConsumableClient.frame(player, partial) : null;
        for (int index = 0; index < 2; index++) {
            boolean left = index == 1;
            int sign = left ? 1 : -1;
            ModelPart arm = left ? model.leftArm : model.rightArm;
            pose.pushPose();
            arm.translateAndRotate(pose);
            cuffs[index] = cuff(pose, camera, sign, slim, false);
            double glow = MatterCinematic.handLight(player, style, age);
            if (glow > 0) MatterCinematic.hand(pose, buffers, left, slim, glow);
            pose.popPose();

            pose.pushPose();
            if (held && left && meal != null && meal.draw() > .5 && MatterClient.blade(player.getUUID(), index, partial) == null) {
                model.translateToHand(net.minecraft.world.entity.HumanoidArm.LEFT, pose);
                pose.mulPose(Axis.XP.rotationDegrees(-90));
                pose.mulPose(Axis.YP.rotationDegrees(180));
                pose.translate(-.0625, .125, -.625);
                draw(pose, buffers, light, player, meal.stack(), ItemDisplayContext.THIRD_PERSON_LEFT_HAND, true, partial);
                pose.popPose();
                continue;
            }
            boolean cinematic = MatterAnimationTiming.cinematicBlade(style.phase(), matter, left, age);
            String side = left ? "left" : "right";
            if (cinematic && animated != null) {
                var matrix = cinematicTransform(style.phase(), style.mode(), side, left, matter, age);
                applyBone(pose, new Matrix4f().translation(0, 24, 0).rotateZ((float)Math.PI).mul(matrix));
            } else if (held && animated != null) {
                arm.translateAndRotate(pose);
                var itemPose = heldPose(animated, side);
                Matrix4f local = MatterAnimation.bone(itemPose, side + "_arm").invert()
                        .mul(MatterAnimation.bone(itemPose, "espada_" + side + "_item_AJUSTE"));
                if (slim) local.m30(local.m30() + SwordModel.slimHandOffset(player, left));
                applyBone(pose, new Matrix4f().rotateZ((float)Math.PI).mul(local));
            } else if (held) {
                arm.translateAndRotate(pose);
                pose.translate(sign * (slim ? .035 : .045), .565, .014);
                pose.mulPose(Axis.YP.rotationDegrees(-90 + sign * 4));
                pose.mulPose(Axis.ZP.rotationDegrees(-45));
                pose.scale(SwordModel.ITEM_SCALE, SwordModel.ITEM_SCALE, SwordModel.ITEM_SCALE);
                pose.translate(-GRIP, -GRIP, 0);
            } else {
                model.body.translateAndRotate(pose);
                // The Blockbench "positions" pose puts the sprite center here in vanilla model pixels.
                pose.translate(sign * 4.75 / 16, 11.25 / 16, 2.25 / 16);
                pose.mulPose(Axis.ZP.rotationDegrees(90));
                pose.mulPose(Axis.XP.rotationDegrees(90));
                pose.mulPose(Axis.ZP.rotationDegrees(45));
                pose.scale(SwordModel.ITEM_SCALE, SwordModel.ITEM_SCALE, SwordModel.ITEM_SCALE);
            }
            pommels[index] = locate(pose, camera, POMMEL, POMMEL, 0);
            ItemStack blade = style.swords().get(index);
            if (!blade.isEmpty() && MatterClient.blade(player.getUUID(), index, partial) == null) {
                draw(pose, buffers, light, player, blade, ItemDisplayContext.NONE, false, partial);
            }
            pose.popPose();
        }
        ANCHORS.put(player.getUUID(), new Anchors(now, pommels, cuffs));
        if (ANCHORS.size() > 128) ANCHORS.values().removeIf(anchors -> now - anchors.tick > 10);
    }

    private static Matrix4f cinematicTransform(String phase, StyleMode mode, String side, boolean left, boolean matter, double age) {
        String clip = "fa_" + MatterAnimationTiming.clip(phase, mode, matter);
        var authored = MatterAnimation.sample(clip, age, true);
        var detached = authored.copy();
        detached.scale().put(side + "_item_copia", new float[]{1, 1, 1});
        // Both locators are under the character's root. The renderer already places that
        // root at the lifted player, so the authored catch inherits the ascent as well.
        var flight = MatterAnimation.bone(detached, "espada_" + side + "_item_AJUSTE2");
        double release = MatterAnimationTiming.cinematicRelease(phase, left);
        double catchAt = MatterAnimationTiming.cinematicCatch(phase, matter);
        double contact = 1 - MatterAnimationTiming.ease((age - release) / .12)
                + MatterAnimationTiming.ease((age - catchAt + .34) / .34);
        double returnTurn = MatterAnimationTiming.ease((age - catchAt + .59) / .31);
        if (contact <= 0 && returnTurn <= 0) return flight;
        var hand = MatterAnimation.bone(heldPose(authored, side), "espada_" + side + "_item_AJUSTE");
        float blend = (float)Math.min(1, contact);
        var translation = flight.getTranslation(new Vector3f());
        var handPosition = hand.getTranslation(new Vector3f());
        var rotation = flight.getNormalizedRotation(new Quaternionf());
        var outward = new Vector3f(translation).sub(handPosition);
        if (returnTurn > 0 && outward.lengthSquared() > .04f) {
            var tip = rotation.transform(new Vector3f(1, 1, 0).normalize());
            var aligned = new Quaternionf().rotationTo(tip, outward.normalize()).mul(rotation);
            rotation.slerp(aligned, (float)returnTurn);
        }
        translation.lerp(handPosition, blend);
        rotation.slerp(hand.getNormalizedRotation(new Quaternionf()), blend);
        return new Matrix4f().translationRotate(translation, rotation);
    }

    private static AnimationRenderer.Pose heldPose(AnimationRenderer.Pose pose, String side) {
        var result = pose.copy();
        // Attachment visibility is synchronized separately from the authored transform.
        result.scale().put(side + "_item", new float[]{1, 1, 1});
        return result;
    }

    private static void applyBone(PoseStack pose, Matrix4f matrix) {
        matrix.m30(matrix.m30() / 16);
        matrix.m31(matrix.m31() / 16);
        matrix.m32(matrix.m32() / 16);
        pose.mulPose(matrix);
        pose.scale(SwordModel.ITEM_SCALE, SwordModel.ITEM_SCALE, SwordModel.ITEM_SCALE);
    }

    private static Vec3[] cuff(PoseStack pose, Vec3 camera, int side, boolean slim, boolean firstPerson) {
        Vec3[] coil = new Vec3[29];
        double center = side * (slim ? .037 : .0625);
        double radius = firstPerson ? (slim ? .106 : .139) : (slim ? .166 : .189);
        double depth = firstPerson ? .139 : .186;
        double outer = side > 0 ? 0 : Math.PI;
        for (int i = 0; i < coil.length; i++) {
            double t = i / (double)(coil.length - 1);
            double angle = outer + side * (t - 1) * Math.PI * 3;
            double cos = Math.cos(angle), sin = Math.sin(angle);
            double x = center + Math.copySign(radius * Math.pow(Math.abs(cos), .36), cos);
            double z = Math.copySign(depth * Math.pow(Math.abs(sin), .36), sin);
            coil[i] = locate(pose, camera, x, firstPerson ? .50 + t * .175 : .30 + t * .235, z);
        }
        return coil;
    }

    private static Vec3 locate(PoseStack pose, Vec3 camera, double x, double y, double z) {
        var point = pose.last().pose().transformPosition(new Vector3f((float)x, (float)y, (float)z));
        return camera.add(point.x(), point.y(), point.z());
    }

    static void draw(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                     ItemStack item, ItemDisplayContext context, boolean left, float partial) {
        var style = AnimationRenderer.STATES.get(player.getUUID());
        if (context == ItemDisplayContext.NONE && !item.isEmpty() && style != null
                && whiteBlade(style, MatterAnimation.matter(player), MatterAnimation.age(player, style, partial))
                && MatterBladeMaterial.draw(pose, buffers, light, player, item)) return;
        MC.gameRenderer.itemInHandRenderer.renderItem(player, item, context, left, pose, buffers, light);
    }

    private static boolean whiteBlade(StyleState style, boolean matter, double age) {
        return matter && style.mode() == StyleMode.AWAKENED
                && (!style.phase().equals(fightingarts.StyleService.AWAKENING) || age >= MatterAnimationTiming.MATTER_BLADE_LIGHTNING);
    }

    record Anchors(double tick, Vec3[] pommels, Vec3[][] cuffs) {}
}
