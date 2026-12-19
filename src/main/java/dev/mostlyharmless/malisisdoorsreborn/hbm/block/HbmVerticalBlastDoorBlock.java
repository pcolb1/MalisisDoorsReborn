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
import dev.mostlyharmless.malisisdoorsreborn.hbm.blockentity.HbmVerticalBlastDoorBlockEntity;
import dev.mostlyharmless.malisisdoorsreborn.hbm.item.HbmVerticalBlastDoorBlockItem;
import dev.mostlyharmless.malisisdoorsreborn.hbm.item.HbmScrewdriverItem;
import dev.mostlyharmless.malisisdoorsreborn.hbm.item.HbmScrewdriverMode;
import dev.mostlyharmless.malisisdoorsreborn.core.MdrDefaults;
import dev.mostlyharmless.malisisdoorsreborn.network.MdrNetwork;
import dev.mostlyharmless.malisisdoorsreborn.registry.MdrBlockEntities;
import dev.mostlyharmless.malisisdoorsreborn.registry.MdrItems;
import dev.mostlyharmless.malisisdoorsreborn.registry.MdrBlocks;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
public class HbmVerticalBlastDoorBlock extends StrengthConfiguredBlock implements EntityBlock, SimpleWaterloggedBlock, CustomDoorBreakTarget, CustomSkinnedDoorTarget, HbmScrewdriverDoorTarget, AccessCardDoorTarget {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    public static final IntegerProperty Y_PART = IntegerProperty.create("y", 0, 6);
    public static final EnumProperty<HbmVerticalBlastDoorPart> PART = EnumProperty.create("part", HbmVerticalBlastDoorPart.class);
    public static final IntegerProperty SKIN = IntegerProperty.create("skin", 0, 2);

    private static final int WIDTH = 1;
    private static final int HEIGHT = 7;

    public HbmVerticalBlastDoorBlock(final Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(OPEN, false)
                .setValue(POWERED, false)
                .setValue(WATERLOGGED, false)
                .setValue(Y_PART, 0)
                .setValue(PART, HbmVerticalBlastDoorPart.ROOT)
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
                && rootState.getValue(PART) == HbmVerticalBlastDoorPart.ROOT
                && blockEntity instanceof HbmVerticalBlastDoorBlockEntity;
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
        return HbmBreakingOverlayHelper.fullDoorBounds(
                level, rootPos, facing, this, WIDTH, HEIGHT, HbmVerticalBlastDoorBlock::partPos
        );
    }

    @Override
    public BlockState customDoorBreakParticleState(@NotNull final Level level,
                                                   @NotNull final BlockPos pos,
                                                   @NotNull final BlockState state) {
        return MdrBlocks.HBM_VERTICAL_BLAST_DOOR_PARTICLE_DEFAULT.get().defaultBlockState();
    }

    private int skinIndexAt(@NotNull final BlockGetter level, @NotNull final BlockPos rootPos) {
        final BlockState rootState = level.getBlockState(rootPos);
        final int entitySkin = level.getBlockEntity(rootPos) instanceof final HbmVerticalBlastDoorBlockEntity door ? door.getSkinIndex() : 0;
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
        return HbmVerticalBlastDoorBlockItem.SKIN_COUNT;
    }

    @Override
    public @NotNull Iterable<BlockPos> customDoorSkinPartPositions(@NotNull final BlockPos rootPos,
                                                                   @NotNull final BlockState rootState) {
        final List<BlockPos> positions = new ArrayList<>(WIDTH * HEIGHT);
        for (int y = 0; y < HEIGHT; y++) {
            positions.add(rootPos.above(y));
        }
        return positions;
    }

    @Override
    public int customDoorEntitySkin(@NotNull final BlockEntity blockEntity) {
        return blockEntity instanceof final HbmVerticalBlastDoorBlockEntity doorEntity ? doorEntity.getSkinIndex() : 0;
    }

    @Override
    public void customDoorSetEntitySkin(@NotNull final BlockEntity blockEntity, final int skinIndex) {
        if (blockEntity instanceof final HbmVerticalBlastDoorBlockEntity door) {
            door.setSkinIndexNoBlockUpdate(skinIndex);
        }
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN, POWERED, WATERLOGGED, Y_PART, PART, SKIN);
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
        if (!canPlaceDoor(level, rootPos, context) || !canJoinWidth(level, rootPos, facing)) return null;
        return defaultBlockState()
                .setValue(FACING, facing)
                .setValue(WATERLOGGED, level.getFluidState(rootPos).getType() == Fluids.WATER)
                .setValue(SKIN, HbmVerticalBlastDoorBlockItem.skinIndexFromStack(context.getItemInHand()));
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
            final int skinIndex = HbmVerticalBlastDoorBlockItem.skinIndexFromStack(stack);
            final DoorRedstoneMode redstoneMode = HbmVerticalBlastDoorBlockItem.redstoneModeFromStack(stack);
            final DoorAccessLevel accessLevel = HbmVerticalBlastDoorBlockItem.accessLevelFromStack(stack);
            final AccessCardReaderCardLevelMode cardLevelMode = DoorAccessHelper.cardLevelModeFromStack(stack);
            placeDoorParts(level, pos, state.getValue(FACING), state.getValue(OPEN), state.getValue(POWERED), skinIndex);
            if (level.getBlockEntity(pos) instanceof final HbmVerticalBlastDoorBlockEntity door) {
                door.setSkinIndex(skinIndex);
                door.setRedstoneMode(redstoneMode);
                door.setAccessLevel(accessLevel);
                door.setCardLevelMode(cardLevelMode);
                DoorAutoClose.applyFromStack(stack, door);
            }
            final List<BlockPos> roots = connectedRoots(level, pos);
            if (level.getBlockEntity(pos) instanceof final HbmVerticalBlastDoorBlockEntity door) {
                for (BlockPos member : roots) {
                    if (member.equals(pos)) continue;
                    if (level.getBlockEntity(member) instanceof final HbmVerticalBlastDoorBlockEntity neighbour) {
                        final int inheritedSkin = skinIndexAt(level, member);
                        door.setSkinIndex(inheritedSkin);
                        updateDoorSkin(level, pos, state.getValue(FACING), inheritedSkin);
                        DoorAutoClose.copySetting(neighbour, door);
                        break;
                    }
                }
            }
            if (!roots.isEmpty() && !groupMoving(level, roots)) {
                for (BlockPos member : roots) {
                    if (level.getBlockState(member).getValue(OPEN)) {
                        setDoorOpen(level, pos, true, null);
                        break;
                    }
                }
            }
            level.scheduleTick(pos, this, 1);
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
        if (!(root.getBlock() instanceof final HbmVerticalBlastDoorBlock doorBlock)) return InteractionResult.PASS;
        if (isDoorMoving(level, rootPos, root)) return InteractionResult.CONSUME;

        final ItemStack held = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && held.is(MdrItems.HBM_SCREWDRIVER.get())) {
            if (level.getBlockEntity(rootPos) instanceof final HbmVerticalBlastDoorBlockEntity accessDoor
                    && !DoorAccessHelper.canOpen(player, accessDoor)) {
                return InteractionResult.CONSUME;
            }
            return doorBlock.applyHbmScrewdriverMode(level, pos, state, player, HbmScrewdriverItem.modeFromStack(held));
        }

        if (level.getBlockEntity(rootPos) instanceof final HbmVerticalBlastDoorBlockEntity accessDoor) {
            final InteractionResult accessResult = DoorAccessHelper.handleAccessCardUse(level, rootPos, player, accessDoor, DoorAccessHelper.cardStackForAccessEdit(player, held));
            if (accessResult != InteractionResult.PASS) {
                scheduleGroupRefresh(level, rootPos, root.getValue(FACING));
                return accessResult;
            }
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

        if (level.getBlockEntity(rootPos) instanceof final HbmVerticalBlastDoorBlockEntity accessDoor) {
            final InteractionResult result = DoorAccessHelper.handleAccessCardUse(level, rootPos, player, accessDoor, cardStack);
            if (result != InteractionResult.PASS) scheduleGroupRefresh(level, rootPos, root.getValue(FACING));
            return result;
        }

        return InteractionResult.PASS;
    }

    @Override
    public @NotNull InteractionResult applyHbmScrewdriverMode(@NotNull final Level level,
                                                              @NotNull final BlockPos pos,
                                                              @NotNull final BlockState state,
                                                              @NotNull final Player player,
                                                              @NotNull final HbmScrewdriverMode mode) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        final BlockPos root = rootPos(pos, state);
        if (!(level.getBlockEntity(root) instanceof final HbmVerticalBlastDoorBlockEntity door)
                || !DoorAccessHelper.canOpen(player, door) || door.isMoving(door.getBlockState().getValue(OPEN))) {
            return InteractionResult.CONSUME;
        }
        if (mode == HbmScrewdriverMode.CYCLE_AUTO_CLOSE_DURATION) {
            final List<BlockPos> roots = connectedRoots(level, root);
            if (roots.isEmpty() || groupMoving(level, roots)) return InteractionResult.CONSUME;
            final InteractionResult result = DoorAutoClose.cycle(level, root, player);
            for (BlockPos member : roots) {
                if (!member.equals(root) && level.getBlockEntity(member) instanceof final HbmVerticalBlastDoorBlockEntity neighbour) {
                    DoorAutoClose.copySetting(door, neighbour);
                }
            }
            return result;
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

        if (level.getBlockEntity(rootPos) instanceof final HbmVerticalBlastDoorBlockEntity door) {
            DoorAccessHelper.cycleCardLevelMode(level, rootPos, player, door);
            scheduleGroupRefresh(level, rootPos, root.getValue(FACING));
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

        if (level.getBlockEntity(rootPos) instanceof HbmVerticalBlastDoorBlockEntity) {
            final List<BlockPos> roots = connectedRoots(level, rootPos);
            if (roots.isEmpty() || groupMoving(level, roots)) return InteractionResult.CONSUME;
            final int skinIndex = (skinIndexAt(level, rootPos) + 1) % HbmVerticalBlastDoorBlockItem.SKIN_COUNT;
            for (BlockPos member : roots) {
                if (level.getBlockEntity(member) instanceof final HbmVerticalBlastDoorBlockEntity neighbour) {
                    neighbour.setSkinIndex(skinIndex);
                    updateDoorSkin(level, member, root.getValue(FACING), skinIndex);
                }
            }
            player.displayClientMessage(Component.translatable("tooltip.malisisdoorsreborn.label.skin", HbmVerticalBlastDoorBlockItem.skinName(skinIndex)), true);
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

        if (level.getBlockEntity(rootPos) instanceof final HbmVerticalBlastDoorBlockEntity door) {
            // Discover the entire assembly before changing its compatibility settings.
            final List<BlockPos> roots = connectedRoots(level, rootPos);
            if (roots.isEmpty() || groupMoving(level, roots)) return InteractionResult.CONSUME;
            final DoorRedstoneMode mode = door.getRedstoneMode().next();
            for (BlockPos member : roots) {
                if (level.getBlockEntity(member) instanceof final HbmVerticalBlastDoorBlockEntity neighbour) {
                    neighbour.setRedstoneMode(mode);
                }
            }
            for (BlockPos member : roots) {
                scheduleGroupRefresh(level, member, root.getValue(FACING));
            }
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
        if (isSameDoorPart(level, neighbourPos, rootPos)) return;
        if (level.getBlockState(rootPos).getBlock() == this) level.scheduleTick(rootPos, this, 1);
    }

    @Override
    public void onRemove(@NotNull final BlockState state,
                         @NotNull final Level level,
                         @NotNull final BlockPos pos,
                         @NotNull final BlockState newState,
                         final boolean isMoving) {
        if (!level.isClientSide && state.getBlock() != newState.getBlock()) {
            if (state.getValue(PART) == HbmVerticalBlastDoorPart.ROOT && newState.is(Blocks.BARRIER)) {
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
        if (state.getValue(PART) == HbmVerticalBlastDoorPart.ROOT) {
            refreshRedstone(level, pos);
            return;
        }
        final BlockPos rootPos = rootPos(pos, state);
        if (!level.isLoaded(rootPos)) {
            level.scheduleTick(pos, this, 20);
            return;
        }
        final BlockState root = level.getBlockState(rootPos);
        if (root.getBlock() != this
                || root.getValue(PART) != HbmVerticalBlastDoorPart.ROOT
                || root.getValue(FACING) != state.getValue(FACING)) {
            removeDoorParts(level, rootPos, state.getValue(FACING));
        }
    }

    private void scheduleRootReplacementCheck(@NotNull final Level level,
                                              @NotNull final BlockPos rootPos,
                                              @NotNull final Direction facing) {
        for (int y = 0; y < HEIGHT; y++) {
            final BlockPos partPos = rootPos.above(y);
            if (partPos.equals(rootPos) || !level.isLoaded(partPos)) continue;
            final BlockState part = level.getBlockState(partPos);
            if (isDoorPart(part, partPos, rootPos, facing, y)) {
                level.scheduleTick(partPos, this, 1);
            }
        }
    }

    private boolean isDoorPart(final BlockState state, final BlockPos pos,
                               final BlockPos rootPos, final Direction facing,
                               final int y) {
        return state.getBlock() == this
                && state.getValue(PART) == (y == 0 ? HbmVerticalBlastDoorPart.ROOT : HbmVerticalBlastDoorPart.PART)
                && state.getValue(FACING) == facing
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
        final DoorRedstoneMode redstoneMode = level.getBlockEntity(rootPos) instanceof final HbmVerticalBlastDoorBlockEntity door ? door.getRedstoneMode() : DoorRedstoneMode.DEFAULT;
        final DoorAccessLevel accessLevel = level.getBlockEntity(rootPos) instanceof final HbmVerticalBlastDoorBlockEntity door ? door.getAccessLevel() : DoorAccessLevel.DEFAULT;
        final AccessCardReaderCardLevelMode cardLevelMode = level.getBlockEntity(rootPos) instanceof final HbmVerticalBlastDoorBlockEntity door ? door.getCardLevelMode() : AccessCardReaderCardLevelMode.defaultValue();
        return DoorAutoClose.copyToStack(HbmVerticalBlastDoorBlockItem.stackWithSkinRedstoneAccess(MdrItems.HBM_VERTICAL_BLAST_DOOR.get(), skinIndexAt(level, rootPos), redstoneMode, accessLevel, cardLevelMode), level.getBlockEntity(rootPos));
    }

    @Override
    public @NotNull List<ItemStack> getDrops(@NotNull final BlockState state,
                                             @NotNull final LootParams.Builder builder) {
        if (state.getValue(PART) != HbmVerticalBlastDoorPart.ROOT) return List.of();
        final BlockEntity blockEntity = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        final int entitySkin = blockEntity instanceof final HbmVerticalBlastDoorBlockEntity doorEntity ? doorEntity.getSkinIndex() : 0;
        final int stateSkin = state.hasProperty(SKIN) ? state.getValue(SKIN) : 0;
        final int skinIndex = stateSkin != 0 || entitySkin == 0 ? stateSkin : entitySkin;
        final DoorRedstoneMode redstoneMode = blockEntity instanceof final HbmVerticalBlastDoorBlockEntity doorEntity ? doorEntity.getRedstoneMode() : DoorRedstoneMode.DEFAULT;
        final DoorAccessLevel accessLevel = blockEntity instanceof final HbmVerticalBlastDoorBlockEntity doorEntity ? doorEntity.getAccessLevel() : DoorAccessLevel.DEFAULT;
        final AccessCardReaderCardLevelMode cardLevelMode = blockEntity instanceof final HbmVerticalBlastDoorBlockEntity doorEntity ? doorEntity.getCardLevelMode() : AccessCardReaderCardLevelMode.defaultValue();
        return List.of(DoorAutoClose.copyToStack(HbmVerticalBlastDoorBlockItem.stackWithSkinRedstoneAccess(MdrItems.HBM_VERTICAL_BLAST_DOOR.get(), skinIndex, redstoneMode, accessLevel, cardLevelMode), blockEntity));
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
        if (type == PathComputationType.LAND) return collisionShapeForPart(state, level, pos).isEmpty();
        return super.isPathfindable(state, level, pos, type);
    }

    @Override
    public @NotNull VoxelShape getCollisionShape(@NotNull final BlockState state,
                                                 @NotNull final BlockGetter level,
                                                 @NotNull final BlockPos pos,
                                                 @NotNull final CollisionContext context) {
        return collisionShapeForPart(state, level, pos);
    }

    private VoxelShape fullDoorShape(final BlockState state) {
        final int y = state.getValue(Y_PART);
        return Shapes.box(0.0D, -y, 0.0D, 1.0D, HEIGHT - y, 1.0D);
    }

    private VoxelShape collisionShapeForPart(@NotNull final BlockState state,
                                             @NotNull final BlockGetter level,
                                             @NotNull final BlockPos pos) {
        final int y = state.getValue(Y_PART);
        if (y == 0 || y == HEIGHT - 1) return Shapes.block();
        final BlockPos root = rootPos(pos, state);
        final float progress = level.getBlockEntity(root) instanceof final HbmVerticalBlastDoorBlockEntity door
                ? door.getProgress(1.0F) : state.getValue(OPEN) ? 1.0F : 0.0F;
        final double minY = Math.max(0.0D, 1.0D + 5.0D * progress - y);
        if (minY >= 1.0D) return Shapes.empty();
        if (minY <= 0.0D) return Shapes.block();
        return Shapes.box(0.0D, minY, 0.0D, 1.0D, 1.0D, 1.0D);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull final BlockPos pos, @NotNull final BlockState state) {
        return state.getValue(PART) == HbmVerticalBlastDoorPart.ROOT ? new HbmVerticalBlastDoorBlockEntity(pos, state) : null;
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(@NotNull final Level level,
                                                                             @NotNull final BlockState state,
                                                                             @NotNull final BlockEntityType<T> type) {
        if (type != MdrBlockEntities.HBM_VERTICAL_BLAST_DOOR.get()
                || state.getValue(PART) != HbmVerticalBlastDoorPart.ROOT) {
            return null;
        }
        if (level.isClientSide) {
            return (lvl, pos, st, be) -> HbmVerticalBlastDoorBlockEntity.tickClient(lvl, pos, st, (HbmVerticalBlastDoorBlockEntity) be);
        }
        return (lvl, pos, st, be) -> HbmVerticalBlastDoorBlockEntity.tickServer(lvl, pos, st, (HbmVerticalBlastDoorBlockEntity) be);
    }


    private boolean isSameDoorPart(final Level level, final BlockPos neighbourPos, final BlockPos rootPos) {
        if (!level.isLoaded(neighbourPos)) return false;
        final BlockState neighbour = level.getBlockState(neighbourPos);
        if (neighbour.getBlock() != this) return false;
        return rootPos(neighbourPos, neighbour).equals(rootPos);
    }

    private boolean canPlaceDoor(final LevelAccessor level, final BlockPos rootPos, final BlockPlaceContext context) {
        for (int y = 0; y < HEIGHT; y++) {
            final BlockPos partPos = rootPos.above(y);
            if (level.isOutsideBuildHeight(partPos)) return false;
            final BlockState existing = level.getBlockState(partPos);
            final FluidState fluid = level.getFluidState(partPos);
            if (!existing.canBeReplaced(context)
                    || (fluid.getType() != Fluids.EMPTY && fluid.getType() != Fluids.WATER)) return false;
        }
        return true;
    }

    private void placeDoorParts(final Level level, final BlockPos rootPos, final Direction facing, final boolean open, final boolean powered, final int skinIndex) {
        final BlockState base = defaultBlockState()
                .setValue(FACING, facing)
                .setValue(OPEN, open)
                .setValue(POWERED, powered)
                .setValue(SKIN, Math.floorMod(skinIndex, HbmVerticalBlastDoorBlockItem.SKIN_COUNT));
        for (int y = 0; y < HEIGHT; y++) {
            final HbmVerticalBlastDoorPart part = (y == 0) ? HbmVerticalBlastDoorPart.ROOT : HbmVerticalBlastDoorPart.PART;
            final BlockPos partPos = rootPos.above(y);
            final boolean waterlogged = level.getFluidState(partPos).getType() == Fluids.WATER;
            level.setBlock(partPos, base
                    .setValue(WATERLOGGED, waterlogged)
                    .setValue(Y_PART, y)
                    .setValue(PART, part), Block.UPDATE_ALL);
        }
    }

    private void removeDoorParts(final Level level, final BlockPos rootPos, final Direction facing) {
        for (int y = 0; y < HEIGHT; y++) {
            final BlockPos partPos = rootPos.above(y);
            if (!level.isLoaded(partPos)) continue;
            final BlockState state = level.getBlockState(partPos);
            if (isDoorPart(state, partPos, rootPos, facing, y)) {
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
        final int normalisedSkin = Math.floorMod(skinIndex, HbmVerticalBlastDoorBlockItem.SKIN_COUNT);
        for (int y = 0; y < HEIGHT; y++) {
            final BlockPos partPos = rootPos.above(y);
            final BlockState state = level.getBlockState(partPos);
            if (!isDoorPart(state, partPos, rootPos, facing, y) || state.getValue(SKIN) == normalisedSkin) continue;
            level.setBlock(partPos, state.setValue(SKIN, normalisedSkin), Block.UPDATE_CLIENTS);
        }
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    private boolean canManualToggle(@NotNull final Level level,
                                    @NotNull final BlockPos rootPos) {
        if (level.getBlockEntity(rootPos) instanceof final HbmVerticalBlastDoorBlockEntity door) {
            if (door.getAccessLevel() != DoorAccessLevel.DEFAULT) return true;
            return door.getRedstoneMode() != DoorRedstoneMode.REDSTONE_ONLY;
        }
        return true;
    }

    private void scheduleGroupRefresh(final Level level, final BlockPos root, final Direction facing) {
        level.scheduleTick(root, this, 1);
        final Direction side = facing.getClockWise();
        for (Direction direction : List.of(side, side.getOpposite())) {
            final BlockPos adjacent = root.relative(direction);
            if (alignedRoot(level, adjacent, facing)) level.scheduleTick(adjacent, this, 1);
        }
    }

    private boolean alignedRoot(final Level level, final BlockPos pos, final Direction facing) {
        if (!level.isLoaded(pos)) return false;
        final BlockState state = level.getBlockState(pos);
        return state.getBlock() == this && state.getValue(PART) == HbmVerticalBlastDoorPart.ROOT
                && state.getValue(FACING) == facing;
    }

    private boolean canJoinWidth(final Level level, final BlockPos root, final Direction facing) {
        int count = 1;
        final Direction side = facing.getClockWise();
        for (Direction direction : List.of(side, side.getOpposite())) {
            for (int i = 1; i <= MdrDefaults.VERTICAL_BLAST_DOOR_MAX_CONNECTED_WIDTH; i++) {
                if (!alignedRoot(level, root.relative(direction, i), facing)) break;
                if (++count > MdrDefaults.VERTICAL_BLAST_DOOR_MAX_CONNECTED_WIDTH) return false;
            }
        }
        return true;
    }

    private boolean completeColumn(final Level level, final BlockPos root, final Direction facing) {
        for (int y = 0; y < HEIGHT; y++) {
            final BlockPos pos = root.above(y);
            if (!isDoorPart(level.getBlockState(pos), pos, root, facing, y)) return false;
        }
        return true;
    }

    private boolean compatibleRoot(final Level level, final BlockPos pos, final Direction facing,
                                   final HbmVerticalBlastDoorBlockEntity origin) {
        return alignedRoot(level, pos, facing)
                && completeColumn(level, pos, facing)
                && level.getBlockEntity(pos) instanceof final HbmVerticalBlastDoorBlockEntity door
                && door.getAccessLevel() == origin.getAccessLevel()
                && door.getCardLevelMode() == origin.getCardLevelMode()
                && door.getRedstoneMode() == origin.getRedstoneMode();
    }

    private List<BlockPos> connectedRoots(final Level level, final BlockPos root) {
        if (!(level.getBlockEntity(root) instanceof final HbmVerticalBlastDoorBlockEntity origin)) return List.of();
        final Direction facing = origin.getBlockState().getValue(FACING);
        if (!alignedRoot(level, root, facing) || !completeColumn(level, root, facing)) return List.of();
        final Direction side = facing.getClockWise();
        final List<BlockPos> roots = new ArrayList<>();
        roots.add(root);
        for (Direction direction : List.of(side.getOpposite(), side)) {
            for (int i = 1; i <= MdrDefaults.VERTICAL_BLAST_DOOR_MAX_CONNECTED_WIDTH; i++) {
                final BlockPos candidate = root.relative(direction, i);
                if (!compatibleRoot(level, candidate, facing, origin)) break;
                if (roots.size() >= MdrDefaults.VERTICAL_BLAST_DOOR_MAX_CONNECTED_WIDTH) return List.of();
                if (direction == side) roots.add(candidate);
                else roots.add(0, candidate);
            }
        }
        return roots;
    }

    private boolean groupMoving(final Level level, final List<BlockPos> roots) {
        for (BlockPos root : roots) {
            if (isDoorMoving(level, root, level.getBlockState(root))) return true;
        }
        return false;
    }

    private boolean groupPowered(final Level level, final List<BlockPos> roots) {
        for (BlockPos root : roots) {
            for (int y = 0; y < HEIGHT; y++) {
                final BlockPos pos = root.above(y);
                for (Direction direction : Direction.values()) {
                    final BlockPos neighbour = pos.relative(direction);
                    if (level.isLoaded(neighbour) && level.getSignal(neighbour, direction) > 0) return true;
                }
            }
        }
        return false;
    }

    private void refreshRedstone(final Level level, final BlockPos root) {
        if (!(level.getBlockEntity(root) instanceof final HbmVerticalBlastDoorBlockEntity door)
                || door.getAccessLevel() != DoorAccessLevel.DEFAULT) return;
        final List<BlockPos> roots = connectedRoots(level, root);
        if (roots.isEmpty() || groupMoving(level, roots)) return;
        final boolean powered = groupPowered(level, roots);
        boolean changed = false;
        for (BlockPos member : roots) {
            if (level.getBlockState(member).getValue(POWERED) != powered) {
                updateDoorParts(level, member, powered, null);
                changed = true;
            }
        }
        if (!changed) return;
        switch (door.getRedstoneMode()) {
            case DEFAULT, REDSTONE_ONLY -> setDoorOpen(level, root, powered, null);
            case ALWAYS_IGNORE -> {}
            case OPEN_WHEN_POWERED -> { if (powered) setDoorOpen(level, root, true, null); }
            case CLOSE_WHEN_POWERED -> { if (powered) setDoorOpen(level, root, false, null); }
        }
    }

    public void closeAutomatically(@NotNull final Level level, @NotNull final BlockPos root) {
        if (!(level.getBlockEntity(root) instanceof final HbmVerticalBlastDoorBlockEntity be)) return;

        final List<BlockPos> roots = connectedRoots(level, root);
        if (roots.isEmpty() || groupMoving(level, roots)) return;
        if (DoorAutoClose.heldOpen(be, groupPowered(level, roots))) return;

        setDoorOpen(level, root, false, null);
    }

    private void setDoorOpen(final Level level, final BlockPos root, final boolean open, @Nullable final Player player) {
        final List<BlockPos> roots = connectedRoots(level, root);
        if (roots.isEmpty() || groupMoving(level, roots)) return;
        if (player != null) {
            for (BlockPos member : roots) {
                if (!(level.getBlockEntity(member) instanceof final HbmVerticalBlastDoorBlockEntity door)
                        || !DoorAccessHelper.canOpen(player, door) || !canManualToggle(level, member)) return;
            }
        }
        BlockPos soundRoot = null;
        for (BlockPos member : roots) {
            final BlockState state = level.getBlockState(member);
            if (state.getValue(OPEN) == open) continue;
            DoorAutoClose.transition(level, member, open, player != null, -1);
            updateDoorParts(level, member, null, open);
            if (soundRoot == null) soundRoot = member;
            level.gameEvent(player, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, member);
        }
        if (soundRoot != null && level instanceof final ServerLevel serverLevel
                && level.getBlockEntity(soundRoot) instanceof final HbmVerticalBlastDoorBlockEntity door) {
            door.markMovementSound();
            MdrNetwork.sendHbmVerticalBlastDoorSound(serverLevel, soundRoot, true);
        }
    }

    private void updateDoorParts(final Level level, final BlockPos root,
                                 @Nullable final Boolean powered, @Nullable final Boolean open) {
        final Direction facing = level.getBlockState(root).getValue(FACING);
        for (int y = 0; y < HEIGHT; y++) {
            final BlockPos pos = root.above(y);
            final BlockState state = level.getBlockState(pos);
            if (!isDoorPart(state, pos, root, facing, y)) continue;
            BlockState next = state;
            if (powered != null) next = next.setValue(POWERED, powered);
            if (open != null) next = next.setValue(OPEN, open);
            if (next != state) level.setBlock(pos, next, Block.UPDATE_CLIENTS);
        }
    }

    private static boolean isDoorMoving(final Level level, final BlockPos rootPos, final BlockState root) {
        return level.getBlockEntity(rootPos) instanceof final HbmVerticalBlastDoorBlockEntity door
                && door.isMoving(root.getValue(OPEN));
    }

    public static BlockPos rootPos(final BlockPos pos, final BlockState state) {
        return pos.below(state.getValue(Y_PART));
    }

    public static BlockPos partPos(final BlockPos rootPos, final Direction facing, final int xPart, final int yPart) {
        return rootPos.above(yPart);
    }

    public enum HbmVerticalBlastDoorPart implements StringRepresentable {
        ROOT("root"),
        PART("part");

        private final String name;

        HbmVerticalBlastDoorPart(final String name) {
            this.name = name;
        }

        @Override
        public @NotNull String getSerializedName() {
            return name;
        }
    }
}
