package fightingarts.client;

import com.google.gson.*;
import fightingarts.*;
import fightingarts.client.AnimationRenderer.*;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Quaternionf;
import static fightingarts.Highwood.*;

public final class HighwoodAnimation {
    private static final Minecraft MC=Minecraft.getInstance();
    private static final Map<String,Clip> clips=new HashMap<>();
    private static final Map<String,JsonObject> rig=new LinkedHashMap<>();
    private static final Map<AbstractClientPlayer,LegCycle> legs=new WeakHashMap<>();
    private static final Map<AbstractClientPlayer,Playback> body=new WeakHashMap<>(), hands=new WeakHashMap<>();
    private record Playback(String source, double tick, Pose pose, PoseTransition transition) {}

    private static JsonObject resource(String name) throws java.io.IOException {
        var id=ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID,name+".json");
        try(var reader=new InputStreamReader(MC.getResourceManager().getResourceOrThrow(id).open(),StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }
    static MobPresentation.Track mobTrack(String name) {
        load();
        return new MobPresentation.Track(clips.get(name), rig);
    }

    private static void load() {
        if(!clips.isEmpty()) return;
        try {
            for(var raw:resource("styles/arco_rig").getAsJsonArray("groups")) {
                var g=raw.getAsJsonObject();
                rig.put(g.get("name").getAsString(),g);
            }
            for(var e:resource("animations/arco").getAsJsonObject("animations").entrySet())
                if(!e.getKey().endsWith("_legs") && !e.getKey().endsWith("_upper"))
                    clips.put(e.getKey().substring(3),Clip.read(e.getValue().getAsJsonObject()));
        } catch(java.io.IOException e) { throw new IllegalStateException("Highwood rig",e); }
    }
    static void jump(AbstractClientPlayer actor,boolean right) {
        legs.computeIfAbsent(actor,p->new LegCycle()).leadJump(right);
    }
    private record Stage(String name,double start) {}
    private static final Map<AbstractClientPlayer,Stage> gaitClock=new WeakHashMap<>();

    // Transfer just the per-frame displacement from the reference guard. The authored
    // asymmetry of Highwood is preserved on both sides of a change in locomotion.
    private static Pose locomotion(String name,double time,double idleTime) {
        Pose pose=clips.get("fp_idle").sample(idleTime);
        if(name.equals("fp_idle")) return pose;
        Clip motion=AnimationRenderer.firstPersonReference(name);
        if(motion==null) return pose;
        Pose rest=AnimationRenderer.firstPersonReference("fp_idle").sample(time);
        Pose step=motion.sample(time);
        for(String side:List.of("left_arm","right_arm")) {
            float[] v=pose.transform(side),a=rest.transform(side),b=step.transform(side);
            float[] r=new float[3],x=new float[3];
            for(int i=0;i<3;i++){
                float dr=net.minecraft.util.Mth.wrapDegrees(b[i+3]-a[i+3]);
                // Limit the high sword lift at terminal fall so it never crosses the eyes.
                r[i]=v[i+3]+Math.clamp(dr,-10f,10f);
                x[i]=v[i]+Math.clamp(b[i]-a[i],-1.6f,1.6f);
            }
            pose.rotation().put(side,r);
            pose.position().put(side,x);
        }
        return pose;
    }
    private static Pose frame(AbstractClientPlayer p,StyleState s,float partial,boolean fp) {
        load();
        double now=p.level().getGameTime()+(double)partial;
        double age=Math.max(0,now-s.phaseStart())/20.;
        var k=HighwoodClient.state(p);
        boolean empty=k!=null && (!k.nocked() || k.ammo()==0);
        double dx=p.getX()-p.xo,dz=p.getZ()-p.zo,speed=Math.hypot(dx,dz);
        var seat=HighwoodClient.riders.get(p.getId());
        boolean holding=seat!=null && seat.to().x==0;
        boolean moving=!holding && speed>.014, air=!holding && AnimationRenderer.usesAirPose(p,fp);
        String transition=EnxadaAnimationTiming.transition(s.phase(),s.mode());
        String gait=moving?AnimationRenderer.walkingGait(p,dx,dz).substring(3):null;
        String name=fp?"fp_"+AnimationRenderer.firstPersonGait(p,moving,p.isSprinting()):
                moving?gait:(p.isCrouching()?"idle_crouch":"idle")+(empty?"2":"");
        if(air) name=(fp?"fp_":"")+(p.getDeltaMovement().y>.015?"jump":p.fallDistance>2?"fall_loop":"fall");
        double cycle=now/20.;
        Pose pose;
        if(fp) {
            Stage stage=gaitClock.get(p);
            if(stage==null || !name.equals(stage.name()) || now<stage.start()) {
                stage=new Stage(name,now);
                gaitClock.put(p,stage);
            }
            pose=locomotion(name,(now-stage.start())/20.,cycle);
        } else pose=clips.getOrDefault(name,clips.get("idle")).sample(cycle);
        if(transition!=null) {
            name=transition;
            if(!fp) pose=clips.get(transition).sampleOnce(age);
            else {
                pose=clips.get("fp_idle").sample(cycle);
                double t=ease(age/seconds(s.phase(),s.mode()));
                float drop=(float)(s.phase().equals("SHEATHING")?t:1-t);
                for(String arm:List.of("right_arm","left_arm")) adjust(pose,arm,0,0,0,-17*drop,0);
            }
        }
        if(!fp && (transition==null || AnimationRenderer.keepsLegMotion(s.phase()))) {
            var step=legs.computeIfAbsent(p,x->new LegCycle());
            step.update(now,air,air && gait==null?"walk":gait,speed,p.getAbilities().flying,clips,"");
            Clip track=step.gait()==null?null:clips.get(step.gait());
            if(track!=null && (moving || air)) {
                var walk=track.sample(AnimationRenderer.wrapCycle(step.phase())*track.length());
                for(String bone:List.of("right_leg","left_leg")) pose.overlayChannels(walk,bone,7,7,7);
            }
            double landed=AnimationRenderer.landingAge(p,now);
            if(transition==null && !air && landed>=0 && landed<1.5) {
                name=AnimationRenderer.walkingLanding(p,(long)now,speed)?"fall_ground_walk_transition":"fall_ground";
                pose=pose.mix(clips.get(name).sampleOnce(landed),(float)ease((1.5-landed)/.25));
            }
        }
        if(transition==null && k!=null && k.action()!=0) {
            double t=Math.max(0,now-k.start())/20.;
            String action=switch(k.action()) {
                case DRAW,7 -> t<.5?"hit_start":"hit_loop";
                case RELEASE -> "hit_final";
                case FETCH -> "flecha";
                default -> "skill5";
            };
            String clip=fp?(action.equals("skill5")?"fp_hitstart":"fp_"+action.replace("_","")):action;
            if(fp && (action.equals("flecha") || action.equals("hit_final")))
                t*=clips.get(clip).length()/clips.get(action).length();
            if(fp && action.equals("skill5")) t=Math.min(t,.5);
            if(action.equals("hit_loop")) t-=.5;
            var gesture=action.equals("hit_loop")?clips.get(clip).sample(t):clips.get(clip).sampleOnce(t);
            for(String bone:List.of("right_arm","left_arm","left_item","right_item"))
                pose.overlayChannels(gesture,bone,7,7,7);
            if(!fp) {
                for(String bone:List.of("body","head")) pose.overlayChannels(gesture,bone,7,moving||p.isCrouching()?0:7,7);
                if(!moving && !p.isCrouching() && !air)
                    for(String bone:List.of("right_leg","left_leg")) pose.overlayChannels(gesture,bone,7,7,7);
            }
            float shake=k.action()==7?(float)(Math.sin(now*2.66)*Math.min(2,(now-k.start())/20)):0;
            float pitch=fp?0:-p.getViewXRot(partial)*(float)ease((now-k.start())/8);
            if(k.action()==7 || k.action()==DRAW) {
                adjust(pose,"body",shake+pitch*.35f,0,0,0,0);
                for(String arm:List.of("right_arm","left_arm")) adjust(pose,arm,pitch*.65f+shake,0,0,0,0);
            }
            if(fp && k.action()==5) for(String arm:List.of("right_arm","left_arm"))
                adjust(pose,arm,(float)(32*Math.sin(Math.PI*(now-k.start())/30)),0,0,0,0);
            name=clip+"@"+k.start();
        }
        if(transition==null && k!=null && k.action()!=FETCH && k.retrieval(now)>=0) {
            double u=k.retrieval(now);
            var track=clips.get(fp?"fp_flecha":"flecha");
            var retrieval=track.sampleOnce(track.length()*u);
            float weight=(float)(ease(u/.12)*ease((1-u)/.16));
            for(String bone:List.of("right_arm","left_arm","right_item","left_item"))
                pose.blendChannels(retrieval,bone,weight);
            name="flecha@"+k.grabStart();
        }
        var guard=DefenseClient.pose(p,s);
        if(guard!=null) {
            String prefix="defend_";
            var raised=AnimationRenderer.guardAnimation(guard,now,clips.get(prefix+"start"),clips.get(prefix+"loop"));
            if(raised!=null) for(String arm:List.of("left_arm","right_arm")) {
                float weight=AnimationRenderer.guardWeight(guard,now);
                if(!fp) pose.blendChannels(raised,arm,weight);
                else {
                    float side=arm.equals("left_arm")?1:-1;
                    adjust(pose,arm,weight*7,side*weight*9,side*1.5f*weight,2.3f*weight,weight*1.8f);
                }
            }
        }
        if(fp) {
            float offset=HighwoodClient.shouldAim() || k!=null && k.action()==5?0:1;
            for(String part:List.of("right_arm","left_arm"))
                adjust(pose,part,0,0,-.6f+3.5f*offset,-2.1f*offset,-1.6f-5.5f*offset);
        }
        var history=fp?hands:body;
        Playback previous=history.get(p);
        PoseTransition blend=null;
        double duration=k!=null && k.action()!=0?1.6:3;
        if(previous!=null && now>=previous.tick && now-previous.tick<15)
            blend=PoseTransition.between(name,now,previous.source,previous.pose,previous.transition,duration);
        if(blend!=null) pose=blend.sample(pose,now,duration);
        history.put(p,new Playback(name,now,pose,blend));
        return pose;
    }
    private static void adjust(Pose pose,String part,float pitch,float yaw,float x,float y,float z) {
        float[] v=pose.transform(part);
        pose.rotation().put(part,new float[]{v[3]+pitch,v[4]+yaw,v[5]});
        pose.position().put(part,new float[]{v[0]+x,v[1]+y,v[2]+z});
    }
    static void apply(PlayerModel<?> model, AbstractClientPlayer p, StyleState s, float partial) {
        if(s.phase().equals("OFF")) return;
        AnimationRenderer.tickMotion(p);
        var pose=frame(p,s,partial,false);
        AnimationRenderer.apply(model,pose,s.phase().equals("ACTIVE"),rig);
        if(s.phase().equals("ACTIVE")) {
            ConsumableClient.poseLeftArm(model,p,partial);
        }
        model.hat.copyFrom(model.head); model.jacket.copyFrom(model.body);
        model.leftSleeve.copyFrom(model.leftArm); model.rightSleeve.copyFrom(model.rightArm);
        model.leftPants.copyFrom(model.leftLeg); model.rightPants.copyFrom(model.rightLeg);
    }
    public static boolean hand(RenderHandEvent event) {
        if(!HighwoodClient.equipped()) return false;
        var p=MC.player;
        if(event.getHand()!=InteractionHand.MAIN_HAND || p.isInvisible()
                || !(MC.getEntityRenderDispatcher().getRenderer(p) instanceof PlayerRenderer renderer)) return true;
        var model=renderer.getModel();
        var frame=frame(p,StyleClient.local(),event.getPartialTick(),true);
        var use=ConsumableClient.frame(p,event.getPartialTick());
        // Roll both hands and the trajectory anchor together around the drawn grip.
        var stack=event.getPoseStack();
        stack.pushPose();
        double cant=HighwoodClient.bowCant(event.getPartialTick());
        if(cant>0 && use==null) {
            stack.translate(.04-.10*cant,-.26-.025*cant,0);
            stack.mulPose(new Quaternionf().rotationZ((float)Math.toRadians(-66*cant)));
            stack.translate(-.04,.26,0);
        }
        for(boolean right:new boolean[]{true,false}) {
            if(!right && use!=null && use.draw()>.4f) {
                FirstPersonStyleRenderer.renderConsumable(MC,p,model,event,use);
                continue;
            }
            String bone=right?"right_arm":"left_arm";
            float[] arm=frame.transform(bone), pivot=Clip.vec(rig.get(bone).get("origin"));
            var pose=event.getPoseStack();
            pose.pushPose();
            pose.translate((pivot[0]+arm[0]-(right?1.25:-1.25))/16,(pivot[1]+arm[1]-28)/16,(pivot[2]+arm[2]-3)/16);
            pose.mulPose(new Quaternionf().rotationZYX((float)Math.toRadians(arm[5]),(float)Math.toRadians(arm[4]),(float)Math.toRadians(arm[3])));
            pose.scale(arm[6],-arm[7],arm[8]);
            var skin=event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(p.getSkin().texture()));
            FirstPersonStyleRenderer.renderDetached(right?model.rightArm:model.leftArm,pose,skin,event.getPackedLight());
            FirstPersonStyleRenderer.renderDetached(right?model.rightSleeve:model.leftSleeve,pose,skin,event.getPackedLight());
            pose.popPose();
        }
        HighwoodModel.hands(event,p,frame,rig);
        stack.popPose();
        return true;
    }
}
