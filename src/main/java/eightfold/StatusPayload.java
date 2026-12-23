package eightfold;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Server to client: sync gauge (0-100) and remaining overdrive / dodge cooldown ticks. */
public record StatusPayload(int sync, int overdrive, int dodge) implements CustomPayload {
    public static final CustomPayload.Id<StatusPayload> ID = new CustomPayload.Id<>(Eightfold.id("status"));
    public static final PacketCodec<RegistryByteBuf, StatusPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, StatusPayload::sync,
            PacketCodecs.VAR_INT, StatusPayload::overdrive,
            PacketCodecs.VAR_INT, StatusPayload::dodge,
            StatusPayload::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
