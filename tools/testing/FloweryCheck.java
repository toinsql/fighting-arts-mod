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

    /** Petalas ja contadas: cada uma vale PETAL no golpe de verdade. */
    private static void petals(ServerPlayer p, int count, String what) { require(PaperProps.petals(p, target) == count, what + ": " + count + " petalas, mas tem " + PaperProps.petals(p, target)); }

    private static void full(ServerPlayer p) { p.setHealth(p.getMaxHealth()); p.invulnerableTime = 0; }

    private static void slap(ServerPlayer p) { p.invulnerableTime = 0; p.hurt(p.damageSources().mobAttack(target), 4); }

    private static float debt;
    private static Vec3 spot;

    private static void script() {
        then(1, "elenco aceita todo estilo do mod", p -> {
            for (int seed = 0; seed < 40; seed++) {
                var cast = StyleCameo.pick(seed);
                require(cast.size() == StyleCameo.TROUPE && !cast.contains(StyleId.FLOWERY), "elenco " + cast);
                require(new java.util.HashSet<>(cast).size() == Math.min(StyleCameo.TROUPE, StyleId.values().length - 1), "elenco repete sem precisar " + cast);
            }
            MC.execute(() -> {
                String bad = fightingarts.client.PaperCast.check();
                if (!bad.isEmpty()) { System.out.println("FA-FLOWERY FAIL elenco sem figura: " + bad); MC.stop(); }
                else System.out.println("[QA] flowery elenco completo");
            });
        });
        then(5, "simples", p -> StyleService.toggle(p, StyleMode.SIMPLE));
        then(40, "simples so tem o salto", p -> {
            active(p, StyleMode.SIMPLE);
            fresh(p, 2.2);
            FlowerySkills.input(p, DOUBLE);
            require(!FlowerySkills.busy(p), "skill comum aberta no simples");
        });
        then(5, "comum", p -> StyleService.toggle(p, StyleMode.COMMON));
        then(80, "golpe 1", p -> { active(p, StyleMode.COMMON); fresh(p, 2.2); StyleService.attack(p, false); });
        then(RECOVERY[1] + 1, "golpe 2", p -> { lost(p, BLOW_POWER[1], "martelo de mentira"); petals(p, 1, "martelo"); StyleService.attack(p, false); });
        then(RECOVERY[2] + 1, "golpe 3", p -> { petals(p, 2, "espadona"); StyleService.attack(p, false); });
        then(12, "o soco cobra", p -> { lost(p, BLOW_POWER[1] + BLOW_POWER[2] + BLOW_POWER[3] + 2 * PETAL, "combo inteiro"); petals(p, 0, "depois do soco"); });
        then(20, "petala seca", p -> { fresh(p, 2.2); PaperProps.plant(p, target, 3); petals(p, 3, "plantadas"); });
        then(PETAL_TICKS + 3, "secou", p -> { petals(p, 0, "depois de 6 segundos"); PaperProps.plant(p, target, 4); slap(p); petals(p, 0, "quem acerta o dono solta as petalas"); full(p); });

        then(20, "voadora", p -> { fresh(p, 8); PaperProps.plant(p, target, 2); press(p, KICK); });
        then(KICK_FROM[0] - 2, "ainda agacha", p -> lost(p, 0, "voadora cedo demais"));
        then(14, "voadora acertou", p -> { lost(p, KICK_POWER[0] + 2 * PETAL, "voadora com 2 petalas"); require(other.getHealth() == 500, "so o alvo"); });
        then(30, "voadora no vazio", p -> { fresh(p, 8); target.setPos(BASE.add(-9, 0, -5)); press(p, KICK); });
        then(KICK_FROM[0] + 11, "quem erra espera", p -> { FlowerySkills.input(p, DOUBLE); require(FlowerySkills.peek(p).action() != DOUBLE, "errou e ja trocou de skill"); });

        // Um PC que trava: o corpo nao sai do lugar no servidor, mas o voo continua valendo.
        then(30, "voadora travada", p -> { fresh(p, 8); press(p, KICK); });
        for (int i = 0; i < KICK_FROM[0] + 8; i++) then(1, "corpo parado", p -> { if (FlowerySkills.peek(p).action() == KICK) p.connection.teleport(BASE.x, BASE.y, BASE.z, 0, 0); });
        then(4, "voadora travada acertou", p -> { lost(p, KICK_POWER[0], "voadora com o corpo travado"); require(other.getHealth() == 500, "so o alvo"); });

        then(30, "duble", p -> { fresh(p, 2.2); press(p, DOUBLE); });
        then(2, "ele sumiu", p -> {
            require(FlowerySkills.gone(p), "devia estar sumido");
            require(PaperProps.doubles(p).size() == 1, "um duble, mas tem " + PaperProps.doubles(p).size());
            var twin = PaperProps.doubles(p).getFirst();
            target.setPos(twin.position().add(0, 0, 1.6));
            twin.hurt(p.damageSources().mobAttack(target), 1);
        });
        then(4, "duble estourou", p -> { lost(p, BURST_POWER, "estouro do duble"); petals(p, 2, "estouro"); require(PaperProps.doubles(p).isEmpty(), "o duble acabou"); });
        then(30, "duble esquecido cai", p -> { fresh(p, 9); press(p, DOUBLE); });
        then(DOUBLE_TICKS + 4, "caiu", p -> { require(PaperProps.doubles(p).isEmpty(), "duble ficou"); lost(p, 0, "duble esquecido"); });

        then(20, "parede", p -> { fresh(p, 4.2); press(p, WALL); });
        then(WALL_AT + 3, "em pe e segura o inimigo", p -> {
            require(PaperProps.walled(p), "parede em pe");
            spot = target.position();
            target.setNoAi(false);
            target.setDeltaMovement(0, 0, -1.2);
            target.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(0, 0, -2.4));
            require(target.getZ() > BASE.z + WALL_FAR, "o inimigo atravessou a parede: " + (target.getZ() - BASE.z));
            p.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(0, 0, .6));
            require(p.getZ() > BASE.z + .5, "a parede segurou o dono");
            target.setNoAi(true);
            target.setPos(spot);
            int energy = SantoryuSkills.energy(p);
            FlowerySkills.input(p, WALL);
            require(SantoryuSkills.energy(p) == energy, "derrubar nao custa nada");
        });
        then(FALL + 4, "a parede caiu", p -> { lost(p, WALL_POWER[0], "parede"); require(!PaperProps.walled(p), "a parede acabou"); });
        then(30, "emendar parede com voadora", p -> { fresh(p, 4.6); press(p, WALL); });
        then(WALL_AT + 4, "voadora fura a parede", p -> press(p, KICK));
        then(34, "os dois pegaram", p -> lost(p, KICK_POWER[0] + WALL_POWER[0] * chainShare(1), "voadora pela parede"));

        then(20, "salto", p -> { fresh(p, 6); p.setXRot(-4); press(p, LEAP); });
        then(9, "nuvem", p -> {
            require(p.getY() > BASE.y + 2, "altura " + (p.getY() - BASE.y));
            int energy = SantoryuSkills.energy(p);
            FlowerySkills.input(p, LEAP);
            require(SantoryuSkills.energy(p) == energy && FlowerySkills.peek(p).combo() == 1, "a nuvem sai de graca");
            spot = p.position();
        });
        then(8, "mais alto", p -> { require(p.getY() > spot.y + 2, "a nuvem nao levantou: " + (p.getY() - spot.y)); FlowerySkills.input(p, LEAP); require(FlowerySkills.peek(p).combo() == 1, "uma nuvem so"); StyleService.attack(p, false); });
        then(40, "pousou", p -> {
            require(p.onGround() && p.getHealth() == p.getMaxHealth(), "sem dano de queda");
            require(!FlowerySkills.busy(p), "o salto acabou");
        });

        then(20, "despertar", p -> { fresh(p, 3); SantoryuSkills.debugFillAwakening(p); StyleService.toggle(p, StyleMode.AWAKENED); });
        then(Flowery.duration(StyleService.AWAKENING, StyleMode.AWAKENED) + 6, "voadora desperta", p -> { active(p, StyleMode.AWAKENED); fresh(p, 7); press(p, KICK); });
        then(30, "clones e voadora", p -> lost(p, 3 * CLONE_POWER + KICK_POWER[1] + 3 * PETAL, "voadora desperta"));
        then(20, "dois dubles", p -> { fresh(p, 6); press(p, DOUBLE); });
        then(14, "troca", p -> {
            require(PaperProps.doubles(p).size() == 2, "dois dubles");
            spot = p.position();
            int energy = SantoryuSkills.energy(p);
            FlowerySkills.input(p, DOUBLE);
            require(SantoryuSkills.energy(p) == energy && p.position().distanceTo(spot) > .5, "nao trocou de lugar");
        });
        then(70, "eles batem sozinhos", p -> { require(target.getHealth() < 500, "os dubles nao bateram"); require(PaperProps.petals(p, target) > 0, "duble deixa petala"); });
        then(60, "tres paredes", p -> { fresh(p, 7.4); press(p, WALL); });
        then(WALL_AT + 3, "domino", p -> FlowerySkills.input(p, WALL));
        then(FALL + 2 * DOMINO + 4, "a terceira pegou", p -> lost(p, WALL_POWER[1], "parede desperta"));

        then(20, "elenco", p -> { fresh(p, 6); press(p, CAST); });
        then(CAST_FROM + CAST_RUN + CAST_STEP * 3 - 2, "tres figuras", p -> lost(p, CAST_POWER * 3 / StyleCameo.TROUPE, "3 figuras do elenco"));
        then(50, "elenco inteiro", p -> lost(p, CAST_POWER + CAST_FINAL + PETALS * PETAL, "elenco"));

        then(20, "placa", p -> { fresh(p, 3); full(p); press(p, SIGN); });
        for (int n = 1; n < SIGN_HITS; n++) {
            int hits = n;
            then(n == 1 ? SIGN_AT + 2 : 10, "placa guarda o golpe " + n, p -> { slap(p); require(p.getHealth() == p.getMaxHealth(), "a placa segura"); require(FlowerySkills.peek(p).hits() == hits, "golpes " + FlowerySkills.peek(p).hits()); });
        }
        then(10, "placa quebra e cobra metade", p -> {
            debt = FlowerySkills.peek(p).debt();
            slap(p);
            require(Math.abs(p.getMaxHealth() - p.getHealth() - debt * SIGN_HITS / (SIGN_HITS - 1)) < .1, "conta " + debt + " e vida " + p.getHealth());
            full(p);
        });
        then(10, "placa paga na porrada", p -> { fresh(p, 2.2); full(p); press(p, SIGN); });
        then(SIGN_AT + 4, "apanha um pouco", p -> { slap(p); PaperProps.truth(p, target, 2, "1"); require(FlowerySkills.peek(p).debt() == 0, "golpe de verdade abate a conta: " + FlowerySkills.peek(p).debt()); });
        then(SIGN_TICKS, "venceu sem conta", p -> require(p.getHealth() == p.getMaxHealth() && FlowerySkills.peek(p).sign() == 0, "vida " + p.getHealth()));

        then(20, "palco", p -> { fresh(p, 4); press(p, STAGE); });
        then(OFF_AT + 3, "ainda nao bateu", p -> { lost(p, 0, "palco cedo demais"); require(FlowerySkills.gone(p), "fora de cena"); });
        then(STAGE_TICKS - OFF_AT, "palco inteiro", p -> lost(p, java.util.Arrays.stream(STAGE_POWER).sum() + 3 * PETAL, "palco"));
        then(40, "palco de novo", p -> { fresh(p, 4); press(p, STAGE); });
        then(SUN_AT + 4, "quebrar o sol", p -> {
            var sun = p.serverLevel().getEntitiesOfClass(PaperEntity.class, p.getBoundingBox().inflate(12), e -> e.kind() == PaperEntity.SUN);
            require(sun.size() == 1, "um sol, mas tem " + sun.size());
            for (int n = 0; n < SUN_HITS; n++) { sun.getFirst().invulnerableTime = 0; sun.getFirst().hurt(p.damageSources().mobAttack(target), 1); }
            require(FlowerySkills.peek(p).action() != STAGE && SantoryuSkills.stunned(p), "o cenario devia cair");
        });
        then(60, "palco nao bateu", p -> { lost(p, 0, "palco sem sol"); SantoryuSkills.debugReset(p); });

        then(30, "tirar o item", p -> { fresh(p, 3); press(p, WALL); });
        then(WALL_AT + 2, "sem item", p -> StyleWeapons.of(p).setItem(0, ItemStack.EMPTY));
        then(8, "sem item, sem estilo", p -> {
            require(!FlowerySkills.busy(p), "a skill continua sem o item");
            require(!PaperProps.walled(p), "a parede ficou");
            require(StyleService.current(p) == null || StyleService.current(p).style() != StyleId.FLOWERY || StyleService.current(p).phase().equals("OFF"), "ainda no estilo: " + StyleService.current(p));
        });
    }
}
