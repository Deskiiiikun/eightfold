package eightfold;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;

import java.util.List;

/** The roster in blueprint order, with the materials that paint each territory. */
public final class Lords {
    public static final String[] NAMES = {"forest_fang", "sky_weaver", "volcano_crusher", "storm_runner",
            "frost_queen", "rift_hunter", "sand_pharaoh", "eclipse_empress", "hollow_scorpion"};
    public static final int EMPRESS = 7, NINTH = 8;

    /** floor, trim, scattered accent */
    public static final Block[][] THEME = {
            {Blocks.MOSS_BLOCK, Blocks.MOSSY_COBBLESTONE, Blocks.COBWEB},
            {Blocks.STONE_BRICKS, Blocks.CHISELED_STONE_BRICKS, Blocks.COBWEB},
            {Blocks.BASALT, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.MAGMA_BLOCK},
            {Blocks.WEATHERED_CUT_COPPER, Blocks.COPPER_BLOCK, Blocks.LIGHTNING_ROD},
            {Blocks.SNOW_BLOCK, Blocks.PACKED_ICE, Blocks.BLUE_ICE},
            {Blocks.DEEPSLATE_TILES, Blocks.OBSIDIAN, Blocks.CRYING_OBSIDIAN},
            {Blocks.SMOOTH_SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.GOLD_BLOCK},
            {Blocks.OBSIDIAN, Blocks.GOLD_BLOCK, Blocks.CRYING_OBSIDIAN},
            {Blocks.END_STONE, Blocks.PURPUR_BLOCK, Blocks.END_STONE_BRICKS}};

    private Lords() {}

    public static List<EntityType<? extends LordEntity>> types() {
        return List.of(ModEntities.FOREST_FANG, ModEntities.SKY_WEAVER, ModEntities.VOLCANO_CRUSHER,
                ModEntities.STORM_RUNNER, ModEntities.FROST_QUEEN, ModEntities.RIFT_HUNTER,
                ModEntities.SAND_PHARAOH, ModEntities.ECLIPSE_EMPRESS, ModEntities.HOLLOW_SCORPION);
    }

    public static int indexOf(Entity entity) {
        return types().indexOf(entity.getType());
    }
}
