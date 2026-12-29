package fightingarts.client;

import fightingarts.Mastery;
import fightingarts.StyleId;
import fightingarts.StyleMode;
import net.minecraft.resources.ResourceLocation;
import fightingarts.StyleAccess;
import fightingarts.MatterSkillSpec;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

public final class MasteryScreen extends Screen {
    private static final KeyMapping OPEN = new KeyMapping("key.fightingarts.mastery", GLFW.GLFW_KEY_M, "Fighting Arts");
    private static final StyleId[] STYLES = StyleId.values();
    private static final int GOLD=0xffffd58e, MUTED=0xffc1c9e4, PALE=0xfff2e8d5;
    private static CompoundTag view = new CompoundTag();

    static void install(IEventBus bus) {
        bus.addListener((RegisterKeyMappingsEvent e) -> e.register(OPEN));
        bus.addListener((RegisterColorHandlersEvent.Item e) -> {
            for (StyleId style : STYLES) {
                int tint = switch (style) {
                    case SANTORYU -> 0xffb6d9ff;
                    case ENXADA -> 0xffff9681;
                    case MATERIA -> 0xffc29bff;
                    case KUNGFU -> 0xffffffff;
                    case HIGHWOOD -> 0xff82edaa;
                    case ESGRIMA -> 0xffffd360;
                };
                e.register((stack,layer) -> tint, Mastery.scroll(style).getItem());
            }
        });
        Mastery.receive = MasteryScreen::receive;
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> receive(new CompoundTag()));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            var mc=Minecraft.getInstance();
            while (OPEN.consumeClick()) {
                if (mc.player!=null && mc.screen==null) mc.setScreen(new MasteryScreen());
            }
        });
    }

    static boolean locked(int slot) {
        var state=StyleClient.local();
        var player=Minecraft.getInstance().player;
        if (player==null || player.isCreative() || state==null) return false;
        String key=state.style().id()+(state.mode()==StyleMode.AWAKENED ? "_awake" : "");
        return slot>view.getInt(key);
    }

    static boolean canAwaken(StyleId style) {
        var player=Minecraft.getInstance().player;
        return player!=null && (player.isCreative() || view.getInt(style.id())>4 ||
                view.getInt(style.id())==4 && view.getInt(style.id()+"_awake")>=0);
    }

    private static void receive(CompoundTag data) {
        view = data;
        StyleAccess.clientAdmin(data.getBoolean("admin"));
    }

    public MasteryScreen() {
        super(Component.translatable("key.fightingarts.mastery"));
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override public boolean keyPressed(int key,int scan,int modifiers) {
        if (OPEN.matches(key,scan)) { onClose(); return true; }
        return super.keyPressed(key,scan,modifiers);
    }

    private static final ResourceLocation SKY = ResourceLocation.fromNamespaceAndPath("fightingarts","textures/gui/mastery_sky.png");
    private static final ResourceLocation SPIRAL = ResourceLocation.fromNamespaceAndPath("fightingarts","textures/gui/mastery_spiral.png");

    @Override public void render(GuiGraphics g, int mx, int my, float delta) {
        g.blit(SKY,0,0,width,height,0,0,640,360,640,360);
        var style=StyleAccess.equipped(minecraft.player);
        float scale=Math.min(width/350f,height/288f);
        int w=Math.round(width/scale), h=Math.round(height/scale);
        int left=Math.max(16,(w-600)/2), right=w-left;
        g.pose().pushPose();
        g.pose().scale(scale,scale,1);
        var skin=CombatHud.Skin.of(style==null ? StyleId.SANTORYU : style);
        int accent=style==null ? GOLD : skin.light;
        g.fill(left,43,right,44,0x40e9c997);
        g.fill(left,43,left+38,44,accent);
        g.drawString(font,title,left+2,21,GOLD);
        var close=Component.translatable("mastery.close");
        g.drawString(font,close,right-font.width(close),21,MUTED);
        if (style==null) {
            g.renderItem(net.minecraft.world.item.Items.BOOK.getDefaultInstance(),w/2-8,h/2-37);
            int messageY=h/2-5;
            for(var line:font.split(Component.translatable("mastery.empty"),236)) {
                g.drawCenteredString(font,line,w/2,messageY,PALE);
                messageY+=12;
            }
        } else {
            drawStyle(g,style,skin,left,right,h/2+4,minecraft.player.tickCount+delta);
        }
        g.pose().popPose();
        RenderSystem.disableBlend();
    }

    private void drawStyle(GuiGraphics g, StyleId style, CombatHud.Skin skin, int left,int right,int cy,double time) {
        String id=style.id();
        int level=view.getInt(id), awake=view.getInt(id+"_awake");
        boolean complete=level>=Mastery.max(style);
        boolean trial=level==4 && awake<4;
        boolean initiation=trial && awake<0;
        int next=trial ? awake+1 : level+1;
        int span=right-left, cx=left+span/4;
        int size=Math.min(224,span/2+12);
        cy+=7;
        RenderSystem.enableBlend();
        g.blit(SPIRAL,cx-size/2,cy-size/2,size,size,0,0,384,384,384,384);
        for (int i=0;i<3;i++) {
            double t=1-((time/165+i/3.0)%1);
            double r=(46+128*t)*size/384, a=t*12.8-.9;
            int x=cx+(int)Math.round(r*Math.cos(a)), y=cy+(int)Math.round(r*Math.sin(a));
            g.fill(x-3,y-1,x+4,y+2,0x447fffff);
            g.fill(x-1,y-3,x+2,y+4,0x447fffff);
            g.fill(x-1,y-1,x+2,y+2,skin.glare);
        }
        float zoom=size/105f;
        g.pose().pushPose();
        g.pose().translate(cx,cy,0);
        g.pose().scale(zoom,zoom,1);
        if (initiation || complete || level==0)
            g.blit(skin.sheet,-10,-10,50,44,20,20,128,160);
        else technique(g,style,next,0,0);
        g.pose().popPose();

        int x=left+span/2+9, wide=right-x-8;
        int y=cy-85;
        var label=Component.translatable("mastery.style."+id);
        g.drawString(font,label,x,y,skin.light);
        String rank=trial && awake>=0 ? awake+" / 4" : level+" / "+Mastery.max(style);
        g.drawString(font,rank,x+wide-font.width(rank),y,MUTED);
        g.fill(x,y+16,x+wide,y+17,0x45efe6d2);
        int count=view.getInt(id+"_count"), goal=view.getInt(id+"_goal");
        var category=Component.translatable(complete ? "mastery.master" : level==0 ? "mastery.first" :
                initiation ? "mastery.trial" : trial ? "mastery.evolve" : level>=4 ? "mastery.advanced" : "mastery.next",next);
        g.drawString(font,category,x,y+28,GOLD);
        Component heading=complete ? Component.translatable("mastery.all") :
                initiation ? Component.translatable("mastery.awakening") :
                level==0 ? Mastery.scroll(style).getHoverName() :
                Component.translatable(style==StyleId.HIGHWOOD ? "highwood.skill."+next : "mastery."+id+"."+next);
        float titleScale=Math.clamp((float)wide/Math.max(1,font.width(heading)),1f,1.6f);
        g.pose().pushPose();
        g.pose().translate(x,y+45,0);
        g.pose().scale(titleScale,titleScale,1);
        var titleLines=font.split(heading,(int)(wide/titleScale));
        int offset=0;
        for (var line:titleLines) {
            g.drawString(font,line,0,offset,PALE);
            offset+=11;
        }
        g.pose().popPose();
        Component task=complete ? Component.translatable("mastery.complete") : level==0 ?
                Component.translatable(view.getString(id+"_hint"),Mastery.ingredient(style).getDescription()) :
                Component.translatable(view.getString(id+"_task"));
        var lines=font.split(task,wide);
        int textY=y+Math.max(73,56+Math.round(offset*titleScale));
        for (var line:lines) {
            g.drawString(font,line,x,textY,PALE);
            textY+=12;
        }
        if (!complete && level>0 && goal>0) {
            int track=Math.max(y+125,textY+10);
            g.drawString(font,Component.translatable("mastery.progress"),x,track,MUTED);
            String value=count+" / "+goal;
            g.drawString(font,value,x+wide-font.width(value),track,GOLD);
            int fill=Math.clamp((long)wide*count/goal,0,wide);
            g.fill(x-1,track+14,x+wide+1,track+22,0xff111326);
            g.fill(x,track+15,x+wide,track+21,0xff43445d);
            g.fill(x,track+15,x+fill,track+21,skin.light);
            g.fill(x,track+15,x+fill,track+16,skin.glare);
            if (goal<=12) for (int n=1;n<goal;n++) {
                int cut=x+wide*n/goal;
                g.fill(cut,track+15,cut+1,track+21,0xff111326);
            }
        }
    }

    private static void technique(GuiGraphics g,StyleId style,int n,int x,int y) {
        switch (style) {
            case SANTORYU -> SkillHud.skillIcon(g,n-1,x-9,y-9,18,18);
            case ENXADA -> g.blit(EnxadaClient.ICONS[n-1],x-9,y-9,18,18,0,0,64,64,64,64);
            case MATERIA -> MatterClient.sprite(g,MatterSkillSpec.get(n,false).icon(),x-9,y-9,18,18,false);
            case KUNGFU -> KungFuClient.icon(g,n-1,x,y,20);
            case ESGRIMA -> EsgrimaClient.icon(g,n-1,x-10,y-10,20);
            case HIGHWOOD -> HighwoodClient.icon(g,n<=5?n+2:n+8,x-9,y-9,18);
        }
    }
}
