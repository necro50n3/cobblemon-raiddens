package com.necro.raid.dens.common.compat.scalablelux;

import ca.spottedleaf.starlight.common.light.StarLightLightingProvider;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.lighting.LevelLightEngine;

import java.util.Arrays;

public class RaidDensScalableLuxCompat {
    public static void runLightUpdates(LevelLightEngine lightEngine, ChunkAccess chunk, int sections) {
        if (lightEngine instanceof StarLightLightingProvider provider) {
            Boolean[] empty = new Boolean[sections];
            Arrays.fill(empty, false);
            provider.getLightEngine().lightChunk(chunk, empty);
        }
    }
}
