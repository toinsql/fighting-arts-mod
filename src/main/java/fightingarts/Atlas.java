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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Atlas: a arma, a tabela de numeros, os tempos e as mensagens de rede. O cliente so manda qual tecla foi apertada. */
public final class Atlas {
    // ---------------------------------------------------------------- a arma
    public record School(int number, String item, String name, String wake, Move[] moves, SchoolScore score) {
        public int impact() { return score.beats(7,0,true).getLast().tick(); }
    }
    static final Map<Integer,School> BOOK = new java.util.LinkedHashMap<>();
    private static void add(int n,String item,String name,String wake,Move... moves) {
        BOOK.put(n,new School(n,item,name,wake,moves,new SchoolScore("atlas"+n)));
    }
    static {
        // SCHOOLS
        add(9, "simplymore:diamond_great_katana", "Arco de Bambu", "Floresta Curvada", new Move(20,120), new Move(30,180), new Move(35,220), new Move(15,100), new Move(40,340), new Move(55,440), new Move(135,1760));
        add(10, "simplyswords:diamond_claymore", "Dízimo da Cinza", "O Santo Oco", new Move(25,140), new Move(20,200), new Move(35,240), new Move(15,120), new Move(45,380), new Move(50,480), new Move(145,1920));
        add(12, "arsenal:diamond_dagger", "Rua sem Nome", "Toda Luz Mente", new Move(15,100), new Move(25,160), new Move(30,220), new Move(15,80), new Move(45,360), new Move(50,440), new Move(125,1700));
        add(13, "simplymore:diamond_backhand_blade", "Andorinha Inversa", "Migratória", new Move(20,120), new Move(25,160), new Move(35,240), new Move(15,80), new Move(45,300), new Move(40,400), new Move(130,1640));
        add(14, "simplymore:diamond_khopesh", "Balança de Anúbis", "Senhor das Duas Terras", new Move(20,140), new Move(30,220), new Move(25,200), new Move(15,100), new Move(45,360), new Move(55,420), new Move(145,1900));
        add(15, "simplyswords:diamond_sai", "Mãos de Ferro", "O Mestre das Cem Guardas", new Move(20,120), new Move(25,180), new Move(30,240), new Move(15,80), new Move(40,320), new Move(55,480), new Move(120,1600));
        add(17, "simplymore:diamond_great_spear", "Coroa de Franklin", "Rei das Tempestades", new Move(20,140), new Move(25,160), new Move(35,260), new Move(15,100), new Move(45,360), new Move(50,420), new Move(140,1800));
        add(19, "arsenal:diamond_javelin", "Constelação de Caça", "Órion", new Move(20,100), new Move(25,160), new Move(30,220), new Move(15,80), new Move(40,320), new Move(45,380), new Move(130,1680));
        add(21, "arsenal:diamond_gaundao", "Estandarte dos Ausentes", "O General que Voltou Sozinho", new Move(25,140), new Move(30,200), new Move(35,240), new Move(15,120), new Move(50,380), new Move(40,400), new Move(150,2000));
        add(22, "simplyswords:diamond_halberd", "Ofício do Porteiro", "A Porta de Cem Toneladas", new Move(20,120), new Move(25,160), new Move(35,260), new Move(15,80), new Move(40,320), new Move(55,420), new Move(135,1800));
        add(24, "minecraft:trident", "Reino de Baixamar", "O Mar Acima de Nós", new Move(20,120), new Move(25,180), new Move(35,240), new Move(15,100), new Move(40,340), new Move(55,460), new Move(150,2000));
        add(25, "simplymore:diamond_quarterstaff", "Bastão dos Nove Céus", "O Macaco que Roubou a Lua", new Move(20,100), new Move(30,200), new Move(30,240), new Move(15,80), new Move(40,300), new Move(50,380), new Move(135,1800));
        add(27, "simplyswords:diamond_scythe", "Último Barqueiro", "O Rio dos Esquecidos", new Move(20,120), new Move(25,180), new Move(35,240), new Move(15,100), new Move(45,360), new Move(55,440), new Move(145,1920));
        add(29, "minecraft:diamond_axe", "Coração de Carvalho", "A Árvore que Sangra", new Move(20,120), new Move(25,200), new Move(35,260), new Move(15,100), new Move(40,360), new Move(50,440), new Move(130,1720));
        add(31, "simplyswords:diamond_greataxe", "Verdugo das Horas", "Hora sem Perdão", new Move(25,140), new Move(30,200), new Move(35,280), new Move(15,100), new Move(45,380), new Move(55,500), new Move(150,2100));
        add(34, "arsenal:diamond_hammer", "Forja Ambulante", "Oficina do Sol", new Move(20,100), new Move(25,140), new Move(30,220), new Move(15,100), new Move(35,300), new Move(50,440), new Move(140,1920));
        add(35, "simplyswords:diamond_greathammer", "Ouvido da Montanha", "As Costelas do Mundo", new Move(15,100), new Move(30,200), new Move(35,260), new Move(15,100), new Move(40,340), new Move(55,440), new Move(145,1900));
        add(37, "minecraft:mace", "Fundo do Céu", "Atlas Desperto", new Move(20,120), new Move(30,200), new Move(35,240), new Move(15,100), new Move(45,340), new Move(55,460), new Move(145,1960));
        add(38, "simplyswords:diamond_twinblade", "Rosa dos Ventos", "Olho Azul", new Move(20,120), new Move(25,160), new Move(30,220), new Move(15,100), new Move(40,320), new Move(50,420), new Move(140,1840));
        add(39, "simplyswords:diamond_warglaive", "Coro de Morcegos", "A Caverna Acorda", new Move(15,100), new Move(25,180), new Move(35,240), new Move(15,100), new Move(40,320), new Move(55,400), new Move(135,1800));
        add(40, "simplyswords:diamond_chakram", "Anel de Saturno", "O Pequeno Sistema Solar", new Move(20,120), new Move(25,180), new Move(30,220), new Move(15,100), new Move(45,360), new Move(50,440), new Move(145,1900));
        add(45, "minecraft:crossbow", "Oficina do Cais", "A Última Guarnição", new Move(20,120), new Move(25,180), new Move(30,240), new Move(15,100), new Move(40,360), new Move(45,420), new Move(130,1760));
    }
    private static final Map<net.minecraft.world.item.Item,java.util.Optional<School>> CACHE=new java.util.concurrent.ConcurrentHashMap<>();
    public static School find(ItemStack stack) {
        if(stack.isEmpty()) return null;
        return CACHE.computeIfAbsent(stack.getItem(),item->java.util.Optional.ofNullable(resolve(stack))).orElse(null);
    }
    private static School resolve(ItemStack stack) {
        if (stack.isEmpty()) return null;
        String id=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        if (id.matches("arsenal:(heavy|dual|scatter)_crossbow")) return BOOK.get(45);
        for (var s:BOOK.values()) {
            if (id.equals(s.item) || s.item.contains(":diamond_") && id.matches(s.item.replace(":diamond_",":[a-z0-9_]+_"))) return s;
        }
        return null;
    }
    public static School school(StyleState s) {
        School found=s==null || s.swords().isEmpty()?null:find(s.swords().getFirst());
        return found==null?BOOK.get(9):found;
    }
    public static boolean weapon(ItemStack stack) { return find(stack)!=null; }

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
        try (var stream = Atlas.class.getResourceAsStream("/assets/fightingarts/styles/viela_timing.json")) {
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
    static final int[] RECOVERY = {0,11,12,15};

    /** Simples: so o salto. Comum: 1 a 4. Despertado: 1 a 7. */
    public static boolean enabled(StyleMode mode, int key) {
        return key >= 1 && key <= 7 && (key == LEAP || mode == StyleMode.AWAKENED || mode == StyleMode.COMMON && key <= 3);
    }

    // ---------------------------------------------------------------- combos (nao precisa mexer)
    static final int CHAIN_TICKS = 40, CHAIN_STUNS = 2, QUEUE_TICKS = 8, REPAID_BLOWS = 2;

    /** Cada skill diferente que ja pegou o mesmo alvo tira 12% da seguinte, ate um piso de 64%. */
    static double chainShare(int before) { return Math.max(.64, 1 - .12 * before); }

    static boolean fliesAlone(int action) { return false; }

    // ---------------------------------------------------------------- rede (nao precisa mexer)
    public static Consumer<Status> status = s -> {};
    public static Consumer<Fx> effects = f -> {};

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> id(String key) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "atlas_" + key));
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

    /** Efeitos que o servidor manda desenhar. Um nome novo entra aqui e ganha um case em AtlasVfx.start. */
    public enum Effect { READY, SIGN }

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
        bus.addListener((RegisterPayloadHandlersEvent e) -> {
            var r = e.registrar("1");
            r.playToServer(Input.TYPE, Input.CODEC, (v, ctx) -> ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer p) AtlasSkills.input(p, v.key);
            }));
            r.playToClient(Status.TYPE, Status.CODEC, (v, ctx) -> ctx.enqueueWork(() -> status.accept(v)));
            r.playToClient(Fx.TYPE, Fx.CODEC, (v, ctx) -> ctx.enqueueWork(() -> effects.accept(v)));
        });
    }
}
