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
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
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

    private void loadShared(@NotNull final ValueInput input) {
        autoClose.load(input);
        skinIndex = Math.floorMod(input.getIntOr("SkinIndex", 0), HbmVerticalBlastDoorBlockItem.SKIN_COUNT);
        redstoneMode = DoorRedstoneMode.fromOrdinal(input.getIntOr("RedstoneMode", 0));
        accessLevel = DoorAccessLevel.fromOrdinal(input.getIntOr("AccessLevel", 0));
        cardLevelMode = DoorAccessHelper.cardLevelModeFromInput(input, accessLevel);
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
        if (skinReconciled || level.isClientSide()) return;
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
    protected void saveAdditional(@NotNull final ValueOutput output) {
        super.saveAdditional(output);
        autoClose.save(output);
        output.putInt("Progress", progress);
        output.putBoolean("MovementSound", movementSound);
        output.putInt("SkinIndex", skinIndex);
        output.putInt("RedstoneMode", redstoneMode.ordinal());
        output.putInt("AccessLevel", accessLevel.ordinal());
        output.putString(DoorAccessHelper.CARD_LEVEL_MODE_TAG, cardLevelMode.serializedName());
    }

    @Override
    protected void loadAdditional(@NotNull final ValueInput input) {
        super.loadAdditional(input);
        loadShared(input);
        snapProgressToState(getBlockState());
        loadProgress(input);
        movementSound = input.getBooleanOr("MovementSound", false);
    }

    private void loadProgress(@NotNull final ValueInput input) {
        progress = Math.clamp(input.getIntOr("Progress", progress), 0, OPENING_TIME);
        progressPrev = progress;
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(@NotNull final HolderGetter.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public void handleUpdateTag(@NotNull final ValueInput input) {
        loadShared(input);
        loadProgress(input);
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
