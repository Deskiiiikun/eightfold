package eightfold;

import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;

public enum Element {
    SILK(ParticleTypes.END_ROD), POISON(ParticleTypes.ITEM_SLIME), FIRE(ParticleTypes.FLAME),
    FROST(ParticleTypes.SNOWFLAKE), LIGHTNING(ParticleTypes.ELECTRIC_SPARK), SHADOW(ParticleTypes.WITCH);

    public final ParticleEffect particle;

    Element(ParticleEffect particle) {
        this.particle = particle;
    }

    public String key() {
        return "element.eightfold." + name().toLowerCase();
    }
}
