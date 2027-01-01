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
import static fightingarts.KungFu.*;

public final class KungFuAnimation {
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
            for(var raw:resource("styles/kungfu_rig").getAsJsonArray("groups")) {
                var g=raw.getAsJsonObject();
                rig.put(g.get("name").getAsString(),g);
            }
            for(var e:resource("animations/kungfu").getAsJsonObject("animations").entrySet())
                if(!e.getKey().endsWith("_legs") && !e.getKey().endsWith("_upper"))
                    clips.put(e.getKey().substring(3),Clip.read(e.getValue().getAsJsonObject()));
        } catch(java.io.IOException e) { throw new IllegalStateException("Kung-Fu rig",e); }
    }
    static double headHeight(double seconds) {
        if(seconds>.82) return 1.55;
        load();
        var pose=clips.get("enter_mode_full").sampleOnce(seconds);
        return AnimationRenderer.world("head",pose,new HashMap<>(),rig).m31()/16.+.14;
    }
    static void jump(AbstractClientPlayer actor,boolean right) {
        legs.computeIfAbsent(actor,p->new LegCycle()).leadJump(right);
    }
    private record Stage(String name,double start) {}
    private static final Map<AbstractClientPlayer,Stage> gaitClock=new WeakHashMap<>();

    // Transfer just the per-frame displacement from the reference guard. The authored
    // asymmetry of Kung-Fu is preserved on both sides of a change in locomotion.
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
        var k=KungFuClient.state(p);
        boolean fist=k!=null && k.fist();
        double dx=p.getX()-p.xo,dz=p.getZ()-p.zo,speed=Math.hypot(dx,dz);
        boolean moving=speed>.014, air=AnimationRenderer.usesAirPose(p,fp);
        String transition=EnxadaAnimationTiming.transition(s.phase(),s.mode());
        String gait=moving?AnimationRenderer.walkingGait(p,dx,dz).substring(3):null;
        String name=fp?"fp_"+AnimationRenderer.firstPersonGait(p,moving,p.isSprinting()):
                moving?gait:(p.isCrouching()?"idle_crouch":"idle")+(fist?"2":"");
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
        if(transition==null && k!=null && k.action()==4) {
            double flight=now-k.start();
            float tuck=(float)(ease(flight/3)*ease((16-flight)/5));
            if(fp) {
                pose=clips.get("fp_idle").sample(cycle);
                for(String arm:List.of("left_arm","right_arm")) adjust(pose,arm,-15*tuck,0,0,-3*tuck,2*tuck);
            } else pose=pose.mix(clips.get("skill4").sampleOnce(0),tuck);
            name="acrobat";
        }
        if(transition==null && k!=null && k.action()!=0 && k.action()!=4) {
            int a=k.action();
            double ticks=Math.max(0,CombatFeedbackClient.poseTick(p.getUUID(),now,k.start())-k.start());
            boolean burst=a==1 || a==6 && fist;
            double beat=a==1?4:2;
            int n=burst?(int)(ticks/beat):s.combo()-1;
            double t=burst?ticks%beat/beat*.18:ticks/20;
            boolean second=burst?(a==1?n>0:n%2==1):s.combo()==2;
            boolean kick=!fist && (a==BASIC || a==1);
            String hit=switch(a) {
                case CROUCH -> "hit_crouch";
                case FALL -> "hit_falling";
                case 2 -> fist?"hit_combopunch2":"skill2";
                case 3 -> fist?"hit_combopunch":"skill3";
                case 5,6 -> "hit_combopunch2";
                default -> kick?(second?"hit_combo2":"hit_combo1"):(second?"hit_combopunch2":"hit_combopunch");
            };
            if(a==2 && !fist) t=k.contact()<0?0:Math.max(0,(now-k.contact())/20.)*3;
            var source=clips.get(hit).sampleOnce(t);
            var action=source;
            float w=burst?1:(float)(ease(ticks/2)*ease(((a==3&&!fist?22:a>=BASIC?RECOVERY:15)-ticks)/4));
            if(a==2 && !fist) w=1;
            if(!fp) for(String bone:List.of("body","head","right_arm","left_arm","left_leg","right_leg")) {
                boolean leg=bone.endsWith("_leg");
                if(leg && (fp || fist && a!=FALL && a!=CROUCH)) continue;
                boolean translate=bone.endsWith("_arm") || leg || !(moving || p.isCrouching());
                pose.blendChannels(action,bone,w,translate,true);
            }
            double phase=burst?t/.18:ticks/(a==3&&!fist?10:7.);
            float drive=(float)(ease(phase/.43)*ease((1-phase)/.49));
            double seed=k.start()*2.39996+n*1.71;
            float lateral=(float)Math.sin(seed)*drive, high=(float)Math.cos(seed)*drive;
            if(fp) {
                // Both punch clips drive the left arm. The right hand stays on the gait.
                if(fist && a!=CROUCH && a!=FALL) {
                    float[] home=clips.get("fp_hitcombo1").sampleOnce(0).transform("left_arm");
                    float[] wrist=source.transform("left_arm");
                    float[] origin=clips.get(hit).sampleOnce(0).transform("left_arm");
                    float angle=net.minecraft.util.Mth.wrapDegrees(wrist[3]-origin[3]);
                    float travel=Math.clamp(origin[2]-wrist[2],0,4);
                    float power=a==2?1.16f:1f;
                    float pull=(float)(Math.sin(Math.PI*ease(phase/.23)));
                    adjust(pose,"left_arm",drive*(6+angle*.08f)-pull*3,drive*(-9-home[4])+2*lateral,
                            drive*1.85f+.35f*lateral,drive*1.35f+.55f*high,
                            pull*.85f-power*drive*(4.8f+.5f*travel));
                }
            } else if(a!=2 || fist) {
                float pitch=Math.clamp(p.getViewXRot(partial),-65,65)*drive;
                float yaw=Math.clamp(net.minecraft.util.Mth.wrapDegrees(p.getViewYRot(partial)-p.yBodyRot),-45,45)*drive;
                adjust(pose,"body",-pitch*.32f,-yaw*.36f+5*lateral,.55f*lateral,.28f*high,0);
                String limb=a==CROUCH?"right_leg":kick||a==FALL||!fist&&a==3?"left_leg":"left_arm";
                adjust(pose,limb,-pitch*.64f+high*8,-yaw*.55f+9*lateral,.42f*lateral,.6f*high,-drive*.55f);
                adjust(pose,"head",pitch*.18f,0,0,0,0);
                if(burst) adjust(pose,limb,high*15,lateral*16,0,drive,-drive*2);
            }
            name=hit+"@"+k.start();
            if(burst) name="burst"+k.start();
        }
        var guard=DefenseClient.pose(p,s);
        if(guard!=null) {
            String prefix=fp?"fp_defend_":"defend_";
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
            var k=KungFuClient.state(p);
            if(k!=null && (k.action()>=BASIC || k.action()==1 || k.action()==3 || k.action()==2 && k.fist() || k.action()==6 && k.fist())) {
                boolean leg=k.action()==CROUCH || k.action()==FALL || !k.fist();
                boolean right=k.action()==CROUCH;
                String limb=(right?"right_":"left_")+(leg?"leg":"arm");
                var v=AnimationRenderer.world(limb,pose,new HashMap<>(),rig).transformPosition(new org.joml.Vector3f(0,-11,0));
                var tip=new net.minecraft.world.phys.Vec3(-v.x/16,v.y/16,-v.z/16).yRot((float)Math.toRadians(-p.yBodyRot));
                KungFuWater.trace(p,k,p.getPosition(partial).add(tip),partial);
            }
            ConsumableClient.poseLeftArm(model,p,partial);
        }
        model.hat.copyFrom(model.head); model.jacket.copyFrom(model.body);
        model.leftSleeve.copyFrom(model.leftArm); model.rightSleeve.copyFrom(model.rightArm);
        model.leftPants.copyFrom(model.leftLeg); model.rightPants.copyFrom(model.rightLeg);
    }
    public static boolean hand(RenderHandEvent event) {
        if(!KungFuClient.equipped()) return false;
        var p=MC.player;
        if(event.getHand()!=InteractionHand.MAIN_HAND || p.isInvisible()
                || !(MC.getEntityRenderDispatcher().getRenderer(p) instanceof PlayerRenderer renderer)) return true;
        var model=renderer.getModel();
        var frame=frame(p,StyleClient.local(),event.getPartialTick(),true);
        var use=ConsumableClient.frame(p,event.getPartialTick());
        var k=KungFuClient.state(p);
        if(k!=null && (k.action()==FALL || k.action()==CROUCH || !k.fist() &&
                (k.action()==1 || k.action()==BASIC || k.action()==3))) {
            double age=p.level().getGameTime()+event.getPartialTick()-k.start();
            double t=k.action()==1?age%4/4:age/(k.action()==3?11:7);
            double reach=ease(t/.42)*ease((1-t)/.46);
            if(reach>.01) {
                boolean right=k.action()==CROUCH;
                double side=right?1:-1;
                var stack=event.getPoseStack();
                stack.pushPose();
                stack.translate(side*(.32-.17*reach),-.85+.44*reach,-.28-.13*reach);
                stack.mulPose(com.mojang.math.Axis.YP.rotationDegrees((float)(side*(32-50*t))));
                stack.mulPose(com.mojang.math.Axis.XP.rotationDegrees((float)(25+reach*(right?65:85)-t*7)));
                stack.scale(.91f,-.91f,.91f);
                var skin=event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(p.getSkin().texture()));
                FirstPersonStyleRenderer.renderDetached(right?model.rightLeg:model.leftLeg,stack,skin,event.getPackedLight());
                FirstPersonStyleRenderer.renderDetached(right?model.rightPants:model.leftPants,stack,skin,event.getPackedLight());
                stack.popPose();
            }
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
        return true;
    }
}
