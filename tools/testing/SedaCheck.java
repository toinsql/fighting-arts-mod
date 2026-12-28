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
import static fightingarts.Seda.*;

/**
 * Joga o estilo sozinho e confere custo, dano e modos. Rodar: [fixtures:SedaCheck] na mensagem do commit ou
 * gradlew :runQa -Pfixture=SedaCheck. Os numeros vem de Seda.java: se voce mudar a tabela, o teste acompanha.
 * then(espera, "nome", acao): espera em ticks, depois roda a acao.
 */
final class SedaCheck {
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
        if (!ok) throw new AssertionError("FA-SEDA FAIL " + what);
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
        SedaSkills.reset(p);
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
        System.out.println(String.format(java.util.Locale.ROOT, "[QA] seda %s: %.2f armas, %.1f de dano", what, took, took * power(p)));
        require(Math.abs(took - swords) < .02, what + ": esperava " + swords + " e deu " + took);
    }

    private static void press(ServerPlayer p, int key) {
        int before = SantoryuSkills.energy(p);
        SedaSkills.input(p, key);
        require(before - SantoryuSkills.energy(p) == move(key).energy(), "custo da tecla " + key + ": " + (before - SantoryuSkills.energy(p)));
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
            require(Seda.weapon(Seda.sample()), "sample() precisa passar em weapon()");
            require(new StyleWeaponSlot(p, 0).mayPlace(Seda.sample()), "a arma entra no primeiro encaixe");
            StyleWeapons.of(p).setItem(0, Seda.sample());
            require(new StyleWeaponSlot(p, 1).mayPlace(Seda.sample()), "segundo encaixe");
            StyleWeapons.of(p).setItem(1, Seda.sample());
            require(StyleService.hasKit(p) && StyleService.equippedStyle(p) == StyleId.SEDA, "a arma abre o estilo, mas abriu " + StyleService.equippedStyle(p));
            actor = p;
            left = 40;
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (actor == null || !ready || done) return;
            actor = e.getServer().getPlayerList().getPlayer(actor.getUUID());
            if (actor == null || --left > 0) return;
            Step step = STEPS.get(at);
            System.out.println("[QA] seda " + step.name);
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
                System.out.println("FA-REVIEW PASS Seda " + STEPS.size() + " steps");
                MC.stop();
            }
        });
    }

    private static void active(ServerPlayer p, StyleMode mode) {
        var s = StyleService.current(p);
        require(s != null && s.style() == StyleId.SEDA && s.mode() == mode && s.phase().equals("ACTIVE"), "devia estar ativo em " + mode + ": " + s);
    }

    private static void script() {
        then(1, "simples", p -> StyleService.toggle(p, StyleMode.SIMPLE));
        then(40, "simples só tem manobra", p -> {
            active(p, StyleMode.SIMPLE);
            fresh(p, 2.2);
            SedaSkills.input(p, THRUST);
            require(!SedaSkills.busy(p), "skill comum aberta no simples");
        });
        then(5, "comum", p -> StyleService.toggle(p, StyleMode.COMMON));
        then(70, "golpe 1", p -> { active(p, StyleMode.COMMON); fresh(p, 2.2); StyleService.attack(p, false); });
        then(RECOVERY[1] + 1, "golpe 2", p -> { lost(p,0.85,"golpe 1"); StyleService.attack(p,false); });
        then(RECOVERY[2] + 1, "golpe 3", p -> StyleService.attack(p,false));
        then(12, "combo inteiro", p -> lost(p,3.15,"combo"));
        then(24, "duas katanas de materiais diferentes", p -> {
            fresh(p,2.4);
            var iron = FloodbornGear.sample("simplyswords:iron_katana");
            require(Seda.weapon(iron), "katana de ferro válida");
            StyleWeapons.of(p).setItem(1,iron);
        });
        then(4, "corte alternado", p -> {
            active(p, StyleMode.COMMON);
            require(power(p) != SantoryuSkills.swordDamage(p,StyleWeapons.of(p).getItem(1)), "danos distintos");
            press(p,1);
        });
        then(6, "só a esquerda", p -> lost(p,.9*SantoryuSkills.swordDamage(p,StyleWeapons.of(p).getItem(1))/power(p),"esquerda"));
        then(6, "retorno da direita", p -> {
            lost(p,1.1+.9*SantoryuSkills.swordDamage(p,StyleWeapons.of(p).getItem(1))/power(p),"direita");
            StyleWeapons.of(p).setItem(1,Seda.sample());
        });
        then(28,"skill1",p -> { fresh(p,2.4); press(p,1); });
        then(2,"preparo",p -> lost(p,0,"skill1 cedo"));
        then(10,"impacto",p -> { lost(p,2.0,"skill1"); require(other.getHealth()==500,"alvo lateral"); });
        then(28,"skill2",p -> { fresh(p,2.4); press(p,2); });
        then(5,"preparo",p -> lost(p,0,"skill2 cedo"));
        then(5,"impacto",p -> { lost(p,2.25,"skill2"); require(other.getHealth()==500,"alvo lateral"); });
        then(28,"skill3",p -> { fresh(p,2.4); press(p,3); });
        then(7,"preparo",p -> lost(p,0,"skill3 cedo"));
        then(5,"impacto",p -> { lost(p,2.55,"skill3"); require(other.getHealth()==500,"alvo lateral"); });
        then(20, "órbita", p -> { fresh(p, 6); p.setXRot(-4); press(p, LEAP); });
        then(7, "trajetória", p -> { require(Math.abs(p.getX()-BASE.x)>.6, "posição " + p.position()); StyleService.attack(p, false); });
        then(48, "pousou", p -> {
            require(p.onGround() && p.getHealth() == p.getMaxHealth(), "sem dano de queda");
            require(!SedaSkills.busy(p), "a manobra acabou");
        });

        then(30,"órbita inversa",p->{ fresh(p,6); p.setShiftKeyDown(true); press(p,4); p.setShiftKeyDown(false); });
        then(8,"lado oposto",p->require(p.getX()>BASE.x+.5,"sem inversão de órbita"));
        then(20, "erro", p -> { fresh(p,12); press(p,WAVE); });
        then(11, "errar trava", p -> {
            lost(p,0,"fora do alcance");
            SedaSkills.input(p,THRUST);
            require(SedaSkills.peek(p).action() == WAVE,"cancelou no erro");
        });
        then(24, "recarga", p -> {
            int energy = SantoryuSkills.energy(p);
            SedaSkills.input(p,WAVE);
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
        then(13, "1 virou 2", p -> press(p,THRUST));
        then(10, "redução de combo", p -> lost(p,2.0+2.25*chainShare(1),"1 + 2"));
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
        then(Seda.duration(StyleService.AWAKENING,StyleMode.AWAKENED)+6,"ativo",p -> active(p,StyleMode.AWAKENED));
        then(28,"skill1_awake",p -> { fresh(p,2.4); press(p,1); });
        then(2,"preparo",p -> lost(p,0,"skill1_awake cedo"));
        then(15,"impacto",p -> { lost(p,2.75,"skill1_awake"); require(other.getHealth()==500,"alvo lateral"); });
        then(28,"skill2_awake",p -> { fresh(p,2.4); press(p,2); });
        then(5,"preparo",p -> lost(p,0,"skill2_awake cedo"));
        then(12,"impacto",p -> { lost(p,3.05,"skill2_awake"); require(other.getHealth()==500,"alvo lateral"); });
        then(28,"skill3_awake",p -> { fresh(p,2.4); press(p,3); });
        then(7,"preparo",p -> lost(p,0,"skill3_awake cedo"));
        then(12,"impacto",p -> { lost(p,3.4,"skill3_awake"); require(other.getHealth()==500,"alvo lateral"); });
        then(28,"skill5",p -> { fresh(p,2.4); press(p,5); });
        then(3,"preparo",p -> lost(p,0,"skill5 cedo"));
        then(22,"impacto",p -> { lost(p,4.65,"skill5"); require(other.getHealth()==500,"alvo lateral"); });
        then(28,"skill6",p -> { fresh(p,2.4); press(p,6); });
        then(8,"preparo",p -> lost(p,0,"skill6 cedo"));
        then(19,"impacto",p -> { lost(p,4.3,"skill6"); require(other.getHealth()==500,"alvo lateral"); });
        then(28,"skill7",p -> { fresh(p,2.4); press(p,7); });
        then(27,"preparo",p -> lost(p,0,"skill7 cedo"));
        then(32,"impacto",p -> { lost(p,9.0,"skill7"); require(other.getHealth()==500,"alvo lateral"); });
        then(28,"pinça lateral",p->{
            fresh(p,2.4);
            other.setPos(BASE.add(2.9,0,3));
            press(p,7);
        });
        then(32,"lua vermelha",p->require(other.getHealth()<500,"lâmina longe do eixo não veio"));
        then(28,"fechar as luas",p->require(500-other.getHealth()>power(p)*6,"X não fechou"));
        then(30, "tirar a arma", p -> { fresh(p, 3); press(p, WAVE); StyleWeapons.of(p).setItem(0, ItemStack.EMPTY); });
        then(8, "sem arma, sem estilo", p -> {
            require(!SedaSkills.busy(p), "a skill continua sem a arma");
            require(StyleService.current(p) == null || StyleService.current(p).style() != StyleId.SEDA || StyleService.current(p).phase().equals("OFF"), "ainda no estilo: " + StyleService.current(p));
        });
    }
}
