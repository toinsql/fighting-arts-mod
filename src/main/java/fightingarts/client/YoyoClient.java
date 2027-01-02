package fightingarts.client;

import com.mojang.blaze3d.systems.RenderSystem;
import fightingarts.FightingArts;
import fightingarts.MatterGrapple;
import fightingarts.Yoyo;
import fightingarts.SantoryuSkills;
import fightingarts.StyleId;
import fightingarts.StyleMode;
import fightingarts.StyleService;
import fightingarts.StyleState;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;
import static fightingarts.Yoyo.*;

/**
 * Teclas, o corpo pendurado na barra e em cima do grifo, camera das cenas, titulo e HUD. Nada aqui decide dano. O balanco e o voo sao
 * calculados aqui, na maquina do proprio jogador, para a linha nunca engasgar com a internet.
 */
public final class YoyoClient {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final ResourceLocation SEALS = ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "textures/gui/yoyo_seals.png");
    private static final Map<UUID, Status> STATES = new HashMap<>();
    /** Esta acao comecou na Ventania. */
    private static final Map<UUID, Boolean> GALES = new HashMap<>();
    private static final Map<UUID, List<Bar>> BARS = new HashMap<>();
    /** Os lugares por onde passou o yo-yo que o servidor guia, do mais velho ao mais novo. */
    private static final Map<Integer, ArrayDeque<Vec3>> TRACKS = new HashMap<>();
    private static final Map<Integer, Long> TRACKED = new HashMap<>();
    private static final Map<Integer, List<Integer>> CAUGHT = new HashMap<>();
    private static final Map<Integer, Vec3> THROWN = new HashMap<>(), MOONS = new HashMap<>();
    private static ClientLevel level;
    private static boolean leaping, shielding, pressed, spaceWas;
    /** A acao para a qual ja foi avisado que o clique esta apertado. */
    private static long pressedFor = -1;
    /** O balanco: qual gancho, quanto de linha, qual ja foi solto aqui, e a velocidade propria do voo. */
    private static long hook = -1, freed = -1;
    private static double length;
    private static Vec3 sail = Vec3.ZERO;
    /** Quando o Giro passou para a Ventania, para a HUD piscar. */
    private static long galedAt = -99;

    private YoyoClient() {}

    static void install() {
        Yoyo.status = s -> {
            world();
            if (level == null) return;
            var old = STATES.put(s.actor(), s);
            boolean fresh = old == null || old.action() != s.action() || old.start() != s.start();
            if (fresh) GALES.put(s.actor(), s.spin(s.start()) >= GALE);
            if (level.getPlayerByUUID(s.actor()) instanceof AbstractClientPlayer p && (fresh || old.combo() != s.combo() || s.sticks() != old.sticks())) YoyoAnimation.observe(p, s);
        };
        Yoyo.effects = f -> {
            world();
            note(f);
            YoyoVfx.start(f);
        };
        Yoyo.spots = s -> {
            world();
            if (level == null) return;
            var all = TRACKS.computeIfAbsent(s.actor(), x -> new ArrayDeque<>());
            Long last = TRACKED.put(s.actor(), level.getGameTime());
            if (last == null || level.getGameTime() - last > 8) all.clear();
            all.add(s.at());
            while (all.size() > 26) all.removeFirst();
        };
        Yoyo.bars = b -> {
            world();
            BARS.put(b.actor(), b.all());
        };
        YoyoStage.install();
        NeoForge.EVENT_BUS.addListener(YoyoClient::gauge);
        // Montado no grifo a camera recua: cabem as duas asas e a cauda nao passa na frente.
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent e) -> {
            var k = state(MC.player);
            if (k == null || level == null || k.action() != RIDE && k.action() != PLUNGE && k.action() != CRASH) return;
            double t = level.getGameTime() + (double) SkillEffects.partial() - k.start();
            e.setDistance(e.getDistance() * (float) (1 + .9 * (k.action() == RIDE ? ease(t / 12) : k.action() == PLUNGE ? 1 : 1 - ease((t - 14) / 16))));
        });
        // O ceu e o chao escurecem durante o despertar, para quem esta a ate 36 blocos.
        AwakeningAtmosphere.register((viewer, partial) -> {
            double amount = 0, impact = timing("enter_mode_full").impact();
            if (MC.level != null) for (var p : MC.level.players()) {
                var s = AnimationRenderer.STATES.get(p.getUUID());
                if (s == null || s.style() != StyleId.YOYO || !s.phase().equals(StyleService.AWAKENING)) continue;
                double t = (MC.level.getGameTime() + partial - s.phaseStart()) / 20;
                amount = Math.max(amount, NIGHT.influence(p.position().distanceTo(viewer)) * ease((t - .3) / .7) * ease((impact + 1.2 - t) / 1.0));
            }
            return NIGHT.sample(amount * .72, .5);
        });
    }

    /** O que o desenho do yo-yo precisa lembrar de cada aviso. */
    private static void note(Fx f) {
        switch (f.kind()) {
            case LASSO -> {
                THROWN.put(f.actor(), f.to());
                CAUGHT.remove(f.actor());
            }
            case CATCH -> CAUGHT.computeIfAbsent(f.actor(), x -> new ArrayList<>()).add(f.target());
            case MOON -> MOONS.put(f.actor(), f.to());
            case DROPPED -> YoyoStage.LOOSE.add(new YoyoStage.Loose(f.from(), f.to(), f.start(), f.n() == 0));
            case CRASH -> {
                if (level != null && level.getEntity(f.actor()) instanceof Entity e) YoyoStage.PARTING.add(new YoyoStage.Parting(f.from(), e.getYRot(), f.start(), f.awake()));
            }
            case GALE -> { if (MC.player != null && f.actor() == MC.player.getId()) galedAt = f.start(); }
            default -> {}
        }
    }

    /** Cor do ceu no despertar (vermelho, verde, azul de 0 a 1), raio e borda em blocos. */
    private static final AwakeningAtmosphere.Profile NIGHT = new AwakeningAtmosphere.Profile(new Vec3(0.16, 0.34, 0.56), 36, 9);

    private static void world() {
        if (level == MC.level) return;
        level = MC.level;
        STATES.clear();
        GALES.clear();
        BARS.clear();
        TRACKS.clear();
        TRACKED.clear();
        CAUGHT.clear();
        THROWN.clear();
        MOONS.clear();
        leaping = shielding = pressed = false;
        pressedFor = hook = freed = -1;
        YoyoModel.forget();
        YoyoStage.forget();
    }

    // ---------------------------------------------------------------- o que o desenho pergunta

    public static Status state(Entity p) { return p == null ? null : STATES.get(p.getUUID()); }

    static boolean gale(Entity p) { return GALES.getOrDefault(p.getUUID(), false); }

    static boolean awake(Entity p) {
        var s = AnimationRenderer.STATES.get(p.getUUID());
        return s != null && s.mode() == StyleMode.AWAKENED;
    }

    static List<Bar> bars(UUID p) { return BARS.getOrDefault(p, List.of()); }

    static Collection<Vec3> track(Entity p) { return TRACKS.getOrDefault(p.getId(), new ArrayDeque<>()); }

    /** O ultimo lugar que o servidor disse, andando liso de um para o outro. */
    static Vec3 spot(Entity p, double now) {
        var all = TRACKS.get(p.getId());
        if (all == null || all.isEmpty()) return p.position().add(p.getLookAngle());
        Vec3 last = all.getLast();
        var back = all.descendingIterator();
        back.next();
        return back.hasNext() ? back.next().lerp(last, Math.clamp(now - TRACKED.get(p.getId()), 0, 1)) : last;
    }

    /** Para onde o yo-yo da tecla 2 esta correndo. */
    static Vec3 heading(Entity p) {
        var all = TRACKS.get(p.getId());
        if (all == null || all.size() < 3) return Vec3.directionFromRotation(0, p.getYRot());
        var back = all.descendingIterator();
        Vec3 a = back.next(), b = a;
        for (int i = 0; i < 3 && back.hasNext(); i++) b = back.next();
        Vec3 way = a.subtract(b).multiply(1, 0, 1);
        return way.lengthSqr() < .01 ? Vec3.directionFromRotation(0, p.getYRot()) : way.normalize();
    }

    static List<Integer> caught(Entity p) { return List.copyOf(CAUGHT.getOrDefault(p.getId(), List.of())); }

    static Vec3 thrown(Entity p, Vec3 other) { return THROWN.getOrDefault(p.getId(), other); }

    static Vec3 moon(Entity p) { return MOONS.get(p.getId()); }

    /** As criaturas que lutam com este estilo agora. */
    static List<LivingEntity> fighters() {
        var out = new ArrayList<LivingEntity>();
        MobPresentation.each((e, f) -> { if (f.style() == StyleId.YOYO) out.add(e); });
        return out;
    }

    /** O golpe de uma criatura, contado como se fosse de um jogador. */
    static YoyoModel.Deed mobBlow(Entity e, double now) {
        if (!(e instanceof LivingEntity mob) || e instanceof net.minecraft.world.entity.player.Player) return null;
        var f = MobPresentation.current(mob);
        if (f == null || f.style() != StyleId.YOYO || now >= f.end() + 4) return null;
        return switch (f.action()) {
            case "basic" -> new YoyoModel.Deed(BASIC, f.combo() + 1, f.start(), false, false, Vec3.ZERO);
            case "helice" -> new YoyoModel.Deed(SHIELD, 0, f.start(), false, false, Vec3.ZERO);
            default -> null;
        };
    }

    static void changed(StyleState s) {
        if (s.style() == StyleId.YOYO && !s.phase().equals("OFF") && !s.phase().equals("SHEATHING")) return;
        if (MC.level != null && MC.level.getPlayerByUUID(s.playerId()) instanceof AbstractClientPlayer p) YoyoAnimation.forget(p);
    }

    public static boolean equipped() {
        var s = StyleClient.local();
        return s != null && s.style() == StyleId.YOYO && !s.phase().equals("OFF");
    }

    // ---------------------------------------------------------------- teclas

    /** Teclas 1 a 9. A 1 vale enquanto esta apertada. A 4 agarra a barra na hora, e no chao, sem barra, mira o salto ate soltar. */
    static void keys() {
        var s = StyleClient.local();
        var slots = MC.options.keyHotbarSlots;
        for (int i = 0; i < 9; i++) while (slots[i].consumeClick()) {
            int n = i + 1;
            if (!s.phase().equals("ACTIVE") || DefenseClient.localGuarding() || !enabled(s.mode(), n) || SlowView.slowed()) continue;
            if (n == LEAP && !grabs()) { leaping = true; continue; }
            if (n == SHIELD) shielding = true;
            input(n);
        }
        if (leaping && !slots[LEAP - 1].isDown()) {
            leaping = false;
            if (s.phase().equals("ACTIVE") && !DefenseClient.localGuarding()) input(LEAP);
        }
    }

    /** A tecla 4 agora seria a linha, e nao o salto. */
    private static boolean grabs() {
        var k = state(MC.player);
        return k != null && (k.sticks() || k.action() == HOOKED || !MC.player.onGround() || wanted() != null);
    }

    /** A barra que a tecla 4 agarraria. */
    static Bar wanted() {
        var k = state(MC.player);
        if (k == null || !equipped()) return null;
        int but = -1;
        var all = bars(MC.player.getUUID());
        if (k.action() == HOOKED) for (var b : all) if (b.tip().distanceToSqr(k.anchor()) < .01) but = b.id();
        return Yoyo.wanted(MC.player, all, but);
    }

    static boolean aiming() {
        var k = state(MC.player);
        return leaping && equipped() && k != null && k.action() == 0 && k.ready()[LEAP] <= level.getGameTime();
    }

    static void tick() {
        world();
        if (level == null || MC.player == null) return;
        boolean can = equipped() && MC.screen == null && MC.player.isAlive() && StyleClient.local().phase().equals("ACTIVE");
        if (leaping && !can) leaping = false;
        if (shielding && (!can || !MC.options.keyHotbarSlots[SHIELD - 1].isDown())) {
            shielding = false;
            if (MC.getConnection() != null) input(LET_SHIELD);
        }
        var k = state(MC.player);
        boolean down = can && MC.options.keyAttack.isDown();
        if (pressed && !down) {
            pressed = false;
            if (MC.getConnection() != null) input(LET_CLICK);
        } else if (down && k != null && k.action() == BASIC && k.start() != pressedFor && level.getGameTime() - k.start() >= 3) {
            pressed = true;
            pressedFor = k.start();
            input(HOLD_CLICK);
        }
    }

    // ---------------------------------------------------------------- o corpo

    private static void still(MovementInputUpdateEvent event) {
        var in = event.getInput();
        in.forwardImpulse = in.leftImpulse = 0;
        in.up = in.down = in.left = in.right = in.jumping = in.shiftKeyDown = false;
    }

    static void movement(MovementInputUpdateEvent event) {
        boolean space = event.getInput().jumping, tapped = space && !spaceWas;
        spaceWas = space;
        var k = state(MC.player);
        if (k == null || level == null || !equipped() || MC.player.getAbilities().flying) return;
        long age = level.getGameTime() - k.start();
        switch (k.action()) {
            case HOOKED -> swing(event, k, age, tapped);
            case RIDE -> ride(event, age);
            case PLUNGE -> {
                still(event);
                MC.player.setDeltaMovement(k.anchor().scale(PLUNGE_SPEED * ease((age + 1) / 4.0)));
            }
            case SHIELD, STORM, SLEEP -> {
                event.getInput().forwardImpulse *= k.action() == SHIELD ? .45f : .6f;
                event.getInput().leftImpulse *= k.action() == SHIELD ? .45f : .6f;
                if (k.action() != SLEEP) event.getInput().jumping = false;
            }
            default -> {}
        }
    }

    /** Um tick na ponta da linha. W, A, S e D embalam, agachar encolhe a linha ate ele girar na barra, pular solta. */
    private static void swing(MovementInputUpdateEvent event, Status k, long age, boolean jump) {
        var p = MC.player;
        var in = event.getInput();
        if (freed == k.start()) return;
        if (age < k.combo()) {
            // A linha ainda esta no ar: do chao ele ja da o pulinho.
            if (age <= 1 && p.onGround()) p.setDeltaMovement(p.getDeltaMovement().add(0, .42, 0));
            return;
        }
        if (hook != k.start()) {
            hook = k.start();
            length = k.length();
        }
        Vec3 v = p.getDeltaMovement(), at = harness(p), anchor = k.anchor(), look = p.getLookAngle();
        if (jump && age >= k.combo() + 2) {
            freed = k.start();
            p.setDeltaMovement(release(v, look, k.spin(level.getGameTime())));
            input(JUMP_OFF);
            still(event);
            return;
        }
        float ahead = in.forwardImpulse, aside = in.leftImpulse;
        boolean reel = in.shiftKeyDown;
        still(event);
        if (reel) length = Math.max(1.25, length - .36);
        else if (length < k.length() && length > 1.3) length = Math.min(k.length(), length + .05);
        v = v.add(MatterGrapple.swingInput(p, anchor, v, ahead, aside));
        if (reel && length < 1.9) {
            // Como um ginasta: uma volta inteira em cima da barra, cada vez mais rapida.
            Vec3 out = at.subtract(anchor).normalize(), across = Vec3.directionFromRotation(0, p.getYRot()).cross(new Vec3(0, 1, 0)), round = out.cross(across).normalize();
            double speed = v.dot(round);
            if (speed < .78) v = v.add(round.scale(Math.min(.16, .78 - speed)));
        }
        p.setDeltaMovement(Yoyo.swing(at, v, anchor, length));
    }

    /** O voo: o grifo vai para onde ele olha. Para a frente acelera, para tras freia, e ele nao raspa no chao sozinho. */
    private static void ride(MovementInputUpdateEvent event, long age) {
        var p = MC.player;
        float ahead = event.getInput().forwardImpulse, aside = event.getInput().leftImpulse;
        still(event);
        if (age <= 0) sail = p.getDeltaMovement();
        Vec3 look = p.getLookAngle(), x = Vec3.directionFromRotation(0, p.getYRot()).cross(new Vec3(0, 1, 0));
        double rise = 1 - ease(age / 12.0);
        Vec3 want = look.scale(RIDE_SPEED * (ahead > 0 ? 1.22 : ahead < 0 ? .5 : 1) * (1 - .6 * rise)).add(x.scale(-aside * .35)).add(0, .85 * rise, 0);
        if (p.horizontalCollision) sail = sail.multiply(.5, 1, .5).add(0, .12, 0);
        sail = sail.lerp(want, .17);
        var floor = level.clip(new net.minecraft.world.level.ClipContext(p.position(), p.position().add(0, -2.2, 0), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.ANY, p));
        if (floor.getType() != net.minecraft.world.phys.HitResult.Type.MISS) sail = new Vec3(sail.x, Math.max(sail.y, .28 * (1 - floor.getLocation().distanceTo(p.position()) / 2.2)), sail.z);
        p.setDeltaMovement(sail);
    }

    /** Skills em que o jogador nao anda. O servidor tambem segura com still(). */
    static boolean lock() {
        var k = state(MC.player);
        if (k == null || !equipped() || level == null) return false;
        long age = level.getGameTime() - k.start();
        return switch (k.action()) {
            case MOON -> age < MOON_AT + 2;
            case GRIFFIN -> true;
            case CRASH -> age < 12;
            case LASSO -> age < THROW_AT + 2 && MC.player.onGround();
            default -> false;
        };
    }

    // ---------------------------------------------------------------- cenas
    /** Lugar da camera nas cenas de entrada: angulo em volta do jogador, distancia, altura. t em segundos. */
    static double[] camera(float heading, Vec3 feet, StyleState s, double t) {
        double angle = heading, distance, focus, rise, shake = 0, lift = 0;
        if (s.phase().equals(StyleService.AWAKENING)) {
            double hit = timing("enter_mode_full").impact(), near = ease(t / (hit * .8)), after = ease((t - hit) / 1.1);
            angle += 40 - 70 * ease(t / hit) + 20 * after;
            distance = 4.4 - 1.1 * near + 2.3 * after;
            focus = 1.0 + .15 * near;
            // Depois do estouro a camera recua e olha para cima: o grifo esta em pe atras dele.
            rise = .9 - .6 * near - .5 * after;
            lift = 1.6 * after;
            if (t >= hit) shake = 1 - ease((t - hit) / .5);
        } else if (s.phase().equals("UPGRADING")) {
            double k = ease(t / 1.2);
            angle += 48 * (1 - k) - 14;
            distance = 2.9 + .5 * Math.sin(k * Math.PI);
            focus = 1.05;
            rise = .45;
        } else {
            double draw = timing("enter_mode_common").draw(), turn = ease(t / 1.4), flash = ease((t - draw + .05) / .14);
            // Comeca no yo-yo que cai, sobe com o berco e abre para caber a volta ao mundo.
            double low = ease((t - draw) / .2) * (1 - ease((t - 1.7) / .35)), loop = ease((t - 1.75) / .25) * (1 - ease((t - 2.45) / .3));
            angle += 52 - 74 * turn + 22 * flash + 26 * loop;
            distance = 3.0 + .4 * turn - .9 * low + 1.1 * loop;
            // O nome entra em cima: a camera olha um pouco para o alto e a cabeca fica livre.
            lift = .55 * flash;
            focus = 1.14 - .34 * low;
            rise = .30 + .2 * turn - .22 * low;
            if (t >= 2.4) shake = .35 * (1 - ease((t - 2.4) / .2));
        }
        double yaw = Math.toRadians(angle);
        rise += Math.sin(t * 121) * shake * .10;
        return new double[]{feet.x - Math.sin(yaw) * distance, feet.y + focus + rise, feet.z + Math.cos(yaw) * distance,
                angle + 180 + Math.sin(t * 93) * shake * 2.1, Math.toDegrees(Math.atan2(rise - lift, distance))};
    }

    /** Folha de icones: 4 colunas e 2 linhas de 32 pixels. 0 a 6 sao as teclas 1 a 7 e 7 e o emblema. */
    private static void icon(GuiGraphics g, int cell, int x, int y, int size) {
        RenderSystem.enableBlend();
        g.blit(SEALS, x, y, size, size, cell % 4 * 32, cell / 4 * 32, 32, 32, 128, 64);
    }

    /** Emblema e nome do estilo no fim da cena. */
    static void title(GuiGraphics g, StyleState s, double t) {
        boolean wake = s.phase().equals(StyleService.AWAKENING);
        double length = seconds(s.phase(), s.mode()), end = wake ? timing("enter_mode_full").impact() + .12 : length - (s.phase().equals("UPGRADING") ? .35 : .75);
        float a = (float) (ease((t - end) / .18) * ease((length + (wake ? .6 : .9) - t) / .35));
        if (a < .04) return;
        int x = g.guiWidth() / 2, y = g.guiHeight() / 10 + 6, slide = (int) (7 * (1 - ease((t - end) / .25)));
        var name = Component.translatable(wake ? "fightingarts.yoyo.awake" : "fightingarts.yoyo.name");
        int half = MC.font.width(name) / 2, light = CombatHud.light(StyleId.YOYO), accent = CombatHud.accent(StyleId.YOYO);
        g.setColor(1, 1, 1, a);
        icon(g, 7, x - 20, y - 6 - slide, 40);
        g.setColor(1, 1, 1, 1);
        int reach = (int) (54 * ease((t - end - .05) / .4)), color = (int) (a * 190) << 24 | (wake ? accent : light);
        g.fill(x - half - 8 - reach, y + 40, x - half - 8, y + 41, color);
        g.fill(x + half + 8, y + 40, x + half + 8 + reach, y + 41, color);
        g.drawCenteredString(MC.font, name, x, y + 36, (int) (a * 255) << 24 | (wake ? accent : light));
    }

    // ---------------------------------------------------------------- HUD
    static List<CombatHud.Skill> row(StyleState style, SantoryuSkills.Status shared, double now) {
        var row = new ArrayList<CombatHud.Skill>();
        var k = state(MC.player);
        if (k == null) return row;
        boolean simple = style.mode() == StyleMode.SIMPLE;
        for (int key = 1; key <= 7; key++) {
            if (!enabled(style.mode(), key)) continue;
            int cell = key - 1;
            row.add(new CombatHud.Skill(key, (g, x, y, size) -> icon(g, cell, x - 2, y - 2, size + 4), Math.max(0, k.ready()[key] - now), move(key).cooldown(),
                    simple ? "" : Integer.toString(move(key).energy()), simple ? shared.hasSimpleCharge(now) : shared.energy() >= move(key).energy(),
                    k.action() == key || key == switch (k.action()) {
                        case GUST -> SHIELD;
                        case UP -> WALK;
                        case HELD, HURL -> LASSO;
                        case DIVE, HOOKED -> LEAP;
                        case RIDE, PLUNGE, CRASH -> GRIFFIN;
                        default -> 0;
                    }));
        }
        return row;
    }

    /** O que esta na mao, e quantos bastoes ainda da para cravar. */
    static void tools(List<CombatHud.Tool> tools, double now) {
        var k = state(MC.player);
        if (k == null) return;
        tools.add(new CombatHud.Tool((g, x, y, size) -> {
            RenderSystem.enableBlend();
            g.blit(TOOLS, x - 1, y - 1, size + 2, size + 2, k.sticks() ? 16 : 0, 0, 16, 16, 32, 16);
        }, "R", 1, true, left(MC.player), 0, 0));
    }

    private static int left(Entity p) { return Yoyo.BARS - bars(p.getUUID()).size(); }

    private static final ResourceLocation TOOLS = ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "textures/gui/yoyo_tools.png");
    private static final int TICKS_SHOWN = 22;

    /**
     * O Giro, em arco embaixo da mira: cada risco e um pedaco, e o risco maior marca onde a Ventania comeca. Fica colado na mira porque e
     * para la que o jogador olha. Vazio e sem barra por perto ele quase some.
     */
    private static void gauge(RenderGuiEvent.Post e) {
        if (MC.player == null || level == null || MC.options.hideGui || MasterClient.staged() || !equipped() || !StyleClient.local().phase().equals("ACTIVE")) return;
        var k = state(MC.player);
        if (k == null) return;
        var g = e.getGuiGraphics();
        double now = level.getGameTime() + (double) e.getPartialTick().getGameTimeDeltaPartialTick(false), spin = k.spin(now), flash = 1 - ease((now - galedAt) / 14);
        boolean awake = StyleClient.local().mode() == StyleMode.AWAKENED, gale = spin >= GALE;
        int light = CombatHud.light(StyleId.YOYO) & 0xffffff, accent = CombatHud.accent(StyleId.YOYO) & 0xffffff;
        float cx = g.guiWidth() / 2f, cy = g.guiHeight() / 2f;
        RenderSystem.enableBlend();
        var pose = g.pose();
        for (int i = 0; i < TICKS_SHOWN; i++) {
            double part = (i + .5) / TICKS_SHOWN * SPIN_MAX;
            boolean full = part <= spin, mark = part >= GALE && part - SPIN_MAX / TICKS_SHOWN < GALE;
            // Cheio, o arco gira de leve: e o yo-yo que nao para.
            double wave = gale ? .5 + .5 * Math.sin(now * .55 - i * .6) : 0;
            int alpha = full ? 215 + (int) (40 * wave) : mark ? 110 : spin > 0 ? 54 : 42;
            int color = full ? gale ? wave > .75 ? 0xffffff : accent : awake ? accent : light : 0x9fc0d4;
            pose.pushPose();
            pose.translate(cx, cy, 0);
            pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees((float) (112 - 224.0 * i / (TICKS_SHOWN - 1) + 180)));
            float r = (float) (16 + 2.5 * flash + .6 * wave);
            pose.translate(0, -r, 0);
            g.fill(-1, mark ? -6 : -4, 1, 0, Math.max(40, alpha) << 24 | color);
            if (full) g.fill(-1, -1, 0, 0, 0xa0ffffff);
            pose.popPose();
        }
        // A barra que a tecla 4 agarra agora.
        if (wanted() != null) {
            int c = 0xe0000000 | accent;
            g.fill((int) cx - 9, (int) cy - 9, (int) cx - 5, (int) cy - 8, c);
            g.fill((int) cx - 9, (int) cy - 9, (int) cx - 8, (int) cy - 5, c);
            g.fill((int) cx + 5, (int) cy - 9, (int) cx + 9, (int) cy - 8, c);
            g.fill((int) cx + 8, (int) cy - 9, (int) cx + 9, (int) cy - 5, c);
        }
    }
}
