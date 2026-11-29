package net.pearl.dependency;

import org.apache.maven.artifact.versioning.ArtifactVersion;
import org.apache.maven.artifact.versioning.InvalidVersionSpecificationException;
import org.apache.maven.artifact.versioning.VersionRange;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import net.pearl.Pearl;
import net.pearl.config.Side;
import net.pearl.dependency.PearlDependencies.Dep;

/** Reads @PearlDependencies and tells you whether a class is allowed to load. */
public final class DependencyManager {
    private DependencyManager() {}

    /** True if the class has no @PearlDependencies, or all its rules pass on the current side. */
    public static boolean check(Class<?> cls) {
        PearlDependencies meta = cls.getAnnotation(PearlDependencies.class);
        if (meta == null) return true;

        boolean ok = true;
        for (Dep dep : meta.value()) {
            if (!appliesHere(dep.side())) continue;

            boolean present = isPresent(dep);
            switch (dep.type()) {
                case REQUIRED -> {
                    if (!present) {
                        Pearl.LOGGER.info("Skipping {}: required mod '{}' {} is missing",
                                cls.getSimpleName(), dep.modId(), dep.versionRange());
                        ok = false;
                    }
                }
                case INCOMPATIBLE -> {
                    if (present) {
                        Pearl.LOGGER.info("Skipping {}: incompatible mod '{}' {} is present",
                                cls.getSimpleName(), dep.modId(), dep.versionRange());
                        ok = false;
                    }
                }
                case OPTIONAL -> Pearl.LOGGER.debug("{}: optional mod '{}' present = {}",
                        cls.getSimpleName(), dep.modId(), present);
            }
        }
        return ok;
    }

    /** Runs the action only if {@link #check(Class)} passes. Returns whether it ran. */
    public static boolean run(Class<?> cls, Runnable action) {
        if (!check(cls)) return false;
        action.run();
        return true;
    }

    /** True if the mod is loaded, any version. */
    public static boolean isLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    private static boolean appliesHere(Side side) {
        return switch (side) {
            case COMMON -> true;
            case CLIENT -> FMLEnvironment.dist == Dist.CLIENT;
            case SERVER -> FMLEnvironment.dist == Dist.DEDICATED_SERVER;
        };
    }

    private static boolean isPresent(Dep dep) {
        var container = ModList.get().getModContainerById(dep.modId());
        if (container.isEmpty()) return false;

        String spec = dep.versionRange();
        if (spec.isEmpty() || spec.equals("*")) return true;

        try {
            VersionRange range = VersionRange.createFromVersionSpec(spec);
            ArtifactVersion version = container.get().getModInfo().getVersion();
            return range.containsVersion(version);
        } catch (InvalidVersionSpecificationException e) {
            throw new IllegalArgumentException(
                    "Invalid versionRange '" + spec + "' for mod '" + dep.modId() + "'", e);
        }
    }
}
