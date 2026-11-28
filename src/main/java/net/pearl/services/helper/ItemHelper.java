package net.pearl.services.helper;

import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.pearl.services.Services;

public class ItemHelper {
    public static DeferredItem<Item> simple(Services s, String name) {
        return s.items().registerSimpleItem(name, new Item.Properties());
    }

    public static DeferredItem<Item> simple(Services s, String name, Item.Properties props) {
        return s.items().registerSimpleItem(name, props);
    }
}
