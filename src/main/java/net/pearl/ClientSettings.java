package net.pearl;

import net.pearl.config.PearlConfig;
import net.pearl.config.Path;
import net.pearl.config.Side;

@PearlConfig(side = Side.CLIENT)
public class ClientSettings {
    @Path("telemetry.disable")
    public static boolean noTelemetry = true;
}
