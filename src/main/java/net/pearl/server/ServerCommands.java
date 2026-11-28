package net.pearl.server;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.pearl.Pearl;
import net.pearl.core.calc.CalcCommand;

@EventBusSubscriber(modid = Pearl.MODID)
public final class ServerCommands {
    private ServerCommands() {}

    private static final CalcCommand.Replier REPLIER = new CalcCommand.Replier() {
        @Override
        public void success(CommandSourceStack source, Component message) {
            source.sendSuccess(() -> message, false);
        }

        @Override
        public void failure(CommandSourceStack source, Component message) {
            source.sendFailure(message);
        }
    };

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(CalcCommand.create(REPLIER));
    }
}
