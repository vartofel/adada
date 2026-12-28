package com.teamping.net;

import com.teamping.TeamPing;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

import java.util.UUID;

public final class Payloads {
    private Payloads() {}

    /** Client -> server: own settings and inventory counts. Sent even when inactive, to register the channel. */
    public record State(boolean active, int channel, int rgbColor, int pearls, int gaps, int notches)
            implements CustomPayload {
        public static final CustomPayload.Id<State> ID = new CustomPayload.Id<>(TeamPing.id("state"));
        public static final PacketCodec<PacketByteBuf, State> CODEC = CustomPayload.codecOf(State::write, State::read);

        private void write(PacketByteBuf buf) {
            buf.writeBoolean(active);
            buf.writeVarInt(channel);
            buf.writeInt(rgbColor);
            buf.writeVarInt(pearls);
            buf.writeVarInt(gaps);
            buf.writeVarInt(notches);
        }

        private static State read(PacketByteBuf buf) {
            return new State(buf.readBoolean(), buf.readVarInt(), buf.readInt(),
                    buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
        }

        @Override
        public Id<State> getId() {
            return ID;
        }
    }

    /** Server -> same-channel clients: one owner's marker, sent every tick. */
    public record Marker(UUID owner, String dimension, double x, double y, double z, State state)
            implements CustomPayload {
        public static final CustomPayload.Id<Marker> ID = new CustomPayload.Id<>(TeamPing.id("marker"));
        public static final PacketCodec<PacketByteBuf, Marker> CODEC = CustomPayload.codecOf(Marker::write, Marker::read);

        private void write(PacketByteBuf buf) {
            buf.writeUuid(owner);
            buf.writeString(dimension);
            buf.writeDouble(x);
            buf.writeDouble(y);
            buf.writeDouble(z);
            state.write(buf);
        }

        private static Marker read(PacketByteBuf buf) {
            return new Marker(buf.readUuid(), buf.readString(), buf.readDouble(), buf.readDouble(),
                    buf.readDouble(), State.read(buf));
        }

        @Override
        public Id<Marker> getId() {
            return ID;
        }
    }

    public record Remove(UUID owner) implements CustomPayload {
        public static final CustomPayload.Id<Remove> ID = new CustomPayload.Id<>(TeamPing.id("remove"));
        public static final PacketCodec<PacketByteBuf, Remove> CODEC = CustomPayload.codecOf(Remove::write, Remove::read);

        private void write(PacketByteBuf buf) {
            buf.writeUuid(owner);
        }

        private static Remove read(PacketByteBuf buf) {
            return new Remove(buf.readUuid());
        }

        @Override
        public Id<Remove> getId() {
            return ID;
        }
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(State.ID, State.CODEC);
        PayloadTypeRegistry.playS2C().register(Marker.ID, Marker.CODEC);
        PayloadTypeRegistry.playS2C().register(Remove.ID, Remove.CODEC);
    }
}
