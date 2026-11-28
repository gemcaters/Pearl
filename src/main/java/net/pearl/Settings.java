package net.pearl;

import net.pearl.config.PearlConfig;
import net.pearl.config.Path;
import net.pearl.config.Range;
import net.pearl.config.Side;

@PearlConfig(side = Side.COMMON)
public class Settings {
    @Path("calc.precision")
    @Range(min = 0, max = 10)
    public static int calcPrecision = 4;
}
