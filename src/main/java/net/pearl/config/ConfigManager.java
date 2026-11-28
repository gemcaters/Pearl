package net.pearl.config;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Turns an annotated class into a NeoForge config.
 * Each mod calls {@link #register} once, so there is no shared static state.
 */
public final class ConfigManager {
    private ConfigManager() {}

    public static void register(Class<?> cls, ModContainer container, IEventBus bus) {
        PearlConfig meta = cls.getAnnotation(PearlConfig.class);
        if (meta == null) {
            throw new IllegalArgumentException(cls.getName() + " is missing @PearlConfig");
        }

        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        Map<Field, ModConfigSpec.ConfigValue<?>> entries = new LinkedHashMap<>();

        for (Field f : cls.getDeclaredFields()) {
            Path p = f.getAnnotation(Path.class);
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
                    changed.put(f.getAnnotation(Path.class).value(), newValue);
                }
            }

            if (changed.isEmpty()) return;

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
