package eightfold;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import java.util.List;

/** Creative-only helpers: boss arenas, kits and levels. */
public final class Tester {
    public static final int ARENA = 0, WEAPONS = 1, ARTIFACT_SET = 2, MAX_LEVEL = 3, CLEAR = 4, ITEMS = 5, HOME = 6,
            HALLS = 7, SANCTUARY = 8, SITE = 9, MATERIALS = 10, ARMOR = 11, EVOLVE = 12;

    private static final Block[][] THEMES = {
            {Blocks.MOSS_BLOCK, Blocks.MOSSY_COBBLESTONE}, {Blocks.STONE_BRICKS, Blocks.CHISELED_STONE_BRICKS},
            {Blocks.BLACKSTONE, Blocks.POLISHED_BLACKSTONE_BRICKS}, {Blocks.CUT_COPPER, Blocks.COPPER_BLOCK},
            {Blocks.SNOW_BLOCK, Blocks.PACKED_ICE}, {Blocks.DEEPSLATE_TILES, Blocks.OBSIDIAN},
            {Blocks.SMOOTH_SANDSTONE, Blocks.CUT_SANDSTONE}, {Blocks.POLISHED_DEEPSLATE, Blocks.CRYING_OBSIDIAN},
            {Blocks.END_STONE, Blocks.PURPUR_BLOCK}};

    private Tester() {}

    public static void init() {
        PayloadTypeRegistry.playC2S().register(TesterPayload.ID, TesterPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(TesterPayload.ID,
                (payload, context) -> run(context.player(), payload.action(), payload.arg()));
    }

    private static void run(ServerPlayerEntity player, int action, int arg) {
        if (!player.isCreative()) return;
        switch (action) {
            case ARENA -> arena(player, arg);
            case WEAPONS -> {
                for (Item item : ModItems.WEAPONS) {
                    ItemStack stack = new ItemStack(item);
                    stack.set(ModItems.TIER, Math.max(0, Math.min(5, arg)));
                    player.getInventory().offerOrDrop(stack);
                }
            }
            case ARTIFACT_SET -> {
                if (arg < 0 || arg >= ArtifactItem.SETS.length) return;
                for (int slot = 0; slot < 4; slot++) {
                    Progress.equip(player, Rarity.roll(new ItemStack(ModItems.ARTIFACTS.get(arg * 4 + slot)), player.getRandom(), 4));
                }
            }
            case MAX_LEVEL -> Progress.addXp(player, 100_000);
            case CLEAR -> player.getServerWorld()
                    .getEntitiesByClass(LordEntity.class, player.getBoundingBox().expand(80), e -> true)
                    .forEach(LordEntity::discard);
            case ITEMS -> {
                ModItems.ACCESSORIES.forEach(item -> player.getInventory().offerOrDrop(new ItemStack(item)));
                for (Item item : List.of(ModItems.DORMANT_MANACLE, ModItems.COMBAT_FLASK, ModItems.AWAKENING_CORE,
                        ModItems.HEART_CRYSTAL, ModItems.HAVEN_SEED)) {
                    player.getInventory().offerOrDrop(new ItemStack(item));
                }
                for (Item key : ModItems.KEYS) player.getInventory().offerOrDrop(new ItemStack(key));
            }
            case HOME -> {
                Halls.leave(player);
            }
            case HALLS -> Halls.enter(player);
            case SANCTUARY -> Halls.sanctuary(player);
            case SITE -> site(player, arg);
            case MATERIALS -> {
                for (Item item : List.of(ModItems.SILK_ECHO, ModItems.ARTIFACT_DUST, ModItems.HEART_SHARD,
                        ModItems.CHAOS_COCOON)) {
                    player.getInventory().offerOrDrop(new ItemStack(item, 64));
                }
                ModItems.GEMS.forEach(g -> player.getInventory().offerOrDrop(new ItemStack(g)));
            }
            case ARMOR -> {
                if (arg < 0 || arg >= ArmorSets.SETS.length) return;
                for (int p = 0; p < 4; p++) {
                    player.getInventory().offerOrDrop(Rarity.roll(new ItemStack(ArmorSets.ITEMS.get(arg * 4 + p)), player.getRandom(), 3));
                }
            }
            case EVOLVE -> {
                ProgressState.Entry entry = Progress.of(player);
                entry.defeated = entry.defeated == 0x1FF ? 0 : entry.defeated == 0 ? 0x3 : entry.defeated == 0x3 ? 0xF : entry.defeated == 0xF ? 0x7F : 0x1FF;
                Progress.dirty(player);
                Progress.refresh(player);
                player.sendMessage(net.minecraft.text.Text.translatable("partner.eightfold.stage" + entry.partnerStage()), true);
            }
            default -> { }
        }
    }

    /** 0 spire, 1 wayshrine, 2 brood nest: built right in front of the tester. 3+ : a Lord territory. */
    private static void site(ServerPlayerEntity player, int what) {
        ServerWorld world = player.getServer().getOverworld();
        if (player.getServerWorld() != world) return;
        if (what >= 3) {
            int lord = Math.min(what - 3, Lords.EMPRESS - 1);
            BlockPos column = WorldDirector.territoryColumn(world, lord);
            BlockPos ground = Build.ground(world, column.getX(), column.getZ());
            player.teleport(world, ground.getX() + 0.5, ground.getY() + 12, ground.getZ() + 26.5, 180, 25);
            return;
        }
        BlockPos ahead = player.getBlockPos().offset(player.getHorizontalFacing(), 14);
        BlockPos ground = Build.ground(world, ahead.getX(), ahead.getZ());
        if (what == 0) Structures.spire(world, ground, world.random.nextInt(4));
        else if (what == 1) Structures.wayshrine(world, ground);
        else Structures.nest(world, ground);
    }

    /** Builds a walled round arena high above the ground, far from spawn, and starts the fight there. */
    private static void arena(ServerPlayerEntity player, int boss) {
        List<EntityType<? extends LordEntity>> lords = List.of(ModEntities.FOREST_FANG, ModEntities.SKY_WEAVER,
                ModEntities.VOLCANO_CRUSHER, ModEntities.STORM_RUNNER, ModEntities.FROST_QUEEN, ModEntities.RIFT_HUNTER,
                ModEntities.SAND_PHARAOH, ModEntities.ECLIPSE_EMPRESS, ModEntities.HOLLOW_SCORPION);
        if (boss < 0 || boss >= lords.size()) return;
        ServerWorld world = player.getServer().getOverworld();
        BlockPos centre = new BlockPos(20000 + boss * 200, 180, 20000);
        Block floor = THEMES[boss][0], trim = THEMES[boss][1];
        int radius = 20;
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > radius + 0.5) continue;
                BlockPos pos = centre.add(x, 0, z);
                boolean wall = d > radius - 1;
                boolean ringLine = Math.abs(d - 8) < 0.5 || d < 2;
                world.setBlockState(pos, (ringLine || wall ? trim : floor).getDefaultState(), Block.NOTIFY_LISTENERS);
                for (int y = 1; y <= 10; y++) {
                    boolean solid = wall && y <= 4;
                    world.setBlockState(pos.up(y), (solid ? trim : Blocks.AIR).getDefaultState(), Block.NOTIFY_LISTENERS);
                }
                if (wall && (x + z & 7) == 0) {
                    world.setBlockState(pos.up(5), Blocks.SEA_LANTERN.getDefaultState(), Block.NOTIFY_LISTENERS);
                }
            }
        }
        // four pillars to hide behind
        for (int[] p : new int[][]{{-10, -10}, {10, -10}, {-10, 10}, {10, 10}}) {
            for (int y = 1; y <= 5; y++) {
                for (int dx = 0; dx < 2; dx++) {
                    for (int dz = 0; dz < 2; dz++) {
                        world.setBlockState(centre.add(p[0] + dx, y, p[1] + dz), trim.getDefaultState(), Block.NOTIFY_LISTENERS);
                    }
                }
            }
        }
        world.getEntitiesByClass(LordEntity.class, new Box(centre).expand(40), e -> true).forEach(LordEntity::discard);
        player.teleport(world, centre.getX() + 0.5, centre.getY() + 1, centre.getZ() + 14.5, 180, 0);
        LordEntity lord = lords.get(boss).create(world);
        if (lord != null) {
            lord.refreshPositionAndAngles(centre.getX() + 0.5, centre.getY() + 1, centre.getZ() - 6.5, 0, 0);
            world.spawnEntity(lord);
        }
    }
}
