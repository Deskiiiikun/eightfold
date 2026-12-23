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

public class RiftHunterEntity extends LordEntity {
    private int timer = 80;
    private int rune;
    private Vec3d mark = Vec3d.ZERO;

    public RiftHunterEntity(EntityType<? extends RiftHunterEntity> type, World world) {
        super(type, world, BossBar.Color.PURPLE);
    }

    @Override
    protected void interrupt() {
        rune = 0;
    }

    /** Appears behind you and leaves a Void Rune where it was. Run onto the rune to break its shield. */
    @Override
    protected void attackTick(ServerWorld world, boolean phase2) {
        LivingEntity target = getTarget();
        if (rune > 0) {
            rune--;
            if (rune % 4 == 0) circle(world, mark, 1.5, ParticleTypes.WITCH);
            world.spawnParticles(ParticleTypes.REVERSE_PORTAL, mark.x, mark.y + 1, mark.z, 4, 0.2, 0.8, 0.2, 0.02);
            for (ServerPlayerEntity player : world.getPlayers()) {
                if (!player.isSpectator() && player.getPos().distanceTo(mark) < 1.8) {
                    rune = 0;
                    addStagger(100);
                    return;
                }
            }
            if (rune == 0) {
                for (ServerPlayerEntity player : world.getPlayers()) {
                    if (squaredDistanceTo(player) < 24 * 24) hurt(player, 9);
                }
                heal(20);
            }
        }
        if (target == null || --timer > 0) return;
        timer = phase2 ? 90 : 140;
        Vec3d old = getPos();
        Vec3d behind = target.getPos().subtract(Vec3d.fromPolar(0, target.getYaw()).multiply(4));
        if (world.isSpaceEmpty(this, getBoundingBox().offset(behind.subtract(old)))) {
            refreshPositionAndAngles(behind.x, behind.y, behind.z, getYaw(), 0);
            mark = old;
            rune = 70;
            cue(world, SoundEvents.ENTITY_ENDERMAN_TELEPORT, 0.6f);
        }
    }

    @Override
    protected void dropLoot(DamageSource source, boolean causedByPlayer) {
        super.dropLoot(source, causedByPlayer);
        dropStack(new ItemStack(ModItems.AWAKENING_CORE, 2));
        dropStack(new ItemStack(ModItems.SILK_ECHO, 8));
        dropStack(new ItemStack(ModItems.SAND_KEY));
    }
}
