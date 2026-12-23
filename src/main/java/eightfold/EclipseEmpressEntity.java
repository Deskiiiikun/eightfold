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

public class EclipseEmpressEntity extends LordEntity {
    private int timer = 60;
    private int beam;
    private int ring;
    private double angle;
    private Vec3d safe = Vec3d.ZERO;
    private final java.util.List<Vec3d> markers = new java.util.ArrayList<>();
    private int barrage;

    public EclipseEmpressEntity(EntityType<? extends EclipseEmpressEntity> type, World world) {
        super(type, world, BossBar.Color.PINK);
    }

    @Override
    protected void interrupt() {
        beam = 0;
        ring = 0;
    }

    /** Alternates a sweeping beam (dodge through it) and a safe ring (stand inside it). */
    @Override
    protected void attackTick(ServerWorld world, boolean phase2) {
        LivingEntity target = getTarget();
        if (beam > 0) {
            beam--;
            getNavigation().stop();
            angle += phase2 ? 0.08 : 0.055;
            sweep(world, angle);
            if (phase2) sweep(world, angle + Math.PI);
            return;
        }
        if (ring > 0) {
            ring--;
            if (ring % 4 == 0) circle(world, safe, 3, ParticleTypes.END_ROD);
            if (ring == 0) {
                for (ServerPlayerEntity player : world.getPlayers()) {
                    if (squaredDistanceTo(player) < 32 * 32 && flatDistance(player.getPos(), safe) > 3) hurt(player, 14);
                }
                cue(world, SoundEvents.ENTITY_WARDEN_SONIC_BOOM, 1f);
            }
            return;
        }
        if (barrage > 0) {
            barrage--;
            if (barrage % 4 == 0) markers.forEach(m -> circle(world, m, 2, ParticleTypes.FLAME));
            if (barrage == 0) {
                for (Vec3d m : markers) {
                    world.spawnParticles(ParticleTypes.EXPLOSION, m.x, m.y + 0.5, m.z, 2, 0.5, 0.2, 0.5, 0);
                    for (ServerPlayerEntity player : world.getPlayers()) {
                        if (flatDistance(player.getPos(), m) < 2) hurt(player, 11);
                    }
                }
                cue(world, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), 0.7f);
                markers.clear();
            }
        }
        if (target == null || --timer > 0) return;
        if (phase2 && barrage == 0 && random.nextInt(3) == 0) {
            timer = 50;
            barrage = 30;
            markers.add(target.getPos());
            for (int i = 0; i < 7; i++) markers.add(target.getPos().add(random.nextInt(15) - 7, 0, random.nextInt(15) - 7));
            cue(world, SoundEvents.BLOCK_BEACON_POWER_SELECT, 0.6f);
            return;
        }
        timer = phase2 ? 50 : 90;
        cue(world, SoundEvents.ENTITY_EVOKER_PREPARE_ATTACK, 1.2f);
        if (random.nextBoolean()) {
            beam = 100;
            angle = Math.atan2(target.getZ() - getZ(), target.getX() - getX()) - 1.2;
        } else {
            ring = 40;
            safe = target.getPos().add(random.nextInt(11) - 5, 0, random.nextInt(11) - 5);
        }
    }

    private void sweep(ServerWorld world, double a) {
        double dx = Math.cos(a), dz = Math.sin(a);
        for (int i = 2; i < 18; i++) {
            world.spawnParticles(ParticleTypes.END_ROD, getX() + dx * i, getY() + 0.8, getZ() + dz * i, 1, 0, 0, 0, 0);
        }
        for (ServerPlayerEntity player : world.getPlayers()) {
            double px = player.getX() - getX(), pz = player.getZ() - getZ();
            double along = px * dx + pz * dz;
            if (along > 1 && along < 18 && Math.abs(px * dz - pz * dx) < 0.8 && Math.abs(player.getY() - getY()) < 2) {
                hurt(player, 8);
            }
        }
    }

    @Override
    protected void dropLoot(DamageSource source, boolean causedByPlayer) {
        super.dropLoot(source, causedByPlayer);
        dropStack(new ItemStack(ModItems.AWAKENING_CORE, 2));
        dropStack(new ItemStack(ModItems.SILK_ECHO, 8));
        dropStack(new ItemStack(ModItems.NINTH_KEY));
    }
}
