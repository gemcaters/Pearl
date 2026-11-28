package net.pearl;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

// This class will not load on dedicated servers. Accessing client side code from here is safe.
@Mod(value = Pearl.MODID, dist = Dist.CLIENT)
public class PearlClient {
    public PearlClient() {
    }
}
