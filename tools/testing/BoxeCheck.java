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
import static fightingarts.Boxe.*;

/**
 * Joga o estilo sozinho e confere custo, dano e modos. Rodar: [fixtures:BoxeCheck] na mensagem do commit ou
 * gradlew :runQa -Pfixture=BoxeCheck. Os numeros vem de Boxe.java: se voce mudar a tabela, o teste acompanha.
 * then(espera, "nome", acao): espera em ticks, depois roda a acao.
 */
final class BoxeCheck {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Vec3 BASE = new Vec3(411.5, 105, -290.5);
    private record Step(int after, String name, Consumer<ServerPlayer> act) {}
    private static final List<Step> STEPS = new ArrayList<>();
    private static volatile boolean ready, done;
    private static boolean reported;
    private static ServerPlayer actor;
    private static int at, left;
    private static Mob target, other;
    /** O ponto mais alto de cada um desde o fresh: quem move o jogador e o cliente, que pode estar atrasado. */
    private static double peak, lifted;

    private static void then(int wait, String name, Consumer<ServerPlayer> act) { STEPS.add(new Step(wait, name, act)); }

    private static void require(boolean ok, String what) {
        if (!ok) throw new AssertionError("FA-BOXE FAIL " + what);
    }

    private static Mob cow(ServerPlayer p, double x, double z) {
        var cow = EntityType.COW.create(p.serverLevel());
        cow.goalSelector.removeAllGoals(g -> true);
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
        BoxeSkills.reset(p);
        SantoryuSkills.debugReset(p);
        p.removeAllEffects();
        if (target != null) target.discard();
        if (other != null) other.discard();
        target = cow(p, 0, distance);
        peak = lifted = 0;
        other = cow(p, 11, distance);
    }

    private static double power(ServerPlayer p) { return SantoryuSkills.swordDamage(p, StyleWeapons.of(p).getItem(0)); }

    /** O alvo perdeu exatamente isto, em vezes o dano da arma. */
    private static void lost(ServerPlayer p, double swords, String what) {
        double took = (500 - target.getHealth()) / power(p);
        System.out.println(String.format(java.util.Locale.ROOT, "[QA] boxe %s: %.2f armas, %.1f de dano", what, took, took * power(p)));
        require(Math.abs(took - swords) < .02, what + ": esperava " + swords + " e deu " + took);
    }

    private static void press(ServerPlayer p, int key) {
        int before = SantoryuSkills.energy(p);
        BoxeSkills.input(p, key);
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
            require(Boxe.weapon(Boxe.sample()), "sample() precisa passar em weapon()");
            require(new StyleWeaponSlot(p, 0).mayPlace(Boxe.sample()), "a arma entra no primeiro encaixe");
            StyleWeapons.of(p).setItem(0, Boxe.sample());
            require(StyleService.hasKit(p) && StyleService.equippedStyle(p) == StyleId.BOXE, "a arma abre o estilo, mas abriu " + StyleService.equippedStyle(p));
            actor = p;
            left = 40;
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post e) -> {
            if (e.getEntity() == actor) System.out.println("[QA] boxe o lutador levou " + e.getNewDamage() + " de " + e.getSource().getMsgId() + " a " + (actor.getY() - BASE.y) + " do chao, acao " + BoxeSkills.peek(actor).action());
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (actor == null || !ready || done) return;
            actor = e.getServer().getPlayerList().getPlayer(actor.getUUID());
            if (actor == null) return;
            peak = Math.max(peak, actor.getY() - BASE.y);
            if (target != null) lifted = Math.max(lifted, target.getY() - BASE.y);
            if (--left > 0) return;
            Step step = STEPS.get(at);
            System.out.println("[QA] boxe " + step.name);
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
                System.out.println("FA-REVIEW PASS Boxe " + STEPS.size() + " steps");
                MC.stop();
            }
        });
    }

    private static void active(ServerPlayer p, StyleMode mode) {
        var s = StyleService.current(p);
        require(s != null && s.style() == StyleId.BOXE && s.mode() == mode && s.phase().equals("ACTIVE"), "devia estar ativo em " + mode + ": " + s);
    }

    private static double tilt(double[] all) { return java.util.Arrays.stream(all).sum(); }

    private static void script() {
        then(1, "simples", p -> StyleService.toggle(p, StyleMode.SIMPLE));
        then(40, "simples so tem a investida", p -> {
            active(p, StyleMode.SIMPLE);
            fresh(p, 2.2);
            BoxeSkills.input(p, KNEE);
            require(!BoxeSkills.busy(p), "skill comum aberta no simples");
        });
        then(5, "comum", p -> StyleService.toggle(p, StyleMode.COMMON));
        then(70, "golpe 1", p -> { active(p, StyleMode.COMMON); fresh(p, 2.2); StyleService.attack(p, false); });
        then(RECOVERY[1] + 1, "golpe 2", p -> { lost(p, BLOW_POWER[1], "golpe 1"); StyleService.attack(p, false); });
        then(RECOVERY[2] + 1, "golpe 3", p -> StyleService.attack(p, false));
        then(12, "combo inteiro", p -> {
            lost(p, BLOW_POWER[1] + BLOW_POWER[2] + BLOW_POWER[3], "combo");
            require(BoxeSkills.peek(p).embers() == 3, "tres golpes, tres brasas: " + BoxeSkills.peek(p).embers());
        });
        then(EMBER_TICKS + 4, "brasas apagam", p -> require(BoxeSkills.peek(p).embers() == 0, "as brasas apagam sozinhas"));

        then(20, "tecla 1", p -> { fresh(p, 1.8); press(p, RISE); });
        then(RISE_AT + 1, "ninguem machuca no comeco", p -> {
            p.hurt(p.damageSources().mobAttack(other), 6);
            require(p.getHealth() == p.getMaxHealth(), "a base do Shoryuken protege: " + p.getHealth());
        });
        then(8, "tecla 1 acertou", p -> lost(p, tilt(RISE_POWER[0]), "tecla 1"));
        then(50, "tecla 1 pousou", p -> {
            require(peak > 2 && lifted > 1, "altura dele " + peak + ", do alvo " + lifted);
            require(p.onGround() && p.getHealth() == p.getMaxHealth(), "sem dano de queda: " + p.getHealth() + " de " + p.getMaxHealth() + " a " + (p.getY() - BASE.y) + " do chao");
            require(!BoxeSkills.busy(p), "acabou");
        });
        then(10, "tecla 2", p -> { fresh(p, 2.2); press(p, GATLING); });
        then(GATLING_END + 4, "tecla 2 acertou", p -> { lost(p, GATLING_BLOWS * GATLING_POWER[0] + GATLING_LAST[0], "tecla 2"); require(other.getHealth() == 500, "so a frente"); });
        then(20, "tecla 3", p -> { fresh(p, 2.2); press(p, KNEE); });
        then(KNEE_AT + 3, "tecla 3 acertou", p -> {
            lost(p, KNEE_POWER, "tecla 3");
            require(SantoryuSkills.stunned(target), "atordoado");
            require(target.hasEffect(net.minecraft.world.effect.MobEffects.CONFUSION), "nausea");
        });
        then(30, "investida", p -> { fresh(p, 7); press(p, DASH); });
        then(3, "projetil passa", p -> {
            var arrow = EntityType.ARROW.create(p.serverLevel());
            p.hurt(p.damageSources().arrow(arrow, other), 6);
            require(p.getHealth() == p.getMaxHealth(), "projetil na investida");
        });
        then(16, "investida fechou no soco", p -> lost(p, SMASH_POWER[0], "investida"));
        then(30, "gancho saltado", p -> { fresh(p, 6); press(p, DASH); });
        then(5, "clique na investida", p -> StyleService.attack(p, false));
        then(1, "virou gancho", p -> require(BoxeSkills.peek(p).action() == GAZELLE, "acao " + BoxeSkills.peek(p).action()));
        then(GAZELLE_AT + 3, "gancho acertou", p -> lost(p, GAZELLE_POWER[0], "gancho"));
        // Em chamas: cinco brasas, a skill vale mais e queima. A quantidade certa some na hora.
        then(30, "em chamas", p -> { fresh(p, 2.2); BoxeSkills.debugEmbers(p, EMBERS); press(p, KNEE); });
        then(KNEE_AT + 1, "em chamas acertou", p -> {
            lost(p, KNEE_POWER * HOT, "tecla 3 em chamas");
            require(target.isOnFire() && BoxeSkills.peek(p).hot() && BoxeSkills.peek(p).embers() == 0, "queima e gasta as brasas");
        });
        // Combo: a segunda skill entra logo depois da primeira e vale um pouco menos.
        then(40, "emendar 3 com 2", p -> { fresh(p, 2.2); press(p, KNEE); });
        then(KNEE_AT + 5, "3 virou 2", p -> press(p, GATLING));
        then(GATLING_END + 4, "3 e 2", p -> lost(p, KNEE_POWER + (GATLING_BLOWS * GATLING_POWER[0] + GATLING_LAST[0]) * chainShare(1), "tecla 3 e tecla 2"));
        then(20, "errar trava", p -> { fresh(p, 5); target.setPos(BASE.add(-9, 0, 5)); press(p, RISE); });
        then(28, "quem erra espera", p -> { BoxeSkills.input(p, KNEE); require(BoxeSkills.peek(p).action() == RISE || BoxeSkills.peek(p).action() == RISE_LAND, "errou e ja trocou de skill: " + BoxeSkills.peek(p).action()); });

        then(50, "despertar", p -> { fresh(p, 3); SantoryuSkills.debugFillAwakening(p); StyleService.toggle(p, StyleMode.AWAKENED); });
        then(Boxe.duration(StyleService.AWAKENING, StyleMode.AWAKENED) + 6, "tecla 1 desperta", p -> { active(p, StyleMode.AWAKENED); fresh(p, 1.8); press(p, RISE); });
        then(18, "tecla 1 desperta acertou", p -> lost(p, tilt(RISE_POWER[1]), "tecla 1 desperta"));
        then(50, "tecla 2 desperta", p -> { fresh(p, 4); press(p, GATLING); });
        then(GATLING_END + 8, "tecla 2 desperta acertou", p -> lost(p, GATLING_BLOWS * GATLING_POWER[1] + GATLING_LAST[1], "tecla 2 desperta"));
        then(20, "tecla 3 desperta", p -> { fresh(p, 2.2); press(p, KNEE); });
        then(PALM_AT + 3, "tecla 3 desperta acertou", p -> lost(p, 2 * KNEE_AWAKE + PALM_POWER, "tecla 3 desperta"));
        then(30, "investida desperta", p -> { fresh(p, 5); target.setPos(BASE.add(0, 0, 20)); other.setPos(BASE.add(0, 0, 3.5)); press(p, DASH); });
        then(60, "rastro queima", p -> require(other.getHealth() < 500, "o rastro ou o soco pegou"));
        then(20, "tecla 5", p -> { fresh(p, 5); press(p, HADOUKEN); });
        then(WAVE_AT + WAVE_LIFE + 4, "tecla 5 acertou", p -> { lost(p, WAVE_HITS * WAVE_PULSE + WAVE_BOOM, "tecla 5"); require(target.getZ() > BASE.z + 12, "a bola leva o alvo: " + (target.getZ() - BASE.z)); });
        then(20, "tecla 6", p -> { fresh(p, 2.6); press(p, QUAKE); });
        then(BREAK_AT - 2, "tecla 6 ainda racha", p -> lost(p, 0, "tecla 6 cedo demais"));
        then(4, "tecla 6 acertou", p -> lost(p, QUAKE_POWER, "tecla 6"));
        then(20, "tecla 6 empurra longe", p -> require(target.getZ() > BASE.z + 9, "empurrao: " + (target.getZ() - BASE.z)));
        then(60, "tecla 7", p -> { fresh(p, 6); press(p, PHOENIX); });
        then(BIRD_AT - 2, "tecla 7 ainda nasce", p -> lost(p, 0, "tecla 7 cedo demais"));
        then(CLIMB_AT - BIRD_AT + 4, "tecla 7 levou para o alto", p -> { lost(p, BIRD_POWER, "tecla 7 agarrou"); require(lifted > 4, "altura do alvo " + lifted); target.clearFire(); /* o fogo do agarrao nao entra na conta da queda */ });
        then(CRASH_AT - CLIMB_AT + 2, "tecla 7 caiu", p -> lost(p, BIRD_POWER + CRASH_POWER, "tecla 7"));
        then(20, "renascer", p -> {
            require(BoxeSkills.peek(p).rebirth() > p.level().getGameTime(), "a bencao esta ligada");
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().mobAttack(other), 1000);
            require(p.isAlive() && Math.abs(p.getHealth() - p.getMaxHealth() * REBIRTH_LIFE) < .6, "renasceu com " + p.getHealth());
            require(BoxeSkills.peek(p).rebirth() == 0, "so uma vez");
        });
        // Interrompido no meio da Fenix ja solta, ela termina sozinha; em queda, parado, com alvo longe, nada trava.
        then(50, "tirar a arma", p -> { fresh(p, 3); press(p, HADOUKEN); StyleWeapons.of(p).setItem(0, ItemStack.EMPTY); });
        then(8, "sem arma, sem estilo", p -> {
            require(!BoxeSkills.busy(p), "a skill continua sem a arma");
            require(p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) < .01, "o Pe Firme sai junto");
            require(StyleService.current(p) == null || StyleService.current(p).style() != StyleId.BOXE || StyleService.current(p).phase().equals("OFF"), "ainda no estilo: " + StyleService.current(p));
        });
    }
}
