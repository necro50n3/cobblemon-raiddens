package com.necro.raid.dens.common.commands;

import com.cobblemon.mod.common.api.permission.Permission;
import com.cobblemon.mod.common.api.permission.PermissionLevel;
import com.cobblemon.mod.common.util.PermissionUtilsKt;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.blocks.block.RaidCrystalBlock;
import com.necro.raid.dens.common.blocks.entity.RaidCrystalBlockEntity;
import com.necro.raid.dens.common.commands.permission.RaidDenPermission;
import com.necro.raid.dens.common.raids.RaidInstance;
import com.necro.raid.dens.common.raids.RaidSession;
import com.necro.raid.dens.common.raids.helpers.RaidHelper;
import com.necro.raid.dens.common.raids.helpers.RaidJoinHelper;
import com.necro.raid.dens.common.util.ComponentUtils;
import com.necro.raid.dens.common.util.RaidUtils;
import com.necro.raid.dens.common.worldgen.ChunkGeneratorManager;
import com.necro.raid.dens.common.worldgen.DataAttacher;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.commands.arguments.coordinates.ColumnPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

public class RaidAdminCommands {
    private static final Permission RESET_CLEARS = new RaidDenPermission("command.resetclears", PermissionLevel.CHEAT_COMMANDS_AND_COMMAND_BLOCKS);
    private static final Permission REFRESH = new RaidDenPermission("command.refreshother", PermissionLevel.CHEAT_COMMANDS_AND_COMMAND_BLOCKS);
    private static final Permission FORCE_CLEAR = new RaidDenPermission("command.forceclear", PermissionLevel.CHEAT_COMMANDS_AND_COMMAND_BLOCKS);
    private static final Permission CYCLE_RAIDS = new RaidDenPermission("command.cycleraids", PermissionLevel.CHEAT_COMMANDS_AND_COMMAND_BLOCKS);
    private static final Permission RETROGEN = new RaidDenPermission("command.retrogen", PermissionLevel.CHEAT_COMMANDS_AND_COMMAND_BLOCKS);

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("crd")
            .then(PermissionUtilsKt.permission(
                Commands.literal("resetclears")
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .then(Commands.argument("dimension", DimensionArgument.dimension())
                            .executes(context -> resetClearsForAll(
                                context,
                                BlockPosArgument.getBlockPos(context, "pos"),
                                DimensionArgument.getDimension(context, "dimension")
                            ))
                            .then(Commands.argument("player", EntityArgument.player())
                                .executes(RaidAdminCommands::resetClearsForPlayerAndPos)
                            )
                        )
                        .executes(context -> resetClearsForAll(
                            context, BlockPosArgument.getBlockPos(context, "pos")
                        ))
                    )
                    .then(Commands.argument("player", EntityArgument.player())
                        .executes(RaidAdminCommands::resetClearsForPlayer)
                    ),
                RESET_CLEARS, true
            ))
            .then(Commands.literal("refresh")
                .then(PermissionUtilsKt.permission(
                    Commands.argument("player", EntityArgument.player())
                        .requires(source -> source.hasPermission(2))
                        .executes(context -> refreshPlayer(context, EntityArgument.getPlayer(context, "player"))),
                    REFRESH, true
                ))
                .requires(CommandSourceStack::isPlayer)
                .executes(RaidAdminCommands::refreshPlayer)
            )
            .then(PermissionUtilsKt.permission(
                Commands.literal("forceclear")
                    .then(Commands.argument("player", EntityArgument.player())
                        .executes(context -> forceClear(EntityArgument.getPlayer(context, "player")))
                    )
                    .requires(CommandSourceStack::isPlayer)
                    .executes(context -> forceClear(context.getSource().getPlayer())),
                FORCE_CLEAR, true
            ))
            .then(PermissionUtilsKt.permission(
                Commands.literal("cycleraids")
                    .executes(RaidAdminCommands::cycleRaids),
                CYCLE_RAIDS, true
            ))
            .then(PermissionUtilsKt.permission(
                Commands.literal("retrogen")
                    .then(Commands.argument("level", DimensionArgument.dimension())
                        .then(Commands.argument("min", ColumnPosArgument.columnPos())
                            .then(Commands.argument("max", ColumnPosArgument.columnPos())
                                .executes(RaidAdminCommands::retrogen)
                            )
                        )
                    )
                    .then(Commands.literal("cancel")
                        .then(Commands.argument("level", DimensionArgument.dimension())
                            .executes(RaidAdminCommands::cancelRetrogen)
                        )
                    ),
                RETROGEN, true
            ))
            .then(PermissionUtilsKt.permission(
                Commands.literal("test")
                    .executes(RaidAdminCommands::test),
                CYCLE_RAIDS, true
            ))
        );
    }

    @SuppressWarnings("unused")
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext commandBuildContext, Commands.CommandSelection commandSelection) {
        register(dispatcher);
    }

    private static int refreshPlayer(CommandContext<CommandSourceStack> context, ServerPlayer player) {
        if (RaidUtils.isRaidDimension(player.serverLevel())) {
            context.getSource().sendFailure(Component.translatable("error.cobblemonraiddens.player_in_raid"));
            return 0;
        }

        RaidUtils.leaveRaid(player);
        RaidJoinHelper.removeFromQueue(player, true);

        context.getSource().sendSystemMessage(
            ComponentUtils.getSystemMessage(Component.translatable("message.cobblemonraiddens.command.refresh_player", player.getName()))
        );
        return 1;
    }

    private static int refreshPlayer(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null) return 0;
        return refreshPlayer(context, player);
    }

    private static int resetClearsForPlayer(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "player");
        RaidHelper.resetPlayerAllClearedRaids(player.getUUID());
        context.getSource().sendSystemMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.command.reset_clears"));
        return 1;
    }

    private static int resetClearsForPlayerAndPos(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "player");
        BlockPos blockPos = BlockPosArgument.getBlockPos(context, "pos");
        ServerLevel dimension = DimensionArgument.getDimension(context, "dimension");

        if (dimension.getBlockEntity(blockPos) instanceof RaidCrystalBlockEntity raidCrystal) {
            RaidHelper.resetPlayerClearedRaid(raidCrystal.getUuid(), player.getUUID());
            context.getSource().sendSystemMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.command.reset_clears"));
            raidCrystal.resetClears();
            return 1;
        }
        else {
            context.getSource().sendSystemMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.command.reset_clears_not_found"));
            return 0;
        }
    }

    private static int resetClearsForAll(CommandContext<CommandSourceStack> context, BlockPos blockPos) {
        ServerLevel dimension = context.getSource().getLevel();
        return resetClearsForAll(context, blockPos, dimension);
    }

    private static int resetClearsForAll(CommandContext<CommandSourceStack> context, BlockPos blockPos, ServerLevel dimension) {
        if (dimension.getBlockEntity(blockPos) instanceof RaidCrystalBlockEntity raidCrystal) {
            RaidHelper.resetClearedRaids(raidCrystal.getUuid());
            context.getSource().sendSystemMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.command.reset_clears"));
            raidCrystal.resetClears();

            BlockState blockState = raidCrystal.getBlockState();
            dimension.setBlock(blockPos, blockState.setValue(RaidCrystalBlock.ACTIVE, true), 2);
            return 1;
        }
        else {
            context.getSource().sendSystemMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.command.reset_clears_not_found"));
            return 0;
        }
    }

    private static int forceClear(ServerPlayer player) {
        if (RaidJoinHelper.getParticipant(player) == null) return 0;
        RaidSession session = RaidHelper.ACTIVE_RAIDS.get(RaidJoinHelper.getParticipant(player).raid());
        if (session == null) return 0;
        RaidInstance instance = session.getActive();
        if (instance == null) return 0;
        instance.stopInstance(true);
        return 1;
    }

    private static int cycleRaids(CommandContext<CommandSourceStack> context) {
        if (CobblemonRaidDens.CONFIG.reset_mode.isGlobal()) {
            RaidHelper.setGlobalCycle(context.getSource().getServer().overworld().getGameTime());
            context.getSource().sendSystemMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.command.cycle_raids"));
            return 1;
        }
        else {
            context.getSource().sendFailure(Component.translatable("error.cobblemonraiddens.reset_mode_not_global"));
            return 0;
        }
    }

    private static int retrogen(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerLevel level = DimensionArgument.getDimension(context, "level");
        ColumnPos min = ColumnPosArgument.getColumnPos(context, "min");
        ColumnPos max = ColumnPosArgument.getColumnPos(context, "max");
        boolean success = ChunkGeneratorManager.register(level, min.x(), min.z(), max.x(), max.z());
        if (success) {
            context.getSource().sendSystemMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.command.retrogen.success"));
            return 1;
        }
        else {
            context.getSource().sendSystemMessage(ComponentUtils.getErrorMessage("message.cobblemonraiddens.command.retrogen.failure"));
            return 0;
        }
    }

    private static int cancelRetrogen(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerLevel level = DimensionArgument.getDimension(context, "level");
        ChunkGeneratorManager.cancel(level);
        return 1;
    }

    private static int test(CommandContext<CommandSourceStack> context) {
        BlockPos blockPos = BlockPos.containing(context.getSource().getPosition());
        ChunkAccess chunk = context.getSource().getLevel().getChunk(blockPos);
        context.getSource().sendSystemMessage(Component.literal("Chunk Dens: " + DataAttacher.CHUNK.get(chunk)));
        return 1;
    }
}