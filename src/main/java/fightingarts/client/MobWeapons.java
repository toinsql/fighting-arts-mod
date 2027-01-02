package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import fightingarts.*;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;

/** Display-only weapons, never written to the mob's equipment or loot table. */
final class MobWeapons {
    private static final ItemStack BLADE = new ItemStack(Items.IRON_SWORD);
    private static final ItemStack HOE = new ItemStack(Items.IRON_HOE);

    private static final ItemStack CANE = Esgrima.CANE_SWORD.get().getDefaultInstance();
    private static ItemStack katana;
    static final ItemStack MATTER = MatterItems.blade();

    static ItemStack fencing(LivingEntity actor) {
        var item = actor.getMainHandItem();
        return item.is(Esgrima.CANE_SWORD.get()) || item.is(Esgrima.BLADES) && Esgrima.blade(item) ? item : CANE;
    }

    static void draw(LivingEntity actor, MobFrame f, AnimationRenderer.Pose pose, ModelPart[] parts,
                     PoseStack stack, MultiBufferSource buffers, int light, float partial, double now) {
        var main = actor.getMainHandItem();
        var sword = main.is(net.minecraft.tags.ItemTags.SWORDS) || main.getItem() instanceof SwordItem ? main : BLADE;
        switch (f.style()) {
            case FLOWERY -> FloweryModel.mob(stack,buffers,parts,f,now);
            case DIABLE -> DiableModel.mob(actor,stack,buffers,light,parts,f,now);
            case NUNCHAKU -> NunchakuModel.mob(stack,buffers,light,actor,parts,pose,Nunchaku.weapon(main) ? main : Nunchaku.sample());
            case BOXE -> BoxeModel.mob(stack,buffers,light,actor,parts,f,now);
            case PISTOLAS -> PistolasModel.mob(stack,buffers,light,actor,parts,pose,Pistolas.weapon(main) ? main : Pistolas.sample());
            case BASTAO -> BastaoModel.mob(stack,buffers,light,actor,parts,pose,Bastao.weapon(main) ? main : Bastao.sample());
            case YOYO -> YoyoModel.mob(stack,buffers,light,actor,parts,pose,Yoyo.weapon(main) ? main : Yoyo.sample());
            case KUNGFU -> { }
            case TEATRO -> TeatroModel.mob(stack,buffers,light,parts,pose,f,now);
            case SANTORYU -> {
                double age = (now-f.start()) / 20.;
                if (f.action().equals("vendaval") && now < f.end()
                        && age >= SantoryuSkills.SPIN_START && age < SantoryuSkills.SPIN_END) {
                    SwordModel.renderSpin(stack,buffers,light,actor,List.of(sword,sword,sword),false,
                            age-SantoryuSkills.SPIN_START);
                } else {
                    SwordLayer.drawSword(stack,buffers,light,actor,partial,"right_main",parts[2],pose.transform("right_item"),sword,0);
                    SwordLayer.drawSword(stack,buffers,light,actor,partial,"left_main",parts[3],pose.transform("left_item"),sword,1);
                }
                SwordLayer.drawSword(stack,buffers,light,actor,partial,"mouth",parts[1],pose.transform("right_item2"),sword,2);
            }
            case HIGHWOOD -> HighwoodModel.mob(stack,buffers,light,parts,now<f.contact() && !f.action().equals("awaken"));
            case SAQUE -> SaqueModel.mob(stack,buffers,light,actor,parts,pose,Saque.weapon(main) ? main : katana == null ? katana = Saque.sample() : katana,f,now);
            case ESGRIMA -> EsgrimaModel.mob(stack,buffers,light,actor,parts,pose,fencing(actor),f,now);
            case MATERIA -> MatterWeaponRig.mob(stack,buffers,light,actor,parts,pose,MATTER,f,now);
            case ENXADA -> {
                stack.pushPose();
                parts[2].translateAndRotate(stack);
                EnxadaAnimation.item(stack,buffers,light,actor,main.getItem() instanceof HoeItem ? main : HOE,pose,false,Vec3.ZERO);
                stack.popPose();
            }
        }
    }
}
