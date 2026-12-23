package eightfold;

import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.world.PersistentState;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Saved with the world: level, experience, skill ranks and equipped artifacts per player. */
public class ProgressState extends PersistentState {
    public static final class Entry {
        public int level;
        public int xp;
        public int[] ranks = new int[5];
        public String[] gear = {"", "", "", ""};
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
            for (int i = 0; i < 4; i++) entry.gear[i] = tag.getString("Gear" + i);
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
            for (int i = 0; i < 4; i++) tag.putString("Gear" + i, entry.gear[i]);
            nbt.put(id.toString(), tag);
        });
        return nbt;
    }
}
