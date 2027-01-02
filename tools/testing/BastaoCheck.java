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
import static fightingarts.Bastao.*;

/**
 * Joga o estilo sozinho e confere custo, dano e modos. Rodar: [fixtures:BastaoCheck] na mensagem do commit ou
 * gradlew :runQa -Pfixture=BastaoCheck. Os numeros vem de Bastao.java: se voce mudar a tabela, o teste acompanha.
 * then(espera, "nome", acao): espera em ticks, depois roda a acao.
 */
final class BastaoCheck {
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
        if (!ok) throw new AssertionError("FA-BASTAO FAIL " + what);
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
        p.setHealth(p.getMaxHealth());
        BastaoSkills.reset(p);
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
        System.out.println(String.format(java.util.Locale.ROOT, "[QA] bastao %s: %.2f armas, %.1f de dano", what, took, took * power(p)));
        require(Math.abs(took - swords) < .02, what + ": esperava " + swords + " e deu " + took);
    }

    private static double sum(double[] powers) { return java.util.Arrays.stream(powers).sum(); }

    private static void layers(ServerPlayer p, int n) { require(BastaoSkills.peek(p).layers() == n, "aneis: " + BastaoSkills.peek(p).layers() + " em vez de " + n); }

    private static void press(ServerPlayer p, int key) {
        int before = SantoryuSkills.energy(p);
        BastaoSkills.input(p, key);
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
            require(Bastao.weapon(Bastao.sample()), "sample() precisa passar em weapon()");
            require(new StyleWeaponSlot(p, 0).mayPlace(Bastao.sample()), "a arma entra no primeiro encaixe");
            StyleWeapons.of(p).setItem(0, Bastao.sample());
            require(StyleService.hasKit(p) && StyleService.equippedStyle(p) == StyleId.BASTAO, "a arma abre o estilo, mas abriu " + StyleService.equippedStyle(p));
            actor = p;
            left = 40;
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (actor == null || !ready || done) return;
            actor = e.getServer().getPlayerList().getPlayer(actor.getUUID());
            if (actor == null || --left > 0) return;
            Step step = STEPS.get(at);
            System.out.println("[QA] bastao " + step.name);
            // Um passo errado nao esconde os outros.
            try {
                step.act.accept(actor);
            } catch (AssertionError x) {
                failed++;
                System.out.println(x.getMessage() + " [" + step.name + "]");
            }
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
                System.out.println(failed == 0 ? "FA-REVIEW PASS Bastao " + STEPS.size() + " steps" : "FA-BASTAO FAIL em " + failed + " passos");
                MC.stop();
            }
        });
    }

    private static void active(ServerPlayer p, StyleMode mode) {
        var s = StyleService.current(p);
        require(s != null && s.style() == StyleId.BASTAO && s.mode() == mode && s.phase().equals("ACTIVE"), "devia estar ativo em " + mode + ": " + s);
    }

    private static void script() {
        then(1, "simples", p -> StyleService.toggle(p, StyleMode.SIMPLE));
        then(40, "simples so tem o salto", p -> {
            active(p, StyleMode.SIMPLE);
            fresh(p, 2.2);
            BastaoSkills.input(p, SKIP);
            require(!BastaoSkills.busy(p), "skill comum aberta no simples");
        });
        then(5, "comum", p -> StyleService.toggle(p, StyleMode.COMMON));
        then(Bastao.duration("DRAWING", StyleMode.COMMON) + 10, "golpe 1", p -> { active(p, StyleMode.COMMON); fresh(p, 2.2); StyleService.attack(p, false); });
        then(RECOVERY[1] + 1, "golpe 2", p -> { lost(p, BLOW_POWER[1], "golpe 1"); StyleService.attack(p, false); });
        then(RECOVERY[2] + 1, "golpe 3", p -> { layers(p, 0); StyleService.attack(p, false); });
        then(12, "combo inteiro", p -> { lost(p, BLOW_POWER[1] + BLOW_POWER[2] + BLOW_POWER[3], "combo"); layers(p, 1); });

        then(30, "tecla 1", p -> { fresh(p, 2.2); press(p, POLE); });
        then(TICKS[1][0] + 2, "tecla 1 acertou", p -> lost(p, sum(POLE_POWER[0]), "tecla 1"));
        then(10, "tecla 2", p -> { fresh(p, 7); press(p, SKIP); });
        then(SKIP_AT + 3, "sem o bastao na mao", p -> {
            require(BastaoSkills.peek(p).thrown() && !BastaoSkills.canBasic(p), "bateu sem o bastao");
            BastaoSkills.input(p, POLE);
            require(BastaoSkills.peek(p).action() == SKIP, "usou outra skill sem o bastao");
        });
        then(22, "tecla 2 voltou", p -> {
            lost(p, SKIP_POWER, "tecla 2");
            require(!BastaoSkills.peek(p).thrown(), "o bastao nao voltou");
            require(other.getHealth() == 500, "so um alvo no comum");
        });
        then(20, "tecla 3", p -> { fresh(p, 5); press(p, PILE); });
        then(PILE_AT - 2, "em cima do alvo", p -> require(p.getY() > BASE.y + 2.6 && p.distanceToSqr(target.getX(), p.getY(), target.getZ()) < 2, "nao ficou em cima: " + p.position().subtract(BASE)));
        then(8, "tecla 3 acertou", p -> { lost(p, PILE_POWER[0], "tecla 3"); layers(p, 1); });
        then(20, "salto", p -> { fresh(p, 6); p.setXRot(-4); press(p, LEAP); });
        then(12, "no alto", p -> { require(p.getY() > BASE.y + 3, "altura " + (p.getY() - BASE.y)); StyleService.attack(p, false); });
        then(36, "pousou", p -> {
            require(p.onGround() && p.getHealth() == p.getMaxHealth(), "sem dano de queda");
            require(!BastaoSkills.busy(p), "o salto acabou");
        });
        then(20, "emendar 3 com 1", p -> { fresh(p, 3); press(p, PILE); });
        then(leaveAt(PILE, 0, false) + 2, "3 virou 1", p -> press(p, POLE));
        then(TICKS[1][0] + 3, "3 e 1", p -> lost(p, PILE_POWER[0] + sum(POLE_POWER[0]) * chainShare(1), "tecla 3 e tecla 1"));

        // A Crosta: cada anel segura um golpe, e tres aneis viram uma skill Pesada.
        then(20, "a crosta segura", p -> {
            fresh(p, 2.2);
            BastaoSkills.fill(p);
            layers(p, CRUST);
            p.setHealth(20);
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().mobAttack(target), 4);
            require(Math.abs(20 - p.getHealth() - 4 * CRUST_HOLD) < .05, "segurou " + (20 - p.getHealth()));
            layers(p, CRUST - 1);
        });
        then(20, "pesada", p -> { fresh(p, 2.2); p.setHealth(20); BastaoSkills.fill(p); press(p, POLE); layers(p, 0); });
        then(TICKS[1][0] + 2, "pesada acertou", p -> lost(p, sum(POLE_POWER[0]) * HEAVY, "tecla 1 pesada"));

        then(30, "despertar", p -> { fresh(p, 3); SantoryuSkills.debugFillAwakening(p); StyleService.toggle(p, StyleMode.AWAKENED); });
        then(Bastao.duration(StyleService.AWAKENING, StyleMode.AWAKENED) + 6, "tecla 1 desperta", p -> { active(p, StyleMode.AWAKENED); layers(p, CRUST); fresh(p, 2.4); press(p, POLE); });
        then(TICKS[1][1] + 2, "tecla 1 desperta acertou", p -> lost(p, sum(POLE_POWER[1]), "tecla 1 desperta"));
        then(10, "tecla 2 desperta", p -> { fresh(p, 7); other.setPos(BASE.add(4, 0, 9)); press(p, SKIP); });
        then(16, "presos", p -> { lost(p, SKIP_MANY, "tecla 2 desperta"); require(target.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN), "a terra segura (quem tem mais de 200 de vida so fica lento)"); });
        then(40, "esmagou", p -> {
            lost(p, SKIP_MANY + CRUSH_POWER, "tecla 2 desperta inteira");
            require(Math.abs((500 - other.getHealth()) / power(p) - SKIP_MANY - CRUSH_POWER) < .02, "o segundo alvo tambem");
        });
        then(20, "tecla 3 desperta", p -> { fresh(p, 4); press(p, PILE); });
        then(PILE_ERUPT + 4, "tecla 3 desperta acertou", p -> lost(p, PILE_POWER[1] + 2.1, "tecla 3 desperta"));
        then(20, "tecla 5", p -> { fresh(p, 9); press(p, QUARRY); });
        then(QUARRY_AT[5] + 9, "tecla 5 acertou", p -> lost(p, ROCK_POWER * 5 + BOULDER_POWER, "tecla 5"));

        then(20, "paredao", p -> { fresh(p, 3.5); press(p, BUILD); });
        then(WALL_AT + RISE + 3, "paredao de pe", p -> {
            lost(p, WALL_POWER, "tecla 6");
            int n = BastaoWorks.count(p.serverLevel());
            System.out.println("[QA] bastao blocos do paredao: " + n);
            require(n >= 35 && n <= 60, "blocos do paredao: " + n);
            var end = BASE.add(1, 0, 3);
            require(!p.level().getBlockState(BlockPos.containing(end)).isAir(), "o paredao fica a tres blocos");
            p.gameMode.destroyBlock(BlockPos.containing(end));
            require(p.level().getBlockState(BlockPos.containing(end)).isAir(), "da para quebrar a obra");
            require(p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(BASE, BASE).inflate(9)).isEmpty(), "a obra nao da item");
        });
        then(BUILD_LIFE + 12, "paredao sumiu", p -> require(BastaoWorks.count(p.serverLevel()) == 0 && p.level().getBlockState(BlockPos.containing(BASE.add(1, 0, 3))).isAir(), "sobrou bloco"));
        then(5, "torre", p -> { fresh(p, 3.5); p.setXRot(80); });
        then(3, "torre sobe", p -> { p.setXRot(80); press(p, BUILD); require(BastaoSkills.peek(p).combo() == TOWER, "olhando para baixo e torre"); });
        then(TOWER_AT + TOWER_HIGH + 12, "no topo", p -> {
            System.out.println("[QA] bastao altura da torre: " + (p.getY() - BASE.y));
            require(p.getY() > BASE.y + TOWER_HIGH - 1.2 && p.onGround(), "nao chegou no topo: " + (p.getY() - BASE.y));
        });
        then(BUILD_LIFE + 60, "desceu da torre", p -> require(p.onGround() && p.getHealth() == p.getMaxHealth() && BastaoWorks.count(p.serverLevel()) == 0, "caiu da torre com dano: " + p.getHealth()));
        then(5, "escudo", p -> { fresh(p, 3.5); p.setShiftKeyDown(true); press(p, BUILD); });
        then(SHIELD_AT + 3, "escudo de pe", p -> {
            require(BastaoSkills.plates(p) == PLATES, "placas: " + BastaoSkills.plates(p));
            p.setHealth(20);
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().mobAttack(target), 4);
            require(Math.abs(20 - p.getHealth() - 4 * PLATE_HOLD) < .05 && BastaoSkills.plates(p) == PLATES - 1, "a placa segurou " + (20 - p.getHealth()));
        });
        then(20, "soltar as placas", p -> { p.setShiftKeyDown(true); BastaoSkills.input(p, BUILD); require(BastaoSkills.plates(p) == 0, "as placas ficaram"); });
        then(14, "placas acertaram", p -> { p.setShiftKeyDown(false); lost(p, PLATE_POWER * (PLATES - 1), "placas"); });

        then(30, "tecla 7", p -> { fresh(p, 9); press(p, COLUMN); });
        then(GROW_TO + 4, "em cima da coluna", p -> require(p.getY() > BASE.y + COLUMN_HIGH - 1.5, "altura na coluna: " + (p.getY() - BASE.y)));
        then(FALL_AT - GROW_TO - 6, "ainda caindo", p -> lost(p, 0, "tecla 7 cedo demais"));
        then(5, "tecla 7 acertou", p -> lost(p, COLUMN_POWER, "tecla 7"));
        then(30, "no chao sem dano", p -> require(p.onGround() && p.getHealth() == p.getMaxHealth() && !BastaoSkills.busy(p), "depois do tombo: " + p.getHealth()));

        then(30, "tirar a arma", p -> { fresh(p, 3); press(p, POLE); StyleWeapons.of(p).setItem(0, ItemStack.EMPTY); });
        then(8, "sem arma, sem estilo", p -> {
            require(!BastaoSkills.busy(p), "a skill continua sem a arma");
            require(StyleService.current(p) == null || StyleService.current(p).style() != StyleId.BASTAO || StyleService.current(p).phase().equals("OFF"), "ainda no estilo: " + StyleService.current(p));
        });
    }
}
