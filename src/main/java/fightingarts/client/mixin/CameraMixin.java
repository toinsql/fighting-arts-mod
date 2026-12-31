package fightingarts.client.mixin;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import fightingarts.client.StyleClient;
import fightingarts.client.AnimationRenderer;
import net.minecraft.client.Minecraft;
@Mixin(Camera.class)
abstract class CameraMixin {
 @Shadow protected abstract void setPosition(double x,double y,double z);
 @Shadow protected abstract void setRotation(float yaw,float pitch);
 @Shadow protected abstract void move(float forward, float up, float left);
 @Shadow private float getMaxZoom(float distance) { throw new AssertionError(); }
 @org.spongepowered.asm.mixin.injection.ModifyVariable(method="setup",at=@At("HEAD"),argsOnly=true)
 private float fightingarts$slowEyes(float partial, BlockGetter level, Entity entity) { return fightingarts.client.SlowView.partial(entity,partial); }
 @Inject(method="setup",at=@At("TAIL")) private void fightingarts$camera(BlockGetter level, Entity entity, boolean detached, boolean mirrored, float partialTick, CallbackInfo ci) {
  partialTick=fightingarts.client.SlowView.real(entity,partialTick);
  float orbit=fightingarts.client.KungFuClient.orbit(partialTick);
  if(detached && orbit!=0 && entity==Minecraft.getInstance().player) {
   var eye=fightingarts.client.KungFuClient.grabFocus(partialTick);
   setPosition(eye.x,eye.y,eye.z);
   float yaw=entity.getViewYRot(partialTick);
   // On the downward leg the grabbed body lies directly between camera and
   // fighter. Shift the pivot to the shoulder, sweeping against walls first.
   float shoulder=.86f*Math.max(0f,(float)Math.sin(Math.toRadians(orbit)));
   if(shoulder>0) {
    setRotation(yaw+90,0);
    move(-getMaxZoom(shoulder),0,0);
   }
   setRotation(yaw,entity.getViewXRot(partialTick)-orbit);
   move(-getMaxZoom(4),0,0);
   return;
  }
  double[] pose=StyleClient.camera(partialTick); if(pose!=null){setPosition(pose[0],pose[1],pose[2]);setRotation((float)pose[3],(float)pose[4]);}
  else if(entity == Minecraft.getInstance().player && Minecraft.getInstance().player != null) {
   if(detached && !mirrored && fightingarts.client.HighwoodClient.shouldAim()) {
    var camera=(Camera)(Object)this;
    var start=camera.getPosition();
    var end=start.add(net.minecraft.world.phys.Vec3.directionFromRotation(0,camera.getYRot()+90).scale(1.12)).add(0,.24,0);
    var hit=level.clip(new net.minecraft.world.level.ClipContext(start,end,net.minecraft.world.level.ClipContext.Block.VISUAL,
      net.minecraft.world.level.ClipContext.Fluid.NONE,entity));
    var point=start.lerp(hit.getLocation(),.9);
    setPosition(point.x,point.y,point.z);
   }
   double offset = AnimationRenderer.landingCameraOffset(Minecraft.getInstance().player, partialTick);
   var position = ((Camera)(Object)this).getPosition();
   var glide = fightingarts.client.SaqueClient.cameraShift(partialTick);
   setPosition(position.x + glide.x, position.y + offset + glide.y, position.z + glide.z);
   float recoil = (float)fightingarts.client.CombatFeedbackClient.cameraRecoil();
   if (detached && recoil > 0) move(-getMaxZoom(recoil), 0, 0);
  }
 }
}
