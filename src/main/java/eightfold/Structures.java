package eightfold;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.LadderBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;

/** Hand-written builders for every Overworld structure. */
public final class Structures {
    private Structures() {}

    // ------------------------------------------------------------------ Lord territory

    /** A ruined ring arena, with the land corrupting towards it for 65 blocks. */
    public static void territory(ServerWorld world, BlockPos c, int lord) {
        Random random = Random.create(c.asLong());
        Block floor = Lords.THEME[lord][0], trim = Lords.THEME[lord][1], accent = Lords.THEME[lord][2];
        int radius = 22;
        for (int x = -65; x <= 65; x++) {
            for (int z = -65; z <= 65; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= radius || d > 65) continue;
                double chance = Math.pow(1 - (d - radius) / (65 - radius), 2) * 0.8;
                if (random.nextFloat() >= chance) continue;
                BlockPos top = Build.ground(world, c.getX() + x, c.getZ() + z);
                Build.set(world, top, random.nextInt(9) == 0 ? trim : floor);
                if (random.nextInt(22) == 0 && world.getBlockState(top.up()).isReplaceable()) {
                    Build.set(world, top.up(), accent);
                }
            }
        }
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > radius + 0.5) continue;
                BlockPos p = c.add(x, 0, z);
                Build.clear(world, p, 14);
                boolean line = Math.abs(d - 9) < 0.6 || d > radius - 1 || (Math.abs(x) < 1 || Math.abs(z) < 1) && d < 9;
                Build.set(world, p, line ? trim : random.nextInt(14) == 0 && d > 11 ? accentFloor(accent, floor) : floor);
                Build.foundation(world, p, trim);
                // broken outer wall
                if (d > radius - 1 && random.nextInt(5) != 0) {
                    int h = 2 + random.nextInt(4);
                    for (int y = 1; y <= h; y++) Build.set(world, p.up(y), trim);
                }
            }
        }
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8 + Math.PI / 8;
            BlockPos p = c.add((int) Math.round(Math.cos(a) * 14), 0, (int) Math.round(Math.sin(a) * 14));
            Build.fill(world, p, 0, 1, 0, 1, 5, 1, trim);
            Build.set(world, p.up(6), Blocks.SHROOMLIGHT);
        }
        decorate(world, c, lord, random);
        Build.set(world, c.up(), ModBlocks.SEAL_PEDESTAL.getDefaultState().with(ModBlocks.LORD, lord));
        for (int i = 0; i < 5; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            double d = 30 + random.nextDouble() * 28;
            nest(world, Build.ground(world, c.getX() + (int) (Math.cos(a) * d), c.getZ() + (int) (Math.sin(a) * d)));
        }
    }

    /** Each territory gets its own landmarks around the rim, clear of the fighting ring. */
    private static void decorate(ServerWorld world, BlockPos c, int lord, Random random) {
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12 + Math.PI / 12;
            BlockPos p = c.add((int) Math.round(Math.cos(a) * 19), 0, (int) Math.round(Math.sin(a) * 19));
            int tall = 3 + random.nextInt(4);
            switch (lord) {
                case 0 -> { // old trees wrapped in web
                    column(world, p, tall, Blocks.MOSSY_COBBLESTONE, Blocks.FLOWERING_AZALEA_LEAVES);
                    Build.fill(world, p.up(tall), -1, 1, 0, 1, -1, 1, Blocks.OAK_LEAVES);
                }
                case 1 -> { // broken wind towers
                    column(world, p, tall + 4, Blocks.STONE_BRICKS, Blocks.SEA_LANTERN);
                    Build.set(world, p.up(tall + 6), Blocks.COBWEB);
                }
                case 2 -> { // lava wells
                    Build.fill(world, p, -1, 1, 0, 0, -1, 1, Blocks.POLISHED_BLACKSTONE);
                    Build.set(world, p, Blocks.LAVA);
                    column(world, p.add(2, 0, 0), tall, Blocks.BASALT, Blocks.MAGMA_BLOCK);
                }
                case 3 -> column(world, p, tall + 2, Blocks.CUT_COPPER, Blocks.LIGHTNING_ROD);
                case 4 -> { // ice spikes
                    column(world, p, tall + 3, Blocks.PACKED_ICE, Blocks.BLUE_ICE);
                    column(world, p.add(1, 0, 0), tall, Blocks.PACKED_ICE, Blocks.PACKED_ICE);
                }
                case 5 -> { // shards hanging over the void
                    Build.fill(world, p.up(4 + tall), 0, 1, 0, 2, 0, 1, Blocks.OBSIDIAN);
                    Build.set(world, p.up(3 + tall), Blocks.CRYING_OBSIDIAN);
                }
                case 6 -> column(world, p, tall + 3, Blocks.CUT_SANDSTONE, Blocks.GOLD_BLOCK);
                case 7 -> column(world, p, i % 2 == 0 ? 8 : 4, Blocks.OBSIDIAN, i % 2 == 0 ? Blocks.GOLD_BLOCK : Blocks.CRYING_OBSIDIAN);
                default -> { // ribs
                    column(world, p, tall, Blocks.BONE_BLOCK, Blocks.BONE_BLOCK);
                    Build.set(world, p.add((int) Math.round(-Math.cos(a)), tall, (int) Math.round(-Math.sin(a))), Blocks.BONE_BLOCK);
                }
            }
        }
    }

    private static void column(ServerWorld world, BlockPos base, int height, Block body, Block cap) {
        for (int y = 1; y <= height; y++) Build.set(world, base.up(y), body);
        Build.set(world, base.up(height + 1), cap);
    }

    private static Block accentFloor(Block accent, Block floor) {
        return accent == Blocks.COBWEB || accent == Blocks.LIGHTNING_ROD ? floor : accent;
    }

    public static void nest(ServerWorld world, BlockPos ground) {
        Build.set(world, ground.up(), ModBlocks.BROOD_NEST);
        for (Direction dir : Direction.Type.HORIZONTAL) {
            BlockPos side = ground.up().offset(dir);
            if (world.getBlockState(side).isReplaceable()) Build.set(world, side, Blocks.COBWEB);
        }
    }

    // ------------------------------------------------------------------ Silk Spire

    private static final Block[][] SPIRE = {
            {Blocks.MOSSY_STONE_BRICKS, Blocks.STRIPPED_OAK_LOG, Blocks.MOSS_BLOCK},          // Moss Spire
            {Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.BASALT, Blocks.BLACKSTONE},            // Ash Tower
            {Blocks.PACKED_ICE, Blocks.STRIPPED_SPRUCE_LOG, Blocks.SNOW_BLOCK},               // Frost Keep
            {Blocks.DEEPSLATE_BRICKS, Blocks.OBSIDIAN, Blocks.POLISHED_DEEPSLATE}};           // Void Obelisk

    public static final int SPIRE_RADIUS = 7, FLOOR_HEIGHT = 6, FLOORS = 6;

    public static void spire(ServerWorld world, BlockPos c, int variant) {
        Block wall = SPIRE[variant][0], pillar = SPIRE[variant][1], floor = SPIRE[variant][2];
        int r = SPIRE_RADIUS, total = FLOORS * FLOOR_HEIGHT;
        for (int y = 0; y <= total + 5; y++) {
            int local = y % FLOOR_HEIGHT;
            for (int x = -r - 1; x <= r + 1; x++) {
                for (int z = -r - 1; z <= r + 1; z++) {
                    double d = Math.sqrt(x * x + z * z);
                    BlockPos p = c.add(x, y, z);
                    Block block = Blocks.AIR;
                    if (d > r + 0.5) {
                        if (y > 0) continue;
                        block = wall;
                    } else if (y > total) {
                        block = d > r - 0.6 && y == total + 1 && ((x + z) & 1) == 0 ? wall : Blocks.AIR;
                    } else if (local == 0) {
                        block = d > r - 0.6 ? wall : floor;
                    } else if (d > r - 0.6) {
                        boolean column = Math.abs(x) == Math.abs(z) || x == 0 && Math.abs(z) == r || z == 0 && Math.abs(x) == r;
                        boolean window = !column && (local == 2 || local == 3) && ((x + z) & 3) == 0;
                        block = column ? pillar : window ? Blocks.IRON_BARS : wall;
                    }
                    Build.set(world, p, block);
                    if (y == 0) Build.foundation(world, p, wall);
                }
            }
        }
        // entrance
        Build.fill(world, c, -1, 1, r - 1, 1, 3, r + 1, Blocks.AIR);
        for (int f = 0; f < FLOORS; f++) {
            BlockPos base = c.up(f * FLOOR_HEIGHT);
            boolean west = (f & 1) == 0;
            int lx = west ? -5 : 5;
            // ladder on a short pillar, up through a sealed hatch
            for (int y = 1; y <= FLOOR_HEIGHT; y++) {
                Build.set(world, base.add(lx + (west ? -1 : 1), y, 0), pillar);
                Build.set(world, base.add(lx, y, 0), Blocks.LADDER.getDefaultState()
                        .with(LadderBlock.FACING, west ? Direction.EAST : Direction.WEST));
            }
            Build.set(world, base.add(lx, FLOOR_HEIGHT + 1, 0), Blocks.AIR);
            Build.set(world, base.add(lx, FLOOR_HEIGHT, 0), ModBlocks.SILK_SEAL);
            int kind = f == FLOORS - 1 ? 2 : 0;
            Build.set(world, base.add(0, 1, 0), ModBlocks.TRIAL_CORE.getDefaultState().with(ModBlocks.KIND, kind));
            if (f == 2 || f == 4) {
                Build.set(world, base.add(0, 1, -4), ModBlocks.TRIAL_CORE.getDefaultState().with(ModBlocks.KIND, 1));
            }
            Build.set(world, base.add(3, FLOOR_HEIGHT - 1, 3), Blocks.PEARLESCENT_FROGLIGHT);
            Build.set(world, base.add(-3, FLOOR_HEIGHT - 1, -3), Blocks.PEARLESCENT_FROGLIGHT);
        }
        Build.set(world, c.add(0, total + 1, -3), ModBlocks.TRIAL_CORE.getDefaultState().with(ModBlocks.KIND, 3));
    }

    // ------------------------------------------------------------------ Wayshrine

    public static void wayshrine(ServerWorld world, BlockPos c) {
        Random random = Random.create(c.asLong());
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                if (x * x + z * z > 18) continue;
                BlockPos p = c.add(x, 0, z);
                Build.clear(world, p, 6);
                Build.set(world, p, random.nextBoolean() ? Blocks.MOSSY_STONE_BRICKS : Blocks.STONE_BRICKS);
                Build.foundation(world, p, Blocks.COBBLESTONE);
            }
        }
        for (int[] q : new int[][]{{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) {
            int h = 2 + random.nextInt(3);
            for (int y = 1; y <= h; y++) Build.set(world, c.add(q[0], y, q[1]), Blocks.CRACKED_STONE_BRICKS);
            if (h > 2) Build.set(world, c.add(q[0], h + 1, q[1]), Blocks.SOUL_LANTERN);
        }
        Build.set(world, c.up(), ModBlocks.WAYSHRINE);
    }
}
