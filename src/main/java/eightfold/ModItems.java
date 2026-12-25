package eightfold;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.block.Blocks;
import net.minecraft.component.ComponentType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.dynamic.Codecs;

public final class ModItems {
    public static final ComponentType<Integer> TIER = Registry.register(Registries.DATA_COMPONENT_TYPE,
            Eightfold.id("tier"), ComponentType.<Integer>builder()
                    .codec(Codecs.NONNEGATIVE_INT).packetCodec(PacketCodecs.VAR_INT).build());

    public static final ComponentType<Integer> CHARGES = Registry.register(Registries.DATA_COMPONENT_TYPE,
            Eightfold.id("charges"), ComponentType.<Integer>builder()
                    .codec(Codecs.NONNEGATIVE_INT).packetCodec(PacketCodecs.VAR_INT).build());

    public static final ComponentType<Integer> RARITY = number("rarity");
    public static final ComponentType<Integer> LEVEL = number("level");
    public static final ComponentType<Integer> CORRUPT = number("corrupt");
    public static final ComponentType<Integer> ASPECT = number("aspect");
    public static final ComponentType<String> STATS = text("stats");
    public static final ComponentType<String> SOCKETS = text("sockets");

    private static ComponentType<Integer> number(String name) {
        return Registry.register(Registries.DATA_COMPONENT_TYPE, Eightfold.id(name), ComponentType.<Integer>builder()
                .codec(Codecs.NONNEGATIVE_INT).packetCodec(PacketCodecs.VAR_INT).build());
    }

    private static ComponentType<String> text(String name) {
        return Registry.register(Registries.DATA_COMPONENT_TYPE, Eightfold.id(name), ComponentType.<String>builder()
                .codec(com.mojang.serialization.Codec.STRING).packetCodec(PacketCodecs.STRING).build());
    }

    public static final Item SILK_KATANA = add("silk_katana", new SoulWeaponItem(SoulWeaponItem.Kind.KATANA, new Item.Settings()));
    public static final Item VOLCANIC_HAMMER = add("volcanic_hammer", new SoulWeaponItem(SoulWeaponItem.Kind.HAMMER, new Item.Settings()));
    public static final Item SILK_ECHO = add("silk_echo", new Item(new Item.Settings()));
    public static final Item AWAKENING_CORE = add("awakening_core", new Item(new Item.Settings()));
    public static final Item SPIDER_EGG = add("spider_egg", new SpiderEggItem(new Item.Settings().maxCount(1)));
    public static final Item DORMANT_MANACLE = add("dormant_manacle", new ManacleItem(new Item.Settings().maxCount(1)));
    public static final Item FANG_KEY = add("fang_key", new FangKeyItem(
            () -> ModEntities.FOREST_FANG, Blocks.MOSSY_COBBLESTONE, new Item.Settings()));
    public static final Item SKY_KEY = add("sky_key", new FangKeyItem(
            () -> ModEntities.SKY_WEAVER, Blocks.CHISELED_STONE_BRICKS, new Item.Settings()));
    public static final Item MAGMA_KEY = add("magma_key", new FangKeyItem(
            () -> ModEntities.VOLCANO_CRUSHER, Blocks.BLACKSTONE, new Item.Settings()));
    public static final Item FANG_SCYTHE = add("fang_scythe", new SoulWeaponItem(SoulWeaponItem.Kind.SCYTHE, new Item.Settings()));

    public static final Item HAVEN_SEED = add("haven_seed", new HavenSeedItem(new Item.Settings().maxCount(1)));

    public static final Item VENOM_SPEAR = add("venom_spear", new SoulWeaponItem(SoulWeaponItem.Kind.SPEAR, new Item.Settings()));
    public static final Item FROST_HALBERD = add("frost_halberd", new SoulWeaponItem(SoulWeaponItem.Kind.HALBERD, new Item.Settings()));
    public static final Item SHADOW_DAGGERS = add("shadow_daggers", new SoulWeaponItem(SoulWeaponItem.Kind.DAGGERS, new Item.Settings()));
    public static final Item STORM_STAFF = add("storm_staff", new SoulWeaponItem(SoulWeaponItem.Kind.STAFF, new Item.Settings()));
    public static final Item SUN_CHAKRAM = add("sun_chakram", new SoulWeaponItem(SoulWeaponItem.Kind.CHAKRAM, new Item.Settings()));
    public static final Item GRAPPLE_GAUNTLETS = add("grapple_gauntlets", new SoulWeaponItem(SoulWeaponItem.Kind.GAUNTLETS, new Item.Settings()));
    public static final Item RIFT_GRIMOIRE = add("rift_grimoire", new SoulWeaponItem(SoulWeaponItem.Kind.GRIMOIRE, new Item.Settings()));

    public static final Item STORM_KEY = add("storm_key", new FangKeyItem(
            () -> ModEntities.STORM_RUNNER, Blocks.COPPER_BLOCK, new Item.Settings()));
    public static final Item FROST_KEY = add("frost_key", new FangKeyItem(
            () -> ModEntities.FROST_QUEEN, Blocks.PACKED_ICE, new Item.Settings()));
    public static final Item RIFT_KEY = add("rift_key", new FangKeyItem(
            () -> ModEntities.RIFT_HUNTER, Blocks.OBSIDIAN, new Item.Settings()));
    public static final Item SAND_KEY = add("sand_key", new FangKeyItem(
            () -> ModEntities.SAND_PHARAOH, Blocks.CUT_SANDSTONE, new Item.Settings()));
    public static final Item ECLIPSE_KEY = add("eclipse_key", new FangKeyItem(
            () -> ModEntities.ECLIPSE_EMPRESS, Blocks.CRYING_OBSIDIAN, new Item.Settings()));
    public static final Item NINTH_KEY = add("ninth_key", new FangKeyItem(
            () -> ModEntities.HOLLOW_SCORPION, Blocks.END_STONE, new Item.Settings()));

    public static final Item COMBAT_FLASK = add("combat_flask", new FlaskItem(new Item.Settings().maxCount(1)));
    public static final Item HEART_SHARD = add("heart_shard", new Item(new Item.Settings()));
    public static final Item HEART_CRYSTAL = add("heart_crystal", new HeartCrystalItem(new Item.Settings()));

    /** The second dagger: only ever lives in the offhand, see HandEffects. */
    public static final Item OFFHAND_DAGGER = add("offhand_dagger", new Item(new Item.Settings().maxCount(1)));

    public static final Item ARTIFACT_DUST = add("artifact_dust", new Item(new Item.Settings()));
    public static final Item CHAOS_COCOON = add("chaos_cocoon", new Item(new Item.Settings()));
    public static final java.util.List<Item> GEMS = java.util.Arrays.stream(Gems.NAMES)
            .map(n -> add(n + "_gem", new Item(new Item.Settings().maxCount(16)))).toList();
    public static final java.util.List<Item> TROPHIES = java.util.Arrays.stream(Lords.NAMES)
            .map(n -> add(n + "_trophy", new Item(new Item.Settings().maxCount(1)))).toList();

    public static final java.util.List<Item> ARTIFACTS = createArtifacts();

    public static final java.util.List<Item> ACCESSORIES = java.util.stream.IntStream.range(0, AccessoryItem.IDS.length)
            .mapToObj(i -> add(AccessoryItem.IDS[i], new AccessoryItem(i, new Item.Settings().maxCount(1)))).toList();

    public static final java.util.List<Item> KEYS = java.util.List.of(
            FANG_KEY, SKY_KEY, MAGMA_KEY, STORM_KEY, FROST_KEY, RIFT_KEY, SAND_KEY, ECLIPSE_KEY, NINTH_KEY);

    /** The ten soul-weapons, in blueprint order. */
    public static final java.util.List<Item> WEAPONS = java.util.List.of(
            SILK_KATANA, FANG_SCYTHE, VENOM_SPEAR, VOLCANIC_HAMMER, STORM_STAFF, SHADOW_DAGGERS, SUN_CHAKRAM, GRAPPLE_GAUNTLETS, FROST_HALBERD, RIFT_GRIMOIRE);

    private ModItems() {}

    private static java.util.List<Item> createArtifacts() {
        java.util.List<Item> list = new java.util.ArrayList<>();
        for (int set = 0; set < ArtifactItem.SETS.length; set++) {
            for (int slot = 0; slot < ArtifactItem.SLOTS.length; slot++) {
                list.add(add(ArtifactItem.SETS[set] + "_" + ArtifactItem.SLOTS[slot],
                        new ArtifactItem(set, slot, new Item.Settings().maxCount(1))));
            }
        }
        return list;
    }

    private static Item add(String name, Item item) {
        return Registry.register(Registries.ITEM, Eightfold.id(name), item);
    }

    public static void init() {
        ArmorSets.init();
        Registry.register(Registries.ITEM_GROUP, Eightfold.id("main"), FabricItemGroup.builder()
                .displayName(Text.translatable("itemGroup.eightfold"))
                .icon(() -> new ItemStack(SILK_KATANA))
                .entries((context, entries) -> {
                    entries.add(SILK_KATANA);
                    entries.add(VOLCANIC_HAMMER);
                    entries.add(FANG_SCYTHE);
                    entries.add(VENOM_SPEAR);
                    entries.add(FROST_HALBERD);
                    entries.add(SHADOW_DAGGERS);
                    entries.add(STORM_STAFF);
                    entries.add(SUN_CHAKRAM);
                    entries.add(GRAPPLE_GAUNTLETS);
                    entries.add(RIFT_GRIMOIRE);
                    entries.add(SPIDER_EGG);
                    entries.add(DORMANT_MANACLE);
                    entries.add(SILK_ECHO);
                    entries.add(AWAKENING_CORE);
                    entries.add(FANG_KEY);
                    entries.add(SKY_KEY);
                    entries.add(MAGMA_KEY);
                    entries.add(STORM_KEY);
                    entries.add(FROST_KEY);
                    entries.add(RIFT_KEY);
                    entries.add(SAND_KEY);
                    entries.add(ECLIPSE_KEY);
                    entries.add(NINTH_KEY);
                    entries.add(HAVEN_SEED);
                    entries.add(COMBAT_FLASK);
                    entries.add(HEART_SHARD);
                    entries.add(HEART_CRYSTAL);
                    ARTIFACTS.forEach(entries::add);
                            ACCESSORIES.forEach(entries::add);
                    entries.add(ARTIFACT_DUST);
                    entries.add(CHAOS_COCOON);
                    GEMS.forEach(entries::add);
                    TROPHIES.forEach(entries::add);
                    ArmorSets.ITEMS.forEach(entries::add);
                    ModBlocks.ALL.forEach(entries::add);
                })
                .build());
    }
}
