package eightfold;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.random.Random;

import java.util.ArrayList;
import java.util.List;

/** Loot rarity for weapons, armour and artifacts, plus artifact main stats and substats. */
public final class Rarity {
    public static final String[] NAMES = {"common", "uncommon", "rare", "epic", "mythic"};
    private static final Formatting[] COLORS = {Formatting.WHITE, Formatting.GREEN, Formatting.BLUE,
            Formatting.LIGHT_PURPLE, Formatting.GOLD};
    private static final Stat[][] MAINS = {{Stat.CRIT, Stat.CRIT_DMG, Stat.HEAL}, {Stat.ELEMENT, Stat.ATTACK},
            {Stat.HEALTH, Stat.TOUGHNESS, Stat.DODGE}, {Stat.PARTNER, Stat.SYNC, Stat.MASTERY}};
    private static final Stat[] SUBS = {Stat.CRIT, Stat.CRIT_DMG, Stat.ATK_SPEED, Stat.HEALTH, Stat.SPEED,
            Stat.PARTNER, Stat.MASTERY};

    private Rarity() {}

    public static int of(ItemStack stack) {
        return Math.max(0, Math.min(4, stack.getOrDefault(ModItems.RARITY, 0)));
    }

    public static boolean applies(ItemStack stack) {
        return stack.getItem() instanceof SoulWeaponItem || stack.getItem() instanceof ArtifactItem
                || stack.getItem() instanceof ArmorItem;
    }

    /** bonus raises the floor: 3 means Epic or better. */
    public static ItemStack roll(ItemStack stack, Random random, int bonus) {
        if (!applies(stack)) return stack;
        int r = random.nextInt(100);
        int rarity = Math.max(bonus, r < 45 ? 0 : r < 72 ? 1 : r < 88 ? 2 : r < 97 ? 3 : 4);
        stack.set(ModItems.RARITY, rarity);
        stack.set(DataComponentTypes.RARITY, switch (rarity) {
            case 1 -> net.minecraft.util.Rarity.UNCOMMON;
            case 2 -> net.minecraft.util.Rarity.RARE;
            case 3, 4 -> net.minecraft.util.Rarity.EPIC;
            default -> net.minecraft.util.Rarity.COMMON;
        });
        if (stack.getItem() instanceof ArtifactItem artifact && !stack.contains(ModItems.STATS)) rollStats(stack, artifact, random);
        return stack;
    }

    public static void rollStats(ItemStack stack, ArtifactItem artifact, Random random) {
        Stat[] mains = MAINS[artifact.slot];
        Stat main = mains[random.nextInt(mains.length)];
        StringBuilder text = new StringBuilder(main.name());
        List<Stat> pool = new ArrayList<>(List.of(SUBS));
        pool.remove(main);
        int count = 2 + of(stack) / 2;
        for (int i = 0; i < count; i++) {
            Stat sub = pool.remove(random.nextInt(pool.size()));
            text.append(';').append(sub.name()).append('=').append(value(sub, random));
        }
        stack.set(ModItems.STATS, text.toString());
    }

    private static int value(Stat stat, Random random) {
        return switch (stat) {
            case HEALTH -> 1 + random.nextInt(3);
            case CRIT, SPEED, ATK_SPEED -> 3 + random.nextInt(4);
            default -> 5 + random.nextInt(8);
        };
    }

    public static float mainValue(Stat main, int level) {
        return switch (main) {
            case CRIT -> 8 + level;
            case CRIT_DMG -> 16 + level * 2;
            case HEALTH -> 4 + level * 0.5f;
            case TOUGHNESS -> 2 + level * 0.35f;
            case DODGE -> 8 + level;
            default -> 10 + level * 1.5f;
        };
    }

    /** Upgrading an artifact: every fourth level also boosts one substat. */
    public static void upgrade(ItemStack stack, Random random) {
        int level = stack.getOrDefault(ModItems.LEVEL, 0) + 1;
        stack.set(ModItems.LEVEL, level);
        String stats = stack.getOrDefault(ModItems.STATS, "");
        String[] parts = stats.split(";");
        if (level % 4 == 0 && parts.length > 1) {
            int i = 1 + random.nextInt(parts.length - 1);
            String[] pair = parts[i].split("=");
            parts[i] = pair[0] + "=" + (Integer.parseInt(pair[1]) + Math.max(1, value(Stat.valueOf(pair[0]), random) / 2));
            stack.set(ModItems.STATS, String.join(";", parts));
        }
    }

    public static void tooltip(ItemStack stack, List<Text> lines) {
        if (stack.contains(ModItems.RARITY)) {
            int r = of(stack);
            lines.add(Text.translatable("rarity.eightfold." + NAMES[r]).formatted(COLORS[r], Formatting.BOLD));
            if (r > 0 && !(stack.getItem() instanceof ArtifactItem)) {
                lines.add(Stat.ATTACK.line(r * 3).copy().formatted(Formatting.GRAY));
                lines.add(Stat.CRIT.line(r * 2.5f).copy().formatted(Formatting.GRAY));
            }
        }
        if (stack.getItem() instanceof ArtifactItem && stack.contains(ModItems.STATS)) {
            String[] parts = stack.get(ModItems.STATS).split(";");
            int level = stack.getOrDefault(ModItems.LEVEL, 0);
            Stat main = Stat.valueOf(parts[0]);
            lines.add(Text.literal("+" + level + "  ").append(main.line(mainValue(main, level))).formatted(Formatting.YELLOW));
            for (int i = 1; i < parts.length; i++) {
                String[] pair = parts[i].split("=");
                lines.add(Stat.valueOf(pair[0]).line(Integer.parseInt(pair[1])).copy().formatted(Formatting.GRAY));
            }
            int corrupt = stack.getOrDefault(ModItems.CORRUPT, 0);
            if (corrupt > 0) lines.add(Text.translatable("corrupt.eightfold." + corrupt).formatted(Formatting.DARK_RED));
        }
    }
}
