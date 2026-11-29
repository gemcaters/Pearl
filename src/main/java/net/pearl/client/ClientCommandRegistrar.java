package net.pearl.client;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client-only part of CommandHelper. Kept in its own class so a dedicated
 * server never loads it.
 */
public final class ClientCommandRegistrar {
    private ClientCommandRegistrar() {}

    @SafeVarargs
    public static void register(LiteralArgumentBuilder<CommandSourceStack>... commands) {
        NeoForge.EVENT_BUS.addListener((RegisterClientCommandsEvent event) -> {
            for (LiteralArgumentBuilder<CommandSourceStack> command : commands) {
                event.getDispatcher().register(command);
            }
        });
    }
}
