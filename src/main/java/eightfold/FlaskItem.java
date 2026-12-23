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

    /** Bastion's keystone, Flask Alchemist, carries five charges. */
    public static int max(PlayerEntity player) {
        return player instanceof net.minecraft.server.network.ServerPlayerEntity server
                && Progress.of(server).keystone(Progress.BASTION) ? 5 : MAX_CHARGES;
    }

    public static void refill(ItemStack stack, PlayerEntity player) {
        stack.set(ModItems.CHARGES, Math.min(max(player), charges(stack) + 1));
    }

    static void onDrink(net.minecraft.server.network.ServerPlayerEntity player) {
        player.getServerWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_GENERIC_DRINK, SoundCategory.PLAYERS, 1f, 1f);
        if (!Halls.boon(player, "explosive_sip")) return;
        for (var target : Combat.targetsAround(player, 5)) Combat.hit(player, target, 14);
        Fx.shockwave(player.getServerWorld(), player.getPos(), Element.FIRE, 5);
    }

    public static int charges(ItemStack stack) {
        return stack.getOrDefault(ModItems.CHARGES, MAX_CHARGES);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        ItemStack offhand = user.getOffHandStack();
        int charges = charges(stack);
        boolean refilling = charges < max(user) && offhand.isOf(Items.GOLD_NUGGET)
                && (charges == 0 || user.isSneaking());
        if (!refilling && (charges == 0 || user.getHealth() >= user.getMaxHealth())) {
            return TypedActionResult.fail(stack);
        }
        if (!world.isClient) {
            if (refilling) {
                offhand.decrementUnlessCreative(1, user);
                refill(stack, user);
            } else {
                user.heal(8);
                stack.set(ModItems.CHARGES, charges - 1);
                if (user instanceof net.minecraft.server.network.ServerPlayerEntity server) onDrink(server);
            }
            world.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.ITEM_BOTTLE_FILL,
                    SoundCategory.PLAYERS, 1f, refilling ? 1.4f : 0.8f);
            user.getItemCooldownManager().set(this, 30);
        }
        return TypedActionResult.success(stack, world.isClient);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("tooltip.eightfold.charges", charges(stack), Math.max(MAX_CHARGES, charges(stack))).formatted(Formatting.RED));
        tooltip.add(Text.translatable("tooltip.eightfold.refill").formatted(Formatting.GRAY));
    }
}
