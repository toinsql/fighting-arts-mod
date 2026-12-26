package fightingarts;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attributes;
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

/** Shared words of the fencing style: its blade, its moves, its clock and its messages. Only keys travel upstream. */
public final class Esgrima {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(FightingArts.MOD_ID);
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, FightingArts.MOD_ID);
    /** Long and light: fast for its reach, with the strength of an iron blade and a little more. */
    public static final DeferredItem<SwordItem> CANE_SWORD = ITEMS.register("cane_sword", () -> new SwordItem(Tiers.DIAMOND,
            new Item.Properties().rarity(net.minecraft.world.item.Rarity.UNCOMMON).attributes(SwordItem.createAttributes(Tiers.DIAMOND, 3, -2.0f)
                    .withModifierAdded(Attributes.ENTITY_INTERACTION_RANGE, new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                            ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "cane_reach"), .5,
                            net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND))));

    private static final class Mark extends MobEffect {
        Mark(int color) { super(MobEffectCategory.HARMFUL, color); }
    }

    public static final DeferredHolder<MobEffect, MobEffect> BLEEDING = EFFECTS.register("bleeding", () -> new Mark(0xa5162a));
    public static final DeferredHolder<MobEffect, MobEffect> BLURRED = EFFECTS.register("blurred", () -> new Mark(0x9fd8f2));

    // ---------------------------------------------------------------- which swords it takes
    private static TagKey<Item> tag(String name) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, name));
    }

    /** Packs may add or remove swords here. */
    public static final TagKey<Item> BLADES = tag("fencing_blades"), NOT_BLADES = tag("not_fencing_blades");
    private static final List<String> SLIM = List.of("rapier", "longsword", "long_sword", "katana", "saber", "sabre", "estoc", "foil", "cutlass", "tachi", "uchigatana",
            "scimitar", "epee", "florete", "cane_sword", "smallsword", "jian", "wakizashi", "nodachi", "odachi");
    private static final List<String> HEAVY = List.of("great", "claymore", "zweihander", "buster", "cleaver", "warglaive", "glaive", "halberd", "hammer", "axe", "scythe", "spear", "lance",
            "dagger", "knife", "chakram", "twinblade", "sai", "gaundao", "machete", "colossal", "giant", "wooden_", "ultra", "flamberge", "greataxe", "_staff");

    /** Any long and light sword: named like one, or a plain sword that swings at least as fast as the ones of the game. */
    public static boolean blade(ItemStack stack) {
        if (stack.isEmpty() || stack.is(NOT_BLADES) || stack.is(MatterItems.BLADE.get())) return false;
        if (stack.is(BLADES)) return true;
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().toLowerCase(Locale.ROOT);
        boolean sword = stack.is(ItemTags.SWORDS) || stack.getItem() instanceof SwordItem;
        if (SLIM.stream().anyMatch(id::contains)) return sword || attack(stack) > 1;
        if (!sword || HEAVY.stream().anyMatch(id::contains)) return false;
        return speed(stack) >= -2.45;
    }

    private static double sum(ItemStack stack, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> wanted) {
        double[] total = {0};
        stack.forEachModifier(net.minecraft.world.entity.EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.equals(wanted) && modifier.operation() == net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE)
                total[0] += modifier.amount();
        });
        return total[0];
    }

    private static double speed(ItemStack stack) { return sum(stack, Attributes.ATTACK_SPEED); }
    private static double attack(ItemStack stack) { return sum(stack, Attributes.ATTACK_DAMAGE); }

    // ---------------------------------------------------------------- clock of the clips
    /** @param draw the blade is in the hand from here on, @param sheath and until here before. @param hand span in which the other hand holds the sheath, @param see the same for the eyes of the fighter */
    public record Timing(double length, double draw, double sheath, double handFrom, double handTo, double seeFrom, double seeTo, double impact) {}

    private static final java.util.Map<String, Timing> TIMINGS = new java.util.HashMap<>();
    static {
        try (var stream = Esgrima.class.getResourceAsStream("/assets/fightingarts/styles/esgrima_timing.json")) {
            JsonParser.parseReader(new InputStreamReader(Objects.requireNonNull(stream), StandardCharsets.UTF_8)).getAsJsonObject().entrySet().forEach(e -> {
                JsonObject o = e.getValue().getAsJsonObject();
                var hand = o.has("hand") ? o.getAsJsonArray("hand") : null;
                var see = o.has("see") ? o.getAsJsonArray("see") : null;
                TIMINGS.put(e.getKey(), new Timing(o.get("length").getAsDouble(), o.has("draw") ? o.get("draw").getAsDouble() : -1,
                        o.has("sheath") ? o.get("sheath").getAsDouble() : -1, hand == null ? -1 : hand.get(0).getAsDouble(),
                        hand == null ? -1 : hand.get(1).getAsDouble(), see == null ? -1 : see.get(0).getAsDouble(),
                        see == null ? -1 : see.get(1).getAsDouble(), o.has("impact") ? o.get("impact").getAsDouble() : -1));
            });
        } catch (java.io.IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    public static Timing timing(String clip) { return TIMINGS.get(clip); }

    public static double seconds(String phase, StyleMode mode) {
        return timing(EnxadaAnimationTiming.transition(phase, mode)).length;
    }

    static int duration(String phase, StyleMode mode) {
        int hold = phase.equals(StyleService.SIMPLE_DRAWING) || phase.equals("SHEATHING") ? 0 : phase.equals(StyleService.AWAKENING) ? 12 : 18;
        return (int) Math.ceil(seconds(phase, mode) * 20) + hold;
    }

    static final int IMPACT = (int) Math.round(timing("enter_mode_full").impact * 20);

    public static double ease(double t) {
        double u = Math.clamp(t, 0, 1);
        return u * u * (3 - 2 * u);
    }

    // ---------------------------------------------------------------- moves
    public record Move(String id, int energy, int cooldown) {}

    public static final int THROW = 1, PIERCE = 2, CUT = 3, LEAP = 4, WALTZ = 5, LULLABY = 6, HUSH = 7;
    public static final int BASIC = 10, DIVE = 11, DIVE_LAND = 12, CATCH = 13, FINALE = 14;
    private static final Move[] MOVES = {null, new Move("throw", 20, 60), new Move("pierce", 55, 280), new Move("cut", 35, 150), new Move("leap", 20, 90),
            new Move("waltz", 60, 240), new Move("lullaby", 75, 520), new Move("hush", 110, 1500)};
    /** Ticks that every blow of the combo locks. The last one ends with the click of the guard. */
    static final int[] RECOVERY = {0, 8, 9, 19};
    public static final int CLICK = 13, WALTZ_CLICK = 24, FINALE_CLICK = 35, HUSH_AT = 10;
    /** How long the time stands still, and how far. */
    public static final int HUSH_TICKS = 200;
    public static final double HUSH_RADIUS = 12;

    public static Move move(int key) { return MOVES[key]; }

    public static boolean enabled(StyleMode mode, int key) {
        return key >= 1 && key <= 7 && (key == LEAP || mode == StyleMode.AWAKENED || mode == StyleMode.COMMON && key <= 3);
    }

    // ---------------------------------------------------------------- messages
    public static Consumer<Status> status = s -> {};
    public static Consumer<Fx> effects = f -> {};
    public static Consumer<Area> areas = a -> {};

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> id(String key) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "esgrima_" + key));
    }

    private record Input(int key) implements CustomPacketPayload {
        static final Type<Input> TYPE = id("input");
        static final StreamCodec<RegistryFriendlyByteBuf, Input> CODEC = StreamCodec.of((b, v) -> b.writeByte(v.key), b -> new Input(b.readByte()));
        public Type<Input> type() { return TYPE; }
    }

    /** Where the sheath is. */
    public enum Sheath { WORN, FLYING, DROPPED }

    /**
     * @param action the running move, @param combo which blow, @param hush end of the own silence or -1
     * @param at     place of the sheath while it is not worn and @param along where it points
     */
    public record Status(UUID actor, int action, int combo, long start, Sheath sheath, Vec3 at, Vec3 along, long since, long hush, long[] ready) implements CustomPacketPayload {
        static final Type<Status> TYPE = id("state");
        static final StreamCodec<RegistryFriendlyByteBuf, Status> CODEC = StreamCodec.of((b, s) -> {
            b.writeUUID(s.actor);
            b.writeByte(s.action);
            b.writeByte(s.combo);
            b.writeLong(s.start);
            b.writeEnum(s.sheath);
            b.writeVec3(s.at);
            b.writeVec3(s.along);
            b.writeLong(s.since);
            b.writeLong(s.hush);
            b.writeLongArray(s.ready);
        }, b -> new Status(b.readUUID(), b.readByte(), b.readByte(), b.readLong(), b.readEnum(Sheath.class), b.readVec3(), b.readVec3(), b.readLong(), b.readLong(), b.readLongArray(null, 8)));
        public Type<Status> type() { return TYPE; }
    }

    public enum Effect { THRUST, SWEEP, FLURRY, CLICK, CIRCLE, PIERCE, WAVE, LAUNCH, LANDING, DASH, NOTE, SLIT, LULL, FROST, SOUL, HUSH, BREAK, CATCH, STICK, REVERENCE }

    public record Fx(Effect kind, int actor, int target, long start, int duration, boolean awake, Vec3 from, Vec3 to) implements CustomPacketPayload {
        static final Type<Fx> TYPE = id("effect");
        static final StreamCodec<RegistryFriendlyByteBuf, Fx> CODEC = StreamCodec.of((b, f) -> {
            b.writeEnum(f.kind);
            b.writeInt(f.actor);
            b.writeInt(f.target);
            b.writeLong(f.start);
            b.writeVarInt(f.duration);
            b.writeBoolean(f.awake);
            b.writeVec3(f.from);
            b.writeVec3(f.to);
        }, b -> new Fx(b.readEnum(Effect.class), b.readInt(), b.readInt(), b.readLong(), b.readVarInt(), b.readBoolean(), b.readVec3(), b.readVec3()));
        public Type<Fx> type() { return TYPE; }
    }

    /** A place where the time crawls, or, with no end, the word that it is over. */
    public record Area(UUID owner, Vec3 center, long start, long end) implements CustomPacketPayload {
        static final Type<Area> TYPE = id("area");
        static final StreamCodec<RegistryFriendlyByteBuf, Area> CODEC = StreamCodec.of((b, a) -> {
            b.writeUUID(a.owner);
            b.writeVec3(a.center);
            b.writeLong(a.start);
            b.writeLong(a.end);
        }, b -> new Area(b.readUUID(), b.readVec3(), b.readLong(), b.readLong()));
        public Type<Area> type() { return TYPE; }
    }

    public static void input(int key) { PacketDistributor.sendToServer(new Input(key)); }

    static void register(IEventBus bus) {
        ITEMS.register(bus);
        EFFECTS.register(bus);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.COMBAT) e.accept(CANE_SWORD);
        });
        bus.addListener((RegisterPayloadHandlersEvent e) -> {
            var r = e.registrar("1");
            r.playToServer(Input.TYPE, Input.CODEC, (v, ctx) -> ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer p) EsgrimaSkills.input(p, v.key);
            }));
            r.playToClient(Status.TYPE, Status.CODEC, (v, ctx) -> ctx.enqueueWork(() -> status.accept(v)));
            r.playToClient(Fx.TYPE, Fx.CODEC, (v, ctx) -> ctx.enqueueWork(() -> effects.accept(v)));
            r.playToClient(Area.TYPE, Area.CODEC, (v, ctx) -> ctx.enqueueWork(() -> areas.accept(v)));
        });
    }

    /** Points of a sheath that lies in the ground: it leans a little to where it flew. */
    public static Vec3 lean(Vec3 along) {
        Vec3 flat = new Vec3(along.x, 0, along.z);
        flat = flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
        return flat.scale(.34).add(0, -1, 0).normalize();
    }

}
