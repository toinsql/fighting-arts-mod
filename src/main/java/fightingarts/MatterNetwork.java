package fightingarts;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class MatterNetwork {
    public static final int VARIANT = 8, STRIKE = 9, FLIGHT = 10, CHOOSE = 11, REBUILD_PREVIEW = 12,
            CHAIN_GRAB = 13, CHAIN_MOVE = 14, REEL_PRESS = 15;
    public static final int MATTER_AWAKENED_TICKS = 3000;
    static final int PREVIEW_BLOCKS = 1024;
    static final int EFFECT_RADIUS = 64;
    public static final int SPIN_HELD = 1, CLIMB = 2, DESCEND = 4, RELEASE = 8, RELEASE_PREDICTED = 16;
    public static final int SELECTED = 1, MATTER = 2, ANGEL = 4, FLYING = 16, DOMAIN = 32, MARK = 64;
    public static final int LOCKED = 128, RECALL = 256, ANGEL_SILENT = 512, ANGEL_PREPARING = 1024;
    public enum Visual {
        SLASH, CROSS, SPARK, BOLT, HAND, REBUILD, BLOCK, AWAKEN, ANGEL, GROUND_CUT, MARK, FIRE, LIGHTNING, REBUILD_CANCEL, STRAIGHT_SLASH, CLEAR_MARK, ANGEL_CHARGE, CUT_CEREMONY, MATTER_CEREMONY, IRON_ENTRY, MATTER_AWAKEN
    }

    public static Consumer<Status> clientStatus = status -> {};
    public static Consumer<Effect> clientEffect = effect -> {};
    public static Consumer<Rebuilt> clientRebuilt = rebuild -> {};
    public static Consumer<RebuildPreview> clientRebuildPreview = preview -> {};
    public static Consumer<RebuildFlow> clientRebuildFlow = flow -> {};
    public static Consumer<DomainView> clientDomain = view -> {};
    public static Consumer<DomainItems> clientItems = items -> {};
    public static Consumer<RideView> clientRide = ride -> {};
    public static Consumer<RecallView> clientRecall = recall -> {};

    private MatterNetwork() {}

    static void register(IEventBus bus) {
        bus.addListener((RegisterPayloadHandlersEvent event) -> {
            var registrar = event.registrar("11");
            registrar.playToServer(Input.TYPE, Input.CODEC, (packet, context) -> context.enqueueWork(() -> {
                if (!(context.player() instanceof ServerPlayer player)) return;
                if (packet.action == CHAIN_GRAB) MatterChainRide.grab(player, packet.value);
                else if (packet.action == CHAIN_MOVE) MatterChainRide.input(player, packet.value);
                else MatterSkills.input(player, packet.action, packet.value);
            }));
            registrar.playToClient(Status.TYPE, Status.CODEC,
                    (packet, context) -> context.enqueueWork(() -> clientStatus.accept(packet)));
            registrar.playToClient(Effect.TYPE, Effect.CODEC,
                    (packet, context) -> context.enqueueWork(() -> clientEffect.accept(packet)));
            registrar.playToClient(Rebuilt.TYPE, Rebuilt.CODEC,
                    (packet, context) -> context.enqueueWork(() -> clientRebuilt.accept(packet)));
            registrar.playToClient(RebuildPreview.TYPE, RebuildPreview.CODEC,
                    (packet, context) -> context.enqueueWork(() -> clientRebuildPreview.accept(packet)));
            registrar.playToClient(RebuildFlow.TYPE, RebuildFlow.CODEC,
                    (packet, context) -> context.enqueueWork(() -> clientRebuildFlow.accept(packet)));
            registrar.playToClient(DomainView.TYPE, DomainView.CODEC,
                    (packet, context) -> context.enqueueWork(() -> clientDomain.accept(packet)));
            registrar.playToClient(DomainItems.TYPE, DomainItems.CODEC,
                    (packet, context) -> context.enqueueWork(() -> clientItems.accept(packet)));
            registrar.playToClient(Stagger.TYPE, Stagger.CODEC,
                    (packet, context) -> context.enqueueWork(() -> SantoryuSkills.stunWithMomentum(context.player(), packet.ticks)));
            registrar.playToClient(RideView.TYPE, RideView.CODEC,
                    (packet, context) -> context.enqueueWork(() -> clientRide.accept(packet)));
            registrar.playToClient(RecallView.TYPE, RecallView.CODEC,
                    (packet, context) -> context.enqueueWork(() -> clientRecall.accept(packet)));
        });
    }

    static void stagger(ServerPlayer target, int ticks) {
        PacketDistributor.sendToPlayer(target, new Stagger(ticks));
    }

    record Stagger(int ticks) implements CustomPacketPayload {
        static final Type<Stagger> TYPE = payload("stagger");
        static final StreamCodec<RegistryFriendlyByteBuf, Stagger> CODEC =
                StreamCodec.of((buf, packet) -> buf.writeVarInt(packet.ticks), buf -> new Stagger(buf.readVarInt()));

        @Override public Type<Stagger> type() { return TYPE; }
    }

    public static void input(int action, int value) {
        PacketDistributor.sendToServer(new Input(action, value));
    }

    static void effect(ServerPlayer owner, Visual visual, Vec3 point, Vec3 end, int duration, float size) {
        PacketDistributor.sendToPlayersNear(owner.serverLevel(), null, point.x, point.y, point.z, EFFECT_RADIUS,
                new Effect(visual, owner.getId(), owner.level().getGameTime(), duration, point, end, size));
    }

    static void privateEffect(ServerPlayer owner, Visual visual, Vec3 point) {
        PacketDistributor.sendToPlayer(owner,
                new Effect(visual, owner.getId(), owner.level().getGameTime(), 1, point, point, 1));
    }

    static void recall(ServerPlayer owner, RecallView view) {
        for (ServerPlayer viewer : owner.serverLevel().players()) {
            if (viewer == owner || viewer.distanceToSqr(view.from) <= 64 * 64 || viewer.distanceToSqr(view.to) <= 64 * 64)
                PacketDistributor.sendToPlayer(viewer, view);
        }
    }

    static void preview(ServerPlayer player, Vec3 center, List<PreviewBlock> positions) {
        PacketDistributor.sendToPlayer(player, new RebuildPreview(center, positions));
    }

    static void rebuilt(ServerPlayer player, Vec3 center, long start, List<BlockPos> positions) {
        for (int offset = 0; offset < positions.size(); offset += 512) {
            var group = List.copyOf(positions.subList(offset, Math.min(offset + 512, positions.size())));
            PacketDistributor.sendToPlayersNear(player.serverLevel(), null, center.x, center.y, center.z,
                    80, new Rebuilt(start, group));
        }
    }

    static void rebuildFlow(ServerPlayer player, long start, List<Branch> branches) {
        for (int offset = 0; offset < branches.size(); offset += 384) {
            var batch = List.copyOf(branches.subList(offset, Math.min(offset + 384, branches.size())));
            PacketDistributor.sendToPlayersNear(player.serverLevel(), null, player.getX(), player.getY(), player.getZ(),
                    80, new RebuildFlow(player.getId(), start, batch));
        }
    }

    public record Branch(Vec3 from, Vec3 to, int start, int end) {}

    public record RebuildFlow(int owner, long start, List<Branch> branches) implements CustomPacketPayload {
        static final Type<RebuildFlow> TYPE = payload("rebuild_flow");
        static final StreamCodec<RegistryFriendlyByteBuf, RebuildFlow> CODEC = StreamCodec.of((buf, flow) -> {
            buf.writeVarInt(flow.owner);
            buf.writeVarLong(flow.start);
            buf.writeVarInt(flow.branches.size());
            for (Branch branch : flow.branches) {
                writeVec(buf, branch.from);
                writeVec(buf, branch.to);
                buf.writeVarInt(branch.start);
                buf.writeVarInt(branch.end);
            }
        }, buf -> {
            int owner = buf.readVarInt();
            long start = buf.readVarLong();
            int count = buf.readVarInt();
            if (count < 0 || count > 384) throw new IllegalArgumentException("Invalid Matter reconstruction batch size");
            var branches = new ArrayList<Branch>(count);
            for (int i = 0; i < count; i++)
                branches.add(new Branch(readVec(buf), readVec(buf), buf.readVarInt(), buf.readVarInt()));
            return new RebuildFlow(owner, start, List.copyOf(branches));
        });
        @Override public Type<RebuildFlow> type() { return TYPE; }
    }

    private static <T extends CustomPacketPayload> Type<T> payload(String id) {
        return new Type<>(ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "matter_" + id));
    }

    private static void writeVec(RegistryFriendlyByteBuf b, Vec3 v) {
        b.writeDouble(v.x);
        b.writeDouble(v.y);
        b.writeDouble(v.z);
    }

    private static Vec3 readVec(RegistryFriendlyByteBuf b) {
        return new Vec3(b.readDouble(), b.readDouble(), b.readDouble());
    }

    private record Input(int action, int value) implements CustomPacketPayload {
        static final Type<Input> TYPE = payload("input");
        static final StreamCodec<RegistryFriendlyByteBuf, Input> CODEC = StreamCodec.of(
                (b,p) -> { b.writeVarInt(p.action); b.writeVarInt(p.value); },
                b -> new Input(b.readVarInt(), b.readVarInt()));
        @Override public Type<Input> type() { return TYPE; }
    }

    public record Status(UUID owner, int flags, int action, long start, List<Long> ready,
                         int bladeMask, Vec3 right, Vec3 left, long flightEnd, long angelStart,
                         StrikeView strike, HookView rightHook, HookView leftHook, int availableHands,
                         long pullJumpAt, MatterGrapple.Slingshot slingshot) implements CustomPacketPayload {
        static final Type<Status> TYPE = payload("status");
        static final StreamCodec<RegistryFriendlyByteBuf, Status> CODEC = StreamCodec.of((b,p) -> {
            b.writeUUID(p.owner);
            b.writeVarInt(p.flags);
            b.writeByte(p.action);
            b.writeVarLong(p.start);
            p.ready.forEach(b::writeVarLong);
            b.writeByte(p.bladeMask);
            if ((p.bladeMask & 1) != 0) writeVec(b, p.right);
            if ((p.bladeMask & 2) != 0) writeVec(b, p.left);
            b.writeVarLong(p.flightEnd);
            b.writeVarLong(p.angelStart);
            b.writeBoolean(p.strike != null);
            if (p.strike != null) {
                b.writeByte(p.strike.combo);
                b.writeVarLong(p.strike.start);
                b.writeVarInt(p.strike.rightArrival);
                b.writeVarInt(p.strike.leftArrival);
                b.writeVarInt(p.strike.caught);
            }
            writeHook(b, p.rightHook);
            writeHook(b, p.leftHook);
            b.writeByte(p.availableHands);
            b.writeVarLong(p.pullJumpAt + 1);
            b.writeBoolean(p.slingshot != null);
            if (p.slingshot != null) {
                b.writeVarLong(p.slingshot.start());
                writeVec(b, p.slingshot.origin());
                writeVec(b, p.slingshot.direction());
                b.writeFloat((float)p.slingshot.travel());
                b.writeFloat((float)p.slingshot.pull());
                b.writeByte(p.slingshot.arms());
            }
        }, b -> {
            UUID owner = b.readUUID();
            int flags = b.readVarInt();
            int action = b.readUnsignedByte();
            long start = b.readVarLong();
            List<Long> ready = new ArrayList<>(7);
            for (int i = 0; i < 7; i++) ready.add(b.readVarLong());
            int mask = b.readUnsignedByte();
            Vec3 right = (mask & 1) == 0 ? Vec3.ZERO : readVec(b);
            Vec3 left = (mask & 2) == 0 ? Vec3.ZERO : readVec(b);
            long flightEnd = b.readVarLong();
            long angelStart = b.readVarLong();
            StrikeView strike = b.readBoolean()
                    ? new StrikeView(b.readUnsignedByte(), b.readVarLong(), b.readVarInt(), b.readVarInt(), b.readVarInt()) : null;
            HookView rightHook = readHook(b), leftHook = readHook(b);
            int hands = b.readUnsignedByte();
            long hop = b.readVarLong() - 1;
            MatterGrapple.Slingshot slingshot = b.readBoolean()
                    ? new MatterGrapple.Slingshot(b.readVarLong(), readVec(b), readVec(b), b.readFloat(), b.readFloat(),
                            b.readUnsignedByte()) : null;
            return new Status(owner, flags, action, start, ready, mask, right, left, flightEnd,
                    angelStart, strike, rightHook, leftHook, hands, hop, slingshot);
        });
        public boolean has(int flag) { return (flags & flag) != 0; }
        public boolean pinned(int arm) { return (bladeMask & (arm == 0 ? 8 : 4)) != 0; }
        public HookView hook(int arm) { return arm == 0 ? rightHook : leftHook; }
        @Override public Type<Status> type() { return TYPE; }
    }

    public record StrikeView(int combo, long start, int rightArrival, int leftArrival, int caught) {
        public int arrival(int blade) { return blade == 0 ? rightArrival : leftArrival; }
        public boolean caught(int blade) { return (caught & 1 << blade) != 0; }
    }

    public record HookView(long start, Vec3 direction, double length, boolean reeling) {
        public boolean tethered() { return length > 0; }
    }

    public record RecallView(UUID owner, int entityId, long start, Vec3 from, Vec3 to,
                             float bodyYaw, float headYaw, float pitch) implements CustomPacketPayload {
        static final Type<RecallView> TYPE = payload("recall");
        static final StreamCodec<RegistryFriendlyByteBuf, RecallView> CODEC = StreamCodec.of((b, p) -> {
            b.writeUUID(p.owner);
            b.writeVarInt(p.entityId);
            b.writeVarLong(p.start);
            writeVec(b, p.from);
            writeVec(b, p.to);
            b.writeFloat(p.bodyYaw);
            b.writeFloat(p.headYaw);
            b.writeFloat(p.pitch);
        }, b -> new RecallView(b.readUUID(), b.readVarInt(), b.readVarLong(), readVec(b), readVec(b),
                b.readFloat(), b.readFloat(), b.readFloat()));

        @Override public Type<RecallView> type() { return TYPE; }
    }

    public record RideView(UUID rider, int owner, int arm, long hookStart, float progress) implements CustomPacketPayload {
        static final Type<RideView> TYPE = payload("chain_ride");
        static final StreamCodec<RegistryFriendlyByteBuf, RideView> CODEC = StreamCodec.of((b,p) -> {
            b.writeUUID(p.rider);
            b.writeVarInt(p.owner);
            if (p.owner == 0) return;
            b.writeByte(p.arm);
            b.writeVarLong(p.hookStart);
            b.writeFloat(p.progress);
        }, b -> {
            UUID rider = b.readUUID();
            int owner = b.readVarInt();
            return owner == 0 ? new RideView(rider, 0, 0, 0, 0)
                    : new RideView(rider, owner, b.readUnsignedByte(), b.readVarLong(), b.readFloat());
        });
        @Override public Type<RideView> type() { return TYPE; }
    }

    private static void writeHook(RegistryFriendlyByteBuf buffer, HookView hook) {
        buffer.writeBoolean(hook != null);
        if (hook == null) return;
        buffer.writeVarLong(hook.start);
        writeVec(buffer, hook.direction);
        buffer.writeDouble(hook.length);
        buffer.writeBoolean(hook.reeling);
    }

    private static HookView readHook(RegistryFriendlyByteBuf buffer) {
        return buffer.readBoolean() ? new HookView(buffer.readVarLong(), readVec(buffer), buffer.readDouble(),
                buffer.readBoolean()) : null;
    }

    public record Effect(Visual visual, int owner, long start, int duration,
                         Vec3 point, Vec3 end, float size) implements CustomPacketPayload {
        static final Type<Effect> TYPE = payload("effect");
        static final StreamCodec<RegistryFriendlyByteBuf, Effect> CODEC = StreamCodec.of((b,p) -> {
            b.writeEnum(p.visual); b.writeVarInt(p.owner); b.writeVarLong(p.start); b.writeVarInt(p.duration);
            writeVec(b,p.point); writeVec(b,p.end); b.writeFloat(p.size);
        }, b -> new Effect(b.readEnum(Visual.class), b.readVarInt(), b.readVarLong(), b.readVarInt(),
                readVec(b), readVec(b), b.readFloat()));
        @Override public Type<Effect> type() { return TYPE; }
    }

    public record Rebuilt(long start, List<net.minecraft.core.BlockPos> positions) implements CustomPacketPayload {
        static final Type<Rebuilt> TYPE = payload("rebuilt");
        static final StreamCodec<RegistryFriendlyByteBuf, Rebuilt> CODEC = StreamCodec.of((b, p) -> {
            b.writeVarLong(p.start);
            b.writeVarInt(p.positions.size());
            p.positions.forEach(b::writeBlockPos);
        }, b -> {
            long start = b.readVarLong();
            int count = b.readVarInt();
            if (count < 0 || count > 512) throw new IllegalArgumentException("Invalid block rebuild batch");
            var positions = new ArrayList<net.minecraft.core.BlockPos>(count);
            for (int i = 0; i < count; i++) positions.add(b.readBlockPos());
            return new Rebuilt(start, positions);
        });
        @Override public Type<Rebuilt> type() { return TYPE; }
    }

    public record PreviewBlock(BlockPos position, BlockState state) {}

    public record RebuildPreview(Vec3 center, List<PreviewBlock> blocks) implements CustomPacketPayload {
        static final Type<RebuildPreview> TYPE = payload("rebuild_preview");
        static final StreamCodec<RegistryFriendlyByteBuf, RebuildPreview> CODEC = StreamCodec.of((b, p) -> {
            writeVec(b, p.center);
            b.writeVarInt(p.blocks.size());
            for (var block : p.blocks) {
                b.writeBlockPos(block.position);
                b.writeVarInt(Block.getId(block.state));
            }
        }, b -> {
            Vec3 center = readVec(b);
            int count = b.readVarInt();
            if (count < 0 || count > PREVIEW_BLOCKS) throw new IllegalArgumentException("Invalid reconstruction preview");
            var blocks = new ArrayList<PreviewBlock>(count);
            for (int i = 0; i < count; i++) blocks.add(new PreviewBlock(b.readBlockPos(), Block.stateById(b.readVarInt())));
            return new RebuildPreview(center, blocks);
        });
        @Override public Type<RebuildPreview> type() { return TYPE; }
    }

    public record DomainView(int caster, int target, int role, long start, int stage) implements CustomPacketPayload {
        static final Type<DomainView> TYPE = payload("domain_view");
        static final StreamCodec<RegistryFriendlyByteBuf, DomainView> CODEC = StreamCodec.of((b,p) -> {
            b.writeVarInt(p.caster); b.writeVarInt(p.target); b.writeByte(p.role);
            b.writeVarLong(p.start); b.writeByte(p.stage);
        }, b -> new DomainView(b.readVarInt(), b.readVarInt(), b.readUnsignedByte(), b.readVarLong(), b.readUnsignedByte()));
        @Override public Type<DomainView> type() { return TYPE; }
    }

    public record DomainItems(List<ItemStack> items, boolean used) implements CustomPacketPayload {
        static final Type<DomainItems> TYPE = payload("domain_items");
        static final StreamCodec<RegistryFriendlyByteBuf, DomainItems> CODEC = StreamCodec.of((b,p) -> {
            b.writeBoolean(p.used);
            b.writeByte(p.items.size());
            p.items.forEach(stack -> ItemStack.OPTIONAL_STREAM_CODEC.encode(b, stack));
        }, b -> {
            boolean used = b.readBoolean();
            int size = b.readUnsignedByte();
            if (size > 41) throw new IllegalArgumentException("Invalid Matter inventory size");
            List<ItemStack> stacks = new ArrayList<>(size);
            for (int i = 0; i < size; i++) stacks.add(ItemStack.OPTIONAL_STREAM_CODEC.decode(b));
            return new DomainItems(stacks, used);
        });
        @Override public Type<DomainItems> type() { return TYPE; }
    }
}
