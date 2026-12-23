package eightfold;

import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.text.Text;
import net.minecraft.text.TextCodecs;

import java.util.List;

/** Server to client. ranks is "level,xp,r0..r4,keystones,defeated". */
public record ProgressPayload(String numbers, List<ItemStack> gear, List<Text> stats) implements CustomPayload {
    public static final CustomPayload.Id<ProgressPayload> ID = new CustomPayload.Id<>(Eightfold.id("progress"));
    public static final PacketCodec<RegistryByteBuf, ProgressPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.STRING, ProgressPayload::numbers,
            ItemStack.OPTIONAL_PACKET_CODEC.collect(PacketCodecs.toList()), ProgressPayload::gear,
            TextCodecs.REGISTRY_PACKET_CODEC.collect(PacketCodecs.toList()), ProgressPayload::stats,
            ProgressPayload::new);

    public int number(int index) {
        return Integer.parseInt(numbers.split(",")[index]);
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
