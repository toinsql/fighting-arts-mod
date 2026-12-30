package fightingarts.client;

import com.mojang.blaze3d.systems.RenderSystem;
import fightingarts.*;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;
import static fightingarts.Highwood.*;

public final class HighwoodClient {
    static final Minecraft MC=Minecraft.getInstance();
    static final KeyMapping guard=new KeyMapping("key.fightingarts.highwood_guard",GLFW.GLFW_KEY_G,"Fighting Arts");
    static final ResourceLocation ART=ResourceLocation.fromNamespaceAndPath("fightingarts","textures/gui/highwood.png");
    static final Map<UUID,Status> states=new HashMap<>();
    static final List<Fx> pulses=new ArrayList<>();
    static final Map<Integer,Fx> ropes=new HashMap<>(),riders=new HashMap<>();
    private static final Map<net.minecraft.core.BlockPos,Long> passableWebs=new HashMap<>();
    private record LineFrames(Line previous,Line current) {}
    private static final Map<Integer,LineFrames> cords=new HashMap<>();
    static List<Vec3> points(Fx rope,double now) {
        var frames=cords.get(rope.actor());
        if(frames==null) return List.of(rope.from(),rope.to());
        var a=frames.previous; var b=frames.current;
        if(a==null || a.points().size()!=b.points().size() || now<0) return b.points();
        double t=Math.clamp((now-b.tick())/Math.clamp(b.tick()-a.tick(),1,2),0,1);
        if(t>=1) return b.points();
        var out=new ArrayList<Vec3>();
        for(int i=0;i<b.points().size();i++) out.add(a.points().get(i).lerp(b.points().get(i),t));
        return out;
    }
    private static ClientLevel level;
    private static boolean draw,use,attached,grabbed;
    static boolean zoom;
    private static float zoomAmount, previousZoomAmount;
    private static float focus, previousFocus;
    private static int focusLimit;
    private static float cant, previousCant;
    static double bowCant(float partial) {
        return ease(net.minecraft.util.Mth.lerp(partial,previousCant,cant));
    }
    private static boolean drawing() {
        var s=state(MC.player);
        return equipped() && MC.player!=null && MC.player.isAlive() && MC.screen==null
                && StyleClient.local().phase().equals("ACTIVE") && s!=null && s.action()==DRAW;
    }
    private static boolean suspended() {
        return drawing() && airborne(MC.player) && !riders.containsKey(MC.player.getId())
                && state(MC.player).focusEnd()!=0 && MC.player.tickCount<focusLimit;
    }
    static float focus(float partial) {
        return net.minecraft.util.Mth.lerp(partial,previousFocus,focus);
    }
    private static int menu,hold,choice=-1;
    private static final ResourceLocation FLOW=ResourceLocation.fromNamespaceAndPath("fightingarts","textures/gui/highwood_flow.png");
    public static boolean shouldAim() {
        var s=state(MC.player);
        return equipped() && (zoom || s!=null && (s.action()==DRAW || s.action()==7 || s.action()==RELEASE && level.getGameTime()-s.start()<9));
    }
    private static final String[] elements={"fire","ice","wind","lightning","blast","web"};
    static void install(IEventBus bus) {
        bus.addListener((RegisterKeyMappingsEvent e)->e.register(guard));
        Highwood.clientWebPass=(e,b)->e==MC.player && level==e.level() && passableWebs.getOrDefault(b,0L)>level.getGameTime();
        Highwood.status=s->{
            world();
            var old=states.put(s.actor(),s);
            // Client world time can jump on clock sync. Bound each grant in local movement ticks.
            if(MC.player!=null && MC.player.getUUID().equals(s.actor()) && s.focusEnd()!=0
                    && (old==null || old.focusEnd()!=s.focusEnd()))
                focusLimit=MC.player.tickCount+FOCUS_TICKS;
        };
        Highwood.lines=line->{
            world();
            var previous=cords.get(line.id());
            cords.put(line.id(),new LineFrames(previous==null?null:previous.current,line));
        };
        Highwood.effects=f->{
            world();
            if(f.kind()==Effect.WEB_PASS) {
                var pos=net.minecraft.core.BlockPos.containing(f.from());
                if(f.duration()==0) passableWebs.remove(pos);
                else passableWebs.put(pos,f.start()+f.duration());
            } else if(f.kind()==Effect.ROPE || f.kind()==Effect.RIDER) {
                var map=f.kind()==Effect.ROPE?ropes:riders;
                if(f.duration()==0 || f.kind()==Effect.RIDER && f.target()==0) map.remove(f.actor());
                else map.put(f.actor(),f);
            } else {
                pulses.add(f);
                HighwoodVfx.start(f);
            }
        };
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFov e)->{
            if(e.usedConfiguredFov()) {
                float progress=net.minecraft.util.Mth.lerp((float)e.getPartialTick(),previousZoomAmount,zoomAmount);
                e.setFOV(e.getFOV()*(1-Math.max(.42*progress,.19*focus((float)e.getPartialTick()))));
            }
        });
        NeoForge.EVENT_BUS.addListener((RenderGuiEvent.Post e)->{
            if(menu!=0 && MC.player!=null && equipped()) selector(e.getGuiGraphics());
        });
        var pine=new AwakeningAtmosphere.Profile(new Vec3(.05,.19,.145),38,9);
        AwakeningAtmosphere.register((viewer,partial)->{
            double amount=0;
            if(MC.level!=null) for(var p:MC.level.players()) {
                var s=AnimationRenderer.STATES.get(p.getUUID());
                if(s==null || s.style()!=StyleId.HIGHWOOD || !s.phase().equals(StyleService.AWAKENING)) continue;
                double t=(MC.level.getGameTime()+partial-s.phaseStart())/20;
                amount=Math.max(amount,pine.influence(p.position().distanceTo(viewer))*ease(t/1.1)*ease((9.75-t)/1.7));
            }
            return pine.sample(amount*.63,.45);
        });
    }
    static void world() {
        if(level==MC.level) return;
        level=MC.level; cords.clear(); passableWebs.clear(); states.clear(); ropes.clear(); riders.clear(); pulses.clear();
        close(); focusLimit=0; cant=previousCant=0; focus=previousFocus=0; zoomAmount=previousZoomAmount=0; use=draw=zoom=attached=false; hold=0;
    }
    static Status state(Entity p) { return p==null?null:states.get(p.getUUID()); }
    public static boolean equipped() {
        return StyleClient.attackMode() && StyleClient.local().style()==StyleId.HIGHWOOD;
    }
    public static boolean usingRope() { return attached; }
    public static boolean preparing() {
        var s=state(MC.player);
        return equipped() && s!=null && s.action()==7;
    }
    static void movement(MovementInputUpdateEvent event) {
        var i=event.getInput();
        if(suspended()) {
            slowDescent(MC.player);
            i.forwardImpulse*=.25f;
            i.leftImpulse*=.25f;
        }
        if(preparing()) { i.forwardImpulse*=.42f; i.leftImpulse*=.42f; }
        if(MC.player!=null && riders.containsKey(MC.player.getId())) {
            i.jumping=false;
            var seat=riders.get(MC.player.getId());
            var line=ropes.get(seat.target());
            if(seat.to().x>0 && line!=null) {
                var v=MC.player.getDeltaMovement();
                MC.player.setDeltaMovement(v.add(MatterGrapple.swingInput(MC.player,line.from(),v,i.forwardImpulse,i.leftImpulse).scale(.72)));
            } else { i.forwardImpulse=0; i.leftImpulse=0; MC.player.setDeltaMovement(Vec3.ZERO); }
        }
    }
    static void tick() {
        world();
        previousFocus=focus;
        boolean pulling=level!=null && drawing();
        previousCant=cant;
        cant=Math.clamp(cant+(pulling?.125f:-.16f),0f,1f);
        float goal=pulling ? (suspended()?1f:.52f) : 0;
        focus+=Math.clamp(goal-focus,-.25f,.20f);
        previousZoomAmount=zoomAmount;
        float target=zoom && equipped() && !StyleClient.isCinematic()?1:0;
        zoomAmount=net.minecraft.util.Mth.clamp(zoomAmount+Math.signum(target-zoomAmount)*.16f,0,1);
        if(level==null) return;
        long t=level.getGameTime();
        for(var map:List.of(ropes,riders)) map.values().removeIf(f->t>f.start()+f.duration());
        cords.keySet().retainAll(ropes.keySet());
        pulses.removeIf(f->t>f.start()+f.duration());
        passableWebs.values().removeIf(end->t>=end);
        if(!equipped() || MC.screen!=null || !StyleClient.local().phase().equals("ACTIVE")) {
            if(draw && equipped()) input(CANCEL);
            draw=zoom=false; hold=0; close();
        }
    }
    static void globalKeys() {
        world();
        if(MC.player==null || MC.screen!=null || level==null) return;
        boolean right=MC.options.keyUse.isDown();
        if(right && !use) {
            attached=false;
            if(!riders.containsKey(MC.player.getId())) for(var line:ropes.values()) if(HighwoodRopes.grab(MC.player,points(line,-1))>=0) {
                input(ATTACH);
                attached=true;
                break;
            }
            if(!attached && equipped()) input(AIM);
        }
        if(!right) attached=false;
        use=right;
        if(attached || equipped()) while(MC.options.keyUse.consumeClick()) {}
        zoom=right && !attached && equipped() && menu==0;
        if(riders.containsKey(MC.player.getId())) {
            if(MC.options.keyJump.isDown()) input(JUMP_OFF);
            else if(MC.options.keyShift.isDown()) input(DETACH);
            else input(MC.options.keyUp.isDown()?UP:MC.options.keyDown.isDown()?DOWN:STILL);
        }
    }
    static void keys() {
        var slots=MC.options.keyHotbarSlots;
        for(int i=0;i<9;i++) while(slots[i].consumeClick()) {
            int key=i+1;
            if(!StyleClient.local().mode().allowsSkill(key) || menu!=0) continue;
            if(key==2) open(2);
            else if(key==4) hold=1;
            else input(key);
        }
        if(hold>0) {
            if(!slots[3].isDown()) { hold=0; input(4); }
            else if(++hold>=8) { hold=0; open(4); }
        }
        if(menu!=0 && !slots[menu-1].isDown()) {
            if(choice>=0) input(menu==2?ELEMENT+choice:LENGTH+choice);
            close();
        }
        boolean left=MC.options.keyAttack.isDown() && !DefenseClient.localGuarding();
        while(MC.options.keyAttack.consumeClick()) {}
        if(left!=draw) { input(left?DRAW:DefenseClient.localGuarding()?CANCEL:RELEASE); draw=left; }
    }
    private static void open(int id) {
        menu=id; choice=-1;
        grabbed=MC.mouseHandler.isMouseGrabbed();
        if(grabbed) MC.mouseHandler.releaseMouse();
    }
    private static void close() {
        if(menu!=0 && grabbed && MC.screen==null && MC.isWindowActive()) MC.mouseHandler.grabMouse();
        menu=0; grabbed=false; choice=-1;
    }
    static void icon(GuiGraphics g,int i,int x,int y,int size) {
        RenderSystem.enableBlend();
        g.blit(FLOW,x,y,size,size,(i%4)*512f+32,(i/4)*512f+28,448,448,2048,2048);
    }
    // GLFW and GUI both count down from the top. Test the exact centers
    // used by the renderer, including the elliptical spacing and center.
    static int wheelChoice(double x,double y) {
        double best=Double.POSITIVE_INFINITY;
        int picked=6;
        for(int i=0;i<=6;i++) {
            double d=Math.hypot(x-wheelX(i),y-wheelY(i));
            if(d<best) { picked=i; best=d; }
        }
        return picked;
    }
    private static int wheelX(int i) { return i==6?0:(int)Math.round(73*Math.sin(i*Math.PI/3)); }
    private static int wheelY(int i) { return i==6?0:-(int)Math.round(66*Math.cos(i*Math.PI/3)); }
    private static void selector(GuiGraphics g) {
        var k=state(MC.player);
        if(k==null) return;
        int cx=g.guiWidth()/2,cy=g.guiHeight()/2;
        double x=MC.mouseHandler.xpos()*g.guiWidth()/MC.getWindow().getScreenWidth()-cx;
        double y=MC.mouseHandler.ypos()*g.guiHeight()/MC.getWindow().getScreenHeight()-cy;
        if(menu==4) {
            choice=Math.clamp((int)Math.round((x+75)/3),0,50);
            g.fill(cx-88,cy-25,cx+89,cy+19,0xe710271e);
            g.fill(cx-75,cy+4,cx+76,cy+6,0xffaf8954);
            g.fill(cx-77+3*choice,cy,cx-73+3*choice,cy+10,0xffffdc86);
            g.drawCenteredString(MC.font,Component.translatable(choice==0?"highwood.adaptive":"highwood.length",choice),cx,cy-16,0xffffe6a2);
            return;
        }
        choice=wheelChoice(x,y);
        for(int i=0;i<7;i++) {
            int a=cx+wheelX(i),b=cy+wheelY(i);
            long wait=i==6?0:k.ready()[8+i]-level.getGameTime();
            int order=0;
            for(int n=k.order(),j=1;n>0;n>>=3,j++) if((n&7)==i+1) order=j;
            var label=Component.translatable("highwood."+(i==6?"clear":elements[i]));
            int w=30;
            RenderSystem.enableBlend();
            var art=ResourceLocation.fromNamespaceAndPath("fightingarts","textures/gui/highwood_materials.png");
            for(int part=0;part<3;part++) {
                int left=part==0?-30:part==1?-18:18, width=part==1?36:12;
                g.blit(art,a+left,b-16,width,32,32+(part==0?0:part==1?12:20),0,part==1?8:12,32,64,64);
            }
            g.fill(a-w+4,b-12,a+w-4,b+12,i==choice?0xe0945c1a:order>0?0xe0246440:0xee102221);
            if(i==choice) g.renderOutline(a-w,b-16,w*2,32,0xffffdf86);
            if(i<6) icon(g,8+i,a-7,b-12,14);
            g.drawCenteredString(MC.font,label,a,b+(i==6?-4:4),wait>0?0xff999999:0xffffedc2);
            if(order>0 || wait>0) g.drawString(MC.font,wait>0?(wait+19)/20+"s":""+order,a+8,b-11,0xffffffff);
        }
    }
    static List<CombatHud.Skill> row(StyleState style,SantoryuSkills.Status shared,double now) {
        var row=new ArrayList<CombatHud.Skill>();
        var k=state(MC.player);
        if(k==null) return row;
        boolean simple=style.mode()==StyleMode.SIMPLE;
        for(int i=1;i<COST.length;i++) {
            if(!style.mode().allowsSkill(i)) continue;
            int cell=i<=5?i+2:i+8;
            double wait=k.ready()[i]-now;
            // The third jump of the fifth skill and the mark of the sixth stay open for a while.
            if(i==6 && k.mark()>now) wait=k.mark()-now;
            if(i==5 && wait>600) wait-=600;
            if(i==7 && k.action()==7) wait=60+k.start()-now;
            boolean active=i==1 && k.fan() || i==3 && k.bounce() || i==2 && k.order()!=0 || i==6 && now<k.mark() || i==k.action();
            row.add(new CombatHud.Skill(i,(g,x,y,size)->icon(g,cell,x,y,size),Math.max(0,wait),Math.max(1,total[i]=wait<=0?0:Math.max(total[i],wait)),
                    simple?"":Integer.toString(COST[i]),simple?shared.hasSimpleCharge(now):shared.energy()>=COST[i],active));
        }
        return row;
    }
    /** The longest wait seen since each skill was last ready. */
    private static final double[] total=new double[COST.length];
    static void tools(List<CombatHud.Tool> tools) {
        var k=state(MC.player);
        if(k==null) return;
        tools.add(new CombatHud.Tool((g,x,y,size)->icon(g,0,x-1,y-1,size+2),"",1,k.ammo()>0,k.ammo()));
        for(int order=k.order();order>0;order>>=3) {
            int element=(order&7)-1;
            if(element>=0 && element<6) tools.add(new CombatHud.Tool((g,x,y,size)->icon(g,8+element,x,y,size),"",1,true,-1));
        }
    }
    static double[] camera(float heading,Vec3 feet,StyleState s,double t) {
        boolean full=s.phase().equals(StyleService.AWAKENING);
        double shake=full && t>=5.46?1-ease((t-5.46)/.45):0;
        double angle=heading+(full?1.4*Math.sin(t*.83):24*(1-ease(t/1.65)));
        double d=full?10.5-1.75*ease((t-.5)/.29)*(1-ease((t-.79)/.04)):3.7;
        double rise=(full?1.8:.65)+.085*Math.sin(t*2)+shake*.23*Math.sin(t*109);
        return new double[]{feet.x-Math.sin(Math.toRadians(angle))*d,feet.y+1.1+rise,feet.z+Math.cos(Math.toRadians(angle))*d,
                angle+180+shake*2.4*Math.sin(t*92),Math.toDegrees(Math.atan2(rise,d))};
    }
    static void title(GuiGraphics g,StyleState s,double t) {
        boolean full=s.phase().equals(StyleService.AWAKENING);
        double end=seconds(s.phase(),s.mode());
        float a=(float)(ease(full?(t-5.46)/2.54:(t-end)/.33)*ease((end+1.75-t)/.45));
        if(a<.03) return;
        int x=g.guiWidth()/2,y=g.guiHeight()/10+5;
        g.setColor(1,1,1,a); icon(g,full?2:1,x-16,y,32); g.setColor(1,1,1,1);
        g.drawCenteredString(MC.font,Component.translatable(full?"highwood.awake":"highwood.name"),x,y+34,((int)(255*a)<<24)|0xffe19d);
    }
}
