package net.pearl;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.fml.common.Mod;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(Pearl.MODID)
public class Pearl {
    public static final String MODID = "pearl";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Pearl() {
    }
}
