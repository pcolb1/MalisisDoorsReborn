package dev.mostlyharmless.malisisdoorsreborn.hbm.client.sound;

import dev.mostlyharmless.malisisdoorsreborn.core.MdrDefaults;
import dev.mostlyharmless.malisisdoorsreborn.hbm.blockentity.HbmVerticalBlastDoorBlockEntity;
import dev.mostlyharmless.malisisdoorsreborn.registry.MdrSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = MdrDefaults.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HbmVerticalBlastDoorSoundHooks {

    private static final Map<BlockPos, HbmVerticalBlastDoorMovingSound> MOVE_SOUNDS = new HashMap<>();
    private static final float START_VOLUME = 0.5F;
    private static final float START_PITCH = 0.75F;
    private static final float MOVE_VOLUME = 0.5F;
    private static final float MOVE_PITCH = 1.0F;
    private static final float STOP_VOLUME = 0.5F;

    private HbmVerticalBlastDoorSoundHooks() {
    }

    public static void handleVerticalBlastDoorSound(@NotNull final BlockPos pos, final boolean start) {
        if (start) {
            start(pos);
        } else {
            stopWithEndpoint(pos);
        }
    }

    private static void start(@NotNull final BlockPos pos) {
        final Minecraft minecraft = Minecraft.getInstance();
        final ClientLevel level = minecraft.level;
        if (level == null || !level.isLoaded(pos)
                || !(level.getBlockEntity(pos) instanceof final HbmVerticalBlastDoorBlockEntity door)) return;

        final BlockPos immutablePos = pos.immutable();
        final HbmVerticalBlastDoorMovingSound existing = MOVE_SOUNDS.remove(immutablePos);
        if (existing != null) existing.stopNow();

        MOVE_SOUNDS.entrySet().removeIf(entry -> entry.getValue().isStopped());

        playOneShot(minecraft, immutablePos, MdrSounds.HBM_VERTICAL_BLAST_DOOR_MOVE.get(), START_VOLUME, START_PITCH);

        final HbmVerticalBlastDoorMovingSound sound = new HbmVerticalBlastDoorMovingSound(level, immutablePos, door);
        MOVE_SOUNDS.put(immutablePos, sound);
        minecraft.getSoundManager().play(sound);
    }

    private static void stopWithEndpoint(@NotNull final BlockPos pos) {
        final HbmVerticalBlastDoorMovingSound sound = MOVE_SOUNDS.remove(pos);
        if (sound != null) sound.stopNow();

        final Minecraft minecraft = Minecraft.getInstance();
        final ClientLevel level = minecraft.level;
        if (level == null || !level.isLoaded(pos)
                || !(level.getBlockEntity(pos) instanceof HbmVerticalBlastDoorBlockEntity)) return;

        playOneShot(minecraft, pos, MdrSounds.HBM_VERTICAL_BLAST_DOOR_STOP.get(), STOP_VOLUME, 1.0F);
    }

    private static void playOneShot(@NotNull final Minecraft minecraft,
                                    @NotNull final BlockPos pos,
                                    @NotNull final SoundEvent soundEvent,
                                    final float volume,
                                    final float pitch) {
        minecraft.getSoundManager().play(new SimpleSoundInstance(
                soundEvent.getLocation(),
                SoundSource.BLOCKS,
                volume,
                pitch,
                RandomSource.create(),
                false,
                0,
                net.minecraft.client.resources.sounds.SoundInstance.Attenuation.LINEAR,
                pos.getX() + 0.5D,
                pos.getY() + 0.5D,
                pos.getZ() + 0.5D,
                false
        ));
    }

    @SubscribeEvent
    public static void onLevelUnload(@NotNull final LevelEvent.Unload event) {
        if (!(event.getLevel() instanceof final ClientLevel level)) return;
        MOVE_SOUNDS.entrySet().removeIf(entry -> {
            final HbmVerticalBlastDoorMovingSound sound = entry.getValue();
            if (sound.level != level) return false;
            sound.stopNow();
            return true;
        });
    }

    private static final class HbmVerticalBlastDoorMovingSound extends AbstractTickableSoundInstance {

        private static final int MAX_LIFETIME_TICKS = HbmVerticalBlastDoorBlockEntity.OPENING_TIME + 40;

        private final ClientLevel level;
        private final BlockPos pos;
        private final HbmVerticalBlastDoorBlockEntity door;
        private int lifetimeTicks = 0;

        private HbmVerticalBlastDoorMovingSound(@NotNull final ClientLevel level,
                                               @NotNull final BlockPos pos,
                                               @NotNull final HbmVerticalBlastDoorBlockEntity door) {
            super(MdrSounds.HBM_WATER_DOOR_MOVE.get(), SoundSource.BLOCKS, RandomSource.create());
            this.level = level;
            this.pos = pos;
            this.door = door;
            this.x = pos.getX() + 0.5D;
            this.y = pos.getY() + 0.5D;
            this.z = pos.getZ() + 0.5D;
            this.volume = MOVE_VOLUME;
            this.pitch = MOVE_PITCH;
            this.looping = true;
            this.delay = 0;
        }

        @Override
        public void tick() {
            if (Minecraft.getInstance().level != level
                    || !level.isLoaded(pos)
                    || level.getBlockEntity(pos) != door
                    || ++lifetimeTicks > MAX_LIFETIME_TICKS) {
                stopNow();
                MOVE_SOUNDS.remove(pos, this);
            }
        }

        private void stopNow() {
            volume = 0.0F;
            stop();
        }
    }
}
