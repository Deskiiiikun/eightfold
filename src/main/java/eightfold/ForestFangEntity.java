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

public class ForestFangEntity extends LordEntity {
    private static final int TELEGRAPH = 24; // 1.2s
    private static final double RADIUS = 6;
    private int attackTimer = 100;
    private int telegraph;
    private double ringX, ringY, ringZ, gapAngle;

    public ForestFangEntity(EntityType<? extends ForestFangEntity> type, World world) {
        super(type, world, BossBar.Color.GREEN);
    }

    @Override
    protected void interrupt() {
        telegraph = 0;
    }

    @Override
    protected void attackTick(ServerWorld world, boolean phase2) {
        LivingEntity target = getTarget();

        if (telegraph > 0) {
            telegraph--;
            if (telegraph % 4 == 0) drawRing(world);
            if (telegraph == 0) erupt(world);
            return;
        }
        if (target != null && --attackTimer <= 0) {
            attackTimer = phase2 ? 100 : 160;
            telegraph = TELEGRAPH;
            ringX = target.getX();
            ringY = target.getY();
            ringZ = target.getZ();
            gapAngle = random.nextDouble() * Math.PI * 2;
            world.playSound(null, ringX, ringY, ringZ, SoundEvents.ENTITY_EVOKER_PREPARE_ATTACK, SoundCategory.HOSTILE, 1.5f, 1f);
        }
    }

    private boolean inGap(double angle) {
        double diff = Math.atan2(Math.sin(angle - gapAngle), Math.cos(angle - gapAngle));
        return Math.abs(diff) < 0.55;
    }

    private void drawRing(ServerWorld world) {
        for (int i = 0; i < 48; i++) {
            double a = Math.PI * 2 * i / 48;
            if (inGap(a)) continue;
            world.spawnParticles(ParticleTypes.HAPPY_VILLAGER, ringX + Math.cos(a) * RADIUS, ringY + 0.2,
                    ringZ + Math.sin(a) * RADIUS, 1, 0, 0, 0, 0);
        }
    }

    /** Anyone still inside the circle, or crossing its edge outside the gap, is hurt. */
    private void erupt(ServerWorld world) {
        for (ServerPlayerEntity player : world.getPlayers()) {
            double dx = player.getX() - ringX;
            double dz = player.getZ() - ringZ;
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d > RADIUS + 0.5 || Math.abs(player.getY() - ringY) > 3) continue;
            if (d > RADIUS - 1 && inGap(Math.atan2(dz, dx))) continue;
            if (player.damage(getDamageSources().mobAttack(this), 10f)) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 80));
            }
        }
        for (int i = 0; i < 60; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            double d = Math.sqrt(random.nextDouble()) * RADIUS;
            world.spawnParticles(ParticleTypes.ITEM_SLIME, ringX + Math.cos(a) * d, ringY + 0.3, ringZ + Math.sin(a) * d, 4, 0.1, 0.4, 0.1, 0.1);
        }
        world.playSound(null, ringX, ringY, ringZ, SoundEvents.BLOCK_GRASS_BREAK, SoundCategory.HOSTILE, 2f, 0.5f);
    }

    @Override
    protected void dropLoot(DamageSource source, boolean causedByPlayer) {
        super.dropLoot(source, causedByPlayer);
        dropStack(new ItemStack(ModItems.AWAKENING_CORE, 2));
        dropStack(new ItemStack(ModItems.SILK_ECHO, 8));
        dropStack(new ItemStack(ModItems.SKY_KEY));
    }
}
