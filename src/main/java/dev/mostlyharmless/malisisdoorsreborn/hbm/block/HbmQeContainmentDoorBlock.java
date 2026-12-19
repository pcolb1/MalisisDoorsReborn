package dev.mostlyharmless.malisisdoorsreborn.hbm.block;

import dev.mostlyharmless.malisisdoorsreborn.block.StrengthConfiguredBlock;
import dev.mostlyharmless.malisisdoorsreborn.common.DoorAutoClose;
import dev.mostlyharmless.malisisdoorsreborn.common.DoorRedstoneMode;
import dev.mostlyharmless.malisisdoorsreborn.block.CustomDoorBreakTarget;
import dev.mostlyharmless.malisisdoorsreborn.block.CustomSkinnedDoorTarget;
import dev.mostlyharmless.malisisdoorsreborn.client.render.door.CustomDoorBreakHelper;
import dev.mostlyharmless.malisisdoorsreborn.access.DoorAccessHelper;
import dev.mostlyharmless.malisisdoorsreborn.access.DoorAccessLevel;
import dev.mostlyharmless.malisisdoorsreborn.block.AccessCardReaderCardLevelMode;
import dev.mostlyharmless.malisisdoorsreborn.access.AccessCardDoorTarget;
import dev.mostlyharmless.malisisdoorsreborn.hbm.blockentity.HbmQeContainmentDoorBlockEntity;
import dev.mostlyharmless.malisisdoorsreborn.hbm.item.HbmQeContainmentDoorBlockItem;
import dev.mostlyharmless.malisisdoorsreborn.hbm.item.HbmScrewdriverItem;
import dev.mostlyharmless.malisisdoorsreborn.hbm.item.HbmScrewdriverMode;
import dev.mostlyharmless.malisisdoorsreborn.network.MdrNetwork;
import dev.mostlyharmless.malisisdoorsreborn.registry.MdrBlockEntities;
import dev.mostlyharmless.malisisdoorsreborn.registry.MdrBlocks;
import dev.mostlyharmless.malisisdoorsreborn.registry.MdrItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import net.minecraftforge.client.extensions.common.IClientBlockExtensions;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

@SuppressWarnings("deprecation")
public class HbmQeContainmentDoorBlock extends StrengthConfiguredBlock implements EntityBlock, SimpleWaterloggedBlock, CustomDoorBreakTarget, CustomSkinnedDoorTarget, HbmScrewdriverDoorTarget, AccessCardDoorTarget {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    public static final IntegerProperty X_PART = IntegerProperty.create("x", 0, 2);
    public static final IntegerProperty Y_PART = IntegerProperty.create("y", 0, 2);
    public static final EnumProperty<HbmQeContainmentDoorPart> PART = EnumProperty.create("part", HbmQeContainmentDoorPart.class);
    public static final IntegerProperty SKIN = IntegerProperty.create("skin", 0, 2);

    private static final int ROOT_X_PART = 1;
    private static final int ROOT_Y_PART = 0;
    private static final int WIDTH = 3;
    private static final int HEIGHT = 3;

    public HbmQeContainmentDoorBlock(final Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(OPEN, false)
                .setValue(POWERED, false)
                .setValue(WATERLOGGED, false)
                .setValue(X_PART, ROOT_X_PART)
                .setValue(Y_PART, ROOT_Y_PART)
                .setValue(PART, HbmQeContainmentDoorPart.ROOT)
                .setValue(SKIN, 0));
    }

    @Override
    public void initializeClient(@NotNull final Consumer<IClientBlockExtensions> consumer) {
        CustomDoorBreakHelper.initializeClient(consumer);
    }

    @Override
    public boolean isCustomDoorBreakRoot(@NotNull final BlockState rootState,
                                         final BlockEntity blockEntity) {
        return rootState.getBlock() == this
                && rootState.hasProperty(PART)
                && rootState.getValue(PART) == HbmQeContainmentDoorPart.ROOT
                && blockEntity instanceof HbmQeContainmentDoorBlockEntity;
    }

    @Override
    public BlockPos customDoorBreakRootPos(@NotNull final BlockPos pos,
                                           @NotNull final BlockState state) {
        return rootPos(pos, state);
    }

    @Override
    public AABB customDoorBreakBounds(@NotNull final BlockGetter level,
                                      @NotNull final BlockPos rootPos,
                                      @NotNull final BlockState rootState) {
        final Direction facing = rootState.getValue(FACING);
        final AABB bounds = HbmBreakingOverlayHelper.fullDoorBounds(
                level, rootPos, facing, this, WIDTH, HEIGHT, HbmQeContainmentDoorBlock::partPos
        );
        return HbmBreakingOverlayHelper.directionalSlab(
                bounds, facing, 8.0D / 16.0D
        );
    }

    @Override
    public BlockState customDoorBreakParticleState(@NotNull final Level level,
                                                   @NotNull final BlockPos pos,
                                                   @NotNull final BlockState state) {
        final BlockPos rootPos = rootPos(pos, state);
        return switch (Math.floorMod(skinIndexAt(level, rootPos), HbmQeContainmentDoorBlockItem.SKIN_COUNT)) {
            case 1 -> MdrBlocks.HBM_QE_CONTAINMENT_DOOR_PARTICLE_TREFOIL.get().defaultBlockState();
            case 2 -> MdrBlocks.HBM_QE_CONTAINMENT_DOOR_PARTICLE_TREFOIL_YELLOW.get().defaultBlockState();
            default -> MdrBlocks.HBM_QE_CONTAINMENT_DOOR_PARTICLE_DEFAULT.get().defaultBlockState();
        };
    }

    private int skinIndexAt(@NotNull final BlockGetter level, @NotNull final BlockPos rootPos) {
        final BlockState rootState = level.getBlockState(rootPos);
        final int entitySkin = level.getBlockEntity(rootPos) instanceof final HbmQeContainmentDoorBlockEntity door ? door.getSkinIndex() : 0;
        if (rootState.getBlock() != this || !rootState.hasProperty(SKIN)) return entitySkin;
        final int stateSkin = rootState.getValue(SKIN);
        return stateSkin != 0 || entitySkin == 0 ? stateSkin : entitySkin;
    }

    @Override
    public @NotNull IntegerProperty customDoorSkinProperty() {
        return SKIN;
    }

    @Override
    public int customDoorSkinCount() {
        return HbmQeContainmentDoorBlockItem.SKIN_COUNT;
    }

    @Override
    public @NotNull Iterable<BlockPos> customDoorSkinPartPositions(@NotNull final BlockPos rootPos,
                                                                   @NotNull final BlockState rootState) {
        final List<BlockPos> positions = new ArrayList<>(WIDTH * HEIGHT);
        final Direction facing = rootState.getValue(FACING);
        for (int x = 0; x < WIDTH; x++) {
            for (int y = 0; y < HEIGHT; y++) {
                positions.add(partPos(rootPos, facing, x, y));
            }
        }
        return positions;
    }

    @Override
    public int customDoorEntitySkin(@NotNull final BlockEntity blockEntity) {
        return blockEntity instanceof final HbmQeContainmentDoorBlockEntity doorEntity ? doorEntity.getSkinIndex() : 0;
    }

    @Override
    public void customDoorSetEntitySkin(@NotNull final BlockEntity blockEntity, final int skinIndex) {
        if (blockEntity instanceof final HbmQeContainmentDoorBlockEntity door) {
            door.setSkinIndexNoBlockUpdate(skinIndex);
        }
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN, POWERED, WATERLOGGED, X_PART, Y_PART, PART, SKIN);
    }

    @Override
    public @NotNull RenderShape getRenderShape(@NotNull final BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(final BlockPlaceContext context) {
        final Level level = context.getLevel();
        final BlockPos rootPos = context.getClickedPos();
        final Direction facing = context.getHorizontalDirection().getOpposite();
        if (!canPlaceDoor(level, rootPos, facing, context)) return null;
        return defaultBlockState()
                .setValue(FACING, facing)
                .setValue(WATERLOGGED, level.getFluidState(rootPos).getType() == Fluids.WATER)
                .setValue(SKIN, HbmQeContainmentDoorBlockItem.skinIndexFromStack(context.getItemInHand()));
    }

    @Override
    public @NotNull BlockState updateShape(@NotNull final BlockState state,
                                           @NotNull final Direction direction,
                                           @NotNull final BlockState neighbourState,
                                           @NotNull final LevelAccessor level,
                                           @NotNull final BlockPos pos,
                                           @NotNull final BlockPos neighbourPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, direction, neighbourState, level, pos, neighbourPos);
    }

    @Override
    public @NotNull FluidState getFluidState(@NotNull final BlockState state) {
        return state.getValue(WATERLOGGED)
                ? Fluids.WATER.getSource(false)
                : super.getFluidState(state);
    }

    @Override
    public void setPlacedBy(@NotNull final Level level,
                            @NotNull final BlockPos pos,
                            @NotNull final BlockState state,
                            @Nullable final LivingEntity placer,
                            @NotNull final ItemStack stack) {
        if (!level.isClientSide) {
            final int skinIndex = HbmQeContainmentDoorBlockItem.skinIndexFromStack(stack);
            final DoorRedstoneMode redstoneMode = HbmQeContainmentDoorBlockItem.redstoneModeFromStack(stack);
            final DoorAccessLevel accessLevel = HbmQeContainmentDoorBlockItem.accessLevelFromStack(stack);
            final AccessCardReaderCardLevelMode cardLevelMode = DoorAccessHelper.cardLevelModeFromStack(stack);
            placeDoorParts(level, pos, state.getValue(FACING), state.getValue(OPEN), state.getValue(POWERED), skinIndex);
            if (level.getBlockEntity(pos) instanceof final HbmQeContainmentDoorBlockEntity door) {
                door.setSkinIndex(skinIndex);
                door.setRedstoneMode(redstoneMode);
                door.setAccessLevel(accessLevel);
                door.setCardLevelMode(cardLevelMode);
                DoorAutoClose.applyFromStack(stack, door);
            }
        }
    }

    @Override
    public @NotNull InteractionResult use(@NotNull final BlockState state,
                                          @NotNull final Level level,
                                          @NotNull final BlockPos pos,
                                          @NotNull final Player player,
                                          @NotNull final InteractionHand hand,
                                          @NotNull final BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        final BlockPos rootPos = rootPos(pos, state);
        final BlockState root = level.getBlockState(rootPos);
        if (!(root.getBlock() instanceof final HbmQeContainmentDoorBlock doorBlock)) return InteractionResult.PASS;
        if (isDoorMoving(level, rootPos, root)) return InteractionResult.CONSUME;

        final ItemStack held = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && held.is(MdrItems.HBM_SCREWDRIVER.get())) {
            if (level.getBlockEntity(rootPos) instanceof final HbmQeContainmentDoorBlockEntity accessDoor
                    && !DoorAccessHelper.canOpen(player, accessDoor)) {
                return InteractionResult.CONSUME;
            }
            return doorBlock.applyHbmScrewdriverMode(level, pos, state, player, HbmScrewdriverItem.modeFromStack(held));
        }

        if (level.getBlockEntity(rootPos) instanceof final HbmQeContainmentDoorBlockEntity accessDoor) {
            final InteractionResult accessResult = DoorAccessHelper.handleAccessCardUse(level, rootPos, player, accessDoor, DoorAccessHelper.cardStackForAccessEdit(player, held));
            if (accessResult != InteractionResult.PASS) return accessResult;
            if (!DoorAccessHelper.canOpen(player, accessDoor)) {
                DoorAccessHelper.showAccessLevel(player, accessDoor.getAccessLevel());
                return InteractionResult.CONSUME;
            }
        }

        if (!doorBlock.canManualToggle(level, rootPos)) return InteractionResult.CONSUME;
        doorBlock.setDoorOpen(level, rootPos, !root.getValue(OPEN), player);
        return InteractionResult.CONSUME;
    }

    @Override
    public @NotNull InteractionResult applyAccessCard(@NotNull final Level level,
                                                         @NotNull final BlockPos pos,
                                                         @NotNull final BlockState state,
                                                         @NotNull final Player player,
                                                         @NotNull final ItemStack cardStack) {
        if (level.isClientSide) return InteractionResult.SUCCESS;

        final BlockPos rootPos = rootPos(pos, state);
        final BlockState root = level.getBlockState(rootPos);
        if (root.getBlock() != this) return InteractionResult.PASS;
        if (isDoorMoving(level, rootPos, root)) return InteractionResult.CONSUME;

        if (level.getBlockEntity(rootPos) instanceof final HbmQeContainmentDoorBlockEntity accessDoor) {
            return DoorAccessHelper.handleAccessCardUse(level, rootPos, player, accessDoor, cardStack);
        }

        return InteractionResult.PASS;
    }

    @Override
    public @NotNull InteractionResult applyHbmScrewdriverMode(@NotNull final Level level,
                                                              @NotNull final BlockPos pos,
                                                              @NotNull final BlockState state,
                                                              @NotNull final Player player,
                                                              @NotNull final HbmScrewdriverMode mode) {
        if (mode == HbmScrewdriverMode.CYCLE_AUTO_CLOSE_DURATION) {
            return DoorAutoClose.cycle(level, rootPos(pos, state), player);
        }

        return switch (mode) {
            case CYCLE_DOOR_SKIN -> cycleSkinWithScrewdriver(level, pos, state, player);
            case CYCLE_REDSTONE_BEHAVIOUR -> cycleRedstoneModeWithScrewdriver(level, pos, state, player);
            case CYCLE_CARD_LEVELS -> cycleCardLevelModeWithScrewdriver(level, pos, state, player);
            default -> InteractionResult.PASS;
        };
    }

    private @NotNull InteractionResult cycleCardLevelModeWithScrewdriver(@NotNull final Level level,
                                                                         @NotNull final BlockPos pos,
                                                                         @NotNull final BlockState state,
                                                                         @NotNull final Player player) {
        if (level.isClientSide) return InteractionResult.SUCCESS;

        final BlockPos rootPos = rootPos(pos, state);
        final BlockState root = level.getBlockState(rootPos);
        if (root.getBlock() != this) return InteractionResult.PASS;
        if (isDoorMoving(level, rootPos, root)) return InteractionResult.CONSUME;

        if (level.getBlockEntity(rootPos) instanceof final HbmQeContainmentDoorBlockEntity door) {
            DoorAccessHelper.cycleCardLevelMode(level, rootPos, player, door);
            return InteractionResult.CONSUME;
        }

        return InteractionResult.PASS;
    }

    private @NotNull InteractionResult cycleSkinWithScrewdriver(@NotNull final Level level,
                                                                @NotNull final BlockPos pos,
                                                                @NotNull final BlockState state,
                                                                @NotNull final Player player) {
        if (level.isClientSide) return InteractionResult.SUCCESS;

        final BlockPos rootPos = rootPos(pos, state);
        final BlockState root = level.getBlockState(rootPos);
        if (root.getBlock() != this) return InteractionResult.PASS;
        if (isDoorMoving(level, rootPos, root)) return InteractionResult.CONSUME;

        if (level.getBlockEntity(rootPos) instanceof final HbmQeContainmentDoorBlockEntity door) {
            final int skinIndex = door.cycleSkin();
            updateDoorSkin(level, rootPos, root.getValue(FACING), skinIndex);
            player.displayClientMessage(Component.translatable("tooltip.malisisdoorsreborn.label.skin", HbmQeContainmentDoorBlockItem.skinName(skinIndex)), true);
            playScrewdriverClick(level, rootPos);
            return InteractionResult.CONSUME;
        }

        return InteractionResult.PASS;
    }

    private @NotNull InteractionResult cycleRedstoneModeWithScrewdriver(@NotNull final Level level,
                                                                        @NotNull final BlockPos pos,
                                                                        @NotNull final BlockState state,
                                                                        @NotNull final Player player) {
        if (level.isClientSide) return InteractionResult.SUCCESS;

        final BlockPos rootPos = rootPos(pos, state);
        final BlockState root = level.getBlockState(rootPos);
        if (root.getBlock() != this) return InteractionResult.PASS;
        if (isDoorMoving(level, rootPos, root)) return InteractionResult.CONSUME;

        if (level.getBlockEntity(rootPos) instanceof final HbmQeContainmentDoorBlockEntity door) {
            final DoorRedstoneMode mode = door.cycleRedstoneMode();
            player.displayClientMessage(Component.translatable("tooltip.malisisdoorsreborn.label.redstone", mode.displayName()), true);
            playScrewdriverClick(level, rootPos);
            return InteractionResult.CONSUME;
        }

        return InteractionResult.PASS;
    }

    private static void playScrewdriverClick(@NotNull final Level level,
                                             @NotNull final BlockPos pos) {
        level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.35F, 1.35F);
    }

    @Override
    public void neighborChanged(@NotNull final BlockState state,
                                @NotNull final Level level,
                                @NotNull final BlockPos pos,
                                @NotNull final Block neighbourBlock,
                                @NotNull final BlockPos neighbourPos,
                                final boolean isMoving) {
        if (level.isClientSide) return;

        final BlockPos rootPos = rootPos(pos, state);
        final BlockState root = level.getBlockState(rootPos);
        if (!(root.getBlock() instanceof final HbmQeContainmentDoorBlock doorBlock)) return;
        if (isSameDoorPart(level, neighbourPos, rootPos)) return;

        final boolean powered = doorBlock.hasDoorSignal(level, rootPos, root.getValue(FACING));
        final boolean wasPowered = root.getValue(POWERED);
        if (powered == wasPowered) return;

        if (!(level.getBlockEntity(rootPos) instanceof final HbmQeContainmentDoorBlockEntity door) || door.isMoving(root.getValue(OPEN))) return;
        if (door.getAccessLevel() != DoorAccessLevel.DEFAULT) return;

        doorBlock.setDoorPowered(level, rootPos, powered);
        doorBlock.applyRedstoneChange(level, rootPos, powered, door.getRedstoneMode());
    }

    @Override
    public void onRemove(@NotNull final BlockState state,
                         @NotNull final Level level,
                         @NotNull final BlockPos pos,
                         @NotNull final BlockState newState,
                         final boolean isMoving) {
        if (!level.isClientSide && state.getBlock() != newState.getBlock()) {
            if (state.getValue(PART) == HbmQeContainmentDoorPart.ROOT && newState.is(Blocks.BARRIER)) {
                // Structure templates temporarily use a barrier while replacing block entities.
                scheduleRootReplacementCheck(level, pos, state.getValue(FACING));
            } else {
                removeDoorParts(level, rootPos(pos, state), state.getValue(FACING));
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    public void tick(@NotNull final BlockState state,
                     @NotNull final ServerLevel level,
                     @NotNull final BlockPos pos,
                     @NotNull final RandomSource random) {
        if (state.getValue(PART) != HbmQeContainmentDoorPart.PART) return;

        final BlockPos rootPos = rootPos(pos, state);
        if (!level.isLoaded(rootPos)) {
            level.scheduleTick(pos, this, 20);
            return;
        }

        final BlockState root = level.getBlockState(rootPos);
        if (root.getBlock() != this
                || root.getValue(PART) != HbmQeContainmentDoorPart.ROOT
                || root.getValue(FACING) != state.getValue(FACING)) {
            removeDoorParts(level, rootPos, state.getValue(FACING));
        }
    }

    private void scheduleRootReplacementCheck(@NotNull final Level level,
                                              @NotNull final BlockPos rootPos,
                                              @NotNull final Direction facing) {
        for (int x = 0; x < WIDTH; x++) {
            for (int y = 0; y < HEIGHT; y++) {
                final BlockPos partPos = partPos(rootPos, facing, x, y);
                if (partPos.equals(rootPos) || !level.isLoaded(partPos)) continue;

                final BlockState part = level.getBlockState(partPos);
                if (isDoorPart(part, partPos, rootPos, facing, x, y)) {
                    level.scheduleTick(partPos, this, 1);
                }
            }
        }
    }

    private boolean isDoorPart(@NotNull final BlockState state,
                               @NotNull final BlockPos pos,
                               @NotNull final BlockPos rootPos,
                               @NotNull final Direction facing,
                               final int x,
                               final int y) {
        return state.getBlock() == this
                && state.getValue(PART) == (x == ROOT_X_PART && y == ROOT_Y_PART
                        ? HbmQeContainmentDoorPart.ROOT : HbmQeContainmentDoorPart.PART)
                && state.getValue(FACING) == facing
                && state.getValue(X_PART) == x
                && state.getValue(Y_PART) == y
                && rootPos(pos, state).equals(rootPos);
    }

    @Override
    public boolean onDestroyedByPlayer(@NotNull final BlockState state,
                                       @NotNull final Level level,
                                       @NotNull final BlockPos pos,
                                       @NotNull final Player player,
                                       final boolean willHarvest,
                                       @NotNull final FluidState fluid) {
        if (willHarvest && level instanceof final ServerLevel serverLevel && !player.isCreative()) {
            final BlockPos rootPos = rootPos(pos, state);
            final BlockState root = level.getBlockState(rootPos);
            if (root.getBlock() == this && !pos.equals(rootPos)) {
                // Capture the root drops before removing the door's block entity.
                final List<ItemStack> drops = Block.getDrops(root, serverLevel, rootPos,
                        level.getBlockEntity(rootPos), player, ItemStack.EMPTY);
                final boolean removed = super.onDestroyedByPlayer(state, level, pos, player, true, fluid);
                if (removed) {
                    for (final ItemStack drop : drops) {
                        popResource(level, rootPos, drop);
                    }
                }
                return removed;
            }
        }
        return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
    }

    @Override
    public @NotNull ItemStack getCloneItemStack(@NotNull final BlockGetter level,
                                                @NotNull final BlockPos pos,
                                                @NotNull final BlockState state) {
        final BlockPos rootPos = rootPos(pos, state);
        final DoorRedstoneMode redstoneMode = level.getBlockEntity(rootPos) instanceof final HbmQeContainmentDoorBlockEntity door ? door.getRedstoneMode() : DoorRedstoneMode.DEFAULT;
        final DoorAccessLevel accessLevel = level.getBlockEntity(rootPos) instanceof final HbmQeContainmentDoorBlockEntity door ? door.getAccessLevel() : DoorAccessLevel.DEFAULT;
        final AccessCardReaderCardLevelMode cardLevelMode = level.getBlockEntity(rootPos) instanceof final HbmQeContainmentDoorBlockEntity door ? door.getCardLevelMode() : AccessCardReaderCardLevelMode.defaultValue();
        return DoorAutoClose.copyToStack(HbmQeContainmentDoorBlockItem.stackWithSkinRedstoneAccess(MdrItems.HBM_QE_CONTAINMENT_DOOR.get(), skinIndexAt(level, rootPos), redstoneMode, accessLevel, cardLevelMode), level.getBlockEntity(rootPos));
    }

    @Override
    public @NotNull List<ItemStack> getDrops(@NotNull final BlockState state,
                                             @NotNull final LootParams.Builder builder) {
        if (state.getValue(PART) != HbmQeContainmentDoorPart.ROOT) return List.of();
        final BlockEntity blockEntity = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        final int entitySkin = blockEntity instanceof final HbmQeContainmentDoorBlockEntity doorEntity ? doorEntity.getSkinIndex() : 0;
        final int stateSkin = state.hasProperty(SKIN) ? state.getValue(SKIN) : 0;
        final int skinIndex = stateSkin != 0 || entitySkin == 0 ? stateSkin : entitySkin;
        final DoorRedstoneMode redstoneMode = blockEntity instanceof final HbmQeContainmentDoorBlockEntity doorEntity ? doorEntity.getRedstoneMode() : DoorRedstoneMode.DEFAULT;
        final DoorAccessLevel accessLevel = blockEntity instanceof final HbmQeContainmentDoorBlockEntity doorEntity ? doorEntity.getAccessLevel() : DoorAccessLevel.DEFAULT;
        final AccessCardReaderCardLevelMode cardLevelMode = blockEntity instanceof final HbmQeContainmentDoorBlockEntity doorEntity ? doorEntity.getCardLevelMode() : AccessCardReaderCardLevelMode.defaultValue();
        return List.of(DoorAutoClose.copyToStack(HbmQeContainmentDoorBlockItem.stackWithSkinRedstoneAccess(MdrItems.HBM_QE_CONTAINMENT_DOOR.get(), skinIndex, redstoneMode, accessLevel, cardLevelMode), blockEntity));
    }

    @Override
    public @NotNull VoxelShape getShape(@NotNull final BlockState state,
                                        @NotNull final BlockGetter level,
                                        @NotNull final BlockPos pos,
                                        @NotNull final CollisionContext context) {
        return fullDoorShape(state);
    }

    @Override
    public @NotNull VoxelShape getInteractionShape(@NotNull final BlockState state,
                                                   @NotNull final BlockGetter level,
                                                   @NotNull final BlockPos pos) {
        return fullDoorShape(state);
    }

    @Override
    public boolean isPathfindable(@NotNull final BlockState state,
                                  @NotNull final BlockGetter level,
                                  @NotNull final BlockPos pos,
                                  @NotNull final PathComputationType type) {
        if (type == PathComputationType.LAND) return state.getValue(OPEN);
        return super.isPathfindable(state, level, pos, type);
    }

    @Override
    public @NotNull VoxelShape getCollisionShape(@NotNull final BlockState state,
                                                 @NotNull final BlockGetter level,
                                                 @NotNull final BlockPos pos,
                                                 @NotNull final CollisionContext context) {
        final BlockPos rootPos = rootPos(pos, state);
        final Boolean rootOpen = HbmCollisionHelper.rootOpen(level, rootPos, this);
        if (rootOpen == null) return collisionShapeForPart(state);

        final float progress = level.getBlockEntity(rootPos) instanceof final HbmQeContainmentDoorBlockEntity door
                ? door.getProgress(1.0F)
                : rootOpen ? 1.0F : 0.0F;
        return collisionShapeForPart(state, progress);
    }

    private VoxelShape fullDoorShape(final BlockState state) {
        final Direction facing = state.getValue(FACING);
        final int localX = state.getValue(X_PART) - ROOT_X_PART;
        final int localY = state.getValue(Y_PART) - ROOT_Y_PART;
        VoxelShape shape = Shapes.empty();

        for (int x = 0; x < WIDTH; x++) {
            final int otherLocalX = x - ROOT_X_PART;
            final int acrossOffset = otherLocalX - localX;

            for (int y = 0; y < HEIGHT; y++) {
                final double y1 = y - localY;
                shape = Shapes.or(shape, halfDepthShape(facing, acrossOffset, y1, y1 + 1.0D));
            }
        }

        return shape;
    }

    private VoxelShape collisionShapeForPart(final BlockState state) {
        return collisionShapeForPart(state, state.getValue(OPEN) ? 1.0F : 0.0F);
    }

    private VoxelShape collisionShapeForPart(final BlockState state, final float progress) {
        final Direction facing = state.getValue(FACING);
        final int xPart = state.getValue(X_PART);
        final int localY = state.getValue(Y_PART) - ROOT_Y_PART;
        VoxelShape shape = Shapes.empty();

        if (xPart == 0 || xPart == WIDTH - 1) {
            shape = Shapes.or(shape, sideFrameShape(facing, xPart));
        }
        if (localY == HEIGHT - 1) {
            shape = Shapes.or(shape, halfDepthShape(facing, 0, 0.25D, 1.0D));
        }

        final double raise = Math.max(0.0D, Math.min(1.0D, progress)) * 2.25D;
        final double minY = Math.max(0.0D, raise - localY);
        if (minY < 1.0D) {
            shape = Shapes.or(shape, halfDepthShape(facing, 0, minY, 1.0D));
        }
        return shape;
    }

    private static VoxelShape sideFrameShape(final Direction facing, final int xPart) {
        final boolean minSide = xPart == WIDTH - 1;
        return switch (facing) {
            case NORTH -> minSide
                    ? Shapes.box(0.0D, 0.0D, 0.0D, 0.25D, 1.0D, 0.5D)
                    : Shapes.box(0.75D, 0.0D, 0.0D, 1.0D, 1.0D, 0.5D);
            case SOUTH -> minSide
                    ? Shapes.box(0.75D, 0.0D, 0.5D, 1.0D, 1.0D, 1.0D)
                    : Shapes.box(0.0D, 0.0D, 0.5D, 0.25D, 1.0D, 1.0D);
            case WEST -> minSide
                    ? Shapes.box(0.0D, 0.0D, 0.75D, 0.5D, 1.0D, 1.0D)
                    : Shapes.box(0.0D, 0.0D, 0.0D, 0.5D, 1.0D, 0.25D);
            case EAST -> minSide
                    ? Shapes.box(0.5D, 0.0D, 0.0D, 1.0D, 1.0D, 0.25D)
                    : Shapes.box(0.5D, 0.0D, 0.75D, 1.0D, 1.0D, 1.0D);
            default -> Shapes.block();
        };
    }

    private static VoxelShape halfDepthShape(final Direction facing, final int acrossOffset, final double y1, final double y2) {
        final Direction across = facing.getCounterClockWise();
        final double baseX = across.getStepX() * acrossOffset;
        final double baseZ = across.getStepZ() * acrossOffset;

        return switch (facing) {
            case NORTH -> Shapes.box(baseX, y1, baseZ, baseX + 1.0D, y2, baseZ + 0.5D);
            case SOUTH -> Shapes.box(baseX, y1, baseZ + 0.5D, baseX + 1.0D, y2, baseZ + 1.0D);
            case WEST -> Shapes.box(baseX, y1, baseZ, baseX + 0.5D, y2, baseZ + 1.0D);
            case EAST -> Shapes.box(baseX + 0.5D, y1, baseZ, baseX + 1.0D, y2, baseZ + 1.0D);
            default -> Shapes.block();
        };
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull final BlockPos pos, @NotNull final BlockState state) {
        return state.getValue(PART) == HbmQeContainmentDoorPart.ROOT ? new HbmQeContainmentDoorBlockEntity(pos, state) : null;
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(@NotNull final Level level,
                                                                             @NotNull final BlockState state,
                                                                             @NotNull final BlockEntityType<T> type) {
        if (type != MdrBlockEntities.HBM_QE_CONTAINMENT_DOOR.get()
                || state.getValue(PART) != HbmQeContainmentDoorPart.ROOT) {
            return null;
        }
        if (level.isClientSide) {
            return (lvl, pos, st, be) -> HbmQeContainmentDoorBlockEntity.tickClient(lvl, pos, st, (HbmQeContainmentDoorBlockEntity) be);
        }
        return (lvl, pos, st, be) -> HbmQeContainmentDoorBlockEntity.tickServer(lvl, pos, st, (HbmQeContainmentDoorBlockEntity) be);
    }


    private boolean isSameDoorPart(final Level level, final BlockPos neighbourPos, final BlockPos rootPos) {
        final BlockState neighbour = level.getBlockState(neighbourPos);
        if (neighbour.getBlock() != this) return false;
        return rootPos(neighbourPos, neighbour).equals(rootPos);
    }

    private boolean canPlaceDoor(final LevelAccessor level, final BlockPos rootPos, final Direction facing, final BlockPlaceContext context) {
        for (int x = 0; x < WIDTH; x++) {
            for (int y = 0; y < HEIGHT; y++) {
                final BlockPos partPos = partPos(rootPos, facing, x, y);
                final BlockState existing = level.getBlockState(partPos);
                final FluidState fluid = level.getFluidState(partPos);
                if (!existing.canBeReplaced(context)
                        || (fluid.getType() != Fluids.EMPTY && fluid.getType() != Fluids.WATER)) return false;
            }
        }
        return true;
    }

    private void placeDoorParts(final Level level, final BlockPos rootPos, final Direction facing, final boolean open, final boolean powered, final int skinIndex) {
        final BlockState base = defaultBlockState()
                .setValue(FACING, facing)
                .setValue(OPEN, open)
                .setValue(POWERED, powered)
                .setValue(SKIN, Math.floorMod(skinIndex, HbmQeContainmentDoorBlockItem.SKIN_COUNT));
        for (int x = 0; x < WIDTH; x++) {
            for (int y = 0; y < HEIGHT; y++) {
                final HbmQeContainmentDoorPart part = (x == ROOT_X_PART && y == ROOT_Y_PART) ? HbmQeContainmentDoorPart.ROOT : HbmQeContainmentDoorPart.PART;
                final BlockPos partPos = partPos(rootPos, facing, x, y);
                final boolean waterlogged = level.getFluidState(partPos).getType() == Fluids.WATER;
                level.setBlock(partPos, base
                        .setValue(WATERLOGGED, waterlogged)
                        .setValue(X_PART, x)
                        .setValue(Y_PART, y)
                        .setValue(PART, part), Block.UPDATE_ALL);
            }
        }
    }

    private void removeDoorParts(final Level level, final BlockPos rootPos, final Direction facing) {
        for (int x = 0; x < WIDTH; x++) {
            for (int y = 0; y < HEIGHT; y++) {
                final BlockPos partPos = partPos(rootPos, facing, x, y);
                if (!level.isLoaded(partPos)) continue;

                final BlockState state = level.getBlockState(partPos);
                if (!isDoorPart(state, partPos, rootPos, facing, x, y)) continue;

                level.setBlock(
                        partPos,
                        state.getValue(WATERLOGGED)
                                ? Fluids.WATER.defaultFluidState().createLegacyBlock()
                                : Fluids.EMPTY.defaultFluidState().createLegacyBlock(),
                        Block.UPDATE_ALL
                );
            }
        }
    }

    private void updateDoorSkin(final Level level, final BlockPos rootPos, final Direction facing, final int skinIndex) {
        final int normalisedSkin = Math.floorMod(skinIndex, HbmQeContainmentDoorBlockItem.SKIN_COUNT);
        for (int x = 0; x < WIDTH; x++) {
            for (int y = 0; y < HEIGHT; y++) {
                final BlockPos partPos = partPos(rootPos, facing, x, y);
                BlockState state = level.getBlockState(partPos);
                if (state.getBlock() != this || !state.hasProperty(SKIN)) continue;
                level.setBlock(partPos, state.setValue(SKIN, normalisedSkin), Block.UPDATE_ALL);
            }
        }
    }

    private boolean canManualToggle(@NotNull final Level level,
                                    @NotNull final BlockPos rootPos) {
        if (level.getBlockEntity(rootPos) instanceof final HbmQeContainmentDoorBlockEntity door) {
            if (door.getAccessLevel() != DoorAccessLevel.DEFAULT) return true;
            return door.getRedstoneMode() != DoorRedstoneMode.REDSTONE_ONLY;
        }
        return true;
    }

    private void applyRedstoneChange(@NotNull final Level level,
                                     @NotNull final BlockPos rootPos,
                                     final boolean powered,
                                     @NotNull final DoorRedstoneMode mode) {
        switch (mode) {
            case DEFAULT, REDSTONE_ONLY -> setDoorOpen(level, rootPos, powered, null);
            case ALWAYS_IGNORE -> {}
            case OPEN_WHEN_POWERED -> {
                if (powered) setDoorOpen(level, rootPos, true, null);
            }
            case CLOSE_WHEN_POWERED -> {
                if (powered) setDoorOpen(level, rootPos, false, null);
            }
        }
    }

    private void setDoorPowered(final Level level, final BlockPos rootPos, final boolean powered) {
        updateDoorParts(level, rootPos, level.getBlockState(rootPos).getValue(FACING), powered, null);
    }



    public void closeAutomatically(@NotNull final Level level, @NotNull final BlockPos rootPos) {
        final BlockState root = level.getBlockState(rootPos);
        if (root.getBlock() != this || !root.getValue(OPEN)) return;
        final BlockEntity blockEntity = level.getBlockEntity(rootPos);
        if (blockEntity == null || DoorAutoClose.heldOpen(blockEntity,
                hasDoorSignal(level, rootPos, root.getValue(FACING)))) return;
        setDoorOpen(level, rootPos, false, null);
    }

    private void setDoorOpen(final Level level, final BlockPos rootPos, final boolean open, @Nullable final Player player) {
        final BlockState root = level.getBlockState(rootPos);
        if (root.getValue(OPEN) == open) return;
        DoorAutoClose.transition(level, rootPos, open, player != null, -1);
        final Direction facing = root.getValue(FACING);
        updateDoorParts(level, rootPos, facing, null, open);
        level.gameEvent(player, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, rootPos);
        if (level instanceof final ServerLevel serverLevel) {
            MdrNetwork.sendHbmQeContainmentDoorSound(serverLevel, rootPos, true);
        }
    }

    private void updateDoorParts(final Level level,
                                 final BlockPos rootPos,
                                 final Direction facing,
                                 @Nullable final Boolean powered,
                                 @Nullable final Boolean open) {
        for (int x = 0; x < WIDTH; x++) {
            for (int y = 0; y < HEIGHT; y++) {
                final BlockPos partPos = partPos(rootPos, facing, x, y);
                BlockState state = level.getBlockState(partPos);
                if (state.getBlock() != this) continue;
                if (powered != null) state = state.setValue(POWERED, powered);
                if (open != null) state = state.setValue(OPEN, open);
                level.setBlock(partPos, state, Block.UPDATE_ALL);
            }
        }
    }

    private static boolean isDoorMoving(final Level level, final BlockPos rootPos, final BlockState root) {
        if (level.getBlockEntity(rootPos) instanceof final HbmQeContainmentDoorBlockEntity door) {
            return door.isMoving(root.getValue(OPEN));
        }
        return false;
    }

    private boolean hasDoorSignal(final Level level, final BlockPos rootPos, final Direction facing) {
        for (int x = 0; x < WIDTH; x++) {
            for (int y = 0; y < HEIGHT; y++) {
                if (level.hasNeighborSignal(partPos(rootPos, facing, x, y))) return true;
            }
        }
        return false;
    }

    public static BlockPos rootPos(final BlockPos pos, final BlockState state) {
        final Direction across = state.getValue(FACING).getCounterClockWise();
        final int localX = state.getValue(X_PART) - ROOT_X_PART;
        final int localY = state.getValue(Y_PART) - ROOT_Y_PART;
        return pos.relative(across, -localX).below(localY);
    }

    public static BlockPos partPos(final BlockPos rootPos, final Direction facing, final int xPart, final int yPart) {
        final Direction across = facing.getCounterClockWise();
        final int localX = xPart - ROOT_X_PART;
        return rootPos.relative(across, localX).above(yPart - ROOT_Y_PART);
    }

    public enum HbmQeContainmentDoorPart implements StringRepresentable {
        ROOT("root"),
        PART("part");

        private final String name;

        HbmQeContainmentDoorPart(final String name) {
            this.name = name;
        }

        @Override
        public @NotNull String getSerializedName() {
            return name;
        }
    }
}
