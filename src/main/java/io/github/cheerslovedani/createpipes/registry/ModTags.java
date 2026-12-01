package io.github.cheerslovedani.createpipes.registry;

import io.github.cheerslovedani.createpipes.CreatePipes;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class ModTags {
    /** Every pipe block, for other mods and data packs. */
    public static final TagKey<Block> PIPES = TagKey.create(Registries.BLOCK, CreatePipes.asResource("pipes"));
    public static final TagKey<Item> PIPE_ITEMS = TagKey.create(Registries.ITEM, CreatePipes.asResource("pipes"));

    /** Carry On must not pick these up: a carried kinetic block keeps stale rotation data. */
    public static final TagKey<Block> CARRY_ON_BLACKLIST = TagKey.create(Registries.BLOCK,
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("carryon", "block_blacklist"));

    private ModTags() {
    }
}
