package net.pearl.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.pearl.Pearl;
import net.pearl.core.calc.CalcCommand;

@EventBusSubscriber(modid = Pearl.MODID, value = Dist.CLIENT)
public final class ClientCommands {
    private ClientCommands() {}

    private static final CalcCommand.Replier REPLIER = new CalcCommand.Replier() {
        @Override
        public void success(CommandSourceStack source, Component message) {
            send(message);
        }

        @Override
        public void failure(CommandSourceStack source, Component message) {
            send(message.copy().withStyle(ChatFormatting.RED));
        }

        private void send(Component message) {
            if (Minecraft.getInstance().player != null) {
                Minecraft.getInstance().player.sendSystemMessage(message);
            }
        }
    };

    @SubscribeEvent
    public static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(CalcCommand.create(REPLIER));
    }
}
