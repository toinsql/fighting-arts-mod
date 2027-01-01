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
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Estilo de teste: a arma, a tabela de numeros, os tempos e as mensagens de rede. O cliente so manda qual tecla foi apertada. */
public final class Trovoada {
    // ---------------------------------------------------------------- a arma
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(FightingArts.MOD_ID);
    /** TROCAR: dano e velocidade. Dano na mao = 1 + 3 do diamante + o numero (aqui 3) = 7. Velocidade = 4 + o numero (aqui -2.4) = 1.6. */
    public static final DeferredItem<SwordItem> WEAPON = ITEMS.register("trovoada_arma", () -> new SwordItem(Tiers.DIAMOND,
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
        try (var stream = Trovoada.class.getResourceAsStream("/assets/fightingarts/styles/trovoada_timing.json")) {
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

    public static final int WAVE = 1, THRUST = 2, BLAST = 3, LEAP = 4, FLURRY = 5, CHANT = 6, FINISH = 7;
    /** Acoes que nao sao teclas. */
    public static final int BASIC = 10, DIVE = 11, DIVE_LAND = 12;
    /** TROCAR: os numeros de cada tecla. A posicao 0 nao existe. */
    private static final Move[] MOVES = {null, new Move(35, 150), new Move(50, 240), new Move(45, 200), new Move(20, 90),
            new Move(80, 400), new Move(60, 440), new Move(150, 1500)};

    /** Quantos ticks cada golpe do combo trava o proximo. Posicao 0 nao existe. */
    static final int[] RECOVERY = {0, 9, 10, 18};
    /** Tick em que cada golpe do combo acerta. Tem que bater com o clipe hit1, hit2, hit3. */
    static final int[] BLOW_AT = {0, 3, 3, 5};
    /** Quanto dura cada skill em ticks: {normal, desperta}. O salto acaba no chao. */
    static final int[][] TICKS = {{0, 0}, {16, 24}, {22, 22}, {22, 26}, {160, 160}, {40, 40}, {44, 44}, {44, 44}};
    /** Em que ticks cada skill acerta. O clipe skillN chega no golpe no mesmo tick (tick / 20 = segundos). */
    static final int[] WAVE_AT = {6, 10, 14}, FLURRY_AT = {8, 14, 20, 28}, CHANT_AT = {12, 22, 32};
    static final int THRUST_AT = 11, BLAST_AT = 10, FINISH_AT = 26;

    /** Dano em vezes o dano da arma: {normal, desperto}. Compare com docs/estilos/guia/09-EQUILIBRIO-E-COMBOS.md antes de mudar. */
    static final double[] WAVE_POWER = {2.4, 1.6}, THRUST_POWER = {3.6, 5}, BLAST_POWER = {2.6, 3.6}, FLURRY_POWER = {1, 1, 1.2, 3.2};
    static final double[] BLOW_POWER = {0, .9, .95, 1.4};
    static final double DIVE_POWER = 2.2, FINISH_POWER = 9;
    /** Alcance em blocos. O desenho usa os mesmos numeros. */
    public static final double WAVE_WIDE = 2.1, WAVE_SPEED = 1.7, BLAST_RADIUS = 3.6, CHANT_RADIUS = 9, FINISH_RADIUS = 7;
    public static final double[] THRUST_REACH = {12, 20};

    public static Move move(int key) { return MOVES[key]; }

    /** Simples: so o salto. Comum: 1 a 4. Despertado: 1 a 7. */
    public static boolean enabled(StyleMode mode, int key) {
        return key >= 1 && key <= 7 && (key == LEAP || mode == StyleMode.AWAKENED || mode == StyleMode.COMMON && key <= 3);
    }

    // ---------------------------------------------------------------- combos (nao precisa mexer)
    static final int CHAIN_TICKS = 40, CHAIN_STUNS = 2, QUEUE_TICKS = 8, REPAID_BLOWS = 2;

    /** Cada skill diferente que ja pegou o mesmo alvo tira 12% da seguinte, ate um piso de 64%. */
    static double chainShare(int before) { return Math.max(.64, 1 - .12 * before); }

    /** A partir de que tick uma skill que ACERTOU pode virar outra: logo depois do ultimo impacto. */
    static int leaveAt(int action, int combo, boolean awake) {
        return switch (action) {
            case BASIC -> BLOW_AT[combo] + 2;
            case WAVE -> awake ? WAVE_AT[2] + 3 : WAVE_AT[0] + 3;
            case THRUST -> THRUST_AT + 3;
            case BLAST -> BLAST_AT + 4;
            case FLURRY -> FLURRY_AT[3] + 3;
            case CHANT -> CHANT_AT[2] + 2;
            default -> Integer.MAX_VALUE;
        };
    }

    /** Skills cujo golpe sai da mao e segue sozinho. Podem emendar mesmo sem acertar. */
    static boolean fliesAlone(int action) { return action == WAVE || action == CHANT; }

    // ---------------------------------------------------------------- rede (nao precisa mexer)
    public static Consumer<Status> status = s -> {};
    public static Consumer<Fx> effects = f -> {};

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> id(String key) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "trovoada_" + key));
    }

    private record Input(int key) implements CustomPacketPayload {
        static final Type<Input> TYPE = id("input");
        static final StreamCodec<RegistryFriendlyByteBuf, Input> CODEC = StreamCodec.of((b, v) -> b.writeByte(v.key), b -> new Input(b.readByte()));
        public Type<Input> type() { return TYPE; }
    }

    /** O que todos precisam saber do lutador: acao atual, golpe do combo, quando comecou e quando cada skill volta. */
    public record Status(UUID actor, int action, int combo, long start, long[] ready) implements CustomPacketPayload {
        static final Type<Status> TYPE = id("state");
        static final StreamCodec<RegistryFriendlyByteBuf, Status> CODEC = StreamCodec.of((b, s) -> {
            b.writeUUID(s.actor);
            b.writeByte(s.action);
            b.writeByte(s.combo);
            b.writeLong(s.start);
            b.writeLongArray(s.ready);
        }, b -> new Status(b.readUUID(), b.readByte(), b.readByte(), b.readLong(), b.readLongArray(null, 8)));
        public Type<Status> type() { return TYPE; }
    }

    /** Efeitos que o servidor manda desenhar. Um nome novo entra aqui e ganha um case em TrovoadaVfx.start. */
    public enum Effect { SWING, WAVE, CHARGE, THRUST, BLAST, LAUNCH, LANDING, FLURRY, CHANT, GATHER, FINISH, READY, AWAKEN }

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
        Effect kind = switch (slot) {
            case 1 -> Effect.WAVE;
            case 2 -> Effect.THRUST;
            case 3 -> Effect.BLAST;
            case 4 -> Effect.LANDING;
            default -> Effect.SWING;
        };
        return new Fx(kind, actor, now, slot == 3 ? 24 : slot == 0 ? 9 : 14, awake, slot == 0 ? combo + 1 : slot == 4 ? 1 : 0, slot == 1 || slot == 2 ? eye : feet, slot == 3 ? new Vec3(3, 0, 0) : point);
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
                if (ctx.player() instanceof ServerPlayer p) TrovoadaSkills.input(p, v.key);
            }));
            r.playToClient(Status.TYPE, Status.CODEC, (v, ctx) -> ctx.enqueueWork(() -> status.accept(v)));
            r.playToClient(Fx.TYPE, Fx.CODEC, (v, ctx) -> ctx.enqueueWork(() -> effects.accept(v)));
        });
    }
}
