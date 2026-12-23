package eightfold;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.trim.ArmorTrim;
import net.minecraft.item.trim.ArmorTrimMaterials;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** One place that adds up artifacts, armour, trims, rarity, the skill tree, keystones and boons. */
public final class Stats {
    private final Map<Stat, Float> values = new EnumMap<>(Stat.class);

    public float get(Stat stat) {
        return values.getOrDefault(stat, 0f);
    }

    private void add(Stat stat, float amount) {
        values.merge(stat, amount, Float::sum);
    }

    public static Stats of(ServerPlayerEntity player) {
        Stats s = new Stats();
        ProgressState.Entry entry = Progress.of(player);
        s.add(Stat.CRIT, 10);
        s.add(Stat.CRIT_DMG, 50);

        for (ItemStack artifact : entry.gear) {
            if (artifact.isEmpty() || !artifact.contains(ModItems.STATS)) continue;
            String[] parts = artifact.get(ModItems.STATS).split(";");
            Stat main = Stat.valueOf(parts[0]);
            s.add(main, Rarity.mainValue(main, artifact.getOrDefault(ModItems.LEVEL, 0)));
            for (int i = 1; i < parts.length; i++) {
                String[] pair = parts[i].split("=");
                s.add(Stat.valueOf(pair[0]), Integer.parseInt(pair[1]));
            }
            switch (artifact.getOrDefault(ModItems.CORRUPT, 0)) {
                case 1 -> s.add(Stat.COOLDOWN, 40);
                case 2 -> s.add(Stat.CRIT_DMG, 45);
                case 3 -> s.add(Stat.MASTERY, 60);
                default -> { }
            }
        }

        // rarity on the held weapon and worn armour
        ItemStack held = player.getMainHandStack();
        if (held.getItem() instanceof SoulWeaponItem) {
            s.add(Stat.ATTACK, Rarity.of(held) * 3);
            s.add(Stat.CRIT, Rarity.of(held) * 2.5f);
        }
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack armor = player.getEquippedStack(slot);
            if (armor.isEmpty()) continue;
            s.add(Stat.ATTACK, Rarity.of(armor));
            s.add(Stat.HEALTH, Rarity.of(armor) * 0.5f);
            ArmorTrim trim = armor.get(DataComponentTypes.TRIM);
            if (trim == null) continue;
            var material = trim.getMaterial();
            if (material.matchesKey(ArmorTrimMaterials.QUARTZ)) s.add(Stat.XP, 10);
            else if (material.matchesKey(ArmorTrimMaterials.GOLD)) s.add(Stat.SYNC, 10);
            else if (material.matchesKey(ArmorTrimMaterials.DIAMOND)) s.add(Stat.REDUCTION, 4);
            else if (material.matchesKey(ArmorTrimMaterials.AMETHYST)) s.add(Stat.MASTERY, 8);
            else if (material.matchesKey(ArmorTrimMaterials.REDSTONE)) s.add(Stat.SPEED, 5);
            else if (material.matchesKey(ArmorTrimMaterials.EMERALD)) s.add(Stat.HEALTH, 2);
            else if (material.matchesKey(ArmorTrimMaterials.NETHERITE)) s.add(Stat.ATTACK, 4);
            else if (material.matchesKey(ArmorTrimMaterials.LAPIS)) s.add(Stat.COOLDOWN, 4);
            else if (material.matchesKey(ArmorTrimMaterials.COPPER)) s.add(Stat.PARTNER, 6);
            else if (material.matchesKey(ArmorTrimMaterials.IRON)) s.add(Stat.TOUGHNESS, 1);
        }

        // armour sets
        if (ArmorSets.pieces(player, ArmorSets.SILKWEAVE) >= 2) s.add(Stat.XP, 10);
        if (ArmorSets.pieces(player, ArmorSets.SILKWEAVE) >= 4) s.add(Stat.DODGE, 20);
        if (ArmorSets.pieces(player, ArmorSets.SKYSTRIDER) >= 2 && !player.isOnGround()) s.add(Stat.ATTACK, 30);
        if (ArmorSets.pieces(player, ArmorSets.STORMSTRIDE) >= 2) s.add(Stat.SPEED, 12);
        if (ArmorSets.pieces(player, ArmorSets.FROSTMONARCH) >= 2) s.add(Stat.HEALTH, 4);
        if (ArmorSets.pieces(player, ArmorSets.RIFTPHANTOM) >= 2) s.add(Stat.CRIT, 10);
        if (ArmorSets.pieces(player, ArmorSets.SUNFORGED) >= 2) s.add(Stat.MASTERY, 20);
        if (ArmorSets.pieces(player, ArmorSets.ECLIPSE) >= 2) s.add(Stat.ELEMENT, 15);
        if (ArmorSets.pieces(player, ArmorSets.ECLIPSE) >= 4) s.add(Stat.SYNC, 50);
        if (ArmorSets.pieces(player, ArmorSets.HOLLOW) >= 2) s.add(Stat.CRIT_DMG, 20);

        // the five branches
        s.add(Stat.ATTACK, entry.ranks[Progress.VANGUARD] * 2);
        s.add(Stat.MASTERY, entry.ranks[Progress.ARCANIST] * 3);
        s.add(Stat.COOLDOWN, entry.ranks[Progress.ARCANIST]);
        s.add(Stat.DODGE, entry.ranks[Progress.ACROBAT] * 1.5f);
        s.add(Stat.SPEED, entry.ranks[Progress.ACROBAT] * 0.5f);
        s.add(Stat.PARTNER, entry.ranks[Progress.SYMBIOSIS] * 4);
        s.add(Stat.SYNC, entry.ranks[Progress.SYMBIOSIS] * 2);
        s.add(Stat.HEALTH, entry.ranks[Progress.BASTION] / 2);
        s.add(Stat.REDUCTION, entry.ranks[Progress.BASTION] * 0.5f);

        if (entry.keystone(Progress.VANGUARD) && !hasPartnerOut(player)) { // Solo Wolf
            s.add(Stat.ATTACK, 35);
            s.add(Stat.HEALTH, 6);
            s.add(Stat.SPEED, 10);
        }
        if (entry.keystone(Progress.ARCANIST)) s.add(Stat.MASTERY, 85); // Elemental Chaos

        if (Halls.boon(player, "iron_web")) s.add(Stat.REDUCTION, 20);
        if (Halls.boon(player, "swift_thread")) s.add(Stat.DODGE, 30);
        if (Halls.boon(player, "sky_executioner") && !player.isOnGround()) s.add(Stat.ATTACK, 50);
        return s;
    }

    private static boolean hasPartnerOut(ServerPlayerEntity player) {
        return !player.getServerWorld().getEntitiesByType(ModEntities.SPIDER_PARTNER,
                e -> player.getUuid().equals(e.getOwnerUuid())).isEmpty();
    }

    /** The summary shown beside the inventory. */
    public List<Text> lines() {
        List<Text> lines = new ArrayList<>();
        for (Stat stat : new Stat[]{Stat.ATTACK, Stat.CRIT, Stat.CRIT_DMG, Stat.MASTERY, Stat.PARTNER, Stat.HEALTH,
                Stat.COOLDOWN, Stat.DODGE, Stat.REDUCTION}) {
            lines.add(stat.line(get(stat)));
        }
        return lines;
    }
}
