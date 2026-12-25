package eightfold;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.ai.pathing.SpiderNavigation;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.UUID;

/**
 * The loyal spider: off-field strikes in six stances, four evolution stages, and a wall-climbing mount from stage 3.
 */
public class SpiderPartnerEntity extends PathAwareEntity {
    private static final TrackedData<Integer> ELEMENT =
            DataTracker.registerData(SpiderPartnerEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> STAGE =
            DataTracker.registerData(SpiderPartnerEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final Element[] INFUSIONS = {Element.POISON, Element.FROST, Element.LIGHTNING, Element.FIRE, Element.SHADOW};
    private static final int STALKER_FOOD = 3, ADULT = 8, RIDEABLE = 3;
    private UUID ownerUuid;
    private int cooldown, fed;

    public SpiderPartnerEntity(EntityType<? extends SpiderPartnerEntity> type, World world) {
        super(type, world);
        setPersistent();
    }

    public static DefaultAttributeContainer.Builder attributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 30)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.35)
                .add(EntityAttributes.GENERIC_STEP_HEIGHT, 1.0);
    }

    public UUID getOwnerUuid() {
        return ownerUuid;
    }

    public void setOwnerUuid(UUID uuid) {
        ownerUuid = uuid;
    }

    public Element element() {
        return INFUSIONS[Math.floorMod(dataTracker.get(ELEMENT), INFUSIONS.length)];
    }

    public int stage() {
        return Math.max(1, dataTracker.get(STAGE));
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(ELEMENT, 0);
        builder.add(STAGE, 1);
    }

    /** Meat grows it; a sneaking hand opens stances; otherwise ride it, or change its element while too small. */
    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (hand != Hand.MAIN_HAND || !player.getUuid().equals(ownerUuid)) return ActionResult.PASS;
        ItemStack held = player.getStackInHand(hand);
        boolean food = fed < ADULT && (held.isIn(ItemTags.MEAT) || held.isOf(Items.SPIDER_EYE));
        if (!getWorld().isClient && player instanceof ServerPlayerEntity server) {
            if (food) {
                feed(server, held);
            } else if (player.isSneaking()) {
                Abilities.partnerMenu(server);
            } else if (stage() >= RIDEABLE) {
                player.startRiding(this);
            } else {
                dataTracker.set(ELEMENT, (dataTracker.get(ELEMENT) + 1) % INFUSIONS.length);
                player.sendMessage(Text.translatable(element().key()), true);
            }
        }
        return ActionResult.success(getWorld().isClient);
    }

    private void feed(ServerPlayerEntity owner, ItemStack food) {
        int before = stage();
        food.decrementUnlessCreative(1, owner);
        fed++;
        updateStage(Progress.of(owner));
        ((ServerWorld) getWorld()).spawnParticles(ParticleTypes.HEART, getX(), getY() + getHeight(), getZ(), 4, 0.4, 0.2, 0.4, 0);
        playSound(SoundEvents.ENTITY_GENERIC_EAT, 1f, 1.3f);
        owner.sendMessage(stage() > before
                ? Text.translatable("message.eightfold.spider_grew", Text.translatable("partner.eightfold.stage" + stage()))
                : Text.translatable("message.eightfold.spider_fed", fed, fed < STALKER_FOOD ? STALKER_FOOD : ADULT), true);
    }

    /** Growth comes from food or from Lords defeated, whichever is further along. */
    private void updateStage(ProgressState.Entry entry) {
        int fromFood = fed >= ADULT ? RIDEABLE : fed >= STALKER_FOOD ? 2 : 1;
        int stage = Math.max(entry.partnerStage(), fromFood);
        if (dataTracker.get(STAGE) != stage) dataTracker.set(STAGE, stage);
    }

    /** Like vanilla spiders: pushing against a wall means going up it. */
    @Override
    public boolean isClimbing() {
        return horizontalCollision;
    }

    @Override
    protected EntityNavigation createNavigation(World world) {
        return new SpiderNavigation(this, world);
    }

    /** Hatchling, Stalker, War-Mount, Sovereign. */
    public float stageScale() {
        return switch (stage()) {
            case 2 -> 1.35f;
            case 3 -> 2.1f;
            case 4 -> 2.3f;
            default -> 1f;
        };
    }

    @Override
    protected net.minecraft.entity.EntityDimensions getBaseDimensions(net.minecraft.entity.EntityPose pose) {
        return super.getBaseDimensions(pose).scaled(stageScale());
    }

    @Override
    public void onTrackedDataSet(TrackedData<?> data) {
        super.onTrackedDataSet(data);
        if (STAGE.equals(data)) calculateDimensions();
    }

    // ------------------------------------------------------------------ riding

    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof PlayerEntity player ? player : null;
    }

    @Override
    protected Vec3d getControlledMovementInput(PlayerEntity player, Vec3d input) {
        float forward = player.forwardSpeed;
        if (forward < 0) forward *= 0.4f;
        return new Vec3d(player.sidewaysSpeed * 0.5f, 0, forward);
    }

    @Override
    protected void tickControlled(PlayerEntity player, Vec3d input) {
        super.tickControlled(player, input);
        setRotation(player.getYaw(), player.getPitch() * 0.5f);
        prevYaw = bodyYaw = headYaw = getYaw();
    }

    @Override
    protected float getSaddledSpeed(PlayerEntity player) {
        return (float) getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED) * 0.95f;
    }

    @Override
    public boolean handleFallDamage(float fallDistance, float damageMultiplier, DamageSource damageSource) {
        return false;
    }

    // ------------------------------------------------------------------ behaviour

    @Override
    protected void mobTick() {
        super.mobTick();
        if (ownerUuid == null || !(getWorld() instanceof ServerWorld world)) return;
        if (!(world.getPlayerByUuid(ownerUuid) instanceof ServerPlayerEntity owner) || owner.isSpectator()) return;
        ProgressState.Entry entry = Progress.of(owner);
        if (age % 20 == 0) {
            updateStage(entry);
            if (stage() >= 2 && world.getRegistryKey() == Halls.KEY) tearWalls(world);
        }

        if (!hasPassengers()) {
            double distance = squaredDistanceTo(owner);
            if (distance > 32 * 32) {
                refreshPositionAndAngles(owner.getX(), owner.getY(), owner.getZ(), getYaw(), getPitch());
                getNavigation().stop();
            } else if (distance > 9 && age % 10 == 0) {
                getNavigation().startMovingTo(owner, 1.2);
            }
        }

        int stance = entry.stance;
        if (stance == 3 && age % 160 == 0 && owner.getAbsorptionAmount() < 4) {
            owner.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 160, 0));
            Fx.helix(world, owner.getPos(), Element.SILK);
        }
        if (stance == 5 && age % 40 == 0 && owner.getHealth() < owner.getMaxHealth() * 0.35f) {
            for (var mob : world.getEntitiesByClass(HostileEntity.class, getBoundingBox().expand(12), e -> !(e instanceof LordEntity))) {
                mob.setTarget(this);
            }
            addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 40));
        }

        if (cooldown > 0) {
            cooldown--;
            return;
        }
        LivingEntity target = owner.getAttacking();
        if (target == null || !Combat.isValidTarget(target) || owner.age - owner.getLastAttackTime() > 120) return;
        if (squaredDistanceTo(target) > 24 * 24 || !canSee(target)) return;

        int interval = stance == 0 ? 32 : stance == 1 ? 60 : 50;
        if (Progress.pieces(owner, Progress.BOND) >= 4) interval = interval * 3 / 5;
        if (entry.keystone(Progress.SYMBIOSIS)) interval /= 2;
        cooldown = interval;
        strike(world, owner, entry, stance, target);
    }

    private void strike(ServerWorld world, ServerPlayerEntity owner, ProgressState.Entry entry, int stance, LivingEntity target) {
        lookAtEntity(target, 60, 60);
        Element element = stance == 1 ? Element.POISON : stance == 2 ? Element.SILK : element();
        Vec3d from = getPos().add(0, 0.4, 0);
        Vec3d step = target.getPos().add(0, target.getHeight() / 2, 0).subtract(from).multiply(1.0 / 16);
        for (int i = 1; i <= 16; i++) {
            Vec3d p = from.add(step.multiply(i));
            world.spawnParticles(Fx.dust(element, 1.1f), p.x, p.y, p.z, 1, 0, 0, 0, 0);
            if (i % 4 == 0) world.spawnParticles(element.particle, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
        float damage = 3f * Progress.partnerMultiplier(owner) * (1 + (entry.partnerStage() - 1) * 0.35f);
        if (stance == 0) damage *= 0.7f;
        if (stance == 1) damage *= 1.8f;
        if (target.hasStatusEffect(StatusEffects.POISON) && Progress.pieces(owner, Progress.VENOM) >= 4) damage *= 1.15f;
        if (Progress.pieces(owner, Progress.BOND) >= 4) Combat.addSync(owner, 3);
        Combat.hit(owner, target, damage);
        Combat.applyElement(owner, target, element, damage * 2);
        if (stance == 1) target.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 60));
        if (stance == 2) {
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 30, 3));
            if (target instanceof LordEntity boss) boss.addStagger(8);
        }
        if (stance == 4) owner.heal(1.5f);
    }

    /** Stalker stage and up: claws through cracked walls in the Halls. */
    private void tearWalls(ServerWorld world) {
        for (var pos : net.minecraft.util.math.BlockPos.iterate(getBlockPos().add(-3, 0, -3), getBlockPos().add(3, 3, 3))) {
            if (world.getBlockState(pos).isOf(net.minecraft.block.Blocks.CRACKED_DEEPSLATE_BRICKS)) world.breakBlock(pos, false);
        }
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        // The partner cannot be killed in normal play; /kill and the void still work.
        if (source.isOf(DamageTypes.GENERIC_KILL) || source.isOf(DamageTypes.OUT_OF_WORLD)) {
            return super.damage(source, amount);
        }
        return false;
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        if (ownerUuid != null) nbt.putUuid("Owner", ownerUuid);
        nbt.putInt("Element", dataTracker.get(ELEMENT));
        nbt.putInt("Fed", fed);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.containsUuid("Owner")) ownerUuid = nbt.getUuid("Owner");
        dataTracker.set(ELEMENT, nbt.getInt("Element"));
        fed = nbt.getInt("Fed");
    }
}
