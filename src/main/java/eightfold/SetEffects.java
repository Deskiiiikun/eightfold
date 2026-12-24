package eightfold;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Four-piece bonuses that work over time. */
public final class SetEffects {
    private static final Map<UUID, Vec3d> LAST = new HashMap<>();
    private static final Map<UUID, Double> STRIDE = new HashMap<>();
    private static final Set<UUID> SHIELDED = new HashSet<>();

    private SetEffects() {}

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                if (!player.isAlive() || player.isSpectator()) continue;
                UUID id = player.getUuid();

                Vec3d last = LAST.put(id, player.getPos());
                if (last != null) {
                    double moved = last.distanceTo(player.getPos());
                    if (moved < 4) STRIDE.merge(id, moved, Double::sum); // ignore teleports
                }

                if (SHIELDED.contains(id) && player.getAbsorptionAmount() <= 0) {
                    SHIELDED.remove(id);
                    for (LivingEntity target : Combat.targetsAround(player, 5)) {
                        target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 6));
                    }
                }

                if (server.getTicks() % 20 == 0 && Progress.pieces(player, Progress.VENOM) >= 4) {
                    for (LivingEntity target : Combat.targetsAround(player, 4.5)) {
                        target.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 40));
                    }
                }
                if (last != null && last.squaredDistanceTo(player.getPos()) < 0.001 && server.getTicks() % 40 == 0
                        && ArmorSets.pieces(player, ArmorSets.THORNWARDEN) >= 2) {
                    player.heal(1);
                }
                if (server.getTicks() % 240 == 0 && Progress.pieces(player, Progress.FROST) >= 4) {
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 240, 1));
                    SHIELDED.add(id);
                }
                if (server.getTicks() % 40 == 0 && Combat.inOverdrive(player)
                        && Progress.pieces(player, Progress.ECLIPSE) >= 4) {
                    player.getServerWorld().spawnParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1,
                            player.getZ(), 60, 2, 0.5, 2, 0.05);
                    for (LivingEntity target : Combat.targetsAround(player, 4)) Combat.hit(player, target, 6);
                }
            }
        });
    }

    /** Storm Caller: after 10 blocks of movement the next hit chains lightning. */
    public static void onHit(ServerPlayerEntity player, LivingEntity target, float amount) {
        if (Progress.pieces(player, Progress.STORM) < 4 || STRIDE.getOrDefault(player.getUuid(), 0.0) < 10) return;
        STRIDE.put(player.getUuid(), 0.0);
        for (LivingEntity other : Combat.targetsAround(target, 5).stream().limit(4).toList()) {
            other.timeUntilRegen = 0;
            other.damage(player.getDamageSources().playerAttack(player), amount * 1.5f);
            player.getServerWorld().spawnParticles(ParticleTypes.ELECTRIC_SPARK, other.getX(), other.getBodyY(0.5),
                    other.getZ(), 20, 0.3, 0.6, 0.3, 0.1);
        }
    }

    public static void clear() {
        LAST.clear();
        STRIDE.clear();
        SHIELDED.clear();
    }
}
