package net.pearl.services.helper;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.pearl.client.ClientCommandRegistrar;

/**
 * Registers commands in one line, and replies the right way on client or server.
 * Call from your mod constructor. No event subscriber needed.
 */
public final class CommandHelper {
    private CommandHelper() {}

    /** Register on the server (dedicated and integrated). */
    @SafeVarargs
    public static void server(LiteralArgumentBuilder<CommandSourceStack>... commands) {
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> {
            for (LiteralArgumentBuilder<CommandSourceStack> command : commands) {
                event.getDispatcher().register(command);
            }
        });
    }

    /** Register as a client command. Does nothing on a dedicated server. */
    @SafeVarargs
    public static void client(LiteralArgumentBuilder<CommandSourceStack>... commands) {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientCommandRegistrar.register(commands);
        }
    }

    /** Register on both sides. */
    @SafeVarargs
    public static void both(LiteralArgumentBuilder<CommandSourceStack>... commands) {
        server(commands);
        client(commands);
    }

    /** Success reply. Works for server and client commands. */
    public static void success(CommandSourceStack source, Component message) {
        if (isClientSource(source)) {
            send(source, message);
        } else {
            source.sendSuccess(() -> message, false);
        }
    }

    /** Failure reply (red). Works for server and client commands. */
    public static void failure(CommandSourceStack source, Component message) {
        if (isClientSource(source)) {
            send(source, message.copy().withStyle(ChatFormatting.RED));
        } else {
            source.sendFailure(message);
        }
    }

    // NeoForge's client command source throws when asked for the server.
    private static boolean isClientSource(CommandSourceStack source) {
        try {
            return source.getServer() == null;
        } catch (UnsupportedOperationException e) {
            return true;
        }
    }

    private static void send(CommandSourceStack source, Component message) {
        Entity entity = source.getEntity();
        if (entity != null) {
            entity.sendSystemMessage(message);
        }
    }
}
