package fightingarts.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fightingarts.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import static fightingarts.KungFu.*;

public final class KungFuClient {
    private static final Minecraft MC=Minecraft.getInstance();
    private static final Map<UUID,Status> states=new HashMap<>();
    static final List<Fx> effects=new ArrayList<>();
    private static ClientLevel level;
    private static net.minecraft.client.CameraType previous;
    private static boolean forward;
    private static int held;
    private static Entity outlined;
    private static final ResourceLocation SCROLL=ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID,"textures/gui/kungfu_scroll.png");
    private static final ResourceLocation BAR=ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID,"textures/gui/kungfu_bar.png");
    private static final ResourceLocation SEALS=ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID,"textures/gui/kungfu_seals.png");
    private static final int[] SEAL_INDEX={0,1,2,3,4,5,6,7,8,3,9,10};
    static void install() {
        KungFu.status=s->{ world(); states.put(s.actor(),s); };
        KungFu.effects=f->{
            world();
            if(f.duration()>20) effects.removeIf(e->e.kind()==f.kind() && e.target()==f.target() && e.actor()==f.actor());
            if(effects.size()>=384) effects.removeFirst();
            effects.add(f);
            KungFuWater.start(f);
        };
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFogColor e)->{
            if(submerged()) { e.setRed(.025f); e.setGreen(.24f); e.setBlue(.48f); }
        });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.RenderFog e)->{
            if(submerged()) {
                e.setNearPlaneDistance(.05f);
                e.setFarPlaneDistance(10);
                e.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent e)->{
            if(e.getLevel().isClientSide() && e.getLevel()==level && e.getEntity() instanceof LivingEntity) release(e.getEntity());
        });
        AwakeningAtmosphere.register((viewer,partial)->{
            double brightness=0;
            if(MC.level!=null && MC.level.isNight()) for(var p:MC.level.players()) {
                var s=AnimationRenderer.STATES.get(p.getUUID());
                if(s==null || s.style()!=StyleId.KUNGFU || !s.phase().equals(StyleService.AWAKENING)) continue;
                double t=(MC.level.getGameTime()+partial-s.phaseStart())/20.;
                brightness=Math.max(brightness,.34*ease((30-viewer.distanceTo(p.position()))/7)*ease(t/.6)*ease((5.3-t)/.8));
            }
            return AwakeningAtmosphere.Sample.brighten(brightness);
        });
    }
    static void release(Entity actor) {
        if(actor==null) return;
        states.remove(actor.getUUID());
        effects.removeIf(e->e.actor()==actor.getId() || e.target()==actor.getId());
    }
    private static boolean submerged() {
        if(MC.player==null || MC.level!=level || !MC.player.isAlive()) return false;
        for(var f:effects) if(f.kind()==Effect.DROWN && f.target()==MC.player.getId()
                && level.getGameTime()-f.start()<400) return true;
        return false;
    }
    static Status state(Entity p) { return p==null?null:states.get(p.getUUID()); }
    private static void world() {
        if(level==MC.level) return;
        level=MC.level;
        effects.clear(); states.clear(); outlined=null; restoreCamera(); forward=false; held=0;
    }
    static void changed(StyleState s) {
        if(s.style()!=StyleId.KUNGFU || !s.phase().equals("ACTIVE")) {
            states.remove(s.playerId());
            if(MC.level!=null && MC.level.getPlayerByUUID(s.playerId()) instanceof Entity actor)
                effects.removeIf(e->e.actor()==actor.getId() && e.duration()>20);
        }
    }
    public static boolean equipped() {
        var s=StyleClient.local();
        return s!=null && s.style()==StyleId.KUNGFU && !s.phase().equals("OFF");
    }
    static void keys() {
        var s=StyleClient.local();
        for(int i=0;i<9;i++) while(MC.options.keyHotbarSlots[i].consumeClick()) {
            int n=i+1;
            if(!s.phase().equals("ACTIVE") || DefenseClient.localGuarding() || !enabled(s.mode(),n)) continue;
            
            if(n==1 || n==6 && state(MC.player)!=null && state(MC.player).fist()) {
                if(held!=0) continue;
                held=n;
            }
            input(n);
        }
    }
    static void tick() {
        world();
        if(level==null || MC.player==null) return;
        long now=level.getGameTime();
        effects.removeIf(f->now-f.start()>=f.duration());
        boolean cancel=!equipped() || MC.screen!=null || !MC.player.isAlive() || !StyleClient.local().phase().equals("ACTIVE");
        outlined=null;
        Status local=state(MC.player);
        if(!cancel && local!=null && !local.fist() && MC.options.keyHotbarSlots[5].isDown()
                && StyleClient.local().mode()==StyleMode.AWAKENED)
            outlined=local.action()==6?level.getEntity(local.target()):aim(MC.player,24,.8);
        if(!cancel && local!=null && !local.fist() && local.action()==2) {
            if(previous==null) previous=MC.options.getCameraType();
            MC.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
        } else restoreCamera();
        if(held!=0 && (cancel || !MC.options.keyHotbarSlots[held-1].isDown())) {
            input(-held);
            held=0;
        }
        var k=local;
        if(!cancel && k!=null && k.action()==4) {
            if(MC.options.keyShift.isDown()) input(DROP);
            if(forward!=MC.options.keyUp.isDown()) { forward=!forward; input(forward?FORWARD:-FORWARD); }
        } else forward=false;
    }
    private static void restoreCamera() {
        if(previous!=null) MC.options.setCameraType(previous);
        previous=null;
    }
    public static float orbit(float partial) {
        var k=state(MC.player);
        if(previous==null || k==null || k.action()!=2 || k.contact()<0) return 0;
        return (float)(360*ease((level.getGameTime()+partial-k.contact())/20));
    }
    public static Vec3 grabFocus(float partial) {
        var k=state(MC.player);
        var victim=k==null?null:level.getEntity(k.target());
        return victim==null?MC.player.getEyePosition(partial):victim.getEyePosition(partial).add(0,.22,0);
    }
    static boolean lock() {
        var k=state(MC.player);
        return equipped() && k!=null && (k.action()==1 || k.action()==2 && !k.fist());
    }
    public static boolean outline(Entity e) {
        return outlined==e && equipped() && MC.options.keyHotbarSlots[5].isDown();
    }
    public static void rotation(LivingEntity e,PoseStack pose,float yaw,float partial) {
        if(level==null) return;
        double now=level.getGameTime()+partial;
        var jump=state(e);
        if(jump!=null && jump.action()==4) {
            double age=now-jump.start();
            double flip=ease(age/15);
            pose.translate(0,.93,0);
            pose.mulPose(Axis.XP.rotationDegrees((float)(360*flip)));
            pose.translate(0,-.93,0);
        }
        for(var s:states.values()) {
            if(s.action()!=2 || s.fist() || s.contact()<0 || !(e.getUUID().equals(s.actor()) || e.getId()==s.target())) continue;
            var victim=level.getEntity(s.target());
            var actor=level.getPlayerByUUID(s.actor());
            if(victim==null || actor==null) continue;
            Vec3 offset=victim.getEyePosition(partial).subtract(e.getPosition(partial));
            if(offset.lengthSqr()>25) continue;
            // Undo the individual body yaw. Mesh interpolation can trail a server
            // teleport, so use the same interpolated pivot for both renderers.
            float heading=actor.getViewYRot(partial);
            pose.mulPose(Axis.YP.rotationDegrees(yaw-180));
            pose.translate(offset.x,offset.y,offset.z);
            pose.mulPose(Axis.YP.rotationDegrees(180-heading));
            pose.mulPose(Axis.XP.rotationDegrees((float)(360*ease((now-s.contact())/20))));
            if(e==actor) pose.translate(0,-GRIP_HEIGHT,GRIP_REACH);
            else {
                pose.mulPose(Axis.YP.rotationDegrees(heading-yaw));
                pose.translate(0,-victim.getEyeHeight(),0);
            }
            break;
        }
        for(var f:effects) if((f.kind()==Effect.PIN || f.kind()==Effect.SLAM) && f.target()==e.getId()) {
            double age=now-f.start(), flat=ease(age/3)*ease((f.duration()-age)/4);
            pose.translate(0,e.getBbWidth()*.55*flat,0);
            pose.mulPose(Axis.XP.rotationDegrees((float)(90*flat)));
        }
    }

    static double[] camera(float heading,Vec3 feet,StyleState s,double t) {
        boolean wake=s.phase().equals(StyleService.AWAKENING);
        double angle=heading, distance, focus, rise, shake=0;
        if(wake) {
            double fly=ease((t-.29)/.52), descend=ease((t-2.18)/.43), orbit=ease((t-2.8)/.99);
            angle+=38*fly-76*orbit+38*ease((t-3.48)/.31);
            distance=1.28+8.7*fly-6.65*descend+.67*Math.sin(orbit*Math.PI);
            focus=KungFuAnimation.headHeight(t)*(1-fly)+(3.64-height(t))*fly*(1-descend)+1.03*descend;
            rise=.08+.55*fly;
            if(t>=2.38) shake=1-ease((t-2.38)/.34);
        } else if(s.phase().equals("UPGRADING")) {
            double orbit=ease(t/1.25);
            angle+=40*(1-orbit);
            distance=3+.66*Math.sin(orbit*Math.PI);
            focus=1; rise=.58;
        } else {
            angle+=35-74*ease((t-.63)/1.75)+39*ease((t-2.38)/.37);
            distance=2.25-.35*ease(t/.17)+1.67*ease((t-.63)/.72)-.6*ease((t-2.38)/.37);
            for(double kick:new double[]{.17,.38,.58}) {
                double d=t-kick;
                distance+=.47*ease(d/(kick==.58?.05:.04))*(1-ease((d-.05)/.155));
                if(d>=0 && d<.14) shake=.57*(1-ease(d/.14));
            }
            focus=1.09; rise=.28+.42*ease((t-.63)/1.5);
        }
        double yaw=Math.toRadians(angle);
        rise+=Math.sin(t*128)*shake*.13;
        return new double[]{feet.x-Math.sin(yaw)*distance,feet.y+focus+rise,feet.z+Math.cos(yaw)*distance,
                angle+180+Math.sin(t*97)*shake*2.3,Math.toDegrees(Math.atan2(rise,distance))};
    }
    private static void logo(GuiGraphics g,boolean awake,int x,int y,int size) {
        g.blit(SEALS,x,y,size,size,99,awake?99:67,26,26,128,128);
    }
    static void title(GuiGraphics g,StyleState s,double t) {
        boolean wake=s.phase().equals(StyleService.AWAKENING);
        double age=t-(wake?1.63:seconds(s.phase(),s.mode()));
        if(age<0) return;
        double swap=wake?ease((age-.31)/.35):0;
        int mid=g.guiWidth()/2, size=Math.min(49,g.guiHeight()/7);
        // Keep the airborne silhouette clear. Recenter only as the actor lands.
        if(wake) mid-=(int)((mid-Math.max(77,mid*.48))*(1-ease((t-2.26)/.27)));
        for(int i=0;i<=1;i++) {
            float alpha=(float)((i==0?1-ease(swap*2):ease(swap*2-1))*ease(age/.14));
            if(alpha<.05) continue;
            boolean full=i==1;
            int y=(int)(g.guiHeight()*.1+4+(i==0?-swap:1-swap)*5);
            g.setColor(1,1,1,alpha);
            logo(g,full,mid-size/2,y,size);
            g.setColor(1,1,1,1);
            var name=Component.translatable(full?"fightingarts.kungfu.awake":"fightingarts.kungfu.name");
            int width=MC.font.width(name);
            g.fill(mid-width/2-6,y+size,mid+width/2+6,y+size+13,(int)(alpha*190)<<24|0x041332);
            g.drawCenteredString(MC.font,name,mid,y+size+3,(int)(alpha*255)<<24|(full?0x8dfaff:0xffdc88));
        }
    }
    // The Flow sheet has 32px cells with a four-pixel transparent margin.
    private static void icon(GuiGraphics g,int cell,int cx,int cy,int size,float light) {
        g.setColor(light,light,light,1);
        g.blit(SEALS,cx-size/2,cy-size/2,size,size,(cell%4)*32+3,(cell/4)*32+3,26,26,128,128);
        g.setColor(1,1,1,1);
    }
    static void hotbar(GuiGraphics g,StyleState style,int x,int y,double now) {
        int middle=x+9;
        RenderSystem.enableBlend();
        g.blit(BAR,middle-91,y-2,0,0,182,22,182,22);
        var k=state(MC.player);
        if(style.mode()==StyleMode.SIMPLE && SkillHud.local()!=null) {
            modes(g,middle-43,y+9,k!=null && k.fist(),14);
            for(int i=0;i<SantoryuSkills.SIMPLE_CHARGES;i++) {
                icon(g,14,middle+19+i*6,y+9,6,SkillHud.local().guardReady(i)>now?.36f:1);
            }
            long wait=k==null?0:k.ready()[4]-(long)now;
            icon(g,3,middle+54,y+9,14,wait>0?.45f:1);
            g.drawCenteredString(MC.font,wait>0?(wait+19)/20+"s":"4",middle+67,y+5,0xffedfafa);
        }
        RenderSystem.disableBlend();
    }
    private static void modes(GuiGraphics g,int center,int cy,boolean fist,int size) {
        icon(g,12,center-17,cy,size,fist?.42f:1);
        icon(g,13,center+17,cy,size,fist?1:.42f);
        g.drawCenteredString(MC.font,MatterClient.formKey(),center,cy-4,0xffffdf8c);
    }
    // Assemble the rails from whole texels. Each technique has its own inset
    // and separator. Only the number of repeats changes between modes.
    private static void slot(GuiGraphics g,int x,int y,int height) {
        g.blit(SCROLL,x+9,y,9,26,62,height,80,80);
        g.blit(SCROLL,x,y,0,28,9,height,80,80);
        g.blit(SCROLL,x+71,y,71,28,9,height,80,80);
        g.setColor(.31f,.45f,.68f,1);
        g.blit(SCROLL,x+9,y+height-2,9,0,62,2,80,80);
        g.setColor(1,1,1,1);
    }
    private static void gauge(GuiGraphics g,int x,int y,float progress,boolean energy) {
        g.setColor(.29f,.32f,.43f,1);
        g.blit(SCROLL,x,y,12,0,56,4,80,80);
        int w=Math.round(Math.clamp(progress,0,1)*56);
        g.setColor(energy?.42f:1,energy?1:.77f,energy?1:.4f,1);
        if(w>0) g.blit(SCROLL,x,y,12,0,w,4,80,80);
        g.setColor(1,1,1,1);
    }
    static void panel(GuiGraphics g,StyleState s,SantoryuSkills.Status shared,double now,double visibility,float energy,float meter) {
        var k=state(MC.player);
        if(k==null) return;
        boolean full=s.mode()==StyleMode.AWAKENED;
        int rows=full?6:3,step=Math.clamp((g.guiHeight()-96)/rows,16,28);
        int x=g.guiWidth()-81+(int)Math.round((1-visibility)*81);
        int y=g.guiHeight()-rows*step-74, center=x+40;
        RenderSystem.enableBlend();
        g.blit(SCROLL,x,y,0,0,80,12,80,80);
        slot(g,x,y+12,22);
        modes(g,center,y+22,k.fist(),18);
        for(int i=0;i<rows;i++) {
            int key=!full && i==2?4:i+1;
            int top=y+34+i*step,cy=top+step/2-1;
            slot(g,x,top,step);
            var move=move(k.fist(),key);
            double wait=Math.max(0,k.ready()[key]-now);
            int id=SEAL_INDEX[key-1+(k.fist()?6:0)];
            g.drawCenteredString(MC.font,""+key,x+14,cy-4,0xffffd78b);
            icon(g,id,x+31,cy,step-2,wait>0?.44f:1);
            String cost=wait>0?(int)Math.ceil(wait/20)+"s":""+move.energy()+(key==1?"/s":"");
            g.drawString(MC.font,cost,x+69-MC.font.width(cost),cy-4,wait>0?0xffa7b7c9:shared.energy()>=move.energy()?0xffadf1e2:0xffff9980);
        }
        int foot=y+34+rows*step;
        slot(g,x,foot,24);
        icon(g,14,center-16,foot+6,10,1);
        g.drawCenteredString(MC.font,""+shared.energy(),center+3,foot+2,0xffe2fff7);
        gauge(g,x+12,foot+12,energy,true);
        gauge(g,x+12,foot+17,meter,false);
        g.blit(SCROLL,x,foot+24,0,68,80,12,80,80);
        ConsumableClient.renderSlot(g,center-32,y,MC.getTimer().getGameTimeDeltaPartialTick(false));
        RenderSystem.disableBlend();
    }
}

