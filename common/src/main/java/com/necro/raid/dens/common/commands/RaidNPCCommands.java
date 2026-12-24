package com.necro.raid.dens.common.commands;

import com.cobblemon.mod.common.api.permission.Permission;
import com.cobblemon.mod.common.api.permission.PermissionLevel;
import com.cobblemon.mod.common.util.PermissionUtilsKt;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.necro.raid.dens.common.commands.permission.RaidDenPermission;
import com.necro.raid.dens.common.data.support.NPCUnlockData;
import com.necro.raid.dens.common.data.support.RaidAssister;
import com.necro.raid.dens.common.registry.CustomRaidRegistries;
import com.necro.raid.dens.common.util.DataAttacher;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public class RaidNPCCommands {
    private static final Permission NPC_UNLOCK = new RaidDenPermission("command.npcunlock", PermissionLevel.CHEAT_COMMANDS_AND_COMMAND_BLOCKS);
    private static final Permission NPC_LOCK = new RaidDenPermission("command.npclock", PermissionLevel.CHEAT_COMMANDS_AND_COMMAND_BLOCKS);

    public static final SuggestionProvider<CommandSourceStack> RAID_NPCS = (context, builder) -> {
        String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);

        for (ResourceLocation id : CustomRaidRegistries.RAID_ASSISTER_REGISTRY.keySet()) {
            if (id.toString().toLowerCase(Locale.ROOT).startsWith(remaining)) {
                builder.suggest(id.toString());
            }
        }
        return builder.buildFuture();
    };

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("crd")
            .then(Commands.literal("npc")
                .then(PermissionUtilsKt.permission(Commands.literal("unlock")
                    .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.literal("all")
                            .executes(context -> unlockAllNPCs(context, EntityArgument.getPlayer(context, "player")))
                        )
                        .then(Commands.argument("npc", ResourceLocationArgument.id())
                            .suggests(RaidNPCCommands.RAID_NPCS)
                            .executes(context -> unlockNPC(context, EntityArgument.getPlayer(context, "player"), ResourceLocationArgument.getId(context, "npc")))
                        )
                    ),
                    NPC_UNLOCK, true
                ))
                .then(PermissionUtilsKt.permission(Commands.literal("lock")
                    .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.literal("all")
                            .executes(context -> lockAllNPCs(context, EntityArgument.getPlayer(context, "player")))
                        )
                        .then(Commands.argument("npc", ResourceLocationArgument.id())
                            .suggests(RaidNPCCommands.RAID_NPCS)
                            .executes(context -> lockNPC(context, EntityArgument.getPlayer(context, "player"), ResourceLocationArgument.getId(context, "npc")))
                        )
                    ),
                    NPC_LOCK, true
                ))
            )
        );
    }

    @SuppressWarnings("unused")
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext commandBuildContext, Commands.CommandSelection commandSelection) {
        register(dispatcher);
    }

    private static int unlockAllNPCs(CommandContext<CommandSourceStack> context, ServerPlayer player) {
        NPCUnlockData unlockData = DataAttacher.PLAYER.get(player);
        return modifyNPCData(context, player, CustomRaidRegistries.RAID_ASSISTER_REGISTRY.values(), unlockData::add,
            Component.translatable("message.cobblemonraiddens.npc.unlock_all.source", player.getName()),
            Component.translatable("message.cobblemonraiddens.npc.unlock_all.player")
        );
    }

    private static int unlockNPC(CommandContext<CommandSourceStack> context, ServerPlayer player, ResourceLocation location) {
        RaidAssister assister = CustomRaidRegistries.RAID_ASSISTER_REGISTRY.get(location);
        if (assister == null) {
            context.getSource().sendSystemMessage(Component.translatable("message.cobblemonraiddens.npc.missing_npc", location));
            return 0;
        }
        return modifyNPCData(context, player, List.of(assister), data -> DataAttacher.PLAYER.get(player).add(data),
            Component.translatable("message.cobblemonraiddens.npc.unlock_one.source", toTranslatable(location),  player.getName()),
            Component.translatable("message.cobblemonraiddens.npc.unlock_one.player", toTranslatable(location))
        );
    }

    private static int lockAllNPCs(CommandContext<CommandSourceStack> context, ServerPlayer player) {
        return modifyAllNPCData(context, player, data -> data.removeAll(CustomRaidRegistries.RAID_ASSISTER_REGISTRY.keySet()),
            Component.translatable("message.cobblemonraiddens.npc.lock_all.source", player.getName()),
            Component.translatable("message.cobblemonraiddens.npc.lock_all.player")
        );
    }

    private static int lockNPC(CommandContext<CommandSourceStack> context, ServerPlayer player, ResourceLocation location) {
        RaidAssister assister = CustomRaidRegistries.RAID_ASSISTER_REGISTRY.get(location);
        if (assister == null) {
            context.getSource().sendSystemMessage(Component.translatable("message.cobblemonraiddens.npc.missing_npc", location));
            return 0;
        }
        return modifyNPCData(context, player, List.of(assister), data -> DataAttacher.PLAYER.get(player).remove(data),
            Component.translatable("message.cobblemonraiddens.npc.lock_one.source", toTranslatable(location), player.getName()),
            Component.translatable("message.cobblemonraiddens.npc.lock_one.player", toTranslatable(location))
        );
    }

    private static int modifyNPCData(CommandContext<CommandSourceStack> context, ServerPlayer player, Collection<RaidAssister> assisters, Consumer<ResourceLocation> consumer, Component sourceMessage, Component playerMessage) {
        if (player == null) return 0;
        assisters.forEach(assister -> { if (assister.isLocked()) consumer.accept(assister.id()); });
        context.getSource().sendSystemMessage(sourceMessage);
        player.sendSystemMessage(playerMessage);
        return 1;
    }

    private static int modifyAllNPCData(CommandContext<CommandSourceStack> context, ServerPlayer player, Consumer<NPCUnlockData> consumer, Component sourceMessage, Component playerMessage) {
        if (player == null) return 0;
        consumer.accept(DataAttacher.PLAYER.get(player));
        context.getSource().sendSystemMessage(sourceMessage);
        player.sendSystemMessage(playerMessage);
        return 1;
    }

    private static Component toTranslatable(ResourceLocation npc) {
        return Component.translatable(String.format("npc.%s.%s", npc.getNamespace(), npc.getPath()));
    }
}