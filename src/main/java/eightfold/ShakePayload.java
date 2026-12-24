package eightfold;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** A short camera shake for heavy impacts. */
public record ShakePayload(int ticks, float strength) implements CustomPayload {
    public static final CustomPayload.Id<ShakePayload> ID = new CustomPayload.Id<>(Eightfold.id("shake"));
    public static final PacketCodec<RegistryByteBuf, ShakePayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, ShakePayload::ticks,
            PacketCodecs.FLOAT, ShakePayload::strength,
            ShakePayload::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
