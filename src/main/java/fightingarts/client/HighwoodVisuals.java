package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import fightingarts.*;
import net.minecraft.client.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.*;
import net.minecraft.world.level.ClipContext;
import static fightingarts.Highwood.*;
import static fightingarts.client.HighwoodClient.*;
import static java.lang.Math.*;

final class HighwoodVisuals {
    private static final Vec3 UP=new Vec3(0,1,0);
    static void render(PoseStack pose,MultiBufferSource.BufferSource buffers,Camera camera,double now,float partial,org.joml.Matrix4f projection,org.joml.Matrix4f view) {
        if(states.isEmpty() && pulses.isEmpty() && ropes.isEmpty()) return;
        record Preview(SkillMesh.Knot[] ribbon,int tint) {}
        var previews=new java.util.ArrayList<Preview>();
        var model=new HighwoodModel(pose,buffers,-1);
        var k=state(MC.player);
        if(equipped() && k!=null && k.ammo()>0 && k.nocked() && (zoom || k.action()==DRAW)) {
            var full=StyleClient.local().mode()==StyleMode.AWAKENED;
            int count=k.fan()?(full?8:3):1;
            var mask=assignment(k.order(),count);
            var world=MC.options.getCameraType().isFirstPerson() && camera.getEntity()==MC.player
                    ?new org.joml.Matrix4f(projection).mul(view):null;
            Vec3 origin=null;
            var target=k.mark()>now?HighwoodFlight.aim(MC.player,partial):null;
            for(int i=0;i<count;i++) {
                var path=HighwoodFlight.launch(MC.player,k.action()==DRAW?max(4,now-k.start()):16,i,count,k.bounce()?(full?12:3):0,target,partial);
                int color=color(mask[i]);
                var points=new java.util.ArrayList<Vec3>();
                if(origin==null) origin=world==null?path.pos:HighwoodModel.previewStart(path.pos,camera.getPosition(),world,now);
                points.add(origin);
                for(int n=0;n<160 && !path.done;n++) for(var leg:path.step(MC.player)) {
                    points.add(leg.to());
                    if(leg.wall()!=null) {
                        var normal=Vec3.atLowerCornerOf(leg.wall().getDirection().getNormal());
                        ring(model,leg.to().add(normal.scale(.045)),normal,leg.rebound()?.38:.22,.044,color);
                    }
                }
                var ribbon=new SkillMesh.Knot[points.size()];
                Vec3 last=Vec3.ZERO;
                for(int n=0;n<points.size();n++) {
                    var v=points.get(n);
                    var tangent=points.get(min(points.size()-1,n+1)).subtract(points.get(max(0,n-1)));
                    Vec3 side=SkillMesh.facingSide(tangent,v.subtract(camera.getPosition()));
                    if(side.dot(last)<0) side=side.scale(-1);
                    last=side;
                    double d=v.distanceTo(camera.getPosition());
                    ribbon[n]=new SkillMesh.Knot(v,side.scale(min(.28,.009+d*.0051)),0,.93f);
                }
                // Batch these separately: BufferSource changes builders on a layer switch.
                previews.add(new Preview(ribbon,color));
            }
        }
        for(var f:ropes.values()) {
            var points=points(f,now);
            Vec3 hand=null;
            for(var seat:riders.values()) if(seat.target()==f.actor() && seat.to().x>0) {
                var owner=MC.level.getEntity(seat.actor());
                if(owner!=null) hand=owner.getPosition(partial).add(0,owner.getBbHeight()*.71,0);
            }
            // Interpolate the moving end onto the harness, tapering correction to
            // zero at the hook. Alternate bindings and a light strand on the braid.
            Vec3 delta=hand==null?Vec3.ZERO:hand.subtract(points.getLast());
            Vec3 a=points.getFirst(),side=new Vec3(.015,0,.015);
            model.bar(a,a.add(0,.12,0),.115,0x6c553b);
            model.rope(true);
            for(int i=1;i<points.size();i++) {
                double u=(double)i/(points.size()-1);
                Vec3 b=points.get(i).add(delta.scale(u*u*u));
                model.bar(a,b,.044,0x8f592e);
                Vec3 twist=new Vec3(.022*cos(i*2),.008*sin(i*1.8),.022*sin(i*2));
                model.bar(a.add(side),b.add(twist),.022,0xeec782);
                if(i%2==1) model.bar(a,a.lerp(b,.1),.061,0x4f3428);
                a=b; side=twist;
            }
            model.rope(false);
        }
        for(var f:pulses) {
            double t=(now-f.start())/f.duration();
            if(t<0 || t>=1) continue;
            Vec3 a=f.from(),b=f.to(),dir=b.subtract(a).normalize();
            if(f.kind()==Effect.SHOT) {
                Vec3 v=a.lerp(b,t);
                model.arrow(v.subtract(dir.scale(.9)),v,0xffcf6e);
            }
        }
        for(var p:MC.level.players()) {
            var s=AnimationRenderer.STATES.get(p.getUUID());
            if(s==null || s.style()!=StyleId.HIGHWOOD || !s.phase().equals(StyleService.AWAKENING)) continue;
            double t=(now-s.phaseStart())/20;
            Vec3 base=p.getPosition(partial),front=Vec3.directionFromRotation(0,p.yBodyRot),right=front.cross(UP);
            Vec3 bird=ground(base.add(front.scale(2)).add(right.scale(1.4)));
            if(t>=4.12 && t<5.46) model.bird(bird.add(0,14*(1-Math.pow(Math.clamp((t-4.12)/.25,0,1),2)),0));
            if(t>=4.37 && t<5.07) {
                double u=(t-4.37)/.7;
                for(int i=0;i<28;i++) {
                    Vec3 v=bird.add(cos(i*2.4)*u*2,.24+sin(u*PI)*(1+.6*sin(i)),sin(i*2.4)*u*2);
                    model.bar(v,v.add(.13*cos(i),.09,.12*sin(i)),.065*(1-u),0xffecbf);
                }
            }
            if(t>=5.14 && t<5.46) for(int i=0;i<6;i++) {
                Vec3 tip=site(base,front,right,i).add(0,Math.max(0,5.46-t)*47,0);
                model.arrow(tip.add(0,1.45,0),tip,COLORS[i]);
            }
        }
        buffers.endBatch(HighwoodModel.LAYER);
        for(var preview:previews) SkillMesh.aimRibbon(pose,buffers,preview.ribbon(),SkillMesh.SLASH_WAKE,preview.tint());
        if(!previews.isEmpty()) buffers.endBatch(SkillMesh.layer(SkillMesh.SLASH_WAKE));
        new HighwoodVfx(pose,buffers,camera,now).draw();
        for(var f:pulses) if(f.kind()==Effect.DEBRIS) {
            double t=(now-f.start())/f.duration();
            if(t<0 || t>=1) continue;
            var v=f.from().lerp(f.to(),t).add(0,3*sin(t*PI),0);
            pose.pushPose();
            pose.translate(v.x,v.y,v.z);
            pose.mulPose(com.mojang.math.Axis.XP.rotation((float)(t*7)));
            pose.scale(.72f,.72f,.72f);
            MC.getBlockRenderer().renderSingleBlock(net.minecraft.world.level.block.Block.stateById(f.target()),pose,buffers,0xf000f0,0);
            pose.popPose();
        }
    }
    static Vec3 site(Vec3 base,Vec3 front,Vec3 right,int i) {
        double[] lateral={-2.25,2.25,-5.55,5.55,-11.05,11.05};
        double[] depth={2.45,2.45,.05,.05,-2.55,-2.55};
        return ground(base.add(right.scale(lateral[i])).add(front.scale(depth[i])));
    }
    static Vec3 ground(Vec3 point) {
        var hit=MC.level.clip(new ClipContext(point.add(0,3,0),point.add(0,-5,0),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,MC.player));
        return hit.getType()==HitResult.Type.MISS?point:hit.getLocation();
    }
    static int color(int mask) { return mask==0?0xffedb3:COLORS[Integer.numberOfTrailingZeros(mask)]; }
    static void ring(HighwoodModel m,Vec3 o,Vec3 normal,double r,double width,int color) {
        Vec3 x=SkillMesh.facingSide(normal,UP),z=normal.cross(x);
        Vec3 prev=o.add(x.scale(r));
        for(int i=1;i<=32;i++) {
            Vec3 v=o.add(x.scale(cos(i*PI/16)*r)).add(z.scale(sin(i*PI/16)*r));
            m.bar(prev,v,width,color); prev=v;
        }
    }
}
