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

/** One piece of an artifact set. Using it equips it and hands back whatever was in that slot. */
public class ArtifactItem extends Item {
    public static final String[] SETS = {"venom_stalker", "volcanic_core", "storm_caller", "frost_mirror",
            "sun_pharaoh", "shadow_rift", "symbiosis_bond", "eclipse_crown"};
    public static final String[] SLOTS = {"crown", "core", "seal", "fang"};

    public final int set;
    public final int slot;

    public ArtifactItem(int set, int slot, Settings settings) {
        super(settings);
        this.set = set;
        this.slot = slot;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (user instanceof ServerPlayerEntity player) {
            ItemStack offhand = user.getOffHandStack();
            if (hand == Hand.MAIN_HAND && offhand.isOf(ModItems.CHAOS_COCOON) && !stack.contains(ModItems.CORRUPT)) {
                Rarity.roll(stack, player.getRandom(), Rarity.of(stack));
                stack.set(ModItems.CORRUPT, 1 + player.getRandom().nextInt(3));
                offhand.decrementUnlessCreative(1, user);
                Fx.helix(player.getServerWorld(), player.getPos(), Element.SHADOW);
            } else {
                ItemStack previous = Progress.equip(player, stack);
                stack.decrementUnlessCreative(1, user);
                if (!previous.isEmpty()) player.getInventory().offerOrDrop(previous);
            }
        }
        return TypedActionResult.success(user.getStackInHand(hand), world.isClient);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("set.eightfold." + SETS[set]).formatted(Formatting.GOLD));
        tooltip.add(Text.translatable("set.eightfold." + SETS[set] + ".two").formatted(Formatting.GRAY));
        tooltip.add(Text.translatable("set.eightfold." + SETS[set] + ".four").formatted(Formatting.DARK_PURPLE));
    }
}
