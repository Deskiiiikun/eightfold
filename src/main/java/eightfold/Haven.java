package eightfold;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/** Weaver's Haven: the lobby. A terraced plaza, five stalls, a monument and eight trophy pedestals. */
public final class Haven {
    private static final int R = 17;

    private Haven() {}

    public static void build(ServerWorld world, BlockPos c) {
        for (int x = -R - 2; x <= R + 2; x++) {
            for (int z = -R - 2; z <= R + 2; z++) {
                int ring = Math.max(Math.abs(x), Math.abs(z));
                boolean corner = Math.abs(x) + Math.abs(z) > 2 * R - 3;
                BlockPos floor = c.add(x, 0, z);
                if (corner) continue;
                Build.clear(world, floor, 16);
                Block top;
                if (ring > R) top = Blocks.MOSS_BLOCK;
                else if (ring == R) top = Blocks.MOSSY_STONE_BRICKS;
                else if (Math.abs(x) <= 1 || Math.abs(z) <= 1) top = Blocks.POLISHED_ANDESITE;
                else if (ring == 9) top = Blocks.POLISHED_DEEPSLATE;
                else if (ring <= 3) top = Blocks.CHISELED_STONE_BRICKS;
                else if ((x * 7 + z * 13 & 7) == 0) top = Blocks.CRACKED_STONE_BRICKS;
                else top = Blocks.STONE_BRICKS;
                Build.set(world, floor, top);
                Build.foundation(world, floor, ring == R && ((x + z) & 3) == 0 ? Blocks.DEEPSLATE_BRICKS : Blocks.COBBLESTONE);
                if (ring == R && Math.abs(x) > 2 && Math.abs(z) > 2) Build.set(world, floor.up(), Blocks.STONE_BRICK_WALL);
                if (ring > R && (x * 31 + z * 17 & 3) == 0) Build.set(world, floor.up(), Blocks.FLOWERING_AZALEA);
            }
        }
        // lamp posts along the avenues
        for (int d : new int[]{5, 13}) {
            for (int side : new int[]{-3, 3}) {
                for (int[] p : new int[][]{{side, d}, {side, -d}, {d, side}, {-d, side}}) {
                    Build.lamp(world, c.add(p[0], 0, p[1]), Blocks.DARK_OAK_FENCE, Blocks.LANTERN, 4);
                }
            }
        }
        // monument: a stone spider-egg of light on a stepped plinth
        Build.fill(world, c, -2, 1, -2, 2, 1, 2, Blocks.POLISHED_DEEPSLATE);
        Build.fill(world, c, -1, 2, -1, 1, 3, 1, Blocks.DEEPSLATE_TILES);
        Build.set(world, c.up(4), Blocks.SEA_LANTERN);
        Build.set(world, c.up(5), Blocks.SEA_LANTERN);
        Build.set(world, c.up(6), Blocks.LIGHTNING_ROD);
        for (int[] p : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) Build.set(world, c.add(p[0], 4, p[1]), Blocks.IRON_BARS);
        // trophy ring
        int[][] ring = {{-6, -4}, {-4, -6}, {4, -6}, {6, -4}, {6, 4}, {4, 6}, {-4, 6}, {-6, 4}};
        for (int i = 0; i < ring.length; i++) {
            Build.set(world, c.add(ring[i][0], 1, ring[i][1]),
                    ModBlocks.TROPHY_PEDESTAL.getDefaultState().with(ModBlocks.LORD, i));
        }
        // five stalls; offset is from the centre, the keeper stands behind the counter
        stall(world, c.add(0, 0, -13), 0, 0, 1, Blocks.BLUE_WOOL, Blocks.LECTERN);
        stall(world, c.add(-13, 0, 0), 1, 1, 0, Blocks.RED_WOOL, Blocks.ANVIL);
        stall(world, c.add(13, 0, 0), 2, -1, 0, Blocks.PURPLE_WOOL, Blocks.ENCHANTING_TABLE);
        stall(world, c.add(-9, 0, 11), 3, 0, -1, Blocks.GREEN_WOOL, Blocks.BREWING_STAND);
        stall(world, c.add(9, 0, 11), 4, 0, -1, Blocks.BLACK_WOOL, Blocks.CRYING_OBSIDIAN);
        // Vex's rift gate
        BlockPos gate = c.add(9, 0, 15);
        Build.fill(world, gate, -2, 1, 0, 2, 5, 0, Blocks.OBSIDIAN);
        Build.fill(world, gate, -1, 1, 0, 1, 4, 0, Blocks.PURPLE_STAINED_GLASS);
    }

    /** fx,fz is the direction the stall faces (towards the plaza). */
    private static void stall(ServerWorld world, BlockPos o, int role, int fx, int fz, Block roof, Block counter) {
        int sx = Math.abs(fz), sz = Math.abs(fx); // along the counter
        for (int a = -2; a <= 2; a += 4) {
            for (int b = -1; b <= 2; b += 3) {
                BlockPos p = o.add(sx * a + fx * b, 0, sz * a + fz * b);
                for (int y = 1; y <= 3; y++) Build.set(world, p.up(y), Blocks.DARK_OAK_FENCE);
            }
        }
        for (int a = -2; a <= 2; a++) {
            for (int b = -1; b <= 2; b++) {
                Build.set(world, o.add(sx * a + fx * b, 4, sz * a + fz * b), (a & 1) == 0 ? roof : Blocks.WHITE_WOOL);
            }
        }
        for (int a = -1; a <= 1; a++) {
            BlockPos p = o.add(sx * a + fx, 1, sz * a + fz);
            Build.set(world, p, a == 0 ? counter : Blocks.DARK_OAK_SLAB);
        }
        Build.set(world, o.add(sx * 2, 1, sz * 2), Blocks.BARREL);
        Build.set(world, o.add(-sx * 2, 1, -sz * 2), Blocks.BOOKSHELF);

        HavenNpcEntity npc = ModEntities.HAVEN_NPC.create(world);
        if (npc == null) return;
        float yaw = fz > 0 ? 0 : fz < 0 ? 180 : fx > 0 ? -90 : 90;
        npc.refreshPositionAndAngles(o.getX() + 0.5, o.getY() + 1, o.getZ() + 0.5, yaw, 0);
        npc.setHeadYaw(yaw);
        npc.setBodyYaw(yaw);
        npc.setRole(role);
        world.spawnEntity(npc);
    }
}
