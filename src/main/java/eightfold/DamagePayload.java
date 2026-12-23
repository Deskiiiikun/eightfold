package eightfold;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** A floating damage number. */
public record DamagePayload(int entity, float amount, int color, boolean big) implements CustomPayload {
    public static final CustomPayload.Id<DamagePayload> ID = new CustomPayload.Id<>(Eightfold.id("damage"));
    public static final PacketCodec<RegistryByteBuf, DamagePayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, DamagePayload::entity,
            PacketCodecs.FLOAT, DamagePayload::amount,
            PacketCodecs.INTEGER, DamagePayload::color,
            PacketCodecs.BOOL, DamagePayload::big,
            DamagePayload::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
