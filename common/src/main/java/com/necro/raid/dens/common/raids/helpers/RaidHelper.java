package com.necro.raid.dens.common.raids.helpers;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.blocks.entity.RaidCrystalBlockEntity;
import com.necro.raid.dens.common.data.raid.RaidResetContext;
import com.necro.raid.dens.common.data.raid.RaidSyncContext;
import com.necro.raid.dens.common.raids.RaidSession;
import com.necro.raid.dens.common.raids.RaidState;
import com.necro.raid.dens.common.raids.RequestHandler;
import com.necro.raid.dens.common.raids.rewards.RewardHandler;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class RaidHelper extends SavedData {
    public static RaidHelper INSTANCE;
    private static final RaidResetContext INITIAL_GLOBAL_RESET = new RaidResetContext(0, 0, 0);

    public static final Map<UUID, RaidSession> ACTIVE_RAIDS = new HashMap<>();
    public static final Map<UUID, RequestHandler> REQUEST_QUEUE = new HashMap<>();
    public static final Map<UUID, RewardHandler> REWARD_QUEUE = new HashMap<>();

    private final Map<UUID, Set<UUID>> CLEARED_RAIDS = new HashMap<>();
    private final Map<UUID, RaidState> RAID_CLOSE_QUEUE = new HashMap<>();
    private final Map<UUID, Map<ResourceLocation, RaidSyncContext>> RAID_SYNC = new HashMap<>();
    private RaidResetContext GLOBAL_RESET = new RaidResetContext(0, 0, 0);

    public static void initRequest(ServerPlayer host, RaidCrystalBlockEntity blockEntity) {
        if (REQUEST_QUEUE.containsKey(host.getUUID())) return;
        REQUEST_QUEUE.put(host.getUUID(), new RequestHandler(blockEntity));
    }

    public static void addRequest(ServerPlayer host, Player player) {
        UUID uuid = host.getUUID();
        if (!REQUEST_QUEUE.containsKey(uuid)) return;
        REQUEST_QUEUE.get(uuid).addPlayer(player);
    }

    public static RequestHandler getRequest(ServerPlayer host) {
        if (REQUEST_QUEUE.containsKey(host.getUUID())) return null;
        return REQUEST_QUEUE.get(host.getUUID());
    }

    public static void removeRequests(UUID host) {
        REQUEST_QUEUE.remove(host);
    }

    public static boolean hasClearedRaid(UUID raid, Player player) {
        Set<UUID> cleared = INSTANCE.CLEARED_RAIDS.getOrDefault(raid, new HashSet<>());
        return cleared.contains(player.getUUID());
    }

    public static void closeRaid(UUID raid, RaidState raidState, ServerLevel level) {
        RaidSession instance = ACTIVE_RAIDS.remove(raid);
        if (instance == null) return;

        if (raidState == RaidState.CANCELLED) RaidRegionHelper.clearRegion(raid, level);
        else INSTANCE.RAID_CLOSE_QUEUE.put(raid, raidState);
    }

    public static void clearRaid(UUID raid, Collection<? extends Player> players) {
        if (!INSTANCE.CLEARED_RAIDS.containsKey(raid)) INSTANCE.CLEARED_RAIDS.put(raid, new HashSet<>());
        for (Player player : players) INSTANCE.CLEARED_RAIDS.get(raid).add(player.getUUID());
        INSTANCE.setDirty();
    }

    public static void resetClearedRaids(UUID raid) {
        if (INSTANCE == null) return;
        INSTANCE.CLEARED_RAIDS.remove(raid);
        INSTANCE.setDirty();
    }

    public static void resetPlayerClearedRaid(UUID raid, UUID player) {
        if (!INSTANCE.CLEARED_RAIDS.containsKey(raid)) return;
        INSTANCE.CLEARED_RAIDS.get(raid).remove(player);
        INSTANCE.setDirty();
    }

    public static void resetPlayerAllClearedRaids(UUID player) {
        INSTANCE.CLEARED_RAIDS.values().forEach(playerSet -> playerSet.remove(player));
        INSTANCE.setDirty();
    }

    public static boolean hasRaidState(UUID raid) {
        return INSTANCE.RAID_CLOSE_QUEUE.containsKey(raid);
    }

    public static RaidState getRaidState(UUID raid) {
        RaidState state = INSTANCE.RAID_CLOSE_QUEUE.remove(raid);
        INSTANCE.setDirty();
        return state;
    }

    public static RaidSyncContext getRaidSync(UUID raid, ResourceLocation boss) {
        return INSTANCE.RAID_SYNC.getOrDefault(raid, new HashMap<>()).get(boss);
    }

    public static void setRaidSync(UUID raid, ResourceLocation boss, RaidSyncContext context) {
        INSTANCE.RAID_SYNC.computeIfAbsent(raid, uuid -> new HashMap<>()).put(boss, context);
        INSTANCE.setDirty();
    }

    public static void clearRaidSync(UUID raid) {
        INSTANCE.RAID_SYNC.remove(raid);
        INSTANCE.setDirty();
    }

    public static RaidResetContext getGlobalCycle() {
        return INSTANCE == null ? INITIAL_GLOBAL_RESET : INSTANCE.GLOBAL_RESET;
    }

    public static void setGlobalCycle(long gameTime) {
        INSTANCE.GLOBAL_RESET = new RaidResetContext(gameTime, INSTANCE.GLOBAL_RESET.globalCycle() + 1);
        INSTANCE.setDirty();
    }

    public static void onServerClose(MinecraftServer server) {
        server.execute(() -> {
            closeAllRaids();
            RaidRegionHelper.cancelPlacingRegions(server);
        });
    }

    private static void closeAllRaids() {
        REQUEST_QUEUE.forEach((uuid, handler) -> handler.getBlockEntity().closeRaid());
    }

    public static void commonTick(MinecraftServer server) {
        switch (CobblemonRaidDens.CONFIG.reset_mode) {
            case GLOBAL_GAME_TIME -> {
                long current = server.overworld().getGameTime();
                if (current - INSTANCE.GLOBAL_RESET.gameTime() > CobblemonRaidDens.CONFIG.reset_time * 20L) setGlobalCycle(current);
            }
            case GLOBAL_SYSTEM_TIME -> {
                long current = System.currentTimeMillis();
                if (current - INSTANCE.GLOBAL_RESET.systemTime() > CobblemonRaidDens.CONFIG.reset_time * 1000L) setGlobalCycle(current);
            }
            default -> {}
        }

        List<RaidSession> raids = new ArrayList<>(ACTIVE_RAIDS.values());
        raids.forEach(RaidSession::tick);

        RaidRegionHelper.tick(server);
    }

    public static RaidHelper create() {
        return new RaidHelper();
    }

    public static void initHelper(MinecraftServer server) {
        INSTANCE = server.overworld().getDataStorage().computeIfAbsent(RaidHelper.type(),  CobblemonRaidDens.MOD_ID);
        INSTANCE.setDirty();
    }

    public static RaidHelper load(CompoundTag compoundTag, HolderLookup.Provider provider) {
        RaidHelper data = create();

        ListTag clearedRaids = compoundTag.getList("cleared_raids", Tag.TAG_COMPOUND);
        for (Tag t : clearedRaids) {
            CompoundTag entry = (CompoundTag) t;
            String uuid = entry.getString("uuid");
            if (uuid.isEmpty()) continue;

            Set<UUID> players = new HashSet<>();
            ListTag uuidList = entry.getList("players", Tag.TAG_INT_ARRAY);
            for (Tag uuidTag : uuidList) {
                players.add(NbtUtils.loadUUID(uuidTag));
            }
            data.CLEARED_RAIDS.put(UUID.fromString(uuid), players);
        }

        ListTag raidCloseQueue = compoundTag.getList("raid_close_queue", Tag.TAG_COMPOUND);
        for (Tag t : raidCloseQueue) {
            CompoundTag entry = (CompoundTag) t;
            String uuid = entry.getString("uuid");
            if (uuid.isEmpty()) continue;
            RaidState state = RaidState.fromString(entry.getString("state"));

            data.RAID_CLOSE_QUEUE.put(UUID.fromString(uuid), state);
        }

        ListTag raidSync = compoundTag.getList("raid_sync", Tag.TAG_COMPOUND);
        for (Tag t : raidSync) {
            CompoundTag entry = (CompoundTag) t;
            String uuid = entry.getString("uuid");
            String boss = entry.getString("boss");
            if (uuid.isEmpty() || boss.isEmpty()) continue;
            ResourceLocation bossLocation = ResourceLocation.parse(boss);
            RaidSyncContext context = RaidSyncContext.load(entry.getCompound("context"));

            data.RAID_SYNC.computeIfAbsent(UUID.fromString(uuid), uuid2 -> new HashMap<>()).put(bossLocation, context);
        }

        REWARD_QUEUE.clear();
        ListTag rewardQueue = compoundTag.getList("reward_queue", Tag.TAG_COMPOUND);
        for (Tag t : rewardQueue) {
            CompoundTag entry = (CompoundTag) t;
            try {
                RewardHandler handler = RewardHandler.deserialize(entry, provider);
                UUID playerUUID = entry.getUUID("player");
                REWARD_QUEUE.put(playerUUID, handler);
            } catch (Exception e) {
                CobblemonRaidDens.LOGGER.error("Failed to load reward handler", e);
            }
        }

        data.GLOBAL_RESET = RaidResetContext.load(compoundTag.getCompound("global_reset"));

        return data;
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag compoundTag, HolderLookup.@NotNull Provider provider) {
        ListTag clearedRaidsTag = new ListTag();
        for (Map.Entry<UUID, Set<UUID>> entry : CLEARED_RAIDS.entrySet()) {
            CompoundTag e = new CompoundTag();
            e.putString("uuid", entry.getKey().toString());

            ListTag uuidList = new ListTag();
            for (UUID uuid : entry.getValue()) {
                uuidList.add(NbtUtils.createUUID(uuid));
            }
            e.put("players", uuidList);

            clearedRaidsTag.add(e);
        }
        compoundTag.put("cleared_raids", clearedRaidsTag);

        ListTag raidCloseQueue = new ListTag();
        for (Map.Entry<UUID, RaidState> entry : RAID_CLOSE_QUEUE.entrySet()) {
            CompoundTag e = new CompoundTag();
            e.putString("uuid", entry.getKey().toString());
            e.putString("state", entry.getValue().getSerializedName());

            raidCloseQueue.add(e);
        }
        compoundTag.put("raid_close_queue", raidCloseQueue);

        ListTag raidSync = new ListTag();
        for (Map.Entry<UUID, Map<ResourceLocation, RaidSyncContext>> entry : RAID_SYNC.entrySet()) {
            for (Map.Entry<ResourceLocation, RaidSyncContext> context : entry.getValue().entrySet()) {
                CompoundTag e = new CompoundTag();
                e.putString("uuid", entry.getKey().toString());
                e.putString("boss", context.getKey().toString());
                e.put("context", context.getValue().save(new CompoundTag()));

                raidSync.add(e);
            }
        }
        compoundTag.put("raid_sync", raidSync);

        ListTag rewardQueueTag = new ListTag();
        for (RewardHandler handler : REWARD_QUEUE.values()) {
            rewardQueueTag.add(handler.serialize(provider));
        }
        compoundTag.put("reward_queue", rewardQueueTag);
        compoundTag.put("global_reset", GLOBAL_RESET.save(new CompoundTag()));

        return compoundTag;
    }

    @SuppressWarnings("ConstantConditions")
    public static Factory<RaidHelper> type() {
        return new Factory<>(
            RaidHelper::create,
            RaidHelper::load,
            null
        );
    }
}
