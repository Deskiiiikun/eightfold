package eightfold;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Difficulty;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/** The interactive blocks that the world structures are built around. */
public final class ModBlocks {
    public static final IntProperty LORD = IntProperty.of("lord", 0, 8);
    /** 0 floor wave, 1 cursed chest, 2 tower warden, 3 gilded vault */
    public static final IntProperty KIND = IntProperty.of("kind", 0, 3);

    public static final List<Block> ALL = new ArrayList<>();

    public static final Block SEAL_PEDESTAL = add("seal_pedestal", new SealPedestal(fixed().luminance(s -> 9)));
    public static final Block TRIAL_CORE = add("trial_core", new TrialCore(fixed().luminance(s -> 12)));
    public static final Block SILK_SEAL = add("silk_seal", new Block(fixed().luminance(s -> 7).sounds(BlockSoundGroup.WOOL)));
    public static final Block BROOD_NEST = add("brood_nest", new BroodNest(AbstractBlock.Settings.create()
            .strength(2f).sounds(BlockSoundGroup.SLIME).luminance(s -> 5)));
    public static final Block WAYSHRINE = add("wayshrine", new Wayshrine(fixed().luminance(s -> 14)));
    public static final Block TROPHY_PEDESTAL = add("trophy_pedestal", new TrophyPedestal(fixed()));
    public static final Block HALLS_ALTAR = add("halls_altar", new HallsAltar(fixed().luminance(s -> 11)));

    private ModBlocks() {}

    private static AbstractBlock.Settings fixed() {
        return AbstractBlock.Settings.create().strength(-1f, 3600000f).dropsNothing().sounds(BlockSoundGroup.STONE);
    }

    private static Block add(String name, Block block) {
        Registry.register(Registries.BLOCK, Eightfold.id(name), block);
        Registry.register(Registries.ITEM, Eightfold.id(name), new BlockItem(block, new Item.Settings()));
        ALL.add(block);
        return block;
    }

    public static void init() {}

    static class SealPedestal extends Block {
        SealPedestal(Settings settings) {
            super(settings);
            setDefaultState(getDefaultState().with(LORD, 0));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            builder.add(LORD);
        }

        @Override
        protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
            if (!(world instanceof ServerWorld server)) return ActionResult.SUCCESS;
            int lord = state.get(LORD);
            ItemStack held = player.getMainHandStack();
            if (!held.isOf(ModItems.KEYS.get(lord))) {
                player.sendMessage(Text.translatable("message.eightfold.needs_key",
                        ModItems.KEYS.get(lord).getName()).formatted(Formatting.GOLD), true);
                return ActionResult.CONSUME;
            }
            if (world.getDifficulty() == Difficulty.PEACEFUL
                    || !server.getEntitiesByClass(LordEntity.class,
                    new net.minecraft.util.math.Box(pos).expand(48), e -> e.isAlive()).isEmpty()) {
                return ActionResult.CONSUME;
            }
            LordEntity boss = Lords.types().get(lord).create(server);
            if (boss == null) return ActionResult.CONSUME;
            boss.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() - 7.5, 0, 0);
            // a Chaos Cocoon in the offhand summons the Apex version
            if (player.getOffHandStack().isOf(ModItems.CHAOS_COCOON)) {
                boss.makeApex();
                player.getOffHandStack().decrementUnlessCreative(1, player);
            }
            server.spawnEntity(boss);
            held.decrementUnlessCreative(1, player);
            Fx.shockwave(server, pos.toCenterPos(), Element.SHADOW, 6);
            server.playSound(null, pos, SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 0.7f, 1.4f);
            return ActionResult.CONSUME;
        }
    }

    static class TrialCore extends Block {
        TrialCore(Settings settings) {
            super(settings);
            setDefaultState(getDefaultState().with(KIND, 0));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            builder.add(KIND);
        }

        @Override
        protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
            if (player instanceof ServerPlayerEntity server) Trials.use(server, pos, state.get(KIND));
            return ActionResult.success(world.isClient);
        }
    }

    static class BroodNest extends Block {
        BroodNest(Settings settings) {
            super(settings);
        }

        @Override
        public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
            if (world instanceof ServerWorld server && !player.isCreative()) {
                dropStack(world, pos, new ItemStack(ModItems.SILK_ECHO, 2 + world.random.nextInt(3)));
                dropStack(world, pos, new ItemStack(ModItems.ARTIFACT_DUST, 1 + world.random.nextInt(3)));
                if (world.random.nextInt(4) == 0) dropStack(world, pos, new ItemStack(ModItems.HEART_SHARD));
                Trials.guards(server, pos, 3);
            }
            return super.onBreak(world, pos, state, player);
        }
    }

    static class Wayshrine extends Block {
        Wayshrine(Settings settings) {
            super(settings);
        }

        @Override
        protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
            if (player instanceof ServerPlayerEntity server) Trials.wayshrine(server, pos);
            return ActionResult.success(world.isClient);
        }
    }

    static class TrophyPedestal extends Block {
        TrophyPedestal(Settings settings) {
            super(settings);
            setDefaultState(getDefaultState().with(LORD, 0));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            builder.add(LORD);
        }

        @Override
        protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
            if (!(world instanceof ServerWorld server)) return ActionResult.SUCCESS;
            int lord = state.get(LORD);
            RealmState realm = RealmState.of(server.getServer());
            if ((realm.trophies & 1 << lord) != 0) {
                player.sendMessage(Text.translatable("trophy.eightfold." + lord).formatted(Formatting.GOLD), true);
            } else if (player.getMainHandStack().isOf(ModItems.TROPHIES.get(lord))) {
                player.getMainHandStack().decrementUnlessCreative(1, player);
                realm.trophies |= 1 << lord;
                realm.markDirty();
                world.setBlockState(pos.up(), Lords.THEME[lord][1].getDefaultState());
                Fx.helix(server, pos.toBottomCenterPos().add(0, 1, 0), Element.FIRE);
                server.playSound(null, pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.BLOCKS, 1f, 1f);
                player.sendMessage(Text.translatable("trophy.eightfold." + lord).formatted(Formatting.GOLD), false);
            } else {
                player.sendMessage(Text.translatable("message.eightfold.needs_key",
                        ModItems.TROPHIES.get(lord).getName()).formatted(Formatting.GRAY), true);
            }
            return ActionResult.CONSUME;
        }
    }

    static class HallsAltar extends Block {
        HallsAltar(Settings settings) {
            super(settings);
        }

        @Override
        protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
            if (player instanceof ServerPlayerEntity server) Halls.altar(server, pos);
            return ActionResult.success(world.isClient);
        }
    }
}
