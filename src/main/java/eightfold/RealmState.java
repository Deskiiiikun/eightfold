package eightfold;

import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

/** World-wide facts: where the Haven is, what has been built, trophies and unlocked shrines. */
public class RealmState extends PersistentState {
    public BlockPos haven;
    public final Set<String> built = new HashSet<>();
    public final Set<Long> shrines = new LinkedHashSet<>();
    public int trophies;
    public int halls;
    public long lastMoon = -1;

    public static final PersistentState.Type<RealmState> TYPE =
            new PersistentState.Type<>(RealmState::new, RealmState::read, DataFixTypes.LEVEL);

    public static RealmState of(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE, "eightfold_realm");
    }

    private static RealmState read(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        RealmState state = new RealmState();
        if (nbt.contains("Haven")) state.haven = BlockPos.fromLong(nbt.getLong("Haven"));
        NbtList list = nbt.getList("Built", NbtElement.STRING_TYPE);
        for (int i = 0; i < list.size(); i++) state.built.add(list.getString(i));
        for (long shrine : nbt.getLongArray("Shrines")) state.shrines.add(shrine);
        state.trophies = nbt.getInt("Trophies");
        state.halls = nbt.getInt("Halls");
        state.lastMoon = nbt.getLong("LastMoon");
        return state;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        if (haven != null) nbt.putLong("Haven", haven.asLong());
        NbtList list = new NbtList();
        built.forEach(s -> list.add(NbtString.of(s)));
        nbt.put("Built", list);
        nbt.putLongArray("Shrines", shrines.stream().mapToLong(Long::longValue).toArray());
        nbt.putInt("Trophies", trophies);
        nbt.putInt("Halls", halls);
        nbt.putLong("LastMoon", lastMoon);
        return nbt;
    }
}
