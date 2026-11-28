
package net.pearl.services.helper;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.pearl.services.Services;

public final class TagHelper {

    private TagHelper() {}

    // Block tags
    public static TagKey<Block> block(Services s, String name) {
        return TagKey.create(
                Registries.BLOCK,
                ResourceLocation.fromNamespaceAndPath(s.modId(), name)
        );
    }

    // Item tags
    public static TagKey<Item> item(Services s, String name) {
        return TagKey.create(
                Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath(s.modId(), name)
        );
    }

    // Entity type tags
    public static TagKey<EntityType<?>> entity(Services s, String name) {
        return TagKey.create(
                Registries.ENTITY_TYPE,
                ResourceLocation.fromNamespaceAndPath(s.modId(), name)
        );
    }

    // Custom namespace support
    public static <T> TagKey<T> create(
            net.minecraft.core.Registry<T> registry,
            String namespace,
            String name
    ) {
        return TagKey.create(
                registry.key(),
                ResourceLocation.fromNamespaceAndPath(namespace, name)
        );
    }
}
