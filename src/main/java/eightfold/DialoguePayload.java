package eightfold;

import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.text.Text;
import net.minecraft.text.TextCodecs;

import java.util.List;

/** Server to client: a menu to show. No options means "close". */
public record DialoguePayload(Text title, Text body, List<Text> options, List<ItemStack> icons) implements CustomPayload {
    public static final CustomPayload.Id<DialoguePayload> ID = new CustomPayload.Id<>(Eightfold.id("dialogue"));
    public static final PacketCodec<RegistryByteBuf, DialoguePayload> CODEC = PacketCodec.tuple(
            TextCodecs.REGISTRY_PACKET_CODEC, DialoguePayload::title,
            TextCodecs.REGISTRY_PACKET_CODEC, DialoguePayload::body,
            TextCodecs.REGISTRY_PACKET_CODEC.collect(PacketCodecs.toList()), DialoguePayload::options,
            ItemStack.OPTIONAL_PACKET_CODEC.collect(PacketCodecs.toList()), DialoguePayload::icons,
            DialoguePayload::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
