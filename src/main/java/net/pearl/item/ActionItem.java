package net.pearl.item;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * An item that runs an action when used (right-click in the air, or on a block).
 * Pass the action as a lambda instead of writing a new Item class.
 */
public class ActionItem extends Item {

    /** Right-click in the air. Runs on both client and server. */
    @FunctionalInterface
    public interface OnUse {
        InteractionResult run(Level level, Player player, InteractionHand hand, ItemStack stack);
    }

    /** Right-click on a block. Runs on both client and server. */
    @FunctionalInterface
    public interface OnUseOnBlock {
        InteractionResult run(UseOnContext context);
    }

    /** Server-only action, used with {@link #serverSide(ServerAction)}. */
    @FunctionalInterface
    public interface ServerAction {
        void run(ServerPlayer player, ItemStack stack);
    }

    private final OnUse onUse;
    private final OnUseOnBlock onUseOnBlock;
    private final int cooldownTicks;

    public ActionItem(Properties properties, OnUse onUse) {
        this(properties, onUse, null, 0);
    }

    /** cooldownTicks: 20 ticks = 1 second. Use 0 for no cooldown. */
    public ActionItem(Properties properties, OnUse onUse, OnUseOnBlock onUseOnBlock, int cooldownTicks) {
        super(properties);
        this.onUse = onUse;
        this.onUseOnBlock = onUseOnBlock;
        this.cooldownTicks = cooldownTicks;
    }

    /** Wraps a server-only action: runs only on the server, and the client just swings the arm. */
    public static OnUse serverSide(ServerAction action) {
        return (level, player, hand, stack) -> {
            if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
                action.run(serverPlayer, stack);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        };
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (onUse == null) {
            return super.use(level, player, hand);
        }
        ItemStack stack = player.getItemInHand(hand);
        InteractionResult result = onUse.run(level, player, hand, stack);
        if (result.consumesAction() && cooldownTicks > 0) {
            player.getCooldowns().addCooldown(this, cooldownTicks);
        }
        return new InteractionResultHolder<>(result, stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (onUseOnBlock == null) {
            return super.useOn(context);
        }
        InteractionResult result = onUseOnBlock.run(context);
        Player player = context.getPlayer();
        if (player != null && result.consumesAction() && cooldownTicks > 0) {
            player.getCooldowns().addCooldown(this, cooldownTicks);
        }
        return result;
    }
}
