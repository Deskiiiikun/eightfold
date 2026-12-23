package eightfold;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

public record DodgePayload(float x, float z) implements CustomPayload {
    public static final CustomPayload.Id<DodgePayload> ID = new CustomPayload.Id<>(Eightfold.id("dodge"));
    public static final PacketCodec<RegistryByteBuf, DodgePayload> CODEC = PacketCodec.tuple(
            PacketCodecs.FLOAT, DodgePayload::x,
            PacketCodecs.FLOAT, DodgePayload::z,
            DodgePayload::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
