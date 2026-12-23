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

public class SandPharaohEntity extends LordEntity {
    private int timer = 60;
    private int tiles;
    private Vec3d gold = Vec3d.ZERO;
    private Vec3d violet = Vec3d.ZERO;

    public SandPharaohEntity(EntityType<? extends SandPharaohEntity> type, World world) {
        super(type, world, BossBar.Color.YELLOW);
    }

    @Override
    protected void interrupt() {
        tiles = 0;
    }

    /** Gold tile: he resists damage if he stands on it. Violet tile: you gain Strength. A sandstorm chases you. */
    @Override
    protected void attackTick(ServerWorld world, boolean phase2) {
        LivingEntity target = getTarget();
        scarabTick(world);
        if (tiles > 0) {
            tiles--;
            if (tiles % 6 == 0) {
                circle(world, gold, 3, ParticleTypes.WAX_ON);
                circle(world, violet, 2, ParticleTypes.WITCH);
                if (flatDistance(getPos(), gold) < 3) {
                    addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 20, 1));
                }
                for (ServerPlayerEntity player : world.getPlayers()) {
                    if (flatDistance(player.getPos(), violet) < 2) {
                        player.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 40, 0));
                    }
                }
            }
        }
        if (target == null) return;
        // the storm: a small cloud that follows the target; dodge-dash out of it
        if (age % 10 == 0 && squaredDistanceTo(target) > 36) {
            world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, target.getX(), target.getY() + 1, target.getZ(), 8, 0.8, 0.8, 0.8, 0.01);
            if (age % 40 == 0 && target instanceof ServerPlayerEntity player) hurt(player, 4);
        }
        if (--timer <= 0) {
            timer = phase2 ? 120 : 180;
            tiles = 100;
            gold = getPos();
            violet = target.getPos().add(random.nextInt(9) - 4, 0, random.nextInt(9) - 4);
            if (phase2) summonScarabs(world);
            cue(world, SoundEvents.ENTITY_EVOKER_PREPARE_ATTACK, 0.5f);
        }
    }

    private final java.util.List<java.util.UUID> scarabs = new java.util.ArrayList<>();

    private void summonScarabs(ServerWorld world) {
        for (int i = 0; i < 4; i++) {
            var scarab = net.minecraft.entity.EntityType.SILVERFISH.create(world);
            if (scarab == null) continue;
            double a = Math.PI / 2 * i;
            scarab.refreshPositionAndAngles(getX() + Math.cos(a) * 11, getY() + 0.5, getZ() + Math.sin(a) * 11, 0, 0);
            scarab.setCustomName(net.minecraft.text.Text.translatable("entity.eightfold.scarab"));
            scarab.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 600));
            world.spawnEntity(scarab);
            scarabs.add(scarab.getUuid());
        }
    }

    /** Scarabs crawl to the Pharaoh and feed him unless killed first. */
    private void scarabTick(ServerWorld world) {
        if (age % 5 != 0) return;
        for (var it = scarabs.iterator(); it.hasNext(); ) {
            if (!(world.getEntity(it.next()) instanceof net.minecraft.entity.mob.MobEntity scarab) || !scarab.isAlive()) {
                it.remove();
                continue;
            }
            scarab.setTarget(null);
            scarab.getNavigation().startMovingTo(this, 1.0);
            if (squaredDistanceTo(scarab) < 6) {
                heal(30);
                scarab.discard();
                it.remove();
                world.spawnParticles(ParticleTypes.HEART, getX(), getBodyY(1), getZ(), 6, 1, 0.3, 1, 0);
            }
        }
    }

    @Override
    protected void dropLoot(DamageSource source, boolean causedByPlayer) {
        super.dropLoot(source, causedByPlayer);
        dropStack(new ItemStack(ModItems.AWAKENING_CORE, 2));
        dropStack(new ItemStack(ModItems.SILK_ECHO, 8));
        dropStack(new ItemStack(ModItems.ECLIPSE_KEY));
    }
}
