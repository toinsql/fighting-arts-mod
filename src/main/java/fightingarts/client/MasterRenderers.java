package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fightingarts.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Bodies of the masters, their students and the dummy. A skin is textures/entity/master/&lt;style&gt;[_duel|_full|_disciple|_disciple_1].png. */
final class MasterRenderers {
    private static final ModelLayerLocation DUMMY = new ModelLayerLocation(id("training_dummy"), "main");

    private MasterRenderers() {}

    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, path); }

    static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(MasterContent.MASTER.get(), c -> new Person<StyleMaster>(c) {
            @Override public ResourceLocation getTextureLocation(StyleMaster m) { return skin(m.style(), ""); }
            @Override public void render(StyleMaster m, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
                if (!m.away()) super.render(m, yaw, partial, pose, buffers, light);
            }
        });
        e.registerEntityRenderer(MasterContent.DISCIPLE.get(), c -> new Person<StyleDisciple>(c) {
            @Override public ResourceLocation getTextureLocation(StyleDisciple d) { return skin(d.style(), d.rank() > 0 ? "_disciple_1" : "_disciple"); }
        });
        e.registerEntityRenderer(MasterContent.BOSS.get(), c -> {
            var boss = new Person<StyleBoss>(c) {
                @Override public ResourceLocation getTextureLocation(StyleBoss b) { return skin(b.style(), b.form() == 1 && b.state() != StyleBoss.WAITING ? "_full" : "_duel"); }
                @Override public void render(StyleBoss b, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
                    if (!b.beast()) { super.render(b, yaw, partial, pose, buffers, light); return; }
                    if (b.isInvisible()) return;
                    pose.pushPose();
                    pose.mulPose(Axis.YP.rotationDegrees(-b.getPreciseBodyRotation(partial)));
                    MasterLook.of(b.style()).mesh(b, partial, pose, buffers, light, MasterLook.Act.of(b, b.level().getGameTime() + partial));
                    pose.popPose();
                }
            };
            boss.addLayer(new Spirits(boss));
            return boss;
        });
        e.registerEntityRenderer(MasterContent.DUMMY.get(), DummyRenderer::new);
    }

    static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(DUMMY, DummyModel::create);
        e.registerLayerDefinition(MasterHats.LAYER, MasterHats::create);
    }

    private static final Map<String, ResourceLocation> SKINS = new HashMap<>();

    /** A style without a skin of its own borrows the first. */
    private static ResourceLocation skin(StyleId style, String kind) {
        return SKINS.computeIfAbsent(style.id() + kind, k -> {
            var want = id("textures/entity/master/" + k + ".png");
            if (Minecraft.getInstance().getResourceManager().getResource(want).isPresent()) return want;
            return id("textures/entity/master/santoryu" + kind + ".png");
        });
    }

    private abstract static class Person<T extends PathfinderMob> extends LivingEntityRenderer<T, PlayerModel<T>> {
        private static final ItemStack BLADE = new ItemStack(Items.IRON_SWORD);
        private final MasterHats hats;

        Person(EntityRendererProvider.Context c) {
            super(c, new PlayerModel<>(c.bakeLayer(ModelLayers.PLAYER), false) {
                @Override public void setupAnim(T e, float swing, float amount, float age, float yaw, float pitch) {
                    super.setupAnim(e, swing, amount, age, yaw, pitch);
                    MasterClient.speak(e, this, age);
                    MasterClient.act(e, this, age - e.tickCount);
                    MasterClient.copy(this);
                }
            }, .5f);
            hats = new MasterHats(c.bakeLayer(MasterHats.LAYER));
            addLayer(new RenderLayer<>(this) {
                @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, T e, float swing, float amount, float partial, float age, float yaw, float pitch) {
                    dress(pose, buffers, light, e, partial);
                    if (!(e instanceof StyleDisciple)) hats.draw(pose, buffers, light, e, e instanceof StyleMaster m ? m.style() : ((StyleBoss) e).style(), getModel().head, age);
                }
            });
        }

        /** Sheaths at the hip, and what the two of a scene hand to each other. */
        private void dress(PoseStack pose, MultiBufferSource buffers, int light, T e, float partial) {
            StyleId style = e instanceof StyleMaster m ? m.style() : e instanceof StyleBoss b ? b.style() : ((StyleDisciple) e).style();
            MobFrame f = MobPresentation.current(e);
            if (style == StyleId.SANTORYU && !e.isInvisible())
                SwordLayer.waist(pose, buffers, light, e, getModel().body, List.of(BLADE, BLADE, BLADE), f == null ? "OFF" : "EMPTY", 0);
            var s = MasterClient.sceneOf(e);
            if (s == null || s.kind() != MasterNetwork.Scene.Kind.GIVE || e.getId() != s.master() || s.item().isEmpty()) return;
            double t = MasterClient.age(s, partial);
            if (t < 5 || MasterClient.gave(e, partial)) return;
            held(pose, buffers, light, e, getModel(), s.item());
        }

        static void held(PoseStack pose, MultiBufferSource buffers, int light, LivingEntity e, PlayerModel<?> m, ItemStack item) {
            pose.pushPose();
            m.body.translateAndRotate(pose);
            pose.translate(0, .22, -.72);
            pose.mulPose(Axis.XP.rotationDegrees(180));
            pose.scale(.55f, .55f, .55f);
            Minecraft.getInstance().getItemRenderer().renderStatic(item, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, e.level(), e.getId());
            pose.popPose();
        }

        @Override protected void scale(T e, PoseStack pose, float partial) { pose.scale(.9375f, .9375f, .9375f); }
        @Override protected boolean shouldShowName(T e) { return false; }
        /** A master falls to the knees and never to the side. */
        @Override protected float getFlipDegrees(T e) { return e instanceof StyleDisciple ? 90 : 0; }
    }

    static void held(PoseStack pose, MultiBufferSource buffers, int light, LivingEntity e, PlayerModel<?> m, ItemStack item) { Person.held(pose, buffers, light, e, m, item); }

    /** At full strength and awake, two more bodies of light fight beside the real one: nine swords. */
    private static final class Spirits extends RenderLayer<StyleBoss, PlayerModel<StyleBoss>> {
        Spirits(RenderLayerParent<StyleBoss, PlayerModel<StyleBoss>> parent) { super(parent); }

        @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, StyleBoss b, float swing, float amount, float partial, float age, float yaw, float pitch) {
            int tint = MasterLook.of(b.style()).spirits();
            if (tint < 0 || b.form() == 0 || b.phase() < 2 || b.state() == StyleBoss.YIELDED || b.isInvisible()) return;
            MobFrame f = MobPresentation.current(b);
            if (f == null || f.awakeUntil() < b.level().getGameTime()) return;
            var model = getParentModel();
            float pulse = .5f + .5f * Mth.sin(age * .12f);
            boolean weak = b.state() == StyleBoss.BROKEN;
            int alpha = Math.round((weak ? 40 : 92) + 24 * pulse);
            var skin = getTextureLocation(b);
            boolean legs = model.rightLeg.visible;
            model.rightLeg.visible = model.leftLeg.visible = model.rightPants.visible = model.leftPants.visible = false;
            for (int s = -1; s <= 1; s += 2) {
                pose.pushPose();
                pose.translate(s * .3, -.06 - .03 * pulse, .16);
                pose.mulPose(Axis.YP.rotationDegrees(s * 46));
                pose.mulPose(Axis.ZP.rotationDegrees(s * 9));
                model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(skin)), 0xf000f0, OverlayTexture.NO_OVERLAY, alpha << 24 | tint);
                if (!weak) MobPresentation.again(b, model, pose, buffers, 0xf000f0, partial);
                pose.popPose();
            }
            model.rightLeg.visible = model.leftLeg.visible = model.rightPants.visible = model.leftPants.visible = legs;
        }
    }

    // ------------------------------------------------------------------ the dummy

    private static final class DummyModel extends HierarchicalModel<TrainingDummy> {
        private final ModelPart root, sway, turn;

        DummyModel(ModelPart root) {
            this.root = root;
            sway = root.getChild("sway");
            turn = sway.getChild("turn");
        }

        static LayerDefinition create() {
            var mesh = new MeshDefinition();
            var root = mesh.getRoot();
            root.addOrReplaceChild("base", CubeListBuilder.create().texOffs(0, 0).addBox(-5, -2, -5, 10, 2, 10), PartPose.offset(0, 24, 0));
            var sway = root.addOrReplaceChild("sway", CubeListBuilder.create().texOffs(40, 0).addBox(-2, -11, -2, 4, 12, 4), PartPose.offset(0, 21, 0));
            var turn = sway.addOrReplaceChild("turn", CubeListBuilder.create()
                    .texOffs(0, 12).addBox(-5, -21, -3.5f, 10, 13, 7)
                    .texOffs(34, 16).addBox(-5.5f, -11, -4, 11, 2, 8)
                    .texOffs(0, 32).addBox(-11, -19, -2, 22, 4, 4)
                    .texOffs(32, 40).addBox(-14, -19.5f, -2.5f, 5, 5, 5)
                    .texOffs(32, 40).mirror().addBox(9, -19.5f, -2.5f, 5, 5, 5).mirror(false), PartPose.ZERO);
            turn.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 40).addBox(-4, -8, -4, 8, 8, 8), PartPose.offsetAndRotation(0, -21, 0, .05f, 0, .06f));
            return LayerDefinition.create(mesh, 128, 128);
        }

        @Override public ModelPart root() { return root; }

        @Override public void setupAnim(TrainingDummy d, float swing, float amount, float age, float yaw, float pitch) {
            float partial = age - d.tickCount, lean = (float) Math.toRadians(Mth.lerp(partial, d.leanBefore, d.lean));
            float r = (float) Math.toRadians(d.from() - d.yBodyRot - 90);
            sway.xRot = Mth.cos(r) * lean;
            sway.zRot = -Mth.sin(r) * lean;
            turn.yRot = (float) Math.toRadians(Mth.lerp(partial, d.spinBefore, d.spin));
        }
    }

    private static final class DummyRenderer extends LivingEntityRenderer<TrainingDummy, DummyModel> {
        private static final ResourceLocation SKIN = id("textures/entity/training_dummy.png");

        DummyRenderer(EntityRendererProvider.Context c) { super(c, new DummyModel(c.bakeLayer(DUMMY)), .45f); }

        @Override public ResourceLocation getTextureLocation(TrainingDummy d) { return SKIN; }
        @Override protected boolean shouldShowName(TrainingDummy d) { return false; }

        @Override public void render(TrainingDummy d, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            super.render(d, yaw, partial, pose, buffers, light);
            if (d.hits() <= 0 || entityRenderDispatcher.distanceToSqr(d) > 400) return;
            Font font = getFont();
            pose.pushPose();
            pose.translate(0, d.getBbHeight() + .42, 0);
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            float pop = 1 + .018f * Math.abs(d.push);
            pose.scale(.028f * pop, -.028f * pop, .028f * pop);
            String total = String.format(java.util.Locale.ROOT, "%.1f", d.total());
            Component hits = Component.translatable("gui.fightingarts.dummy.hits", d.hits());
            font.drawInBatch(total, -font.width(total) / 2f, -4, 0xffffe27a, true, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, 0xf000f0);
            pose.scale(.6f, .6f, .6f);
            font.drawInBatch(hits, -font.width(hits) / 2f, 9, 0xffefe9dc, true, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, 0xf000f0);
            pose.popPose();
        }
    }
}
