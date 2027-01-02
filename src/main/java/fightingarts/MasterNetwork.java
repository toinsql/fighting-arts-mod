package fightingarts;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Talks, scenes, missions and the warnings of the great fights. */
public final class MasterNetwork {
    public static Consumer<Say> clientSay = say -> {};
    public static Consumer<Scene> clientScene = scene -> {};
    public static Consumer<Progress> clientProgress = progress -> {};
    public static Consumer<Banner> clientBanner = banner -> {};
    public static Consumer<Fx> clientFx = fx -> {};

    private MasterNetwork() {}

    static void register(IEventBus bus) { bus.addListener(MasterNetwork::payloads); }

    private static void payloads(RegisterPayloadHandlersEvent event) {
        var r = event.registrar("masters1");
        r.playToClient(Say.TYPE, Say.CODEC, (p, c) -> c.enqueueWork(() -> clientSay.accept(p)));
        r.playToClient(Scene.TYPE, Scene.CODEC, (p, c) -> c.enqueueWork(() -> clientScene.accept(p)));
        r.playToClient(Progress.TYPE, Progress.CODEC, (p, c) -> c.enqueueWork(() -> {
            Mastery.client = p.data;
            clientProgress.accept(p);
        }));
        r.playToClient(Banner.TYPE, Banner.CODEC, (p, c) -> c.enqueueWork(() -> clientBanner.accept(p)));
        r.playToClient(Fx.TYPE, Fx.CODEC, (p, c) -> c.enqueueWork(() -> clientFx.accept(p)));
        r.playToServer(Pick.TYPE, Pick.CODEC, (p, c) -> c.enqueueWork(() -> {
            if (c.player() instanceof ServerPlayer player) MasterTalk.pick(player, p.id);
        }));
    }

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(String name) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, name));
    }

    private static boolean real(ServerPlayer player) { return !(player instanceof FakePlayer) && player.connection != null; }

    static void send(ServerPlayer player, CustomPacketPayload packet) { if (real(player)) PacketDistributor.sendToPlayer(player, packet); }

    /** look: 0 accepted, 1 ready to return, 2 learnt, 3 mastered, 4 fight begins, 5 victory, 6 defeat. */
    static void banner(ServerPlayer player, Component over, Component title, Item icon, int look) {
        send(player, new Banner(over, title, new ItemStack(icon), look));
    }

    static void fx(ServerLevel level, Fx fx) { PacketDistributor.sendToPlayersNear(level, null, fx.from.x, fx.from.y, fx.from.z, 96, fx); }

    public static void pick(String id) { PacketDistributor.sendToServer(new Pick(id)); }

    public record Choice(String id, Component label, ItemStack icon) {}

    /** npc -1 ends the talk. */
    public record Say(int npc, Component name, Component role, Component text, float voice, List<Choice> choices) implements CustomPacketPayload {
        static final Type<Say> TYPE = MasterNetwork.type("master_say");
        static final StreamCodec<RegistryFriendlyByteBuf, Say> CODEC = StreamCodec.of((b, s) -> {
            b.writeVarInt(s.npc + 1);
            ComponentSerialization.STREAM_CODEC.encode(b, s.name);
            ComponentSerialization.STREAM_CODEC.encode(b, s.role);
            ComponentSerialization.STREAM_CODEC.encode(b, s.text);
            b.writeFloat(s.voice);
            b.writeVarInt(s.choices.size());
            for (Choice c : s.choices) {
                b.writeUtf(c.id, 64);
                ComponentSerialization.STREAM_CODEC.encode(b, c.label);
                ItemStack.OPTIONAL_STREAM_CODEC.encode(b, c.icon);
            }
        }, b -> {
            int npc = b.readVarInt() - 1;
            Component name = ComponentSerialization.STREAM_CODEC.decode(b), role = ComponentSerialization.STREAM_CODEC.decode(b),
                    text = ComponentSerialization.STREAM_CODEC.decode(b);
            float voice = b.readFloat();
            int n = Math.min(12, b.readVarInt());
            List<Choice> all = new ArrayList<>();
            for (int i = 0; i < n; i++) all.add(new Choice(b.readUtf(64), ComponentSerialization.STREAM_CODEC.decode(b), ItemStack.OPTIONAL_STREAM_CODEC.decode(b)));
            return new Say(npc, name, role, text, voice, all);
        });
        static Say end() { return new Say(-1, Component.empty(), Component.empty(), Component.empty(), 1, List.of()); }
        @Override public Type<Say> type() { return TYPE; }
    }

    public record Pick(String id) implements CustomPacketPayload {
        static final Type<Pick> TYPE = MasterNetwork.type("master_pick");
        static final StreamCodec<RegistryFriendlyByteBuf, Pick> CODEC = StreamCodec.of((b, p) -> b.writeUtf(p.id, 64), b -> new Pick(b.readUtf(64)));
        @Override public Type<Pick> type() { return TYPE; }
    }

    /** A short staged moment between two bodies. The camera belongs only to the player it is about. */
    public record Scene(Kind kind, int master, int player, long start, int ticks, ItemStack item, Vec3 at) implements CustomPacketPayload {
        public enum Kind { BOW, GIVE, DEMO, ARRIVE, VICTORY, AWAKEN }
        static final Type<Scene> TYPE = MasterNetwork.type("master_scene");
        static final StreamCodec<RegistryFriendlyByteBuf, Scene> CODEC = StreamCodec.of((b, s) -> {
            b.writeEnum(s.kind); b.writeVarInt(s.master); b.writeVarInt(s.player); b.writeLong(s.start); b.writeVarInt(s.ticks);
            ItemStack.OPTIONAL_STREAM_CODEC.encode(b, s.item);
            b.writeVec3(s.at);
        }, b -> new Scene(b.readEnum(Kind.class), b.readVarInt(), b.readVarInt(), b.readLong(), b.readVarInt(),
                ItemStack.OPTIONAL_STREAM_CODEC.decode(b), b.readVec3()));
        @Override public Type<Scene> type() { return TYPE; }
    }

    static void scene(Scene.Kind kind, Entity master, ServerPlayer player, int ticks, ItemStack item, Vec3 at) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new Scene(kind, master.getId(), player.getId(), player.level().getGameTime(), ticks, item, at));
    }

    public record Progress(CompoundTag data) implements CustomPacketPayload {
        static final Type<Progress> TYPE = MasterNetwork.type("master_progress");
        static final StreamCodec<RegistryFriendlyByteBuf, Progress> CODEC = StreamCodec.of((b, p) -> b.writeNbt(p.data), b -> new Progress(b.readNbt()));
        @Override public Type<Progress> type() { return TYPE; }
    }

    public record Banner(Component over, Component title, ItemStack icon, int look) implements CustomPacketPayload {
        static final Type<Banner> TYPE = MasterNetwork.type("master_banner");
        static final StreamCodec<RegistryFriendlyByteBuf, Banner> CODEC = StreamCodec.of((b, p) -> {
            ComponentSerialization.STREAM_CODEC.encode(b, p.over);
            ComponentSerialization.STREAM_CODEC.encode(b, p.title);
            ItemStack.OPTIONAL_STREAM_CODEC.encode(b, p.icon);
            b.writeVarInt(p.look);
        }, b -> new Banner(ComponentSerialization.STREAM_CODEC.decode(b), ComponentSerialization.STREAM_CODEC.decode(b),
                ItemStack.OPTIONAL_STREAM_CODEC.decode(b), b.readVarInt()));
        @Override public Type<Banner> type() { return TYPE; }
    }

    /**
     * red warns of a blow that no guard stops. size and width are in blocks, ticks is how long it lasts, and for a warning
     * how long until the blow.
     */
    public record Fx(Kind kind, StyleId style, int actor, Vec3 from, Vec3 to, float size, float width, int ticks, boolean red) implements CustomPacketPayload {
        public enum Kind {
            /** A disc on the floor fills up. */ CIRCLE,
            /** The same, but it walks with the actor's prey until it locks. */ FOLLOW,
            /** A straight lane fills up. */ LANE,
            /** A ring runs outwards over the floor. size is the last radius. */ SHOCK,
            /** A crescent flies from from towards to. */ CRESCENT,
            /** A cut through a whole lane. */ CROSSING,
            /** The blades shine before the blow. */ GLINT,
            /** A cut out of nowhere, drawn by no hand. */ PHANTOM,
            /** Lightning strikes here. */ BOLT,
            /** The body lands. */ CRASH,
            /** Its stance is broken. */ BROKEN,
            /** The camera shakes. */ QUAKE,
            /** A mark below a flying head: here it comes down. */ HEAD,
            /** Something of the style flies straight on. to is the way of one tick, width the kind. */ SHOT,
            /** The same, but it turns. actor is its own number and each message one step. */ TRAIL,
            /** A thing comes down or up and stays to.x ticks. */ PROP,
            /** The floor burns, floods or blooms. */ FIELD,
            /** A line of power through the arena. */ BEAM,
            /** Here nothing happens, everywhere else it does. */ SAFE,
            /** An arm turns around from. to is the first angle, the speed in radians per tick and the height. */ ARM,
            /** A ring of the floor: size is its outer, width its inner edge. After ticks the blow falls. */ BAND,
            /** Something as wide as the sand comes over it. to is its way in a tick, size where its gap is, width half of the gap. Red has a gap, gold is low. */ WALL,
            /** Words in the middle of the screen: size is which. */ CALL,
            /** The body grows within a storm. */ RISE,
            /** The weapon goes around the body. */ SWEEP,
            /** A giant blade falls from the sky and stays in the floor. width is how long it stays. */ BLADE,
            /** The edge of the sand burns. width is how hot, 1 to 3. */ ARENA,
            /** A slice of the sand: to is its angle and half its opening. red burns at the end, the other one is the place to be. */ SECTOR
        }
        static final Type<Fx> TYPE = MasterNetwork.type("master_fx");
        static final StreamCodec<RegistryFriendlyByteBuf, Fx> CODEC = StreamCodec.of((b, f) -> {
            b.writeEnum(f.kind); b.writeEnum(f.style); b.writeVarInt(f.actor); b.writeVec3(f.from); b.writeVec3(f.to);
            b.writeFloat(f.size); b.writeFloat(f.width); b.writeVarInt(f.ticks); b.writeBoolean(f.red);
        }, b -> new Fx(b.readEnum(Kind.class), b.readEnum(StyleId.class), b.readVarInt(), b.readVec3(), b.readVec3(),
                b.readFloat(), b.readFloat(), b.readVarInt(), b.readBoolean()));
        @Override public Type<Fx> type() { return TYPE; }
    }

    static void puff(ServerLevel level, Vec3 at, int count, double spread) {
        level.sendParticles(ParticleTypes.POOF, at.x, at.y + 1, at.z, count, spread, spread * 1.5, spread, .03);
    }
}
