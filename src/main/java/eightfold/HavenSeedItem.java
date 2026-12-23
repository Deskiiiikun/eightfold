package eightfold;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;

/**
 * Creative-only tool that builds the Weaver's Haven plaza (22x22) centred on the clicked block.
 * It clears the space above the plaza, which is why survival players cannot use it.
 */
public class HavenSeedItem extends Item {
    public HavenSeedItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        var player = context.getPlayer();
        if (player == null || !player.isCreative()) {
            if (player != null && !context.getWorld().isClient) {
                player.sendMessage(Text.translatable("message.eightfold.creative_only"), true);
            }
            return ActionResult.FAIL;
        }
        if (context.getWorld() instanceof ServerWorld world) build(world, context.getBlockPos());
        return ActionResult.success(context.getWorld().isClient);
    }

    private static void set(ServerWorld world, BlockPos pos, Block block) {
        world.setBlockState(pos, block.getDefaultState(), Block.NOTIFY_LISTENERS);
    }

    private static void build(ServerWorld world, BlockPos c) {
        for (int x = -11; x <= 10; x++) {
            for (int z = -11; z <= 10; z++) {
                // distance in rings from the centre of an even-sized square
                int ring = Math.max(x < 0 ? -x - 1 : x, z < 0 ? -z - 1 : z);
                BlockPos floor = c.add(x, 0, z);
                for (int y = 1; y <= 8; y++) set(world, floor.up(y), Blocks.AIR);

                Block top = ring == 10 ? Blocks.MOSSY_STONE_BRICKS
                        : ring == 7 ? Blocks.POLISHED_DEEPSLATE
                        : ring <= 2 ? Blocks.CHISELED_STONE_BRICKS
                        : (x * 7 + z * 13 & 7) == 0 ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS;
                set(world, floor, top);

                // foundation: fill downward until solid ground
                BlockPos below = floor.down();
                for (int i = 0; i < 24; i++) {
                    BlockState state = world.getBlockState(below);
                    if (state.isSolidBlock(world, below)) break;
                    boolean pillar = ring == 10 && ((x + z) & 3) == 0;
                    set(world, below, pillar ? Blocks.DEEPSLATE_BRICKS : Blocks.COBBLESTONE);
                    below = below.down();
                }
            }
        }
        // corner lamp posts
        for (int x : new int[]{-10, 9}) {
            for (int z : new int[]{-10, 9}) {
                for (int y = 1; y <= 3; y++) set(world, c.add(x, y, z), Blocks.DARK_OAK_FENCE);
                set(world, c.add(x, 4, z), Blocks.LANTERN);
            }
        }
        // central monument
        for (int x = -1; x <= 0; x++) {
            for (int z = -1; z <= 0; z++) {
                set(world, c.add(x, 1, z), Blocks.POLISHED_DEEPSLATE);
                set(world, c.add(x, 2, z), Blocks.DEEPSLATE_TILES);
                set(world, c.add(x, 3, z), Blocks.SEA_LANTERN);
            }
        }
        // eight trophy pedestals
        int[][] pedestals = {{-6, -6}, {5, -6}, {-6, 5}, {5, 5}, {-1, -8}, {0, 7}, {-8, 0}, {7, -1}};
        for (int[] p : pedestals) set(world, c.add(p[0], 1, p[1]), Blocks.CHISELED_DEEPSLATE);
    }
}
