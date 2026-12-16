package fightingarts;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Shared vocabulary. Only key intentions travel upstream. */
public final class KungFu {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(FightingArts.MOD_ID);
    public static final net.neoforged.neoforge.registries.DeferredItem<Item> SCROLL =
            ITEMS.registerSimpleItem("kungfu_scroll", new Item.Properties().stacksTo(1));
    public static final int SWITCH = 7, FORWARD = 8, DROP = 9;
    public static final int RECOVERY = 7; // 0.33 s rounded to server ticks
    public static final int IMPACT = 48, BASIC = 10, CROUCH = 11, FALL = 12;
    public static final int DRAGONS = 3, POOL_TICKS = 150;
    public static final double POOL_RADIUS = 3.5;
    private static final Map<String,Double> DURATIONS = new HashMap<>();
    static {
        try (var stream = KungFu.class.getResourceAsStream("/assets/fightingarts/styles/kungfu_timing.json")) {
            JsonParser.parseReader(new InputStreamReader(Objects.requireNonNull(stream), StandardCharsets.UTF_8))
                    .getAsJsonObject().entrySet().forEach(e -> DURATIONS.put(e.getKey(), e.getValue().getAsDouble()));
        } catch (java.io.IOException e) { throw new ExceptionInInitializerError(e); }
    }
    private KungFu() {}
    public static double seconds(String phase, StyleMode mode) {
        return DURATIONS.get(EnxadaAnimationTiming.transition(phase, mode));
    }
    static int duration(String phase, StyleMode mode) {
        int hold = phase.equals(StyleService.SIMPLE_DRAWING) || phase.equals("SHEATHING") ? 0 : 30;
        return (int)Math.ceil(seconds(phase, mode) * 20) + hold;
    }
    // Midpoint between the shins in the supplied skill2 clip, relative to the feet.
    public static final double GRIP_HEIGHT=.53, GRIP_REACH=.31;
    public static Vec3 grip(LivingEntity target,float yaw) {
        return target.getEyePosition().subtract(Vec3.directionFromRotation(0,yaw).scale(GRIP_REACH))
                .subtract(0,GRIP_HEIGHT,0);
    }
    public static double ease(double t) {
        double u = Math.clamp(t, 0, 1);
        return u*u*(3-2*u);
    }
    public static double height(double t) {
        return 6 * ease((t-.29)/.68) * (1-ease((t-2.25)/.13));
    }
    public record Move(String id, int energy, int cooldown) {}
    private static final Move LEAP = new Move("leap",15,100);
    private static final Move[] KICKS = {null, new Move("kicks",15,200), new Move("throw",65,240),
            new Move("heel",50,200), LEAP, new Move("drown",75,300), new Move("dragons",175,600)};
    private static final Move[] FISTS = {null, new Move("fists",15,200), new Move("palm",55,300),
            new Move("surge",35,120), LEAP, new Move("pool",75,300), new Move("rain",5,400)};
    public static Move move(boolean fist, int key) { return (fist ? FISTS : KICKS)[key]; }
    public static boolean enabled(StyleMode mode, int key) {
        return key >= 1 && key <= 6 && (key == 4 || mode == StyleMode.AWAKENED || mode == StyleMode.COMMON && key <= 2);
    }
    public static Vec3 dropOffset(Vec3 look,int n) {
        double a=n*2.399963;
        Vec3 side=look.cross(new Vec3(0,1,0)).normalize();
        if(side.lengthSqr()<.01) side=new Vec3(1,0,0);
        return side.scale(.72*Math.cos(a)).add(side.cross(look).scale(.72*Math.sin(a)));
    }
    public static LivingEntity aim(Player player, double range, double radius) {
        Vec3 eye = player.getEyePosition(), end = eye.add(player.getLookAngle().scale(range));
        LivingEntity result = null;
        double best = Double.MAX_VALUE;
        for (var e : player.level().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(eye,end).inflate(radius),
                l -> CombatTargets.valid(player,l) && player.hasLineOfSight(l))) {
            var box = e.getBoundingBox().inflate(radius);
            Vec3 contact = box.contains(eye) ? eye : box.clip(eye,end).orElse(null);
            if (contact != null && eye.distanceToSqr(contact) < best) {
                result = e;
                best = eye.distanceToSqr(contact);
            }
        }
        return result;
    }

    public static Consumer<Status> status = s -> {};
    public static Consumer<Fx> effects = f -> {};
    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> id(String key) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID,"kungfu_"+key));
    }
    private record Input(int key) implements CustomPacketPayload {
        static final Type<Input> TYPE = id("input");
        static final StreamCodec<RegistryFriendlyByteBuf,Input> CODEC =
                StreamCodec.of((b,v)->b.writeByte(v.key), b->new Input(b.readByte()));
        public Type<Input> type(){ return TYPE; }
    }
    public record Status(UUID actor, boolean fist, int action, long start, int target, long contact,
                         long[] ready) implements CustomPacketPayload {
        static final Type<Status> TYPE = id("state");
        static final StreamCodec<RegistryFriendlyByteBuf,Status> CODEC = StreamCodec.of((b,s)->{
            b.writeUUID(s.actor); b.writeBoolean(s.fist); b.writeByte(s.action); b.writeLong(s.start);
            b.writeInt(s.target); b.writeLong(s.contact); b.writeLongArray(s.ready);
        }, b->new Status(b.readUUID(),b.readBoolean(),b.readByte(),b.readLong(),b.readInt(),b.readLong(),b.readLongArray(null,7)));
        public Type<Status> type(){ return TYPE; }
    }
    public enum Effect { WIND, WATER, HEEL, PALM, WALL, DRAG, PIN, SLAM, DROWN, DRAGONS, POOL, RISE, SURGE, RAIN, SPLASH, WAVE, JUMP }
    public record Fx(Effect kind, int actor, int target, long start, int duration, Vec3 from, Vec3 to) implements CustomPacketPayload {
        static final Type<Fx> TYPE = id("effect");
        static final StreamCodec<RegistryFriendlyByteBuf,Fx> CODEC = StreamCodec.of((b,f)->{
            b.writeEnum(f.kind); b.writeInt(f.actor); b.writeInt(f.target); b.writeLong(f.start); b.writeInt(f.duration);
            b.writeVec3(f.from); b.writeVec3(f.to);
        }, b->new Fx(b.readEnum(Effect.class), b.readInt(),b.readInt(),b.readLong(),b.readInt(),b.readVec3(),b.readVec3()));
        public Type<Fx> type(){ return TYPE; }
    }
    public static void input(int key) { PacketDistributor.sendToServer(new Input(key)); }
    static void register(IEventBus bus) {
        ITEMS.register(bus);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e)->{
            if (e.getTabKey()==net.minecraft.world.item.CreativeModeTabs.COMBAT) e.accept(SCROLL);
        });
        bus.addListener((RegisterPayloadHandlersEvent e)->{
            var r = e.registrar("1");
            r.playToServer(Input.TYPE,Input.CODEC,(v,ctx)->ctx.enqueueWork(()->{
                if (ctx.player() instanceof ServerPlayer p) KungFuSkills.input(p,v.key);
            }));
            r.playToClient(Status.TYPE,Status.CODEC,(v,ctx)->ctx.enqueueWork(()->status.accept(v)));
            r.playToClient(Fx.TYPE,Fx.CODEC,(v,ctx)->ctx.enqueueWork(()->effects.accept(v)));
        });
    }
}
