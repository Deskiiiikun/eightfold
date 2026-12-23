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

public class FrostQueenEntity extends LordEntity {
    private int timer = 80;
    private int nova;
    private Vec3d centre = Vec3d.ZERO;
    private Vec3d aim = Vec3d.ZERO;
    private int charge;
    private int chargeTimer = 160;

    public FrostQueenEntity(EntityType<? extends FrostQueenEntity> type, World world) {
        super(type, world, BossBar.Color.BLUE);
    }

    @Override
    protected void interrupt() {
        nova = 0;
    }

    /** Frost Nova: get 10 blocks away before it bursts. Phase 2 freezes anyone far outside the safe ring. */
    @Override
    protected void attackTick(ServerWorld world, boolean phase2) {
        if (nova > 0) {
            nova--;
            getNavigation().stop();
            if (nova % 5 == 0) {
                circle(world, centre, 10, ParticleTypes.SNOWFLAKE);
                circle(world, centre, 10 * (1 - nova / 40.0), ParticleTypes.END_ROD);
                if (phase2) circle(world, centre, 16, ParticleTypes.CLOUD);
            }
            if (nova == 0) {
                for (ServerPlayerEntity player : world.getPlayers()) {
                    double d = flatDistance(player.getPos(), centre);
                    // phase 2 leaves a safe band between 10 and 16 blocks
                    if ((d < 10 || (phase2 && d > 16 && d < 40)) && hurt(player, 12)) {
                        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 2));
                    }
                }
                cue(world, SoundEvents.BLOCK_GLASS_BREAK, 0.6f);
            }
            return;
        }
        if (charge > 0) {
            charge--;
            if (charge >= 24) { // aiming
                getNavigation().stop();
                LivingEntity target = getTarget();
                if (target != null) aim = target.getPos().subtract(getPos()).multiply(1, 0, 1).normalize();
                for (int i = 2; i < 14; i++) {
                    world.spawnParticles(ParticleTypes.SNOWFLAKE, getX() + aim.x * i, getY() + 0.3, getZ() + aim.z * i, 1, 0, 0, 0, 0);
                }
            } else {
                setVelocity(aim.x, getVelocity().y, aim.z);
                for (ServerPlayerEntity player : world.getPlayers()) {
                    if (getBoundingBox().expand(0.3).intersects(player.getBoundingBox())) hurt(player, 12);
                }
                if (horizontalCollision && charge < 20) {
                    charge = 0;
                    addStagger(100);
                    cue(world, SoundEvents.BLOCK_GLASS_BREAK, 0.5f);
                }
            }
            return;
        }
        if (getTarget() != null && --chargeTimer <= 0) {
            chargeTimer = 220;
            charge = 46;
            cue(world, SoundEvents.ENTITY_RAVAGER_ROAR, 1.3f);
            return;
        }
        if (getTarget() != null && --timer <= 0) {
            timer = phase2 ? 100 : 150;
            nova = 40;
            centre = getPos();
            cue(world, SoundEvents.ENTITY_EVOKER_PREPARE_ATTACK, 0.7f);
        }
    }

    @Override
    protected void dropLoot(DamageSource source, boolean causedByPlayer) {
        super.dropLoot(source, causedByPlayer);
        dropStack(new ItemStack(ModItems.AWAKENING_CORE, 2));
        dropStack(new ItemStack(ModItems.SILK_ECHO, 8));
        dropStack(new ItemStack(ModItems.RIFT_KEY));
    }
}
