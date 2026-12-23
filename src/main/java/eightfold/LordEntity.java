package eightfold;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Shared boss rules: boss bar, stagger bar (+50% damage while staggered), phase 2 at half health. */
public abstract class LordEntity extends SpiderEntity {
    private final ServerBossBar bossBar;
    private final ServerBossBar staggerBar = new ServerBossBar(
            net.minecraft.text.Text.translatable("bossbar.eightfold.stagger"), BossBar.Color.YELLOW, BossBar.Style.PROGRESS);
    private int stagger;
    private int staggeredTicks;

    protected LordEntity(EntityType<? extends LordEntity> type, World world, BossBar.Color color) {
        super(type, world);
        bossBar = new ServerBossBar(getDisplayName(), color, BossBar.Style.NOTCHED_10);
        setPersistent();
        staggerBar.setPercent(0);
    }

    public static DefaultAttributeContainer.Builder attributes(double health, double damage, double speed) {
        return SpiderEntity.createSpiderAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, health)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, damage)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, speed)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 40)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1);
    }

    /** Boss specific attacks, called every tick while not staggered. */
    protected abstract void attackTick(ServerWorld world, boolean phase2);

    protected void interrupt() {}

    @Override
    protected void dropLoot(DamageSource source, boolean causedByPlayer) {
        super.dropLoot(source, causedByPlayer);
        dropStack(new net.minecraft.item.ItemStack(ModItems.HEART_SHARD, 2));
        for (int i = 0; i < 2; i++) {
            dropStack(new net.minecraft.item.ItemStack(ModItems.ARTIFACTS.get(random.nextInt(ModItems.ARTIFACTS.size()))));
        }
    }

    protected void circle(ServerWorld world, Vec3d c, double radius, ParticleEffect particle) {
        for (int i = 0; i < 48; i++) {
            double a = Math.PI * 2 * i / 48;
            world.spawnParticles(particle, c.x + Math.cos(a) * radius, c.y + 0.2, c.z + Math.sin(a) * radius, 1, 0, 0, 0, 0);
        }
    }

    protected static double flatDistance(Vec3d a, Vec3d b) {
        double dx = a.x - b.x, dz = a.z - b.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    protected boolean hurt(ServerPlayerEntity player, float amount) {
        return player.damage(getDamageSources().mobAttack(this), amount);
    }

    protected void cue(ServerWorld world, SoundEvent sound, float pitch) {
        world.playSound(null, getX(), getY(), getZ(), sound, SoundCategory.HOSTILE, 1.8f, pitch);
    }
    @Override
    protected void initGoals() {
        goalSelector.add(1, new SwimGoal(this));
        goalSelector.add(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.add(5, new WanderAroundFarGoal(this, 0.8));
        goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 12f));
        targetSelector.add(1, new RevengeGoal(this));
        targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    public void addStagger(int amount) {
        if (staggeredTicks > 0) return;
        stagger = Math.min(100, stagger + amount);
        if (stagger >= 100) {
            stagger = 0;
            staggeredTicks = 70;
            interrupt();
            addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 70, 9));
            playSound(SoundEvents.ITEM_SHIELD_BREAK, 2f, 0.6f);
        }
        staggerBar.setPercent(stagger / 100f);
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        return super.damage(source, staggeredTicks > 0 ? amount * 1.5f : amount);
    }

    @Override
    public boolean tryAttack(net.minecraft.entity.Entity target) {
        return staggeredTicks == 0 && super.tryAttack(target);
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        ServerWorld world = (ServerWorld) getWorld();
        bossBar.setPercent(getHealth() / getMaxHealth());
        if (staggeredTicks > 0) {
            staggeredTicks--;
            world.spawnParticles(ParticleTypes.CRIT, getX(), getBodyY(1), getZ(), 2, 0.8, 0.2, 0.8, 0.1);
            return;
        }
        attackTick(world, getHealth() < getMaxHealth() / 2);
    }

    @Override
    public void onStartedTrackingBy(ServerPlayerEntity player) {
        super.onStartedTrackingBy(player);
        bossBar.addPlayer(player);
        staggerBar.addPlayer(player);
    }

    @Override
    public void onStoppedTrackingBy(ServerPlayerEntity player) {
        super.onStoppedTrackingBy(player);
        bossBar.removePlayer(player);
        staggerBar.removePlayer(player);
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }
}
