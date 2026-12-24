package eightfold;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;

/** A ring or amulet: one strong effect, often with a price. */
public class AccessoryItem extends Item {
    public static final String[] IDS = {"glass_ring", "leech_ring", "gambler_coin", "phoenix_charm", "hunter_eye", "echo_pendant"};
    public static final int GLASS = 0, LEECH = 1, GAMBLER = 2, PHOENIX = 3, HUNTER = 4, ECHO = 5;
    /** Gear slots after the four artifact slots. */
    public static final int RING_SLOT = 4, AMULET_SLOT = 5;
    public final int id;

    public AccessoryItem(int id, Settings settings) {
        super(settings);
        this.id = id;
    }

    public int slot() {
        return id <= GAMBLER ? RING_SLOT : AMULET_SLOT;
    }

    public static boolean worn(ServerPlayerEntity player, int id) {
        for (ItemStack stack : Progress.of(player).gear) {
            if (stack.getItem() instanceof AccessoryItem item && item.id == id) return true;
        }
        return false;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (user instanceof ServerPlayerEntity player) {
            ItemStack previous = Progress.equip(player, stack);
            stack.decrementUnlessCreative(1, user);
            if (!previous.isEmpty()) player.getInventory().offerOrDrop(previous);
        }
        return TypedActionResult.success(user.getStackInHand(hand), world.isClient);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("accessory.eightfold." + IDS[id]).formatted(Formatting.GRAY));
    }
}
