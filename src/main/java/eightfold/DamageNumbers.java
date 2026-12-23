package eightfold;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Sends each hit's real damage to the player who dealt it. */
public final class DamageNumbers {
    private static final Set<UUID> REACTING = new HashSet<>();
    private static final int[] COLORS = {0x7FFFE6, 0x9BE62E, 0xFF7A1A, 0x73CCFF, 0xFFEB40, 0xB45CFF};

    private DamageNumbers() {}

    public static void init() {
        PayloadTypeRegistry.playS2C().register(DamagePayload.ID, DamagePayload.CODEC);
    }

    /** The next number is a reaction: drawn larger. */
    public static void reaction(ServerPlayerEntity player) {
        REACTING.add(player.getUuid());
    }

    public static void show(ServerPlayerEntity player, LivingEntity target, float amount) {
        boolean big = REACTING.remove(player.getUuid());
        if (amount <= 0) return;
        int color = player.getMainHandStack().getItem() instanceof SoulWeaponItem weapon
                ? COLORS[weapon.element().ordinal()] : 0xFFFFFF;
        ServerPlayNetworking.send(player, new DamagePayload(target.getId(), amount, color, big));
    }
}
