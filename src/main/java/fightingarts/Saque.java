package fightingarts;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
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

/** Saque Rubro: a arma, a tabela de numeros, os tempos e as mensagens de rede. O cliente so manda qual tecla foi apertada. */
public final class Saque {
    // ---------------------------------------------------------------- a arma
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(FightingArts.MOD_ID);
    /** Dano na mao 7 e velocidade 1.6, como as outras espadas do mod. */
    public static final DeferredItem<SwordItem> KATANA = ITEMS.register("iai_katana", () -> new SwordItem(Tiers.DIAMOND,
            new Item.Properties().rarity(net.minecraft.world.item.Rarity.UNCOMMON).attributes(SwordItem.createAttributes(Tiers.DIAMOND, 3, -2.4f))));

    private static TagKey<Item> tag(String name) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, name));
    }

    /** Packs podem por e tirar espadas daqui. */
    public static final TagKey<Item> BLADES = tag("iai_blades"), NOT_BLADES = tag("not_iai_blades");
    private static final List<String> CURVED = List.of("katana", "saber", "sabre", "tachi", "wakizashi", "nodachi", "odachi");

    /** Qual item abre o estilo: a katana do mod e qualquer katana ou sabre de outro mod, pelo nome ou pela tag. */
    public static boolean weapon(ItemStack s) {
        if (s.isEmpty() || s.is(NOT_BLADES) || s.is(MatterItems.BLADE.get())) return false;
        if (s.is(KATANA.get()) || s.is(BLADES)) return true;
        if (!(s.is(ItemTags.SWORDS) || s.getItem() instanceof SwordItem)) return false;
        String id = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
        return CURVED.stream().anyMatch(id::contains);
    }

    /** O item que os testes e as fotos equipam. Tem que passar em weapon(). */
    public static ItemStack sample() { return new ItemStack(KATANA.get()); }

    // ---------------------------------------------------------------- relogio: vem dos clipes, escrito por tools/estilos/animar.py
    /**
     * Tempos em segundos, em pares (comeca, acaba).
     * @param out     a lamina esta fora da bainha
     * @param lead    a lamina corre pela boca da bainha, na saida e na volta
     * @param hand    a mao esquerda segura a bainha
     * @param see     o mesmo em primeira pessoa
     * @param impact  o instante do estouro do despertar, ou -1
     */
    public record Timing(double length, double[] out, double[] lead, double[] hand, double[] see, double impact) {
        private static double[] list(JsonObject o, String key) {
            if (!o.has(key)) return new double[0];
            var a = o.getAsJsonArray(key);
            double[] out = new double[a.size()];
            for (int i = 0; i < out.length; i++) out[i] = a.get(i).getAsDouble();
            return out;
        }

        private static double within(double[] spans, double t, double soft) {
            double most = 0;
            for (int i = 0; i + 1 < spans.length; i += 2) most = Math.max(most, Math.min(ease((t - spans[i]) / soft + 1), ease((spans[i + 1] - t) / soft + 1)));
            return most;
        }

        /** A lamina esta na mao direita e nao na bainha. */
        public boolean drawn(double t) {
            for (int i = 0; i + 1 < out.length; i += 2) if (t >= out[i] && t < out[i + 1]) return true;
            return false;
        }

        /** Quanto a bainha esta na mao esquerda em vez da cintura, de 0 a 1. */
        public double held(double t) { return within(hand, t, .10); }

        public boolean seen(double t) { return within(see, t, 1e-4) > 0; }

        /** Quanto a bainha guia a lamina, de 0 a 1. */
        public double led(double t) { return within(lead, t, .035); }
    }

    private static final Map<String, Timing> TIMINGS = new HashMap<>();
    static {
        try (var stream = Saque.class.getResourceAsStream("/assets/fightingarts/styles/saque_timing.json")) {
            JsonParser.parseReader(new InputStreamReader(Objects.requireNonNull(stream), StandardCharsets.UTF_8)).getAsJsonObject().entrySet().forEach(e -> {
                JsonObject o = e.getValue().getAsJsonObject();
                TIMINGS.put(e.getKey(), new Timing(o.has("length") ? o.get("length").getAsDouble() : 1, Timing.list(o, "out"), Timing.list(o, "lead"),
                        Timing.list(o, "hand"), Timing.list(o, "see"), o.has("impact") ? o.get("impact").getAsDouble() : -1));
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

    public static final int RUSH = 1, RETREAT = 2, STOMP = 3, VOYAGE = 4, ZIGZAG = 5, FANGS = 6, CUT = 7;
    /** Acoes que nao sao teclas: combo, corte de saida da viagem, o corte da 7 sendo solto e o pouso de quem desistiu dela. */
    public static final int BASIC = 10, EXIT = 11, RELEASE = 12, LAND = 13;
    /** Pedidos que a tecla solta manda. */
    public static final int LET_GO = 20, GIVE_UP = 21;
    /** A viagem gasta por segundo e nao por uso: o numero dela e o que sai por segundo. */
    private static final Move[] MOVES = {null, new Move(25, 70), new Move(30, 150), new Move(40, 180), new Move(5, 60),
            new Move(85, 420), new Move(70, 440), new Move(180, 6000)};

    /** Quantos ticks cada golpe do combo trava o proximo. Posicao 0 nao existe. */
    static final int[] RECOVERY = {0, 7, 7, 16};
    /** Tick em que cada golpe do combo acerta. O terceiro e uma cruz: desce e atravessa. */
    static final int[] BLOW_AT = {0, 2, 2, 4};
    static final int CROSS_AT = 7;
    /** Quanto dura cada skill em ticks: {normal, desperta}. A viagem e o desenho do corte acabam quando a tecla ou a energia acabam. */
    /** Tempo para riscar o corte da 7. */
    public static final int LIMIT = 120;
    static final int[][] TICKS = {{0, 0}, {15, 21}, {19, 28}, {21, 40}, {100000, 100000}, {33, 33}, {27, 27}, {LIMIT, LIMIT}};
    /** Em que ticks cada coisa acontece. O clipe chega la no mesmo tick (tick / 20 = segundos). */
    public static final int RUSH_AT = 4, RUSH_CLICK = 12, FRONT_AT = 3, BACK_AT = 4, BEHIND_AT = 8, RETREAT_CLICK = 16, UP_AT = 4,
            ZIG_FROM = 6, ZIG_EVERY = 2, ZIGS = 5, ZIG_CLICK = 23, FANGS_AT = 6, BITE_AT = 16, EXIT_AT = 2, CUT_AT = 2, CUT_CLICK = 30;
    static final int RELEASE_TICKS = 46, EXIT_TICKS = 12, SIMPLE_VOYAGE = 24, VOYAGE_LEAST = 6;
    public static final int HOP = 4;
    public static final int[] STOMP_AT = {12, 21, 31};
    /** As formas que fecham em volta do vulto, na ordem: triangulo, quadrado, hexagono, circulo. */
    public static final int[] SHAPE_AT = {9, 12, 15, 18};

    /** Dano em vezes o dano da arma: {normal, desperto}. */
    static final double[] BLOW_POWER = {0, .8, .85, .7}, STOMP_POWER = {1.1, 1.1, 2}, SHAPE_POWER = {.4, .4, .5, 1};
    static final double RUSH_POWER = 2.6, BOOM_POWER = 1.7, FRONT_POWER = 1.7, BEHIND_POWER = 1.7, STOMP_SINGLE = 2.7, PASS_POWER = .35, EXIT_POWER = 1.8,
            ZIG_POWER = .45, ZIG_OPEN = 4.2, FANGS_POWER = 1.3, BITE_POWER = 3, CUT_POWER = 12;
    /** O golpe de quem deixou a lamina descansar. */
    static final int CALM_TICKS = 30;
    public static final int REST = CALM_TICKS;
    static final double KEEN = 1.3;

    /** Alcance em blocos. O desenho usa os mesmos numeros. */
    public static final double[] RUSH_FAR = {9, 11}, STOMP_WIDE = {4.4, 5.4, 7};
    public static final double RETREAT_FAR = 7, UP_FAR = 6, ZIG_FAR = 14, ZIG_WIDE = 2.7, FANGS_FAR = 16, FANGS_WIDE = 3.4, SHAPE_WIDE = 3.2, BOOM_WIDE = 3.2;
    /** O circulo da 7: metade do angulo que ele cobre, e a que distancia dos olhos ele e desenhado. */
    public static final double CIRCLE = Math.toRadians(26), CIRCLE_AT = 3, LEAST_LINE = .35;

    public static Move move(int key) { return key == CUT ? new Move(MOVES[7].energy, SaqueConfig.cooldown()) : MOVES[key]; }

    /** Simples: so a viagem, curta. Comum: 1 a 4. Despertado: 1 a 7. */
    public static boolean enabled(StyleMode mode, int key) {
        return key >= 1 && key <= 7 && (key == VOYAGE || mode == StyleMode.AWAKENED || mode == StyleMode.COMMON && key <= 3);
    }

    /** Ponto i do zigue-zague entre dois lugares: 0 e a saida e ZIGS + 1 e a chegada. Uma parede ao lado encurta o passo. */
    public static Vec3 zig(net.minecraft.world.level.Level level, net.minecraft.world.entity.Entity who, Vec3 from, Vec3 to, int i) {
        if (i <= 0) return from;
        if (i > ZIGS) return to;
        Vec3 way = to.subtract(from), flat = new Vec3(way.x, 0, way.z);
        Vec3 side = flat.lengthSqr() < 1e-6 ? Vec3.ZERO : new Vec3(-flat.z, 0, flat.x).normalize().scale((i % 2 == 0 ? -1 : 1) * Math.min(ZIG_WIDE, way.length() * .24));
        return beside(level, who, from.lerp(to, (i - .35) / (ZIGS + .3)), side);
    }

    /** Ponto em que o corpo aparece no passo i da viagem, visto do caminho reto que o jogador segue. */
    public static Vec3 hop(long seed, int i) {
        if (i < 0) return Vec3.ZERO;
        double a = chance(seed, i * 3), b = chance(seed, i * 3 + 1), c = chance(seed, i * 3 + 2);
        return new Vec3((i % 2 == 0 ? 1 : -1) * (1.3 + 1.5 * a), -.5 + 2.3 * b * b, (c - .5) * 1.8);
    }

    private static double chance(long seed, int i) {
        long h = (seed * 0x9E3779B97F4A7C15L) ^ (i * 0xC2B2AE3D27D4EB4FL);
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        return ((h ^ h >>> 27) >>> 11) * 0x1.0p-53;
    }

    /** Um lugar ao lado de outro, sem atravessar parede. */
    public static Vec3 beside(net.minecraft.world.level.Level level, net.minecraft.world.entity.Entity who, Vec3 at, Vec3 step) {
        if (step.lengthSqr() < 1e-6) return at;
        Vec3 chest = at.add(0, 1, 0), end = chest.add(step.scale(1 + .4 / step.length()));
        var hit = level.clip(new net.minecraft.world.level.ClipContext(chest, end, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, who));
        double free = hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? 1 : Math.clamp((hit.getLocation().distanceTo(chest) - .4) / step.length(), 0, 1);
        return at.add(step.scale(free));
    }

    /** Um ponto do circulo da 7, de -1 a 1 para a direita e para cima, vira uma direcao a partir dos olhos. */
    public static Vec3 ray(float pitch, float yaw, double x, double y) {
        Vec3 ahead = Vec3.directionFromRotation(pitch, yaw), up = Vec3.directionFromRotation(pitch - 90, yaw), right = ahead.cross(up);
        double wide = Math.tan(CIRCLE);
        return ahead.add(right.scale(x * wide)).add(up.scale(y * wide)).normalize();
    }

    /** Os dois lados do corte. A linha riscada vai de uma borda a outra do circulo. @return null se ela e curta demais */
    public static Vec3[] fan(float pitch, float yaw, double ax, double ay, double bx, double by) {
        double[] chord = chord(ax, ay, bx, by);
        return chord == null ? null : new Vec3[]{ray(pitch, yaw, chord[0], chord[1]), ray(pitch, yaw, chord[2], chord[3])};
    }

    /** A linha entre dois pontos, esticada ate a borda do circulo. */
    public static double[] chord(double ax, double ay, double bx, double by) {
        double dx = bx - ax, dy = by - ay, size = Math.hypot(dx, dy);
        if (!(size >= LEAST_LINE) || size > 4) return null;
        dx /= size;
        dy /= size;
        double along = ax * dx + ay * dy, off = 1 - (ax * ax + ay * ay - along * along);
        if (off < .06) return null;
        double half = Math.sqrt(off);
        return new double[]{ax - dx * (along + half), ay - dy * (along + half), ax - dx * (along - half), ay - dy * (along - half)};
    }

    // ---------------------------------------------------------------- combos
    static final int CHAIN_TICKS = 40, CHAIN_STUNS = 2, QUEUE_TICKS = 8, REPAID_BLOWS = 2;

    /** Cada skill diferente que ja pegou o mesmo alvo tira 12% da seguinte, ate um piso de 64%. */
    static double chainShare(int before) { return Math.max(.64, 1 - .12 * before); }

    /** A partir de que tick uma acao que ACERTOU pode virar outra. */
    static int leaveAt(int action, int combo, boolean awake) {
        return switch (action) {
            case BASIC -> combo == 3 ? CROSS_AT + 2 : BLOW_AT[combo] + 2;
            case RUSH -> RUSH_AT + 4;
            case RETREAT -> BEHIND_AT + 3;
            case STOMP -> STOMP_AT[awake ? 2 : 0] + 3;
            case EXIT -> EXIT_AT + 3;
            case ZIGZAG -> ZIG_CLICK + 3;
            case FANGS -> BITE_AT + 2;
            default -> Integer.MAX_VALUE;
        };
    }

    // ---------------------------------------------------------------- rede (nao precisa mexer)
    public static Consumer<Status> status = s -> {};
    public static Consumer<Fx> effects = f -> {};

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> id(String key) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "saque_" + key));
    }

    /** A tecla e, na 7, a linha riscada: dois pontos do circulo, de -1 a 1 para a direita e para cima. */
    private record Input(int key, float ax, float ay, float bx, float by) implements CustomPacketPayload {
        static final Type<Input> TYPE = id("input");
        static final StreamCodec<RegistryFriendlyByteBuf, Input> CODEC = StreamCodec.of((b, v) -> {
            b.writeByte(v.key);
            if (v.key != RELEASE) return;
            b.writeFloat(v.ax);
            b.writeFloat(v.ay);
            b.writeFloat(v.bx);
            b.writeFloat(v.by);
        }, b -> {
            int key = b.readByte();
            return key != RELEASE ? new Input(key, 0, 0, 0, 0) : new Input(key, b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat());
        });
        public Type<Input> type() { return TYPE; }
    }

    /**
     * O que todos precisam saber do lutador.
     * @param calm  tick em que a lamina termina de descansar e o proximo golpe fica mais forte, ou 0
     * @param keen  a acao atual gastou esse descanso
     */
    public record Status(UUID actor, int action, int combo, long start, long[] ready, long calm, boolean keen) implements CustomPacketPayload {
        static final Type<Status> TYPE = id("state");
        static final StreamCodec<RegistryFriendlyByteBuf, Status> CODEC = StreamCodec.of((b, s) -> {
            b.writeUUID(s.actor);
            b.writeByte(s.action);
            b.writeByte(s.combo);
            b.writeLong(s.start);
            b.writeLongArray(s.ready);
            b.writeLong(s.calm);
            b.writeBoolean(s.keen);
        }, b -> new Status(b.readUUID(), b.readByte(), b.readByte(), b.readLong(), b.readLongArray(null, 8), b.readLong(), b.readBoolean()));
        public Type<Status> type() { return TYPE; }
    }

    /** Efeitos que o servidor manda desenhar. Um nome novo entra aqui e ganha um case em SaqueVfx.start. */
    public enum Effect { SWING, COIL, BLINK, RIFT, BOOM, DECOY, SLAM, PASS, ZIGZAG, FANGS, CLICK, GLINT, DODGE, GATHER, AWAKEN, READY, OPEN, STRUCK, RUBBLE }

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

    /** O corte da 7: sai dos olhos e abre entre duas direcoes. @param scars lugares em que ele entrou em alguma coisa */
    public record Slice(int actor, long start, Vec3 eye, Vec3 a, Vec3 b, float far, Vec3[] scars) implements CustomPacketPayload {
        static final Type<Slice> TYPE = id("slice");
        static final StreamCodec<RegistryFriendlyByteBuf, Slice> CODEC = StreamCodec.of((b, s) -> {
            b.writeInt(s.actor);
            b.writeLong(s.start);
            b.writeVec3(s.eye);
            b.writeVec3(s.a);
            b.writeVec3(s.b);
            b.writeFloat(s.far);
            b.writeVarInt(s.scars.length);
            for (Vec3 v : s.scars) b.writeVec3(v);
        }, b -> {
            int actor = b.readInt();
            long start = b.readLong();
            Vec3 eye = b.readVec3(), x = b.readVec3(), y = b.readVec3();
            float far = b.readFloat();
            Vec3[] scars = new Vec3[Math.min(256, b.readVarInt())];
            for (int i = 0; i < scars.length; i++) scars[i] = b.readVec3();
            return new Slice(actor, start, eye, x, y, far, scars);
        });
        public Type<Slice> type() { return TYPE; }

        /** Para que lado o corte olha: a parte de cima fica deste lado. */
        public Vec3 normal() { return SaqueCut.normal(a, b); }
    }

    /**
     * Um pedaco solto do mundo. Os blocos ja nao estao la: cada cliente desenha o pedaco caindo por conta propria.
     * @param at     cada bloco em relacao a origin, tres bytes juntos
     * @param states o que era cada bloco
     * @param fall   como ele cai, igual no servidor e no cliente
     */
    public record Piece(int number, BlockPos origin, int[] at, int[] states, SaqueFall fall) implements CustomPacketPayload {
        static final Type<Piece> TYPE = id("piece");
        static final StreamCodec<RegistryFriendlyByteBuf, Piece> CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.number);
            b.writeBlockPos(p.origin);
            b.writeVarIntArray(p.at);
            b.writeVarIntArray(p.states);
            p.fall.write(b);
        }, b -> new Piece(b.readVarInt(), b.readBlockPos(), b.readVarIntArray(8192), b.readVarIntArray(8192), SaqueFall.read(b)));
        public Type<Piece> type() { return TYPE; }

        static int pack(int x, int y, int z) { return (x & 255) << 16 | (y & 255) << 8 | z & 255; }

        /** Lugar do bloco i em relacao a origin. */
        public BlockPos offset(int i) { return new BlockPos((byte) (at[i] >> 16), (byte) (at[i] >> 8), (byte) at[i]); }
    }

    public static Consumer<Slice> slices = s -> {};
    public static Consumer<Piece> pieces = p -> {};

    public static void input(int key) { PacketDistributor.sendToServer(new Input(key, 0, 0, 0, 0)); }

    public static void release(float ax, float ay, float bx, float by) { PacketDistributor.sendToServer(new Input(RELEASE, ax, ay, bx, by)); }

    static void register(IEventBus bus) {
        ITEMS.register(bus);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.COMBAT) e.accept(KATANA);
        });
        bus.addListener((RegisterPayloadHandlersEvent e) -> {
            var r = e.registrar("1");
            r.playToServer(Input.TYPE, Input.CODEC, (v, ctx) -> ctx.enqueueWork(() -> {
                if (!(ctx.player() instanceof ServerPlayer p)) return;
                if (v.key == RELEASE) SaqueSkills.release(p, v.ax, v.ay, v.bx, v.by);
                else SaqueSkills.input(p, v.key);
            }));
            r.playToClient(Status.TYPE, Status.CODEC, (v, ctx) -> ctx.enqueueWork(() -> status.accept(v)));
            r.playToClient(Slice.TYPE, Slice.CODEC, (v, ctx) -> ctx.enqueueWork(() -> slices.accept(v)));
            r.playToClient(Piece.TYPE, Piece.CODEC, (v, ctx) -> ctx.enqueueWork(() -> pieces.accept(v)));
            r.playToClient(Fx.TYPE, Fx.CODEC, (v, ctx) -> ctx.enqueueWork(() -> effects.accept(v)));
        });
    }
}
