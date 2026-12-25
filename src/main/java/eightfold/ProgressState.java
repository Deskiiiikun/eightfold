package eightfold;

import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.world.PersistentState;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Saved with the world: everything a player has earned. */
public class ProgressState extends PersistentState {
    public static final class Entry {
        public int level, xp;
        public int[] ranks = new int[5];
        public ItemStack[] gear = new ItemStack[6];
        /** bit per Lord defeated */
        public int defeated;
        /** bit per branch whose keystone is active (two at most) */
        public int keystones;
        public int stance, bountyProgress, echoes, heat, flawless;
        public int[] upgrades = new int[3];
        /** best kill time per Lord in seconds, 0 = never */
        public int[] best = new int[Lords.NAMES.length];
        public boolean welcomed, starter;

        Entry() {
            Arrays.fill(gear, ItemStack.EMPTY);
        }

        public boolean keystone(int branch) {
            return (keystones & 1 << branch) != 0 && ranks[branch] >= Progress.KEYSTONE_RANK;
        }

        public int lordsDown() {
            return Integer.bitCount(defeated);
        }

        /** 1 Hatchling, 2 Stalker, 3 War-Mount, 4 Sovereign */
        public int partnerStage() {
            int n = lordsDown();
            return n >= 7 ? 4 : n >= 4 ? 3 : n >= 2 ? 2 : 1;
        }
    }

    public static final PersistentState.Type<ProgressState> TYPE =
            new PersistentState.Type<>(ProgressState::new, ProgressState::read, DataFixTypes.LEVEL);

    private final Map<UUID, Entry> players = new HashMap<>();

    public Entry get(UUID id) {
        return players.computeIfAbsent(id, key -> new Entry());
    }

    private static ProgressState read(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        ProgressState state = new ProgressState();
        for (String key : nbt.getKeys()) {
            if (!nbt.getCompound(key).contains("Level")) continue;
            NbtCompound tag = nbt.getCompound(key);
            Entry entry = state.get(UUID.fromString(key));
            entry.level = tag.getInt("Level");
            entry.xp = tag.getInt("Xp");
            int[] ranks = tag.getIntArray("Ranks");
            System.arraycopy(ranks, 0, entry.ranks, 0, Math.min(ranks.length, 5));
            for (int i = 0; i < entry.gear.length; i++) {
                if (tag.contains("Art" + i)) {
                    entry.gear[i] = ItemStack.fromNbt(lookup, tag.getCompound("Art" + i)).orElse(ItemStack.EMPTY);
                }
            }
            entry.defeated = tag.getInt("Defeated");
            entry.keystones = tag.getInt("Keystones");
            entry.stance = tag.getInt("Stance");
            entry.echoes = tag.getInt("Echoes");
            entry.heat = tag.getInt("Heat");
            entry.flawless = tag.getInt("Flawless");
            int[] upgrades = tag.getIntArray("Upgrades"), best = tag.getIntArray("Best");
            System.arraycopy(upgrades, 0, entry.upgrades, 0, Math.min(upgrades.length, entry.upgrades.length));
            System.arraycopy(best, 0, entry.best, 0, Math.min(best.length, entry.best.length));
            entry.bountyProgress = tag.getInt("Bounty");
            entry.welcomed = tag.getBoolean("Welcomed");
            entry.starter = tag.getBoolean("Starter");
        }
        return state;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        players.forEach((id, entry) -> {
            NbtCompound tag = new NbtCompound();
            tag.putInt("Level", entry.level);
            tag.putInt("Xp", entry.xp);
            tag.putIntArray("Ranks", entry.ranks);
            for (int i = 0; i < entry.gear.length; i++) {
                if (!entry.gear[i].isEmpty()) tag.put("Art" + i, entry.gear[i].encode(lookup));
            }
            tag.putInt("Defeated", entry.defeated);
            tag.putInt("Keystones", entry.keystones);
            tag.putInt("Stance", entry.stance);
            tag.putInt("Echoes", entry.echoes);
            tag.putInt("Heat", entry.heat);
            tag.putInt("Flawless", entry.flawless);
            tag.putIntArray("Upgrades", entry.upgrades);
            tag.putIntArray("Best", entry.best);
            tag.putInt("Bounty", entry.bountyProgress);
            tag.putBoolean("Welcomed", entry.welcomed);
            tag.putBoolean("Starter", entry.starter);
            nbt.put(id.toString(), tag);
        });
        return nbt;
    }
}
