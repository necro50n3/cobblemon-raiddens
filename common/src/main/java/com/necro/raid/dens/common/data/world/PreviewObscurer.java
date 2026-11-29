package com.necro.raid.dens.common.data.world;

import com.necro.raid.dens.common.client.config.RaidConfigSync;

public enum PreviewObscurer {
    ALWAYS,
    UNREGISTERED,
    NEVER;

    public boolean shouldObscure(boolean hasKnowledge) {
        return switch (RaidConfigSync.obscure) {
            case ALWAYS -> true;
            case UNREGISTERED -> !hasKnowledge;
            case NEVER -> false;
        };
    }
}
