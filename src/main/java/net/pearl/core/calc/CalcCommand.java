package net.pearl.core.calc;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.pearl.Settings;
import net.pearl.services.helper.CommandHelper;

/** Shared /calc command. Replies go through CommandHelper, so it works on client and server. */
public final class CalcCommand {
    private CalcCommand() {}

    public static LiteralArgumentBuilder<CommandSourceStack> create() {
        return Commands.literal("calc")
                .then(Commands.argument("expression", StringArgumentType.greedyString())
                        .executes(ctx -> {
                            String expression = StringArgumentType.getString(ctx, "expression");
                            try {
                                double value = Calc.eval(expression);
                                String result = Calc.format(value, Settings.calcPrecision);
                                CommandHelper.success(ctx.getSource(), Component.literal(expression + " = " + result));
                                return 1;
                            } catch (Calc.CalcException e) {
                                CommandHelper.failure(ctx.getSource(), Component.literal(e.getMessage()));
                                return 0;
                            }
                        }));
    }
}
