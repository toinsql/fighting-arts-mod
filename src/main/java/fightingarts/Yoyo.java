package fightingarts;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Yo-yo: a arma, a tabela de numeros, os tempos, a fisica do balanco e as mensagens de rede. O cliente so manda qual tecla foi apertada. */
public final class Yoyo {
    // ---------------------------------------------------------------- a arma
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(FightingArts.MOD_ID);
    /** O Yo-yo do Grifo. Dano na mao 7, igual a espada de diamante, e e dele que saem todos os numeros abaixo. */
    public static final DeferredItem<SwordItem> WEAPON = ITEMS.register("yoyo_arma", () -> new SwordItem(Tiers.DIAMOND,
            new Item.Properties().attributes(SwordItem.createAttributes(Tiers.DIAMOND, 3, -2.4f))));

    /** Qual item abre o estilo. Para usar um item que ja existe, troque por: s.is(net.minecraft.world.item.Items.TRIDENT) */
    public static boolean weapon(ItemStack s) { return s.is(WEAPON.get()); }

    /** O item que os testes e as fotos equipam. Tem que passar em weapon(). */
    public static ItemStack sample() { return new ItemStack(WEAPON.get()); }

    // ---------------------------------------------------------------- relogio: vem dos clipes, escrito por tools/estilos/animar.py
    /**
     * Tempos em segundos.
     * @param draw    a arma esta na mao daqui em diante, ou -1
     * @param sheath  a arma esta na mao ate aqui, ou -1
     * @param hand    trechos em que a mao esquerda segura a bainha (so com bainha)
     * @param see     os mesmos trechos em primeira pessoa
     * @param slide   quando a ponta encosta na boca da bainha, na volta e na saida
     * @param impact  o instante do estouro do despertar, ou -1
     */
    public record Timing(double length, double draw, double sheath, double[] hand, double[] see, double[] slide, double impact) {
        private static double[] list(JsonObject o, String key) {
            if (!o.has(key)) return new double[0];
            var a = o.getAsJsonArray(key);
            double[] out = new double[a.size()];
            for (int i = 0; i < out.length; i++) out[i] = a.get(i).getAsDouble();
            return out;
        }

        private static double one(JsonObject o, String key) { return o.has(key) ? o.get(key).getAsDouble() : -1; }

        private static double within(double[] spans, double t, double soft) {
            double most = 0;
            for (int i = 0; i + 1 < spans.length; i += 2) most = Math.max(most, Math.min(ease((t - spans[i]) / soft), ease((spans[i + 1] - t) / soft)));
            return most;
        }

        /** Quanto a bainha esta na mao esquerda em vez da cintura, de 0 a 1. */
        public double held(double t) { return within(hand, t, .10); }

        public boolean seen(double t) { return within(see, t, 1e-4) > 0; }

        /** Quanto a bainha guia a lamina, de 0 a 1. */
        public double led(double t) {
            if (slide.length < 2) return 0;
            double in = slide[0] < 0 || sheath < 0 || t > sheath ? 0 : ease((t - slide[0]) / .08 + 1);
            double out = slide[1] < 0 || draw < 0 || t < draw ? 0 : ease((slide[1] - t) / .08 + 1);
            return Math.max(in, out);
        }
    }

    private static final Map<String, Timing> TIMINGS = new HashMap<>();
    static {
        try (var stream = Yoyo.class.getResourceAsStream("/assets/fightingarts/styles/yoyo_timing.json")) {
            JsonParser.parseReader(new InputStreamReader(Objects.requireNonNull(stream), StandardCharsets.UTF_8)).getAsJsonObject().entrySet().forEach(e -> {
                JsonObject o = e.getValue().getAsJsonObject();
                TIMINGS.put(e.getKey(), new Timing(Timing.one(o, "length"), Timing.one(o, "draw"), Timing.one(o, "sheath"),
                        Timing.list(o, "hand"), Timing.list(o, "see"), Timing.list(o, "slide"), Timing.one(o, "impact")));
            });
        } catch (java.io.IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    public static Timing timing(String clip) { return TIMINGS.get(clip); }

    public static double seconds(String phase, StyleMode mode) { return timing(EnxadaAnimationTiming.transition(phase, mode)).length; }

    /** Duracao da fase em ticks: o clipe mais uma pausa da camera. */
    static int duration(String phase, StyleMode mode) {
        int hold = phase.equals(StyleService.SIMPLE_DRAWING) || phase.equals("SHEATHING") ? 0 : phase.equals(StyleService.AWAKENING) ? 12 : 18;
        return (int) Math.ceil(seconds(phase, mode) * 20) + hold;
    }

    /** Tick do estouro do despertar. */
    static final int IMPACT = (int) Math.round(timing("enter_mode_full").impact * 20);

    public static double ease(double t) {
        double u = Math.clamp(t, 0, 1);
        return u * u * (3 - 2 * u);
    }

    // ---------------------------------------------------------------- tabela das skills
    /** Energia (o jogador tem 200) e recarga em ticks (20 = 1 segundo). */
    public record Move(int energy, int cooldown) {}

    public static final int SHIELD = 1, WALK = 2, LASSO = 3, LEAP = 4, MOON = 5, STORM = 6, GRIFFIN = 7;
    /**
     * Acoes que nao sao teclas. SLEEP = clique segurado, RETURN = ele volta, GUST = soltou a 1, UP = o yo-yo da 2 sobe, HELD = alguem no
     * laco, HURL = puxa ou joga, HOOKED = pendurado numa barra, PLANT = crava uma barra, SWAP = troca de arma, RIDE = em cima do grifo.
     */
    public static final int BASIC = 10, DIVE = 11, DIVE_LAND = 12, SLEEP = 13, RETURN = 14, GUST = 15, UP = 16, HELD = 17, HURL = 18,
            HOOKED = 19, PLANT = 20, SWAP = 21, RIDE = 22, PLUNGE = 23, CRASH = 24;
    /** O que o cliente manda alem das teclas 1 a 7. */
    public static final int HOLD_CLICK = 30, LET_CLICK = 31, LET_SHIELD = 32, FORM = 33, JUMP_OFF = 34;
    private static final Move[] MOVES = {null, new Move(35, 160), new Move(40, 180), new Move(30, 170), new Move(20, 90),
            new Move(90, 420), new Move(80, 440), new Move(180, 1800)};

    // ---------------------------------------------------------------- o Giro
    /** Quanto mais o yo-yo gira, mais longe e mais forte ele vai. Sobe acertando e balancando, cai quando ele para. */
    public static final double SPIN_MAX = 100, GALE = 60, SPIN_BLOW = 8, SPIN_SKILL = 6, SPIN_SLEEP = 3, SPIN_SWING = .9, SPIN_HURT = 20;
    private static final int SPIN_WAIT = 60;
    private static final double SPIN_LOSS = .3;
    /** O clique com o Giro cheio bate isto a mais. Da Ventania para cima as skills batem GALE_BONUS a mais. */
    static final double SPIN_BONUS = .3, GALE_BONUS = .15;
    /** O clique desperto. */
    static final double AWAKE_BLOW = 1.1;

    /** O Giro agora, a partir do ultimo valor e de quando ele mudou. O servidor e a HUD fazem a mesma conta. */
    public static double spin(double value, long at, double now) { return Math.max(0, value - SPIN_LOSS * Math.max(0, now - at - SPIN_WAIT)); }

    // ---------------------------------------------------------------- tempos, em ticks. Tem que bater com os clipes de tools/art/yoyo_poses.py
    /** Quantos ticks cada golpe do combo trava o proximo, e em qual ele acerta. O terceiro acerta de novo na volta. */
    static final int[] RECOVERY = {0, 9, 9, 17};
    public static final int[] BLOW_AT = {0, 3, 3, 5};
    public static final int BLOW_SWEEP = 2, BACK_AT = 10;
    /** Clique segurado: quanto o yo-yo aguenta dormindo, e quanto demora para voltar. */
    public static final int SLEEP_TICKS = 60, SLEEP_EVERY = 4, RETURN_TICKS = 9, RETURN_AT = 4;
    public static final int SHIELD_FROM = 5, SHIELD_TO = 50, SHIELD_EVERY = 5, GUST_AT = 4, TORNADO_TICKS = 30, TORNADO_EVERY = 5;
    public static final int WALK_FROM = 5, WALK_TO = 21, UP_AT = 4;
    public static final int THROW_AT = 6, LASSO_TICKS = 7, HELD_TICKS = 26, HURL_AT = 3;
    public static final int MOON_UP = 7, MOON_DROP = 20, MOON_AT = 26, MOON_BURST = 46, MOON_EVERY = 4;
    public static final int STORM_FROM = 10, STORM_EVERY = 6, STORM_HITS = 6, STORM_END = 46;
    public static final int MOUNT_AT = 26, RIDE_TICKS = 110, PLUNGE_TICKS = 32, VOLLEY_FROM = 8, VOLLEY_EVERY = 9, FEATHER_FLIGHT = 6;
    public static final int PLANT_AT = 2, HOOK_REST = 8, HOOK_ENERGY = 8, HOOK_TICKS = 500;
    /** Quanto dura cada skill em ticks: {normal, desperta}. */
    static final int[][] TICKS = {{0, 0}, {58, 58}, {WALK_TO + 2, WALK_TO + 2}, {20, 20}, {160, 160}, {60, 60}, {58, 58}, {MOUNT_AT + 2, MOUNT_AT + 2}};

    // ---------------------------------------------------------------- dano em vezes o dano da arma: {normal, desperto}
    static final double[] BLOW_POWER = {0, .75, .75, .95};
    static final double BACK_POWER = .5, SLEEP_POWER = .2, RETURN_POWER = .5, RETURN_MORE = .7, KICK_POWER = .8, DIVE_POWER = 2.2, BAR_POWER = .6;
    static final double[] SHIELD_POWER = {.26, .2}, WALK_POWER = {.8, .8}, UP_POWER = {1.7, 2.1};
    static final double TORNADO_POWER = .25, CUB_POWER = .2;
    static final double MOON_POWER = 2.8, GRIND_POWER = .4, BURST_POWER = 2.8, STORM_POWER = .5, STORM_LAST = 2.2;
    static final double FEATHER_POWER = .3, TALON_POWER = .8, CRASH_POWER = 6.2;
    static final int FEATHERS = 8;

    // ---------------------------------------------------------------- alcance em blocos. O desenho usa os mesmos numeros
    /** Ate onde vai cada clique: {sem giro, Ventania}. Igual a BasicArea.Blow.YOYO. */
    public static final double[][] BLOW_REACH = {{0, 0}, {5.2, 6.6}, {5.2, 6.6}, {7.2, 9}};
    public static final double SLEEP_RADIUS = 1.5, SHIELD_REACH = 3.6, CONE_REACH = 9, TORNADO_RADIUS = 2.6, TORNADO_SPEED = .48;
    public static final double WALK_SPEED = .85, WALK_RADIUS = 1.3, UP_RADIUS = 2.6, TRAIL_PULL = 4.5;
    public static final double[] LASSO_REACH = {16, 20};
    public static final double LASSO_RADIUS = .9, FUNNEL = 5;
    public static final int[] LASSO_MOST = {3, 6};
    public static final double MOON_RANGE = 18, MOON_RADIUS = 4.6, MOON_PULL = 7, STORM_RADIUS = 6, CRASH_RADIUS = 7, TALON_RADIUS = 2.6, VOLLEY_RANGE = 22;
    public static final double RIDE_SPEED = 1.05, PLUNGE_SPEED = 2.5;
    /** As barras: quantas, ate onde ele joga, ate onde o yo-yo alcanca e quanto cada uma sai da parede. */
    public static final int BARS = 6;
    public static final double BAR_RANGE = 32, HOOK_RANGE = 26, BAR_LENGTH = 1.1, BAR_FLIGHT = 2.6;

    public static Move move(int key) { return MOVES[key]; }

    /** Simples: so o salto e as barras. Comum: 1 a 4. Despertado: 1 a 7. */
    public static boolean enabled(StyleMode mode, int key) {
        return key >= 1 && key <= 7 && (key == LEAP || mode == StyleMode.AWAKENED || mode == StyleMode.COMMON && key <= 3);
    }

    // ---------------------------------------------------------------- combos
    static final int CHAIN_TICKS = 40, CHAIN_STUNS = 2, QUEUE_TICKS = 8, REPAID_BLOWS = 2;

    /** Cada skill diferente que ja pegou o mesmo alvo tira 12% da seguinte, ate um piso de 64%. */
    static double chainShare(int before) { return Math.max(.64, 1 - .12 * before); }

    /** A partir de que tick uma skill que ACERTOU pode virar outra: logo depois do ultimo impacto. */
    static int leaveAt(int action, int combo, boolean awake) {
        return switch (action) {
            case BASIC -> BLOW_AT[combo] + 2;
            case SLEEP -> 2;
            case RETURN -> RETURN_AT;
            case SHIELD -> SHIELD_FROM + 4;
            case GUST -> GUST_AT + 2;
            case UP -> UP_AT + 3;
            case HURL -> HURL_AT + 3;
            case MOON -> MOON_BURST + 3;
            case STORM -> STORM_END + 3;
            case CRASH -> 8;
            default -> Integer.MAX_VALUE;
        };
    }

    /** O que pode emendar mesmo sem acertar ninguem. */
    static boolean fliesAlone(int action) { return action == SLEEP || action == GUST; }

    // ---------------------------------------------------------------- as barras
    /** Uma barra cravada. at = onde ela encosta no bloco, face = para onde ela sai, from = de onde foi jogada, born = quando. */
    public record Bar(int id, BlockPos block, Direction face, Vec3 at, Vec3 from, long born) {
        public Vec3 way() { return Vec3.atLowerCornerOf(face.getNormal()); }

        /** Onde a linha segura. */
        public Vec3 tip() { return at.add(way().scale(BAR_LENGTH * .8)); }

        /** Ela demora o tempo do voo para chegar. */
        public double lands() { return born + from.distanceTo(at) / BAR_FLIGHT; }

        static void write(RegistryFriendlyByteBuf b, Bar v) {
            b.writeVarInt(v.id);
            b.writeBlockPos(v.block);
            b.writeEnum(v.face);
            b.writeVec3(v.at);
            b.writeVec3(v.from);
            b.writeLong(v.born);
        }

        static Bar read(RegistryFriendlyByteBuf b) { return new Bar(b.readVarInt(), b.readBlockPos(), b.readEnum(Direction.class), b.readVec3(), b.readVec3(), b.readLong()); }
    }

    /** Bloco cheio e firme serve, em qualquer face. Folha, vidro fino, cerca e planta nao. */
    public static boolean holds(net.minecraft.world.level.Level level, BlockPos at, Direction face) {
        var block = level.getBlockState(at);
        return !block.is(BlockTags.LEAVES) && block.isCollisionShapeFullBlock(level, at) && block.isFaceSturdy(level, at, face);
    }

    /** A barra que ele quer: a mais perto da mira, ou uma que esteja quase em cima dele. O servidor e a mira da tela usam a mesma conta. */
    public static Bar wanted(Player p, List<Bar> bars, int but) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        Bar best = null;
        double most = -9;
        for (Bar b : bars) {
            if (b.id == but) continue;
            Vec3 way = b.tip().subtract(eye);
            double far = way.length(), along = way.scale(1 / Math.max(.01, far)).dot(look), score = along - far * .004;
            if (far >= HOOK_RANGE || score <= most || !(along > .86 || far < 4.5 && way.y > .5)) continue;
            if (p.level().clip(new ClipContext(eye, b.tip(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() != HitResult.Type.MISS) continue;
            best = b;
            most = score;
        }
        return best;
    }

    // ---------------------------------------------------------------- o balanco, que a maquina do jogador calcula e o servidor confere
    public static Vec3 harness(Player p) { return p.position().add(0, p.getBbHeight() * .78, 0); }

    /**
     * Um tick pendurado. Tira o freio do ar que o jogo poe em todo mundo, deixa a gravidade agir e prende o corpo na ponta da linha.
     * @param v a velocidade que sobrou do tick passado
     */
    public static Vec3 swing(Vec3 at, Vec3 v, Vec3 anchor, double length) {
        Vec3 next = new Vec3(v.x / .91 * .996, v.y, v.z / .91 * .996);
        Vec3 out = at.add(next).subtract(anchor);
        double far = out.length();
        if (far > length) {
            Vec3 n = out.scale(1 / far);
            // So some a parte que estica a linha. O resto continua, e e isso que faz o arco.
            double away = next.dot(n);
            if (away > 0) next = next.subtract(n.scale(away));
            next = next.subtract(n.scale(Math.min(.6, Math.max(0, at.add(next).distanceTo(anchor) - length))));
        }
        double speed = next.length();
        return speed > 2.3 ? next.scale(2.3 / speed) : next;
    }

    /** Solta da barra: a velocidade do arco, um empurrao para onde ele olha e um pouco para cima. */
    public static Vec3 release(Vec3 v, Vec3 look, double spin) {
        double more = 1 + .2 * spin / SPIN_MAX;
        Vec3 keep = v.scale(1.12 * more), out = keep.add(look.multiply(1, .5, 1).scale(.42 * more));
        return new Vec3(out.x, Math.max(out.y, .2) + .32, out.z);
    }

    // ---------------------------------------------------------------- rede (nao precisa mexer)
    public static Consumer<Status> status = s -> {};
    public static Consumer<Fx> effects = f -> {};
    public static Consumer<Spot> spots = s -> {};
    public static Consumer<Bars> bars = b -> {};

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> id(String key) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "yoyo_" + key));
    }

    private record Input(int key) implements CustomPacketPayload {
        static final Type<Input> TYPE = id("input");
        static final StreamCodec<RegistryFriendlyByteBuf, Input> CODEC = StreamCodec.of((b, v) -> b.writeByte(v.key), b -> new Input(b.readByte()));
        public Type<Input> type() { return TYPE; }
    }

    /**
     * O que todos precisam saber do lutador.
     * @param ready quando cada tecla volta, @param sticks esta com os bastoes na mao, @param spin o Giro em spunAt, @param anchor e @param
     * length a linha presa numa barra
     */
    public record Status(UUID actor, int action, int combo, long start, long[] ready, boolean sticks, float spin, long spunAt, Vec3 anchor, float length) implements CustomPacketPayload {
        static final Type<Status> TYPE = id("state");
        static final StreamCodec<RegistryFriendlyByteBuf, Status> CODEC = StreamCodec.of((b, s) -> {
            b.writeUUID(s.actor);
            b.writeByte(s.action);
            b.writeByte(s.combo);
            b.writeLong(s.start);
            b.writeLongArray(s.ready);
            b.writeBoolean(s.sticks);
            b.writeFloat(s.spin);
            b.writeLong(s.spunAt);
            b.writeVec3(s.anchor);
            b.writeFloat(s.length);
        }, b -> new Status(b.readUUID(), b.readByte(), b.readByte(), b.readLong(), b.readLongArray(null, 8), b.readBoolean(), b.readFloat(), b.readLong(), b.readVec3(), b.readFloat()));
        public Type<Status> type() { return TYPE; }

        public double spin(double now) { return Yoyo.spin(spin, spunAt, now); }
    }

    /** Onde o yo-yo esta quando quem manda nele e o servidor: dormindo na ponta da linha, correndo no chao. Um por tick. */
    public record Spot(int actor, long tick, Vec3 at) implements CustomPacketPayload {
        static final Type<Spot> TYPE = id("spot");
        static final StreamCodec<RegistryFriendlyByteBuf, Spot> CODEC = StreamCodec.of((b, s) -> {
            b.writeInt(s.actor);
            b.writeLong(s.tick);
            b.writeVec3(s.at);
        }, b -> new Spot(b.readInt(), b.readLong(), b.readVec3()));
        public Type<Spot> type() { return TYPE; }
    }

    /** Todas as barras de um lutador. */
    public record Bars(UUID actor, List<Bar> all) implements CustomPacketPayload {
        static final Type<Bars> TYPE = id("bars");
        static final StreamCodec<RegistryFriendlyByteBuf, Bars> CODEC = StreamCodec.of((b, s) -> {
            b.writeUUID(s.actor);
            b.writeVarInt(s.all.size());
            s.all.forEach(x -> Bar.write(b, x));
        }, b -> {
            UUID who = b.readUUID();
            var all = new ArrayList<Bar>();
            for (int i = Math.min(64, b.readVarInt()); i > 0; i--) all.add(Bar.read(b));
            return new Bars(who, all);
        });
        public Type<Bars> type() { return TYPE; }
    }

    /** Efeitos que o servidor manda desenhar. Um nome novo entra aqui e ganha um case em YoyoVfx.start. */
    public enum Effect { SWING, BACK, NAP, SPARK, SPIN, DEFLECT, GUST, TORNADO, DOG, UP, LASSO, CATCH, TUG, HURL, BAR, DUD, DROPPED, HOOK, FLICK, KICK,
        LAUNCH, LANDING, MOON, BURST, STORM, SWEEP, CALL, MOUNT, FEATHER, PLUNGE, CRASH, SWAP, GALE, READY, COCOON, AWAKEN }

    /** @param n numero livre: qual golpe, qual repeticao. @param target id de quem apanha, ou -1. @param from e @param to lugares no mundo. */
    public record Fx(Effect kind, int actor, int target, long start, int duration, boolean awake, int n, Vec3 from, Vec3 to) implements CustomPacketPayload {
        static final Type<Fx> TYPE = id("effect");
        static final StreamCodec<RegistryFriendlyByteBuf, Fx> CODEC = StreamCodec.of((b, f) -> {
            b.writeEnum(f.kind);
            b.writeInt(f.actor);
            b.writeInt(f.target);
            b.writeLong(f.start);
            b.writeVarInt(f.duration);
            b.writeBoolean(f.awake);
            b.writeVarInt(f.n);
            b.writeVec3(f.from);
            b.writeVec3(f.to);
        }, b -> new Fx(b.readEnum(Effect.class), b.readInt(), b.readInt(), b.readLong(), b.readVarInt(), b.readBoolean(), b.readVarInt(), b.readVec3(), b.readVec3()));
        public Type<Fx> type() { return TYPE; }
    }

    /** O desenho do golpe de uma criatura que usa este estilo. slot = tecla, 0 = clique. A lista dela e SPINNER, em MobTechnique. */
    static Fx mob(int slot, int actor, int target, long now, boolean awake, int combo, Vec3 feet, Vec3 eye, Vec3 point) {
        return switch (slot) {
            case 1 -> new Fx(Effect.SPIN, actor, -1, now, 22, awake, 1, feet, Vec3.ZERO);
            case 2 -> new Fx(Effect.UP, actor, -1, now, 22, awake, 0, new Vec3(point.x, feet.y, point.z), Vec3.ZERO);
            case 3 -> new Fx(Effect.TUG, actor, target, now, 14, awake, 1, eye, point);
            case 4 -> new Fx(Effect.LANDING, actor, -1, now, 24, awake, 1, feet, Vec3.ZERO);
            default -> new Fx(Effect.SWING, actor, -1, now, 10, awake, combo + 1, Vec3.ZERO, Vec3.ZERO);
        };
    }

    public static void input(int key) { PacketDistributor.sendToServer(new Input(key)); }

    static void register(IEventBus bus) {
        ITEMS.register(bus);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.COMBAT) e.accept(WEAPON);
        });
        bus.addListener((RegisterPayloadHandlersEvent e) -> {
            var r = e.registrar("1");
            r.playToServer(Input.TYPE, Input.CODEC, (v, ctx) -> ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer p) YoyoSkills.input(p, v.key);
            }));
            r.playToClient(Status.TYPE, Status.CODEC, (v, ctx) -> ctx.enqueueWork(() -> status.accept(v)));
            r.playToClient(Fx.TYPE, Fx.CODEC, (v, ctx) -> ctx.enqueueWork(() -> effects.accept(v)));
            r.playToClient(Spot.TYPE, Spot.CODEC, (v, ctx) -> ctx.enqueueWork(() -> spots.accept(v)));
            r.playToClient(Bars.TYPE, Bars.CODEC, (v, ctx) -> ctx.enqueueWork(() -> bars.accept(v)));
        });
    }
}
