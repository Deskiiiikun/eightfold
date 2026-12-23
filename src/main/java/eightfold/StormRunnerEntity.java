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
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class StormRunnerEntity extends LordEntity {
    private int timer = 60;
    private int charging;
    private int strike;
    private Vec3d direction = Vec3d.ZERO;
    private Vec3d mark = Vec3d.ZERO;

    public StormRunnerEntity(EntityType<? extends StormRunnerEntity> type, World world) {
        super(type, world, BossBar.Color.YELLOW);
    }

    @Override
    protected void interrupt() {
        charging = 0;
        strike = 0;
    }

    /** Straight thunder charges (a wall staggers it). Phase 2 also calls marked lightning. */
    @Override
    protected void attackTick(ServerWorld world, boolean phase2) {
        LivingEntity target = getTarget();
        if (phase2 && target != null) pylons(world);
        if (strike > 0) {
            strike--;
            if (strike % 4 == 0) circle(world, mark, 2.5, ParticleTypes.ELECTRIC_SPARK);
            if (strike == 0) {
                world.spawnParticles(ParticleTypes.FLASH, mark.x, mark.y + 1, mark.z, 1, 0, 0, 0, 0);
                for (ServerPlayerEntity player : world.getPlayers()) {
                    if (flatDistance(player.getPos(), mark) <= 2.5 && Math.abs(player.getY() - mark.y) < 4) hurt(player, 10);
                }
            }
        }
        if (charging > 0) {
            charging--;
            setVelocity(direction.x, getVelocity().y, direction.z);
            world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 0.6, getZ(), 14, 1, 0.3, 1, 0.1);
            for (ServerPlayerEntity player : world.getPlayers()) {
                if (getBoundingBox().expand(0.3).intersects(player.getBoundingBox())) hurt(player, 11);
            }
            if (horizontalCollision && charging < 12) addStagger(60);
            return;
        }
        if (target == null) return;
        timer--;
        if (timer > 0 && timer <= 24) {
            getNavigation().stop();
            Vec3d aim = target.getPos().subtract(getPos()).multiply(1, 0, 1).normalize();
            for (int i = 2; i < 16; i++) {
                world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, getX() + aim.x * i, getY() + 0.2, getZ() + aim.z * i, 1, 0, 0, 0, 0);
            }
            if (timer == 8) direction = aim.multiply(1.25);
        }
        if (timer <= 0) {
            timer = phase2 ? 60 : 100;
            charging = 16;
            cue(world, SoundEvents.ENTITY_RAVAGER_ROAR, 1.5f);
            if (phase2) {
                mark = target.getPos();
                strike = 24;
            }
        }
    }

    private final java.util.List<net.minecraft.util.math.BlockPos> pylons = new java.util.ArrayList<>();
    private int pylonTimer = 60;

    /** Overcharged pylons: break all four within 12 seconds or he drinks their charge. */
    private void pylons(ServerWorld world) {
        var rod = net.minecraft.block.Blocks.LIGHTNING_ROD;
        if (pylons.isEmpty()) {
            if (--pylonTimer > 0) return;
            for (int[] d : new int[][]{{7, 0}, {-7, 0}, {0, 7}, {0, -7}}) {
                var pos = getBlockPos().add(d[0], 0, d[1]);
                if (world.getBlockState(pos).isAir()) {
                    world.setBlockState(pos, rod.getDefaultState());
                    pylons.add(pos);
                }
            }
            pylonTimer = 240;
            return;
        }
        pylons.removeIf(p -> !world.getBlockState(p).isOf(rod));
        for (var p : pylons) {
            if (age % 5 == 0) world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, p.getX() + 0.5, p.getY() + 1, p.getZ() + 0.5, 6, 0.2, 0.3, 0.2, 0.1);
        }
        if (pylons.isEmpty()) {
            addStagger(100);
            pylonTimer = 300;
        } else if (--pylonTimer <= 0) {
            heal(15f * pylons.size());
            pylons.forEach(p -> world.removeBlock(p, false));
            pylons.clear();
            pylonTimer = 300;
        }
    }

    @Override
    public void onDeath(DamageSource source) {
        if (getWorld() instanceof ServerWorld world) pylons.forEach(p -> world.removeBlock(p, false));
        pylons.clear();
        super.onDeath(source);
    }

    @Override
    protected void dropLoot(DamageSource source, boolean causedByPlayer) {
        super.dropLoot(source, causedByPlayer);
        dropStack(new ItemStack(ModItems.AWAKENING_CORE, 2));
        dropStack(new ItemStack(ModItems.SILK_ECHO, 8));
        dropStack(new ItemStack(ModItems.FROST_KEY));
    }
}
