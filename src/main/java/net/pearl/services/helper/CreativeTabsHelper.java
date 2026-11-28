package net.pearl.services.helper;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.pearl.services.Services;

public class CreativeTabsHelper {
    /** Create a new tab. Title key: itemGroup.&lt;modid&gt;.&lt;name&gt; (add it to your lang file). */
    public static DeferredHolder<CreativeModeTab, CreativeModeTab> create(
            Services s, String name, Supplier<ItemStack> icon) {
        return s.tabs().register(name, () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup." + s.modId() + "." + name))
                .icon(icon)
                .build());
    }

    /** Add items to any tab (vanilla or custom). */
    @SafeVarargs
    public static void add(Services s, ResourceKey<CreativeModeTab> tab,
            Supplier<? extends ItemLike>... items) {
        s.bus().addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (!e.getTabKey().equals(tab)) return;
            for (Supplier<? extends ItemLike> item : items) {
                e.accept(item.get());
            }
        });
    }

    @SafeVarargs
    public static void add(Services s, DeferredHolder<CreativeModeTab, CreativeModeTab> tab,
            Supplier<? extends ItemLike>... items) {
        add(s, ResourceKey.create(Registries.CREATIVE_MODE_TAB, tab.getId()), items);
    }

    /** Batch: one listener for a whole tab -> items table. */
    public static void addAll(Services s,
            Map<ResourceKey<CreativeModeTab>, List<Supplier<? extends ItemLike>>> table) {
        s.bus().addListener((BuildCreativeModeTabContentsEvent e) -> {
            List<Supplier<? extends ItemLike>> list = table.get(e.getTabKey());
            if (list == null) return;
            for (Supplier<? extends ItemLike> item : list) {
                e.accept(item.get());
            }
        });
    }
}
