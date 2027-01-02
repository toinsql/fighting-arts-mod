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
import static fightingarts.Nunchaku.*;

/**
 * Joga o estilo sozinho e confere custo, dano e modos. Rodar: [fixtures:NunchakuCheck] na mensagem do commit ou
 * gradlew :runQa -Pfixture=NunchakuCheck. Os numeros vem de Nunchaku.java: se voce mudar a tabela, o teste acompanha.
 * then(espera, "nome", acao): espera em ticks, depois roda a acao.
 */
final class NunchakuCheck {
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
        if (!ok) throw new AssertionError("FA-NUNCHAKU FAIL " + what);
    }

    private static Mob cow(ServerPlayer p, double x, double z) {
        var cow = EntityType.COW.create(p.serverLevel());
        cow.setNoAi(true);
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
        NunchakuSkills.reset(p);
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
        System.out.println(String.format(java.util.Locale.ROOT, "[QA] nunchaku %s: %.2f armas, %.1f de dano", what, took, took * power(p)));
        require(Math.abs(took - swords) < .02, what + ": esperava " + swords + " e deu " + took);
    }

    private static void press(ServerPlayer p, int key) {
        int before = SantoryuSkills.energy(p);
        NunchakuSkills.input(p, key);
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
            require(Nunchaku.weapon(Nunchaku.sample()), "sample() precisa passar em weapon()");
            require(new StyleWeaponSlot(p, 0).mayPlace(Nunchaku.sample()), "a arma entra no primeiro encaixe");
            StyleWeapons.of(p).setItem(0, Nunchaku.sample());
            require(StyleService.hasKit(p) && StyleService.equippedStyle(p) == StyleId.NUNCHAKU, "a arma abre o estilo, mas abriu " + StyleService.equippedStyle(p));
            actor = p;
            left = 40;
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (actor == null || !ready || done) return;
            actor = e.getServer().getPlayerList().getPlayer(actor.getUUID());
            if (actor == null || --left > 0) return;
            Step step = STEPS.get(at);
            System.out.println("[QA] nunchaku " + step.name);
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
                System.out.println("FA-REVIEW PASS Nunchaku " + STEPS.size() + " steps");
                MC.stop();
            }
        });
    }

    private static void active(ServerPlayer p, StyleMode mode) {
        var s = StyleService.current(p);
        require(s != null && s.style() == StyleId.NUNCHAKU && s.mode() == mode && s.phase().equals("ACTIVE"), "devia estar ativo em " + mode + ": " + s);
    }

    private static double sum(double[] hits) { return java.util.Arrays.stream(hits).sum(); }

    private static List<GhostEntity> clones(ServerPlayer p) { return p.serverLevel().getEntitiesOfClass(GhostEntity.class, p.getBoundingBox().inflate(24)); }

    private static double height, far;
    private static float health;

    private static void script() {
        then(1, "simples", p -> StyleService.toggle(p, StyleMode.SIMPLE));
        then(40, "simples so tem o helicoptero", p -> {
            active(p, StyleMode.SIMPLE);
            fresh(p, 2);
            NunchakuSkills.input(p, CYCLONE);
            require(!NunchakuSkills.busy(p), "skill comum aberta no simples");
            // Sobra uma carga so: ela segura o voo pelo tempo dela e mais nada.
            for (int i = 1; i < SantoryuSkills.SIMPLE_CHARGES; i++) SantoryuSkills.spendStyleCharge(p, p.level().getGameTime());
            NunchakuSkills.input(p, LEAP);
            require(NunchakuSkills.peek(p).action() == LEAP && !SantoryuSkills.hasSimpleCharge(p, p.level().getGameTime()), "o voo do simples gasta uma carga");
        });
        then(HOVER_CHARGE - 8, "a carga segura o voo", p -> require(NunchakuSkills.peek(p).action() == LEAP, "caiu antes de a carga acabar"));
        then(20, "sem carga ele desce", p -> require(NunchakuSkills.peek(p).action() != LEAP, "voou sem carga"));
        then(40, "comum", p -> StyleService.toggle(p, StyleMode.COMMON));
        then(70, "golpe 1", p -> { active(p, StyleMode.COMMON); fresh(p, 2); StyleService.attack(p, false); });
        then(RECOVERY[1] + 1, "golpe 2", p -> { lost(p, BLOW_POWER[1], "golpe 1"); StyleService.attack(p, false); });
        then(RECOVERY[2] + 1, "golpe 3", p -> StyleService.attack(p, false));
        then(12, "combo inteiro guarda tres ecos", p -> {
            lost(p, BLOW_POWER[1] + BLOW_POWER[2] + BLOW_POWER[3], "combo");
            require(NunchakuSkills.peek(p).echoes() == ECHOES, "ecos: " + NunchakuSkills.peek(p).echoes());
            SantoryuSkills.debugReset(p);
            target.setHealth(500);
            press(p, STOMP);
        });
        then(STRIKE_AT + 14, "a skill solta os ecos", p -> {
            lost(p, STRIKE_POWER[0] + STOMP_POWER[0] + ECHOES * ECHO_POWER, "tecla 3 com ecos");
            require(NunchakuSkills.peek(p).echoes() == 0, "sobrou eco");
        });
        // A vaca das outras provas nao sai do lugar. Esta e empurrada como um inimigo de verdade.
        then(20, "combo num alvo que e empurrado", p -> {
            fresh(p, 2);
            ((Mob) target).setNoAi(false);
            target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0);
            StyleService.attack(p, false);
        });
        then(RECOVERY[1] + 1, "empurrado, golpe 2", p -> StyleService.attack(p, false));
        then(RECOVERY[2] + 1, "empurrado, golpe 3", p -> StyleService.attack(p, false));
        then(12, "empurrado, pisao", p -> {
            lost(p, BLOW_POWER[1] + BLOW_POWER[2] + BLOW_POWER[3], "combo num alvo solto");
            far = target.distanceTo(p);
            System.out.println("[QA] nunchaku o combo deixou o alvo a " + far);
            require(far > 2.2 && far < 4.5, "o combo deixou o alvo a " + far);
            target.setHealth(500);
            press(p, STOMP);
        });
        then(STRIKE_AT + 14, "o anel alcanca o alvo empurrado", p -> {
            double took = (500 - target.getHealth()) / power(p);
            require(took > STOMP_POWER[0] + ECHOES * ECHO_POWER - .02 && NunchakuSkills.peek(p).echoes() == 0, "pisao depois do combo: " + took + " a " + target.distanceTo(p));
        });
        then(20, "curto de verdade", p -> { fresh(p, 4.3); StyleService.attack(p, false); });
        then(8, "nao alcanca longe", p -> { lost(p, 0, "golpe a 4,3 blocos"); fresh(p, 2); StyleService.attack(p, false); });
        then(8, "apanhar custa um eco", p -> {
            require(NunchakuSkills.peek(p).echoes() == 1, "um eco guardado");
            health = p.getHealth();
            p.hurt(p.damageSources().magic(), 2);
            require(p.getHealth() < health && NunchakuSkills.peek(p).echoes() == 0, "o dano tira o eco");
            p.setHealth(p.getMaxHealth());
        });

        then(20, "tecla 1 segurada", p -> { fresh(p, 1.9); press(p, MILL); });
        then(6 * MILL_STEP - 1, "soltar", p -> {
            require(NunchakuSkills.peek(p).action() == MILL, "devia continuar girando");
            NunchakuSkills.input(p, -MILL);
        });
        then(4, "tecla 1 acertou", p -> {
            lost(p, MILL_POWER * 6, "tecla 1, seis quartos");
            require(NunchakuSkills.peek(p).action() == MILL_END, "devia parar de girar");
            require(SantoryuSkills.energy(p) < SantoryuSkills.MAX_ENERGY, "girar gasta energia");
        });
        then(20, "flecha no moinho", p -> {
            fresh(p, 9);
            press(p, MILL);
            var arrow = new net.minecraft.world.entity.projectile.Arrow(p.level(), BASE.x, BASE.y + 1.4, BASE.z + 9, new ItemStack(net.minecraft.world.item.Items.ARROW), null);
            arrow.setOwner(other);
            arrow.setDeltaMovement(0, 0, -1.1);
            p.level().addFreshEntity(arrow);
            health = p.getHealth();
        });
        then(24, "a flecha volta", p -> {
            require(p.getHealth() == health, "a flecha passou pelo giro");
            var arrows = p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.projectile.Arrow.class, p.getBoundingBox().inflate(40));
            require(target.getHealth() < 500 || arrows.stream().anyMatch(a -> a.getOwner() == p), "a flecha nao mudou de dono");
            arrows.forEach(net.minecraft.world.entity.Entity::discard);
            NunchakuSkills.input(p, -MILL);
        });
        then(20, "tecla 2", p -> { fresh(p, 2.4); press(p, CYCLONE); });
        then(16, "gira em volta", p -> {
            require(target.position().subtract(BASE).horizontalDistance() < 3.4, "devia girar perto: " + target.position().subtract(BASE));
            require(other.getHealth() == 500, "so quem entrou");
        });
        then(CYCLONE_OUT[0] - 10, "tecla 2 acertou", p -> lost(p, CYCLONE_AT.length * CYCLONE_POWER + CYCLONE_END, "tecla 2"));
        then(20, "tecla 3", p -> { fresh(p, 2.4); press(p, STOMP); });
        then(STOMP_AT + 9, "tecla 3 acertou", p -> lost(p, STRIKE_POWER[0] + STOMP_POWER[0], "tecla 3"));
        then(20, "tecla 3, so o anel", p -> { fresh(p, 4.6); press(p, STOMP); });
        then(STOMP_AT + 9, "o anel chega em quem esta no chao", p -> lost(p, STOMP_POWER[0], "anel a 4,6 blocos"));
        then(20, "tecla 3, pulando o anel", p -> { fresh(p, 4.6); target.setPos(BASE.add(0, 1.2, 4.6)); press(p, STOMP); });
        then(STOMP_AT + 9, "quem esta no ar escapa", p -> lost(p, 0, "anel com o alvo no ar"));

        then(20, "tecla 4", p -> { fresh(p, 2); press(p, LEAP); });
        then(RISE + 6, "parou no ar", p -> {
            height = p.getY();
            require(height > BASE.y + 1 && height < BASE.y + 3.5, "altura " + (height - BASE.y));
        });
        then(70, "nem sobe nem desce", p -> {
            require(Math.abs(p.getY() - height) < .35, "a altura mudou " + (p.getY() - height));
            StyleService.attack(p, false);
        });
        then(24, "mergulho", p -> {
            require(p.onGround() && p.getHealth() == p.getMaxHealth(), "sem dano de queda");
            require(target.getHealth() < 500, "o mergulho acerta");
            require(!NunchakuSkills.busy(p) || NunchakuSkills.peek(p).action() == DIVE_LAND, "o voo acabou");
        });
        // O voo dura enquanto o jogador quiser, e a barra desce 10 por segundo de verdade. Servidor comum expulsa quem "flutua" 4 s: aqui tambem.
        then(30, "voo longo", p -> {
            fresh(p, 6);
            p.getServer().setFlightAllowed(false);
            press(p, LEAP);
        });
        then(200, "dez segundos no ar", p -> {
            int spent = SantoryuSkills.MAX_ENERGY - SantoryuSkills.energy(p);
            System.out.println("[QA] nunchaku voo de 10 s gastou " + spent);
            require(NunchakuSkills.peek(p).action() == LEAP && p.getY() > BASE.y + 1, "devia continuar no ar");
            require(Math.abs(spent - 10 * HOVER_COST) <= 2, "10 s de voo gastaram " + spent);
        });
        then(100, "quinze segundos, e ele decide parar", p -> {
            require(NunchakuSkills.peek(p).action() == LEAP, "devia continuar no ar ate ele parar");
            health = p.getHealth();
            NunchakuSkills.input(p, LEAP);
            require(NunchakuSkills.peek(p).action() == 0, "a tecla 4 para o voo");
        });
        then(30, "desceu inteiro", p -> {
            require(p.onGround() && p.getHealth() >= health, "a descida machucou");
            fresh(p, 6);
            SantoryuSkills.spendEnergy(p, SantoryuSkills.energy(p) - 2 * HOVER_COST);
            press(p, LEAP);
        });
        then(36, "ainda tem energia", p -> require(NunchakuSkills.peek(p).action() == LEAP, "caiu com " + SantoryuSkills.energy(p) + " de energia"));
        then(12, "a energia acabou e ele desce", p -> {
            require(NunchakuSkills.peek(p).action() != LEAP && SantoryuSkills.energy(p) <= 2, "voou sem energia");
        });
        then(30, "sem dano de queda", p -> {
            require(p.onGround() && p.getHealth() >= health, "a descida sem energia machucou");
            p.getServer().setFlightAllowed(true);
        });
        // Quem aperta 4 duas vezes seguidas quer descer logo: o segundo aperto espera a subida acabar.
        then(10, "tecla 4 em seguida", p -> { fresh(p, 6); press(p, LEAP); });
        then(3, "aperta de novo na subida", p -> NunchakuSkills.input(p, LEAP));
        then(8, "desce assim que pode", p -> require(NunchakuSkills.peek(p).action() == 0, "o segundo aperto se perdeu"));
        // Combo: a segunda skill entra logo depois da primeira e vale um pouco menos.
        then(30, "emendar 3 com 2", p -> { fresh(p, 2); press(p, STOMP); });
        then(STOMP_AT + 7, "3 virou 2", p -> press(p, CYCLONE));
        then(CYCLONE_OUT[0] + 4, "3 e 2", p -> lost(p, STRIKE_POWER[0] + STOMP_POWER[0] + (CYCLONE_AT.length * CYCLONE_POWER + CYCLONE_END) * chainShare(1), "tecla 3 e tecla 2"));

        then(30, "despertar", p -> { fresh(p, 3); SantoryuSkills.debugFillAwakening(p); StyleService.toggle(p, StyleMode.AWAKENED); });
        then(Nunchaku.duration(StyleService.AWAKENING, StyleMode.AWAKENED) + 6, "tecla 1 desperta de longe", p -> { active(p, StyleMode.AWAKENED); fresh(p, 6); press(p, MILL); });
        then(3 * MILL_STEP, "soltar", p -> NunchakuSkills.input(p, -MILL));
        then(20, "o corte circular voa", p -> require(target.getHealth() < 500, "o disco nao chegou"));
        then(20, "tecla 2 desperta", p -> { fresh(p, 4.6); press(p, CYCLONE); });
        then(DRAG_AT[2] + 1, "puxou para o centro", p -> require(target.position().subtract(BASE).horizontalDistance() < 2.4, "devia estar perto do centro: " + target.position().subtract(BASE)));
        then(CYCLONE_OUT[1] - DRAG_AT[2] + 3, "tecla 2 desperta acertou", p -> lost(p, DRAG_AT.length * DRAG_POWER + DRAG_END, "tecla 2 desperta"));
        then(20, "tecla 3 desperta", p -> { fresh(p, 3.8); press(p, STOMP); });
        then(FOOT_AT + 4, "tecla 3 desperta acertou", p -> lost(p, STRIKE_POWER[1] + STOMP_POWER[1] + ECHO_STOMPS.length * ECHO_STOMP_POWER + FOOT_POWER, "tecla 3 desperta"));
        then(30, "tecla 5", p -> { fresh(p, 4); press(p, WORM); });
        then(CLIMB_AT, "a minhoca leva", p -> {
            far = target.position().subtract(BASE).horizontalDistance();
            require(far > 9, "devia ter levado o alvo: " + far);
        });
        then(CRASH_AT - CLIMB_AT + 3, "tecla 5 acertou", p -> lost(p, BITE_POWER + CHOMP_AT.length * CHOMP_POWER + CRASH_POWER, "tecla 5"));
        then(30, "tecla 5, saindo do portal", p -> { fresh(p, 4); press(p, WORM); });
        then(PORTAL_AT + 2, "sai de cima", p -> target.setPos(BASE.add(9, 0, 4)));
        then(WORM_LIFE, "quem sai escapa", p -> lost(p, 0, "tecla 5 com o alvo fora"));
        then(10, "tecla 6", p -> { fresh(p, 6); press(p, CLONES); });
        then(VANISH_AT + 3, "sumiu e deixou clones", p -> {
            require(clones(p).size() == GHOSTS, "clones: " + clones(p).size());
            require(NunchakuSkills.peek(p).gone() > p.level().getGameTime(), "devia estar sumido");
        });
        then(60, "os clones batem fraquinho", p -> {
            double took = (500 - target.getHealth()) / power(p);
            require(took > .05 && took < 2, "dano dos clones: " + took);
            clones(p).getFirst().hurt(p.damageSources().mobAttack(target), 1);
        });
        then(2, "qualquer dano desfaz", p -> {
            require(clones(p).size() == GHOSTS - 1, "devia sumir com um golpe");
            require(NunchakuSkills.peek(p).echoes() == 1, "quem cai na mentira da um eco");
        });
        then(GHOST_LIFE, "os clones acabam", p -> require(clones(p).isEmpty(), "clone eterno"));
        then(10, "tecla 7", p -> { fresh(p, 4); press(p, LINK); });
        then(LINK_CRASH - 2, "as voltas", p -> lost(p, LINK_SWEEP.length * SWEEP_POWER, "tecla 7 antes do tombo"));
        then(6, "tecla 7 acertou", p -> lost(p, LINK_SWEEP.length * SWEEP_POWER + LINK_POWER, "tecla 7"));

        then(40, "tirar a arma", p -> { fresh(p, 3); press(p, CLONES); });
        then(VANISH_AT + 2, "com clones soltos", p -> StyleWeapons.of(p).setItem(0, ItemStack.EMPTY));
        then(8, "sem arma, sem estilo", p -> {
            require(!NunchakuSkills.busy(p), "a skill continua sem a arma");
            require(clones(p).isEmpty(), "sobrou clone");
            require(StyleService.current(p) == null || StyleService.current(p).style() != StyleId.NUNCHAKU || StyleService.current(p).phase().equals("OFF"), "ainda no estilo: " + StyleService.current(p));
        });
    }
}
