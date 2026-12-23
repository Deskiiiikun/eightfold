package eightfold;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

/** Small building helpers shared by every structure. */
public final class Build {
    private Build() {}

    public static void set(ServerWorld world, BlockPos pos, Block block) {
        world.setBlockState(pos, block.getDefaultState(), Block.NOTIFY_LISTENERS);
    }

    public static void set(ServerWorld world, BlockPos pos, BlockState state) {
        world.setBlockState(pos, state, Block.NOTIFY_LISTENERS);
    }

    /** Inclusive box, offsets relative to origin. */
    public static void fill(ServerWorld world, BlockPos o, int x1, int y1, int z1, int x2, int y2, int z2, Block block) {
        for (int x = x1; x <= x2; x++)
            for (int y = y1; y <= y2; y++)
                for (int z = z1; z <= z2; z++) set(world, o.add(x, y, z), block);
    }

    /** The top solid ground at x/z, looking through trees and plants, never below sea level. */
    public static BlockPos ground(ServerWorld world, int x, int z) {
        world.getChunk(x >> 4, z >> 4);
        BlockPos.Mutable pos = new BlockPos.Mutable(x, world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
        while (pos.getY() > world.getBottomY() + 1) {
            BlockState state = world.getBlockState(pos);
            if (state.isIn(BlockTags.LOGS) || state.isIn(BlockTags.LEAVES) || (state.isReplaceable() && state.getFluidState().isEmpty())) {
                pos.move(0, -1, 0);
            } else break;
        }
        return new BlockPos(x, Math.max(pos.getY(), world.getSeaLevel()), z);
    }

    /** Fills downwards until solid ground so nothing floats. */
    public static void foundation(ServerWorld world, BlockPos floor, Block block) {
        BlockPos below = floor.down();
        for (int i = 0; i < 24; i++) {
            if (world.getBlockState(below).isSolidBlock(world, below)) return;
            set(world, below, block);
            below = below.down();
        }
    }

    public static void clear(ServerWorld world, BlockPos floor, int height) {
        for (int y = 1; y <= height; y++) set(world, floor.up(y), Blocks.AIR);
    }

    public static void lamp(ServerWorld world, BlockPos floor, Block post, Block light, int height) {
        for (int y = 1; y < height; y++) set(world, floor.up(y), post);
        set(world, floor.up(height), light);
    }
}
