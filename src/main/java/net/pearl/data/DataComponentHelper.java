package net.pearl.data;

import java.util.function.Supplier;

import com.mojang.serialization.Codec;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.pearl.services.Services;

/**
 * Data components are the 1.21 replacement for item NBT.
 * Register a component in one line, then read and write it on any ItemStack.
 */
public final class DataComponentHelper {
    private DataComponentHelper() {}

    /** Full control: saved to disk (codec) and sent to clients (streamCodec). */
    public static <T> DeferredHolder<DataComponentType<?>, DataComponentType<T>> register(
            Services s,
            String name,
            Codec<T> codec,
            StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec) {
        return s.dataComponents().register(name, () ->
                DataComponentType.<T>builder()
                        .persistent(codec)
                        .networkSynchronized(streamCodec)
                        .build());
    }

    /** Saved to disk only, not sent to clients. */
    public static <T> DeferredHolder<DataComponentType<?>, DataComponentType<T>> persistentOnly(
            Services s, String name, Codec<T> codec) {
        return s.dataComponents().register(name, () ->
                DataComponentType.<T>builder()
                        .persistent(codec)
                        .build());
    }

    // --- shortcuts for common types ---

    public static DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> integer(Services s, String name) {
        return register(s, name, Codec.INT, ByteBufCodecs.VAR_INT);
    }

    public static DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> bool(Services s, String name) {
        return register(s, name, Codec.BOOL, ByteBufCodecs.BOOL);
    }

    public static DeferredHolder<DataComponentType<?>, DataComponentType<String>> string(Services s, String name) {
        return register(s, name, Codec.STRING, ByteBufCodecs.STRING_UTF8);
    }

    public static DeferredHolder<DataComponentType<?>, DataComponentType<Double>> decimal(Services s, String name) {
        return register(s, name, Codec.DOUBLE, ByteBufCodecs.DOUBLE);
    }

    // --- reading and writing on stacks ---

    public static <T> T get(ItemStack stack, Supplier<DataComponentType<T>> type, T fallback) {
        return stack.getOrDefault(type.get(), fallback);
    }

    public static <T> void set(ItemStack stack, Supplier<DataComponentType<T>> type, T value) {
        stack.set(type.get(), value);
    }

    public static <T> boolean has(ItemStack stack, Supplier<DataComponentType<T>> type) {
        return stack.has(type.get());
    }

    public static <T> void remove(ItemStack stack, Supplier<DataComponentType<T>> type) {
        stack.remove(type.get());
    }
}
