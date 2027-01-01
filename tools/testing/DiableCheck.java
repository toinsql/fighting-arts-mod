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
import static fightingarts.Diable.*;

/**
 * Joga o estilo sozinho e confere custo, dano e modos. Rodar: [fixtures:DiableCheck] na mensagem do commit ou
 * gradlew :runQa -Pfixture=DiableCheck. Os numeros vem de Diable.java: se voce mudar a tabela, o teste acompanha.
 * then(espera, "nome", acao): espera em ticks, depois roda a acao.
 */
final class DiableCheck {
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
        if (!ok) throw new AssertionError("FA-DIABLE FAIL " + what);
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
        DiableSkills.reset(p);
        SantoryuSkills.debugReset(p);
        p.removeAllEffects();
        p.setHealth(p.getMaxHealth());
        if (target != null) target.discard();
        if (other != null) other.discard();
        target = cow(p, 0, distance);
        other = cow(p, 11, distance);
    }

    private static double power(ServerPlayer p) { return Diable.power(p); }

    /** O alvo perdeu exatamente isto, em vezes o dano de um chute. */
    private static void lost(ServerPlayer p, double swords, String what) {
        double took = (500 - target.getHealth()) / power(p);
        System.out.println(String.format(java.util.Locale.ROOT, "[QA] diable %s: %.2f chutes, %.1f de dano", what, took, took * power(p)));
        require(Math.abs(took - swords) < .02, what + ": esperava " + swords + " e deu " + took);
    }

    private static void press(ServerPlayer p, int key) {
        int before = SantoryuSkills.energy(p);
        DiableSkills.input(p, key);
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
            require(Diable.weapon(Diable.sample()), "sample() precisa passar em weapon()");
            require(new StyleWeaponSlot(p, 0).mayPlace(Diable.sample()), "a arma entra no primeiro encaixe");
            StyleWeapons.of(p).setItem(0, Diable.sample());
            require(StyleService.hasKit(p) && StyleService.equippedStyle(p) == StyleId.DIABLE, "a arma abre o estilo, mas abriu " + StyleService.equippedStyle(p));
            actor = p;
            left = 40;
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (actor == null || !ready || done) return;
            actor = e.getServer().getPlayerList().getPlayer(actor.getUUID());
            if (actor == null || --left > 0) return;
            Step step = STEPS.get(at);
            System.out.println("[QA] diable " + step.name);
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
                System.out.println("FA-REVIEW PASS Diable " + STEPS.size() + " steps");
                MC.stop();
            }
        });
    }

    private static void active(ServerPlayer p, StyleMode mode) {
        var s = StyleService.current(p);
        require(s != null && s.style() == StyleId.DIABLE && s.mode() == mode && s.phase().equals("ACTIVE"), "devia estar ativo em " + mode + ": " + s);
    }

    private static double mouton(int a) { return 2 * MOUTON_JAB[a] + (a == 0 ? MOUTON_POWER : SLASH_POWER); }

    private static double hachis(int a) { return HACHIS_KICKS[a] * HACHIS_POWER[a] + HACHIS_LAST[a]; }

    private static int energy, height;

    private static void script() {
        then(1, "simples", p -> StyleService.toggle(p, StyleMode.SIMPLE));
        then(40, "simples so tem o Sky Walk", p -> {
            active(p, StyleMode.SIMPLE);
            fresh(p, 2.2);
            DiableSkills.input(p, CONCASSE);
            require(!DiableSkills.busy(p), "skill comum aberta no simples");
        });
        then(5, "comum", p -> StyleService.toggle(p, StyleMode.COMMON));
        then(70, "chute 1", p -> { active(p, StyleMode.COMMON); fresh(p, 2.2); StyleService.attack(p, false); });
        then(RECOVERY[1] + 1, "chute 2", p -> { lost(p, BLOW_POWER[1], "chute 1"); StyleService.attack(p, false); });
        then(RECOVERY[2] + 1, "chute 3", p -> StyleService.attack(p, false));
        then(12, "combo inteiro", p -> { lost(p, BLOW_POWER[1] + BLOW_POWER[2] + BLOW_POWER[3], "combo"); require(DiableSkills.doneness(p, target) == 0, "sem fogo nao cozinha"); });

        then(30, "tecla 1", p -> { fresh(p, 6); press(p, MOUTON); });
        then(TICKS[1][0] - 1, "tecla 1 acertou", p -> { lost(p, mouton(0), "tecla 1"); require(p.getZ() > BASE.z + 2.5, "ele arranca ate o alvo"); });
        then(10, "tecla 2", p -> { fresh(p, 4); press(p, CONCASSE); });
        then(CONCASSE_DOWN[0] - 3, "tecla 2 no alto", p -> { lost(p, 0, "tecla 2 cedo demais"); require(p.getY() > BASE.y + 1.8, "altura do Concasse " + (p.getY() - BASE.y)); });
        then(16, "tecla 2 acertou", p -> { lost(p, CONCASSE_POWER[0], "tecla 2"); require(other.getHealth() == 500, "so perto do calcanhar"); require(p.getHealth() == p.getMaxHealth(), "sem dano de queda"); });
        then(20, "tecla 3", p -> { fresh(p, 2.4); press(p, HACHIS); });
        then(HACHIS_END[0] + 2, "tecla 3 acertou", p -> lost(p, hachis(0), "tecla 3"));

        then(30, "salto", p -> { fresh(p, 9); p.setXRot(-20); press(p, LEAP); });
        then(8, "chute no ar 1", p -> { energy = SantoryuSkills.energy(p); height = (int) (p.getY() * 100); p.setXRot(-60); DiableSkills.input(p, LEAP); require(DiableSkills.peek(p).combo() == 1, "pisou no ar"); });
        then(2, "cedo demais", p -> { DiableSkills.input(p, LEAP); require(DiableSkills.peek(p).combo() == 1, "um chute no ar de cada vez"); });
        for (int i = 2; i <= SKY[1]; i++) {
            int n = i;
            then(5, "chute no ar " + n, p -> { DiableSkills.input(p, LEAP); require(DiableSkills.peek(p).combo() == n, "chute no ar " + n + ": " + DiableSkills.peek(p).combo()); });
        }
        then(5, "acabaram os chutes", p -> {
            DiableSkills.input(p, LEAP);
            require(DiableSkills.peek(p).combo() == SKY[1], "limite de chutes no ar");
            require(energy - SantoryuSkills.energy(p) <= 3 * SKY[1], "gastou " + (energy - SantoryuSkills.energy(p)));
            require(p.getY() * 100 > height + 400, "subiu " + (p.getY() - height / 100.0));
            target.setPos(p.getX(), BASE.y, p.getZ() + 1);
            p.setXRot(60);
            StyleService.attack(p, false);
            require(DiableSkills.peek(p).action() == DIVE, "o clique mergulha");
        });
        then(30, "pousou", p -> {
            lost(p, DIVE_POWER + DIVE_SKY * 4, "mergulho do alto");
            require(p.onGround() && p.getHealth() == p.getMaxHealth(), "sem dano de queda");
            require(!DiableSkills.busy(p), "o salto acabou");
        });
        // Combo: a segunda skill entra logo depois da primeira e vale um pouco menos.
        then(20, "emendar 3 com 2", p -> { fresh(p, 2.4); press(p, HACHIS); });
        then(HACHIS_END[0] + 4, "3 virou 2", p -> press(p, CONCASSE));
        then(28, "3 e 2", p -> lost(p, hachis(0) + CONCASSE_POWER[0] * chainShare(1), "tecla 3 e tecla 2"));
        then(20, "errar trava", p -> { fresh(p, 5); target.setPos(BASE.add(-9, 0, 5)); press(p, HACHIS); });
        then(HACHIS_END[0] + 4, "quem erra espera", p -> { DiableSkills.input(p, MOUTON); require(DiableSkills.peek(p).action() == HACHIS, "errou e ja trocou de skill"); });
        then(40, "parede", p -> {
            fresh(p, 4);
            for (var b : BlockPos.betweenClosed(BlockPos.containing(BASE.add(-3, 0, 1.6)), BlockPos.containing(BASE.add(3, 3, 1.6)))) p.level().setBlockAndUpdate(b, Blocks.STONE.defaultBlockState());
            press(p, MOUTON);
        });
        then(TICKS[1][0], "a parede protege", p -> {
            lost(p, 0, "atras da parede");
            for (var b : BlockPos.betweenClosed(BlockPos.containing(BASE.add(-3, 0, 1.6)), BlockPos.containing(BASE.add(3, 3, 1.6)))) p.level().setBlockAndUpdate(b, Blocks.AIR.defaultBlockState());
        });

        then(30, "despertar", p -> { fresh(p, 3); SantoryuSkills.debugFillAwakening(p); StyleService.toggle(p, StyleMode.AWAKENED); });
        then(Diable.duration(StyleService.AWAKENING, StyleMode.AWAKENED) + 6, "tecla 1 desperta", p -> { active(p, StyleMode.AWAKENED); fresh(p, 5); press(p, MOUTON); });
        then(34, "tecla 1 desperta acertou", p -> { lost(p, mouton(1), "tecla 1 desperta"); require(DiableSkills.doneness(p, target) == 2, "ponto da carne " + DiableSkills.doneness(p, target)); });
        then(10, "tecla 2 desperta", p -> { fresh(p, 4); press(p, CONCASSE); });
        then(CONCASSE_DOWN[1] + 12 + EMBERS * EMBER_STEP, "tecla 2 desperta acertou", p -> lost(p, CONCASSE_POWER[1] + EMBERS * EMBER_POWER, "tecla 2 desperta"));
        then(20, "tecla 3 desperta", p -> { fresh(p, 4.6); press(p, HACHIS); });
        then(HACHIS_END[1] + 2, "tecla 3 desperta acertou", p -> { lost(p, hachis(1), "tecla 3 desperta"); require(DiableSkills.doneness(p, target) == WELL_DONE, "a barragem cozinha ate o ponto: " + DiableSkills.doneness(p, target)); });
        then(3, "3 virou 1", p -> press(p, MOUTON));
        then(36, "3 e 1 serve", p -> { double took = (500 - target.getHealth()) / power(p); System.out.println("[QA] diable 3 e 1: " + took); require(took > hachis(1) + mouton(1) * chainShare(1), "o Flambage Shot serve: " + took); });
        // O tornado deixa o alvo bem passado, e o fim dele serve.
        then(20, "tecla 5", p -> { fresh(p, 2.4); press(p, PARTY); });
        then(PARTY_END + 3, "tecla 5 acertou e serviu", p -> { lost(p, PARTY_KICKS * PARTY_POWER + PARTY_LAST + BIEN_CUIT, "tecla 5"); require(DiableSkills.doneness(p, target) == 0, "servido recomeca do cru"); });
        then(30, "tecla 6", p -> { fresh(p, 4); press(p, WHEEL); });
        then(8, "a pedalada leva junto", p -> { if (target.getHealth() < 500) target.setPos(p.getX(), p.getY(), p.getZ() + 1.6); });
        for (int i = 0; i < GRILL_AT - 8; i++) then(1, "colado " + i, p -> target.setPos(p.getX(), p.getY(), p.getZ() + 1.6));
        then(3, "tecla 6 acertou", p -> { double took = (500 - target.getHealth()) / power(p); require(took > GRILL_POWER + 3 * WHEEL_POWER && took <= GRILL_POWER + WHEEL_KICKS * WHEEL_POWER + .02, "tecla 6 deu " + took); System.out.println("[QA] diable tecla 6: " + took); });
        then(30, "tecla 7", p -> { fresh(p, 6); press(p, IFRIT); });
        then(IFRIT_OFF + 2, "sumiu", p -> {
            lost(p, 0, "tecla 7 cedo demais");
            require(DiableSkills.gone(p), "ele devia estar fora de cena");
            float before = p.getHealth();
            p.hurt(p.damageSources().mobAttack(target), 5);
            require(p.getHealth() == before, "ninguem acerta quem sumiu");
        });
        then(IFRIT_BACK - IFRIT_OFF + 4, "tecla 7 acertou", p -> { lost(p, (PASS_AT.length * PASS_POWER + BURST_POWER) * BLUE, "tecla 7"); require(!DiableSkills.gone(p), "ele voltou"); });
        then(70, "o fogo azul dura", p -> { require(DiableSkills.peek(p).blueUntil() > p.level().getGameTime(), "fogo azul"); });
        // Hell Memories: com pouca vida o corpo pega fogo, bate mais forte, e o primeiro golpe pesado vira bola de fogo.
        then(5, "35% da vida", p -> { fresh(p, 2.2); p.getFoodData().setFoodLevel(10); p.setHealth(7); });
        then(4, "ainda apagado", p -> { require(DiableSkills.peek(p).hell() == 0, "acendeu cedo demais"); p.setHealth(6); });
        then(4, "30% acende", p -> { require(DiableSkills.peek(p).hell() != 0, "devia estar em chamas com " + p.getHealth()); press(p, HACHIS); });
        then(HACHIS_END[1] + 2, "Hell Memories", p -> {
            lost(p, hachis(1) * HELL + HELL_KICK, "barragem em chamas com Hell Memories");
            require(target.isOnFire(), "o alvo pega fogo");
            require(DiableSkills.peek(p).hellReady() > p.level().getGameTime() + HELL_TICKS - 60, "o golpe recarrega");
        });
        then(205, "de novo, recarregando", p -> { target.discard(); target = cow(p, 0, 2.2); p.setHealth(6); });
        then(4, "segunda barragem", p -> press(p, HACHIS));
        then(HACHIS_END[1] + 2, "sem o golpe, so o dano a mais", p -> { lost(p, hachis(1) * HELL, "barragem em chamas"); require(!target.isOnFire(), "a recarga vale"); p.setHealth(8.5f); });
        then(4, "40% segue aceso", p -> { require(DiableSkills.peek(p).hell() != 0, "apagou cedo demais"); p.setHealth(9.5f); });
        then(4, "curado apaga", p -> { require(DiableSkills.peek(p).hell() == 0, "devia apagar curado"); p.setHealth(5); });
        then(HELL_WAIT + 4, "acende de novo", p -> { require(DiableSkills.peek(p).hell() != 0, "devia voltar a queimar"); for (var b : BlockPos.betweenClosed(BlockPos.containing(p.position().add(-1, 0, -1)), BlockPos.containing(p.position().add(1, 0, 1)))) p.level().setBlockAndUpdate(b, Blocks.WATER.defaultBlockState()); });
        then(5, "a agua apaga", p -> {
            require(p.isInWater() && DiableSkills.peek(p).hell() == 0, "a agua devia apagar");
            for (var b : BlockPos.betweenClosed(BlockPos.containing(p.position().add(-6, 0, -6)), BlockPos.containing(p.position().add(6, 1, 6)))) p.level().setBlockAndUpdate(b, Blocks.AIR.defaultBlockState());
            p.getFoodData().setFoodLevel(20);
        });
        // A fraqueza: na agua o fogo apaga um pouco e nao cozinha.
        then(5, "agua", p -> { fresh(p, 2.2); for (var b : BlockPos.betweenClosed(BlockPos.containing(BASE.add(-1, 0, -1)), BlockPos.containing(BASE.add(1, 0, 1)))) p.level().setBlockAndUpdate(b, Blocks.WATER.defaultBlockState()); });
        then(12, "chute na agua", p -> { require(p.isInWater(), "na agua"); StyleService.attack(p, false); });
        then(7, "fogo molhado", p -> {
            double took = (500 - target.getHealth()) / power(p);
            require(took > 0 && took <= BLOW_POWER[3] * WET + .01 && (Math.abs(took - BLOW_POWER[1] * WET) < .02 || Math.abs(took - BLOW_POWER[2] * WET) < .02 || Math.abs(took - BLOW_POWER[3] * WET) < .02), "na agua deu " + took);
            require(DiableSkills.doneness(p, target) == 0, "molhado nao cozinha");
            for (var b : BlockPos.betweenClosed(BlockPos.containing(BASE.add(-6, 0, -6)), BlockPos.containing(BASE.add(6, 1, 6)))) p.level().setBlockAndUpdate(b, Blocks.AIR.defaultBlockState());
        });

        then(30, "tirar a arma", p -> { fresh(p, 3); press(p, MOUTON); StyleWeapons.of(p).setItem(0, ItemStack.EMPTY); });
        then(8, "sem arma, sem estilo", p -> {
            require(!DiableSkills.busy(p), "a skill continua sem a arma");
            require(StyleService.current(p) == null || StyleService.current(p).style() != StyleId.DIABLE || StyleService.current(p).phase().equals("OFF"), "ainda no estilo: " + StyleService.current(p));
        });
    }
}
