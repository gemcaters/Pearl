package net.pearl;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.pearl.config.ConfigManager;
import net.pearl.core.calc.CalcCommand;
import net.pearl.services.helper.CommandHelper;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(Pearl.MODID)
public class Pearl {
    public static final String MODID = "pearl";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Pearl(IEventBus modEventBus, ModContainer container) {
        ConfigManager.register(Settings.class, container, modEventBus);

        // /calc on both client and server
        CommandHelper.both(CalcCommand.create());
    }
}
