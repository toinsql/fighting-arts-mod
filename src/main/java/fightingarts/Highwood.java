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
public final class Highwood {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(FightingArts.MOD_ID);
    public static final net.neoforged.neoforge.registries.DeferredItem<HighwoodQuiver> QUIVER = ITEMS.register("highwood_quiver", HighwoodQuiver::new);
    public static final int FOCUS_TICKS=20;
    public static void slowDescent(Player p) {
        var v=p.getDeltaMovement();
        p.setDeltaMovement(v.x*.76, Math.clamp(v.y*.35,-.018,.055), v.z*.76);
    }
    public static boolean airborne(Player p) {
        return !p.onGround() && !p.isPassenger() && !p.getAbilities().flying && !p.isFallFlying()
                && !p.isInWaterOrBubble() && !p.isInLava() && !p.onClimbable();
    }
    public static final int DRAW=8, RELEASE=9, FETCH=10, AIM=11, CANCEL=12, ATTACH=13, DETACH=14,
            UP=15, DOWN=16, STILL=17, JUMP_OFF=18, ELEMENT=20, CLEAR=26, LENGTH=50;
    public static final int FIRE=1, ICE=2, WIND=4, LIGHTNING=8, BLAST=16, WEB=32;
    public static final int SUPREME_DAMAGE=64, TRAIL_DAMAGE=12;
    public static final double TRAIL_RADIUS=4.25, MARK_RANGE=64, SHOT_SPEED=4.35;
    public static final int[] COLORS = {0xff8536,0x88dcff,0xb3ffc5,0xbfa0ff,0xff524a,0xeae7d6};
    public static final int[] COST = {0,30,25,40,15,75,100,125};
    private static final Map<String,Double> DURATIONS = new HashMap<>();
    static {
        try (var stream = Highwood.class.getResourceAsStream("/assets/fightingarts/styles/arco_timing.json")) {
            JsonParser.parseReader(new InputStreamReader(Objects.requireNonNull(stream), StandardCharsets.UTF_8))
                    .getAsJsonObject().entrySet().forEach(e -> DURATIONS.put(e.getKey(), e.getValue().getAsDouble()));
        } catch (java.io.IOException e) { throw new ExceptionInInitializerError(e); }
    }
    private Highwood() {}
    public static double seconds(String phase, StyleMode mode) {
        return DURATIONS.get(EnxadaAnimationTiming.transition(phase, mode));
    }
    static int duration(String phase, StyleMode mode) {
        int hold = phase.equals(StyleService.SIMPLE_DRAWING) || phase.equals("SHEATHING") ? 0 : 35;
        return (int)Math.ceil(seconds(phase, mode) * 20) + hold;
    }
    public static double ease(double t) {
        double u = Math.clamp(t, 0, 1);
        return u*u*(3-2*u);
    }
    public static int ticks(String clip) { return (int)Math.ceil(DURATIONS.get(clip)*20); }

    public static boolean valid(Player p, LivingEntity e) {
        return e.level()==p.level() && CombatTargets.valid(p,e)
                && !(e instanceof net.minecraft.world.entity.TamableAnimal pet && pet.isTame())
                && !e.getTags().contains("highwood_spider")
                && (!(p instanceof ServerPlayer sp) || !(e instanceof Player) || sp.server.isPvpAllowed());
    }

    // Store the ordered choices in six 3-bit digits, low digit first.
    public static int[] assignment(int order, int size) {
        int[] out=new int[size];
        int n=order;
        for (int i=0;i<size;i++) {
            if (size==1) {
                while(n>0) { out[0] |= 1 << ((n&7)-1); n>>=3; }
            } else if (order>0) {
                if (n==0) n=order;
                out[i]=1 << ((n&7)-1);
                n>>=3;
            }
        }
        return out;
    }
    public static int cost(int[] payloads, boolean ricochet) {
        return (payloads.length>1?30:0)+(ricochet?40:0)+25*Arrays.stream(payloads).map(Integer::bitCount).sum();
    }

    public static java.util.function.BiPredicate<net.minecraft.world.entity.Entity,net.minecraft.core.BlockPos> clientWebPass=(e,b)->false;
    public static Consumer<Status> status = s -> {};
    public static Consumer<Fx> effects = f -> {};
    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> id(String key) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID,"highwood_"+key));
    }
    private record Input(int key) implements CustomPacketPayload {
        static final Type<Input> TYPE = id("input");
        static final StreamCodec<RegistryFriendlyByteBuf,Input> CODEC =
                StreamCodec.of((b,v)->b.writeByte(v.key), b->new Input(b.readByte()));
        public Type<Input> type(){ return TYPE; }
    }
    public record Status(UUID actor, int action, long start, int ammo, boolean nocked, boolean fan,
                         boolean bounce, int order, long mark, int length, long[] ready, long grabStart, int grabTicks, long focusEnd) implements CustomPacketPayload {
        /** A short arm overlay can coexist with a draw, cast or traversal. */
        public double retrieval(double now) {
            double t=action==FETCH?(now-start)/ticks("flecha"):grabTicks>0?(now-grabStart)/grabTicks:-1;
            return t>=0 && t<1?t:-1;
        }
        static final Type<Status> TYPE = id("state");
        static final StreamCodec<RegistryFriendlyByteBuf,Status> CODEC = StreamCodec.of((b,s)->{
            b.writeUUID(s.actor); b.writeByte(s.action); b.writeLong(s.start); b.writeInt(s.ammo);
            b.writeBoolean(s.nocked); b.writeBoolean(s.fan); b.writeBoolean(s.bounce); b.writeInt(s.order);
            b.writeLong(s.mark); b.writeByte(s.length); b.writeLongArray(s.ready); b.writeLong(s.grabStart); b.writeByte(s.grabTicks); b.writeLong(s.focusEnd);
        }, b->new Status(b.readUUID(),b.readByte(),b.readLong(),b.readInt(),b.readBoolean(),b.readBoolean(),
                b.readBoolean(),b.readInt(),b.readLong(),b.readByte(),b.readLongArray(null,14),b.readLong(),b.readByte(),b.readLong()));
        public Type<Status> type(){ return TYPE; }
    }
    public static final int RAIN_CLUSTER=12;
    /** Only the short-lived streaks are batched. Each falling arrow remains a real entity. */
    public record RainTrails(Vec3 center,long tick,List<Fx> streaks) implements CustomPacketPayload {
        static final Type<RainTrails> TYPE=Highwood.id("rain_trails");
        private static void put(RegistryFriendlyByteBuf b,Vec3 d) {
            b.writeShort((int)Math.round(d.x*128)); b.writeShort((int)Math.round(d.y*128)); b.writeShort((int)Math.round(d.z*128));
        }
        private static Vec3 get(RegistryFriendlyByteBuf b,Vec3 center) {
            return center.add(b.readShort()/128.,b.readShort()/128.,b.readShort()/128.);
        }
        static final StreamCodec<RegistryFriendlyByteBuf,RainTrails> CODEC=StreamCodec.of((buf,v)->{
            buf.writeVec3(v.center); buf.writeLong(v.tick); buf.writeByte(v.streaks.size());
            for(var f:v.streaks) {
                buf.writeByte(f.target); put(buf,f.from.subtract(v.center)); put(buf,f.to.subtract(v.center));
            }
        },buf->{
            var center=buf.readVec3(); long tick=buf.readLong(); int size=buf.readUnsignedByte();
            var streaks=new ArrayList<Fx>(size);
            for(int i=0;i<size;i++) streaks.add(new Fx(Effect.RAIN,0,buf.readUnsignedByte(),tick,7,get(buf,center),get(buf,center)));
            return new RainTrails(center,tick,streaks);
        });
        public Type<RainTrails> type(){ return TYPE; }
    }
    // Anchor-relative fixed point keeps 50-block ropes compact, even in distant chunks.
    public static Consumer<Line> lines=line->{};
    public record Line(int id,long tick,List<Vec3> points) implements CustomPacketPayload {
        static final Type<Line> TYPE=Highwood.id("line");
        static final StreamCodec<RegistryFriendlyByteBuf,Line> CODEC=StreamCodec.of((buf,line)->{
            buf.writeInt(line.id); buf.writeLong(line.tick);
            Vec3 root=line.points.getFirst();
            buf.writeVec3(root); buf.writeByte(line.points.size()-1);
            for(int i=1;i<line.points.size();i++) {
                Vec3 d=line.points.get(i).subtract(root);
                buf.writeShort((int)Math.round(d.x*512));
                buf.writeShort((int)Math.round(d.y*512));
                buf.writeShort((int)Math.round(d.z*512));
            }
        },buf->{
            int id=buf.readInt(); long tick=buf.readLong();
            var root=buf.readVec3(); int count=buf.readUnsignedByte();
            var path=new ArrayList<Vec3>(); path.add(root);
            for(int i=0;i<count;i++) path.add(root.add(buf.readShort()/512.,buf.readShort()/512.,buf.readShort()/512.));
            return new Line(id,tick,List.copyOf(path));
        });
        public Type<Line> type(){return TYPE;}
    }
    public enum Effect { ROPE, RIDER, ARC, SHOT, BURST, ICE, DEBRIS, GUST, IMPACT, VOLLEY, RAIN, WEB_PASS, AFTERSHOCK }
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
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(HighwoodFlight.class);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(HighwoodEffects.class);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(HighwoodRopes.class);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e)->{
            if (e.getTabKey()==net.minecraft.world.item.CreativeModeTabs.COMBAT) e.accept(QUIVER);
        });
        bus.addListener((RegisterPayloadHandlersEvent e)->{
            var r = e.registrar("1");
            r.playToServer(Input.TYPE,Input.CODEC,(v,ctx)->ctx.enqueueWork(()->{
                if (ctx.player() instanceof ServerPlayer p) HighwoodSkills.input(p,v.key);
            }));
            r.versioned("2").playToClient(Status.TYPE,Status.CODEC,(v,ctx)->ctx.enqueueWork(()->status.accept(v)));
            r.playToClient(RainTrails.TYPE,RainTrails.CODEC,(v,ctx)->ctx.enqueueWork(()->v.streaks.forEach(effects)));
            r.playToClient(Line.TYPE,Line.CODEC,(v,ctx)->ctx.enqueueWork(()->lines.accept(v)));
            r.playToClient(Fx.TYPE,Fx.CODEC,(v,ctx)->ctx.enqueueWork(()->effects.accept(v)));
        });
    }
}
