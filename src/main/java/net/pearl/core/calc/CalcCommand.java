package net.pearl.core.calc;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.pearl.Settings;

/** Shared /calc command. Client and server only differ in how they reply. */
public final class CalcCommand {
    private CalcCommand() {}

    public interface Replier {
        void success(CommandSourceStack source, Component message);

        void failure(CommandSourceStack source, Component message);
    }

    public static LiteralArgumentBuilder<CommandSourceStack> create(Replier replier) {
        return Commands.literal("calc")
                .then(Commands.argument("expression", StringArgumentType.greedyString())
                        .executes(ctx -> {
                            String expression = StringArgumentType.getString(ctx, "expression");
                            try {
                                double value = Calc.eval(expression);
                                String result = Calc.format(value, Settings.calcPrecision);
                                replier.success(ctx.getSource(), Component.literal(expression + " = " + result));
                                return 1;
                            } catch (Calc.CalcException e) {
                                replier.failure(ctx.getSource(), Component.literal(e.getMessage()));
                                return 0;
                            }
                        }));
    }
}
