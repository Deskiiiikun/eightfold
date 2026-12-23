package eightfold;

import net.minecraft.text.Text;

/** Every number that gear, trims and skills can change. Percent stats are whole percents. */
public enum Stat {
    CRIT(true), CRIT_DMG(true), HEAL(true), ELEMENT(true), ATTACK(true), HEALTH(false), TOUGHNESS(false),
    DODGE(true), PARTNER(true), SYNC(true), MASTERY(true), ATK_SPEED(true), SPEED(true), REDUCTION(true), XP(true),
    COOLDOWN(true);

    public final boolean percent;

    Stat(boolean percent) {
        this.percent = percent;
    }

    public Text line(float value) {
        String number = (value >= 0 ? "+" : "") + (Math.round(value * 10) / 10f) + (percent ? "%" : "");
        return Text.literal(number + " ").append(Text.translatable("stat.eightfold." + name().toLowerCase()));
    }
}
