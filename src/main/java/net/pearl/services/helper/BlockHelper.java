
package net.pearl.services.helper;

import java.util.function.Function;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.pearl.services.Services;

public final class BlockHelper {

    private BlockHelper() {}

    public static DeferredBlock<Block> simple(
            Services s,
            String name
    ) {
        return s.blocks().registerSimpleBlock(
                name,
                BlockBehaviour.Properties.of()
        );
    }

    public static DeferredBlock<Block> simple(
            Services s,
            String name,
            BlockBehaviour.Properties props
    ) {
        return s.blocks().registerSimpleBlock(name, props);
    }

    public static <T extends Block> DeferredBlock<T> register(
            Services s,
            String name,
            Function<BlockBehaviour.Properties, T> factory,
            BlockBehaviour.Properties props
    ) {
        return s.blocks().registerBlock(name, factory, props);
    }
}
