package eightfold;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;

/** Two charges, 4 hearts each. Refill with a gold nugget in the offhand, or by killing monsters. */
public class FlaskItem extends Item {
    public static final int MAX_CHARGES = 2;

    public FlaskItem(Settings settings) {
        super(settings);
    }

    public static int charges(ItemStack stack) {
        return stack.getOrDefault(ModItems.CHARGES, MAX_CHARGES);
    }

    public static void refill(ItemStack stack) {
        stack.set(ModItems.CHARGES, Math.min(MAX_CHARGES, charges(stack) + 1));
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        ItemStack offhand = user.getOffHandStack();
        int charges = charges(stack);
        boolean refilling = charges < MAX_CHARGES && offhand.isOf(Items.GOLD_NUGGET)
                && (charges == 0 || user.isSneaking());
        if (!refilling && (charges == 0 || user.getHealth() >= user.getMaxHealth())) {
            return TypedActionResult.fail(stack);
        }
        if (!world.isClient) {
            if (refilling) {
                offhand.decrementUnlessCreative(1, user);
                refill(stack);
            } else {
                user.heal(8);
                stack.set(ModItems.CHARGES, charges - 1);
            }
            world.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.ITEM_BOTTLE_FILL,
                    SoundCategory.PLAYERS, 1f, refilling ? 1.4f : 0.8f);
            user.getItemCooldownManager().set(this, 30);
        }
        return TypedActionResult.success(stack, world.isClient);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("tooltip.eightfold.charges", charges(stack), MAX_CHARGES).formatted(Formatting.RED));
        tooltip.add(Text.translatable("tooltip.eightfold.refill").formatted(Formatting.GRAY));
    }
}
