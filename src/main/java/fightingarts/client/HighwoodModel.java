package fightingarts.client;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.*;
import fightingarts.*;
import java.util.Map;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Vector3f;
import org.joml.Matrix4f;
import com.mojang.blaze3d.systems.RenderSystem;
import org.joml.Quaternionf;
import static fightingarts.Highwood.*;
import static java.lang.Math.*;

final class HighwoodModel {
    private static final Vec3 UP=new Vec3(0,1,0), Z=new Vec3(0,0,1);
    private final PoseStack pose;
    private final VertexConsumer mesh;
    private final int light;
    static final RenderType LAYER=RenderType.entityCutoutNoCull(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("fightingarts","textures/gui/highwood_materials.png"));
    HighwoodModel(PoseStack pose,MultiBufferSource buffers,int light) {
        this.pose=pose; this.mesh=buffers.getBuffer(LAYER); this.light=light;
    }
    private int material=-1;
    void rope(boolean enabled) { material=enabled?3:-1; }
    private void point(Vec3 at,int tint,float intensity,float u,float v) {
        mesh.addVertex(pose.last(),(float)at.x,(float)at.y,(float)at.z)
                .setColor((int)((tint>>16&255)*intensity),(int)((tint>>8&255)*intensity),(int)((tint&255)*intensity),255)
                .setUv(material<0?63.5f/64:((material%2)*16+u)/64,material<0?63.5f/64:((material/2)*16+v)/64).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light==-1?LevelRenderer.getLightColor(net.minecraft.client.Minecraft.getInstance().level,net.minecraft.core.BlockPos.containing(at)):light).setNormal(pose.last(),0,1,0);
    }
    private void face(Vec3 a,Vec3 b,Vec3 c,Vec3 d,int rgb,float weight) {
        int tile=material;
        if(tile==0 && rgb!=0x99552e && rgb!=0xc6894c && rgb!=0x8e542b && rgb!=0x684224 ||
           tile==1 && rgb!=0x9e5129 || tile==2 && rgb!=0x327766 && rgb!=0x20483f && rgb!=0x295b4d && rgb!=0xc47b38) material=-1;
        if(material>=0) rgb=0xffffff;
        float w=(float)Math.clamp(a.distanceTo(d)*32,3,16);
        point(a,rgb,weight,.01f,.01f); point(b,rgb,weight,.01f,15.99f);
        point(c,rgb,weight,w-.01f,15.99f); point(d,rgb,weight,w-.01f,.01f);
        material=tile;
    }
    void bar(Vec3 a,Vec3 b,double width,int color) {
        Vec3 axis=b.subtract(a).normalize();
        if(axis.lengthSqr()<.1) return;
        Vec3 x=SkillMesh.facingSide(axis,Z).scale(width/2),z=axis.cross(x);
        Vec3 u=a.add(x).add(z),v=a.subtract(x).add(z),w=a.subtract(x).subtract(z),q=a.add(x).subtract(z);
        Vec3 d=b.subtract(a);
        face(u,v,w,q,color,.66f); face(u.add(d),q.add(d),w.add(d),v.add(d),color,1);
        face(u,u.add(d),v.add(d),v,color,.92f); face(v,v.add(d),w.add(d),w,color,.72f);
        face(w,w.add(d),q.add(d),q,color,.99f); face(q,q.add(d),u.add(d),u,color,.82f);
    }
    void arrow(Vec3 tail,Vec3 tip,int tint) {
        var axis=tip.subtract(tail);
        bar(tail,tip,.024,0xcd9955);
        bar(tail,tail.add(axis.scale(.18)),.05,0xf8e7c8);
        bar(tip.subtract(axis.scale(.095)),tip,.057,tint);
    }
    private void bow(Vec3 grip,Vec3 up,Vec3 forward,Vec3 tail,int count) {
        material=0;
        for(int side:new int[]{1,-1}) {
            Vec3 a=grip.add(up.scale(side*.12)),b=grip.add(up.scale(side*.35)).subtract(forward.scale(.05));
            Vec3 c=grip.add(up.scale(side*.55)).subtract(forward.scale(.21));
            Vec3 d=grip.add(up.scale(side*.64)).subtract(forward.scale(.24));
            bar(grip,a,.085,0x99552e); bar(a,b,.068,0xc6894c); bar(b,c,.056,0x8e542b);
            bar(c,d,.049,0xe7b762); bar(a,a.add(up.scale(side*.052)),.09,0xf0c470);
            bar(b,b.lerp(c,.4),.075,0x3d8655);
            bar(b.lerp(c,.32),b.lerp(c,.42),.077,0xebbd6d);
            bar(a.lerp(b,.72),a.lerp(b,.82),.072,0x754020);
            bar(c.lerp(d,.84),d,.057,0x684224);
            bar(d,tail,.0095,0xfce9bf);
        }
        material=-1;
        if(count>0) {
            Vec3 side=forward.cross(up);
            for(int i=0;i<count;i++) {
                Vec3 offset=side.scale((i-(count-1)*.5)*.052).add(up.scale(.072));
                arrow(tail.add(offset),grip.add(forward.scale(.28)).add(offset),0xe3e7de);
            }
        }
    }
    private void quiver(int ammo) {
        material=1;
        Vec3 up=new Vec3(.65,-.76,0),side=new Vec3(.76,.65,0);
        Vec3 c=new Vec3(0,.32,.395);
        bar(c.subtract(up.scale(.52)),c.add(up.scale(.45)),.245,0x9e5129);
        for(double height:new double[]{-.51,.19,.41}) {
            Vec3 start=c.add(up.scale(height));
            bar(start,start.add(up.scale(.069)),.274,height==.19?0xb47b3a:0x623820);
        }
        for(int sideSign:new int[]{-1,1}) {
            var seam=c.add(side.scale(sideSign*.099)).add(0,0,.126);
            bar(seam.subtract(up.scale(.45)),seam.add(up.scale(.43)),.022,0xd98b4c);
            var vane=c.add(0,0,.135);
            bar(vane,vane.add(side.scale(sideSign*.077)).add(up.scale(.11)),.043,0x4f9960);
        }
        bar(c.add(0,0,.146),c.add(up.scale(.082)).add(0,0,.146),.057,0xffcb69);
        material=-1;
        for(int i=0;i<Math.min(3,ammo);i++) {
            var start=c.add(side.scale((i-1)*.069)).add(up.scale(.43));
            arrow(start.add(up.scale(i==1?.32:.24)).add(side.scale((i-1)*.045)),start,0x774329);
        }
    }
    static boolean hand(StyleState s,double t) {
        return switch(s.phase()) {
            case "OFF" -> false;
            case "DRAWING",StyleService.SIMPLE_DRAWING -> t>=.33;
            case "SHEATHING" -> t<.25;
            default -> true;
        };
    }
    /** @param forward where the arm of the bow points, @param up the side of that arm which looks up when it aims. */
    private record Grip(Vec3 at,Vec3 forward,Vec3 up) {}
    private void drawn(AbstractClientPlayer p,StyleState s,double now,Grip hand,Vec3 left) {
        var k=HighwoodClient.state(p);
        // The fist holds the bow, so the bow takes every turn of the arm.
        Vec3 grip=hand.at,forward=hand.forward,up=hand.up;
        double t=(now-s.phaseStart())/20.;
        boolean wake=s.phase().equals(StyleService.AWAKENING);
        int act=k==null?0:k.action();
        double age=k==null?0:now-k.start();
        int count=k!=null && k.nocked() && k.ammo()>0?1:0;
        if(wake) count=t<.83?1:t>=1.46 && t<2.58?6:0;
        if(act==5) count=age<17?1:0;
        if(act==7) count=1;
        double grab=k==null || wake?-1:k.retrieval(now);
        if(grab>=0) {
            count=0;
            if(grab>.33) {
                var tip=left.add(up.scale(-.23)).add(forward.scale(.5)).lerp(grip.add(up.scale(.07)).add(forward.scale(.25)),ease((grab-.5)*2));
                arrow(left,tip,k.order()==0?0xd9e2d4:COLORS[(k.order()&7)-1]);
            }
        }
        string(grip,up,forward,left,count);
    }
    private void string(Vec3 grip,Vec3 up,Vec3 forward,Vec3 left,int count) {
        Vec3 tail=grip.subtract(forward.scale(.24));
        if(count>0) {
            // The string follows the fingers only as far as they stand behind it.
            Vec3 fingers=left.subtract(up.scale(.067)).subtract(grip);
            double pull=-fingers.dot(forward);
            double weight=ease((pull-.24)/.16)*(1-ease((fingers.length()-.95)/.25));
            tail=tail.lerp(grip.add(fingers),weight);
        }
        bow(grip,up,forward,tail,count);
    }
    static void mob(PoseStack pose,MultiBufferSource buffers,int light,
                    net.minecraft.client.model.geom.ModelPart[] parts,boolean drawing) {
        var model = new HighwoodModel(pose,buffers,light);
        pose.pushPose();
        parts[0].translateAndRotate(pose);
        model.quiver(12);
        pose.popPose();
        var arm = new PoseStack();
        parts[2].translateAndRotate(arm);
        var turn = arm.last().normal();
        Vec3 grip = wrist(parts[2],-1).add(new Vec3(turn.transform(new Vector3f(.094f,0,0))));
        model.string(grip,new Vec3(turn.transform(new Vector3f(0,0,-1))).normalize(),
                new Vec3(turn.transform(new Vector3f(0,1,0))).normalize(),wrist(parts[3],1),drawing?1:0);
    }

    static void player(PoseStack pose,MultiBufferSource buffers,int light,AbstractClientPlayer p,PlayerModel<?> m,StyleState s,float partial) {
        if(s.swords().size()!=2) return;
        var model=new HighwoodModel(pose,buffers,light);
        double now=p.level().getGameTime()+(double)partial;
        boolean held=hand(s,(now-s.phaseStart())/20.);
        pose.pushPose();
        m.body.translateAndRotate(pose);
        var k=HighwoodClient.state(p);
        int ammo=k==null || s.phase().equals("OFF")?s.swords().get(1).getOrDefault(net.minecraft.core.component.DataComponents.CONTAINER,
                net.minecraft.world.item.component.ItemContainerContents.EMPTY).stream().mapToInt(net.minecraft.world.item.ItemStack::getCount).sum():k.ammo();
        model.quiver(ammo);
        if(!held) {
            Vec3 grip=new Vec3(0,.31,.19);
            model.bow(grip,new Vec3(-.65,-.76,0),new Vec3(-.76,.65,0),grip.add(.18,-.155,0),0);
        }
        pose.popPose();
        if(held) {
            var arm=new PoseStack();
            m.rightArm.translateAndRotate(arm);
            var turn=arm.last().normal();
            var inner=new Vec3(turn.transform(new Vector3f(.094f,0,0)));
            model.drawn(p,s,now,new Grip(wrist(m.rightArm,-1).add(inner),new Vec3(turn.transform(new Vector3f(0,1,0))).normalize(),
                    new Vec3(turn.transform(new Vector3f(0,0,-1))).normalize()),wrist(m.leftArm,1));
        }
    }
    private static Vec3 wrist(net.minecraft.client.model.geom.ModelPart arm,int side) {
        var stack=new PoseStack();
        arm.translateAndRotate(stack);
        var v=stack.last().pose().transformPosition(new Vector3f(side/16f,.54f,-.03f));
        return new Vec3(v.x,v.y,v.z);
    }
    // The hand is drawn after the world, with its own projection. Carry only its
    // screen coordinates to the next frame so walking never adds a world offset.
    private static Vector3f gripScreen;
    private static double gripTime;
    static Vec3 previewStart(Vec3 start,Vec3 eye,Matrix4f world,double now) {
        if(gripScreen==null || now<gripTime || now-gripTime>2) return start;
        float depth=world.transformProject(start.subtract(eye).toVector3f()).z;
        var screen=new Vector3f(gripScreen.x,gripScreen.y,depth);
        var point=new Vec3(new Matrix4f(world).invert().transformProject(screen)).add(eye);
        return point.distanceToSqr(start)<.64?point:start;
    }
    static void hands(RenderHandEvent event,AbstractClientPlayer p,AnimationRenderer.Pose frame,Map<String,JsonObject> rig) {
        var s=StyleClient.local();
        double now=p.level().getGameTime()+(double)event.getPartialTick();
        if(!hand(s,(now-s.phaseStart())/20.)) return;
        var model=new HighwoodModel(event.getPoseStack(),event.getMultiBufferSource(),event.getPackedLight());
        Vec3[] grips=new Vec3[2];
        Vec3 forward=Z,up=UP;
        for(int i=0;i<2;i++) {
            String bone=i==0?"right_arm":"left_arm";
            float[] a=frame.transform(bone),pivot=AnimationRenderer.Clip.vec(rig.get(bone).get("origin"));
            int sign=i==0?1:-1;
            var q=new Quaternionf().rotationZYX((float)toRadians(a[5]),(float)toRadians(a[4]),(float)toRadians(a[3]));
            Vector3f v=q.transform(new Vector3f(sign/16f,-.54f,.03f));
            if(i==0) {
                forward=new Vec3(q.transform(new Vector3f(0,-1,0)));
                up=new Vec3(q.transform(new Vector3f(0,0,-1)));
            }
            grips[i]=new Vec3((pivot[0]+a[0]-sign*1.25)/16,(pivot[1]+a[1]-28)/16,(pivot[2]+a[2]-3)/16).add(v.x,v.y,v.z);
        }
        var projection=new Matrix4f(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrix());
        var local=event.getPoseStack().last().pose().transformPosition(grips[0].add(-.094,.072,0).toVector3f());
        gripScreen=projection.transformProject(local);
        gripTime=now;
        model.drawn(p,s,now,new Grip(grips[0].add(-.094,0,0),forward,up),grips[1]);
    }
    void bird(Vec3 at) {
        material=2;
        bar(at.add(0,.16,-.35),at.add(0,.16,.32),.36,0xc47b38);
        bar(at.add(0,.14,.31),at.add(0,.14,.56),.27,0x295b4d);
        bar(at.add(0,.24,.57),at.add(0,.39,.62),.095,0xffbd4c);
        for(int side:new int[]{1,-1}) {
            bar(at.add(.135*side,.2,.48),at.add(.155*side,.2,.48),.05,0x151b19);
            for(int i=0;i<4;i++) {
                Vec3 base=at.add(.14*side,.11,.23-i*.115);
                Vec3 end=base.add((.58-.07*i)*side,0,-.32);
                bar(base,end,.117,i<2?0x327766:0x20483f);
                bar(end, end.add(.12*side,0,-.08),.106,0xe6c777);
            }
        }
        material=-1;
        arrow(at.add(.26,1,-.18),at.add(0,.3,0),0xd6decd);
    }
}
