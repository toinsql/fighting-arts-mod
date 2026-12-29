package fightingarts;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

final class MasteryCheck {
    private static volatile int stage;
    private static int ticks;

    static void install() {
        NeoForge.EVENT_BUS.addListener((Mastery.SelectMission event) -> {
            if (event.style == StyleId.KUNGFU && event.stage==Mastery.Stage.BASIC && event.next == 2)
                event.mission = new Mastery.Mission("qa.training", 2);
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (stage != 0 || !(e.getEntity() instanceof ServerPlayer p) || p.tickCount < 30) return;
            stage = 1;
            var teacher = EntityType.VILLAGER.create(p.level());
            teacher.setVillagerData(teacher.getVillagerData().setProfession(VillagerProfession.LIBRARIAN));
            for (var style : StyleId.values()) {
                require(Mastery.rank(p,style)==0 && !Mastery.check(p,style,1));
                p.getInventory().clearContent();
                p.setItemInHand(InteractionHand.MAIN_HAND, Items.BOOK.getDefaultInstance());
                p.setItemInHand(InteractionHand.OFF_HAND, Mastery.ingredient(style).getDefaultInstance());
                var offer = new PlayerInteractEvent.EntityInteract(p,InteractionHand.MAIN_HAND,teacher);
                NeoForge.EVENT_BUS.post(offer);
                require(offer.isCanceled() && p.getOffhandItem().isEmpty() && p.getMainHandItem().is(Mastery.scroll(style).getItem()));
                NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(p,InteractionHand.MAIN_HAND));
                require(p.getMainHandItem().isEmpty() == (style!=StyleId.KUNGFU));
                require(!Mastery.learn(p,style) && Mastery.check(p,style,1) && !Mastery.check(p,style,2));
                require(!Mastery.advance(p,style,"wrong",100));
                if (style==StyleId.KUNGFU) require(!Mastery.advance(p,style,"mastery.hunt",1));
                var task=Mastery.mission(p,style);
                require(Mastery.advance(p,style,task.key(),task.goal()-1) && Mastery.rank(p,style)==1);
                if (style==StyleId.SANTORYU) continue;
                while ((task=Mastery.mission(p,style))!=null) {
                    int before=Mastery.rank(p,style), awake=Mastery.awakened(p,style);
                    require(Mastery.canAwaken(p,style)==(awake>=0));
                    if (before==4 && awake==-1) require(task.key().equals("mastery.parry"));
                    if (before==4) require(!Mastery.check(p,style,5));
                    require(Mastery.advance(p,style,task.key(),Integer.MAX_VALUE));
                    if (before==4 && awake<4) {
                        require(Mastery.rank(p,style)==4 && Mastery.awakened(p,style)==awake+1);
                        require(Mastery.canAwaken(p,style));
                    } else require(Mastery.rank(p,style)==before+1);
                }
                require(Mastery.rank(p,style)==Mastery.max(style));
            }
            require(Mastery.rank(p,StyleId.SANTORYU)==1);
            System.out.println("FA-MASTERY PASS scrolls, skill locks, custom mission, isolated progress and caps");
            equipment(p);
            stage=2;
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            var mc=Minecraft.getInstance();
            if (stage<2 || mc.player==null) return;
            if (++ticks==15) mc.setScreen(new fightingarts.client.MasteryScreen());
            if (ticks==40 || ticks==75 || ticks==110 || ticks==145) {
                Screenshot.grab(mc.gameDirectory,"spiral-"+ticks+".png",mc.getMainRenderTarget(),msg->System.out.println(msg.getString()));
                int steps = ticks==40 ? 3 : ticks==75 ? 1 : ticks==110 ? 4 : 0;
                var server=mc.getSingleplayerServer();
                var id=mc.player.getUUID();
                server.execute(() -> {
                    var p=server.getPlayerList().getPlayer(id);
                    if (steps==1) {
                        // A saved awakened mode must not bypass the new trial.
                        p.getPersistentData().putString("fightingarts_active_mode","AWAKENED");
                        p.getPersistentData().putString("fightingarts_active_style","santoryu");
                        p.getPersistentData().putInt("fightingarts_awakened_ticks",600);
                        StyleService.login(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent(p));
                        require(StyleService.current(p).mode()==StyleMode.COMMON);
                        SantoryuSkills.debugFillAwakening(p);
                        StyleService.toggle(p,StyleMode.AWAKENED);
                        require(StyleService.current(p).mode()==StyleMode.COMMON);
                        require(Mastery.check(p,StyleId.SANTORYU,4));
                    }
                    for (int n=0;n<steps;n++) {
                        var task=Mastery.mission(p,StyleId.SANTORYU);
                        require(Mastery.advance(p,StyleId.SANTORYU,task.key(),task.goal()));
                    }
                    if (steps==1) {
                        StyleService.toggle(p,StyleMode.AWAKENED);
                        require(StyleService.awakened(p,StyleId.SANTORYU));
                        require(!Mastery.check(p,StyleId.SANTORYU,1));
                        StyleService.logout(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent(p));
                        System.out.println("FA-TRIAL PASS restore, denial before trial, activation after trial, first awakened slot locked");
                    }
                    if (steps>0) {
                        var task=Mastery.mission(p,StyleId.SANTORYU);
                        require(Mastery.advance(p,StyleId.SANTORYU,task.key(),1));
                    }
                });
            }
            if (ticks==165) mc.stop();
        });
    }

    private static void equipment(ServerPlayer p) {
        var kit=StyleWeapons.of(p);
        var sword=Items.IRON_SWORD.getDefaultInstance();
        var cane=Esgrima.CANE_SWORD.get().getDefaultInstance();
        var bow=Items.BOW.getDefaultInstance();
        var hoe=Items.DIAMOND_HOE.getDefaultInstance();
        var blade=MatterItems.BLADE.get().getDefaultInstance();
        var scroll=Mastery.scroll(StyleId.KUNGFU);
        require(StyleAccess.equipped(p)==null && !StyleAccess.blocked(p,bow));
        kit.setItem(0,cane.copy());
        require(StyleAccess.equipped(p)==StyleId.ESGRIMA && !new StyleWeaponSlot(p,1).mayPlace(sword));
        kit.setItem(0,hoe.copy());
        require(StyleAccess.equipped(p)==StyleId.ENXADA && StyleAccess.blocked(p,sword));
        kit.setItem(0,scroll.copy());
        require(StyleAccess.equipped(p)==StyleId.KUNGFU && StyleAccess.blocked(p,hoe));
        kit.setItem(0,bow.copy());
        require(StyleAccess.equipped(p)==null);
        kit.setItem(1,Highwood.QUIVER.get().getDefaultInstance());
        require(StyleAccess.equipped(p)==StyleId.HIGHWOOD && StyleAccess.blocked(p,blade));
        kit.setItem(0,blade.copy());
        kit.setItem(1,blade.copy());
        require(StyleAccess.equipped(p)==StyleId.MATERIA && StyleAccess.blocked(p,cane));
        for (int i=0;i<3;i++) kit.setItem(i,sword.copy());
        require(StyleAccess.equipped(p)==StyleId.SANTORYU && !StyleAccess.blocked(p,sword));
        require(!StyleAccess.blocked(p,Items.BREAD.getDefaultInstance()));
        for (var other : java.util.List.of(hoe,blade,scroll,cane,bow)) {
            require(StyleAccess.blocked(p,other) && !new StyleWeaponSlot(p,0).mayPlace(other));
        }
        p.setItemInHand(InteractionHand.OFF_HAND,bow);
        require(NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(p,InteractionHand.OFF_HAND)).isCanceled());
        p.setItemInHand(InteractionHand.OFF_HAND,net.minecraft.world.item.ItemStack.EMPTY);
        p.setItemInHand(InteractionHand.MAIN_HAND,cane);
        require(NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.AttackEntityEvent(p,EntityType.ZOMBIE.create(p.level()))).isCanceled());
        var commands=p.server.getCommands();
        var source=p.createCommandSourceStack();
        require(!commands.getDispatcher().getRoot().getChild("fightingarts").getChild("admin").canUse(source.withPermission(0)));
        int before=SantoryuSkills.energy(p);
        commands.performPrefixedCommand(source,"fightingarts admin on");
        require(StyleAccess.admin(p) && !StyleAccess.blocked(p,bow));
        for (int i=0;i<3;i++) {
            require(SantoryuSkills.spendEnergy(p,200) && SantoryuSkills.energy(p)==200);
            require(SantoryuSkills.consumeAwakening(p));
        }
        commands.performPrefixedCommand(source,"fightingarts admin off");
        require(!StyleAccess.admin(p) && StyleAccess.blocked(p,bow) && SantoryuSkills.energy(p)==before);
        p.getInventory().clearContent();
        p.inventoryMenu.broadcastChanges();
        System.out.println("FA-EQUIPMENT PASS all styles, offhand, melee, admin permissions, energy and awakening");
    }

    private static void require(boolean result) {
        if (!result) throw new AssertionError("Mastery check failed");
    }
}
