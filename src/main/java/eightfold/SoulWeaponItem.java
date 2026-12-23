package eightfold;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterials;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;

/** A weapon that evolves from T0 to T5 by feeding it Awakening Cores (offhand + sneak + use). */
public class SoulWeaponItem extends SwordItem {
    public static final int MAX_TIER = 5;
    private final Element element;
    public enum Kind {
        KATANA(Element.SILK, 2, -2.0f, 5f, 100, "dash_slash"),
        HAMMER(Element.FIRE, 6, -3.0f, 8f, 140, "slam"),
        SCYTHE(Element.POISON, 4, -2.6f, 6f, 120, "reap"),
        SPEAR(Element.POISON, 3, -2.4f, 6f, 100, "lunge"),
        HALBERD(Element.FROST, 4, -2.8f, 7f, 130, "frost_sweep"),
        DAGGERS(Element.SHADOW, 0, -1.2f, 4f, 110, "blink"),
        STAFF(Element.LIGHTNING, 1, -2.4f, 6f, 90, "bolt"),
        CHAKRAM(Element.FIRE, 2, -2.2f, 6f, 80, "disc"),
        GAUNTLETS(Element.LIGHTNING, 2, -1.8f, 5f, 90, "grapple"),
        GRIMOIRE(Element.SHADOW, -1, -2.4f, 8f, 100, "void_beam");

        final Element element;
        final int damage;
        final float speed, base;
        final int cooldown;
        final String skill;

        Kind(Element element, int damage, float speed, float base, int cooldown, String skill) {
            this.element = element;
            this.damage = damage;
            this.speed = speed;
            this.base = base;
            this.cooldown = cooldown;
            this.skill = skill;
        }
    }

    private final Kind kind;

    public SoulWeaponItem(Kind kind, Settings settings) {
        super(ToolMaterials.IRON, settings.fireproof().maxCount(1)
                .component(net.minecraft.component.DataComponentTypes.UNBREAKABLE,
                        new net.minecraft.component.type.UnbreakableComponent(true)).attributeModifiers(
                SwordItem.createAttributeModifiers(ToolMaterials.IRON, kind.damage, kind.speed)));
        this.kind = kind;
        this.element = kind.element;
    }

    public Element element() {
        return element;
    }

    public String kindName() {
        return kind.name().toLowerCase();
    }

    public static int tier(ItemStack stack) {
        return stack.getOrDefault(ModItems.TIER, 0);
    }

    private float power(int tier) {
        return kind.base + tier * 2f;
    }

    /** Blueprint: skill hits crit 10% of the time for 1.5x. */
    private static float crit(ServerPlayerEntity player, float damage) {
        return player.getRandom().nextFloat() < Progress.critChance(player) || Combat.takeSureCrit(player)
                ? damage * Progress.critDamage(player) : damage;
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof ServerPlayerEntity player && Combat.isValidTarget(target)) {
            int tier = tier(stack);
            if (tier > 0) {
                Combat.hit(player, target, (float) player.getAttributeValue(
                        net.minecraft.entity.attribute.EntityAttributes.GENERIC_ATTACK_DAMAGE) + tier * 1.5f);
            }
            Combat.applyElement(player, target, element, power(tier));
        }
        return true;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        int tier = tier(stack);
        ItemStack offhand = user.getOffHandStack();

        int gem = ModItems.GEMS.indexOf(offhand.getItem());
        if (user.isSneaking() && gem >= 0) {
            if (user instanceof ServerPlayerEntity player && Gems.socket(stack, Gems.NAMES[gem], out ->
                    player.getInventory().offerOrDrop(new ItemStack(ModItems.GEMS.get(java.util.List.of(Gems.NAMES).indexOf(out)))))) {
                offhand.decrementUnlessCreative(1, user);
                world.playSound(null, user.getX(), user.getY(), user.getZ(),
                        SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1f, 1.2f);
            }
            return TypedActionResult.success(stack, world.isClient);
        }

        if (user.isSneaking() && user.isCreative() && offhand.isOf(ModItems.AWAKENING_CORE) && tier < MAX_TIER) {
            if (!world.isClient) {
                stack.set(ModItems.TIER, tier + 1);
                offhand.decrementUnlessCreative(1, user);
                world.playSound(null, user.getX(), user.getY(), user.getZ(),
                        SoundEvents.BLOCK_ANVIL_USE, SoundCategory.PLAYERS, 1f, 1.3f);
                ((ServerWorld) world).spawnParticles(element.particle, user.getX(), user.getY() + 1, user.getZ(), 40, 0.5, 0.8, 0.5, 0.05);
            }
            return TypedActionResult.success(stack, world.isClient);
        }

        if (tier < 2) return TypedActionResult.pass(stack);

        if (user instanceof ServerPlayerEntity player) {
            cast(player, tier);
            if (Halls.boon(player, "twin_echo")) cast(player, tier);
            if (Gems.has(stack, "nova_ring")) {
                for (LivingEntity target : Combat.targetsAround(player, 4)) strike(player, target, power(tier) * 0.4f);
                Fx.shockwave(player.getServerWorld(), player.getPos(), element, 4);
            }
            for (ItemStack worn : Progress.of(player).gear) {
                if (worn.getOrDefault(ModItems.CORRUPT, 0) == 1 && player.getHealth() > 1) player.setHealth(player.getHealth() - 1);
            }
            ServerWorld fx = player.getServerWorld();
            switch (kind) {
                case KATANA, SPEAR -> Fx.slash(player, element, 3.2);
                case SCYTHE, HALBERD -> {
                    Fx.slash(player, element, 4.5);
                    Fx.shockwave(fx, player.getPos(), element, 5);
                }
                case HAMMER -> {
                    Fx.shockwave(fx, player.getPos(), element, tier >= 5 ? 6 : 4);
                    Fx.helix(fx, player.getPos(), element);
                }
                case STAFF, GRIMOIRE, CHAKRAM -> Fx.helix(fx, player.getPos(), element);
                case DAGGERS, GAUNTLETS -> Fx.shockwave(fx, player.getPos(), element, 2);
            }
            int cooldown = Progress.skillCooldown(player, kind.cooldown);
            if (Combat.inOverdrive(player)) cooldown = cooldown * 7 / 10;
            if (Gems.has(stack, "swift_cast")) cooldown = cooldown * 3 / 4;
            if (stack.getOrDefault(ModItems.ASPECT, 0) == 2) cooldown = cooldown * 4 / 5;
            player.getItemCooldownManager().set(this, cooldown);
        }
        return TypedActionResult.success(stack, world.isClient);
    }

    private void cast(ServerPlayerEntity player, int tier) {
        switch (kind) {
            case KATANA -> dashSlash(player, tier);
            case HAMMER -> slam(player, tier);
            case SCYTHE -> reap(player, tier);
            case SPEAR -> lunge(player, tier);
            case HALBERD -> frostSweep(player, tier);
            case DAGGERS -> blink(player, tier);
            case STAFF -> beam(player, tier, 28, ParticleTypes.ELECTRIC_SPARK);
            case CHAKRAM -> disc(player, tier);
            case GAUNTLETS -> grapple(player, tier);
            case GRIMOIRE -> beam(player, tier, 30, ParticleTypes.REVERSE_PORTAL);
        }
    }

    /** Skill range grows with Giant Reach and the first T3 aspect. */
    private static double reach(ServerPlayerEntity player, double base) {
        ItemStack stack = player.getMainHandStack();
        double r = base;
        if (Gems.has(stack, "giant_reach")) r *= 1.3;
        if (stack.getOrDefault(ModItems.ASPECT, 0) == 1) r *= 1.25;
        return r;
    }

    private void dashSlash(ServerPlayerEntity player, int tier) {
        ServerWorld world = player.getServerWorld();
        Vec3d look = player.getRotationVector().multiply(1, 0, 1).normalize();
        Vec3d start = player.getPos();
        double length = reach(player, tier >= 3 ? 10 : 6);
        for (LivingEntity target : Combat.targetsAround(player, length)) {
            Vec3d to = target.getPos().subtract(start);
            double along = to.x * look.x + to.z * look.z;
            double across = Math.abs(to.x * look.z - to.z * look.x);
            if (along > 0 && along <= length && across <= 1.8 && Math.abs(to.y) <= 2.5) {
                player.onAttacking(target);
                Combat.hit(player, target, crit(player, power(tier)));
                Combat.applyElement(player, target, element, power(tier));
            }
        }
        for (double d = 1; d <= length; d += 1) {
            world.spawnParticles(ParticleTypes.SWEEP_ATTACK, start.x + look.x * d, start.y + 1, start.z + look.z * d, 1, 0, 0, 0, 0);
        }
        player.setVelocity(look.x * 1.4, 0.1, look.z * 1.4);
        player.velocityModified = true;
        world.playSound(null, start.x, start.y, start.z, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1f, 1.2f);
    }

    private void slam(ServerPlayerEntity player, int tier) {
        ServerWorld world = player.getServerWorld();
        double radius = reach(player, tier >= 5 ? 6 : 4);
        for (LivingEntity target : Combat.targetsAround(player, radius)) {
            player.onAttacking(target);
            Combat.hit(player, target, crit(player, power(tier)));
            Combat.applyElement(player, target, element, power(tier));
            target.takeKnockback(1.2, player.getX() - target.getX(), player.getZ() - target.getZ());
            if (tier >= 5) target.setOnFireFor(5);
        }
        for (int i = 0; i < 32; i++) {
            double angle = Math.PI * 2 * i / 32;
            world.spawnParticles(ParticleTypes.FLAME, player.getX() + Math.cos(angle) * radius, player.getY() + 0.2,
                    player.getZ() + Math.sin(angle) * radius, tier >= 5 ? 12 : 3, 0.05, tier >= 5 ? 0.8 : 0.1, 0.05, 0.01);
        }
        world.spawnParticles(ParticleTypes.EXPLOSION, player.getX(), player.getY() + 0.3, player.getZ(), 4, 1, 0.1, 1, 0);
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.PLAYERS, 1f, 0.6f);
    }

    /** Pulls every enemy within 6 blocks towards the wielder, then cleaves them. */
    private void reap(ServerPlayerEntity player, int tier) {
        ServerWorld world = player.getServerWorld();
        for (LivingEntity target : Combat.targetsAround(player, reach(player, 6))) {
            if (!(target instanceof LordEntity)) {
                Vec3d pull = player.getPos().subtract(target.getPos()).multiply(0.22);
                target.setVelocity(pull.x, 0.25, pull.z);
                target.velocityModified = true;
            }
            player.onAttacking(target);
            Combat.hit(player, target, crit(player, power(tier)));
            Combat.applyElement(player, target, element, power(tier));
            target.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                    net.minecraft.entity.effect.StatusEffects.POISON, 60 + tier * 10));
            world.spawnParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getBodyY(0.5), target.getZ(), 1, 0, 0, 0, 0);
        }
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1.2f, 0.6f);
    }

    private void strike(ServerPlayerEntity player, LivingEntity target, float amount) {
        player.onAttacking(target);
        Combat.hit(player, target, crit(player, amount));
        Combat.applyElement(player, target, element, amount);
    }

    /** Hits every enemy close to the line the player is looking along. Walls stop it. */
    private void line(ServerPlayerEntity player, double length, double width, float amount,
                      net.minecraft.particle.ParticleEffect particle) {
        ServerWorld world = player.getServerWorld();
        Vec3d eye = player.getEyePos();
        Vec3d look = player.getRotationVector();
        double far = reach(player, length);
        double reach = Math.min(far, eye.distanceTo(player.raycast(far, 1f, false).getPos()));
        for (LivingEntity target : Combat.targetsAround(player, reach)) {
            Vec3d to = target.getBoundingBox().getCenter().subtract(eye);
            double along = to.dotProduct(look);
            if (along > 0 && along <= reach && to.subtract(look.multiply(along)).length() <= width + target.getWidth() / 2) {
                strike(player, target, amount);
            }
        }
        for (double d = 1; d < reach; d += 0.6) {
            Vec3d p = eye.add(look.multiply(d));
            world.spawnParticles(particle, p.x, p.y - 0.2, p.z, 2, 0.05, 0.05, 0.05, 0);
        }
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1f, 1.4f);
    }

    private void lunge(ServerPlayerEntity player, int tier) {
        line(player, tier >= 4 ? 12 : 8, tier >= 4 ? 2 : 1, power(tier), ParticleTypes.ITEM_SLIME);
        Vec3d look = player.getRotationVector().multiply(1, 0, 1).normalize();
        player.setVelocity(look.x, 0.1, look.z);
        player.velocityModified = true;
    }

    private void beam(ServerPlayerEntity player, int tier, double length, net.minecraft.particle.ParticleEffect particle) {
        line(player, length, 0.6, power(tier), particle);
    }

    /** The disc hits on the way out and again on the way back. */
    private void disc(ServerPlayerEntity player, int tier) {
        line(player, 14, 1.2, power(tier) * 0.7f, ParticleTypes.FLAME);
        line(player, 14, 1.2, power(tier) * 0.7f, ParticleTypes.SMALL_FLAME);
    }

    private void frostSweep(ServerPlayerEntity player, int tier) {
        ServerWorld world = player.getServerWorld();
        Vec3d look = player.getRotationVector().multiply(1, 0, 1).normalize();
        for (LivingEntity target : Combat.targetsAround(player, reach(player, 5))) {
            Vec3d to = target.getPos().subtract(player.getPos()).multiply(1, 0, 1).normalize();
            if (to.dotProduct(look) < 0.2) continue;
            strike(player, target, power(tier));
            target.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                    net.minecraft.entity.effect.StatusEffects.SLOWNESS, 60, 2));
            world.spawnParticles(ParticleTypes.SNOWFLAKE, target.getX(), target.getBodyY(0.5), target.getZ(), 20, 0.4, 0.6, 0.4, 0.05);
        }
        if (tier >= 4) {
            player.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                    net.minecraft.entity.effect.StatusEffects.ABSORPTION, 160, 0));
        }
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 1f, 0.8f);
    }

    /** Teleports behind the nearest enemy for a guaranteed critical backstab. */
    private void blink(ServerPlayerEntity player, int tier) {
        LivingEntity target = null;
        for (LivingEntity candidate : Combat.targetsAround(player, 10)) {
            if (player.canSee(candidate) && (target == null
                    || player.squaredDistanceTo(candidate) < player.squaredDistanceTo(target))) {
                target = candidate;
            }
        }
        if (target == null) return;
        ServerWorld world = player.getServerWorld();
        Vec3d facing = Vec3d.fromPolar(0, target.getYaw());
        Vec3d behind = target.getPos().subtract(facing.multiply(target.getWidth() / 2 + 1));
        // only move if the player fits there, so the blink never puts them inside a wall
        if (world.isSpaceEmpty(player, player.getBoundingBox().offset(behind.subtract(player.getPos())))) {
            player.teleport(world, behind.x, behind.y, behind.z, target.getYaw(), 10);
        }
        world.spawnParticles(ParticleTypes.WITCH, player.getX(), player.getY() + 1, player.getZ(), 30, 0.3, 0.6, 0.3, 0.1);
        float amount = power(tier) * 2 * 1.5f;
        player.onAttacking(target);
        Combat.hit(player, target, amount);
        Combat.applyElement(player, target, element, amount);
    }

    /** Pulls the player to the block they are looking at (26 blocks) and slams on the way. */
    private void grapple(ServerPlayerEntity player, int tier) {
        var hit = player.raycast(26, 1f, false);
        if (hit.getType() == net.minecraft.util.hit.HitResult.Type.MISS) return;
        Vec3d pull = hit.getPos().subtract(player.getPos());
        Vec3d speed = pull.normalize().multiply(Math.min(2.6, 0.6 + pull.length() * 0.09));
        player.setVelocity(speed.x, speed.y + 0.25, speed.z);
        player.velocityModified = true;
        player.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                net.minecraft.entity.effect.StatusEffects.SLOW_FALLING, 60, 0));
        for (LivingEntity target : Combat.targetsAround(player, 4)) strike(player, target, power(tier));
        player.getServerWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ITEM_TRIDENT_THROW.value(), SoundCategory.PLAYERS, 1f, 1.2f);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        int tier = tier(stack);
        tooltip.add(Text.translatable("tooltip.eightfold.tier", tier).formatted(Formatting.GOLD));
        tooltip.add(Text.translatable(element.key()).formatted(Formatting.AQUA));
        int aspect = stack.getOrDefault(ModItems.ASPECT, 0);
        if (aspect > 0) {
            tooltip.add(Text.translatable("aspect.eightfold." + kind.name().toLowerCase() + aspect).formatted(Formatting.LIGHT_PURPLE));
        }
        for (String gem : Gems.of(stack)) {
            tooltip.add(Text.literal("\u25c6 ").append(Text.translatable("item.eightfold." + gem + "_gem")).formatted(Formatting.GREEN));
        }
        tooltip.add(Text.translatable(tier < 2 ? "tooltip.eightfold.skill_locked"
                : "tooltip.eightfold." + kind.skill).formatted(Formatting.GRAY));
        if (tier < MAX_TIER) tooltip.add(Text.translatable("tooltip.eightfold.upgrade").formatted(Formatting.DARK_GRAY));
    }
}
