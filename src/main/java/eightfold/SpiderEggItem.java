package eightfold;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** Hatches the player's spider once; the Manacle that comes with it calls it back afterwards. */
public class SpiderEggItem extends Item {
    public SpiderEggItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!(world instanceof ServerWorld server)) return TypedActionResult.success(stack, true);
        if (!server.getEntitiesByType(ModEntities.SPIDER_PARTNER, e -> user.getUuid().equals(e.getOwnerUuid())).isEmpty()) {
            user.sendMessage(Text.translatable("message.eightfold.spider_exists"), true);
            return TypedActionResult.fail(stack);
        }
        SpiderPartnerEntity spider = ModEntities.SPIDER_PARTNER.create(server);
        if (spider == null) return TypedActionResult.fail(stack);
        spider.setOwnerUuid(user.getUuid());
        spider.refreshPositionAndAngles(user.getX(), user.getY(), user.getZ(), user.getYaw(), 0);
        server.spawnEntity(spider);
        server.playSound(null, user.getBlockPos(), SoundEvents.ENTITY_TURTLE_EGG_HATCH, SoundCategory.PLAYERS, 1f, 0.8f);
        stack.decrementUnlessCreative(1, user);
        user.getInventory().offerOrDrop(new ItemStack(ModItems.DORMANT_MANACLE));
        return TypedActionResult.success(stack, false);
    }
}
