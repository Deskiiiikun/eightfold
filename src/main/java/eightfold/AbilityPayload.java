package eightfold;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Client to server: burst, stance, flask, double jump or web leap. */
public record AbilityPayload(int kind) implements CustomPayload {
    public static final CustomPayload.Id<AbilityPayload> ID = new CustomPayload.Id<>(Eightfold.id("ability"));
    public static final PacketCodec<RegistryByteBuf, AbilityPayload> CODEC =
            PacketCodec.tuple(PacketCodecs.VAR_INT, AbilityPayload::kind, AbilityPayload::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
