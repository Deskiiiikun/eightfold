package eightfold;

import net.fabricmc.api.ModInitializer;
import net.minecraft.util.Identifier;

public class Eightfold implements ModInitializer {
    public static final String ID = "eightfold";

    public static Identifier id(String path) {
        return Identifier.of(ID, path);
    }

    @Override
    public void onInitialize() {
        ModSounds.init();
        ModEntities.init();
        ModItems.init();
        Combat.init();
    }
}
