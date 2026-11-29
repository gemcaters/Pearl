package net.pearl.services.helper;

import java.util.function.Function;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.pearl.item.ActionItem;
import net.pearl.services.Services;

public class ItemBuilder<T extends Item> {
    private final Services services;
    private final String name;
    private final Function<Item.Properties, T> factory;
    private final Item.Properties props = new Item.Properties();
    private ResourceKey<CreativeModeTab> tab;

    private ItemBuilder(Services services, String name, Function<Item.Properties, T> factory) {
        this.services = services;
        this.name = name;
        this.factory = factory;
    }

    public static ItemBuilder<Item> of(Services s, String name) {
        return new ItemBuilder<>(s, name, Item::new);
    }

    public static <T extends Item> ItemBuilder<T> of(Services s, String name,
            Function<Item.Properties, T> factory) {
        return new ItemBuilder<>(s, name, factory);
    }

    /** Item that runs an action when right-clicked. */
    public static ItemBuilder<ActionItem> action(Services s, String name, ActionItem.OnUse onUse) {
        return new ItemBuilder<>(s, name, props -> new ActionItem(props, onUse));
    }

    public ItemBuilder<T> stacksTo(int n) {
        props.stacksTo(n);
        return this;
    }

    public ItemBuilder<T> fireResistant() {
        props.fireResistant();
        return this;
    }

    public ItemBuilder<T> food(FoodProperties f) {
        props.food(f);
        return this;
    }

    public ItemBuilder<T> tab(ResourceKey<CreativeModeTab> t) {
        this.tab = t;
        return this;
    }

    public ItemBuilder<T> tab(DeferredHolder<CreativeModeTab, CreativeModeTab> t) {
        this.tab = ResourceKey.create(Registries.CREATIVE_MODE_TAB, t.getId());
        return this;
    }

    public DeferredItem<T> register() {
        DeferredItem<T> item = services.items().registerItem(name, factory, props);
        if (tab != null) {
            CreativeTabsHelper.add(services, tab, item);
        }
        return item;
    }
}
