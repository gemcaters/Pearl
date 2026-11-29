package net.pearl.dependency;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import net.pearl.config.Side;

/**
 * Declares which other mods a class (for example a compat module) needs or conflicts with.
 * Check it with {@link DependencyManager#check(Class)} or {@link DependencyManager#run(Class, Runnable)}.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface PearlDependencies {
    Dep[] value();

    @Retention(RetentionPolicy.RUNTIME)
    @Target({})
    @interface Dep {
        /** Mod id to look for. */
        String modId();

        /** Accepted versions, Maven range syntax (e.g. "[1.2,)"). "*" means any version. */
        String versionRange() default "*";

        /** How this mod affects loading. */
        Type type() default Type.REQUIRED;

        /** Side the check applies on. COMMON means both. */
        Side side() default Side.COMMON;
    }

    enum Type {
        /** The mod (in range) must be present, otherwise the class is skipped. */
        REQUIRED,
        /** Informational only, never blocks. */
        OPTIONAL,
        /** If the mod (in range) is present, the class is skipped. */
        INCOMPATIBLE
    }
}
