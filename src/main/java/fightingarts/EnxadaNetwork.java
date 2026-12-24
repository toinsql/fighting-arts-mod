package fightingarts;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class EnxadaNetwork {
    public static final int FOG_VIEW_DISTANCE = 80;
    public enum Visual {
        BLOOM, BLOOD, SLASH, WAVE, FURROW, ROOT, THORNS, HOLE, FOG, CROW, SMOKE, BURIED, GRABBED, SLIDING, PARRY,
        ANIMATION, SLIDE_FLIGHT, FOG_END, AWAKENING, CHOP
    }
    public enum Animation {
        CHARGE, SLIDE, HIT_ONE, HIT_TWO, CHOP_PREPARE, CHOP_HIT, CHOP_FAST_PREPARE, CHOP_FAST_HIT,
        GRAB, VINES, BURY
    }
    public static Consumer<Status> clientStatus = status -> {};
    public static Consumer<Effect> clientEffect = effect -> {};

    private EnxadaNetwork() {}

    static void register(IEventBus bus) {
        bus.addListener((RegisterPayloadHandlersEvent event) -> {
            var registrar = event.registrar("3");
            registrar.playToServer(Input.TYPE, Input.CODEC, (packet, context) -> context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player) EnxadaSkills.use(player, packet.action);
            }));
            registrar.playToClient(Status.TYPE, Status.CODEC,
                    (packet, context) -> context.enqueueWork(() -> clientStatus.accept(packet)));
            registrar.playToClient(Effect.TYPE, Effect.CODEC,
                    (packet, context) -> context.enqueueWork(() -> clientEffect.accept(packet)));
        });
    }

    public static void input(int action) {
        PacketDistributor.sendToServer(new Input(action));
    }

    static void status(ServerPlayer player, Status snapshot) {
        PacketDistributor.sendToPlayer(player, snapshot);
    }

    static void effect(ServerPlayer player, Effect effect) {
        int range = effect.visual == Visual.FOG || effect.visual == Visual.FOG_END ? FOG_VIEW_DISTANCE : 40;
        PacketDistributor.sendToPlayersNear(player.serverLevel(), null, effect.position.x, effect.position.y,
                effect.position.z, range, effect);
    }

    private static <T extends CustomPacketPayload> Type<T> type(String name) {
        return new Type<>(ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "enxada_" + name));
    }

    private record Input(int action) implements CustomPacketPayload {
        static final Type<Input> TYPE = EnxadaNetwork.type("input");
        static final StreamCodec<RegistryFriendlyByteBuf, Input> CODEC =
                StreamCodec.of((buffer, packet) -> buffer.writeVarInt(packet.action), buffer -> new Input(buffer.readVarInt()));
        @Override public Type<Input> type() { return TYPE; }
    }

    public record Status(int action, int souls, int aimTarget, List<Long> cooldowns,
                         List<Long> scarecrows, int scarecrowMask) implements CustomPacketPayload {
        static final Type<Status> TYPE = EnxadaNetwork.type("status");
        static final StreamCodec<RegistryFriendlyByteBuf, Status> CODEC = StreamCodec.of((buffer, packet) -> {
            buffer.writeVarInt(packet.action);
            buffer.writeVarInt(packet.souls);
            buffer.writeVarInt(packet.aimTarget);
            packet.cooldowns.forEach(buffer::writeVarLong);
            packet.scarecrows.forEach(buffer::writeVarLong);
            buffer.writeVarInt(packet.scarecrowMask);
        }, buffer -> new Status(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(),
                readTimes(buffer, 8), readTimes(buffer, 5), buffer.readVarInt()));

        Status(int action, int souls, int target, long[] cooldowns, long[] scarecrows, int scarecrowMask) {
            this(action, souls, target, Arrays.stream(cooldowns).boxed().toList(),
                    Arrays.stream(scarecrows).boxed().toList(), scarecrowMask);
        }

        public boolean hasScarecrow(int slot) { return (scarecrowMask & 1 << slot) != 0; }

        private static List<Long> readTimes(RegistryFriendlyByteBuf buffer, int count) {
            List<Long> times = new ArrayList<>(count);
            for (int i = 0; i < count; i++) times.add(buffer.readVarLong());
            return List.copyOf(times);
        }

        @Override public Type<Status> type() { return TYPE; }
    }

    public record Effect(Visual visual, int owner, int subject, long start, int duration, Vec3 position,
                         Vec3 direction, int data) implements CustomPacketPayload {
        static final Type<Effect> TYPE = EnxadaNetwork.type("effect");
        static final StreamCodec<RegistryFriendlyByteBuf, Effect> CODEC = StreamCodec.of((buffer, packet) -> {
            buffer.writeEnum(packet.visual);
            buffer.writeVarInt(packet.owner);
            buffer.writeVarInt(packet.subject);
            buffer.writeVarLong(packet.start);
            buffer.writeVarInt(packet.duration);
            writeVec(buffer, packet.position);
            writeVec(buffer, packet.direction);
            buffer.writeVarInt(packet.data);
        }, buffer -> new Effect(buffer.readEnum(Visual.class), buffer.readVarInt(), buffer.readVarInt(),
                buffer.readVarLong(), buffer.readVarInt(), readVec(buffer), readVec(buffer), buffer.readVarInt()));

        private static void writeVec(RegistryFriendlyByteBuf buffer, Vec3 value) {
            buffer.writeDouble(value.x);
            buffer.writeDouble(value.y);
            buffer.writeDouble(value.z);
        }

        private static Vec3 readVec(RegistryFriendlyByteBuf buffer) {
            return new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
        }

        @Override public Type<Effect> type() { return TYPE; }
    }
}
