
package net.pearl.services.helper;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.pearl.services.Services;

public final class BlockItemHelper {

    private BlockItemHelper() {}

    public static DeferredItem<BlockItem> register(
            Services s,
            DeferredBlock<? extends Block> block
    ) {
        return s.items().registerSimpleBlockItem(block);
    }
}
