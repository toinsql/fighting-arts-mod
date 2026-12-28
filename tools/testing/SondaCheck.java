package fightingarts;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import static fightingarts.Sonda.*;

/**
 * Joga o estilo sozinho e confere custo, dano e modos. Rodar: [fixtures:SondaCheck] na mensagem do commit ou
 * gradlew :runQa -Pfixture=SondaCheck. Os numeros vem de Sonda.java: se voce mudar a tabela, o teste acompanha.
 * then(espera, "nome", acao): espera em ticks, depois roda a acao.
 */
final class SondaCheck {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Vec3 BASE = new Vec3(411.5, 105, -290.5);
    private record Step(int after, String name, Consumer<ServerPlayer> act) {}
    private static final List<Step> STEPS = new ArrayList<>();
    private static volatile boolean ready, done;
    private static boolean reported;
    private static ServerPlayer actor;
    private static int at, left;
    private static Mob target, other;

    private static void then(int wait, String name, Consumer<ServerPlayer> act) { STEPS.add(new Step(wait, name, act)); }

    private static void require(boolean ok, String what) {
        if (!ok) throw new AssertionError("FA-SONDA FAIL " + what);
    }

    private static Mob cow(ServerPlayer p, double x, double z) {
        var cow = EntityType.COW.create(p.serverLevel());
        cow.setNoAi(true);
        cow.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        cow.setHealth(500);
        cow.setPos(BASE.add(x, 0, z));
        p.serverLevel().addFreshEntity(cow);
        return cow;
    }

    /** Jogador no lugar, energia cheia, recargas zeradas, um alvo na frente e outro 11 blocos para o lado. */
    private static void fresh(ServerPlayer p, double distance) {
        p.connection.teleport(BASE.x, BASE.y, BASE.z, 0, 0);
        p.setDeltaMovement(Vec3.ZERO);
        p.fallDistance = 0;
        SondaSkills.reset(p);
        SantoryuSkills.debugReset(p);
        p.removeAllEffects();
        if (target != null) target.discard();
        if (other != null) other.discard();
        target = cow(p, 0, distance);
        other = cow(p, 11, distance);
    }

    private static double power(ServerPlayer p) { return SantoryuSkills.swordDamage(p, StyleWeapons.of(p).getItem(0)); }

    /** O alvo perdeu exatamente isto, em vezes o dano da arma. */
    private static void lost(ServerPlayer p, double swords, String what) {
        double took = (500 - target.getHealth()) / power(p);
        System.out.println(String.format(java.util.Locale.ROOT, "[QA] sonda %s: %.2f armas, %.1f de dano", what, took, took * power(p)));
        require(Math.abs(took - swords) < .02, what + ": esperava " + swords + " e deu " + took);
    }

    private static void press(ServerPlayer p, int key) {
        int before = SantoryuSkills.energy(p);
        SondaSkills.input(p, key);
        require(before - SantoryuSkills.energy(p) == move(key).energy(), "custo da tecla " + key + ": " + (before - SantoryuSkills.energy(p)));
    }

    private static void equipment(ServerPlayer p) {
        var kit = StyleWeapons.of(p);
        for (String id : new String[]{"arsenal:iron_spear","simplyswords:diamond_spear","arsenal:diamond_broadsword",
                "simplyswords:iron_katana","simplyswords:diamond_cutlass","arsenal:iron_longsword"}) {
            var item = FloodbornGear.sample(id);
            require(!item.isEmpty() && new StyleWeaponSlot(p,0).mayPlace(item),"rejeitou " + id);
            kit.setItem(0,item);
            require(StyleService.hasKit(p),"sem kit para " + id);
            kit.clearContent();
        }
        require(!Sonda.weapon(FloodbornGear.sample("simplymore:diamond_great_spear")),"lança pesada");
        require(!Neve.weapon(FloodbornGear.sample("simplymore:diamond_great_katana")),"katana pesada");
        kit.setItem(0,Neve.sample());
        require(StyleService.equippedStyle(p)==StyleId.NEVE && kit.visibleSlots()>=2,"Itoryu");
        kit.setItem(1,Seda.sample());
        require(StyleService.equippedStyle(p)==StyleId.SEDA,"Nitoryu");
        kit.clearContent();
        for (int i=0;i<3;i++) kit.setItem(i,new ItemStack(net.minecraft.world.item.Items.IRON_SWORD));
        require(StyleService.equippedStyle(p)==StyleId.SANTORYU && StyleService.hasKit(p),"Santoryu");
        kit.clearContent();
        var inv = p.getInventory();
        try {
            var back = Class.forName("com.moonfazer.arsenal.backslot.BackSlot");
            var player = net.minecraft.world.entity.player.Player.class;
            var get = back.getMethod("get",player);
            int slot = inv.getFreeSlot();
            back.getMethod("set",player,ItemStack.class).invoke(null,p,Sonda.sample());
            require(Sonda.weapon((ItemStack)get.invoke(null,p)),"preparar migração");
            FloodbornGear.recover(p);
            require(((ItemStack)get.invoke(null,p)).isEmpty() && Sonda.weapon(inv.getItem(slot)),"migração");
            inv.setItem(slot,ItemStack.EMPTY);
            inv.setItem(inv.selected,Neve.sample());
            back.getMethod("quickSwapSelected",ServerPlayer.class).invoke(null,p);
            require(Neve.weapon(inv.getSelected()) && ((ItemStack)get.invoke(null,p)).isEmpty(),"atalho do Back Slot");
            inv.setItem(inv.selected,ItemStack.EMPTY);
        } catch (ReflectiveOperationException ex) { throw new AssertionError("FA-SONDA FAIL Back Slot",ex); }
    }

    static void install() {
        script();
        FixtureCommands.prepareAfterClearingKit(p -> {
            p.setGameMode(GameType.SURVIVAL);
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            for (var b : BlockPos.betweenClosed(396, 104, -306, 428, 122, -262))
                p.level().setBlockAndUpdate(b, b.getY() == 104 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
            p.connection.teleport(BASE.x, BASE.y, BASE.z, 0, 0);
            equipment(p);
            require(Sonda.weapon(Sonda.sample()), "sample() precisa passar em weapon()");
            require(new StyleWeaponSlot(p, 0).mayPlace(Sonda.sample()), "a arma entra no primeiro encaixe");
            StyleWeapons.of(p).setItem(0, Sonda.sample());
            require(StyleService.hasKit(p) && StyleService.equippedStyle(p) == StyleId.SONDA, "a arma abre o estilo, mas abriu " + StyleService.equippedStyle(p));
            actor = p;
            left = 40;
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (actor == null || !ready || done) return;
            actor = e.getServer().getPlayerList().getPlayer(actor.getUUID());
            if (actor == null || --left > 0) return;
            Step step = STEPS.get(at);
            System.out.println("[QA] sonda " + step.name);
            step.act.accept(actor);
            if (++at == STEPS.size()) done = true;
            else left = STEPS.get(at).after;
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            if (MC.player == null) return;
            MC.options.pauseOnLostFocus = false;
            if (MC.player.tickCount >= 10 && MC.screen == null) ready = true;
            if (MC.screen != null && !MC.player.isDeadOrDying()) MC.setScreen(null);
            if (done && !reported) {
                reported = true;
                System.out.println("FA-REVIEW PASS Sonda " + STEPS.size() + " steps");
                MC.stop();
            }
        });
    }

    private static void active(ServerPlayer p, StyleMode mode) {
        var s = StyleService.current(p);
        require(s != null && s.style() == StyleId.SONDA && s.mode() == mode && s.phase().equals("ACTIVE"), "devia estar ativo em " + mode + ": " + s);
    }

    private static void script() {
        then(1, "simples", p -> StyleService.toggle(p, StyleMode.SIMPLE));
        then(40, "simples só tem manobra", p -> {
            active(p, StyleMode.SIMPLE);
            fresh(p, 2.2);
            SondaSkills.input(p, THRUST);
            require(!SondaSkills.busy(p), "skill comum aberta no simples");
        });
        then(5, "comum", p -> StyleService.toggle(p, StyleMode.COMMON));
        then(70, "golpe 1", p -> { active(p, StyleMode.COMMON); fresh(p, 2.2); StyleService.attack(p, false); });
        then(RECOVERY[1] + 1, "golpe 2", p -> { lost(p,0.85,"golpe 1"); StyleService.attack(p,false); });
        then(RECOVERY[2] + 1, "golpe 3", p -> StyleService.attack(p,false));
        then(12, "combo inteiro", p -> lost(p,3.25,"combo"));
        then(28,"skill1",p -> { fresh(p,2.4); press(p,1); });
        then(4,"preparo",p -> lost(p,0,"skill1 cedo"));
        then(5,"impacto",p -> { lost(p,2.1,"skill1"); require(other.getHealth()==500,"alvo lateral"); });
        then(28,"skill2",p -> { fresh(p,2.4); press(p,2); });
        then(7,"preparo",p -> lost(p,0,"skill2 cedo"));
        then(5,"impacto",p -> { lost(p,2.3,"skill2"); require(other.getHealth()==500,"alvo lateral"); });
        then(28,"skill3",p -> { fresh(p,2.4); press(p,3); });
        then(9,"preparo",p -> lost(p,0,"skill3 cedo"));
        then(5,"impacto",p -> { lost(p,2.6,"skill3"); require(other.getHealth()==500,"alvo lateral"); });
        then(20, "salto com vara", p -> { fresh(p, 6); p.setXRot(-4); press(p, LEAP); });
        then(7, "trajetória", p -> { require(p.getY()>BASE.y+.65, "posição " + p.position()); StyleService.attack(p, false); });
        then(48, "pousou", p -> {
            require(p.onGround() && p.getHealth() == p.getMaxHealth(), "sem dano de queda");
            require(!SondaSkills.busy(p), "a manobra acabou");
        });

        then(30,"fisgar a distância",p->{ fresh(p,5); press(p,1); });
        then(24,"recolher de costas",p->{ p.setYRot(135); press(p,2); });
        then(13,"cabo acompanha alvo",p->require(500-target.getHealth()>power(p)*3,"perdeu a presa"));
        then(20, "erro", p -> { fresh(p,12); press(p,WAVE); });
        then(8, "errar trava", p -> {
            lost(p,0,"fora do alcance");
            SondaSkills.input(p,THRUST);
            require(SondaSkills.peek(p).action() == WAVE,"cancelou no erro");
        });
        then(24, "recarga", p -> {
            int energy = SantoryuSkills.energy(p);
            SondaSkills.input(p,WAVE);
            require(SantoryuSkills.energy(p) == energy,"cobrou na recarga");
        });
        then(12, "parede", p -> {
            fresh(p,3);
            p.level().setBlockAndUpdate(BlockPos.containing(BASE.add(0,1,1)), Blocks.STONE.defaultBlockState());
            press(p,THRUST);
        });
        then(28, "parede bloqueou", p -> {
            lost(p,0,"atravessou parede");
            p.level().setBlockAndUpdate(BlockPos.containing(BASE.add(0,1,1)), Blocks.AIR.defaultBlockState());
        });
        then(10, "emendar 1 com 2", p -> { fresh(p,2.4); press(p,WAVE); });
        then(10, "1 virou 2", p -> press(p,THRUST));
        then(12, "redução de combo", p -> lost(p,2.1+2.3*chainShare(1),"1 + 2"));
        then(25, "prioridade", p -> {
            fresh(p,3);
            var inv = p.getInventory();
            inv.setItem(0,new ItemStack(net.minecraft.world.item.Items.GOLDEN_APPLE));
            inv.setItem(32,new ItemStack(CombatConsumables.AURORA.get()));
            require(CombatConsumables.firstSlot(inv) == 0 && CombatConsumables.firstSlot(inv,true) == 32,"Shift Q");
            CombatConsumables.setHeld(p,true,true);
        });
        then(6, "interromper", p -> {
            CombatConsumables.setHeld(p,false);
            require(!p.getInventory().getItem(32).isEmpty(),"gastou cedo");
            CombatConsumables.setHeld(p,true,true);
        });
        then(32, "despertar", p -> {
            require(p.getInventory().getItem(32).isEmpty() && p.getInventory().getItem(0).getCount() == 1,"consumo");
            StyleService.toggle(p, StyleMode.AWAKENED);
        });
        then(Sonda.duration(StyleService.AWAKENING,StyleMode.AWAKENED)+6,"ativo",p -> active(p,StyleMode.AWAKENED));
        then(28,"skill1_awake",p -> { fresh(p,2.4); press(p,1); });
        then(3,"preparo",p -> lost(p,0,"skill1_awake cedo"));
        then(12,"impacto",p -> { lost(p,2.8,"skill1_awake"); require(other.getHealth()==500,"alvo lateral"); });
        then(28,"skill2_awake",p -> { fresh(p,2.4); press(p,2); });
        then(6,"preparo",p -> lost(p,0,"skill2_awake cedo"));
        then(12,"impacto",p -> { lost(p,3.1,"skill2_awake"); require(other.getHealth()==500,"alvo lateral"); });
        then(28,"skill3_awake",p -> { fresh(p,2.4); press(p,3); });
        then(8,"preparo",p -> lost(p,0,"skill3_awake cedo"));
        then(13,"impacto",p -> { lost(p,3.4,"skill3_awake"); require(other.getHealth()==500,"alvo lateral"); });
        then(28,"skill5",p -> { fresh(p,2.4); press(p,5); });
        then(5,"preparo",p -> lost(p,0,"skill5 cedo"));
        then(17,"impacto",p -> { lost(p,4.0,"skill5"); require(other.getHealth()==500,"alvo lateral"); });
        then(28,"skill6",p -> { fresh(p,2.4); press(p,6); });
        then(10,"preparo",p -> lost(p,0,"skill6 cedo"));
        then(16,"impacto",p -> { lost(p,4.1,"skill6"); require(other.getHealth()==500,"alvo lateral"); });
        then(28,"skill7",p -> { fresh(p,2.4); press(p,7); });
        then(41,"preparo",p -> lost(p,0,"skill7 cedo"));
        then(5,"impacto",p -> { lost(p,9.0,"skill7"); require(other.getHealth()==500,"alvo lateral"); });
        then(28,"presa longe da fossa padrão",p->{ fresh(p,6); press(p,1); });
        then(25,"garganta pela corda",p->{
            target.setPos(BASE.add(0,0,9));
            press(p,7);
        });
        then(46,"mordida remota",p->require(500-target.getHealth()>power(p)*8,"mordida perdeu vínculo"));
        then(30, "tirar a arma", p -> { fresh(p, 3); press(p, WAVE); StyleWeapons.of(p).setItem(0, ItemStack.EMPTY); });
        then(8, "sem arma, sem estilo", p -> {
            require(!SondaSkills.busy(p), "a skill continua sem a arma");
            require(StyleService.current(p) == null || StyleService.current(p).style() != StyleId.SONDA || StyleService.current(p).phase().equals("OFF"), "ainda no estilo: " + StyleService.current(p));
        });
    }
}
