package dev.mostlyharmless.malisisdoorsreborn.hbm.blockentity;

import dev.mostlyharmless.malisisdoorsreborn.common.AutoCloseDoor;
import dev.mostlyharmless.malisisdoorsreborn.common.DoorAutoClose;
import dev.mostlyharmless.malisisdoorsreborn.block.CustomSkinnedDoorHelper;
import dev.mostlyharmless.malisisdoorsreborn.common.DoorRedstoneMode;
import dev.mostlyharmless.malisisdoorsreborn.access.AccessControlledDoor;
import dev.mostlyharmless.malisisdoorsreborn.access.DoorAccessHelper;
import dev.mostlyharmless.malisisdoorsreborn.access.DoorAccessLevel;
import dev.mostlyharmless.malisisdoorsreborn.block.AccessCardReaderCardLevelMode;
import dev.mostlyharmless.malisisdoorsreborn.hbm.block.HbmVerticalBlastDoorBlock;
import dev.mostlyharmless.malisisdoorsreborn.hbm.item.HbmVerticalBlastDoorBlockItem;
import dev.mostlyharmless.malisisdoorsreborn.registry.MdrBlockEntities;
import dev.mostlyharmless.malisisdoorsreborn.network.MdrNetwork;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class HbmVerticalBlastDoorBlockEntity extends BlockEntity implements AccessControlledDoor, AutoCloseDoor {

    private final DoorAutoClose autoClose = new DoorAutoClose();

    @Override
    public @NotNull DoorAutoClose autoClose() {
        return autoClose;
    }

    public static final int OPENING_TIME = 100;

    private int progressPrev;
    private int progress;
    private boolean movementSound;
    private int skinIndex = 0;
    private DoorRedstoneMode redstoneMode = DoorRedstoneMode.DEFAULT;
    private DoorAccessLevel accessLevel = DoorAccessLevel.DEFAULT;
    private AccessCardReaderCardLevelMode cardLevelMode = AccessCardReaderCardLevelMode.defaultValue();
    private boolean skinReconciled = false;

    public HbmVerticalBlastDoorBlockEntity(final BlockPos pos, final BlockState state) {
        super(MdrBlockEntities.HBM_VERTICAL_BLAST_DOOR.get(), pos, state);
        snapProgressToState(state);
    }

    @SuppressWarnings("unused")
    public static void tickClient(@NotNull final Level level,
                                  @NotNull final BlockPos pos,
                                  @NotNull final BlockState state,
                                  @NotNull final HbmVerticalBlastDoorBlockEntity be) {
        be.progressPrev = be.progress;
        final boolean open = state.hasProperty(BlockStateProperties.OPEN) && state.getValue(BlockStateProperties.OPEN);
        be.progress = step(be.progress, open);
    }

    public static void tickServer(@NotNull final Level level,
                                  @NotNull final BlockPos pos,
                                  @NotNull final BlockState state,
                                  @NotNull final HbmVerticalBlastDoorBlockEntity be) {
        be.reconcileSkinOnce(level, pos, state);
        be.progressPrev = be.progress;
        final boolean open = state.hasProperty(BlockStateProperties.OPEN) && state.getValue(BlockStateProperties.OPEN);
        final int target = open ? OPENING_TIME : 0;
        final int previous = be.progress;
        be.progress = step(be.progress, open);
        if (previous != be.progress) be.setChanged();
        if (previous != target && be.progress == target) {
            if (be.movementSound) {
                if (level instanceof final ServerLevel serverLevel) {
                    MdrNetwork.sendHbmVerticalBlastDoorSound(serverLevel, pos, false);
                }
                be.movementSound = false;
            }
            level.scheduleTick(pos, state.getBlock(), 1);
        }
        if (be.autoClose.ready(be, level, open, !be.isMoving(true))
                && state.getBlock() instanceof final HbmVerticalBlastDoorBlock doorBlock) {
            doorBlock.closeAutomatically(level, pos);
        }
    }

    public boolean isMoving(final boolean open) {
        return progress != (open ? OPENING_TIME : 0);
    }

    public float getProgress(final float partialTick) {
        return Mth.lerp(partialTick, (float) progressPrev, (float) progress) / OPENING_TIME;
    }

    private static int step(final int progress, final boolean open) {
        return open ? Math.min(OPENING_TIME, progress + 1) : Math.max(0, progress - 1);
    }

    public void markMovementSound() {
        movementSound = true;
        setChanged();
    }

    private void snapProgressToState(@NotNull final BlockState state) {
        final boolean open = state.hasProperty(BlockStateProperties.OPEN) && state.getValue(BlockStateProperties.OPEN);
        progress = open ? OPENING_TIME : 0;
        progressPrev = progress;
    }

    private void loadShared(@NotNull final CompoundTag tag) {
        autoClose.load(tag);
        skinIndex = Math.floorMod(tag.getInt("SkinIndex"), HbmVerticalBlastDoorBlockItem.SKIN_COUNT);
        redstoneMode = tag.contains("RedstoneMode") ? DoorRedstoneMode.fromOrdinal(tag.getInt("RedstoneMode")) : DoorRedstoneMode.DEFAULT;
        accessLevel = tag.contains("AccessLevel") ? DoorAccessLevel.fromOrdinal(tag.getInt("AccessLevel")) : DoorAccessLevel.DEFAULT;
        cardLevelMode = DoorAccessHelper.cardLevelModeFromTag(tag, accessLevel);
        skinReconciled = false;
    }


    public int getSkinIndex() {
        return skinIndex;
    }

    public void setSkinIndex(final int skinIndex) {
        this.skinIndex = Math.floorMod(skinIndex, HbmVerticalBlastDoorBlockItem.SKIN_COUNT);
        skinReconciled = true;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    public void setSkinIndexNoBlockUpdate(final int skinIndex) {
        this.skinIndex = Math.floorMod(skinIndex, HbmVerticalBlastDoorBlockItem.SKIN_COUNT);
        skinReconciled = true;
        setChanged();
    }

    public int cycleSkin() {
        skinIndex = (skinIndex + 1) % HbmVerticalBlastDoorBlockItem.SKIN_COUNT;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
        return skinIndex;
    }

    public DoorRedstoneMode getRedstoneMode() {
        return redstoneMode;
    }

    public void setRedstoneMode(final DoorRedstoneMode redstoneMode) {
        this.redstoneMode = redstoneMode;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    public DoorRedstoneMode cycleRedstoneMode() {
        redstoneMode = redstoneMode.next();
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
        return redstoneMode;
    }


    private void reconcileSkinOnce(@NotNull final Level level,
                                   @NotNull final BlockPos pos,
                                   @NotNull final BlockState state) {
        if (skinReconciled || level.isClientSide) return;
        if (!(state.getBlock() instanceof HbmVerticalBlastDoorBlock)) {
            skinReconciled = true;
            return;
        }

        CustomSkinnedDoorHelper.reconcile(level, pos, state, this);
        skinReconciled = true;
    }


    @Override
    public @NotNull DoorAccessLevel getAccessLevel() {
        return accessLevel;
    }

    @Override
    public void setAccessLevel(@NotNull final DoorAccessLevel accessLevel) {
        this.accessLevel = accessLevel;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    public @NotNull DoorAccessLevel cycleAccessLevel() {
        accessLevel = accessLevel.next();
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
        return accessLevel;
    }

    @Override
    public @NotNull AccessCardReaderCardLevelMode getCardLevelMode() {
        return cardLevelMode;
    }

    @Override
    public void setCardLevelMode(@NotNull final AccessCardReaderCardLevelMode cardLevelMode) {
        this.cardLevelMode = cardLevelMode;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    public @NotNull AccessCardReaderCardLevelMode cycleCardLevelMode() {
        setCardLevelMode(cardLevelMode.next());
        return cardLevelMode;
    }

    @Override
    protected void saveAdditional(@NotNull final CompoundTag tag, @NotNull final HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        autoClose.save(tag);
        tag.putInt("Progress", progress);
        tag.putBoolean("MovementSound", movementSound);
        tag.putInt("SkinIndex", skinIndex);
        tag.putInt("RedstoneMode", redstoneMode.ordinal());
        tag.putInt("AccessLevel", accessLevel.ordinal());
        tag.putString(DoorAccessHelper.CARD_LEVEL_MODE_TAG, cardLevelMode.serializedName());
    }

    @Override
    protected void loadAdditional(@NotNull final CompoundTag tag, @NotNull final HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        loadShared(tag);
        snapProgressToState(getBlockState());
        if (tag.contains("Progress")) {
            progress = Mth.clamp(tag.getInt("Progress"), 0, OPENING_TIME);
            progressPrev = progress;
        }
        movementSound = tag.getBoolean("MovementSound");
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(@NotNull final HolderLookup.Provider registries) {
        final CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public @Nullable ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void handleUpdateTag(@NotNull final CompoundTag tag,
                                @NotNull final HolderLookup.Provider registries) {
        loadShared(tag);
        if (tag.contains("Progress")) {
            progress = Mth.clamp(tag.getInt("Progress"), 0, OPENING_TIME);
            progressPrev = progress;
        }
    }

    @Override
    public void onDataPacket(@NotNull final Connection net,
                             @NotNull final ClientboundBlockEntityDataPacket pkt,
                             @NotNull final HolderLookup.Provider registries) {
        loadShared(pkt.getTag());
    }
}
