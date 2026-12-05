package com.necro.raid.dens.common.blocks.block;

import com.mojang.serialization.MapCodec;
import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.blocks.ModBlocks;
import com.necro.raid.dens.common.blocks.entity.RaidCrystalBlockEntity;
import com.necro.raid.dens.common.data.dimension.RaidRegion;
import com.necro.raid.dens.common.data.raid.*;
import com.necro.raid.dens.common.dimensions.ModDimensions;
import com.necro.raid.dens.common.events.RaidEvents;
import com.necro.raid.dens.common.events.RaidJoinEvent;
import com.necro.raid.dens.common.events.UseItemOnRaidCrystalEvent;
import com.necro.raid.dens.common.network.RaidDenNetworkMessages;
import com.necro.raid.dens.common.raids.RaidInstance;
import com.necro.raid.dens.common.raids.RaidSession;
import com.necro.raid.dens.common.raids.helpers.RaidHelper;
import com.necro.raid.dens.common.raids.helpers.RaidJoinHelper;
import com.necro.raid.dens.common.raids.helpers.RaidRegionHelper;
import com.necro.raid.dens.common.registry.CustomRaidRegistries;
import com.necro.raid.dens.common.util.ComponentUtils;
import com.necro.raid.dens.common.util.RaidUtils;
import com.necro.raid.dens.common.worldgen.DataAttacher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class RaidCrystalBlock extends BaseEntityBlock {
    public static final MapCodec<RaidCrystalBlock> CODEC = simpleCodec(RaidCrystalBlock::new);

    public static final EnumProperty<RaidType> RAID_TYPE = EnumProperty.create("raid_type", RaidType.class);
    public static final EnumProperty<RaidTier> RAID_TIER = EnumProperty.create("raid_tier", RaidTier.class);
    public static final BooleanProperty ACTIVE = BooleanProperty.create("is_active");
    public static final BooleanProperty CAN_RESET = BooleanProperty.create("can_reset");
    public static final EnumProperty<RaidCycleMode> CYCLE_MODE = EnumProperty.create("cycle_mode", RaidCycleMode.class);
    public static final BooleanProperty IS_NATURAL = BooleanProperty.create("is_natural");
    public static final BooleanProperty IS_ADVENTURE = BooleanProperty.create("is_adventure");

    private static final VoxelShape SHAPE = Shapes.box(0, 0, 0, 1, 0.9375, 1);

    public RaidCrystalBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.defaultBlockState()
            .setValue(ACTIVE, true)
            .setValue(RAID_TYPE, RaidType.STELLAR)
            .setValue(RAID_TIER, RaidTier.TIER_ONE)
            .setValue(CAN_RESET, true)
            .setValue(CYCLE_MODE, RaidCycleMode.CONFIG)
            .setValue(IS_NATURAL, true)
            .setValue(IS_ADVENTURE, false)
        );
    }

    @Override
    protected @NotNull MapCodec<RaidCrystalBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(@NotNull BlockPos blockPos, @NotNull BlockState blockState) {
        return new RaidCrystalBlockEntity(ModBlocks.RAID_CRYSTAL_BLOCK_ENTITY.value(), blockPos, blockState);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(@NotNull Level level, @NotNull BlockState blockState, @NotNull BlockEntityType<T> blockEntityType) {
        return createTickerHelper(blockEntityType, ModBlocks.RAID_CRYSTAL_BLOCK_ENTITY.value(),
            (level2, blockPos, blockState2, blockEntity) -> blockEntity.tick(level2, blockPos, blockState2)
        );
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(@NotNull BlockState blockState, Level level, @NotNull BlockPos blockPos, @NotNull Player player, @NotNull BlockHitResult blockHitResult) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(blockPos) instanceof RaidCrystalBlockEntity raidCrystal)) return InteractionResult.FAIL;
        boolean success = this.startOrJoinRaid(player, blockState, raidCrystal, null);
        return success ? InteractionResult.SUCCESS : InteractionResult.FAIL;
    }

    @Override
    protected @NotNull ItemInteractionResult useItemOn(@NotNull ItemStack itemStack, @NotNull BlockState blockState, Level level, @NotNull BlockPos blockPos, @NotNull Player player, @NotNull InteractionHand interactionHand, @NotNull BlockHitResult blockHitResult) {
        if (level.isClientSide()) return ItemInteractionResult.SUCCESS;

        BlockEntity blockEntity = level.getBlockEntity(blockPos);
        if (!(blockEntity instanceof RaidCrystalBlockEntity raidCrystal)) return ItemInteractionResult.FAIL;

        if (!raidCrystal.isInProgress()) {
            UseItemOnRaidCrystalEvent event = new UseItemOnRaidCrystalEvent(itemStack, blockState, (ServerLevel) level, blockPos, (ServerPlayer) player, interactionHand, blockHitResult);
            if (!RaidEvents.USE_ITEM_ON_CRYSTAL.postWithResult(event)) return ItemInteractionResult.SUCCESS;
        }

        if (raidCrystal.getRaidBoss() == null) return ItemInteractionResult.FAIL;
        else if (RaidRegionHelper.getRegion(raidCrystal.getUuid()) != null && raidCrystal.isPlayerParticipating(player)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        else if (raidCrystal.isOpen()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        if (raidCrystal.getRaidBoss().getKey().isEmpty() && !CobblemonRaidDens.TIER_CONFIG.get(blockState.getValue(RAID_TIER)).requiresKey()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        else if (!this.handleKey(player, raidCrystal, itemStack)) return ItemInteractionResult.FAIL;

        boolean success = this.startOrJoinRaid(player, blockState, raidCrystal, itemStack);
        if (success) itemStack.consume(1, player);
        return success ? ItemInteractionResult.CONSUME : ItemInteractionResult.FAIL;
    }

    private boolean startOrJoinRaid(Player player, BlockState blockState, RaidCrystalBlockEntity blockEntity, @Nullable ItemStack key) {
        if (player.getServer() == null) return false;
        else if (!blockEntity.isActive(blockState) || blockEntity.isAtMaxClears() || (!blockEntity.isInProgress() && !blockEntity.isIdle())) {
            player.displayClientMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.raid.is_not_active"), true);
            return false;
        }
        else if (RaidHelper.hasClearedRaid(blockEntity.getUuid(), player)) {
            player.displayClientMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.raid.player_cleared"), true);
            return false;
        }
        RaidRegion region = RaidRegionHelper.getRegion(blockEntity.getUuid());
        if (region != null && blockEntity.isPlayerParticipating(player)) {
            RaidDenNetworkMessages.JOIN_RAID.accept((ServerPlayer) player, true);
            RaidUtils.teleportPlayerToRaid((ServerPlayer) player, player.getServer(), region);
            blockEntity.syncAspects((ServerPlayer) player);
            return true;
        }
        else if (RaidJoinHelper.isParticipatingOrInQueue(player, true)) {
            // System message is handled by checker
            return false;
        }
        else if (!blockEntity.isInProgress()) {
            return this.startRaid(player, blockEntity);
        }
        else if (blockEntity.isFull()) {
            player.displayClientMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.raid.lobby_is_full"), true);
            return false;
        }
        else if (blockEntity.hasStartedAdventure()) {
            player.displayClientMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.raid.adventure_started"), true);
            return false;
        }
        return this.requestJoinRaid(player, blockEntity, key);
    }

    private boolean requestJoinRaid(Player player, RaidCrystalBlockEntity blockEntity, @Nullable ItemStack key) {
        RaidSession raid = RaidHelper.ACTIVE_RAIDS.get(blockEntity.getUuid());
        if (raid == null) return false;
        MinecraftServer server = player.getServer();
        if (server == null) return false;
        ServerPlayer raidHost = raid.getHost() == null ? null : server.getPlayerList().getPlayer(raid.getHost());
        if (raidHost == null) {
            player.displayClientMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.raid.no_host"), true);
            return false;
        }

        RaidJoinHelper.addToQueue(player, key);
        RaidHelper.addRequest(raidHost, player);
        RaidDenNetworkMessages.REQUEST_PACKET.accept(raidHost, player.getName().getString());
        return true;
    }

    private boolean startRaid(Player player, RaidCrystalBlockEntity blockEntity) {
        if (player.getServer() == null || blockEntity.getRaidBoss() == null) return false;

        RandomSource random = player.level().getRandom();
        ResourceLocation structure = blockEntity.getRaidBoss().getRandomDen(random);
        RaidRegion region = RaidRegionHelper.createRegion(blockEntity.getUuid(), structure, random);
        if (region == null || !blockEntity.spawnRaid(player.getUUID(), region)) {
            this.failRaidStart((ServerPlayer) player, blockEntity);
            return false;
        }
        region.addRegionTicket(ModDimensions.getRaidDimension(player.getServer()));

        boolean success = RaidEvents.RAID_JOIN.postWithResult(new RaidJoinEvent((ServerPlayer) player, true, blockEntity.getRaidBoss()));
        if (!success) {
            this.failRaidStart((ServerPlayer) player, blockEntity);
            return false;
        }

        if (!RaidJoinHelper.addParticipant(player, blockEntity.getUuid(), true, true)) return false;
        RaidHelper.initRequest((ServerPlayer) player, blockEntity);

        RaidSession raid = RaidHelper.ACTIVE_RAIDS.get(blockEntity.getUuid());
        raid.addPlayer((ServerPlayer) player);
        RaidUtils.teleportPlayerToRaid((ServerPlayer) player, player.getServer(), region);
        blockEntity.syncAspects((ServerPlayer) player);
        raid.start(player.getServer());
        RaidInstance activeRaid = raid.getActive();
        if (activeRaid != null) player.displayClientMessage(ComponentUtils.getSystemMessage(Component.translatable("message.cobblemonraiddens.raid.raid_start", activeRaid.getBossEntity().getDisplayName())), true);
        return true;
    }

    private void failRaidStart(ServerPlayer player, RaidCrystalBlockEntity blockEntity) {
        RaidDenNetworkMessages.JOIN_RAID.accept(player, false);
        blockEntity.closeRaid();
        player.displayClientMessage(ComponentUtils.getErrorMessage("message.cobblemonraiddens.raid.boss_spawn_failed"), true);
    }

    private boolean handleKey(Player player, RaidCrystalBlockEntity blockEntity, ItemStack itemStack) {
        RaidBoss boss = blockEntity.getRaidBoss();
        if (boss == null) return false;
        UniqueKey key = boss.getKey();
        if (!key.isEmpty()) {
            if (blockEntity.isOpen()) return true;
            else if (!key.matches(itemStack)) {
                Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(key.item()));
                MutableComponent component = Component.translatable(key.id().isEmpty() ? "message.cobblemonraiddens.raid.no_unique_key" : "message.cobblemonraiddens.raid.no_unique_key_with_component", item.getDefaultInstance().getDisplayName());
                player.displayClientMessage(ComponentUtils.getSystemMessage(component), true);
                return false;
            }
            else if (!CobblemonRaidDens.TIER_CONFIG.get(boss.getTier()).allRequireUniqueKey()) blockEntity.setOpen();
        }
        else if (CobblemonRaidDens.TIER_CONFIG.get(boss.getTier()).requiresKey() && !RaidUtils.isRaidDenKey(itemStack)) {
            player.displayClientMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.raid.no_key"), true);
            return false;
        }
        return true;
    }

    @Override
    protected void onPlace(@NotNull BlockState blockState, @NotNull Level level, @NotNull BlockPos blockPos, @NotNull BlockState oldBlockState, boolean bl) {
        super.onPlace(blockState, level, blockPos, oldBlockState, bl);

        if (!level.isClientSide() && oldBlockState.getBlock() != this) {
            LevelChunk chunk = level.getChunkAt(blockPos);
            DataAttacher.CHUNK.mark(chunk, Math.max(DataAttacher.CHUNK.get(chunk), 0) + 1);
        }
    }

    @Override
    protected void onRemove(@NotNull BlockState blockState, Level level, @NotNull BlockPos blockPos, @NotNull BlockState blockState2, boolean bl) {
        if (!level.isClientSide() && level.getBlockEntity(blockPos) instanceof RaidCrystalBlockEntity blockEntity) {
            if (blockState.getBlock() != blockState2.getBlock()) {
                LevelChunk chunk = level.getChunkAt(blockPos);
                DataAttacher.CHUNK.mark(chunk, Math.max(DataAttacher.CHUNK.get(chunk) - 1, 0));
            }
            blockEntity.closeRaid();
            if (blockState.getValue(IS_NATURAL)) RaidHelper.resetClearedRaids(blockEntity.getUuid());
            RaidSession raid = RaidHelper.ACTIVE_RAIDS.get(blockEntity.getUuid());
            if (raid != null) raid.closeRaid(level.getServer(), true);
        }
        super.onRemove(blockState, level, blockPos, blockState2, bl);
    }

    @Override
    public BlockState getStateForPlacement(@NotNull BlockPlaceContext context) {
        BlockState blockState;
        if (context.getPlayer() != null && !context.getPlayer().hasInfiniteMaterials()) blockState = this.defaultBlockState().setValue(IS_NATURAL, false);
        else blockState = this.defaultBlockState();

        ItemStack itemStack = context.getItemInHand();
        Level level = context.getLevel();
        CustomData data = itemStack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (data != null) return blockState;

        BlockState newBlockState = blockState;
        RaidCycleMode cycleMode = blockState.getValue(CYCLE_MODE);
        // ensure raid tier is random if it can't be cycled.
        if (!cycleMode.canCycleTier()) newBlockState = newBlockState.setValue(RAID_TIER, RaidTier.getWeightedRandom(level.getRandom(), level));
        // ensure raid type is random if it can't be cycled.
        if (!cycleMode.canCycleType()) newBlockState = newBlockState.setValue(RAID_TYPE, RaidType.getRandom(level.getRandom()));
        return newBlockState;
    }

    @Override
    public void setPlacedBy(@NotNull Level level, @NotNull BlockPos blockPos, @NotNull BlockState blockState, LivingEntity livingEntity, @NotNull ItemStack itemStack) {
        super.setPlacedBy(level, blockPos, blockState, livingEntity, itemStack);

        if (level.isClientSide() || level.getServer() == null) return;
        BlockEntity blockEntity = level.getBlockEntity(blockPos);
        if (blockEntity == null) return;
        CustomData data = itemStack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (data == null) return;

        CompoundTag tag = data.copyTag();
        CustomRaidRegistries.RAID_REGISTRY.requestRaidBoss(ResourceLocation.parse(tag.getString("raid_boss")), boss -> {
            int clears = tag.getInt("raid_cleared");
            BlockState newState = level.getBlockState(blockPos);
            if (!newState.is(this)) return;
            newState = newState.setValue(RAID_TYPE, boss.getType())
                .setValue(RAID_TIER, boss.getTier())
                .setValue(ACTIVE, boss.getMaxClears() < 0 || clears < boss.getMaxClears())
                .setValue(IS_ADVENTURE, boss.isAdventure());
            level.setBlock(blockPos, newState, Block.UPDATE_ALL);
            blockEntity.loadCustomOnly(tag, level.registryAccess());
        }, level.getServer());
    }

    @Override
    protected @NotNull List<ItemStack> getDrops(@NotNull BlockState blockState, LootParams.@NotNull Builder builder) {
        if (blockState.getValue(IS_NATURAL)) return List.of();
        BlockEntity blockEntity = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (blockEntity == null || blockEntity.getLevel() == null) return List.of();

        ItemStack itemStack = new ItemStack(this);
        blockEntity.saveToItem(itemStack, blockEntity.getLevel().registryAccess());
        return List.of(itemStack);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(RAID_TYPE);
        builder.add(RAID_TIER);
        builder.add(ACTIVE);
        builder.add(CAN_RESET);
        builder.add(CYCLE_MODE);
        builder.add(IS_NATURAL);
        builder.add(IS_ADVENTURE);
    }

    @Override
    public @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return SHAPE;
    }

    @Override
    public @NotNull VoxelShape getCollisionShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected @NotNull RenderShape getRenderShape(@NotNull BlockState blockState) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected boolean isPathfindable(@NotNull BlockState blockState, @NotNull PathComputationType pathComputationType) {
        return false;
    }
}
