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

/** Pistolas Duplas: a arma, a tabela de numeros, os tempos e as mensagens de rede. O cliente so manda qual tecla foi apertada. */
public final class Pistolas {
    // ---------------------------------------------------------------- a arma
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(FightingArts.MOD_ID);
    /** Um item so para as duas: as Viboras Gemeas. Dano na mao 7, igual a espada de diamante, e e dele que saem todos os numeros abaixo. */
    public static final DeferredItem<SwordItem> WEAPON = ITEMS.register("pistolas_arma", () -> new SwordItem(Tiers.DIAMOND,
            new Item.Properties().attributes(SwordItem.createAttributes(Tiers.DIAMOND, 3, -2.4f))));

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
        try (var stream = Pistolas.class.getResourceAsStream("/assets/fightingarts/styles/pistolas_timing.json")) {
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

    public static final int SHOT = 1, RICOCHET = 2, UZI = 3, RECOIL = 4, VIPERS = 5, BROOD = 6, BOIUNA = 7;
    /** Acoes que nao sao teclas de skill. ANSWER e o segundo aperto da 2 e COOL e o fim da 3. */
    public static final int BASIC = 10, LAND = 12, RELOAD = 13, PERFECT = 14, ANSWER = 15, COOL = 16;
    /** O jogador soltou a tecla 3. So existe como mensagem. */
    public static final int RELEASE = 20;
    private static final Move[] MOVES = {null, new Move(35, 160), new Move(40, 200), new Move(45, 220), new Move(20, 90),
            new Move(85, 400), new Move(70, 440), new Move(180, 1800)};

    // O tambor: seis balas em cada arma.
    public static final int ROUNDS = 6;
    /** Quando as balas entram, quando a recarga acaba e o que ela espera antes de ouvir o clique. */
    public static final int LOADED_AT = 18, RELOAD_TICKS = 24, DEAF = 5;
    /** O brilho da recarga: clicar aqui dentro e recarregar no ritmo. {de, ate} normal e desperto. */
    public static final int[][] GLINT = {{10, 15}, {9, 17}};
    /** Balas Presa de uma recarga no ritmo, e o que cada uma ganha. */
    public static final int[] FANGS = {6, 12};
    static final double FANG = 1.4, FANG_BOUNCE = .5, FANG_LEAP = 6;

    /** Quantos ticks cada tiro do combo trava o proximo, em que tick ele sai e quanto vale. Posicao 0 nao existe. */
    static final int[] RECOVERY = {0, 6, 6, 10}, BLOW_AT = {0, 2, 2, 3};
    static final double[] BLOW_POWER = {0, .5, .5, .85};
    /** Alcance, ate onde a bala vale inteira, quanto resta no fim, e quanto vale colada no alvo. */
    public static final double RANGE = 26, FULL = 10, FAR = .6, CLOSE = 2.2, WHIP = .7;

    /** Quanto dura cada skill em ticks: {normal, desperta}. */
    static final int[][] TICKS = {{0, 0}, {17, 40}, {16, 21}, {66, 66}, {200, 200}, {48, 48}, {42, 42}, {58, 58}};
    /** Em que ticks cada skill acerta. O clipe chega no tiro no mesmo tick (tick / 20 = segundos). */
    public static final int SHOT_AT = 9, BEAM_FROM = 14, BEAM_TO = 30, BEAM_STEP = 4, BEAM_END = 32;
    static final int[] FAN_AT = {4, 6, 8, 10, 12};
    public static final int FAN_MAX = 2, MARK_TICKS = 70, ANSWER_TICKS = 60, ANSWER_AT = 4, HOP = 2, HOPS = 6, COINS = 3;
    public static final int[] COIN_AT = {3, 6, 9};
    public static final int UZI_FROM = 6, UZI_EVERY = 2, UZI_TO = 62, STEAM_AT = 4;
    public static final int RECOIL_AT = 2;
    /** Coices por aperto: o primeiro custa energia, os outros saem de graca enquanto ele nao pisa no chao. */
    static final int[] RECOILS = {2, 3};
    public static final int[] VIPER_AT = {8, 11, 14, 17, 20, 23};
    public static final int BURST_AT = 42, BURST_STEP = 2;
    public static final int BROOD_AT = 14, SNAKES = 5, BITE_AFTER = 9, SQUEEZE_AT = 38;
    public static final int RISE_AT = 8, CHARGE_AT = 24, CANNON_AT = 46, FLIGHT = 20, JAWS_AT = 74;

    /** Dano em vezes o dano da arma: {normal, desperto}. */
    static final double SHOT_POWER = 2.6, SHOT_SPLASH = .8, BEAM_BLAST = 1.6;
    static final double[] BEAM_POWER = {.28, .33, .38, .43, .48};
    static final double[] FAN_POWER = {.45, .3};
    static final double ANSWER_POWER = 1.4, ANSWER_LESS = .9, COIN_POWER = .36;
    static final double[] UZI_POWER = {.12, .075};
    static final double STEAM_POWER = .9, RECOIL_POWER = 1.2, VIPER_POWER = .4, BURST_POWER = .7;
    static final double BROOD_POWER = 2, BITE_POWER = .4, SQUEEZE_POWER = 1.6, DRAG_POWER = .8, JAWS_POWER = 6.5;
    /** Alcances em blocos. O desenho usa os mesmos numeros. */
    public static final double SHOT_RANGE = 30, SHOT_WIDE = .9, BLAST_RADIUS = 2.6, BEAM_RADIUS = 4.5, RECOIL_RANGE = 7, STEAM_RANGE = 6,
            BURST_RADIUS = 2.2, BROOD_RANGE = 24, SNAKE_LEAP = 7, BOIUNA_RANGE = 32, BOIUNA_WIDE = 2.4, JAWS_RADIUS = 5.5;

    public static Move move(int key) { return MOVES[key]; }

    /** Simples: so o coice. Comum: 1 a 4. Despertado: 1 a 7. */
    public static boolean enabled(StyleMode mode, int key) {
        return key >= 1 && key <= 7 && (key == RECOIL || mode == StyleMode.AWAKENED || mode == StyleMode.COMMON && key <= 3);
    }

    /** A bala perde forca com a distancia, e colada no alvo ela vira coronhada. */
    public static double reach(double far) {
        return far < CLOSE ? WHIP : far <= FULL ? 1 : 1 - (1 - FAR) * Math.min(1, (far - FULL) / (RANGE - FULL));
    }

    // ---------------------------------------------------------------- combos
    static final int CHAIN_TICKS = 40, CHAIN_STUNS = 2, QUEUE_TICKS = 8, REPAID_BLOWS = 2;

    /** Cada skill diferente que ja pegou o mesmo alvo tira 12% da seguinte, ate um piso de 64%. */
    static double chainShare(int before) { return Math.max(.64, 1 - .12 * before); }

    /** A partir de que tick uma skill que ACERTOU pode virar outra: logo depois do ultimo impacto. */
    static int leaveAt(int action, int combo, boolean awake) {
        return switch (action) {
            case BASIC -> BLOW_AT[combo] + 2;
            case SHOT -> awake ? BEAM_END + 3 : SHOT_AT + 3;
            case RICOCHET -> awake ? 19 : FAN_AT[4] + 2;
            case ANSWER -> awake ? COIN_AT[2] + 3 : ANSWER_AT + 3;
            case UZI -> 12;
            case RECOIL -> RECOIL_AT + 4;
            case VIPERS -> VIPER_AT[5] + 3;
            case BROOD -> BROOD_AT + 5;
            case BOIUNA -> CANNON_AT + 6;
            case COOL -> awake ? STEAM_AT + 2 : 1;
            case RELOAD, PERFECT -> 1;
            default -> Integer.MAX_VALUE;
        };
    }

    /** Acoes que se soltam mesmo sem acertar ninguem. Trocar a recarga por uma skill perde a recarga. */
    static boolean fliesAlone(int action) {
        return action == RECOIL || action == VIPERS || action == BROOD || action == COOL || action == RELOAD || action == PERFECT || action == UZI;
    }

    // ---------------------------------------------------------------- rede
    public static Consumer<Status> status = s -> {};
    public static Consumer<Fx> effects = f -> {};

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> id(String key) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "pistolas_" + key));
    }

    private record Input(int key) implements CustomPacketPayload {
        static final Type<Input> TYPE = id("input");
        static final StreamCodec<RegistryFriendlyByteBuf, Input> CODEC = StreamCodec.of((b, v) -> b.writeByte(v.key), b -> new Input(b.readByte()));
        public Type<Input> type() { return TYPE; }
    }

    /**
     * O que todos precisam saber do lutador.
     * @param combo  no clique, qual tiro; na recarga, 1 quando ele errou o ritmo; no coice, qual deles
     * @param rounds balas na direita, na esquerda e quantas das proximas sao Presa
     */
    public record Status(UUID actor, int action, int combo, long start, long[] ready, int[] rounds) implements CustomPacketPayload {
        static final Type<Status> TYPE = id("state");
        static final StreamCodec<RegistryFriendlyByteBuf, Status> CODEC = StreamCodec.of((b, s) -> {
            b.writeUUID(s.actor);
            b.writeByte(s.action);
            b.writeByte(s.combo);
            b.writeLong(s.start);
            b.writeLongArray(s.ready);
            b.writeVarIntArray(s.rounds);
        }, b -> new Status(b.readUUID(), b.readByte(), b.readByte(), b.readLong(), b.readLongArray(null, 8), b.readVarIntArray(3)));
        public Type<Status> type() { return TYPE; }
    }

    /** Efeitos que o servidor manda desenhar. Cada um ganha um case em PistolasVfx.start. */
    public enum Effect { BULLET, MUZZLE, CHARGE, DOUBLE, BEAM, BLAST, MARK, HOPS, COINS, COIN, DROP, STEAM, RECOIL, LANDING, VIPER, STUCK, BURST, MAW, BROOD, COIL, SQUEEZE,
        TOSS, SERPENT, CANNON, JAWS, EMPTY, MAGS, LOADED, READY, SHED, AWAKEN }

    /** Em n: qual arma atirou (1 direita, 2 esquerda, 3 as duas) e o que a bala tem de especial. */
    public static final int RIGHT = 1, LEFT = 2, BOTH = 3, FANGED = 4, SMALL = 8, WEAK = 16;

    /** @param n numero livre. @param from e @param to lugares no mundo. @param target outra criatura que o desenho segue, ou -1. */
    public record Fx(Effect kind, int actor, long start, int duration, boolean awake, int n, Vec3 from, Vec3 to, int target) implements CustomPacketPayload {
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
            b.writeInt(f.target);
        }, b -> new Fx(b.readEnum(Effect.class), b.readInt(), b.readLong(), b.readVarInt(), b.readBoolean(), b.readVarInt(), b.readVec3(), b.readVec3(), b.readInt()));
        public Type<Fx> type() { return TYPE; }
    }

    /** O desenho do golpe de uma criatura que usa este estilo. slot = tecla, 0 = clique. A lista dela e GUNNER, em MobTechnique. */
    static Fx mob(int slot, int actor, long now, boolean awake, int combo, Vec3 feet, Vec3 eye, Vec3 point) {
        return switch (slot) {
            case 1 -> new Fx(Effect.DOUBLE, actor, now, 20, awake, BOTH, eye, point, -1);
            case 2 -> new Fx(Effect.BULLET, actor, now, 8, awake, RIGHT | FANGED, eye, point, -1);
            case 3 -> new Fx(Effect.BULLET, actor, now, 8, awake, RIGHT | SMALL, eye, point, -1);
            case 4 -> new Fx(Effect.RECOIL, actor, now, 20, awake, BOTH, eye, point.subtract(eye).normalize(), -1);
            default -> new Fx(Effect.BULLET, actor, now, 8, awake, combo % 3 + 1, eye, point, -1);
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
                if (ctx.player() instanceof ServerPlayer p) PistolasSkills.input(p, v.key);
            }));
            r.playToClient(Status.TYPE, Status.CODEC, (v, ctx) -> ctx.enqueueWork(() -> status.accept(v)));
            r.playToClient(Fx.TYPE, Fx.CODEC, (v, ctx) -> ctx.enqueueWork(() -> effects.accept(v)));
        });
    }
}
