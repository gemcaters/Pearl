
package net.pearl.services;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public class Services {

    private final String modId;
    private final IEventBus bus;

    private final DeferredRegister.Items items;
    private final DeferredRegister<CreativeModeTab> tabs;
    private final DeferredRegister<BlockEntityType<?>> blockEntities;
    private final DeferredRegister.Blocks blocks;
    private final DeferredRegister<DataComponentType<?>> dataComponents;

    private Services(String modId, IEventBus bus) {
        this.modId = modId;
        this.bus = bus;

        this.items = DeferredRegister.createItems(modId);

        this.tabs = DeferredRegister.create(
                Registries.CREATIVE_MODE_TAB, modId
        );

        this.blocks = DeferredRegister.createBlocks(modId);

        this.blockEntities = DeferredRegister.create(
                Registries.BLOCK_ENTITY_TYPE, modId
        );

        this.dataComponents = DeferredRegister.create(
                Registries.DATA_COMPONENT_TYPE, modId
        );

        items.register(bus);
        tabs.register(bus);
        blocks.register(bus);
        blockEntities.register(bus);
        dataComponents.register(bus);
    }

    public static Services of(String modId, IEventBus bus) {
        return new Services(modId, bus);
    }

    public String modId() {
        return modId;
    }

    public IEventBus bus() {
        return bus;
    }

    public DeferredRegister.Items items() {
        return items;
    }

    public DeferredRegister<CreativeModeTab> tabs() {
        return tabs;
    }

    public DeferredRegister.Blocks blocks() {
        return blocks;
    }

    public DeferredRegister<BlockEntityType<?>> blockEntities() {
        return blockEntities;
    }

    public DeferredRegister<DataComponentType<?>> dataComponents() {
        return dataComponents;
    }
}
