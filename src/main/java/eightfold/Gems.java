package eightfold;

import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Support gems socketed into soul-weapons. They change behaviour, not just numbers. */
public final class Gems {
    public static final String[] NAMES = {"multistrike", "chain_arc", "nova_ring", "vampire_leech", "swift_cast",
            "giant_reach", "sync_surge", "fire_infusion", "frost_infusion", "storm_infusion", "venom_infusion"};

    private Gems() {}

    public static List<String> of(ItemStack weapon) {
        String text = weapon.getOrDefault(ModItems.SOCKETS, "");
        return text.isEmpty() ? new ArrayList<>() : new ArrayList<>(List.of(text.split(",")));
    }

    public static boolean has(ItemStack weapon, String gem) {
        return weapon.getItem() instanceof SoulWeaponItem && of(weapon).contains(gem);
    }

    public static int slots(ItemStack weapon) {
        int tier = SoulWeaponItem.tier(weapon);
        return tier >= 5 ? 3 : tier >= 3 ? 2 : tier >= 1 ? 1 : 0;
    }

    public static Element infusion(ItemStack weapon) {
        if (has(weapon, "fire_infusion")) return Element.FIRE;
        if (has(weapon, "frost_infusion")) return Element.FROST;
        if (has(weapon, "storm_infusion")) return Element.LIGHTNING;
        if (has(weapon, "venom_infusion")) return Element.POISON;
        return null;
    }

    /** Returns the gem that was pushed out, or null. Null result with no change means it could not be socketed. */
    public static boolean socket(ItemStack weapon, String gem, java.util.function.Consumer<String> ejected) {
        List<String> gems = of(weapon);
        int slots = slots(weapon);
        if (slots == 0 || gems.contains(gem)) return false;
        while (gems.size() >= slots) ejected.accept(gems.remove(0));
        gems.add(gem);
        weapon.set(ModItems.SOCKETS, String.join(",", gems));
        return true;
    }
}
