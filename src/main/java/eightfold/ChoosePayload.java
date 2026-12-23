package eightfold;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Client to server: the option picked in the open menu. */
public record ChoosePayload(int index) implements CustomPayload {
    public static final CustomPayload.Id<ChoosePayload> ID = new CustomPayload.Id<>(Eightfold.id("choose"));
    public static final PacketCodec<RegistryByteBuf, ChoosePayload> CODEC =
            PacketCodec.tuple(PacketCodecs.VAR_INT, ChoosePayload::index, ChoosePayload::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
