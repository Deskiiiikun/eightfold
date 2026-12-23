package eightfold;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** Summons the player's spider partner, or recalls it if it already exists nearby. */
public class ManacleItem extends Item {
    public ManacleItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world instanceof ServerWorld server) {
            var mine = server.getEntitiesByType(ModEntities.SPIDER_PARTNER, e -> user.getUuid().equals(e.getOwnerUuid()));
            SpiderPartnerEntity partner = mine.isEmpty() ? null : mine.get(0);
            if (partner == null) {
                partner = ModEntities.SPIDER_PARTNER.create(server);
                if (partner == null) return TypedActionResult.fail(stack);
                partner.setOwnerUuid(user.getUuid());
                partner.refreshPositionAndAngles(user.getX(), user.getY(), user.getZ(), user.getYaw(), 0);
                server.spawnEntity(partner);
            } else {
                partner.refreshPositionAndAngles(user.getX(), user.getY(), user.getZ(), user.getYaw(), 0);
            }
            user.getItemCooldownManager().set(this, 40);
        }
        return TypedActionResult.success(stack, world.isClient);
    }
}
