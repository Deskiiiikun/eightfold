package eightfold.client;

import eightfold.HavenNpcEntity;
import eightfold.Halls;
import eightfold.LordEntity;
import eightfold.Lords;
import eightfold.ModBlocks;
import eightfold.ModSounds;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.BlockPos;

/** Picks the track for wherever the player is and cross-fades between them. */
public final class MusicDirector {
    private static final class Track extends MovingSoundInstance {
        final SoundEvent event;
        boolean fading;

        Track(SoundEvent event, boolean loop) {
            super(event, SoundCategory.MUSIC, SoundInstance.createRandom());
            this.event = event;
            repeat = loop;
            repeatDelay = 0;
            relative = true;
            attenuationType = AttenuationType.NONE;
            volume = 0.05f;
        }

        @Override
        public boolean shouldAlwaysPlay() {
            return true;
        }

        @Override
        public void tick() {
            volume = fading ? volume - 0.025f : Math.min(1f, volume + 0.02f);
            if (volume <= 0) setDone();
        }
    }

    private static Track current;
    private static SoundEvent wanted;
    private static int timer, victory;
    private static LordEntity fighting;

    private MusicDirector() {}

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (fighting != null && fighting.isDead()) {
                client.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.master(ModSounds.VICTORY, 1f, 0.9f));
                fighting = null;
                victory = 160;
            }
            if (victory > 0) victory--;
            if (timer++ % 20 == 0) wanted = choose(client);
            if (current != null && (current.event != wanted || victory > 0)) {
                current.fading = true;
                if (current.isDone() || !client.getSoundManager().isPlaying(current)) current = null;
            }
            if (current == null && wanted != null && victory == 0) {
                current = new Track(wanted, true);
                client.getSoundManager().play(current);
            }
            if (current != null) client.getMusicTracker().stop();
        });
    }

    private static SoundEvent choose(MinecraftClient client) {
        if (client.world == null || client.player == null) return ModSounds.TITLE;
        var near = client.world.getEntitiesByClass(LordEntity.class, client.player.getBoundingBox().expand(48), e -> e.isAlive());
        if (!near.isEmpty()) {
            fighting = near.get(0);
            int lord = Lords.indexOf(fighting);
            if (lord == Lords.EMPRESS) return ModSounds.EMPRESS;
            return ModSounds.BOSS[lord == Lords.NINTH ? 3 : lord % 4];
        }
        fighting = null;
        if (client.world.getRegistryKey() == Halls.KEY) return ModSounds.HALLS;
        if (!client.world.getEntitiesByClass(HavenNpcEntity.class, client.player.getBoundingBox().expand(36), e -> true).isEmpty()) {
            return ModSounds.HAVEN;
        }
        BlockPos at = client.player.getBlockPos();
        for (BlockPos p : BlockPos.iterate(at.add(-9, -5, -9), at.add(9, 6, 9))) {
            if (client.world.getBlockState(p).isOf(ModBlocks.TRIAL_CORE)) return ModSounds.SPIRE;
        }
        return null;
    }
}
