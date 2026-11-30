package net.pearl.config;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.pearl.features.TomlHelper;
import net.pearl.features.YamlHelper;

/**
 * Turns an annotated class into a Pearl config.
 * Supports NeoForge standard TOML configs as well as standalone TOML and YAML configs.
 */
public final class ConfigManager {
    private ConfigManager() {}

    /**
     * Registers an annotated config class with NeoForge or standalone custom format (YAML/TOML).
     */
    public static void register(Class<?> cls, ModContainer container, IEventBus bus) {
        PearlConfig meta = cls.getAnnotation(PearlConfig.class);
        if (meta == null) {
            throw new IllegalArgumentException(cls.getName() + " is missing @PearlConfig");
        }

        ConfigFormat format = meta.format();
        if (!meta.file().isEmpty()) {
            format = ConfigFormat.fromFileName(meta.file());
        }

        // If YAML format is requested, handle via standalone YAML manager
        if (format == ConfigFormat.YAML) {
            registerStandalone(cls, meta, ConfigFormat.YAML);
            return;
        }

        // Standard NeoForge TOML registration
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        Map<Field, ModConfigSpec.ConfigValue<?>> entries = new LinkedHashMap<>();

        for (Field f : cls.getDeclaredFields()) {
            net.pearl.config.Path p = f.getAnnotation(net.pearl.config.Path.class);
            if (p == null) continue;

            int mod = f.getModifiers();
            if (!Modifier.isStatic(mod) || Modifier.isFinal(mod)) {
                throw new IllegalArgumentException(
                        cls.getName() + "." + f.getName() + " must be static and not final");
            }
            f.setAccessible(true);
            entries.put(f, define(builder, f, p.value()));
        }

        ModConfigSpec spec = builder.build();
        ModConfig.Type type = switch (meta.side()) {
            case CLIENT -> ModConfig.Type.CLIENT;
            case SERVER -> ModConfig.Type.SERVER;
            case COMMON -> ModConfig.Type.COMMON;
        };

        if (meta.file().isEmpty()) {
            container.registerConfig(type, spec);
        } else {
            container.registerConfig(type, spec, meta.file());
        }

        bus.addListener((ModConfigEvent.Loading e) -> {
            if (e.getConfig().getSpec() == spec) apply(cls, entries);
        });
        bus.addListener((ModConfigEvent.Reloading e) -> {
            if (e.getConfig().getSpec() == spec) apply(cls, entries);
        });
    }

    /**
     * Loads and registers standalone configs (YAML or custom TOML) directly from config directory.
     */
    public static void registerStandalone(Class<?> cls, PearlConfig meta, ConfigFormat format) {
        String fileName = meta.file();
        if (fileName.isEmpty()) {
            String sideName = meta.side().name().toLowerCase();
            fileName = cls.getSimpleName().toLowerCase() + "-" + sideName + (format == ConfigFormat.YAML ? ".yaml" : ".toml");
        }

        java.nio.file.Path configDir = FMLPaths.CONFIGDIR.get();
        java.nio.file.Path configFile = configDir.resolve(fileName);

        loadStandalone(cls, configFile, format);
    }

    /**
     * Loads standalone configuration file (YAML or TOML) into annotated static fields.
     */
    @SuppressWarnings("unchecked")
    public static void loadStandalone(Class<?> cls, java.nio.file.Path configFile, ConfigFormat format) {
        try {
            Map<String, Object> data = new LinkedHashMap<>();
            if (Files.exists(configFile)) {
                if (format == ConfigFormat.YAML) {
                    data = YamlHelper.parseToMap(configFile);
                } else {
                    data = TomlHelper.parseToMap(configFile);
                }
                if (data == null) {
                    data = new LinkedHashMap<>();
                }
            }

            Map<String, Object> changed = new HashMap<>();
            boolean needSave = !Files.exists(configFile);

            for (Field f : cls.getDeclaredFields()) {
                net.pearl.config.Path p = f.getAnnotation(net.pearl.config.Path.class);
                if (p == null) continue;

                f.setAccessible(true);
                String pathKey = p.value();
                Object currentVal = f.get(null);

                if (data.containsKey(pathKey)) {
                    Object fileVal = data.get(pathKey);
                    Object castedVal = coerceType(f.getType(), fileVal);
                    if (!Objects.equals(currentVal, castedVal)) {
                        f.set(null, castedVal);
                        changed.put(pathKey, castedVal);
                    }
                } else {
                    data.put(pathKey, currentVal);
                    needSave = true;
                }
            }

            if (needSave) {
                saveStandalone(data, configFile, format);
            }

            triggerListeners(cls, changed);
        } catch (Exception e) {
            throw new RuntimeException("Failed to load standalone config: " + configFile, e);
        }
    }

    /**
     * Saves standalone configuration map to file.
     */
    public static void saveStandalone(Map<String, Object> data, java.nio.file.Path configFile, ConfigFormat format) {
        try {
            if (format == ConfigFormat.YAML) {
                YamlHelper.write(configFile, data);
            } else {
                TomlHelper.write(configFile, data);
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to save standalone config: " + configFile, e);
        }
    }

    private static Object coerceType(Class<?> targetType, Object val) {
        if (val == null) return null;
        if (targetType == int.class || targetType == Integer.class) {
            return ((Number) val).intValue();
        }
        if (targetType == long.class || targetType == Long.class) {
            return ((Number) val).longValue();
        }
        if (targetType == double.class || targetType == Double.class) {
            return ((Number) val).doubleValue();
        }
        if (targetType == boolean.class || targetType == Boolean.class) {
            return Boolean.parseBoolean(val.toString());
        }
        if (targetType == String.class) {
            return val.toString();
        }
        return val;
    }

    private static ModConfigSpec.ConfigValue<?> define(
            ModConfigSpec.Builder b, Field f, String path) {
        try {
            Class<?> t = f.getType();
            Object def = f.get(null);
            Range r = f.getAnnotation(Range.class);

            if (t == boolean.class) {
                return b.define(path, (boolean) def);
            }
            if (t == int.class) {
                int min = r != null ? (int) r.min() : Integer.MIN_VALUE;
                int max = r != null ? (int) r.max() : Integer.MAX_VALUE;
                return b.defineInRange(path, (int) def, min, max);
            }
            if (t == long.class) {
                long min = r != null ? (long) r.min() : Long.MIN_VALUE;
                long max = r != null ? (long) r.max() : Long.MAX_VALUE;
                return b.defineInRange(path, (long) def, min, max);
            }
            if (t == double.class) {
                double min = r != null ? r.min() : -Double.MAX_VALUE;
                double max = r != null ? r.max() : Double.MAX_VALUE;
                return b.defineInRange(path, (double) def, min, max);
            }
            if (t == String.class) {
                return b.define(path, (String) def);
            }
            throw new IllegalArgumentException(
                    "Unsupported config type " + t.getSimpleName() + " on " + f.getName());
        } catch (IllegalAccessException ex) {
            throw new IllegalStateException(ex);
        }
    }

    /** Copies values into the static fields and runs @Listen methods for changed paths. */
    private static void apply(Class<?> cls, Map<Field, ModConfigSpec.ConfigValue<?>> entries) {
        Map<String, Object> changed = new HashMap<>();
        try {
            for (var entry : entries.entrySet()) {
                Field f = entry.getKey();
                Object newValue = entry.getValue().get();
                Object oldValue = f.get(null);
                if (!Objects.equals(oldValue, newValue)) {
                    f.set(null, newValue);
                    changed.put(f.getAnnotation(net.pearl.config.Path.class).value(), newValue);
                }
            }

            if (changed.isEmpty()) return;
            triggerListeners(cls, changed);
        } catch (IllegalAccessException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static void triggerListeners(Class<?> cls, Map<String, Object> changed) {
        if (changed.isEmpty()) return;
        try {
            for (Method m : cls.getDeclaredMethods()) {
                Listen l = m.getAnnotation(Listen.class);
                if (l == null || !changed.containsKey(l.value())) continue;
                if (!Modifier.isStatic(m.getModifiers())) {
                    throw new IllegalArgumentException(m.getName() + " must be static to use @Listen");
                }
                m.setAccessible(true);
                if (m.getParameterCount() == 0) {
                    m.invoke(null);
                } else {
                    m.invoke(null, changed.get(l.value()));
                }
            }
        } catch (IllegalAccessException | InvocationTargetException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
