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

public class VolcanoCrusherEntity extends LordEntity {
    private int timer = 80;
    private int charging;
    private Vec3d direction = Vec3d.ZERO;

    public VolcanoCrusherEntity(EntityType<? extends VolcanoCrusherEntity> type, World world) {
        super(type, world, BossBar.Color.RED);
    }

    @Override
    protected void interrupt() {
        charging = 0;
    }

    /** Molten Charge: dodge sideways so it slams into a wall, which staggers it. */
    @Override
    protected void attackTick(ServerWorld world, boolean phase2) {
        LivingEntity target = getTarget();
        if (charging > 0) {
            charging--;
            setVelocity(direction.x, getVelocity().y, direction.z);
            world.spawnParticles(ParticleTypes.FLAME, getX(), getY() + 0.5, getZ(), 12, 1, 0.3, 1, 0.02);
            for (ServerPlayerEntity player : world.getPlayers()) {
                if (getBoundingBox().expand(0.3).intersects(player.getBoundingBox())
                        && player.damage(getDamageSources().mobAttack(this), 12f)) {
                    player.setOnFireFor(4);
                }
            }
            if (horizontalCollision && charging < 18) {
                addStagger(100);
                world.spawnParticles(ParticleTypes.EXPLOSION, getX(), getBodyY(0.5), getZ(), 6, 1, 0.5, 1, 0);
            }
            return;
        }
        if (target == null) return;
        timer--;
        if (timer <= 24 && timer > 0) {
            getNavigation().stop();
            lookAtEntity(target, 30, 30);
            Vec3d aim = target.getPos().subtract(getPos()).multiply(1, 0, 1).normalize();
            for (int i = 2; i < 14; i++) {
                world.spawnParticles(ParticleTypes.SMALL_FLAME, getX() + aim.x * i, getY() + 0.2, getZ() + aim.z * i, 1, 0, 0, 0, 0);
            }
            if (timer == 8) direction = aim.multiply(0.95); // aim locks shortly before the charge
        }
        if (timer <= 0) {
            timer = phase2 ? 80 : 130;
            charging = 22;
            world.playSound(null, getX(), getY(), getZ(), SoundEvents.ENTITY_RAVAGER_ROAR, SoundCategory.HOSTILE, 2f, 0.7f);
        }
    }

    @Override
    protected void dropLoot(DamageSource source, boolean causedByPlayer) {
        super.dropLoot(source, causedByPlayer);
        dropStack(new ItemStack(ModItems.AWAKENING_CORE, 2));
        dropStack(new ItemStack(ModItems.SILK_ECHO, 8));
        dropStack(new ItemStack(ModItems.STORM_KEY));
    }
}
