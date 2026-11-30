package net.pearl.features;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/**
 * Feature allowing custom tooltips to appear ONLY while viewing an inventory screen
 * based on specific keys (Shift, custom KeyMapping, or arbitrary key conditions).
 */
@OnlyIn(Dist.CLIENT)
public final class ToolTipKeyFeatures {

    public static final String KEY_CATEGORY = "key.categories.pearl";
    public static final String KEY_TOOLTIP = "key.pearl.toggle_inventory_tooltip";

    private static final KeyMapping DEFAULT_TOOLTIP_KEY = new KeyMapping(
            KEY_TOOLTIP,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_LEFT_SHIFT,
            KEY_CATEGORY
    );

    private static final List<KeyMapping> DYNAMIC_KEY_MAPPINGS = new ArrayList<>();
    private static final List<TooltipRule> RULES = new ArrayList<>();
    private static boolean registered = false;

    static {
        DYNAMIC_KEY_MAPPINGS.add(DEFAULT_TOOLTIP_KEY);
    }

    private ToolTipKeyFeatures() {
    }

    /**
     * Initializes and registers the keybinds and tooltip event listener on the client.
     */
    public static void init() {
        if (registered) return;
        registered = true;
        NeoForge.EVENT_BUS.register(ToolTipKeyFeatures.class);
    }

    /**
     * Registers all key mappings with NeoForge's RegisterKeyMappingsEvent.
     */
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        for (KeyMapping km : DYNAMIC_KEY_MAPPINGS) {
            event.register(km);
        }
    }

    /**
     * Gets the default KeyMapping.
     */
    public static KeyMapping getDefaultKeyMapping() {
        return DEFAULT_TOOLTIP_KEY;
    }

    /**
     * Checks if the player is currently inside an inventory / container screen.
     */
    public static boolean isInInventoryScreen() {
        Minecraft mc = Minecraft.getInstance();
        return mc.screen instanceof AbstractContainerScreen<?>;
    }

    // ==========================================
    // ShiftToShowTooltip Methods
    // ==========================================

    /**
     * Adds a tooltip rule that appears only in an inventory while Shift (Left or Right) is held down.
     */
    public static void ShiftToShowTooltip(Predicate<ItemStack> itemFilter, BiConsumer<ItemStack, List<Component>> appender) {
        RULES.add(new TooltipRule(itemFilter, Screen::hasShiftDown, appender));
    }

    /**
     * Adds a tooltip line for an Item that appears only in an inventory while Shift is held down.
     */
    public static void ShiftToShowTooltip(Item item, Component line) {
        ShiftToShowTooltip(stack -> stack.is(item), (stack, lines) -> lines.add(line));
    }

    /**
     * Adds multiple tooltip lines for an Item that appear only in an inventory while Shift is held down.
     */
    public static void ShiftToShowTooltip(Item item, List<Component> lines) {
        ShiftToShowTooltip(stack -> stack.is(item), (stack, list) -> list.addAll(lines));
    }

    /**
     * Shows a hint like "Hold [Shift] for more info" when Shift is released,
     * and displays the detailed lines when Shift is held.
     */
    public static void ShiftToShowTooltip(Item item, Component hintWhenReleased, List<Component> linesWhenShift) {
        RULES.add(new TooltipRule(
                stack -> stack.is(item),
                () -> true, // active check handled inside appender
                (stack, list) -> {
                    if (Screen.hasShiftDown()) {
                        list.addAll(linesWhenShift);
                    } else if (hintWhenReleased != null) {
                        list.add(hintWhenReleased);
                    }
                }
        ));
    }

    // ==========================================
    // KeybindShowToolTip Methods
    // ==========================================

    /**
     * Adds a tooltip rule that appears in an inventory while a specific custom KeyMapping is held down.
     *
     * @param keyMapping custom keybind to check
     * @param itemFilter which items to apply this to
     * @param appender   consumer that appends tooltip components
     */
    public static void KeybindShowToolTip(KeyMapping keyMapping, Predicate<ItemStack> itemFilter, BiConsumer<ItemStack, List<Component>> appender) {
        if (!DYNAMIC_KEY_MAPPINGS.contains(keyMapping)) {
            DYNAMIC_KEY_MAPPINGS.add(keyMapping);
        }
        RULES.add(new TooltipRule(itemFilter, keyMapping::isDown, appender));
    }

    /**
     * Adds a tooltip for a specific Item while a custom KeyMapping is pressed.
     */
    public static void KeybindShowToolTip(KeyMapping keyMapping, Item item, Component line) {
        KeybindShowToolTip(keyMapping, stack -> stack.is(item), (stack, lines) -> lines.add(line));
    }

    /**
     * Adds multiple tooltip lines for a specific Item while a custom KeyMapping is pressed.
     */
    public static void KeybindShowToolTip(KeyMapping keyMapping, Item item, List<Component> lines) {
        KeybindShowToolTip(keyMapping, stack -> stack.is(item), (stack, list) -> list.addAll(lines));
    }

    /**
     * Adds a tooltip using a custom GLFW key code (e.g. GLFW.GLFW_KEY_LEFT_CONTROL, GLFW.GLFW_KEY_LEFT_ALT).
     */
    public static void KeybindShowToolTip(int glfwKeyCode, Item item, Component line) {
        KeybindShowToolTip(
                () -> InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), glfwKeyCode),
                stack -> stack.is(item),
                (stack, lines) -> lines.add(line)
        );
    }

    /**
     * Adds a tooltip using a custom boolean condition supplier (e.g., custom screen check, key check, or toggle).
     */
    public static void KeybindShowToolTip(BooleanSupplier keyActiveSupplier, Predicate<ItemStack> itemFilter, BiConsumer<ItemStack, List<Component>> appender) {
        RULES.add(new TooltipRule(itemFilter, keyActiveSupplier, appender));
    }

    // ==========================================
    // Event Handler
    // ==========================================

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        // Condition: Must be inside an inventory container screen
        if (!isInInventoryScreen()) {
            return;
        }

        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) return;

        List<Component> tooltipList = event.getToolTip();
        for (TooltipRule rule : RULES) {
            if (rule.filter.test(stack) && rule.activeCondition.getAsBoolean()) {
                rule.appender.accept(stack, tooltipList);
            }
        }
    }

    private record TooltipRule(Predicate<ItemStack> filter, BooleanSupplier activeCondition, BiConsumer<ItemStack, List<Component>> appender) {
    }
}
