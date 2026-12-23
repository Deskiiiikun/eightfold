package eightfold;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;

import java.util.function.Supplier;

/** Use a Lord's key on its altar block to start the fight. */
public class FangKeyItem extends Item {
    private final Supplier<EntityType<? extends LordEntity>> lord;
    private final Block altar;

    public FangKeyItem(Supplier<EntityType<? extends LordEntity>> lord, Block altar, Settings settings) {
        super(settings);
        this.lord = lord;
        this.altar = altar;
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        if (!context.getWorld().getBlockState(context.getBlockPos()).isOf(altar)) {
            return ActionResult.PASS;
        }
        if (context.getWorld() instanceof ServerWorld world) {
            if (world.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return ActionResult.FAIL;
            LordEntity boss = lord.get().create(world);
            if (boss == null) return ActionResult.FAIL;
            BlockPos pos = context.getBlockPos().up();
            boss.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
            if (!world.isSpaceEmpty(boss)) return ActionResult.FAIL;
            world.spawnEntity(boss);
            context.getStack().decrementUnlessCreative(1, context.getPlayer());
        }
        return ActionResult.success(context.getWorld().isClient);
    }
}
