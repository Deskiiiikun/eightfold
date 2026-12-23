package eightfold;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

/** Every sixth night, once the Forest Fang is dead, glowing stalkers hunt and drop Chaos Cocoons. */
public final class SilkMoon {
    private static final String TAG = "eightfold.silk_moon";

    private SilkMoon() {}

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 200 != 17) return;
            ServerWorld world = server.getOverworld();
            long day = world.getTimeOfDay() / 24000, time = world.getTimeOfDay() % 24000;
            if (day % 6 != 5 || time < 13000 || time > 22000 || world.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return;
            RealmState realm = RealmState.of(server);
            for (ServerPlayerEntity player : world.getPlayers()) {
                if (player.isSpectator() || player.isCreative() || (Progress.of(player).defeated & 1) == 0) continue;
                if (realm.lastMoon != day) {
                    realm.lastMoon = day;
                    realm.markDirty();
                    world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_ELDER_GUARDIAN_CURSE, SoundCategory.AMBIENT, 0.5f, 1.4f);
                    player.sendMessage(Text.translatable("message.eightfold.silk_moon").formatted(Formatting.AQUA, Formatting.BOLD), false);
                }
                hunt(world, player);
            }
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity.getCommandTags().contains(TAG) && entity.getRandom().nextInt(3) == 0) {
                entity.getWorld().spawnEntity(new ItemEntity(entity.getWorld(), entity.getX(), entity.getY() + 0.5,
                        entity.getZ(), new ItemStack(ModItems.CHAOS_COCOON)));
            }
        });
    }

    private static void hunt(ServerWorld world, ServerPlayerEntity player) {
        if (world.getEntitiesByClass(SpiderEntity.class, player.getBoundingBox().expand(40),
                e -> e.getCommandTags().contains(TAG)).size() >= 5) return;
        double a = world.random.nextDouble() * Math.PI * 2;
        int x = (int) (player.getX() + Math.cos(a) * 18), z = (int) (player.getZ() + Math.sin(a) * 18);
        BlockPos pos = new BlockPos(x, world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        SpiderEntity spider = net.minecraft.entity.EntityType.SPIDER.create(world);
        if (spider == null) return;
        spider.refreshPositionAndAngles(pos, 0, 0);
        spider.addCommandTag(TAG);
        spider.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 2400));
        spider.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 2400));
        spider.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 2400));
        spider.setTarget(player);
        world.spawnEntity(spider);
    }
}
