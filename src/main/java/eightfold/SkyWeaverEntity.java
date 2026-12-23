package eightfold;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class SkyWeaverEntity extends LordEntity {
    private int timer = 100;

    public SkyWeaverEntity(EntityType<? extends SkyWeaverEntity> type, World world) {
        super(type, world, BossBar.Color.BLUE);
    }

    /** Gale Push: hide behind solid blocks to avoid it. Phase 2 adds lightning on the player's spot. */
    @Override
    protected void attackTick(ServerWorld world, boolean phase2) {
        LivingEntity target = getTarget();
        if (target == null) return;
        timer--;
        if (timer > 0 && timer <= 24 && timer % 4 == 0) {
            world.spawnParticles(ParticleTypes.CLOUD, getX(), getBodyY(0.5), getZ(), 20, 2, 0.5, 2, 0.02);
        }
        if (timer == 24) {
            world.playSound(null, getX(), getY(), getZ(), SoundEvents.ENTITY_EVOKER_PREPARE_ATTACK, SoundCategory.HOSTILE, 1.5f, 1.4f);
        }
        if (timer > 0) return;
        timer = phase2 ? 90 : 140;
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (squaredDistanceTo(player) > 20 * 20 || !canSee(player)) continue;
            Vec3d away = player.getPos().subtract(getPos()).multiply(1, 0, 1).normalize().multiply(1.8);
            if (player.damage(getDamageSources().mobAttack(this), phase2 ? 9f : 6f)) {
                player.setVelocity(away.x, 0.6, away.z);
                player.velocityModified = true;
            }
            world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getBodyY(0.5), player.getZ(), 30, 0.4, 0.8, 0.4, 0.1);
        }
    }

    @Override
    protected void dropLoot(DamageSource source, boolean causedByPlayer) {
        super.dropLoot(source, causedByPlayer);
        dropStack(new ItemStack(ModItems.AWAKENING_CORE, 2));
        dropStack(new ItemStack(ModItems.SILK_ECHO, 8));
        dropStack(new ItemStack(ModItems.MAGMA_KEY));
    }
}
