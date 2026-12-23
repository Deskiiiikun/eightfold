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

public class HollowScorpionEntity extends LordEntity {
    private int timer = 60;

    public HollowScorpionEntity(EntityType<? extends HollowScorpionEntity> type, World world) {
        super(type, world, BossBar.Color.WHITE);
    }

    @Override
    protected void interrupt() {
        setNoGravity(false); // staggered: it crashes to the ground
    }

    /** Hovers overhead. Ranged skills and air hits build stagger until it crash-lands. */
    @Override
    public boolean damage(DamageSource source, float amount) {
        boolean hit = super.damage(source, amount);
        if (hit && hasNoGravity() && source.getAttacker() instanceof ServerPlayerEntity) addStagger(8);
        return hit;
    }

    @Override
    protected void attackTick(ServerWorld world, boolean phase2) {
        LivingEntity target = getTarget();
        if (target == null) {
            setNoGravity(false);
            return;
        }
        setNoGravity(true);
        Vec3d to = target.getPos().add(0, 4, 0).subtract(getPos());
        Vec3d move = to.length() > 1 ? to.normalize().multiply(0.18) : Vec3d.ZERO;
        setVelocity(move);
        fallDistance = 0;
        if (--timer <= 24 && timer > 0 && timer % 4 == 0) {
            circle(world, target.getPos(), 2, ParticleTypes.SOUL_FIRE_FLAME);
        }
        if (timer <= 0) {
            timer = phase2 ? 50 : 80;
            for (ServerPlayerEntity player : world.getPlayers()) {
                if (flatDistance(player.getPos(), getPos()) < 5 && squaredDistanceTo(player) < 100 && hurt(player, 9)) {
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 60));
                }
            }
            cue(world, SoundEvents.ENTITY_WITHER_SHOOT, 0.8f);
        }
    }

    @Override
    protected void dropLoot(DamageSource source, boolean causedByPlayer) {
        super.dropLoot(source, causedByPlayer);
        dropStack(new ItemStack(ModItems.AWAKENING_CORE, 2));
        dropStack(new ItemStack(ModItems.SILK_ECHO, 8));
    }
}
