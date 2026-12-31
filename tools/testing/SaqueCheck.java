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
import static fightingarts.Saque.*;

/**
 * Joga o estilo sozinho e confere custo, dano e modos. Rodar: [fixtures:SaqueCheck] na mensagem do commit ou
 * gradlew :runQa -Pfixture=SaqueCheck. Os numeros vem de Saque.java: se voce mudar a tabela, o teste acompanha.
 * then(espera, "nome", acao): espera em ticks, depois roda a acao.
 */
final class SaqueCheck {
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
        if (!ok) throw new AssertionError("FA-SAQUE FAIL " + what);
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
    /** Por onde o jogador passou, tick a tick, desde o ultimo recomeco. */
    private static final StringBuilder WAY = new StringBuilder();

    private static void fresh(ServerPlayer p, double distance) {
        WAY.setLength(0);
        p.connection.teleport(BASE.x, BASE.y, BASE.z, 0, 0);
        p.setDeltaMovement(Vec3.ZERO);
        p.fallDistance = 0;
        SaqueSkills.reset(p);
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
        System.out.println(String.format(java.util.Locale.ROOT, "[QA] saque %s: %.2f armas, %.1f de dano", what, took, took * power(p)));
        require(Math.abs(took - swords) < .02, what + ": esperava " + swords + " e deu " + took);
    }

    private static void press(ServerPlayer p, int key) {
        int before = SantoryuSkills.energy(p);
        SaqueSkills.input(p, key);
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
            require(Saque.weapon(Saque.sample()), "sample() precisa passar em weapon()");
            require(new StyleWeaponSlot(p, 0).mayPlace(Saque.sample()), "a arma entra no primeiro encaixe");
            StyleWeapons.of(p).setItem(0, Saque.sample());
            require(StyleService.hasKit(p) && StyleService.equippedStyle(p) == StyleId.SAQUE, "a arma abre o estilo, mas abriu " + StyleService.equippedStyle(p));
            actor = p;
            left = 40;
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (actor == null || !ready || done) return;
            actor = e.getServer().getPlayerList().getPlayer(actor.getUUID());
            if (actor != null) WAY.append(String.format(java.util.Locale.ROOT, " %.1f/%.1f/%.0f", actor.getZ() - BASE.z, actor.getY() - BASE.y, actor.getXRot()));
            if (actor == null || --left > 0) return;
            Step step = STEPS.get(at);
            System.out.println("[QA] saque " + step.name);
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
                System.out.println("FA-REVIEW PASS Saque " + STEPS.size() + " steps");
                MC.stop();
            }
        });
    }

    private static void active(ServerPlayer p, StyleMode mode) {
        var s = StyleService.current(p);
        require(s != null && s.style() == StyleId.SAQUE && s.mode() == mode && s.phase().equals("ACTIVE"), "devia estar ativo em " + mode + ": " + s);
    }

    /** Como press, mas uma tecla a mais nao conta. */
    private static void voyage(ServerPlayer p, boolean held) {
        MC.execute(() -> MC.options.keyHotbarSlots[VOYAGE - 1].setDown(held));
        if (held) press(p, VOYAGE);
    }

    private static final int TX = 411, TZ = -276;
    private static int blocks;

    private static int count(ServerPlayer p, int low, net.minecraft.world.level.block.Block what) {
        int n = 0;
        for (var b : BlockPos.betweenClosed(396, low, -300, 428, 130, -262)) if (p.level().getBlockState(b).is(what)) n++;
        return n;
    }

    private static void clear(ServerPlayer p) {
        for (var b : BlockPos.betweenClosed(396, 105, -306, 428, 130, -256)) if (!p.level().getBlockState(b).isAir()) p.level().setBlock(b, Blocks.AIR.defaultBlockState(), 2 | 16 | 32);
    }

    private static void script() {
        then(1, "simples", p -> StyleService.toggle(p, StyleMode.SIMPLE));
        then(40, "simples so tem a viagem", p -> {
            active(p, StyleMode.SIMPLE);
            fresh(p, 2.2);
            SaqueSkills.input(p, RUSH);
            require(!SaqueSkills.busy(p), "skill comum aberta no simples");
            MC.execute(() -> MC.options.keyHotbarSlots[VOYAGE - 1].setDown(true));
            SaqueSkills.input(p, VOYAGE);
            require(SaqueSkills.peek(p).action() == VOYAGE, "viagem no simples");
        });
        then(SIMPLE_VOYAGE + 3, "viagem simples acabou", p -> {
            require(!SaqueSkills.busy(p), "a viagem simples nao acaba");
            require(p.position().distanceTo(BASE) > (heavy() ? 1 : 8), "andou " + p.position().distanceTo(BASE));
            voyage(p, false);
        });
        then(5, "comum", p -> { fresh(p, 3); StyleService.toggle(p, StyleMode.COMMON); });
        then(70, "golpe 1", p -> { active(p, StyleMode.COMMON); fresh(p, 2.2); StyleService.attack(p, false); });
        then(RECOVERY[1] + 1, "golpe 2", p -> { lost(p, BLOW_POWER[1], "golpe 1"); StyleService.attack(p, false); });
        then(RECOVERY[2] + 1, "golpe 3", p -> StyleService.attack(p, false));
        then(14, "combo inteiro", p -> lost(p, BLOW_POWER[1] + BLOW_POWER[2] + 2 * BLOW_POWER[3], "combo"));
        then(10, "lamina descansada", p -> fresh(p, 2.2));
        then(CALM_TICKS + 4, "golpe descansado", p -> { StyleService.attack(p, false); require(SaqueSkills.peek(p).keen(), "a lamina nao descansou"); });
        then(6, "vale mais", p -> lost(p, BLOW_POWER[1] * KEEN, "golpe descansado"));

        then(20, "tecla 1", p -> { fresh(p, 6); other.setPos(BASE.add(0, 0, 14)); press(p, RUSH); });
        then(RUSH_AT + 4, "tecla 1 parou no primeiro", p -> {
            lost(p, RUSH_POWER, "tecla 1");
            require(other.getHealth() == 500, "o de tras nao apanha");
            double z = p.getZ() - BASE.z;
            require(z > 3.4 && z < 5.6, "parou em " + z);
        });
        then(20, "tecla 1 sem alvo", p -> { fresh(p, 6); target.setPos(BASE.add(9, 0, 0)); press(p, RUSH); });
        then(RUSH_AT + 3, "tecla 1 anda tudo", p -> require(Math.abs(p.getZ() - BASE.z - RUSH_FAR[0]) < .9, "andou " + (p.getZ() - BASE.z)));
        then(20, "parede", p -> {
            fresh(p, 6);
            target.setPos(BASE.add(9, 0, 0));
            for (var b : BlockPos.betweenClosed(405, 105, -286, 417, 109, -286)) p.level().setBlockAndUpdate(b, Blocks.STONE.defaultBlockState());
            press(p, RUSH);
        });
        then(RUSH_AT + 3, "tecla 1 nao atravessa", p -> { require(p.getZ() < -286.2 && p.getZ() > -287.6, "parou em " + p.getZ()); clear(p); });
        then(20, "tecla 2", p -> { fresh(p, 2.4); other.setPos(BASE.add(0, 0, -9)); press(p, RETREAT); });
        then(5, "sem dano", p -> {
            float before = p.getHealth();
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().mobAttack(target), 6);
            require(p.getHealth() == before, "levou dano no meio da skill 2");
        });
        then(7, "tecla 2 cortou os dois lados", p -> {
            lost(p, FRONT_POWER, "tecla 2 na frente");
            require(Math.abs((500 - other.getHealth()) / power(p) - BEHIND_POWER) < .02, "atras deu " + (500 - other.getHealth()) / power(p));
            require(p.getZ() < BASE.z - 5.5, "recuou " + (BASE.z - p.getZ()));
        });
        then(20, "tecla 3", p -> { fresh(p, 3); p.connection.teleport(BASE.x, BASE.y, BASE.z, 0, 60); press(p, STOMP); });
        then(UP_AT + 3, "la em cima", p -> require(p.getY() > BASE.y + UP_FAR - 1, "altura " + (p.getY() - BASE.y)));
        then(STOMP_AT[0] - UP_AT, "tecla 3 acertou", p -> {
            lost(p, STOMP_SINGLE, "tecla 3");
            require(Math.abs(p.getY() - BASE.y) < .3 && p.getHealth() == p.getMaxHealth(), "pousou em " + p.getY() + " com " + p.getHealth());
        });
        then(20, "viagem", p -> { fresh(p, 3); target.setPos(BASE.add(9, 0, 0)); p.connection.teleport(BASE.x, BASE.y, BASE.z, 0, -6); voyage(p, true); });
        then(30, "a viagem voa e gasta", p -> {
            require(SaqueSkills.peek(p).action() == VOYAGE, "a viagem parou sozinha");
            require(p.getZ() - BASE.z > (heavy() ? 1 : 9), "andou " + (p.getZ() - BASE.z));
            int spent = 200 - SantoryuSkills.energy(p);
            // A energia continua voltando sozinha durante a viagem.
            require(spent >= 3 && spent <= 10, "gastou " + spent + " em um segundo e meio");
            int before = SantoryuSkills.energy(p);
            float health = p.getHealth();
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().mobAttack(target), 6);
            require(p.getHealth() == health && before - SantoryuSkills.energy(p) == 15, "o golpe devia achar o vulto");
            voyage(p, false);
        });
        then(6, "soltou a tecla", p -> require(!SaqueSkills.busy(p), "a viagem continua"));
        then(30, "saida da viagem", p -> { fresh(p, 9); p.connection.teleport(BASE.x, BASE.y + .5, BASE.z, 0, 0); voyage(p, true); });
        then(8, "clique na viagem", p -> StyleService.attack(p, false));
        then(EXIT_AT + 4, "corte de saida", p -> { require(500 - target.getHealth() >= power(p) * EXIT_POWER - 1, "a saida nao acertou: " + (500 - target.getHealth())); voyage(p, false); });
        // Combo: a segunda skill entra logo depois da primeira e vale um pouco menos.
        then(30, "emendar 1 com 3", p -> { fresh(p, 5); press(p, RUSH); });
        then(leaveAt(RUSH, 0, false) + 1, "1 virou 3", p -> press(p, STOMP));
        then(STOMP_AT[0] + 3, "1 e 3", p -> lost(p, RUSH_POWER + STOMP_SINGLE * chainShare(1), "tecla 1 e tecla 3"));

        then(30, "despertar", p -> { fresh(p, 3); SantoryuSkills.debugFillAwakening(p); StyleService.toggle(p, StyleMode.AWAKENED); });
        then(Saque.duration(StyleService.AWAKENING, StyleMode.AWAKENED) + 6, "tecla 1 desperta", p -> { active(p, StyleMode.AWAKENED); fresh(p, 6); press(p, RUSH); });
        then(RUSH_CLICK + 3, "tecla 1 desperta estourou", p -> lost(p, RUSH_POWER + BOOM_POWER, "tecla 1 desperta"));
        then(20, "tecla 2 desperta", p -> { fresh(p, 2.2); press(p, RETREAT); });
        then(SHAPE_AT[3] + 3, "tecla 2 desperta acertou", p -> lost(p, FRONT_POWER + java.util.Arrays.stream(SHAPE_POWER).sum(), "tecla 2 desperta"));
        then(20, "tecla 3 desperta", p -> { fresh(p, 2.4); p.connection.teleport(BASE.x, BASE.y, BASE.z, 0, 70); press(p, STOMP); });
        then(STOMP_AT[2] + 3, "tecla 3 desperta acertou", p -> lost(p, java.util.Arrays.stream(STOMP_POWER).sum(), "tecla 3 desperta"));
        // O servidor engasga e corre atras do tempo perdido: o teleporte nao pode voltar.
        then(20, "tecla 5 com o servidor atrasado", p -> {
            fresh(p, 6);
            try {
                Thread.sleep(1500);
            } catch (InterruptedException e) {
                throw new AssertionError(e);
            }
            press(p, ZIGZAG);
        });
        then(ZIG_CLICK + 3, "tecla 5 chegou", p -> require(p.getZ() - BASE.z > ZIG_FAR - 1.5, "atrasado, andou " + (p.getZ() - BASE.z) + " por" + WAY));
        then(40, "tecla 5", p -> { fresh(p, 6); press(p, ZIGZAG); });
        then(ZIG_CLICK + 3, "tecla 5 acertou", p -> {
            double took = (500 - target.getHealth()) / power(p);
            System.out.println("[QA] saque tecla 5: " + took + " armas");
            require(took >= ZIG_OPEN + ZIG_POWER - .02 && took <= ZIG_OPEN + 3 * ZIG_POWER + .02, "tecla 5 deu " + took);
            require(p.getZ() - BASE.z > ZIG_FAR - 1.5, "andou " + (p.getZ() - BASE.z) + " por" + WAY);
        });
        then(20, "tecla 6", p -> { fresh(p, 7); p.connection.teleport(BASE.x, BASE.y, BASE.z, 0, 8); press(p, FANGS); });
        then(FANGS_AT + 4, "tecla 6 prendeu", p -> { lost(p, FANGS_POWER, "tecla 6 subindo"); require(SantoryuSkills.stunned(target), "nao prendeu"); });
        then(BITE_AT - FANGS_AT, "tecla 6 mordeu", p -> lost(p, FANGS_POWER + BITE_POWER, "tecla 6"));

        then(30, "desistir da 7", p -> { fresh(p, 5); press(p, CUT); });
        then(12, "a energia volta", p -> {
            require(SaqueSkills.peek(p).action() == CUT && p.getY() > BASE.y + .8, "devia estar no ar: " + (p.getY() - BASE.y));
            SaqueSkills.input(p, GIVE_UP);
            require(SantoryuSkills.energy(p) == 200, "a energia ficou em " + SantoryuSkills.energy(p));
        });
        then(30, "linha curta nao corta", p -> { fresh(p, 5); press(p, CUT); });
        then(10, "linha curta", p -> {
            SaqueSkills.release(p, 0, 0, .1f, 0);
            SaqueSkills.release(p, Float.NaN, 0, 1, 0);
            require(SaqueSkills.peek(p).action() == CUT, "cortou com uma linha curta");
            SaqueSkills.input(p, GIVE_UP);
        });
        then(40, "tecla 7", p -> {
            fresh(p, 8);
            p.connection.teleport(BASE.x, BASE.y, BASE.z, 0, 0);
            // Torre oca de 5 por 5, com um bau la em cima e uma coluna de bedrock ao lado.
            for (int y = 0; y < 16; y++) for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++)
                if (Math.abs(x) == 2 || Math.abs(z) == 2 || y == 15) p.level().setBlock(new BlockPos(TX + x, 105 + y, TZ + z), Blocks.BRICKS.defaultBlockState(), 2);
            for (int y = 0; y < 12; y++) p.level().setBlock(new BlockPos(TX - 6, 105 + y, TZ), Blocks.BEDROCK.defaultBlockState(), 2);
            blocks = count(p, 105, Blocks.BRICKS);
            press(p, CUT);
        });
        then(18, "riscou", p -> {
            // O corte e quase deitado na altura dos olhos, e o jogador flutua. O alvo sobe junto.
            target.setNoGravity(true);
            target.moveTo(target.getX(), p.getY(), target.getZ());
            SaqueSkills.release(p, -.8f, -.2f, .8f, .2f); require(SaqueSkills.peek(p).action() == RELEASE, "nao cortou"); });
        then(CUT_AT + 10, "o alvo levou", p -> { lost(p, CUT_POWER, "tecla 7"); target.setNoGravity(false); });
        then(CUT_CLICK + 90, "a torre caiu", p -> {
            int left = count(p, 105, Blocks.BRICKS), bed = count(p, 105, Blocks.BEDROCK);
            System.out.println("[QA] saque torre: " + blocks + " tijolos antes, " + left + " depois");
            require(!SaqueCut.busy(), "o corte nao terminou");
            require(count(p, 112, Blocks.BRICKS) == 0, "a torre ainda esta de pe la em cima: " + count(p, 112, Blocks.BRICKS));
            require(left < blocks - 8 && left > blocks * .5, "sobraram " + left + " de " + blocks);
            require(bed == 12, "o corte passou pela bedrock");
            require(p.getPersistentData().getLong("fightingarts_saque_7") - p.level().getGameTime() > 4000, "a espera da 7 e curta");
            clear(p);
        });
        then(5, "sem permissao", p -> {
            fresh(p, 5);
            NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.BlockEvent.BreakEvent e) -> { if (guarded) e.setCanceled(true); });
            guarded = true;
            for (int y = 0; y < 9; y++) for (int x = -3; x <= 3; x++) p.level().setBlock(new BlockPos(TX + x, 105 + y, TZ), Blocks.BRICKS.defaultBlockState(), 2);
            press(p, CUT);
        });
        then(18, "riscou no protegido", p -> SaqueSkills.release(p, -1, 0, 1, 0));
        then(70, "nada mudou", p -> { require(count(p, 105, Blocks.BRICKS) == 63, "cortou lugar protegido: " + count(p, 105, Blocks.BRICKS)); guarded = false; clear(p); });

        then(30, "tirar a arma", p -> { fresh(p, 3); press(p, FANGS); StyleWeapons.of(p).setItem(0, ItemStack.EMPTY); });
        then(8, "sem arma, sem estilo", p -> {
            require(!SaqueSkills.busy(p), "a skill continua sem a arma");
            require(StyleService.current(p) == null || StyleService.current(p).style() != StyleId.SAQUE || StyleService.current(p).phase().equals("OFF"), "ainda no estilo: " + StyleService.current(p));
            require(p.getAttributeValue(Attributes.GRAVITY) > .05, "ficou sem peso");
        });
    }

    /** Dentro do pacote inteiro a maquina de teste nao da conta, e a viagem anda no tempo do cliente. */
    private static boolean heavy() { return "floodborn".equals(System.getenv("FA_STYLE")); }

    private static boolean guarded;
}
