package com.necro.raid.dens.common.data.raid;

import com.google.gson.*;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.necro.raid.dens.common.components.ModComponents;
import net.minecraft.world.item.ItemStack;

public record UniqueKey(String item, String id, int count) {
    public UniqueKey() {
        this("", "", 1);
    }

    public UniqueKey {
        if (!item.isEmpty() && !item.contains(":")) item = "minecraft:" + item;
    }

    public static final Codec<UniqueKey> DIRECT_CODEC = RecordCodecBuilder.create(instance ->
        instance.group(
            Codec.STRING.fieldOf("item").forGetter(UniqueKey::item),
            Codec.STRING.fieldOf("id").orElse("").forGetter(UniqueKey::id),
            Codec.INT.fieldOf("count").orElse(1).forGetter(UniqueKey::count)
        ).apply(instance, UniqueKey::new)
    );

    public static final Codec<UniqueKey> CODEC = Codec.either(Codec.STRING, DIRECT_CODEC)
        .xmap(either -> either.map(
                str -> new UniqueKey(str, "", 1),
                data -> data
            ),
            Either::right
        );

    public boolean matches(ItemStack itemStack) {
        if (this.item().isEmpty()) return true;
        if (!itemStack.getItem().toString().equals(this.item())) return false;
        else if (this.id().isEmpty()) return itemStack.getCount() >= this.count;
        String id = itemStack.getComponents().get(ModComponents.UNIQUE_KEY.value());
        return id != null && id.equals(this.id()) && itemStack.getCount() >= this.count;
    }

    public boolean isEmpty() {
        return this.item().isEmpty();
    }
}