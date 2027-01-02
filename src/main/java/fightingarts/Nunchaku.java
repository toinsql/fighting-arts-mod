package fightingarts;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Nunchaku: a arma, a tabela de numeros, os tempos e as mensagens de rede. O cliente so manda qual tecla foi apertada. */
public final class Nunchaku {
    // ---------------------------------------------------------------- a arma
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(FightingArts.MOD_ID);
    /** Rapido e leve: 6 de dano na mao e 2 golpes por segundo. */
    public static final DeferredItem<SwordItem> WEAPON = ITEMS.register("nunchaku_arma", () -> new SwordItem(Tiers.DIAMOND,
            new Item.Properties().attributes(SwordItem.createAttributes(Tiers.DIAMOND, 2, -2.0f))));
    /** O clone da tecla 6. */
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, FightingArts.MOD_ID);
    public static final DeferredHolder<EntityType<?>, EntityType<GhostEntity>> GHOST = ENTITIES.register("nunchaku_ghost", () ->
            EntityType.Builder.<GhostEntity>of(GhostEntity::new, MobCategory.MISC).sized(.6f, 1.8f).eyeHeight(1.62f).noSave().noSummon().fireImmune()
                    .clientTrackingRange(6).updateInterval(2).build("fightingarts:nunchaku_ghost"));

    /** Qual item abre o estilo. */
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
        try (var stream = Nunchaku.class.getResourceAsStream("/assets/fightingarts/styles/nunchaku_timing.json")) {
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

    /** Moinho (segura), Ciclone, Pisao, Helicoptero, Minhoca, Clones e O Ultimo Elo. */
    public static final int MILL = 1, CYCLONE = 2, STOMP = 3, LEAP = 4, WORM = 5, CLONES = 6, LINK = 7;
    /** Acoes que nao sao teclas. MILL_END = o floreio de quando solta a tecla 1. */
    public static final int BASIC = 10, DIVE = 11, DIVE_LAND = 12, MILL_END = 13;
    private static final Move[] MOVES = {null, new Move(20, 120), new Move(45, 200), new Move(45, 190), new Move(10, 120),
            new Move(85, 420), new Move(60, 440), new Move(180, 1600)};

    /** Quantos ticks cada golpe do combo trava o proximo: os dois primeiros sao os mais rapidos do mod. Posicao 0 nao existe. */
    static final int[] RECOVERY = {0, 5, 5, 9};
    /** Tick em que cada golpe do combo acerta. Tem que bater com o clipe hit1, hit2, hit3. */
    static final int[] BLOW_AT = {0, 2, 2, 4};
    static final double[] BLOW_POWER = {0, .50, .50, .85};

    /** Um quarto do moinho, em ticks: direita, frente, esquerda, frente. Cada quarto cobra MILL_COST de energia. */
    public static final int MILL_STEP = 4, MILL_MIN = 8, MILL_MAX = 48, MILL_COST = 5;
    static final double MILL_POWER = .36, DISC_POWER = .16;
    /** O corte circular que sai do moinho desperto: nasce pequeno e chega a este raio. */
    public static final double DISC_FROM = .9, DISC_TO = 3.0, DISC_SPEED = .62;
    public static final int DISC_LIFE = 12;

    /** Quanto dura cada skill em ticks: {normal, desperta}. */
    static final int[][] TICKS = {{0, 0}, {MILL_MAX, MILL_MAX}, {38, 47}, {25, 50}, {Integer.MAX_VALUE, Integer.MAX_VALUE}, {28, 28}, {17, 17}, {80, 80}};

    public static final int CYCLONE_IN = 4;
    static final int[] CYCLONE_AT = {8, 14, 20, 26};
    /** Desperto: os tres tombos no chao. Batem com skill2_awake. */
    public static final int[] DRAG_AT = {8, 18, 28}, CYCLONE_OUT = {30, 38};
    public static final double[] CYCLONE_RADIUS = {3.0, 5.5};
    static final double CYCLONE_POWER = .35, CYCLONE_END = 1.3, DRAG_POWER = .5, DRAG_END = 1.6;

    public static final int STRIKE_AT = 8, STOMP_AT = 14, FOOT_AT = 38;
    /** Desperto: quando cada fantasma pisa. */
    public static final int[] ECHO_STOMPS = {19, 24, 29};
    static final double[] STRIKE_POWER = {.6, .4}, STOMP_POWER = {2.0, 1.0};
    static final double ECHO_STOMP_POWER = .55, FOOT_POWER = 1.9;
    public static final double STOMP_RADIUS = 5, ECHO_STOMP_RADIUS = 3.9, FOOT_RADIUS = 4.6, FOOT_AHEAD = 4, RING_SPEED = .85;

    /**
     * Helicoptero: sobe RISE ticks a LIFT blocos por tick e depois so desliza, ate o jogador parar ou a energia acabar.
     * Gasta HOVER_COST de energia por segundo: a tecla paga o primeiro e dai em diante sai 1 a cada HOVER_TOLL ticks.
     * No Simples nao ha energia, e uma das cinco cargas vale HOVER_CHARGE ticks: as cinco duram o mesmo que a barra cheia.
     */
    public static final int HOVER_COST = 10, HOVER_TOLL = 20 / HOVER_COST, HOVER_CHARGE = 20 * SantoryuSkills.MAX_ENERGY / HOVER_COST / SantoryuSkills.SIMPLE_CHARGES;
    public static final int RISE = 7;
    public static final double LIFT = .34, GLIDE = .36;
    static final double DIVE_POWER = 1.9;

    /** Minhoca: o portal abre, ela sai, morde, mastiga no caminho, sobe e desaba. Ticks desde o comeco da skill. */
    public static final int PORTAL_AT = 6, BITE_AT = 12, CLIMB_AT = 36, CRASH_AT = 44, WORM_LIFE = 62;
    public static final int[] CHOMP_AT = {20, 28};
    static final double BITE_POWER = 1.2, CHOMP_POWER = .7, CRASH_POWER = 3.4, WORM_SPEED = .46;
    public static final double WORM_REACH = 12, CRASH_RADIUS = 2.8;

    public static final int VANISH_AT = 8, VANISH = 22, GHOSTS = 4, GHOST_LIFE = 200;
    static final double GHOST_POWER = .06;

    /** O Ultimo Elo: portais, mordida nas pontas, tres voltas por cima e o tombo. */
    public static final int LINK_PORTAL = 6, LINK_JOIN = 20, LINK_CRASH = 62, LINK_LIFE = 92;
    public static final int[] LINK_SWEEP = {28, 38, 48};
    public static final double LINK_RADIUS = 8.5, LINK_AHEAD = 5, LINK_BLAST = 5.5;
    static final double SWEEP_POWER = 1.0, LINK_POWER = 6.2;

    /** Ecos: cada clique que acerta guarda um fantasma, e a proxima skill solta todos para repetir o golpe. */
    public static final int ECHOES = 3;
    static final double ECHO_POWER = .35;

    public static Move move(int key) { return MOVES[key]; }

    /** Simples: so o helicoptero. Comum: 1 a 4. Despertado: 1 a 7. */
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
            case MILL -> MILL_MIN;
            case MILL_END -> 2;
            case CYCLONE -> CYCLONE_OUT[awake ? 1 : 0] + 2;
            case STOMP -> awake ? FOOT_AT + 3 : STOMP_AT + 4;
            case WORM -> 18;
            case CLONES -> VANISH_AT + 3;
            default -> Integer.MAX_VALUE;
        };
    }

    /** Skills que seguem sozinhas. Podem emendar mesmo sem acertar. */
    static boolean fliesAlone(int action) { return action == WORM || action == CLONES || action == MILL_END; }

    // ---------------------------------------------------------------- rede (nao precisa mexer)
    public static Consumer<Status> status = s -> {};
    public static Consumer<Fx> effects = f -> {};

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> id(String key) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "nunchaku_" + key));
    }

    private record Input(int key) implements CustomPacketPayload {
        static final Type<Input> TYPE = id("input");
        static final StreamCodec<RegistryFriendlyByteBuf, Input> CODEC = StreamCodec.of((b, v) -> b.writeByte(v.key), b -> new Input(b.readByte()));
        public Type<Input> type() { return TYPE; }
    }

    /** O que todos precisam saber do lutador: acao atual, golpe do combo, quando comecou, quando cada skill volta, ecos guardados e ate quando ele esta sumido. */
    public record Status(UUID actor, int action, int combo, long start, long[] ready, int echoes, long gone) implements CustomPacketPayload {
        static final Type<Status> TYPE = id("state");
        static final StreamCodec<RegistryFriendlyByteBuf, Status> CODEC = StreamCodec.of((b, s) -> {
            b.writeUUID(s.actor);
            b.writeByte(s.action);
            b.writeByte(s.combo);
            b.writeLong(s.start);
            b.writeLongArray(s.ready);
            b.writeByte(s.echoes);
            b.writeLong(s.gone);
        }, b -> new Status(b.readUUID(), b.readByte(), b.readByte(), b.readLong(), b.readLongArray(null, 8), b.readByte(), b.readLong()));
        public Type<Status> type() { return TYPE; }
    }

    /** Efeitos que o servidor manda desenhar. Um nome novo entra aqui e ganha um case em NunchakuVfx.start. */
    public enum Effect {
        SWING, MILL, DISC, DEFLECT, CYCLONE, DRAG, THROW, STRIKE, STOMP, FOOT, LAUNCH, LANDING, PORTAL, WORM, CRASH,
        VANISH, POP, LINK, LINK_CRASH, ECHO, GATHER, READY, AWAKEN
    }

    /** @param n numero livre: qual golpe, qual repeticao. @param from e @param to lugares no mundo. */
    public record Fx(Effect kind, int actor, long start, int duration, boolean awake, int n, Vec3 from, Vec3 to) implements CustomPacketPayload {
        static final Type<Fx> TYPE = id("effect");
        static final StreamCodec<RegistryFriendlyByteBuf, Fx> CODEC = StreamCodec.of((b, f) -> {
            b.writeEnum(f.kind);
            b.writeInt(f.actor);
            b.writeLong(f.start);
            b.writeVarInt(f.duration);
            b.writeBoolean(f.awake);
            b.writeVarInt(f.n);
            b.writeVec3(f.from);
            b.writeVec3(f.to);
        }, b -> new Fx(b.readEnum(Effect.class), b.readInt(), b.readLong(), b.readVarInt(), b.readBoolean(), b.readVarInt(), b.readVec3(), b.readVec3()));
        public Type<Fx> type() { return TYPE; }
    }

    /** O desenho do golpe de uma criatura que usa este estilo. slot = tecla, 0 = clique. A lista dela e STARTER, em MobTechnique. */
    static Fx mob(int slot, int actor, long now, boolean awake, int combo, Vec3 feet, Vec3 eye, Vec3 point) {
        return switch (slot) {
            case 1 -> new Fx(Effect.MILL, actor, now, 10, awake, 1, feet, point);
            case 2 -> new Fx(Effect.CYCLONE, actor, now, 16, awake, 1, feet, new Vec3(CYCLONE_RADIUS[0], 0, 0));
            case 3 -> new Fx(Effect.STOMP, actor, now, 22, awake, 0, feet, new Vec3(STOMP_RADIUS, 0, 0));
            case 4 -> new Fx(Effect.LANDING, actor, now, 20, awake, 1, feet, Vec3.ZERO);
            default -> new Fx(Effect.SWING, actor, now, 9, awake, combo + 1, feet, point);
        };
    }

    public static void input(int key) { PacketDistributor.sendToServer(new Input(key)); }

    static void register(IEventBus bus) {
        ITEMS.register(bus);
        ENTITIES.register(bus);
        bus.addListener((net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent e) -> e.put(GHOST.get(), GhostEntity.attributes().build()));
        NunchakuSkills.listen();
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.COMBAT) e.accept(WEAPON);
        });
        bus.addListener((RegisterPayloadHandlersEvent e) -> {
            var r = e.registrar("1");
            r.playToServer(Input.TYPE, Input.CODEC, (v, ctx) -> ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer p) NunchakuSkills.input(p, v.key);
            }));
            r.playToClient(Status.TYPE, Status.CODEC, (v, ctx) -> ctx.enqueueWork(() -> status.accept(v)));
            r.playToClient(Fx.TYPE, Fx.CODEC, (v, ctx) -> ctx.enqueueWork(() -> effects.accept(v)));
        });
    }
}
