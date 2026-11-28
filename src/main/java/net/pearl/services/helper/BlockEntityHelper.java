
package net.pearl.services.helper;

import java.util.function.Supplier;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.pearl.services.Services;

public final class BlockEntityHelper {

    private BlockEntityHelper() {}

    @SafeVarargs
    public static <T extends BlockEntity> DeferredHolder<
            BlockEntityType<?>,
            BlockEntityType<T>
            > register(
            Services s,
            String name,
            BlockEntityType.BlockEntitySupplier<T> factory,
            Supplier<? extends Block>... blocks
    ) {
        return s.blockEntities().register(
                name,
                () -> BlockEntityType.Builder.of(
                        factory,
                        java.util.Arrays.stream(blocks)
                                .map(Supplier::get)
                                .toArray(Block[]::new)
                ).build(null)
        );
    }
}
