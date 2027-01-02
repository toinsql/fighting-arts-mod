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

/** Boxe: as luvas, a tabela de numeros, os tempos e as mensagens de rede. O cliente so manda qual tecla foi apertada. */
public final class Boxe {
    // ---------------------------------------------------------------- a arma
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(FightingArts.MOD_ID);
    /** As luvas. Abrem o estilo no encaixe e nunca aparecem como item na mao: BoxeModel calca os dois punhos. Dano na mao = 1 + 3 do diamante + o numero (aqui 3) = 7. Velocidade = 4 + o numero (aqui -2.4) = 1.6. */
    public static final DeferredItem<SwordItem> WEAPON = ITEMS.register("boxe_arma", () -> new SwordItem(Tiers.DIAMOND,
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
        try (var stream = Boxe.class.getResourceAsStream("/assets/fightingarts/styles/boxe_timing.json")) {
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
    public static final int IMPACT = (int) Math.round(timing("enter_mode_full").impact * 20);

    public static double ease(double t) {
        double u = Math.clamp(t, 0, 1);
        return u * u * (3 - 2 * u);
    }

    // ---------------------------------------------------------------- tabela das skills
    /** Energia (o jogador tem 200) e recarga em ticks (20 = 1 segundo). */
    public record Move(int energy, int cooldown) {}

    public static final int RISE = 1, GATLING = 2, KNEE = 3, DASH = 4, HADOUKEN = 5, QUAKE = 6, PHOENIX = 7;
    /** Acoes que nao sao teclas: o clique, o soco que fecha a investida, a queda do Shoryuken e o gancho saltado. */
    public static final int BASIC = 10, SMASH = 11, RISE_LAND = 12, GAZELLE = 13;
    private static final Move[] MOVES = {null, new Move(35, 170), new Move(50, 240), new Move(45, 220), new Move(25, 110),
            new Move(80, 420), new Move(90, 480), new Move(180, 1800)};

    /** Quantos ticks cada golpe do combo trava o proximo. Posicao 0 nao existe. */
    static final int[] RECOVERY = {0, 8, 10, 18};
    /** Tick em que cada golpe do combo acerta. Tem que bater com o clipe hit1, hit2, hit3. */
    static final int[] BLOW_AT = {0, 3, 3, 5};
    /** Quanto dura cada skill em ticks: {normal, desperta}. O Shoryuken acaba no chao e a investida no soco. */
    static final int[][] TICKS = {{0, 0}, {70, 80}, {42, 42}, {26, 40}, {13, 15}, {34, 34}, {38, 38}, {64, 64}};

    // Os clipes de tools/art/boxe_poses.py batem nestes mesmos ticks.
    /** Shoryuken: sai do chao, e os golpes da subida. Quem errou fica mais tempo parado quando cai. */
    public static final int RISE_AT = 5;
    static final int[][] RISE_HITS = {{5, 8, 12}, {5, 7, 9, 11, 14}};
    static final double[][] RISE_POWER = {{.7, .5, 1.5}, {.5, .5, .5, .5, 1.75}};
    static final double[] RISE_LIFT = {.78, .96};
    static final int RISE_REST = 7, RISE_WHIFF = 15;

    /** Barragem: sete socos pesados, um a cada tres ticks, e o direto. Desperta, cada soco solta um tiro de fogo. */
    public static final int GATLING_AT = 5, GATLING_STEP = 3, GATLING_BLOWS = 7, GATLING_END = 30;
    static final double[] GATLING_POWER = {.22, .28}, GATLING_LAST = {1.25, 1.7};
    public static final double GATLING_REACH = 3.3, BOLT_FAR = 14, BOLT_SPEED = 2.2;

    /** Joelhada: as maos fecham, o joelho sobe. Desperta: outro joelho e a Palma de Fogo encostada. */
    public static final int GRAB_AT = 5, KNEE_AT = 11, KNEE2_AT = 16, PALM_AT = 25;
    static final double KNEE_POWER = 2.8, KNEE_AWAKE = .9, PALM_POWER = 2.1;
    public static final double GRAB_REACH = 3.2, PALM_FAR = 7;
    static final int DIZZY = 180, KNEE_STUN = 30;

    /** Investida: blocos por tick, e o que o soco do fim ou o gancho saltado tiram. */
    static final double[] DASH_SPEED = {.80, .96}, SMASH_POWER = {1.8, 2.3}, GAZELLE_POWER = {2.1, 2.6};
    public static final int SMASH_AT = 2, GAZELLE_AT = 5;
    /** O rastro de fogo da investida desperta: quanto fica, de quanto em quanto queima e quanto tira. */
    public static final int TRAIL_TICKS = 60;
    static final int TRAIL_STEP = 10;
    static final double TRAIL_POWER = .16;

    /** Hadouken: a bola arrasta quem pega e estoura no fim. Quem apanhou menos no caminho leva o resto no estouro. */
    public static final int WAVE_AT = 15, WAVE_LIFE = 28;
    static final int WAVE_HITS = 5, WAVE_STEP = 3;
    static final double WAVE_PULSE = .5, WAVE_BOOM = 4;
    public static final double WAVE_SPEED = .95, WAVE_WIDE = 1.3, WAVE_RADIUS = 3.6;

    /** Soco no ar: o punho racha o ar, seis ticks depois ele estoura em feixe, brasas que quicam e um lugar quente. */
    public static final int CRACK_AT = 14, BREAK_AT = 20, QUAKE_BALLS = 9, HEAT_TICKS = 80;
    static final double QUAKE_POWER = 4.4, BALL_POWER = .45, HEAT_POWER = .18;
    public static final double QUAKE_FAR = 18, QUAKE_WIDE = 1.7, QUAKE_NEAR = 4.5, BALL_RADIUS = 1.5, HEAT_RADIUS = 4.5;

    /** Fenix: nasce, sai com o soco, agarra quem encontra, sobe e despenca com todos. Depois disso a proxima morte nao vale. */
    public static final int WINGS_AT = 21, BIRD_AT = 30, CLIMB_AT = 46, FALL_AT = 51, CRASH_AT = 56, REBIRTH_TICKS = 240;
    static final double BIRD_POWER = 2.5, CRASH_POWER = 6.5, REBIRTH_LIFE = .4, REBIRTH_POWER = 2;
    public static final double BIRD_FAR = 21, BIRD_SPEED = 2.1, BIRD_WIDE = 2.4, BIRD_HIGH = 8, CRASH_RADIUS = 6.5, REBIRTH_RADIUS = 5;

    // ---------------------------------------------------------------- Brasa, a mecanica do estilo
    /** Cada golpe que entra acende uma brasa. Com cinco, a proxima skill (menos a investida e a Fenix) sai em chamas: mais dano e o alvo queima. */
    public static final int EMBERS = 5, EMBER_TICKS = 160, BURN_SECONDS = 4;
    static final double HOT = 1.25, WET = .8;
    /** Pe Firme: quanto do empurrao ele ignora no meio de uma skill. E quanto anda durante a barragem. */
    static final double FIRM = .8, SLOW_WALK = -.55;

    static final double[] BLOW_POWER = {0, .9, .95, 1.4};

    /** Onde a Fenix esta. t = ticks desde que saiu do punho, out = quantos ticks ela voou reto antes de subir. */
    public static Vec3 bird(Vec3 from, Vec3 to, double t, double out) {
        double climb = CLIMB_AT - BIRD_AT, fall = FALL_AT - BIRD_AT, crash = CRASH_AT - BIRD_AT;
        if (t <= out) return from.lerp(to, out <= 0 ? 1 : t / out);
        Vec3 top = to.add(0, BIRD_HIGH, 0);
        if (t <= climb) {
            // Sobe numa volta larga, sem parar de bater as asas.
            double k = ease((t - out) / Math.max(1, climb - out)), w = k * Math.TAU;
            return to.lerp(top, k).add(Math.sin(w) * 1.8 * (1 - k * .5), 0, (1 - Math.cos(w)) * 1.2);
        }
        if (t <= fall) return top.add(0, .7 * Math.sin((t - climb) / (fall - climb) * Math.PI), 0);
        double k = Math.min(1, (t - fall) / (crash - fall));
        return top.lerp(to.add(0, -.6, 0), k * k);
    }

    /** Um passo de uma brasa que quica. Servidor e cliente usam a mesma conta. Devolve {lugar, velocidade}. */
    public static Vec3[] bounce(net.minecraft.world.level.Level level, net.minecraft.world.entity.Entity who, Vec3 at, Vec3 go) {
        Vec3 next = at.add(go);
        var wall = level.clip(new net.minecraft.world.level.ClipContext(at, next, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, who));
        if (wall.getType() != net.minecraft.world.phys.HitResult.Type.MISS) {
            var n = Vec3.atLowerCornerOf(wall.getDirection().getNormal());
            next = wall.getLocation().add(n.scale(.06));
            go = go.subtract(n.scale(1.72 * go.dot(n))).scale(.84);
        }
        return new Vec3[]{next, go.add(0, -.055, 0)};
    }

    public static Move move(int key) { return MOVES[key]; }

    /** Simples: so a investida. Comum: 1 a 4. Despertado: 1 a 7. */
    public static boolean enabled(StyleMode mode, int key) {
        return key >= 1 && key <= 7 && (key == DASH || mode == StyleMode.AWAKENED || mode == StyleMode.COMMON && key <= 3);
    }

    // ---------------------------------------------------------------- combos (nao precisa mexer)
    static final int CHAIN_TICKS = 40, CHAIN_STUNS = 2, QUEUE_TICKS = 8, REPAID_BLOWS = 2;

    /** Cada skill diferente que ja pegou o mesmo alvo tira 12% da seguinte, ate um piso de 64%. */
    static double chainShare(int before) { return Math.max(.64, 1 - .12 * before); }

    /** A partir de que tick uma skill que ACERTOU pode virar outra: logo depois do ultimo impacto. */
    static int leaveAt(int action, int combo, boolean awake) {
        return switch (action) {
            case BASIC -> BLOW_AT[combo] + 2;
            case RISE_LAND -> 3;
            case GATLING -> GATLING_END + 4;
            case KNEE -> (awake ? PALM_AT : KNEE_AT) + 4;
            case SMASH -> SMASH_AT + 4;
            case GAZELLE -> GAZELLE_AT + 5;
            case HADOUKEN -> WAVE_AT + 6;
            case QUAKE -> BREAK_AT + 5;
            default -> Integer.MAX_VALUE;
        };
    }

    /** Skills cujo golpe sai da mao e segue sozinho. Podem emendar mesmo sem acertar. */
    static boolean fliesAlone(int action) { return action == HADOUKEN; }

    // ---------------------------------------------------------------- rede (nao precisa mexer)
    public static Consumer<Status> status = s -> {};
    public static Consumer<Fx> effects = f -> {};

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> id(String key) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "boxe_" + key));
    }

    private record Input(int key) implements CustomPacketPayload {
        static final Type<Input> TYPE = id("input");
        static final StreamCodec<RegistryFriendlyByteBuf, Input> CODEC = StreamCodec.of((b, v) -> b.writeByte(v.key), b -> new Input(b.readByte()));
        public Type<Input> type() { return TYPE; }
    }

    /** O que todos precisam saber do lutador: acao atual, golpe do combo, quando comecou e quando cada skill volta. */
    /** @param embers brasas acesas, @param emberEnd quando apagam, @param hot a skill atual saiu em chamas, @param rebirth ate quando a Fenix o traz de volta */
    public record Status(UUID actor, int action, int combo, long start, long[] ready, int embers, long emberEnd, boolean hot, long rebirth) implements CustomPacketPayload {
        static final Type<Status> TYPE = id("state");
        static final StreamCodec<RegistryFriendlyByteBuf, Status> CODEC = StreamCodec.of((b, s) -> {
            b.writeUUID(s.actor);
            b.writeByte(s.action);
            b.writeByte(s.combo);
            b.writeLong(s.start);
            b.writeLongArray(s.ready);
            b.writeByte(s.embers);
            b.writeLong(s.emberEnd);
            b.writeBoolean(s.hot);
            b.writeLong(s.rebirth);
        }, b -> new Status(b.readUUID(), b.readByte(), b.readByte(), b.readLong(), b.readLongArray(null, 8), b.readByte(), b.readLong(), b.readBoolean(), b.readLong()));
        public Type<Status> type() { return TYPE; }
    }

    /** Efeitos que o servidor manda desenhar. Um nome novo entra aqui e ganha um case em BoxeVfx.start. */
    public enum Effect {
        SWING, CONTACT, RISE, LAND, GATLING, STRAIGHT, BOLT, GRAB, KNEE, PALM, DASH, TRAIL, SMASH, GAZELLE,
        CUP, WAVE, BOOM, WIND, CRACK, BREAK, BALL, POP, HEAT, KNEEL, WINGS, BIRD, SEIZE, CRASH, REBIRTH,
        FULL, GLOVES, GATHER, KINDLE, AWAKEN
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
        Vec3 way = point.subtract(eye).multiply(1, 0, 1).normalize();
        return switch (slot) {
            case 1 -> new Fx(Effect.RISE, actor, now, 26, awake, 0, feet, way);
            case 2 -> new Fx(Effect.STRAIGHT, actor, now, 14, awake, 0, eye.add(0, -.3, 0), way);
            case 3 -> new Fx(Effect.KNEE, actor, now, 16, awake, 0, point, way);
            case 4 -> new Fx(Effect.SMASH, actor, now, 14, awake, 0, eye.add(0, -.3, 0), way);
            default -> new Fx(Effect.SWING, actor, now, 9, awake, combo + 1, Vec3.ZERO, Vec3.ZERO);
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
                if (ctx.player() instanceof ServerPlayer p) BoxeSkills.input(p, v.key);
            }));
            r.playToClient(Status.TYPE, Status.CODEC, (v, ctx) -> ctx.enqueueWork(() -> status.accept(v)));
            r.playToClient(Fx.TYPE, Fx.CODEC, (v, ctx) -> ctx.enqueueWork(() -> effects.accept(v)));
        });
    }
}
