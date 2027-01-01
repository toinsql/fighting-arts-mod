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
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Flowery: o item, a tabela de numeros, os tempos e as mensagens de rede. Luta de maos vazias: tudo que ele cria e cenario de
 * papelao. Golpe de mentira deixa petala, golpe de verdade cobra todas de uma vez. O cliente so manda qual tecla foi apertada.
 */
public final class Flowery {
    // ---------------------------------------------------------------- o item e as pecas de papelao
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(FightingArts.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, FightingArts.MOD_ID);
    /** So abre o estilo. Ele nao bate com nada na mao. */
    public static final DeferredItem<Item> WEAPON = ITEMS.registerSimpleItem("flowery_arma", new Item.Properties().stacksTo(1));
    /** O que fica em pe no mundo e pode ser quebrado: o duble, a parede e o sol do palco. */
    public static final DeferredHolder<EntityType<?>, EntityType<PaperEntity>> PAPER = ENTITIES.register("paper", () ->
            EntityType.Builder.<PaperEntity>of(PaperEntity::new, MobCategory.MISC).sized(.6f, 1.8f).eyeHeight(1.6f).noSave().noSummon().fireImmune()
                    .clientTrackingRange(6).updateInterval(2).build("fightingarts:paper"));

    /** Qual item abre o estilo. */
    public static boolean weapon(ItemStack s) { return s.is(WEAPON.get()); }

    /** O item que os testes e as fotos equipam. Tem que passar em weapon(). */
    public static ItemStack sample() { return new ItemStack(WEAPON.get()); }

    /** Dano de um soco. Forca e fraqueza contam. */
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

    public static final int KICK = 1, DOUBLE = 2, WALL = 3, LEAP = 4, CAST = 5, SIGN = 6, STAGE = 7;
    /** Acoes que nao sao teclas: o combo, o mergulho, a volta da voadora, o chute do Elenco e a reverencia. */
    public static final int BASIC = 10, DIVE = 11, DIVE_LAND = 12, KICK_END = 13, CAST_KICK = 14, BOW = 15;
    private static final Move[] MOVES = {null, new Move(25, 120), new Move(35, 200), new Move(40, 200), new Move(20, 90),
            new Move(85, 420), new Move(60, 600), new Move(180, 1800)};

    // Petalas: cada mentira que pega deixa uma. Valem dano so quando um golpe de verdade cobra.
    public static final int PETALS = 5, PETAL_TICKS = 120;
    static final double PETAL = .35;

    /** Quantos ticks cada golpe do combo trava o proximo. Posicao 0 nao existe. */
    static final int[] RECOVERY = {0, 9, 9, 17};
    /** Tick em que cada golpe do combo acerta. Tem que bater com o clipe hit1, hit2, hit3. */
    static final int[] BLOW_AT = {0, 3, 3, 5};
    /** Quanto dura cada tecla em ticks: {normal, desperta}. O salto acaba no chao. */
    static final int[][] TICKS = {{0, 0}, {24, 34}, {12, 12}, {16, 20}, {160, 160}, {60, 60}, {16, 16}, {84, 84}};
    /** A partir de que tick o corpo voa na voadora: {normal, desperta, chute do Elenco}, por quantos ticks e quao rapido. */
    public static final int[] KICK_FROM = {5, 12, 4};
    static final int KICK_RUN = 9;
    static final double KICK_SPEED = 1.25;
    /** Ticks em que cada clone da voadora desperta acerta. */
    public static final int[] CLONE_AT = {6, 9, 12};
    public static final int CLONE_RUN = 5;
    /** Quanto tempo ele fica sumido, e quanto tempo o boneco espera em pe. */
    static final int VANISH = 16, DOUBLE_TICKS = 120;
    /** A parede: sobe neste tick, fica este tempo, e leva FALL ticks tombando. */
    static final int WALL_AT = 6, WALL_TICKS = 120;
    public static final int FALL = 9, DOMINO = 6;
    public static final double WALL_WIDE = 4.6, WALL_HIGH = 2.9, WALL_FAR = 2.7, WALL_STEP = 2.5;
    /** Elenco: a primeira figura sai em CAST_FROM, uma a cada CAST_STEP, e cada uma acerta CAST_RUN ticks depois. */
    public static final int CAST_FROM = 10, CAST_STEP = 5, CAST_RUN = 4;
    static final int CAST_END = CAST_FROM + CAST_STEP * (StyleCameo.TROUPE - 1) + CAST_RUN + 3;
    /** Placa de vida infinita. */
    static final int SIGN_AT = 7, SIGN_TICKS = 120;
    public static final int SIGN_HITS = 5;
    /** Palco: quando o sol fica pendurado, quando ele sai de cena, e cada chute. */
    public static final int SUN_AT = 16, OFF_AT = 40, STAGE_TICKS = 84, STAGE_DOWN = 78, SUN_HITS = 3;
    public static final int[] STAGE_AT = {46, 54, 62, 72};
    public static final double STAGE_RADIUS = 13;

    /** Dano em vezes o soco: {normal, desperto}. Compare com docs/estilos/guia/09-EQUILIBRIO-E-COMBOS.md antes de mudar. */
    static final double[] BLOW_POWER = {0, .55, .55, .9}, KICK_POWER = {2, 2.4}, WALL_POWER = {2.4, 3.4};
    static final double CLONE_POWER = .4, BURST_POWER = .8, WALK_POWER = .35, DIVE_POWER = 2;
    /** O total das figuras e repartido entre elas. Assim o numero de figuras nunca muda o dano. */
    static final double CAST_POWER = 3.25, CAST_FINAL = 2;
    static final double[] STAGE_POWER = {1.4, 1.4, 1.4, 3.05};
    static final double BURST_RADIUS = 2.4, CAST_RADIUS = 2.4, CAST_REACH = 14;

    public static Move move(int key) { return MOVES[key]; }

    /** Simples: so o salto. Comum: 1 a 4. Despertado: 1 a 7. */
    public static boolean enabled(StyleMode mode, int key) {
        return key >= 1 && key <= 7 && (key == LEAP || mode == StyleMode.AWAKENED || mode == StyleMode.COMMON && key <= 3);
    }

    // ---------------------------------------------------------------- combos
    static final int CHAIN_TICKS = 40, CHAIN_STUNS = 3, QUEUE_TICKS = 8, REPAID_BLOWS = 2;

    /** Cada skill diferente que ja pegou o mesmo alvo tira 12% da seguinte, ate um piso de 64%. */
    static double chainShare(int before) { return Math.max(.64, 1 - .12 * before); }

    /** A partir de que tick uma skill que ACERTOU pode virar outra: logo depois do ultimo impacto. */
    static int leaveAt(int action, int combo, boolean awake) {
        return switch (action) {
            case BASIC -> BLOW_AT[combo] + 2;
            case KICK_END -> 2;
            case DOUBLE -> 6;
            case WALL -> WALL_AT + 3;
            case SIGN -> SIGN_AT + 3;
            case BOW -> 4;
            default -> Integer.MAX_VALUE;
        };
    }

    /** O que ele cria fica sozinho no mundo. Essas teclas emendam mesmo sem acertar. */
    static boolean fliesAlone(int action) { return action == DOUBLE || action == WALL || action == SIGN || action == BOW; }

    // ---------------------------------------------------------------- rede (nao precisa mexer)
    public static Consumer<Status> status = s -> {};
    public static Consumer<Petals> petals = s -> {};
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
     * @param gone ate quando ele esta sumido @param sign ate quando vale a placa de vida infinita, com hits golpes ja guardados e debt de conta
     * @param props 1 = tem parede em pe, 2 = tem duble que troca de lugar
     */
    public record Status(UUID actor, int action, int combo, long start, long[] ready, long gone, long sign, int hits, float debt, int props) implements CustomPacketPayload {
        static final Type<Status> TYPE = id("state");
        static final StreamCodec<RegistryFriendlyByteBuf, Status> CODEC = StreamCodec.of((b, s) -> {
            b.writeUUID(s.actor);
            b.writeByte(s.action);
            b.writeByte(s.combo);
            b.writeLong(s.start);
            b.writeLongArray(s.ready);
            b.writeLong(s.gone);
            b.writeLong(s.sign);
            b.writeByte(s.hits);
            b.writeFloat(s.debt);
            b.writeByte(s.props);
        }, b -> new Status(b.readUUID(), b.readByte(), b.readByte(), b.readLong(), b.readLongArray(null, 8), b.readLong(), b.readLong(), b.readByte(), b.readFloat(), b.readByte()));
        public Type<Status> type() { return TYPE; }
    }

    /** As petalas de um alvo. count 0 apaga. */
    public record Petals(int target, int owner, int count, long until) implements CustomPacketPayload {
        static final Type<Petals> TYPE = id("petals");
        static final StreamCodec<RegistryFriendlyByteBuf, Petals> CODEC = StreamCodec.of((b, v) -> {
            b.writeVarInt(v.target);
            b.writeVarInt(v.owner);
            b.writeByte(v.count);
            b.writeLong(v.until);
        }, b -> new Petals(b.readVarInt(), b.readVarInt(), b.readByte(), b.readLong()));
        public Type<Petals> type() { return TYPE; }
    }

    /** Efeitos que o servidor manda desenhar. Um nome novo entra aqui e ganha um case em FloweryVfx.start. */
    public enum Effect {
        /** Clique: n = qual golpe. */ SWING,
        /** Mentira que pegou: from = onde, to.x = qual numero falso. */ LIE,
        /** Petalas cobradas: n = quantas, from = onde, to = direcao. */ CASH,
        /** Petalas que cairam no chao. */ DROP,
        /** Voadora: n = 0 saida, 1 acerto, 2 furou a parede. */ KICK,
        /** Um clone da voadora: n = qual, from = de onde, to = ate onde. */ CLONE,
        /** Sumiu: from = onde. */ VANISH,
        /** O boneco estourou. */ BURST,
        /** Trocou de lugar com o boneco. */ SWAP,
        /** A parede subiu: to.x = giro. */ WALL_UP,
        /** A parede tomba: n = 1 com o buraco dele, to.x = giro. */ WALL_FALL,
        /** A parede foi quebrada: to.x = giro. */ WALL_BREAK,
        LAUNCH, LANDING,
        /** A nuvem de papelao debaixo do pe. */ CLOUD,
        /** Uma figura do Elenco: n = sorteio * 8 + qual, from = onde acerta, to.x = giro. */ CAMEO,
        /** A placa: n = 0 levantou, 1 a 5 levou golpe, 6 quebrou, 7 venceu. to.x = conta paga. */ SIGN,
        /** O palco: from = meio, to.x = giro. */ STAGE,
        /** Um chute do palco: n = qual. */ PASS,
        /** O cenario caiu antes: alguem quebrou o sol. */ CURTAIN,
        /** Despertar: n = sorteio das figuras. */ TROUPE,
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
        ENTITIES.register(bus);
        bus.addListener((net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent e) -> e.put(PAPER.get(), PaperEntity.attributes().build()));
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.COMBAT) e.accept(WEAPON);
        });
        bus.addListener((RegisterPayloadHandlersEvent e) -> {
            var r = e.registrar("1");
            r.playToServer(Input.TYPE, Input.CODEC, (v, ctx) -> ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer p) FlowerySkills.input(p, v.key);
            }));
            r.playToClient(Status.TYPE, Status.CODEC, (v, ctx) -> ctx.enqueueWork(() -> status.accept(v)));
            r.playToClient(Petals.TYPE, Petals.CODEC, (v, ctx) -> ctx.enqueueWork(() -> petals.accept(v)));
            r.playToClient(Fx.TYPE, Fx.CODEC, (v, ctx) -> ctx.enqueueWork(() -> effects.accept(v)));
        });
    }
}
