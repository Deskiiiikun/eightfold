package eightfold;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Client to server: an action from the creative tester menu. */
public record TesterPayload(int action, int arg) implements CustomPayload {
    public static final CustomPayload.Id<TesterPayload> ID = new CustomPayload.Id<>(Eightfold.id("tester"));
    public static final PacketCodec<RegistryByteBuf, TesterPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, TesterPayload::action,
            PacketCodecs.VAR_INT, TesterPayload::arg,
            TesterPayload::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
