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
import static fightingarts.Flowery.*;

/**
 * Joga o estilo sozinho e confere custo, dano e modos. Rodar: [fixtures:FloweryCheck] na mensagem do commit ou
 * gradlew :runQa -Pfixture=FloweryCheck. Os numeros vem de Flowery.java: se voce mudar a tabela, o teste acompanha.
 * then(espera, "nome", acao): espera em ticks, depois roda a acao.
 */
final class FloweryCheck {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Vec3 BASE = new Vec3(411.5, 105, -290.5);
    private record Step(int after, String name, Consumer<ServerPlayer> act) {}
    private static final List<Step> STEPS = new ArrayList<>();
    private static volatile boolean ready, done;
    private static boolean reported;
    private static ServerPlayer actor;
    private static int at, left, failed;
    private static Mob target, other;

    private static void then(int wait, String name, Consumer<ServerPlayer> act) { STEPS.add(new Step(wait, name, act)); }

    private static void require(boolean ok, String what) {
        if (!ok) throw new AssertionError("FA-FLOWERY FAIL " + what);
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
        FlowerySkills.reset(p);
        SantoryuSkills.debugReset(p);
        p.removeAllEffects();
        if (target != null) target.discard();
        if (other != null) other.discard();
        target = cow(p, 0, distance);
        other = cow(p, 11, distance);
    }

    private static double power(ServerPlayer p) { return Flowery.power(p); }

    /** O alvo perdeu exatamente isto, em vezes o dano da arma. */
    private static void lost(ServerPlayer p, double swords, String what) {
        double took = (500 - target.getHealth()) / power(p);
        System.out.println(String.format(java.util.Locale.ROOT, "[QA] flowery %s: %.2f socos, %.1f de dano", what, took, took * power(p)));
        require(Math.abs(took - swords) < .02, what + ": esperava " + swords + " e deu " + took);
    }

    private static void press(ServerPlayer p, int key) {
        int before = SantoryuSkills.energy(p);
        FlowerySkills.input(p, key);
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
            require(Flowery.weapon(Flowery.sample()), "sample() precisa passar em weapon()");
            require(new StyleWeaponSlot(p, 0).mayPlace(Flowery.sample()), "a arma entra no primeiro encaixe");
            StyleWeapons.of(p).setItem(0, Flowery.sample());
            require(StyleService.hasKit(p) && StyleService.equippedStyle(p) == StyleId.FLOWERY, "a arma abre o estilo, mas abriu " + StyleService.equippedStyle(p));
            actor = p;
            left = 40;
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (actor == null || !ready || done) return;
            actor = e.getServer().getPlayerList().getPlayer(actor.getUUID());
            if (actor == null || --left > 0) return;
            Step step = STEPS.get(at);
            System.out.println("[QA] flowery " + step.name);
            // Uma falha nao esconde as outras: o teste vai ate o fim e reprova la.
            try { step.act.accept(actor); } catch (AssertionError error) { failed++; System.out.println(error.getMessage() + " [" + step.name + "]"); }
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
                System.out.println(failed == 0 ? "FA-REVIEW PASS Flowery " + STEPS.size() + " steps" : "FA-FLOWERY FAIL total " + failed);
                MC.stop();
            }
        });
    }

    private static void active(ServerPlayer p, StyleMode mode) {
        var s = StyleService.current(p);
        require(s != null && s.style() == StyleId.FLOWERY && s.mode() == mode && s.phase().equals("ACTIVE"), "devia estar ativo em " + mode + ": " + s);
    }

    private static int lit;
    private static Vec3 spot;

    /** Um tick de quem acerta todo branco. */
    private static void perfect(ServerPlayer p, int key) {
        var s = FlowerySkills.peek(p);
        int[] white = s.white();
        long age = p.level().getGameTime() - s.start();
        if (white == null || s.has(PRESSED) || age < white[0] || age > white[1]) return;
        int before = s.lit();
        FlowerySkills.input(p, key);
        require(FlowerySkills.peek(p).lit() == Math.min(COLORS, before + 1), "o branco nao acendeu: " + before + " e " + FlowerySkills.peek(p).lit());
    }

    private static void rhythm(int ticks, int key) { for (int i = 0; i < ticks; i++) then(1, "no branco", p -> perfect(p, key)); }

    /** Uma vaca que obedece fisica, mas nao anda sozinha. */
    private static void loose() { target.setNoAi(false); target.removeAllGoals(g -> true); }

    private static void script() {
        then(5, "simples", p -> StyleService.toggle(p, StyleMode.SIMPLE));
        then(40, "simples so tem o salto", p -> {
            active(p, StyleMode.SIMPLE);
            fresh(p, 2.2);
            FlowerySkills.input(p, JARONA);
            require(!FlowerySkills.busy(p), "skill comum aberta no simples");
        });
        then(5, "comum", p -> StyleService.toggle(p, StyleMode.COMMON));
        then(80, "golpe 1", p -> { active(p, StyleMode.COMMON); fresh(p, 2.2); StyleService.attack(p, false); });
        then(RECOVERY[1] + 1, "golpe 2", p -> { lost(p, BLOW_POWER[1], "chute de frente"); StyleService.attack(p, false); });
        then(RECOVERY[2] + 1, "golpe 3", p -> { lost(p, BLOW_POWER[1] + BLOW_POWER[2], "chute girado"); StyleService.attack(p, false); });
        then(12, "voadora curta", p -> lost(p, BLOW_POWER[1] + BLOW_POWER[2] + BLOW_POWER[3], "combo inteiro"));

        then(20, "jarona", p -> { fresh(p, 8); press(p, JARONA); });
        then(TAKEOFF[0] - 1, "ainda no branco", p -> lost(p, 0, "jarona cedo demais"));
        then(14, "jarona acertou", p -> { lost(p, JARONA_POWER[0], "jarona"); require(other.getHealth() == 500, "so o alvo"); require(FlowerySkills.peek(p).lit() == 0, "cor sem apertar"); });
        then(30, "tres jaronas no branco", p -> { fresh(p, 8); press(p, JARONA); });
        rhythm(70, JARONA);
        then(1, "tres acertaram", p -> {
            lost(p, JARONA_POWER[0] + 2 * JARONA_NEXT[0], "tres jaronas");
            require(FlowerySkills.peek(p).lit() == 3, "tres cores, mas tem " + FlowerySkills.peek(p).lit());
        });
        then(30, "jarona no vazio", p -> { fresh(p, 8); target.setPos(BASE.add(-9, 0, -5)); press(p, JARONA); });
        then(TAKEOFF[0] + FLIGHT + 3, "quem erra espera", p -> { FlowerySkills.input(p, BAMBOO); require(FlowerySkills.peek(p).action() != BAMBOO, "errou e ja trocou de skill"); });

        then(30, "finta", p -> { fresh(p, 8); press(p, JARONA); });
        then(3, "duas batidas", p -> { FlowerySkills.input(p, JARONA); require(FlowerySkills.peek(p).has(FEINT) && FlowerySkills.peek(p).lit() == 0, "devia ser finta"); });
        then(TAKEOFF[2] - 1, "a sombra nao machuca", p -> lost(p, 0, "finta"));
        then(14, "a de verdade acerta", p -> lost(p, JARONA_POWER[0], "depois da finta"));

        // Um PC que trava: o corpo nao sai do lugar no servidor, mas o voo continua valendo.
        then(30, "jarona travada", p -> { fresh(p, 8); press(p, JARONA); });
        for (int i = 0; i < TAKEOFF[0] + 7; i++) then(1, "corpo parado", p -> { if (FlowerySkills.peek(p).action() == JARONA) p.connection.teleport(BASE.x, BASE.y, BASE.z, 0, 0); });
        then(4, "jarona travada acertou", p -> { lost(p, JARONA_POWER[0], "jarona com o corpo travado"); require(other.getHealth() == 500, "so o alvo"); });

        // Defesa no branco derruba. Guarda de antes so segura.
        for (boolean late : new boolean[]{true, false}) {
            then(40, late ? "guarda no branco" : "guarda antiga", p -> {
                fresh(p, 8);
                target.discard();
                var foe = EntityType.HUSK.create(p.serverLevel());
                MobStyles.assign(foe, StyleId.KUNGFU);
                foe.removeAllGoals(g -> true);
                foe.setTarget(p);
                foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
                foe.setHealth(500);
                foe.setPos(BASE.add(0, 0, 8));
                foe.setYRot(180);
                foe.setYHeadRot(180);
                foe.setYBodyRot(180);
                p.serverLevel().addFreshEntity(foe);
                target = foe;
                if (!late) guard(20);
                press(p, JARONA);
            });
            then(TAKEOFF[0] - 2, "levanta", p -> { if (late) guard(20); });
            then(10, late ? "ele caiu" : "so bloqueou", p -> {
                lost(p, 0, "defendido");
                int action = FlowerySkills.peek(p).action();
                require(late ? action == FALL && SantoryuSkills.stunned(p) : action != FALL && !SantoryuSkills.stunned(p), (late ? "devia cair: " : "nao devia cair: ") + action);
                target.discard();
                p.setHealth(p.getMaxHealth());
            });
        }

        then(40, "bambuzal", p -> { SantoryuSkills.debugReset(p); fresh(p, 4.6); press(p, BAMBOO); });
        then(BAMBOO_AT + 14, "bambu subiu", p -> { lost(p, BAMBOO_POWER[0], "bambuzal"); require(FloweryGarden.planted(p), "o azul fica em pe"); press(p, JARONA); lit = SantoryuSkills.energy(p); });
        then(TAKEOFF[0] + 12, "quebrou o azul", p -> {
            lost(p, BAMBOO_POWER[0] + BLUE_POWER + JARONA_POWER[0] * chainShare(1), "jarona pelo azul");
            require(!FloweryGarden.planted(p), "o azul quebrou");
            require(FlowerySkills.peek(p).lit() == 1 && SantoryuSkills.energy(p) >= lit + BLUE_ENERGY - 1, "o azul devolve energia e acende uma cor: " + lit + " e " + SantoryuSkills.energy(p));
        });

        then(40, "espinheiro", p -> { fresh(p, 6); loose(); press(p, THORNS); });
        then(THORNS_AT + THORNS_RUN + 6, "puxou", p -> {
            lost(p, THORNS_POWER[0] + THORNS_END, "espinheiro");
            require(target.getZ() - BASE.z < 4.5, "o alvo nao veio: " + (target.getZ() - BASE.z));
        });

        then(40, "salto", p -> { fresh(p, 6); p.setXRot(-4); press(p, LEAP); });
        for (int n = 0; n < PADS; n++) {
            int pad = n;
            then(n == 0 ? 9 : 10, "folha " + (n + 1), p -> {
                int energy = SantoryuSkills.energy(p);
                if (pad > 0) require(p.getY() > spot.y + 1.5, "a folha nao levantou: " + (p.getY() - spot.y));
                spot = p.position();
                FlowerySkills.input(p, LEAP);
                require(SantoryuSkills.energy(p) == energy && FlowerySkills.peek(p).combo() == pad + 1, "folha de graca: " + FlowerySkills.peek(p).combo());
            });
        }
        then(10, "folhas acabaram", p -> { FlowerySkills.input(p, LEAP); require(FlowerySkills.peek(p).combo() == PADS, "folha demais"); target.setPos(p.getX() + 1, BASE.y, p.getZ() + .42 * ((p.getY() - BASE.y) / 1.75 + 1)); StyleService.attack(p, false); });
        then(40, "caiu chutando", p -> {
            lost(p, DIVE_POWER + PADS * DIVE_PAD, "mergulho com " + PADS + " folhas");
            require(p.onGround() && p.getHealth() == p.getMaxHealth(), "sem dano de queda");
            require(!FlowerySkills.busy(p), "o salto acabou");
        });

        then(20, "despertar", p -> { fresh(p, 3); SantoryuSkills.debugFillAwakening(p); StyleService.toggle(p, StyleMode.AWAKENED); });
        then(Flowery.duration(StyleService.AWAKENING, StyleMode.AWAKENED) + 6, "sete jaronas", p -> { active(p, StyleMode.AWAKENED); fresh(p, 8); press(p, JARONA); });
        rhythm(170, JARONA);
        then(1, "sete acertaram", p -> {
            lost(p, JARONA_POWER[1] + 5 * JARONA_NEXT[1] + JARONA_SEVENTH, "sete jaronas");
            require(FlowerySkills.peek(p).lit() == COLORS, "sete cores, mas tem " + FlowerySkills.peek(p).lit());
            p.connection.teleport(BASE.x, BASE.y, BASE.z, 0, 0);
            target.setHealth(500);
            target.setPos(BASE.add(0, 0, 5));
            press(p, THORNS);
            require(FlowerySkills.peek(p).lit() == 0 && FlowerySkills.peek(p).has(CHARGED), "a sete vira omega");
        });
        then(THORNS_AT + VINE_HITS * VINE_STEP + 4, "cipo omega", p -> lost(p, VINE_HITS * VINE_POWER * OMEGA, "cipo omega"));
        then(50, "cipo", p -> { fresh(p, 5); press(p, THORNS); });
        then(THORNS_AT + VINE_HITS * VINE_STEP + 4, "cipo inteiro", p -> lost(p, VINE_HITS * VINE_POWER, "cipo"));
        then(40, "bambuzal dos dois lados", p -> { fresh(p, 6); press(p, BAMBOO); });
        then(BAMBOO_AT + 16, "os dois lados", p -> lost(p, 2 * BAMBOO_POWER[1], "bambuzal desperto"));

        then(40, "amigos", p -> { fresh(p, 6); press(p, FRIENDS); });
        then(FRIEND_AT[1] - 2, "a palavra", p -> { lost(p, WORD_POWER, "palavras"); require(!FlowerySkills.busy(p), "ele fica livre"); });
        then(FRIENDS_TICKS - FRIEND_AT[1] + 6, "os seis", p -> lost(p, WORD_POWER + 3 * KNIFE_POWER + 2 * GLOVE_POWER + UPPERCUT_POWER + FIRE_POWER + SHOT_POWER + WINGS_POWER, "amigos"));
        then(30, "quatro copias", p -> { fresh(p, 7); press(p, COPIES); });
        then(COPY_AT[1] + 4, "duas", p -> lost(p, 2 * COPY_POWER, "duas copias"));
        then(FAN_AT - COPY_AT[1], "o leque", p -> lost(p, 4 * COPY_POWER + FAN_POWER, "copias e leque"));

        then(40, "ultima", p -> { fresh(p, 4); press(p, LAST); });
        then(OFF_AT + 3, "ainda nao bateu", p -> { lost(p, 0, "ultima cedo demais"); require(FlowerySkills.gone(p), "fora de cena"); });
        then(LAST_TICKS - OFF_AT, "ultima sem apertar", p -> { lost(p, 6 * LAST_POWER + LAST_FINAL, "ultima"); require(!FlowerySkills.gone(p), "voltou"); });
        then(40, "ultima no branco", p -> { fresh(p, 4); press(p, LAST); });
        rhythm(LAST_TICKS, LAST);
        then(4, "ultima perfeita", p -> lost(p, 6 * LAST_POWER + LAST_FINAL * LAST_PERFECT, "ultima no branco"));

        then(30, "cores apagam", p -> { fresh(p, 8); press(p, JARONA); });
        rhythm(20, JARONA);
        then(10, "acesa", p -> { lit = FlowerySkills.peek(p).lit(); require(lit > 0, "nenhuma cor"); });
        then(COLOR_TICKS + 34, "apagou uma", p -> require(FlowerySkills.peek(p).lit() < lit, "a cor nao apaga"));

        fountain();

        then(30, "tirar o item", p -> { fresh(p, 3); press(p, BAMBOO); });
        then(BAMBOO_AT + 4, "sem item", p -> StyleWeapons.of(p).setItem(0, ItemStack.EMPTY));
        then(8, "sem item, sem estilo", p -> {
            require(!FlowerySkills.busy(p), "a skill continua sem o item");
            require(!FloweryGarden.planted(p), "o bambuzal ficou");
            require(StyleService.current(p) == null || StyleService.current(p).style() != StyleId.FLOWERY || StyleService.current(p).phase().equals("OFF"), "ainda no estilo: " + StyleService.current(p));
        });
    }

    private static final List<Mob> foes = new ArrayList<>();

    private static Mob husk(ServerPlayer p, double x, double z) {
        var husk = EntityType.HUSK.create(p.serverLevel());
        husk.setNoAi(true);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        husk.setHealth(100);
        husk.setPos(BASE.add(x, 0, z));
        husk.setPersistenceRequired();
        p.serverLevel().addFreshEntity(husk);
        foes.add(husk);
        return husk;
    }

    private static FloweryFountain.State dark(ServerPlayer p) {
        var s = FloweryFountain.peek(p);
        require(s != null, "a fonte devia estar aberta");
        return s;
    }

    private static boolean inside(FloweryFountain.State s, Mob m) { return Math.abs(m.getX() - s.box().x) <= FloweryTricks.HALF && Math.abs(m.getZ() - s.box().z) <= FloweryTricks.HALF; }

    /** O segundo despertar: a barra, a faca, a caixa, um padrao, um recruta, a volta e o lacre. */
    private static void fountain() {
        then(30, "a segunda barra", p -> { fresh(p, 2); FlowerySkills.debugDark(p, 0); StyleService.attack(p, false); });
        then(8, "encheu com um chute", p -> {
            require(FlowerySkills.peek(p).dark() == DARK_BLOW, "um chute enche " + DARK_BLOW + ", mas tem " + FlowerySkills.peek(p).dark());
            StyleService.toggle(p, StyleMode.AWAKENED);
            require(FlowerySkills.peek(p).action() != PLUNGE, "abriu com a barra vazia");
        });
        then(20, "V com a barra cheia", p -> {
            fresh(p, 6);
            for (int i = -1; i <= 1; i++) husk(p, i * 4, 7 + i);
            FlowerySkills.debugFillDark(p);
            StyleService.toggle(p, StyleMode.AWAKENED);
            require(FlowerySkills.peek(p).action() == PLUNGE && FlowerySkills.peek(p).dark() == 0, "ele nao cravou a faca");
        });
        then(PLUNGE_AT + 2, "a fonte abriu", p -> require(dark(p).phase() == FloweryFountain.FREE && dark(p).round() == 0, "abriu na vez errada"));
        then(FloweryFountain.FIRST_TICKS + 12, "a caixa", p -> {
            var s = dark(p);
            require(s.phase() == FloweryFountain.HIS && s.captives().length == 3, "devia prender 3 e prendeu " + s.captives().length);
            for (var m : foes) require(FloweryFountain.boxed(m) && inside(s, m), "ficou fora da caixa: " + m.position());
            require(!FloweryFountain.boxed(target), "a vaca entrou na caixa");
            foes.get(0).setPos(foes.get(0).position().add(9, 0, 0));
            float health = p.getHealth();
            p.invulnerableTime = 0;
            require(!p.hurt(p.damageSources().mobAttack(foes.get(1)), 5) && p.getHealth() == health, "preso bateu no dono");
            SantoryuSkills.debugReset(p);
            int before = SantoryuSkills.energy(p);
            FlowerySkills.input(p, 4);
            require(before - SantoryuSkills.energy(p) == FloweryTricks.COST[4], "custo do padrao 4: " + (before - SantoryuSkills.energy(p)));
            FlowerySkills.input(p, 1);
            require(before - SantoryuSkills.energy(p) == FloweryTricks.COST[4], "dois padroes no mesmo tick");
        });
        then(2, "nao da para fugir", p -> require(inside(dark(p), foes.get(0)), "fugiu: " + foes.get(0).position()));
        then(10, "dois ao mesmo tempo", p -> FlowerySkills.input(p, 1));
        then(70, "a caixa machuca", p -> {
            double all = 0;
            for (var m : foes) all += 100 - m.getHealth();
            System.out.println("[QA] flowery facas e jaronas: " + all + " de dano em 3 parados, chute " + power(p));
            require(all > power(p), "ninguem apanhou");
            require(target.getHealth() == 500, "a vaca apanhou");
            for (var m : foes) m.setHealth(100);
            foes.get(0).setHealth(1);
            SantoryuSkills.debugReset(p);
            FlowerySkills.input(p, 7);
        });
        then(FloweryTricks.LENGTH[7] + 6, "virou recruta", p -> {
            var s = dark(p);
            require(s.recruits().length == 1 && s.recruits()[0] == foes.get(0).getId() && foes.get(0).isAlive(), "recrutas: " + s.recruits().length);
            require(foes.get(1).getHealth() < 100 - FloweryTricks.BLAST * power(p) * .5, "o branco nao bateu: " + foes.get(1).getHealth());
            require(!CombatTargets.valid(p, foes.get(0)), "ele ainda pode ferir o recruta");
            float health = p.getHealth();
            p.invulnerableTime = 0;
            require(!p.hurt(p.damageSources().mobAttack(foes.get(0)), 5) && p.getHealth() == health, "o recruta bateu no dono");
        });
        then(30, "a vez deles", p -> {
            require(dark(p).phase() == FloweryFountain.FREE && dark(p).round() == 1, "devia ser a vez deles: " + dark(p).phase());
            for (var m : foes) require(!FloweryFountain.boxed(m), "continua preso");
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().magic(), 900);
            require(p.isAlive() && p.getHealth() > p.getMaxHealth() * .5 && dark(p).revived(), "ele nao voltou: " + p.getHealth());
        });
        then(4, "doze golpes", p -> { for (int i = 0; i < FloweryFountain.SEAL; i++) FloweryFountain.debugCrack(p); });
        then(4, "fechou", p -> {
            require(FloweryFountain.peek(p) == null, "a fonte nao fechou");
            require(StyleService.current(p).mode() == StyleMode.COMMON, "devia voltar ao Comum: " + StyleService.current(p).mode());
            require(foes.get(0).isRemoved(), "o recruta nao voltou para o vaso");
            for (var m : foes) m.discard();
            foes.clear();
        });
        then(60, "despertar de novo", p -> { fresh(p, 6); SantoryuSkills.debugFillAwakening(p); StyleService.toggle(p, StyleMode.AWAKENED); });
        then(Flowery.duration(StyleService.AWAKENING, StyleMode.AWAKENED) + 6, "abrir outra vez", p -> { active(p, StyleMode.AWAKENED); FlowerySkills.debugFillDark(p); StyleService.toggle(p, StyleMode.AWAKENED); });
        then(PLUNGE_TICKS + 4, "o recruta voltou com ela", p -> {
            require(dark(p).recruits().length == 1, "recrutas guardados: " + dark(p).recruits().length);
            require(p.level().getEntity(dark(p).recruits()[0]) instanceof net.minecraft.world.entity.monster.Husk, "voltou outro bicho");
            FlowerySkills.reset(p);
            FloweryFountain.forget(p);
        });
    }

    private static void guard(int ticks) {
        var goal = MobStyles.opponent(target);
        require(goal != null, "a criatura nao tem estilo");
        goal.guardStart = target.level().getGameTime();
        goal.guardUntil = goal.guardStart + ticks;
        goal.parryUntil = 0;
    }
}
