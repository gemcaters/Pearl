package net.pearl;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.pearl.config.ConfigManager;

// This class will not load on dedicated servers. Accessing client side code from here is safe.
@Mod(value = Pearl.MODID, dist = Dist.CLIENT)
public class PearlClient {
    public PearlClient(IEventBus modEventBus, ModContainer container) {
        ConfigManager.register(ClientSettings.class, container, modEventBus);

        // Register ToolTipKeyFeatures key mapping and event listeners
        modEventBus.addListener(net.pearl.features.ToolTipKeyFeatures::onRegisterKeyMappings);
        net.pearl.features.ToolTipKeyFeatures.init();
    }
}
