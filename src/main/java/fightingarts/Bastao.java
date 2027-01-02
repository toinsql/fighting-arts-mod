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

/** Bastão: a arma, a tabela de numeros, os tempos e as mensagens de rede. O cliente so manda qual tecla foi apertada. */
public final class Bastao {
    // ---------------------------------------------------------------- a arma
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(FightingArts.MOD_ID);
    /** Dano na mao = 1 + 3 do diamante + o numero (aqui 3) = 7. Velocidade = 4 + o numero (aqui -2.4) = 1.6. */
    public static final DeferredItem<SwordItem> WEAPON = ITEMS.register("bastao_arma", () -> new SwordItem(Tiers.DIAMOND,
            new Item.Properties().attributes(SwordItem.createAttributes(Tiers.DIAMOND, 3, -2.4f))));

    /** Qual item abre o estilo. Para usar um item que ja existe, troque por: s.is(net.minecraft.world.item.Items.TRIDENT) */
    public static boolean weapon(ItemStack s) { return s.is(WEAPON.get()); }

    /** O item que os testes e as fotos equipam. Tem que passar em weapon(). */
    public static ItemStack sample() { return new ItemStack(WEAPON.get()); }

    // ---------------------------------------------------------------- relogio: vem dos clipes, escrito por tools/estilos/animar.py
    /**
     * Tempos em segundos.
     * @param draw    o bastao esta na mao daqui em diante, ou -1
     * @param sheath  o bastao esta na mao ate aqui, ou -1
     * @param impact  o instante do estouro do despertar, ou -1
     * @param staff   a trilha do bastao, de quatro em quatro: segundo, comprimento, onde a mao segura, graus que ele girou nela
     * @param eyes    a mesma trilha em primeira pessoa
     */
    public record Timing(double length, double draw, double sheath, double impact, double[] staff, double[] eyes) {
        private static double one(JsonObject o, String key) { return o.has(key) ? o.get(key).getAsDouble() : -1; }

        private static double[] list(JsonObject o, String key) {
            if (!o.has(key)) return new double[0];
            var a = o.getAsJsonArray(key);
            double[] out = new double[a.size()];
            for (int i = 0; i < out.length; i++) out[i] = a.get(i).getAsDouble();
            return out;
        }

        /** Comprimento, onde a mao segura e giro neste segundo, ou null quando o clipe nao mexe no bastao. */
        public double[] staff(double t, boolean fp) {
            double[] k = fp && eyes.length > 0 ? eyes : staff;
            if (k.length == 0) return null;
            int i = 0;
            while (i + 8 <= k.length && k[i + 4] <= t) i += 4;
            if (i + 8 > k.length || t <= k[0]) return new double[]{k[i + 1], k[i + 2], k[i + 3]};
            double f = Math.clamp((t - k[i]) / Math.max(1e-6, k[i + 4] - k[i]), 0, 1);
            return new double[]{k[i + 1] + (k[i + 5] - k[i + 1]) * f, k[i + 2] + (k[i + 6] - k[i + 2]) * f, k[i + 3] + (k[i + 7] - k[i + 3]) * f};
        }
    }

    private static final Map<String, Timing> TIMINGS = new HashMap<>();
    static {
        try (var stream = Bastao.class.getResourceAsStream("/assets/fightingarts/styles/bastao_timing.json")) {
            JsonParser.parseReader(new InputStreamReader(Objects.requireNonNull(stream), StandardCharsets.UTF_8)).getAsJsonObject().entrySet().forEach(e -> {
                JsonObject o = e.getValue().getAsJsonObject();
                TIMINGS.put(e.getKey(), new Timing(Timing.one(o, "length"), Timing.one(o, "draw"), Timing.one(o, "sheath"), Timing.one(o, "impact"),
                        Timing.list(o, "staff"), Timing.list(o, "eyes")));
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

    public static final int POLE = 1, SKIP = 2, PILE = 3, LEAP = 4, QUARRY = 5, BUILD = 6, COLUMN = 7;
    /** Acoes que nao sao teclas. */
    public static final int BASIC = 10, DIVE = 11, DIVE_LAND = 12, CATCH = 13;
    /** Os tres jeitos da tecla 6, no combo do Status: olhando para a frente, para baixo, ou agachado. */
    public static final int WALL = 0, TOWER = 1, SHIELD = 2;
    /** A recarga da 2 comeca quando o bastao volta para a mao. */
    private static final Move[] MOVES = {null, new Move(40, 180), new Move(24, 24), new Move(45, 200), new Move(20, 90),
            new Move(85, 400), new Move(60, 440), new Move(180, 1800)};

    /** Quantos ticks cada golpe do combo trava o proximo. Posicao 0 nao existe. */
    static final int[] RECOVERY = {0, 9, 10, 18};
    /** Tick em que cada golpe do combo acerta. Tem que bater com o clipe hit1, hit2, hit3. */
    static final int[] BLOW_AT = {0, 3, 3, 6};
    /** Quanto dura cada skill em ticks: {normal, desperta}. O salto acaba no chao e a 2 acaba quando o bastao volta. */
    static final int[][] TICKS = {{0, 0}, {27, 32}, {140, 140}, {26, 38}, {300, 300}, {54, 54}, {26, 26}, {80, 80}};

    // 1, Giro no Mastro. Os chutes de passagem e o coice com os dois pes.
    public static final int[][] POLE_AT = {{9, 14, 22}, {9, 14, 19, 27}};
    public static final int POLE_PLANT = 6;
    static final double[][] POLE_POWER = {{.7, .7, 1.3}, {.7, .7, .7, 1.6}};
    public static final double[][] POLE_RADIUS = {{3.2, 3.2, 3.8}, {3.2, 4.4, 5.6, 6}};
    // 2, Quique.
    public static final int SKIP_AT = 6, SKIP_MOST = 5, CRUSH_AT = 6;
    static final double SKIP_POWER = 1.3, SKIP_MANY = .9, CRUSH_POWER = 1.5, SKIP_REACH = 15, SKIP_HOP = 9;
    // 3, Bate-Estaca.
    public static final int PILE_JUMP = 4, PILE_TOP = 12, PILE_AT = 16, PILE_ERUPT = 29;
    static final double PILE_REACH = 9, PILE_SIDE = 1.2, PILE_RISE = 2.3;
    static final double[] PILE_POWER = {2.7, 1.5};
    public static final double PILE_RADIUS = 2.8, ERUPT_RADIUS = 3.6;
    // 5, Pedreira. O ultimo bloco e o grande.
    public static final int[] QUARRY_AT = {10, 16, 22, 28, 34, 46};
    public static final int POP = 5;
    static final double ROCK_POWER = .9, BOULDER_POWER = 2.7, ROCK_SPEED = 1.9, ROCK_RANGE = 30;
    public static final double ROCK_RADIUS = 1.6, BOULDER_RADIUS = 3.3;
    // 6, Obra.
    public static final int WALL_AT = 8, TOWER_AT = 6, SHIELD_AT = 12, RISE = 7, TOWER_HIGH = 16, WALL_WIDE = 3, WALL_HIGH = 5;
    static final int BUILD_LIFE = 240, PLATES = 6, PLATES_FRIEND = 3, PLATES_LIFE = 220;
    static final double WALL_POWER = .9, PLATE_POWER = .5, PLATE_HOLD = .62, FRIENDS = 7;
    // 7, Coluna do Mundo.
    public static final int DRIVE_AT = 14, GROW_FROM = 16, GROW_TO = 34, AIM_TO = 44, FALL_AT = 56, SHRINK_TO = 68;
    public static final double COLUMN_HIGH = 15, COLUMN_WIDE = 2.6, COLUMN_TIP = 4.6;
    static final double COLUMN_POWER = 8.5;

    static final double[] BLOW_POWER = {0, .85, .9, 1.4};
    static final double DIVE_POWER = 2.2;
    public static final double DIVE_RADIUS = 3.4;

    // A Crosta.
    public static final int CRUST = 3;
    static final int CRUST_LIFE = 500;
    static final double CRUST_HOLD = .74, HEAVY = 1.25;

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
            case POLE -> POLE_AT[awake ? 1 : 0][awake ? 3 : 2] + 3;
            case PILE -> awake ? PILE_ERUPT + 3 : PILE_AT + 5;
            case QUARRY -> QUARRY_AT[5] + 3;
            case BUILD -> combo == TOWER ? TOWER_AT + TOWER_HIGH + 2 : WALL_AT + RISE + 2;
            case CATCH -> awake ? CRUSH_AT + 2 : 3;
            default -> Integer.MAX_VALUE;
        };
    }

    /** Skills que podem emendar mesmo sem acertar. */
    static boolean fliesAlone(int action) { return action == BUILD || action == CATCH || action == QUARRY; }

    // ---------------------------------------------------------------- rede (nao precisa mexer)
    public static Consumer<Status> status = s -> {};
    public static Consumer<Fx> effects = f -> {};

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> id(String key) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "bastao_" + key));
    }

    private record Input(int key) implements CustomPacketPayload {
        static final Type<Input> TYPE = id("input");
        static final StreamCodec<RegistryFriendlyByteBuf, Input> CODEC = StreamCodec.of((b, v) -> b.writeByte(v.key), b -> new Input(b.readByte()));
        public Type<Input> type() { return TYPE; }
    }

    /**
     * O que todos precisam saber do lutador.
     * @param action  acao atual, @param combo golpe do combo ou jeito da tecla 6, @param start quando comecou, @param ready quando cada skill volta
     * @param layers  aneis de pedra no bastao, @param earth de que bloco eles sao, @param until quando eles caem
     * @param thrown  o bastao esta voando, fora da mao
     */
    public record Status(UUID actor, int action, int combo, long start, long[] ready, int layers, int earth, long until, boolean thrown) implements CustomPacketPayload {
        static final Type<Status> TYPE = id("state");
        static final StreamCodec<RegistryFriendlyByteBuf, Status> CODEC = StreamCodec.of((b, s) -> {
            b.writeUUID(s.actor);
            b.writeByte(s.action);
            b.writeByte(s.combo);
            b.writeLong(s.start);
            b.writeLongArray(s.ready);
            b.writeByte(s.layers);
            b.writeVarInt(s.earth);
            b.writeLong(s.until);
            b.writeBoolean(s.thrown);
        }, b -> new Status(b.readUUID(), b.readByte(), b.readByte(), b.readLong(), b.readLongArray(null, 8), b.readByte(), b.readVarInt(), b.readLong(), b.readBoolean()));
        public Type<Status> type() { return TYPE; }
    }

    /**
     * Efeitos que o servidor manda desenhar. Um nome novo entra aqui e ganha um case em BastaoVfx.start.
     * TAKE = um anel sai do chao, BREAK = um anel quebra, HEAVY = gasta os tres. SPAN = o bastao voando de um ponto a outro.
     * ROCK = bloco voando, BURST = bloco que estoura, PLATES = escudo de blocos de alguem.
     */
    public enum Effect { SLAM, TAKE, BREAK, HEAVY, PLANT, KICK, PILLARS, SPAN, BOUNCE, PIN, CRUSH, PILE, SINK, ERUPT, LAUNCH, LANDING, POP, ROCK, BURST, PLATES, WORK, GATHER, COLUMN, TOPPLE, FALLEN, READY, TAP, AWAKEN }

    /** @param n numero livre: qual golpe, qual alvo. @param block o bloco daquele chao. @param from e @param to lugares no mundo. Vec3.ZERO em from quer dizer "siga o lutador". */
    public record Fx(Effect kind, int actor, long start, int duration, boolean awake, int n, int block, Vec3 from, Vec3 to) implements CustomPacketPayload {
        static final Type<Fx> TYPE = id("effect");
        static final StreamCodec<RegistryFriendlyByteBuf, Fx> CODEC = StreamCodec.of((b, f) -> {
            b.writeEnum(f.kind);
            b.writeInt(f.actor);
            b.writeLong(f.start);
            b.writeVarInt(f.duration);
            b.writeBoolean(f.awake);
            b.writeVarInt(f.n);
            b.writeVarInt(f.block);
            b.writeVec3(f.from);
            b.writeVec3(f.to);
        }, b -> new Fx(b.readEnum(Effect.class), b.readInt(), b.readLong(), b.readVarInt(), b.readBoolean(), b.readVarInt(), b.readVarInt(), b.readVec3(), b.readVec3()));
        public Type<Fx> type() { return TYPE; }
    }

    /** Uma obra subindo do chao ou voltando para ele. Os blocos de verdade entram quando ela acaba de subir. rate = blocos por tick. */
    public record Work(long start, int ticks, boolean down, int high, java.util.List<net.minecraft.core.BlockPos> cells, int[] blocks) implements CustomPacketPayload {
        static final Type<Work> TYPE = id("work");
        static final StreamCodec<RegistryFriendlyByteBuf, Work> CODEC = StreamCodec.of((b, w) -> {
            b.writeLong(w.start);
            b.writeVarInt(w.ticks);
            b.writeBoolean(w.down);
            b.writeVarInt(w.high);
            b.writeVarInt(w.blocks.length);
            for (int i = 0; i < w.blocks.length; i++) {
                b.writeBlockPos(w.cells.get(i));
                b.writeVarInt(w.blocks[i]);
            }
        }, b -> {
            long start = b.readLong();
            int ticks = b.readVarInt();
            boolean down = b.readBoolean();
            int high = b.readVarInt(), n = Math.min(4096, b.readVarInt());
            var cells = new java.util.ArrayList<net.minecraft.core.BlockPos>(n);
            int[] blocks = new int[n];
            for (int i = 0; i < n; i++) {
                cells.add(b.readBlockPos());
                blocks[i] = b.readVarInt();
            }
            return new Work(start, ticks, down, high, cells, blocks);
        });
        public Type<Work> type() { return TYPE; }
    }

    public static Consumer<Work> works = w -> {};

    /** O desenho do golpe de uma criatura que usa este estilo. slot = tecla, 0 = clique. A lista dela e STAFF, em MobTechnique. */
    static Fx mob(net.minecraft.world.entity.Entity mob, int slot, long now, boolean awake, int combo, Vec3 feet, Vec3 point) {
        int block = BastaoGround.id(BastaoGround.under(mob.level(), feet));
        return switch (slot) {
            case POLE -> new Fx(Effect.KICK, mob.getId(), now, 12, awake, 2, block, feet, new Vec3(3.2, 0, 0));
            case SKIP -> new Fx(Effect.BOUNCE, mob.getId(), now, 14, awake, 1, block, point, feet);
            case PILE -> new Fx(Effect.PILE, mob.getId(), now, 26, awake, 0, block, feet, feet.add(0, 2.6, 0));
            case LEAP -> new Fx(Effect.LANDING, mob.getId(), now, 24, awake, 1, block, feet, Vec3.ZERO);
            default -> combo == 2 ? new Fx(Effect.SLAM, mob.getId(), now, 20, awake, 0, block, new Vec3(point.x, feet.y, point.z), new Vec3(1.6, 0, 0))
                    : new Fx(Effect.TAP, mob.getId(), now, 6, awake, 0, block, point, Vec3.ZERO);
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
                if (ctx.player() instanceof ServerPlayer p) BastaoSkills.input(p, v.key);
            }));
            r.playToClient(Status.TYPE, Status.CODEC, (v, ctx) -> ctx.enqueueWork(() -> status.accept(v)));
            r.playToClient(Fx.TYPE, Fx.CODEC, (v, ctx) -> ctx.enqueueWork(() -> effects.accept(v)));
            r.playToClient(Work.TYPE, Work.CODEC, (v, ctx) -> ctx.enqueueWork(() -> works.accept(v)));
        });
    }
}
