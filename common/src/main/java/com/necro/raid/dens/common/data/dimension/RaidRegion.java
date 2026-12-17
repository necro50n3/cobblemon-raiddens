package com.necro.raid.dens.common.data.dimension;

import com.necro.raid.dens.common.blocks.ModBlocks;
import com.necro.raid.dens.common.compat.ModCompat;
import com.necro.raid.dens.common.compat.scalablelux.RaidDensScalableLuxCompat;
import com.necro.raid.dens.common.dimensions.ModDimensions;
import com.necro.raid.dens.common.mixins.den.StructureTemplateAccessor;
import com.necro.raid.dens.common.mixins.structure.ThreadedLevelLightEngineAccessor;
import com.necro.raid.dens.common.registry.CustomRaidRegistries;
import com.necro.raid.dens.common.util.IRaidTeleporter;
import com.necro.raid.dens.common.util.RaidUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.Clearable;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class RaidRegion {
    private static final int RADIUS = 128;
    private static final long MAX_PROCESSING_TIME = 10_000_000L;

    private final BlockPos centre;
    private final AABB bound;
    private ResourceLocation structure;

    private StructureTemplate template;
    private StructurePlaceSettings settings;
    private List<StructureBlockInfo> pendingBlocks;
    private int currentIndex;
    private boolean placing;
    private Runnable finish;

    public RaidRegion(BlockPos centre, ResourceLocation structure) {
        this.centre = centre;
        this.bound = new AABB(centre.getX() - RADIUS, -64, centre.getZ() - RADIUS, centre.getX() + RADIUS, 128, centre.getZ() + RADIUS);
        this.structure = structure;
    }

    public BlockPos centre() {
        return this.centre;
    }

    public AABB bound() {
        return this.bound;
    }

    public ResourceLocation structure() {
        return this.structure;
    }

    public BlockPos getOffset() {
        return BlockPos.containing(CustomRaidRegistries.RAID_DEN_REGISTRY.getOffset(this.structure).add(this.centre.getBottomCenter()));
    }

    public Vec3 getPlayerPos() {
        return CustomRaidRegistries.RAID_DEN_REGISTRY.getPlayerPos(this.structure).add(Vec3.atLowerCornerOf(this.centre));
    }

    public Vec3 getBossPos() {
        return CustomRaidRegistries.RAID_DEN_REGISTRY.getBossPos(this.structure).add(Vec3.atLowerCornerOf(this.centre));
    }

    public void clearRegion(ServerLevel level) {
        if (!RaidUtils.isRaidDimension(level)) return;

        int minX = this.centre.getX() - RADIUS;
        int maxX = this.centre.getX() + RADIUS;
        int minZ = this.centre.getZ() - RADIUS;
        int maxZ = this.centre.getZ() + RADIUS;

        int chunkMinX = (minX >> 4) - 1;
        int chunkMaxX = (maxX >> 4) + 1;
        int chunkMinZ = (minZ >> 4) - 1;
        int chunkMaxZ = (maxZ >> 4) + 1;

        level.getEntitiesOfClass(ServerPlayer.class, this.bound()).forEach(player -> ((IRaidTeleporter) player).crd_returnHome());

        for (Entity e : level.getEntitiesOfClass(Entity.class, this.bound())) {
            if (e != null && !(e instanceof Player)) e.discard();
        }

        LevelLightEngine lightEngine = level.getChunkSource().getLightEngine();

        for (int cx = chunkMinX; cx <= chunkMaxX; cx++) {
            for (int cz = chunkMinZ; cz <= chunkMaxZ; cz++) {
                LevelChunk chunk = level.getChunk(cx, cz);
                Set<BlockPos> blockEntityPos = new HashSet<>(chunk.getBlockEntities().keySet());
                blockEntityPos.forEach(chunk::removeBlockEntity);

                LevelChunkSection[] sections = chunk.getSections();
                for (int i = 0; i < sections.length; i++) {
                    LevelChunkSection section = sections[i];
                    if (section != null) {
                        Registry<Biome> registry = level.registryAccess().registryOrThrow(Registries.BIOME);
                        chunk.getSections()[i] = new LevelChunkSection(
                            new PalettedContainer<>(Block.BLOCK_STATE_REGISTRY, Blocks.AIR.defaultBlockState(), PalettedContainer.Strategy.SECTION_STATES),
                            new PalettedContainer<>(registry.asHolderIdMap(), registry.getHolderOrThrow(ModDimensions.RAID_DIM_BIOME), PalettedContainer.Strategy.SECTION_BIOMES)
                        );
                        chunk.getSections()[i].recalcBlockCounts();
                    }

                }

                if (ModCompat.SCALABLE_LUX.isLoaded()) RaidDensScalableLuxCompat.runLightUpdates(lightEngine, chunk, sections.length);
                else if (lightEngine instanceof ThreadedLevelLightEngine) ((ThreadedLevelLightEngineAccessor) lightEngine).updateRaidDenChunkStatus(chunk.getPos());
                chunk.initializeLightSources();
                chunk.setUnsaved(true);
            }
        }
    }

    public void startPlacement(ServerLevel level, Runnable finish) {
        StructureTemplateManager manager = level.getServer().getStructureManager();
        this.template = manager.get(this.structure).orElseGet(() -> {
            this.structure = CustomRaidRegistries.RAID_DEN_REGISTRY.defaultKey();
            return manager.getOrCreate(this.structure);
        });

        this.settings = new StructurePlaceSettings();
        this.settings.clearProcessors();
        this.settings.addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK);
        this.settings.setKnownShape(true);
        this.settings.setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING);
        this.settings.setIgnoreEntities(true);

        BlockPos placeOffset = this.getOffset();
        List<StructureTemplate.Palette> palettes = ((com.necro.raid.dens.common.mixins.structure.StructureTemplateAccessor) this.template).getPalettes();
        List<StructureBlockInfo> blocks = this.settings.getRandomPalette(palettes, placeOffset).blocks();
        this.pendingBlocks = StructureTemplate.processBlockInfos(level, placeOffset, placeOffset, this.settings, blocks);
        this.currentIndex = 0;
        this.placing = true;
        this.finish = finish;
    }

    public void cancelPlacement() {
        this.placing = false;
        this.finish = null;
        this.pendingBlocks = null;
        this.template = null;
        this.settings = null;
    }

    public boolean tick(ServerLevel level) {
        if (!this.placing) return false;

        long deadline = System.nanoTime() + MAX_PROCESSING_TIME;
        int placed = 0;
        while (this.currentIndex < this.pendingBlocks.size() && (placed == 0 || System.nanoTime() < deadline)) {
            StructureBlockInfo info = this.pendingBlocks.get(this.currentIndex++);
            BlockPos pos = info.pos();
            BlockState state = info.state().mirror(this.settings.getMirror()).rotate(this.settings.getRotation());
            if (info.nbt() != null) {
                Clearable.tryClear(level.getBlockEntity(pos));
                level.setBlock(pos, Blocks.BARRIER.defaultBlockState(), 20);
            }
            if (level.setBlock(pos, state, 2) && info.nbt() != null) {
                BlockEntity blockEntity = level.getBlockEntity(pos);
                if (blockEntity == null) continue;
                if (blockEntity instanceof RandomizableContainer) info.nbt().putLong("LootTableSeed", level.getRandom().nextLong());
                blockEntity.loadWithComponents(info.nbt(), level.registryAccess());
            }
            placed++;
        }

        if (this.currentIndex < this.pendingBlocks.size()) return false;

        this.placing = false;
        this.pendingBlocks = null;
        this.template = null;
        this.settings = null;

        StructureTemplateManager manager = level.getServer().getStructureManager();
        StructureTemplate template = manager.get(this.structure).orElseGet(() -> {
            this.structure = CustomRaidRegistries.RAID_DEN_REGISTRY.defaultKey();
            return manager.getOrCreate(this.structure);
        });

        for(StructureTemplate.StructureEntityInfo structureEntityInfo : ((StructureTemplateAccessor) template).crd_getEntityInfoList()) {
            CompoundTag compoundTag = structureEntityInfo.nbt.copy();
            Vec3 vec3 = StructureTemplate.transform(structureEntityInfo.pos, Mirror.NONE, Rotation.NONE, this.getOffset());
            Vec3 vec32 = vec3.add(this.getOffset().getX(), this.getOffset().getY(), this.getOffset().getZ());
            ListTag listTag = new ListTag();
            listTag.add(DoubleTag.valueOf(vec32.x));
            listTag.add(DoubleTag.valueOf(vec32.y));
            listTag.add(DoubleTag.valueOf(vec32.z));
            compoundTag.put("Pos", listTag);
            compoundTag.remove("UUID");
            StructureTemplateAccessor.crd_createEntityIgnoreException(level, compoundTag).ifPresent((entity) -> {
                float f = entity.rotate(Rotation.NONE);
                f += entity.mirror(Mirror.NONE) - entity.getYRot();
                entity.moveTo(vec32.x, vec32.y, vec32.z, f, entity.getXRot());
                level.addFreshEntityWithPassengers(entity);
            });
        }

        level.setBlock(this.centre(), ModBlocks.RAID_HOME_BLOCK.value().defaultBlockState(), 2);
        ChunkPos chunkPos = new ChunkPos(this.centre());
        level.getChunkSource().addRegionTicket(TicketType.FORCED, chunkPos, 1, chunkPos);

        Runnable finish = this.finish;
        this.finish = null;
        if (finish != null) finish.run();
        return true;
    }

    public void addRegionTicket(ServerLevel level) {
        ChunkPos chunkPos = new ChunkPos(this.centre());
        level.getChunkSource().addRegionTicket(TicketType.FORCED, chunkPos, 1, chunkPos);
    }

    public void removeRegionTicket(ServerLevel level) {
        ChunkPos chunkPos = new ChunkPos(this.centre());
        level.getChunkSource().removeRegionTicket(TicketType.FORCED, chunkPos, 1, chunkPos);
    }

    public boolean isPlacing() {
        return this.placing;
    }
}
