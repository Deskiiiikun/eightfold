package eightfold;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.UUID;

/** Off-field companion: follows its owner and strikes their target every 2.5 seconds. */
public class SpiderPartnerEntity extends PathAwareEntity {
    private static final TrackedData<Integer> ELEMENT =
            DataTracker.registerData(SpiderPartnerEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final Element[] INFUSIONS = {Element.POISON, Element.FROST, Element.LIGHTNING, Element.FIRE, Element.SHADOW};
    private UUID ownerUuid;

    public SpiderPartnerEntity(EntityType<? extends SpiderPartnerEntity> type, World world) {
        super(type, world);
        setPersistent();
    }

    public static DefaultAttributeContainer.Builder attributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 30)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.35);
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

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(ELEMENT, 0);
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (hand != Hand.MAIN_HAND || !player.getUuid().equals(ownerUuid)) return ActionResult.PASS;
        if (!getWorld().isClient) {
            dataTracker.set(ELEMENT, (dataTracker.get(ELEMENT) + 1) % INFUSIONS.length);
            player.sendMessage(Text.translatable(element().key()), true);
        }
        return ActionResult.success(getWorld().isClient);
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (ownerUuid == null || !(getWorld() instanceof ServerWorld world)) return;
        if (!(world.getPlayerByUuid(ownerUuid) instanceof ServerPlayerEntity owner) || owner.isSpectator()) return;

        double distance = squaredDistanceTo(owner);
        if (distance > 32 * 32) {
            refreshPositionAndAngles(owner.getX(), owner.getY(), owner.getZ(), getYaw(), getPitch());
            getNavigation().stop();
        } else if (distance > 9 && age % 10 == 0) {
            getNavigation().startMovingTo(owner, 1.2);
        }

        if (age % 10 != 0) return;
        int interval = Progress.pieces(owner, Progress.BOND) >= 4 ? 30 : 50;
        if (age % interval != 0) return;
        LivingEntity target = owner.getAttacking();
        if (target == null || !Combat.isValidTarget(target) || owner.age - owner.getLastAttackTime() > 120) return;
        if (squaredDistanceTo(target) > 24 * 24 || !canSee(target)) return;

        lookAtEntity(target, 60, 60);
        Element element = element();
        Vec3d from = getPos().add(0, 0.4, 0);
        Vec3d step = target.getPos().add(0, target.getHeight() / 2, 0).subtract(from).multiply(1.0 / 12);
        for (int i = 1; i <= 12; i++) {
            Vec3d p = from.add(step.multiply(i));
            world.spawnParticles(element.particle, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
        float damage = 3f * Progress.partnerMultiplier(owner); // TUNE: blueprint wants 40% of weapon base damage
        if (target.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.POISON)
                && Progress.pieces(owner, Progress.VENOM) >= 4) damage *= 1.15f;
        if (Progress.pieces(owner, Progress.BOND) >= 4) Combat.addSync(owner, 3);
        Combat.hit(owner, target, damage);
        Combat.applyElement(owner, target, element, damage * 2);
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
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.containsUuid("Owner")) ownerUuid = nbt.getUuid("Owner");
        dataTracker.set(ELEMENT, nbt.getInt("Element"));
    }
}
