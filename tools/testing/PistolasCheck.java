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
import static fightingarts.Pistolas.*;

/**
 * Joga o estilo sozinho e confere custo, dano e modos. Rodar: [fixtures:PistolasCheck] na mensagem do commit ou
 * gradlew :runQa -Pfixture=PistolasCheck. Os numeros vem de Pistolas.java: se voce mudar a tabela, o teste acompanha.
 * then(espera, "nome", acao): espera em ticks, depois roda a acao.
 */
final class PistolasCheck {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Vec3 BASE = new Vec3(411.5, 105, -290.5);
    private record Step(int after, String name, java.util.function.Predicate<ServerPlayer> once, Consumer<ServerPlayer> act) {}
    private static final List<Step> STEPS = new ArrayList<>();
    private static volatile boolean ready, done;
    private static boolean reported;
    private static ServerPlayer actor;
    private static int at, left, step;
    private static Mob target, other;

    private static void then(int wait, String name, Consumer<ServerPlayer> act) { STEPS.add(new Step(wait, name, p -> true, act)); }

    /** Espera acontecer, ate 60 ticks a mais: no Floodborn a maquina do teste demora para andar. */
    private static void once(int wait, String name, java.util.function.Predicate<ServerPlayer> when, Consumer<ServerPlayer> act) { STEPS.add(new Step(wait, name, when, act)); }

    private static void require(boolean ok, String what) {
        if (!ok) throw new AssertionError("FA-PISTOLAS FAIL " + what);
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
        PistolasSkills.reset(p);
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
        System.out.println(String.format(java.util.Locale.ROOT, "[QA] pistolas %s: %.2f armas, %.1f de dano", what, took, took * power(p)));
        require(Math.abs(took - swords) < .02, what + ": esperava " + swords + " e deu " + took);
    }

    private static void press(ServerPlayer p, int key) {
        int before = SantoryuSkills.energy(p);
        PistolasSkills.input(p, key);
        require(before - SantoryuSkills.energy(p) == move(key).energy(), "custo da tecla " + key + ": " + (before - SantoryuSkills.energy(p)));
    }

    static void install() {
        script();
        FixtureCommands.prepareAfterClearingKit(p -> {
            p.setGameMode(GameType.SURVIVAL);
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            for (var b : BlockPos.betweenClosed(396, 104, -310, 428, 122, -248))
                p.level().setBlockAndUpdate(b, b.getY() == 104 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
            p.connection.teleport(BASE.x, BASE.y, BASE.z, 0, 0);
            require(Pistolas.weapon(Pistolas.sample()), "sample() precisa passar em weapon()");
            require(new StyleWeaponSlot(p, 0).mayPlace(Pistolas.sample()), "a arma entra no primeiro encaixe");
            StyleWeapons.of(p).setItem(0, Pistolas.sample());
            require(StyleService.hasKit(p) && StyleService.equippedStyle(p) == StyleId.PISTOLAS, "a arma abre o estilo, mas abriu " + StyleService.equippedStyle(p));
            actor = p;
            left = 40;
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (actor == null || !ready || done) return;
            actor = e.getServer().getPlayerList().getPlayer(actor.getUUID());
            if (actor == null || --left > 0) return;
            Step step = STEPS.get(at);
            if (left > -60 && !step.once.test(actor)) return;
            System.out.println("[QA] pistolas " + step.name);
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
                System.out.println("FA-REVIEW PASS Pistolas " + STEPS.size() + " steps");
                MC.stop();
            }
        });
    }

    private static void active(ServerPlayer p, StyleMode mode) {
        var s = StyleService.current(p);
        require(s != null && s.style() == StyleId.PISTOLAS && s.mode() == mode && s.phase().equals("ACTIVE"), "devia estar ativo em " + mode + ": " + s);
    }

    private static int[] rounds(ServerPlayer p) { return PistolasSkills.peek(p).rounds(); }

    private static void click(ServerPlayer p) { StyleService.attack(p, false); }

    private static double sum(double[] all) { return java.util.Arrays.stream(all).sum(); }

    private static void script() {
        then(1, "simples", p -> StyleService.toggle(p, StyleMode.SIMPLE));
        then(40, "simples so tem o coice", p -> {
            active(p, StyleMode.SIMPLE);
            fresh(p, 5);
            PistolasSkills.input(p, SHOT);
            require(!PistolasSkills.busy(p), "skill comum aberta no simples");
        });
        then(5, "comum", p -> StyleService.toggle(p, StyleMode.COMMON));
        // Os tres cliques e o tambor
        then(90, "clique 1", p -> { active(p, StyleMode.COMMON); fresh(p, 6); click(p); });
        then(RECOVERY[1] + 1, "clique 2", p -> { lost(p, BLOW_POWER[1], "clique 1"); require(rounds(p)[0] == 5 && rounds(p)[1] == 6, "so a direita gastou"); click(p); });
        then(RECOVERY[2] + 1, "clique 3", p -> { require(rounds(p)[1] == 5, "a esquerda gastou"); click(p); });
        then(8, "combo inteiro", p -> { lost(p, sum(BLOW_POWER), "combo"); require(rounds(p)[0] == 4 && rounds(p)[1] == 4, "duas balas de cada: " + java.util.Arrays.toString(rounds(p))); });
        then(20, "longe", p -> { fresh(p, 24); click(p); });
        then(8, "longe vale menos", p -> lost(p, BLOW_POWER[1] * reach(target.getBoundingBox().getCenter().distanceTo(p.getEyePosition()) - target.getBbWidth() / 2), "clique de longe"));
        then(20, "colado", p -> { fresh(p, 1.6); click(p); });
        then(8, "colado e coronhada", p -> lost(p, BLOW_POWER[1] * WHIP, "clique colado"));
        then(20, "parede", p -> { fresh(p, 8); wall(p, true); click(p); });
        then(8, "a parede segura a bala", p -> { lost(p, 0, "atras da parede"); wall(p, false); });
        // Recarga sozinha, no ritmo e fora dele
        then(20, "recarregar", p -> { fresh(p, 6); click(p); });
        then(12, "tecla de recarga", p -> { PistolasSkills.input(p, RELOAD); require(PistolasSkills.peek(p).action() == RELOAD, "recarregando"); });
        then(LOADED_AT + 2, "tambor cheio", p -> { require(rounds(p)[0] == ROUNDS && rounds(p)[1] == ROUNDS && rounds(p)[2] == 0, "encheu sem Presa"); fresh(p, 6); click(p); });
        then(12, "recarregar no ritmo", p -> PistolasSkills.input(p, RELOAD));
        then(GLINT[0][0] + 2, "clique no brilho", p -> click(p));
        then(1, "Presa carregada", p -> { require(PistolasSkills.peek(p).action() == PERFECT && rounds(p)[2] == FANGS[0], "no ritmo: " + PistolasSkills.peek(p)); other.setPos(target.position().add(4, 0, 0)); target.setHealth(500); click(p); step = PistolasSkills.peek(p).combo(); });
        then(8, "Presa pula para o outro", p -> {
            lost(p, BLOW_POWER[step] * FANG, "Presa");
            double took = (500 - other.getHealth()) / power(p);
            require(Math.abs(took - BLOW_POWER[step] * FANG * FANG_BOUNCE) < .02, "o pulo deu " + took);
        });
        then(20, "errar o ritmo", p -> { fresh(p, 6); click(p); });
        then(12, "recarga outra vez", p -> PistolasSkills.input(p, RELOAD));
        then(DEAF + 1, "clique cedo", p -> click(p));
        then(6, "clique no brilho depois de errar", p -> { require(PistolasSkills.peek(p).combo() == 1, "errou"); click(p); require(PistolasSkills.peek(p).action() == RELOAD, "quem errou espera"); });
        then(20, "esvaziar", p -> { fresh(p, 6); click(p); });
        for (int i = 1; i < 9; i++) then(RECOVERY[3] + 1, "esvaziar " + i, p -> click(p));
        then(RECOVERY[3] + 3, "vazio recarrega sozinho", p -> require(PistolasSkills.peek(p).action() == RELOAD, "recarga sozinha: " + PistolasSkills.peek(p)));

        then(40, "tecla 1", p -> { fresh(p, 9); press(p, SHOT); });
        then(SHOT_AT - 2, "tecla 1 ainda junta", p -> lost(p, 0, "tecla 1 cedo demais"));
        then(6, "tecla 1 acertou", p -> { lost(p, SHOT_POWER, "tecla 1"); require(other.getHealth() == 500, "so a linha"); });
        then(20, "tecla 2", p -> { fresh(p, 2.9); press(p, RICOCHET); });
        then(17, "tecla 2 marcou", p -> {
            lost(p, FAN_POWER[0] * FAN_MAX, "tecla 2, leque");
            int before = SantoryuSkills.energy(p);
            PistolasSkills.input(p, RICOCHET);
            require(SantoryuSkills.energy(p) == before && PistolasSkills.peek(p).action() == ANSWER, "o segundo aperto e de graca");
        });
        then(ANSWER_AT + 8, "tecla 2 respondeu", p -> lost(p, FAN_POWER[0] * FAN_MAX + ANSWER_POWER * 1.5, "tecla 2 inteira em um alvo"));
        then(20, "tecla 3", p -> { fresh(p, 5); target.setNoGravity(true); press(p, UZI); });
        then(30, "soltar a tecla 3", p -> { require(500 - target.getHealth() > power(p) * UZI_POWER[0] * 8, "a rajada acerta"); PistolasSkills.input(p, RELEASE); });
        then(3, "parou", p -> require(PistolasSkills.peek(p).action() == COOL || PistolasSkills.peek(p).action() == 0, "soltou e parou: " + PistolasSkills.peek(p)));
        then(30, "tecla 3 ate o fim", p -> { fresh(p, 5); press(p, UZI); });
        then(TICKS[UZI][0] + 2, "rajada inteira", p -> {
            double took = (500 - target.getHealth()) / power(p);
            System.out.println("[QA] pistolas tecla 3 inteira: " + took);
            require(took > 1.8 && took <= 29 * UZI_POWER[0] + .05, "rajada inteira: " + took);
        });
        then(30, "coice", p -> { fresh(p, 4); rounds(p); click(p); });
        then(10, "tecla 4", p -> press(p, RECOIL));
        once(5, "foi para tras", p -> p.getZ() < BASE.z - .8 && p.getY() > BASE.y + .6, p -> { lost(p, BLOW_POWER[1] + RECOIL_POWER, "tecla 4"); require(p.getZ() < BASE.z - .8 && p.getY() > BASE.y + .6, "voou para o outro lado: " + p.position().subtract(BASE)); require(rounds(p)[0] == ROUNDS, "carregou duas"); });
        then(4, "coice no ar", p -> { int e = SantoryuSkills.energy(p); PistolasSkills.input(p, RECOIL); require(SantoryuSkills.energy(p) == e && PistolasSkills.peek(p).combo() == 2, "o segundo e de graca: " + PistolasSkills.peek(p)); });
        once(60, "pousou", p -> p.onGround() && !PistolasSkills.busy(p), p -> { require(p.onGround() && p.getHealth() == p.getMaxHealth(), "sem dano de queda"); require(!PistolasSkills.busy(p), "o coice acabou"); });
        // Combo: a segunda skill entra logo depois da primeira e vale um pouco menos.
        then(20, "emendar 4 com 1", p -> { fresh(p, 4); press(p, RECOIL); });
        then(8, "4 virou 1 no ar", p -> { target.setPos(p.position().add(0, 0, 6)); target.setNoGravity(true); press(p, SHOT); });
        then(SHOT_AT + 2, "4 e 1", p -> { double took = (500 - target.getHealth()) / power(p); require(took > RECOIL_POWER, "o tiro no ar acertou: " + took); });
        then(30, "combo 2, 2, 1", p -> { fresh(p, 2.9); press(p, RICOCHET); });
        then(17, "a resposta no combo", p -> PistolasSkills.input(p, RICOCHET));
        then(ANSWER_AT + 5, "o tiro duplo fecha", p -> { target.setPos(BASE.add(0, 0, 2.9)); press(p, SHOT); require(PistolasSkills.peek(p).action() == SHOT, "a resposta abre para a tecla 1: " + PistolasSkills.peek(p)); });
        then(SHOT_AT + 4, "2, 2, 1", p -> { double took = (500 - target.getHealth()) / power(p); System.out.println("[QA] pistolas combo 2, 2, 1: " + took); require(took > 4, "o combo inteiro acertou: " + took); });
        then(30, "errar trava", p -> { fresh(p, 5); target.setPos(BASE.add(-9, 0, 5)); press(p, SHOT); });
        then(SHOT_AT + 4, "quem erra espera", p -> { PistolasSkills.input(p, RICOCHET); require(PistolasSkills.peek(p).action() == SHOT, "errou e ja trocou de skill"); });

        then(30, "despertar", p -> { fresh(p, 3); SantoryuSkills.debugFillAwakening(p); StyleService.toggle(p, StyleMode.AWAKENED); });
        then(Pistolas.duration(StyleService.AWAKENING, StyleMode.AWAKENED) + 6, "tecla 1 desperta", p -> { active(p, StyleMode.AWAKENED); fresh(p, 12); press(p, SHOT); });
        then(BEAM_END + 3, "feixe inteiro", p -> lost(p, sum(BEAM_POWER) + BEAM_BLAST, "tecla 1 desperta"));
        then(30, "tecla 2 desperta", p -> { fresh(p, 5); press(p, RICOCHET); });
        then(23, "moedas no ar", p -> { System.out.println("[QA] pistolas tecla 2 desperta, leque: " + (500 - target.getHealth()) / power(p)); PistolasSkills.input(p, RICOCHET); });
        then(24, "chuva de moedas", p -> {
            double took = (500 - target.getHealth()) / power(p);
            System.out.println("[QA] pistolas tecla 2 desperta inteira: " + took);
            require(took > 2.2 && took <= FAN_POWER[1] * 4 + COIN_POWER * 6 + .05, "tecla 2 desperta: " + took);
        });
        then(30, "tecla 3 desperta", p -> { fresh(p, 5); press(p, UZI); });
        then(TICKS[UZI][1] + 12, "duas uzis e o bafo", p -> {
            double took = (500 - target.getHealth()) / power(p);
            System.out.println("[QA] pistolas tecla 3 desperta inteira: " + took);
            require(took > 3 && took <= 58 * UZI_POWER[1] + STEAM_POWER + .05, "tecla 3 desperta: " + took);
        });
        then(30, "tecla 5", p -> { fresh(p, 8); other.discard(); press(p, VIPERS); });
        then(BURST_AT - 2, "seis presas no alvo", p -> lost(p, VIPER_POWER * 6, "tecla 5, seis mordidas"));
        then(18, "seis explosoes", p -> lost(p, (VIPER_POWER + BURST_POWER) * 6, "tecla 5"));
        then(30, "tecla 6", p -> { fresh(p, 8); other.setPos(target.position().add(4, 0, 0)); press(p, BROOD); });
        then(BROOD_AT + BITE_AFTER + 3, "as cobras morderam", p -> { lost(p, BROOD_POWER + BITE_POWER, "tecla 6, tiro e mordida"); require(SantoryuSkills.stunned(target) && SantoryuSkills.stunned(other), "presos"); });
        then(20, "apertaram", p -> { lost(p, BROOD_POWER + BITE_POWER + SQUEEZE_POWER, "tecla 6"); double o = (500 - other.getHealth()) / power(p); require(Math.abs(o - BITE_POWER - SQUEEZE_POWER) < .02, "o de lado: " + o); });
        then(30, "combo 6 e 5", p -> { fresh(p, 8); other.discard(); press(p, BROOD); });
        then(BROOD_AT + 6, "6 virou 5", p -> { press(p, VIPERS); require(PistolasSkills.peek(p).action() == VIPERS, "a ninhada abre para a 5: " + PistolasSkills.peek(p)); });
        then(BURST_AT + 16, "6 e 5", p -> { double took = (500 - target.getHealth()) / power(p); System.out.println("[QA] pistolas combo 6 e 5: " + took); require(took > 8, "o combo inteiro acertou: " + took); });
        then(30, "tecla 7", p -> {
            fresh(p, 6);
            // Bicho sem IA nao anda nem empurrado, e este precisa ser carregado.
            target.setNoAi(false);
            target.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
            press(p, BOIUNA);
        });
        then(CANNON_AT - 2, "tecla 7 ainda sobe", p -> lost(p, 0, "tecla 7 cedo demais"));
        then(FLIGHT, "a Boiuna levou", p -> { lost(p, DRAG_POWER, "tecla 7, arrasto"); require(target.getZ() > BASE.z + 9, "foi carregado: " + (target.getZ() - BASE.z)); });
        then(JAWS_AT - CANNON_AT - FLIGHT + 6, "e mordeu", p -> lost(p, DRAG_POWER + JAWS_POWER, "tecla 7"));

        then(30, "tirar a arma", p -> { fresh(p, 3); press(p, VIPERS); StyleWeapons.of(p).setItem(0, ItemStack.EMPTY); });
        then(8, "sem arma, sem estilo", p -> {
            require(!PistolasSkills.busy(p), "a skill continua sem a arma");
            require(StyleService.current(p) == null || StyleService.current(p).style() != StyleId.PISTOLAS || StyleService.current(p).phase().equals("OFF"), "ainda no estilo: " + StyleService.current(p));
        });
    }

    private static void wall(ServerPlayer p, boolean up) {
        for (int x = -2; x <= 2; x++) for (int y = 0; y < 4; y++) p.level().setBlockAndUpdate(BlockPos.containing(BASE.add(x, y, 4)), up ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
    }
}
