package fightingarts.client;

import fightingarts.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.*;

public final class SkillHud {
    public static final Map<UUID,SantoryuSkills.Status> STATUS=new HashMap<>();
    private static final ResourceLocation ICONS = guiTexture("santoryu_skill_icons");
    private static final ResourceLocation[] AWAKENED_ICONS = {
            guiTexture("rush"), guiTexture("sight"), guiTexture("rift_dragon"), guiTexture("sight_closed")
    };
    private static ClientLevel world;
    private static boolean aiming, rushHeld, rushReleasePending;
    public static boolean sightActive(){return BlindSight.active();}
    static boolean autoRunning(){var s=local();return !rushReleasePending && s!=null && s.skill()==5;}
    private static final Map<UUID,Long> pendingLandings=new HashMap<>();
    static void queueLanding(UUID id) {
        updateWorld();
        pendingLandings.put(id, world.getGameTime());
    }
    private static final int SLIDE_TICKS = 8;
    private static boolean panelVisible;
    private static double slideStart;
    private static double slideFrom;
    private static double meterTick;
    private static float energyFill, awakeningFill;
    private static final Minecraft MC=Minecraft.getInstance();
    private SkillHud(){}

    private static ResourceLocation guiTexture(String name) {
        return ResourceLocation.fromNamespaceAndPath("fightingarts", "textures/gui/" + name + ".png");
    }

    public static void install() {
        SantoryuSkills.clientStatus=s->{
            updateWorld();
            if (world == null) return;
            var before=STATUS.put(s.player(),s);
            if(MC.player!=null && s.player().equals(MC.player.getUUID()))BlindSight.statusChanged(before,s);
            if(MC.player!=null && s.player().equals(MC.player.getUUID()) && s.skill()!=5)rushReleasePending=false;
        };
        SantoryuSkills.clientLeapFlight=p->{var status=STATUS.get(p.getUUID());return status!=null && status.leapFlight();};
        SantoryuSkills.clientRushing=p->p==MC.player && local()!=null && local().skill()==5;
        SantoryuSkills.clientSight=s->{
            updateWorld();
            if (world == null) return;
            if(s.tint()==0)BlindSight.targets.remove(s.entity());
            else BlindSight.targets.put(s.entity(),s);
        };
        SantoryuSkills.clientEffect=SkillEffects::add;
        var bus=net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
        bus.addListener(SkillHud::render);
        bus.addListener(BlindSight::world);
        bus.addListener(BlindSight::hideLayer);
        bus.addListener(BlindSight::hideVanillaOutline);
        bus.addListener(BlindSight::captureBackdrop);
        bus.addListener(SkillHud::tick);
        bus.addListener(SkillEffects::render);
        bus.addListener(SkillImpact::camera);
        bus.addListener(SkillImpact::fov);
    }
    public static SantoryuSkills.Status local(){return MC.player==null?null:STATUS.get(MC.player.getUUID());}
    public static boolean movementLocked() {
        var status=local();
        return MC.player!=null && SantoryuSkills.stunned(MC.player) || status!=null&&(status.skill()==3||status.skill()==4||status.skill()==6);
    }
    public static boolean aimLocked() {
        var status=local();
        return status!=null && MC.level!=null && status.skill()==3 && MC.level.getGameTime()-status.start()>=43;
    }
    public static void keys() {
        if(BlindSight.active()){
            while(MC.options.keyUse.consumeClick())BlindSight.toggleDamageReadout();
        }
        var style=StyleClient.local();
        for(int i=0;i<MC.options.keyHotbarSlots.length;i++){
            while(MC.options.keyHotbarSlots[i].consumeClick()){
                if(i==5 && local()!=null && local().visionStart()>=0){SantoryuSkills.request(6,0);continue;}
                if(style==null || !style.mode().allowsSkill(i+1) || !style.phase().equals("ACTIVE") || DefenseClient.localGuarding())continue;
                if(MasteryScreen.locked(i+1) || sightActive() && i!=3)continue;
                if(i==3){
                    if (style.mode() != StyleMode.SIMPLE || simpleLeapReady(local(), MC.level.getGameTime())) aiming=true;
                }
                else if(i==4){if(!rushHeld){rushReleasePending=false;SantoryuSkills.request(5,0);}rushHeld=true;}
                else SantoryuSkills.request(i+1,0);
            }
        }
    }
    private static void updateWorld() {
        if (world == MC.level) return;
        world = MC.level;
        STATUS.clear();
        BlindSight.clear();
        pendingLandings.clear();
        aiming = rushHeld = rushReleasePending = false;
        clearPanel();
    }
    static void clearPanel() {
        panelVisible = false;
        slideFrom = 0;
    }
    private static void tick(ClientTickEvent.Post event) {
        updateWorld();
        if(MC.level==null){
            SkillEffects.clear();
            return;
        }
        pendingLandings.entrySet().removeIf(entry->{
            var player=MC.level.getPlayerByUUID(entry.getKey());
            if(player instanceof net.minecraft.client.player.AbstractClientPlayer client && client.onGround()) {
                AnimationRenderer.skillLanded(client);return true;
            }
            return MC.level.getGameTime()-entry.getValue()>10;
        });
        var style=StyleClient.local();
        if(rushHeld && (!MC.options.keyHotbarSlots[4].isDown() || MC.screen!=null || style==null || style.mode()!=StyleMode.AWAKENED)){
            rushHeld=false;rushReleasePending=true;SantoryuSkills.request(-5,0);
            if(local()!=null && local().skill()==5)MC.player.setDeltaMovement(0,MC.player.getDeltaMovement().y,0);
        }
        if(MC.screen!=null || style==null || !style.mode().allowsSkill(4) || !style.phase().equals("ACTIVE") || DefenseClient.localGuarding()){aiming=false;return;}
        if (aiming && !MC.options.keyHotbarSlots[3].isDown()) {
            SantoryuSkills.request(4,0);
            aiming = false;
        }
    }
    static boolean simpleLeapReady(SantoryuSkills.Status status, double now) {
        return status != null && status.ready(3) <= now && status.hasSimpleCharge(now);
    }
    static boolean aiming(){return aiming;}
    static void skillIcon(GuiGraphics graphics,int index,int x,int y,int w,int h){
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        if (index < 4) {
            graphics.blit(ICONS, x, y, w, h, index * 16, 0, 16, 16, 64, 16);
        } else {
            graphics.blit(AWAKENED_ICONS[index - 4], x, y, w, h, 0, 0, 16, 16, 16, 16);
        }
    }
    /** The sixth skill never leaves the row, because it also closes the sight. */
    static List<CombatHud.Skill> row(StyleState style, SantoryuSkills.Status status, double now) {
        var row = new ArrayList<CombatHud.Skill>();
        boolean simple = style.mode() == StyleMode.SIMPLE;
        for (int i = 0; i < SantoryuSkills.COST.length; i++) {
            if (!style.mode().allowsSkill(i + 1)) continue;
            int skill = i;
            boolean lasting = i == 4 || i == 5;
            boolean active = i == 5 ? status.visionStart() >= 0 : status.skill() == i + 1 || i == 3 && aiming;
            row.add(new CombatHud.Skill(i + 1, (g, x, y, size) -> skillIcon(g, skill, x, y, size, size),
                    Math.max(0, status.ready(i) - now), SantoryuSkills.COOLDOWN[i],
                    simple ? "" : lasting ? "10/s" : Integer.toString(SantoryuSkills.COST[i]),
                    simple ? status.hasSimpleCharge(now) : status.energy() >= SantoryuSkills.COST[i], active));
        }
        return row;
    }

    private static void render(RenderGuiEvent.Post event) {
        if(MC.level==null || MatterClient.domainTargetView())return;
        var style = StyleClient.local();
        var status = local();
        boolean show = style != null && style.mode() != StyleMode.NONE && style.phase().equals("ACTIVE")
                && status != null && !MC.player.isSpectator();
        double now = MC.level.getGameTime() + (double) event.getPartialTick().getGameTimeDeltaPartialTick(false);
        if (show != panelVisible) {
            double transitionTick = style == null ? now : Math.min(now, style.phaseStart());
            slideFrom = panelVisibility(transitionTick);
            slideStart = transitionTick;
            panelVisible = show;
            if (show && slideFrom == 0) {
                meterTick = now;
                energyFill = status.energy() / (float) SantoryuSkills.MAX_ENERGY;
                awakeningFill = awakeningFill(style, status, now);
            }
        }
        if (MC.options.hideGui || MatterClient.domainBlack(now) >= 1 || status == null || style == null) return;
        GuiGraphics g = event.getGuiGraphics();
        boolean blind = style.style() == StyleId.SANTORYU && BlindSight.normalHudCover(now) > 0;
        if (blind && BlindSight.normalHudCover(now) >= 1) {
            BlindSight.hud(g, status, now);
            return;
        }
        double visibility = panelVisibility(now);
        if (visibility > 0 && style.mode() != StyleMode.NONE) {
            updateMeters(style, status, now);
            CombatHud.corner(g, style, status, now, visibility, energyFill, awakeningFill);
        }
        if (status.skill() == 7 && status.preparationTicks() > 0) dragonReticle(g, now - status.start());
        if (blind) BlindSight.fadeHud(g, BlindSight.normalHudCover(now));
        if (BlindSight.symbolOpacity(now) > 0) BlindSight.hud(g, status, now);
    }

    private static float awakeningFill(StyleState style, SantoryuSkills.Status status, double now) {
        if (style == null || style.mode() != StyleMode.AWAKENED) return status.awakening() / 100f;
        if (MatterClient.hotbarEye(style)) {
            return (float)Math.clamp((style.awakeningEndsAt() - now) / fightingarts.MatterNetwork.MATTER_AWAKENED_TICKS, 0, 1);
        }
        return style.awakeningRemaining(now);
    }

    private static void updateMeters(StyleState style, SantoryuSkills.Status status, double now) {
        if (StyleAccess.admin(MC.player)) {
            energyFill = awakeningFill = 1;
            meterTick = now;
            return;
        }
        float energy = status.energy() / (float)SantoryuSkills.MAX_ENERGY;
        float awakening = awakeningFill(style, status, now);
        float easing = (float)-Math.expm1(-Math.max(0, now - meterTick) / 2.5);
        energyFill += (energy - energyFill) * easing;
        awakeningFill += (awakening - awakeningFill) * easing;
        meterTick = now;
    }

    private static void dragonReticle(GuiGraphics graphics,double age) {
        if(age<0 || age>=40)return;
        int x=graphics.guiWidth()/2,y=graphics.guiHeight()/2;
        boolean locked=age>=SantoryuSkills.DRAGON_AIM_TICKS;
        int gap=locked?8:8+(int)Math.round(5*(1-age/SantoryuSkills.DRAGON_AIM_TICKS));
        int color=locked?0xffd7b4ff:0xff97ffbb;
        for(int side:new int[]{-1,1}){
            int a=x+side*gap;
            graphics.fill(a-2,y,a+3,y+1,color);
            graphics.fill(a,y-2,a+1,y+3,color);
        }
    }

    private static double panelVisibility(double now) {
        double destination = panelVisible ? 1 : 0;
        return slideFrom + (destination - slideFrom) * AttackHotbar.ease((now - slideStart) / SLIDE_TICKS);
    }
}
