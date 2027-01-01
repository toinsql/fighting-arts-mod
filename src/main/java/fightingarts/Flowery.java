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
 * Flowery: o item, a tabela de numeros, os tempos e as mensagens de rede. Luta de maos vazias, inspirada na luta do Flowery de
 * Deltarune: ele fica branco antes de cada voadora, e apertar nesse instante emenda a proxima e acende uma cor. Os desenhos sao
 * todos deste mod. O cliente so manda qual tecla foi apertada.
 */
public final class Flowery {
    // ---------------------------------------------------------------- o item
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(FightingArts.MOD_ID);
    /** O vaso com a flor dourada so abre o estilo. Ele nao bate com nada na mao. */
    public static final DeferredItem<Item> WEAPON = ITEMS.registerSimpleItem("flowery_arma", new Item.Properties().stacksTo(1));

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
        try (var stream = Flowery.class.getResourceAsStream("/assets/fightingarts/styles/flowery_timing.json")) {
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

    public static final int JARONA = 1, BAMBOO = 2, THORNS = 3, LEAP = 4, FRIENDS = 5, COPIES = 6, LAST = 7;
    /** Acoes que nao sao teclas: o combo, o mergulho, a volta da Jarona, o tombo e a volta da Ultima. */
    public static final int BASIC = 10, DIVE = 11, DIVE_LAND = 12, SKID = 13, FALL = 14, RETURN = 15, CONDUCT = 16, PLUNGE = 17;
    /** Segundo despertar: quanto enche a barra dele, quando a faca entra no chao e quanto dura a cena. */
    public static final int DARK_FULL = 220, DARK_BLOW = 4, DARK_WHITE = 12, PLUNGE_AT = 24, PLUNGE_TICKS = 52;
    private static final Move[] MOVES = {null, new Move(25, 120), new Move(35, 200), new Move(40, 200), new Move(20, 90),
            new Move(85, 420), new Move(60, 600), new Move(180, 1800)};

    // ---------------------------------------------------------------- No Branco
    /** Cores acesas ate a skill seguinte virar Omega, quanto elas duram sem acender outra, e quanto a Omega multiplica. */
    public static final int COLORS = 7, COLOR_TICKS = 300;
    static final double OMEGA = 1.4;
    /** Sobra depois do branco: quem aperta um pouco tarde ainda vale, porque a tecla demora a chegar no servidor. */
    static final int GRACE = 2;
    /** Quando ele fica branco e quando sai, em ticks: {primeira Jarona, as seguintes, depois de uma finta}. */
    public static final int[] WHITE_AT = {5, 2, 6}, TAKEOFF = {11, 8, 12};
    /** Quantas Jaronas seguidas cabem num uso: {normal, desperta}, e o que cada uma a mais gasta. */
    public static final int[] JARONAS = {3, 7};
    static final int JARONA_MORE = 8;
    public static final int FLIGHT = 9;
    static final double FLIGHT_SPEED = 1.35;

    /** Quantos ticks cada golpe do combo trava o proximo. Posicao 0 nao existe. */
    static final int[] RECOVERY = {0, 8, 9, 17};
    /** Tick em que cada golpe do combo acerta. Tem que bater com o clipe hit1, hit2, hit3. */
    static final int[] BLOW_AT = {0, 3, 3, 5};
    /** Quanto dura cada tecla em ticks: {normal, desperta}. A Jarona e o salto acabam por conta propria. */
    static final int[][] TICKS = {{0, 0}, {60, 60}, {18, 20}, {18, 20}, {160, 160}, {18, 18}, {20, 20}, {126, 126}};

    /** Bambuzal: quando a primeira fileira sobe, de quantos em quantos ticks sobem as outras, e quanto tempo ele fica em pe. */
    public static final int BAMBOO_AT = 6, BAMBOO_STEP = 2, BAMBOO_ROWS = 5, BAMBOO_COLUMNS = 5, BAMBOO_TICKS = 110;
    public static final double BAMBOO_FAR = 2.0, BAMBOO_GAP = 1.5, BAMBOO_SPREAD = 1.05;
    static final int BLUE_ENERGY = 20;
    /** Espinheiro: quando a parede nasce, quantos ticks ela anda, e a largura. */
    public static final int THORNS_AT = 6, THORNS_RUN = 11, THORNS_TICKS = 34;
    public static final double THORNS_WIDE = 6, THORNS_BEHIND = 2.4, THORNS_NEAR = 2.0, THORNS_REACH = 11;
    /** Desperto: o cipo em espiral. */
    public static final int VINE_HITS = 4, VINE_STEP = 5, VINE_TICKS = 44;
    public static final double VINE_RADIUS = 4.2, VINE_HIGH = 3.2;
    /** Vitoria-regia: quantas folhas, e quanto cada uma joga para cima. */
    public static final int PADS = 3;
    static final double[] PAD_LIFT = {.82, .98, 1.14};
    /** Amigos: quando cada um age. 0 palavras, 1 facas, 2 luvas, 3 fogo, 4 a flor amarela atira a azul, 5 borboletas. */
    public static final int[] FRIEND_AT = {14, 24, 36, 50, 60, 68};
    public static final int FRIENDS_TICKS = 84;
    static final double FRIENDS_REACH = 14, FIRE_RADIUS = 3, WINGS_RADIUS = 3.2;
    /** Quatro Copias: quando cada uma acerta, e quando a ultima solta o leque. */
    public static final int[] COPY_AT = {20, 27, 34, 41};
    public static final int COPY_RUN = 5, FAN_AT = 47, COPIES_TICKS = 62;
    public static final double FAN_FAR = 10;
    /** Ultima Jarona: seis passagens, cada vez mais juntas, e a setima no branco. */
    public static final int[] LAST_AT = {28, 40, 50, 59, 67, 74, 98};
    public static final int OFF_AT = 20, LAST_WHITE = 82, LAST_TICKS = 126;
    public static final double LAST_RADIUS = 13;

    /** Dano em vezes o soco: {normal, desperto}. Compare com docs/estilos/guia/09-EQUILIBRIO-E-COMBOS.md antes de mudar. */
    static final double[] BLOW_POWER = {0, .7, .7, 1.1};
    /** A primeira Jarona bate mais forte. As emendadas valem menos, e a setima fecha. */
    static final double[] JARONA_POWER = {2, 2}, JARONA_NEXT = {1.1, .75};
    static final double JARONA_SEVENTH = 1.5;
    static final double[] BAMBOO_POWER = {2.1, 1.6}, THORNS_POWER = {1.3, 0};
    static final double THORNS_END = 1.1, VINE_POWER = .85, BLUE_POWER = .8, DIVE_POWER = 1.6, DIVE_PAD = .5;
    static final double WORD_POWER = .7, KNIFE_POWER = .3, GLOVE_POWER = .35, UPPERCUT_POWER = .6, FIRE_POWER = .8, SHOT_POWER = .5, WINGS_POWER = 1.1;
    static final double COPY_POWER = .75, FAN_POWER = 1.5;
    static final double LAST_POWER = .85, LAST_FINAL = 3, LAST_PERFECT = 1.35;

    public static Move move(int key) { return MOVES[key]; }

    /** Simples: so o salto. Comum: 1 a 4. Despertado: 1 a 7. */
    public static boolean enabled(StyleMode mode, int key) {
        return key >= 1 && key <= 7 && (key == LEAP || mode == StyleMode.AWAKENED || mode == StyleMode.COMMON && key <= 3);
    }

    /** Qual relogio de branco vale: a primeira, as emendadas ou a que vem depois da finta. */
    public static int beat(int n, boolean feint) { return n > 0 ? 1 : feint ? 2 : 0; }

    // ---------------------------------------------------------------- combos
    static final int CHAIN_TICKS = 40, CHAIN_STUNS = 4, QUEUE_TICKS = 8, REPAID_BLOWS = 2;

    /** Cada skill diferente que ja pegou o mesmo alvo tira 12% da seguinte, ate um piso de 64%. */
    static double chainShare(int before) { return Math.max(.64, 1 - .12 * before); }

    /** A partir de que tick uma skill que ACERTOU pode virar outra: logo depois do ultimo impacto. */
    static int leaveAt(int action, int combo, boolean awake) {
        return switch (action) {
            case BASIC -> BLOW_AT[combo] + 2;
            case SKID -> 2;
            case BAMBOO -> BAMBOO_AT + 3;
            case THORNS -> THORNS_AT + 3;
            case FRIENDS -> 12;
            case COPIES -> 14;
            case RETURN -> 6;
            default -> Integer.MAX_VALUE;
        };
    }

    /** O que ele planta luta sozinho. Essas teclas emendam mesmo sem acertar. */
    static boolean fliesAlone(int action) { return action == BAMBOO || action == THORNS || action == FRIENDS || action == COPIES || action == RETURN; }

    // ---------------------------------------------------------------- rede (nao precisa mexer)
    public static Consumer<Status> status = s -> {};
    public static Consumer<Fx> effects = f -> {};

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> id(String key) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "flowery_" + key));
    }

    private record Input(int key) implements CustomPacketPayload {
        static final Type<Input> TYPE = id("input");
        static final StreamCodec<RegistryFriendlyByteBuf, Input> CODEC = StreamCodec.of((b, v) -> b.writeByte(v.key), b -> new Input(b.readByte()));
        public Type<Input> type() { return TYPE; }
    }

    /**
     * O que todos precisam saber do lutador.
     * @param combo golpe do combo, qual Jarona da sequencia ou quantas folhas @param lit cores acesas, ate litUntil
     * @param dark quanto da segunda barra encheu, de 0 a DARK_FULL
     * @param flags PRESSED = apertou no branco, FEINT = ja fintou, CHARGED = a skill atual e Omega
     */
    public record Status(UUID actor, int action, int combo, long start, long[] ready, int lit, long litUntil, int flags, int dark) implements CustomPacketPayload {
        static final Type<Status> TYPE = id("state");
        static final StreamCodec<RegistryFriendlyByteBuf, Status> CODEC = StreamCodec.of((b, s) -> {
            b.writeUUID(s.actor);
            b.writeByte(s.action);
            b.writeByte(s.combo);
            b.writeLong(s.start);
            b.writeLongArray(s.ready);
            b.writeByte(s.lit);
            b.writeLong(s.litUntil);
            b.writeByte(s.flags);
            b.writeVarInt(s.dark);
        }, b -> new Status(b.readUUID(), b.readByte(), b.readByte(), b.readLong(), b.readLongArray(null, 8), b.readByte(), b.readLong(), b.readByte(), b.readVarInt()));
        public Type<Status> type() { return TYPE; }

        public boolean has(int flag) { return (flags & flag) != 0; }

        /** O instante branco desta Jarona ou da setima passagem: {comeco, saida}, ou null. */
        public int[] white() {
            if (action == LAST) return new int[]{LAST_WHITE, LAST_AT[6] - 3};
            if (action != JARONA) return null;
            int beat = beat(combo, has(FEINT));
            return new int[]{WHITE_AT[beat], TAKEOFF[beat]};
        }
    }

    public static final int PRESSED = 1, FEINT = 2, CHARGED = 4;

    /** Efeitos que o servidor manda desenhar. Um nome novo entra aqui e ganha um case em FloweryVfx.start. */
    public enum Effect {
        /** Clique: n = qual golpe. */ SWING,
        /** Apertou no branco: n = quantas cores acesas. */ PRESS,
        /** Saiu voando: n = qual Jarona, from = de onde, to = direcao. */ DASH,
        /** Acertou: n = qual Jarona, from = onde, to = direcao. */ CLASH,
        /** A sombra da finta: from = de onde, to = ate onde. */ FEINT,
        /** Defenderam no branco e ele caiu. */ FALL,
        /** Bambuzal: n = coluna azul, from = comeco, to.x = giro. */ BAMBOO,
        /** O azul quebrou: o mesmo from e to do bambuzal. */ BLUE,
        /** Parede de espinhos: from = onde nasce, to = ate onde anda. */ THORNS,
        /** Cipo em espiral: from = meio. */ VINE,
        LAUNCH, LANDING,
        /** Folha debaixo do pe: n = qual, to = frente. */ PAD,
        /** Os seis amigos entram: to.x = giro. */ FRIENDS,
        /** Um amigo age: n = qual, from = de onde, to = alvo. */ ACT,
        /** As quatro copias abrem: to.x = giro. */ COPIES,
        /** Uma copia ataca: n = qual, from = de onde, to = alvo. */ COPY,
        /** O leque: from = de onde, to = direcao. */ FAN,
        /** A Ultima Jarona comeca: from = meio, to.x = giro. */ LAST,
        /** Uma passagem: n = qual, from = meio, to.x = giro. */ PASS,
        /** Despertar: as seis flores entram em orbita. */ ORBIT,
        /** A proxima skill saiu Omega. */ OMEGA,
        /** Ele crava a faca: from = onde ele esta, to = onde a fonte vai nascer. */ PLUNGE,
        /** Um padrao da caixa: n = qual, from = meio da caixa, to.x = semente. */ TRICK,
        /** Alguem encostou num perigo: n = qual padrao, from = onde. */ STUNG,
        /** Um bicho virou recruta: actor = ele, n = qual flor. */ RECRUIT,
        /** O dono voltou. */ AGAIN,
        READY, AWAKEN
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

    public static void input(int key) { PacketDistributor.sendToServer(new Input(key)); }

    static void register(IEventBus bus) {
        ITEMS.register(bus);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.COMBAT) e.accept(WEAPON);
        });
        bus.addListener((RegisterPayloadHandlersEvent e) -> {
            var r = e.registrar("1");
            r.playToServer(Input.TYPE, Input.CODEC, (v, ctx) -> ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer p) FlowerySkills.input(p, v.key);
            }));
            FloweryFountain.register(e);
            r.playToClient(Status.TYPE, Status.CODEC, (v, ctx) -> ctx.enqueueWork(() -> status.accept(v)));
            r.playToClient(Fx.TYPE, Fx.CODEC, (v, ctx) -> ctx.enqueueWork(() -> effects.accept(v)));
        });
    }
}
