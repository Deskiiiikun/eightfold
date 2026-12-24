package eightfold;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.recipe.Ingredient;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The ten armour sets: a starter, one per Lord, and The Ninth's. */
public final class ArmorSets {
    public static final String[] SETS = {"silkweave", "mossfang", "skystrider", "magmaplate", "stormstride",
            "frostmonarch", "riftphantom", "sunforged", "eclipse", "hollow", "thornwarden", "shadowwrap"};
    public static final int SILKWEAVE = 0, MOSSFANG = 1, SKYSTRIDER = 2, MAGMAPLATE = 3, STORMSTRIDE = 4,
            FROSTMONARCH = 5, RIFTPHANTOM = 6, SUNFORGED = 7, ECLIPSE = 8, HOLLOW = 9,
            THORNWARDEN = 10, SHADOWWRAP = 11;
    /** Lord that must fall before the armorer sells a set; -1 is sold from the start. */
    public static final int[] UNLOCK = {-1, 0, 1, 2, 3, 4, 5, 6, 7, 8, 1, 4};
    /** Glow colour of each set, the same as in tools/content.py. */
    public static final int[] COLORS = {0x5fe8d0, 0x8be04a, 0x6cc8ff, 0xff6a2a, 0xffe14a, 0xa8e8ff,
            0xc87aff, 0xffc23a, 0xff5ac8, 0xd8d09a, 0x3ad46a, 0x8a5cff};
    private static final String[] PIECES = {"helmet", "chestplate", "leggings", "boots"};
    private static final ArmorItem.Type[] TYPES = {ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE,
            ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS};

    /** Indexed set * 4 + piece. */
    public static final List<Item> ITEMS = new ArrayList<>();

    private ArmorSets() {}

    public static class Piece extends ArmorItem {
        public final int set;

        Piece(RegistryEntry<ArmorMaterial> material, Type type, Settings settings, int set) {
            super(material, type, settings);
            this.set = set;
        }

        @Override
        public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
            tooltip.add(Text.translatable("armorset.eightfold." + SETS[set]).formatted(Formatting.GOLD));
            tooltip.add(Text.translatable("armorset.eightfold." + SETS[set] + ".two").formatted(Formatting.GRAY));
            tooltip.add(Text.translatable("armorset.eightfold." + SETS[set] + ".four").formatted(Formatting.DARK_PURPLE));
        }
    }

    public static void init() {
        for (int set = 0; set < SETS.length; set++) {
            // defence climbs from iron to beyond netherite as the Lords fall
            int tier = set == THORNWARDEN ? 3 : set == SHADOWWRAP ? 5 : Math.min(set, 8);
            int helmet = 2 + tier / 4, chest = 6 + tier / 3, legs = 5 + tier / 3, boots = 2 + tier / 4;
            RegistryEntry<ArmorMaterial> material = Registry.registerReference(Registries.ARMOR_MATERIAL,
                    Eightfold.id(SETS[set]), new ArmorMaterial(Map.of(ArmorItem.Type.HELMET, helmet,
                            ArmorItem.Type.CHESTPLATE, chest, ArmorItem.Type.LEGGINGS, legs,
                            ArmorItem.Type.BOOTS, boots, ArmorItem.Type.BODY, chest), 15,
                            SoundEvents.ITEM_ARMOR_EQUIP_CHAIN, () -> Ingredient.ofItems(ModItems.SILK_ECHO),
                            List.of(new ArmorMaterial.Layer(Eightfold.id(SETS[set]))), tier * 0.45f, tier >= 6 ? 0.1f : 0f));
            for (int piece = 0; piece < 4; piece++) {
                Item.Settings settings = new Item.Settings().maxDamage(TYPES[piece].getMaxDamage(20 + tier * 3));
                ITEMS.add(Registry.register(Registries.ITEM, Eightfold.id(SETS[set] + "_" + PIECES[piece]),
                        new Piece(material, TYPES[piece], settings, set)));
            }
        }
    }

    public static int pieces(PlayerEntity player, int set) {
        int count = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (player.getEquippedStack(slot).getItem() instanceof Piece piece && piece.set == set) count++;
        }
        return count;
    }
}
