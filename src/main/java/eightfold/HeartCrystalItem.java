package eightfold;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** Permanently adds one heart, up to ten bonus hearts. */
public class HeartCrystalItem extends Item {
    private static final Identifier BONUS = Eightfold.id("heart_crystals");
    private static final double MAX_BONUS = 20;

    public HeartCrystalItem(Settings settings) {
        super(settings);
    }

    private static double bonus(PlayerEntity player) {
        EntityAttributeInstance health = player.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        EntityAttributeModifier modifier = health == null ? null : health.getModifier(BONUS);
        return modifier == null ? 0 : modifier.value();
    }

    private static void apply(PlayerEntity player, double value) {
        EntityAttributeInstance health = player.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (health == null || value <= 0) return;
        health.removeModifier(BONUS);
        health.addPersistentModifier(new EntityAttributeModifier(BONUS, value, EntityAttributeModifier.Operation.ADD_VALUE));
    }

    /** Attributes are rebuilt on respawn, so carry the bonus over. */
    public static void init() {
        ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> {
            apply(newPlayer, bonus(oldPlayer));
            if (!alive) newPlayer.setHealth(newPlayer.getMaxHealth());
        });
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (bonus(user) >= MAX_BONUS) return TypedActionResult.fail(stack);
        if (!world.isClient) {
            apply(user, bonus(user) + 2);
            user.heal(2);
            stack.decrementUnlessCreative(1, user);
            world.playSound(null, user.getX(), user.getY(), user.getZ(),
                    SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1f, 1.3f);
            user.sendMessage(Text.translatable("message.eightfold.heart", (int) (bonus(user) / 2)), true);
        }
        return TypedActionResult.success(stack, world.isClient);
    }
}
