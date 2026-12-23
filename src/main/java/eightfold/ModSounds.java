package eightfold;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

/** The ten original tracks. */
public final class ModSounds {
    public static final SoundEvent TITLE = add("music.title");
    public static final SoundEvent HAVEN = add("music.haven");
    public static final SoundEvent HALLS = add("music.halls");
    public static final SoundEvent SPIRE = add("music.spire");
    public static final SoundEvent[] BOSS = {add("music.boss1"), add("music.boss2"), add("music.boss3"), add("music.boss4")};
    public static final SoundEvent EMPRESS = add("music.empress");
    public static final SoundEvent VICTORY = add("music.victory");

    private ModSounds() {}

    private static SoundEvent add(String name) {
        Identifier id = Eightfold.id(name);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }

    public static void init() {}
}
