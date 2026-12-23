package eightfold;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;

/** The second shadow dagger, and particle auras for evolved or enchanted items in hand. */
public final class HandEffects {
    private HandEffects() {}

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                twinDagger(player);
                if (server.getTicks() % 6 == 0 && !player.isSpectator() && !player.isInvisible()) aura(player);
            }
        });
    }

    /** While the daggers are in the main hand and the offhand is free, show the second blade there. */
    private static void twinDagger(ServerPlayerEntity player) {
        ItemStack main = player.getMainHandStack();
        ItemStack off = player.getOffHandStack();
        boolean wielding = main.isOf(ModItems.SHADOW_DAGGERS);
        if (wielding && (off.isEmpty() || off.isOf(ModItems.OFFHAND_DAGGER))) {
            int tier = SoulWeaponItem.tier(main);
            if (off.isEmpty() || SoulWeaponItem.tier(off) != tier) {
                ItemStack twin = new ItemStack(ModItems.OFFHAND_DAGGER);
                twin.set(ModItems.TIER, tier);
                player.getInventory().offHand.set(0, twin);
            }
        } else if (off.isOf(ModItems.OFFHAND_DAGGER)) {
            player.getInventory().offHand.set(0, ItemStack.EMPTY);
        }
        // the twin must never exist anywhere else
        for (int i = 0; i < player.getInventory().main.size(); i++) {
            if (player.getInventory().main.get(i).isOf(ModItems.OFFHAND_DAGGER)) {
                player.getInventory().main.set(i, ItemStack.EMPTY);
            }
        }
    }

    private static void aura(ServerPlayerEntity player) {
        ItemStack stack = player.getMainHandStack();
        if (stack.isEmpty()) return;
        // roughly where the right hand is
        double yaw = Math.toRadians(player.bodyYaw);
        Vec3d hand = player.getPos().add(-Math.cos(yaw) * 0.4 - Math.sin(yaw) * 0.45, 1.0,
                -Math.sin(yaw) * 0.4 + Math.cos(yaw) * 0.45);
        if (stack.getItem() instanceof SoulWeaponItem weapon && SoulWeaponItem.tier(stack) >= 3) {
            spawn(player, Fx.dust(weapon.element(), 0.6f), hand, SoulWeaponItem.tier(stack) - 2);
        }
        for (RegistryEntry<Enchantment> enchantment : stack.getEnchantments().getEnchantments()) {
            ParticleEffect effect = enchantment.matchesKey(Enchantments.FIRE_ASPECT) || enchantment.matchesKey(Enchantments.FLAME)
                    ? ParticleTypes.SMALL_FLAME
                    : enchantment.matchesKey(Enchantments.SHARPNESS) || enchantment.matchesKey(Enchantments.POWER)
                    ? ParticleTypes.CRIT
                    : enchantment.matchesKey(Enchantments.KNOCKBACK) || enchantment.matchesKey(Enchantments.PUNCH)
                    ? ParticleTypes.CLOUD
                    : enchantment.matchesKey(Enchantments.LOOTING) || enchantment.matchesKey(Enchantments.FORTUNE)
                    ? ParticleTypes.WAX_ON
                    : enchantment.matchesKey(Enchantments.SMITE) ? ParticleTypes.END_ROD
                    : ParticleTypes.ENCHANT;
            spawn(player, effect, hand, 1);
        }
    }

    private static void spawn(ServerPlayerEntity player, ParticleEffect effect, Vec3d at, int count) {
        player.getServerWorld().spawnParticles(effect, at.x, at.y, at.z, count, 0.15, 0.25, 0.15, 0.005);
    }
}
