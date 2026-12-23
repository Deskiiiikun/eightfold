package eightfold;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Client to server: spend a point in a branch (0-4), or -1 to respec. */
public record AllocatePayload(int branch) implements CustomPayload {
    public static final CustomPayload.Id<AllocatePayload> ID = new CustomPayload.Id<>(Eightfold.id("allocate"));
    public static final PacketCodec<RegistryByteBuf, AllocatePayload> CODEC =
            PacketCodec.tuple(PacketCodecs.VAR_INT, AllocatePayload::branch, AllocatePayload::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
