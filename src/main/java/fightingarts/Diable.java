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
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Perna Negra: o item, a tabela de numeros, os tempos e as mensagens de rede. Luta so com as pernas, inspirada no Sanji de One Piece:
 * as maos ficam no bolso, e no despertar ele gira ate a perna pegar fogo. Os desenhos sao todos deste mod. O cliente so manda qual
 * tecla foi apertada.
 */
public final class Diable {
    // ---------------------------------------------------------------- a arma
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(FightingArts.MOD_ID);
    /** O sapato de cozinheiro so abre o estilo. Quem bate e a perna, e nada aparece na mao. */
    public static final DeferredItem<Item> WEAPON = ITEMS.registerSimpleItem("diable_arma", new Item.Properties().stacksTo(1));

    /** Qual item abre o estilo. */
    public static boolean weapon(ItemStack s) { return s.is(WEAPON.get()); }

    /** O item que os testes e as fotos equipam. Tem que passar em weapon(). */
    public static ItemStack sample() { return new ItemStack(WEAPON.get()); }

    /** Dano de um chute. Forca e fraqueza contam. */
    static double power(ServerPlayer p) { return Math.max(1, 6 + SantoryuSkills.swordDamage(p, ItemStack.EMPTY)); }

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
        try (var stream = Diable.class.getResourceAsStream("/assets/fightingarts/styles/diable_timing.json")) {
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

    public static final int MOUTON = 1, CONCASSE = 2, HACHIS = 3, LEAP = 4, PARTY = 5, WHEEL = 6, IFRIT = 7;
    /** Acoes que nao sao teclas: o combo, o chute do ar, as duas chegadas e o golpe que fecha o Ifrit. */
    public static final int BASIC = 10, DIVE = 11, DIVE_LAND = 12, STOMP = 13, BURST = 14;
    private static final Move[] MOVES = {null, new Move(30, 150), new Move(35, 190), new Move(35, 200), new Move(20, 90),
            new Move(85, 420), new Move(60, 440), new Move(180, 1800)};

    /** Quantos ticks cada golpe do combo trava o proximo. Posicao 0 nao existe. */
    static final int[] RECOVERY = {0, 7, 9, 17};
    /** Tick em que cada golpe do combo acerta. Tem que bater com o clipe hit1, hit2, hit3. */
    static final int[] BLOW_AT = {0, 3, 3, 5};
    /** Quanto dura cada tecla em ticks: {normal, desperta}. O Concasse e o Sky Walk acabam no chao. */
    public static final int[][] TICKS = {{0, 0}, {26, 28}, {60, 60}, {32, 36}, {160, 160}, {54, 54}, {36, 36}, {60, 60}};

    // Em que ticks cada skill acerta. O clipe chega no golpe no mesmo tick (tick / 20 = segundos).
    /** 1: pescoco, costelas, Mouton Shot. Desperta: pescoco, costelas, e o Flambage Shot solta o corte de fogo. */
    public static final int[][] MOUTON_AT = {{5, 9, 17}, {4, 8, 17}};
    static final double MOUTON_REACH = 3.4, MOUTON_DASH = 7;
    public static final double SLASH_WIDE = 1.7, SLASH_SPEED = 1.5;
    public static final int SLASH_TICKS = 10;
    /** 2: quando sai do chao e quando a perna desce. Desperta sobe mais. */
    public static final int CONCASSE_UP = 3;
    public static final int[] CONCASSE_DOWN = {13, 17};
    static final double[] CONCASSE_HIGH = {3.2, 6};
    public static final double[] CONCASSE_RADIUS = {3.2, 4.4};
    /** O chao que fica em brasa depois do Concasse desperto: quantas mordidas, de quantos em quantos ticks. */
    public static final int EMBERS = 4, EMBER_STEP = 10;
    /** 3: primeiro chute, de quantos em quantos ticks, quantos, e o ultimo. */
    public static final int HACHIS_AT = 5, HACHIS_STEP = 2;
    public static final int[] HACHIS_KICKS = {8, 10}, HACHIS_END = {23, 27};
    public static final double[] HACHIS_REACH = {3.8, 5.6};
    /** 4: quantos chutes no ar cabem num salto {simples, comum, desperto} e o que cada um gasta. */
    public static final int[] SKY = {3, 5, 7};
    static final int SKY_ENERGY = 3, SKY_WAIT = 5;
    /** 5: o tornado. */
    public static final int PARTY_AT = 8, PARTY_STEP = 5, PARTY_KICKS = 7, PARTY_END = 43;
    public static final double PARTY_RADIUS = 4.2, PARTY_PULL = 7;
    /** 6: decola, pedala, e da o coice. */
    public static final int WHEEL_UP = 5, WHEEL_AT = 7, WHEEL_STEP = 2, WHEEL_KICKS = 6, GRILL_AT = 24;
    /** 7: some, passa tres vezes, aparece, e o chute entra BURST_AT ticks depois. */
    public static final int IFRIT_OFF = 24, IFRIT_BACK = 47, BURST_AT = 3, BURST_TICKS = 48;
    public static final int[] PASS_AT = {29, 35, 41};
    public static final double BURST_FAR = 12, BURST_WIDE = 2.6, IFRIT_SEEK = 18;
    /** Quanto tempo o fogo continua azul depois do 7, e quanto a mais ele queima. */
    public static final int BLUE_TICKS = 200;
    static final double BLUE = 1.1;

    /** Dano em vezes o chute: {normal, desperto}. Compare com docs/estilos/guia/09-EQUILIBRIO-E-COMBOS.md antes de mudar. */
    static final double[] BLOW_POWER = {0, .75, .8, 1.25};
    static final double[] MOUTON_JAB = {.6, .7};
    static final double MOUTON_POWER = 1.5, SLASH_POWER = 2.1;
    static final double[] CONCASSE_POWER = {2.7, 3.2}, HACHIS_POWER = {.22, .25}, HACHIS_LAST = {.9, 1.2};
    static final double CONCASSE_SKY = .1, EMBER_POWER = .15, DIVE_POWER = 1.6, DIVE_SKY = .15;
    static final double PARTY_POWER = .55, PARTY_LAST = 2.8, WHEEL_POWER = .4, GRILL_POWER = 2.3, PASS_POWER = .8, BURST_POWER = 6.2;

    // ---------------------------------------------------------------- o ponto da carne
    /** Mal passado, ao ponto, bem passado. So o fogo cozinha. Em bem passado, o proximo golpe pesado estoura: Bien Cuit. */
    public static final int WELL_DONE = 3, COOK_TICKS = 140;
    static final int COOK_WAIT = 10;
    static final double BIEN_CUIT = .9, BIEN_CUIT_NEAR = .4, BIEN_CUIT_RADIUS = 2.8;
    /** A fraqueza do fogo: dentro da agua ele queima menos e nao cozinha ninguem. */
    static final double WET = .8;

    // ---------------------------------------------------------------- Hell Memories, a passiva de vida baixa
    /** Com HELL_ON da vida ou menos ele lembra do inferno e o corpo inteiro pega fogo. So apaga com HELL_OFF da vida, ou na agua. */
    public static final double HELL_ON = .30, HELL_OFF = .45;
    /** Recarga do golpe: aceso, o proximo golpe pesado vira o chute Hell Memories. */
    public static final int HELL_TICKS = 600;
    /** Depois de apagar, quanto espera para poder acender de novo. */
    static final int HELL_WAIT = 20;
    /** Quanto a mais ele bate em chamas, e o dano do chute no alvo e em quem esta perto. */
    static final double HELL = 1.15, HELL_KICK = 1.2, HELL_NEAR = .5, HELL_RADIUS = 3;
    static final int HELL_BURN = 3;

    public static Move move(int key) { return MOVES[key]; }

    /** Simples: so o salto. Comum: 1 a 4. Despertado: 1 a 7. */
    public static boolean enabled(StyleMode mode, int key) {
        return key >= 1 && key <= 7 && (key == LEAP || mode == StyleMode.AWAKENED || mode == StyleMode.COMMON && key <= 3);
    }

    // ---------------------------------------------------------------- combos (nao precisa mexer)
    static final int CHAIN_TICKS = 40, CHAIN_STUNS = 3, QUEUE_TICKS = 8, REPAID_BLOWS = 2;

    /** Cada skill diferente que ja pegou o mesmo alvo tira 12% da seguinte, ate um piso de 64%. */
    static double chainShare(int before) { return Math.max(.64, 1 - .12 * before); }

    /** A partir de que tick uma skill que ACERTOU pode virar outra: logo depois do ultimo impacto. */
    static int leaveAt(int action, int combo, boolean awake) {
        int a = awake ? 1 : 0;
        return switch (action) {
            case BASIC -> BLOW_AT[combo] + 2;
            case MOUTON -> MOUTON_AT[a][2] + 3;
            case STOMP -> 4;
            case HACHIS -> HACHIS_END[a] + 3;
            case PARTY -> PARTY_END + 4;
            case WHEEL -> GRILL_AT + 3;
            default -> Integer.MAX_VALUE;
        };
    }

    // ---------------------------------------------------------------- rede (nao precisa mexer)
    public static Consumer<Status> status = s -> {};
    public static Consumer<Fx> effects = f -> {};

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> id(String key) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "diable_" + key));
    }

    private record Input(int key) implements CustomPacketPayload {
        static final Type<Input> TYPE = id("input");
        static final StreamCodec<RegistryFriendlyByteBuf, Input> CODEC = StreamCodec.of((b, v) -> b.writeByte(v.key), b -> new Input(b.readByte()));
        public Type<Input> type() { return TYPE; }
    }

    /**
     * O que todos precisam saber do lutador.
     * @param combo golpe do combo, ou quantos chutes no ar @param blueUntil ate quando o fogo e azul
     * @param hell desde quando o corpo inteiro queima, 0 = apagado @param hellReady quando o chute Hell Memories volta
     */
    public record Status(UUID actor, int action, int combo, long start, long[] ready, long blueUntil, long hell, long hellReady) implements CustomPacketPayload {
        static final Type<Status> TYPE = id("state");
        static final StreamCodec<RegistryFriendlyByteBuf, Status> CODEC = StreamCodec.of((b, s) -> {
            b.writeUUID(s.actor);
            b.writeByte(s.action);
            b.writeByte(s.combo);
            b.writeLong(s.start);
            b.writeLongArray(s.ready);
            b.writeLong(s.blueUntil);
            b.writeLong(s.hell);
            b.writeLong(s.hellReady);
        }, b -> new Status(b.readUUID(), b.readByte(), b.readByte(), b.readLong(), b.readLongArray(null, 8), b.readLong(), b.readLong(), b.readLong()));
        public Type<Status> type() { return TYPE; }
    }

    /** Cor do golpe: so ar, fogo ou fogo azul. */
    public static final int PLAIN = 0, FIRE = 1, AZURE = 2;

    /** Efeitos que o servidor manda desenhar. Um nome novo entra aqui e ganha um case em DiableVfx.start. */
    public enum Effect {
        /** Clique: n = qual golpe. */ SWING,
        /** Arranque: from = de onde, to = direcao. */ DASH,
        /** Um chute entrou: n = quao forte (0 leve, 1 medio, 2 pesado), from = onde, to = direcao. */ IMPACT,
        /** O corte do Flambage Shot: from = comeco, to = fim. */ SLASH,
        /** Concasse no ar: to.x = ate que tick ele gira. */ FLIPS,
        /** O calcanhar entrou no chao: from = onde, to.x = raio. */ STOMP,
        /** Extra Hachis: to.x = alcance, n = quantos chutes. */ HACHIS,
        LAUNCH, LANDING,
        /** Sky Walk: n = qual chute, from = onde pisou, to = para onde foi. */ SKY,
        /** Party Table: to.x = raio. */ PARTY,
        /** O fim do tornado. */ BOUQUET,
        /** Pedalada: to = direcao. */ WHEEL,
        /** A marca da grelha: actor = quem levou, from = onde, to = direcao. */ GRILL,
        /** O fogo fica azul. */ IGNITE,
        /** Uma passagem: n = qual, from = de onde, to = ate onde. */ PASS,
        /** Boeuf Burst: from = onde o pe entrou, to = direcao. */ BURST,
        /** O ponto da carne: actor = o alvo, n = quanto cozinhou, 0 apaga. */ COOK,
        /** Bien Cuit: from = onde. */ SERVED,
        /** O corpo inteiro pega fogo: a vida ficou baixa. */ HELL,
        /** O chute Hell Memories: actor = quem levou e vira uma bola de fogo. */ INFERNO,
        /** O giro do despertar. */ FRICTION,
        READY, AWAKEN
    }

    /** @param tone PLAIN, FIRE ou AZURE @param n numero livre: qual golpe, qual repeticao. @param from e @param to lugares no mundo. */
    public record Fx(Effect kind, int actor, long start, int duration, int tone, int n, Vec3 from, Vec3 to) implements CustomPacketPayload {
        static final Type<Fx> TYPE = id("effect");
        static final StreamCodec<RegistryFriendlyByteBuf, Fx> CODEC = StreamCodec.of((b, f) -> {
            b.writeEnum(f.kind);
            b.writeInt(f.actor);
            b.writeLong(f.start);
            b.writeVarInt(f.duration);
            b.writeByte(f.tone);
            b.writeVarInt(f.n);
            b.writeVec3(f.from);
            b.writeVec3(f.to);
        }, b -> new Fx(b.readEnum(Effect.class), b.readInt(), b.readLong(), b.readVarInt(), b.readByte(), b.readVarInt(), b.readVec3(), b.readVec3()));
        public Type<Fx> type() { return TYPE; }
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
                if (ctx.player() instanceof ServerPlayer p) DiableSkills.input(p, v.key);
            }));
            r.playToClient(Status.TYPE, Status.CODEC, (v, ctx) -> ctx.enqueueWork(() -> status.accept(v)));
            r.playToClient(Fx.TYPE, Fx.CODEC, (v, ctx) -> ctx.enqueueWork(() -> effects.accept(v)));
        });
    }
}
