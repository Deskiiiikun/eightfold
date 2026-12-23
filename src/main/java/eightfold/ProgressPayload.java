package eightfold;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Server to client. ranks is "a,b,c,d,e"; gear is four item ids joined by ';'. */
public record ProgressPayload(int level, int xp, String ranks, String gear) implements CustomPayload {
    public static final CustomPayload.Id<ProgressPayload> ID = new CustomPayload.Id<>(Eightfold.id("progress"));
    public static final PacketCodec<RegistryByteBuf, ProgressPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, ProgressPayload::level,
            PacketCodecs.VAR_INT, ProgressPayload::xp,
            PacketCodecs.STRING, ProgressPayload::ranks,
            PacketCodecs.STRING, ProgressPayload::gear,
            ProgressPayload::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
