package net.pearl.config;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Marks a class whose static fields are config entries. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface PearlConfig {
    Side side() default Side.COMMON;

    /** Optional file name (e.g. "mymod-extra.toml", "mymod.yaml"). Empty uses the default name. */
    String file() default "";

    /** The format for this config (defaults to TOML, auto-inferred if file name has .yaml/.yml/.json). */
    ConfigFormat format() default ConfigFormat.TOML;
}
