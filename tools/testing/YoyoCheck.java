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
import static fightingarts.Yoyo.*;

/**
 * Joga o estilo sozinho e confere custo, dano e modos. Rodar: [fixtures:YoyoCheck] na mensagem do commit ou
 * gradlew :runQa -Pfixture=YoyoCheck. Os numeros vem de Yoyo.java: se voce mudar a tabela, o teste acompanha.
 * then(espera, "nome", acao): espera em ticks, depois roda a acao.
 */
final class YoyoCheck {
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
        if (!ok) throw new AssertionError("FA-YOYO FAIL " + what);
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
        YoyoSkills.reset(p);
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
        System.out.println(String.format(java.util.Locale.ROOT, "[QA] yoyo %s: %.2f armas, %.1f de dano", what, took, took * power(p)));
        require(Math.abs(took - swords) < .02, what + ": esperava " + swords + " e deu " + took);
    }

    private static void press(ServerPlayer p, int key) {
        int before = SantoryuSkills.energy(p);
        YoyoSkills.input(p, key);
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
            require(Yoyo.weapon(Yoyo.sample()), "sample() precisa passar em weapon()");
            require(new StyleWeaponSlot(p, 0).mayPlace(Yoyo.sample()), "a arma entra no primeiro encaixe");
            StyleWeapons.of(p).setItem(0, Yoyo.sample());
            require(StyleService.hasKit(p) && StyleService.equippedStyle(p) == StyleId.YOYO, "a arma abre o estilo, mas abriu " + StyleService.equippedStyle(p));
            actor = p;
            left = 40;
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (actor == null || !ready || done) return;
            actor = e.getServer().getPlayerList().getPlayer(actor.getUUID());
            if (actor == null || --left > 0) return;
            Step step = STEPS.get(at);
            System.out.println("[QA] yoyo " + step.name);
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
                System.out.println("FA-REVIEW PASS Yoyo " + STEPS.size() + " steps");
                MC.stop();
            }
        });
    }

    private static void active(ServerPlayer p, StyleMode mode) {
        var s = StyleService.current(p);
        require(s != null && s.style() == StyleId.YOYO && s.mode() == mode && s.phase().equals("ACTIVE"), "devia estar ativo em " + mode + ": " + s);
    }

    /** Anda com o empurrao, mas nao sai sozinho do lugar. */
    private static Mob loose(ServerPlayer p, double x, double z) {
        var cow = cow(p, x, z);
        cow.setNoAi(false);
        cow.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        return cow;
    }

    private static void freshLoose(ServerPlayer p, double distance) {
        fresh(p, distance);
        target.discard();
        target = loose(p, 0, distance);
    }

    /** Perdeu mais ou menos isto: o Giro aumenta um pouco cada clique. */
    private static void about(ServerPlayer p, double swords, double slack, String what) {
        double took = (500 - target.getHealth()) / power(p);
        System.out.println(String.format(java.util.Locale.ROOT, "[QA] yoyo %s: %.2f armas, %.1f de dano", what, took, took * power(p)));
        require(Math.abs(took - swords) <= slack, what + ": esperava perto de " + swords + " e deu " + took);
    }

    private static int action(ServerPlayer p) { return YoyoSkills.peek(p).action(); }

    private static void fill(ServerPlayer p, int x1, int y1, int z1, int x2, int y2, int z2, net.minecraft.world.level.block.Block block) {
        for (var b : BlockPos.betweenClosed(x1, y1, z1, x2, y2, z2)) p.level().setBlockAndUpdate(b, block.defaultBlockState());
    }

    private static double y0;

    private static void script() {
        then(1, "simples", p -> StyleService.toggle(p, StyleMode.SIMPLE));
        then(40, "simples so tem o salto e as barras", p -> {
            active(p, StyleMode.SIMPLE);
            fresh(p, 4);
            YoyoSkills.input(p, WALK);
            require(!YoyoSkills.busy(p), "skill comum aberta no simples");
        });
        then(5, "comum", p -> StyleService.toggle(p, StyleMode.COMMON));
        then(70, "golpe 1", p -> { active(p, StyleMode.COMMON); fresh(p, 4.6); StyleService.attack(p, false); });
        then(RECOVERY[1] + 1, "golpe 2", p -> { about(p, BLOW_POWER[1], .03, "golpe 1"); StyleService.attack(p, false); });
        then(RECOVERY[2] + 1, "golpe 3", p -> StyleService.attack(p, false));
        then(15, "combo inteiro: o terceiro bate de novo na volta", p -> {
            about(p, BLOW_POWER[1] + BLOW_POWER[2] + BLOW_POWER[3] + BACK_POWER, .25, "combo");
            require(YoyoSkills.peek(p).spin() >= SPIN_BLOW * 3, "o Giro subiu: " + YoyoSkills.peek(p).spin());
        });
        then(20, "Ventania alcanca mais", p -> { fresh(p, 6.2); YoyoSkills.spin(p, SPIN_MAX); StyleService.attack(p, false); });
        then(8, "acertou de longe", p -> about(p, BLOW_POWER[1] * (1 + SPIN_BONUS), .05, "golpe na Ventania"));
        then(20, "clique segurado", p -> { fresh(p, 5); YoyoSkills.spin(p, 0); StyleService.attack(p, false); YoyoSkills.input(p, HOLD_CLICK); });
        then(24, "ele dorme na ponta da linha", p -> { require(action(p) == SLEEP, "devia estar dormindo: " + action(p)); YoyoSkills.input(p, LET_CLICK); });
        then(14, "e volta", p -> { require(action(p) == 0, "devia ter voltado: " + action(p)); about(p, 2, 1.1, "clique segurado"); });

        then(20, "tecla 1", p -> { fresh(p, 3); press(p, SHIELD); });
        then(20, "flecha na helice", p -> {
            var arrow = new net.minecraft.world.entity.projectile.Arrow(p.level(), BASE.x, BASE.y + 1.4, BASE.z + 9, new ItemStack(net.minecraft.world.item.Items.ARROW), null);
            arrow.setDeltaMovement(0, .05, -1.6);
            arrow.setBaseDamage(8);
            target.setPos(BASE.add(2, 0, 2.2));
            p.level().addFreshEntity(arrow);
        });
        then(36, "tecla 1 inteira", p -> {
            require(p.getHealth() == p.getMaxHealth(), "a helice devia segurar a flecha: vida " + p.getHealth());
            about(p, SHIELD_POWER[0] * 10, .3, "tecla 1");
        });
        then(20, "tecla 2", p -> { freshLoose(p, 5); press(p, WALK); });
        then(WALK_FROM + 14, "leva junto", p -> require(target.getZ() > BASE.z + 7, "devia ir junto: " + (target.getZ() - BASE.z)));
        then(14, "tecla 2 sobe", p -> {
            lost(p, WALK_POWER[0] + UP_POWER[0], "tecla 2");
            require(target.getY() > BASE.y + 1, "devia estar no alto: " + (target.getY() - BASE.y));
            require(other.getHealth() == 500, "so o caminho");
        });
        then(30, "tecla 3", p -> { freshLoose(p, 12); press(p, LASSO); });
        then(THROW_AT + LASSO_TICKS + 3, "no laco", p -> require(action(p) == HELD, "devia estar no laco: " + action(p)));
        then(HELD_TICKS + 24, "puxou, sem dano", p -> {
            lost(p, 0, "tecla 3");
            double ahead = target.getZ() - p.getZ();
            require(ahead > .9 && ahead < 4.8, "devia parar na frente dele: " + ahead);
        });
        then(30, "tecla 3 de novo", p -> { freshLoose(p, 9); p.setXRot(-8); target.setPos(BASE.add(0, .6, 9)); target.setNoGravity(true); press(p, LASSO); });
        then(THROW_AT + LASSO_TICKS + 4, "joga", p -> { require(action(p) == HELD, "devia estar no laco: " + action(p)); target.setNoGravity(false); YoyoSkills.input(p, LASSO); });
        then(20, "jogou", p -> require(target.distanceTo(p) > 13, "devia ir longe: " + target.distanceTo(p)));

        then(20, "R", p -> {
            fresh(p, 3);
            target.discard();
            fill(p, 404, 104, -276, 419, 120, -276, Blocks.STONE);
            fill(p, 404, 120, -290, 419, 120, -277, Blocks.STONE);
            fill(p, 399, 105, -286, 399, 112, -284, Blocks.OAK_LEAVES);
            YoyoSkills.input(p, FORM);
            require(YoyoSkills.peek(p).sticks(), "R pega os bastoes");
        });
        then(12, "barra na parede", p -> { p.setXRot(-10); StyleService.attack(p, false); });
        then(12, "cravou", p -> { require(YoyoSkills.bars(p).size() == 1, "uma barra na parede: " + YoyoSkills.bars(p).size()); });
        then(4, "folha nao segura", p -> { p.setYRot(62); p.setXRot(-8); StyleService.attack(p, false); });
        then(12, "so uma", p -> { require(YoyoSkills.bars(p).size() == 1, "folha segurou: " + YoyoSkills.bars(p).size()); p.setYRot(0); });
        for (int i = 0; i < 7; i++) {
            int n = i;
            then(12, "mais uma", p -> { p.setYRot(-24 + 7 * n); p.setXRot(-10 - 5 * n); StyleService.attack(p, false); });
        }
        then(14, "seis no maximo", p -> {
            require(YoyoSkills.bars(p).size() == BARS, "seis barras: " + YoyoSkills.bars(p).size());
            YoyoSkills.input(p, FORM);
            require(!YoyoSkills.peek(p).sticks(), "R devolve o yo-yo");
        });
        then(14, "o teto", p -> { YoyoSkills.input(p, FORM); p.setYRot(0); p.setXRot(-62); });
        then(12, "barra no teto", p -> StyleService.attack(p, false));
        then(14, "agarra", p -> {
            YoyoSkills.input(p, FORM);
            p.connection.teleport(BASE.x, BASE.y, BASE.z - 2, 0, -58);
            y0 = BASE.y;
        });
        then(14, "tecla 4 na barra", p -> { int before = SantoryuSkills.energy(p); YoyoSkills.input(p, LEAP); require(action(p) == HOOKED, "devia pendurar: " + action(p)); require(before - SantoryuSkills.energy(p) == HOOK_ENERGY, "custo da linha"); });
        for (int i = 0; i < 4; i++) then(8, "no balanco", p -> { System.out.println("[QA] balanco " + p.position().subtract(BASE) + " acao " + action(p)); y0 = Math.max(y0, p.getY()); });
        then(1, "solta", p -> { require(y0 > BASE.y + .6, "devia sair do chao: " + (y0 - BASE.y)); YoyoSkills.input(p, JUMP_OFF); require(action(p) != HOOKED, "devia soltar"); });
        then(50, "pousou inteiro", p -> { require(p.getHealth() == p.getMaxHealth(), "sem dano de queda: " + p.getHealth()); });
        // Pendurado e quase parado: um servidor comum expulsa quem fica 4 s no ar sem poder voar.
        then(20, "embaixo da barra", p -> { Vec3 tip = YoyoSkills.bars(p).getLast().tip(); p.connection.teleport(tip.x, BASE.y, tip.z, 0, -88); });
        then(14, "pendurado num servidor comum", p -> { p.getServer().setFlightAllowed(false); YoyoSkills.input(p, LEAP); require(action(p) == HOOKED, "devia pendurar: " + action(p)); });
        for (int i = 0; i < 12; i++) then(10, "pendurado", p -> System.out.println("[QA] pendurado " + p.position().subtract(BASE) + " acao " + action(p) + " chao " + p.onGround() + " barras " + YoyoSkills.bars(p).size()));
        then(10, "continua pendurado", p -> {
            require(action(p) == HOOKED && p.getY() > BASE.y + .6, "devia continuar na barra: " + action(p) + " " + p.position().subtract(BASE));
            YoyoSkills.input(p, JUMP_OFF);
        });
        then(50, "desceu da barra inteiro", p -> { p.getServer().setFlightAllowed(true); require(p.onGround() && p.getHealth() == p.getMaxHealth(), "sem dano de queda: " + p.getHealth()); });
        then(10, "quebra a parede", p -> { fresh(p, 3); fill(p, 404, 105, -276, 419, 120, -276, Blocks.AIR); fill(p, 404, 120, -290, 419, 120, -277, Blocks.AIR); });
        then(12, "as barras caem", p -> require(YoyoSkills.bars(p).isEmpty(), "sobrou barra no ar: " + YoyoSkills.bars(p).size()));

        then(10, "salto", p -> { fresh(p, 6); p.setXRot(-4); press(p, LEAP); });
        then(12, "no alto", p -> { require(p.getY() > BASE.y + 3, "altura " + (p.getY() - BASE.y)); StyleService.attack(p, false); });
        then(30, "pousou", p -> {
            require(p.onGround() && p.getHealth() == p.getMaxHealth(), "sem dano de queda");
            require(!YoyoSkills.busy(p), "o salto acabou");
        });
        then(20, "errar trava", p -> { fresh(p, 5); target.setPos(BASE.add(-9, 0, 5)); press(p, WALK); });
        then(8, "quem erra espera", p -> { YoyoSkills.input(p, LASSO); require(action(p) == WALK, "errou e ja trocou de skill: " + action(p)); });

        then(50, "despertar", p -> { fresh(p, 3); SantoryuSkills.debugFillAwakening(p); StyleService.toggle(p, StyleMode.AWAKENED); });
        then(Yoyo.duration(StyleService.AWAKENING, StyleMode.AWAKENED) + 6, "tecla 1 desperta", p -> { active(p, StyleMode.AWAKENED); fresh(p, 7); press(p, SHIELD); });
        then(16, "solta o tornado", p -> YoyoSkills.input(p, LET_SHIELD));
        then(44, "tornado", p -> about(p, .9, .75, "tecla 1 desperta, com o tornado passando"));
        then(20, "tecla 2 desperta", p -> { freshLoose(p, 5); press(p, WALK); });
        then(WALK_TO + 12, "filhote", p -> about(p, WALK_POWER[1] + UP_POWER[1] + CUB_POWER * 2, .5, "tecla 2 desperta"));
        then(40, "tecla 3 desperta", p -> { freshLoose(p, 12); target.setPos(BASE.add(3.5, 0, 12)); press(p, LASSO); });
        then(THROW_AT + LASSO_TICKS + 3, "o vento leva para o laco", p -> require(action(p) == HELD, "devia estar no laco: " + action(p)));
        then(HELD_TICKS + 24, "sem dano", p -> lost(p, 0, "tecla 3 desperta"));
        then(20, "tecla 5", p -> { fresh(p, 7); p.setXRot(12); press(p, MOON); });
        then(MOON_AT - 2, "a lua ainda cai", p -> lost(p, 0, "tecla 5 cedo demais"));
        then(MOON_BURST - MOON_AT + 6, "tecla 5 acertou", p -> about(p, MOON_POWER + GRIND_POWER * 4 + BURST_POWER, .1, "tecla 5"));
        then(30, "tecla 6", p -> { fresh(p, 4); press(p, STORM); });
        then(STORM_END + 4, "tecla 6 acertou", p -> about(p, STORM_POWER * STORM_HITS + STORM_LAST, .1, "tecla 6"));
        then(30, "tecla 7", p -> { fresh(p, 9); press(p, GRIFFIN); });
        then(MOUNT_AT + 24, "voando no grifo", p -> {
            require(action(p) == RIDE, "devia estar montado: " + action(p));
            System.out.println("[QA] grifo " + p.position().subtract(BASE) + " tirou " + (500 - target.getHealth()) / power(p));
            require(p.getY() > BASE.y + 2, "devia estar no ar: " + (p.getY() - BASE.y));
        });
        then(8, "mergulho", p -> { var c = target.position(); target.setPos(p.getX(), BASE.y, p.getZ() + 3); p.setXRot(70); StyleService.attack(p, false); require(action(p) == PLUNGE, "clique mergulha: " + action(p)); });
        then(PLUNGE_TICKS + 24, "caiu com o grifo", p -> {
            require(action(p) == 0, "devia ter acabado: " + action(p));
            require(p.getHealth() == p.getMaxHealth(), "sem dano de queda: " + p.getHealth());
            about(p, CRASH_POWER + 1.4, 1.6, "tecla 7");
        });

        then(30, "tirar a arma", p -> { fresh(p, 3); press(p, SHIELD); StyleWeapons.of(p).setItem(0, ItemStack.EMPTY); });
        then(8, "sem arma, sem estilo", p -> {
            require(!YoyoSkills.busy(p), "a skill continua sem a arma");
            require(StyleService.current(p) == null || StyleService.current(p).style() != StyleId.YOYO || StyleService.current(p).phase().equals("OFF"), "ainda no estilo: " + StyleService.current(p));
        });
    }
}
