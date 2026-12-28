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
import static fightingarts.Neve.*;

/**
 * Joga o estilo sozinho e confere custo, dano e modos. Rodar: [fixtures:NeveCheck] na mensagem do commit ou
 * gradlew :runQa -Pfixture=NeveCheck. Os numeros vem de Neve.java: se voce mudar a tabela, o teste acompanha.
 * then(espera, "nome", acao): espera em ticks, depois roda a acao.
 */
final class NeveCheck {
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
        if (!ok) throw new AssertionError("FA-NEVE FAIL " + what);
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
        NeveSkills.reset(p);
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
        System.out.println(String.format(java.util.Locale.ROOT, "[QA] neve %s: %.2f armas, %.1f de dano", what, took, took * power(p)));
        require(Math.abs(took - swords) < .02, what + ": esperava " + swords + " e deu " + took);
    }

    private static void press(ServerPlayer p, int key) {
        int before = SantoryuSkills.energy(p);
        NeveSkills.input(p, key);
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
            require(Neve.weapon(Neve.sample()), "sample() precisa passar em weapon()");
            require(new StyleWeaponSlot(p, 0).mayPlace(Neve.sample()), "a arma entra no primeiro encaixe");
            StyleWeapons.of(p).setItem(0, Neve.sample());
            require(StyleService.hasKit(p) && StyleService.equippedStyle(p) == StyleId.NEVE, "a arma abre o estilo, mas abriu " + StyleService.equippedStyle(p));
            actor = p;
            left = 40;
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (actor == null || !ready || done) return;
            actor = e.getServer().getPlayerList().getPlayer(actor.getUUID());
            if (actor == null || --left > 0) return;
            Step step = STEPS.get(at);
            System.out.println("[QA] neve " + step.name);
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
                System.out.println("FA-REVIEW PASS Neve " + STEPS.size() + " steps");
                MC.stop();
            }
        });
    }

    private static void active(ServerPlayer p, StyleMode mode) {
        var s = StyleService.current(p);
        require(s != null && s.style() == StyleId.NEVE && s.mode() == mode && s.phase().equals("ACTIVE"), "devia estar ativo em " + mode + ": " + s);
    }

    private static void script() {
        then(1, "simples", p -> StyleService.toggle(p, StyleMode.SIMPLE));
        then(40, "simples só tem manobra", p -> {
            active(p, StyleMode.SIMPLE);
            fresh(p, 2.2);
            NeveSkills.input(p, THRUST);
            require(!NeveSkills.busy(p), "skill comum aberta no simples");
        });
        then(5, "comum", p -> StyleService.toggle(p, StyleMode.COMMON));
        then(70, "golpe 1", p -> { active(p, StyleMode.COMMON); fresh(p, 2.2); StyleService.attack(p, false); });
        then(RECOVERY[1] + 1, "golpe 2", p -> { lost(p,0.9,"golpe 1"); StyleService.attack(p,false); });
        then(RECOVERY[2] + 1, "golpe 3", p -> StyleService.attack(p,false));
        then(12, "combo inteiro", p -> lost(p,3.25,"combo"));
        then(28,"skill1",p -> { fresh(p,2.4); press(p,1); });
        then(5,"preparo",p -> lost(p,0,"skill1 cedo"));
        then(5,"impacto",p -> { lost(p,2.2,"skill1"); require(other.getHealth()==500,"alvo lateral"); });
        then(28,"skill2",p -> { fresh(p,2.4); press(p,2); });
        then(9,"preparo",p -> lost(p,0,"skill2 cedo"));
        then(5,"impacto",p -> { lost(p,2.4,"skill2"); require(other.getHealth()==500,"alvo lateral"); });
        then(28,"skill3",p -> { fresh(p,2.4); press(p,3); });
        then(11,"preparo",p -> lost(p,0,"skill3 cedo"));
        then(5,"impacto",p -> { lost(p,2.5,"skill3"); require(other.getHealth()==500,"alvo lateral"); });
        then(20, "recuo", p -> { fresh(p, 6); p.setXRot(-4); press(p, LEAP); });
        then(7, "trajetória", p -> { require(p.getZ()<BASE.z-.55, "posição " + p.position()); StyleService.attack(p, false); });
        then(48, "pousou", p -> {
            require(p.onGround() && p.getHealth() == p.getMaxHealth(), "sem dano de queda");
            require(!NeveSkills.busy(p), "a manobra acabou");
        });

        then(30,"esperar em guarda",p->fresh(p,6));
        then(25,"saque longo",p->press(p,1));
        then(12,"corte em repouso",p->lost(p,2.2,"saque"));
        then(20, "erro", p -> { fresh(p,12); press(p,WAVE); });
        then(9, "errar trava", p -> {
            lost(p,0,"fora do alcance");
            NeveSkills.input(p,THRUST);
            require(NeveSkills.peek(p).action() == WAVE,"cancelou no erro");
        });
        then(24, "recarga", p -> {
            int energy = SantoryuSkills.energy(p);
            NeveSkills.input(p,WAVE);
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
        then(11, "1 virou 2", p -> press(p,THRUST));
        then(14, "redução de combo", p -> lost(p,2.2+2.4*chainShare(1),"1 + 2"));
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
        then(Neve.duration(StyleService.AWAKENING,StyleMode.AWAKENED)+6,"ativo",p -> active(p,StyleMode.AWAKENED));
        then(28,"skill1_awake",p -> { fresh(p,2.4); press(p,1); });
        then(4,"preparo",p -> lost(p,0,"skill1_awake cedo"));
        then(5,"impacto",p -> { lost(p,2.9,"skill1_awake"); require(other.getHealth()==500,"alvo lateral"); });
        then(28,"skill2_awake",p -> { fresh(p,2.4); press(p,2); });
        then(8,"preparo",p -> lost(p,0,"skill2_awake cedo"));
        then(5,"impacto",p -> { lost(p,3.2,"skill2_awake"); require(other.getHealth()==500,"alvo lateral"); });
        then(28,"skill3_awake",p -> { fresh(p,2.4); press(p,3); });
        then(10,"preparo",p -> lost(p,0,"skill3_awake cedo"));
        then(5,"impacto",p -> { lost(p,3.3,"skill3_awake"); require(other.getHealth()==500,"alvo lateral"); });
        then(28,"skill5",p -> { fresh(p,2.4); press(p,5); });
        then(12,"preparo",p -> lost(p,0,"skill5 cedo"));
        then(5,"impacto",p -> { lost(p,4.3,"skill5"); require(other.getHealth()==500,"alvo lateral"); });
        then(28,"skill6",p -> { fresh(p,2.4); press(p,6); });
        then(16,"preparo",p -> lost(p,0,"skill6 cedo"));
        then(5,"impacto",p -> { lost(p,4.0,"skill6"); require(other.getHealth()==500,"alvo lateral"); });
        then(28,"skill7",p -> { fresh(p,2.4); press(p,7); });
        then(52,"preparo",p -> lost(p,0,"skill7 cedo"));
        then(5,"impacto",p -> { lost(p,9.5,"skill7"); require(other.getHealth()==500,"alvo lateral"); });
        then(28,"folha sem alvo na frente",p->{
            fresh(p,14);
            target.setPos(BASE.add(-5,0,8));
            other.setPos(BASE.add(4,0,6));
            press(p,7);
        });
        then(12,"escrever virando a câmera",p->p.connection.teleport(BASE.x,BASE.y,BASE.z,-90,0));
        then(46,"ler a diagonal",p->require(target.getHealth()==500 && other.getHealth()<500,"traço da mira"));
        then(35,"corte em profundidade",p->{
            fresh(p,36);
            other.setPos(BASE.add(0,0,50));
            for (int z=12;z<=51;z++) {
                var foot=BlockPos.containing(BASE.add(0,-1,z));
                p.level().setBlockAndUpdate(foot,Blocks.STONE.defaultBlockState());
                for (int y=1;y<=3;y++) p.level().setBlockAndUpdate(foot.above(y),Blocks.AIR.defaultBlockState());
            }
            for (int z:new int[]{12,23,32,46}) p.level().setBlockAndUpdate(BlockPos.containing(BASE.add(0,1,z)),Blocks.STONE.defaultBlockState());
            press(p,7);
        });
        then(52,"a tinta não quebra cedo",p->require(p.level().getBlockState(BlockPos.containing(BASE.add(0,1,12))).is(Blocks.STONE),"quebra antecipada"));
        then(22,"fatia até 48",p->{
            for (int z:new int[]{12,23,32,46}) require(p.level().getBlockState(BlockPos.containing(BASE.add(0,1,z))).isAir(),"parede intacta em "+z);
            lost(p,9.5,"alvo após três paredes");
            require(other.getHealth()==500,"passou de 48");
        });
        then(25,"cofre protegido",p->{
            fresh(p,10);
            p.level().setBlockAndUpdate(BlockPos.containing(BASE.add(0,1,4)),Blocks.CHEST.defaultBlockState());
            p.level().setBlockAndUpdate(BlockPos.containing(BASE.add(0,1,7)),Blocks.STONE.defaultBlockState());
            press(p,7);
        });
        then(72,"cofre barra o corte",p->{
            require(p.level().getBlockState(BlockPos.containing(BASE.add(0,1,4))).is(Blocks.CHEST),"removeu baú");
            require(p.level().getBlockState(BlockPos.containing(BASE.add(0,1,7))).is(Blocks.STONE),"quebrou atrás do baú");
            lost(p,0,"alvo atrás do baú");
        });
        then(30, "tirar a arma", p -> { fresh(p, 3); press(p, WAVE); StyleWeapons.of(p).setItem(0, ItemStack.EMPTY); });
        then(8, "sem arma, sem estilo", p -> {
            require(!NeveSkills.busy(p), "a skill continua sem a arma");
            require(StyleService.current(p) == null || StyleService.current(p).style() != StyleId.NEVE || StyleService.current(p).phase().equals("OFF"), "ainda no estilo: " + StyleService.current(p));
        });
    }
}
