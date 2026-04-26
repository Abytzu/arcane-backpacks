package com.abytzu.arcanebackpacks;

import com.abytzu.arcanebackpacks.packets.PacketOpenBag;
import com.abytzu.arcanebackpacks.screen.BackpackContainer;
import com.abytzu.arcanebackpacks.screen.BackpackContainerScreen;
import com.abytzu.arcanebackpacks.screen.UpgradeScreen;
import com.abytzu.arcanebackpacks.screen.customization.BackpackCustomizationScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.rendering.v1.TooltipComponentCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/**
 * @author Abytzu
 */
@Environment(EnvType.CLIENT)
public class ArcaneBackpacksClient implements ClientModInitializer {

    /** Updated every client tick — safe to read from ItemTooltipCallback. */
    public static volatile boolean SHIFT_HELD = false;

    public static KeyBinding OPEN_BAG_KEY;
    public static KeyBinding QUICK_TRANSFER_KEY;
    public static KeyBinding MAGNET_TOGGLE_KEY;
    private static boolean lastAltShift = false;
    private static final KeyBinding.Category CATEGORY =
        KeyBinding.Category.create(Identifier.of("arcanebackpacks", "keys"));

    @SuppressWarnings("deprecation")
    @Override
    public void onInitializeClient() {
        HandledScreens.<BackpackContainer, BackpackContainerScreen>register(
            ArcaneBackpacks.CONTAINER_TYPE, BackpackContainerScreen::new);

        OPEN_BAG_KEY = KeyBindingHelper.registerKeyBinding(
            new KeyBinding(
                "arcanebackpacks.keys.openbag",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_O,
                CATEGORY
            )
        );

        QUICK_TRANSFER_KEY = KeyBindingHelper.registerKeyBinding(
            new KeyBinding(
                "arcanebackpacks.keys.quicktransfer",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_UNKNOWN,
                CATEGORY
            )
        );
        MAGNET_TOGGLE_KEY = KeyBindingHelper.registerKeyBinding(
            new KeyBinding(
                "key.arcanebackpacks.magnet_toggle",
                GLFW.GLFW_KEY_UNKNOWN,
                CATEGORY
            ));

        // Register backpack preview tooltip component
        TooltipComponentCallback.EVENT.register(data -> {
            if (data instanceof com.abytzu.arcanebackpacks.client.BackpackTooltipData d)
                return new com.abytzu.arcanebackpacks.client.BackpackTooltipComponent(d);
            return null;
        });

        // Upgrade item tooltips
        ItemTooltipCallback.EVENT.register((stack, context, tooltipType, lines) -> {
            if (!(stack.getItem() instanceof com.abytzu.arcanebackpacks.upgrade.UpgradeItem upgrade)) return;

            // Dedup guard: check for .detail1 first, then .desc, as the first line we add.
            String firstLineKey = upgrade.getDescKey().replace(".desc", ".detail1");
            String firstLine = Text.translatable(firstLineKey).getString();
            if (firstLine.equals(firstLineKey)) {
                // No detail1 — use brief desc as the check key
                firstLine = Text.translatable(upgrade.getDescKey()).getString();
            }
            final String checkLine = firstLine;
            if (lines.stream().anyMatch(t -> t.getString().equals(checkLine))) return;

            // Add multi-line detail description (detail1 … detail5), or brief desc as fallback
            int insertAt = 1;
            for (int i = 1; i <= 5; i++) {
                String lineKey = upgrade.getDescKey().replace(".desc", ".detail" + i);
                String translated = Text.translatable(lineKey).getString();
                if (!translated.equals(lineKey)) {
                    lines.add(insertAt++, Text.translatable(lineKey).formatted(Formatting.GRAY));
                } else {
                    break;
                }
            }
            if (insertAt == 1) {
                lines.add(1, Text.translatable(upgrade.getDescKey()).formatted(Formatting.GRAY));
            }

            // Shift: show stored data (tank fluid/XP amounts)
            if (SHIFT_HELD) {
                upgrade.addShiftTooltip(stack, lines);
            } else if (upgrade.hasShiftContent(stack)) {
                lines.add(Text.literal("\u00a78[Shift] \u00a77View stored contents"));
            }
        });


        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (OPEN_BAG_KEY.wasPressed()) onKey();
            if (QUICK_TRANSFER_KEY.wasPressed()) onQuickTransfer(client);
            // Update shift state used by tooltip callback
            long _tw = client.getWindow().getHandle();
            SHIFT_HELD = GLFW.glfwGetKey(_tw, GLFW.GLFW_KEY_LEFT_SHIFT)  == GLFW.GLFW_PRESS
                      || GLFW.glfwGetKey(_tw, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
            if (MAGNET_TOGGLE_KEY.wasPressed()) toggleMagnet(client);
            checkAltShiftToggle(client);
        });
    }

    public static void openBackpackRenameScreen(int bagSlot, String currentName,
            BackpackType type, net.minecraft.util.math.BlockPos blockPos) {
        MinecraftClient.getInstance().setScreen(
            new BackpackCustomizationScreen(bagSlot, currentName, type, blockPos));
    }

    public static void openUpgradeScreen(Hand hand) {
        MinecraftClient.getInstance().setScreen(new UpgradeScreen(hand));
    }

    public static void onKey() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world != null && mc.currentScreen == null)
            ArcaneBackpacks.CHANNEL.sendToServer(new PacketOpenBag());
    }

    private static void checkAltShiftToggle(MinecraftClient mc) {
        if (mc.world == null || mc.player == null) return;
        long win = mc.getWindow().getHandle();
        boolean altHeld = org.lwjgl.glfw.GLFW.glfwGetKey(win, org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_ALT)   == org.lwjgl.glfw.GLFW.GLFW_PRESS
                       || org.lwjgl.glfw.GLFW.glfwGetKey(win, org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_ALT)  == org.lwjgl.glfw.GLFW.GLFW_PRESS;
        boolean shiftHeld = org.lwjgl.glfw.GLFW.glfwGetKey(win, org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_SHIFT)  == org.lwjgl.glfw.GLFW.GLFW_PRESS
                         || org.lwjgl.glfw.GLFW.glfwGetKey(win, org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_SHIFT) == org.lwjgl.glfw.GLFW.GLFW_PRESS;
        boolean both = altHeld && shiftHeld;
        if (both && !lastAltShift) {
            // Toggle previewAlwaysOn
            ArcaneBackpacksConfig cfg = ArcaneBackpacksConfig.get();
            cfg.previewAlwaysOn = !cfg.previewAlwaysOn;
            ArcaneBackpacksConfig.save();
            mc.player.sendMessage(
                net.minecraft.text.Text.literal("Preview Always On: ")
                    .append(net.minecraft.text.Text.literal(cfg.previewAlwaysOn ? "ON" : "OFF")
                        .formatted(cfg.previewAlwaysOn
                            ? net.minecraft.util.Formatting.GREEN
                            : net.minecraft.util.Formatting.RED)),
                true); // action bar message
        }
        lastAltShift = both;
    }

    public static void onQuickTransfer(MinecraftClient mc) {
        if (mc.world == null || mc.currentScreen != null) return;
        var inv = mc.player.getInventory();
        // Search full inventory (hotbar + main + offhand)
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (s.getItem() instanceof com.abytzu.arcanebackpacks.BackpackItem) {
                ArcaneBackpacks.CHANNEL.sendToServer(
                    new com.abytzu.arcanebackpacks.packets.PacketQuickTransfer(i));
                return;
            }
        }
        // Check trinket slot (bagSlot = -1)
        try {
            var opt = dev.emi.trinkets.api.TrinketsApi.getTrinketComponent(mc.player);
            if (opt.isPresent()) {
                for (var pair : opt.get().getAllEquipped()) {
                    if (pair.getRight().getItem() instanceof com.abytzu.arcanebackpacks.BackpackItem) {
                        ArcaneBackpacks.CHANNEL.sendToServer(
                            new com.abytzu.arcanebackpacks.packets.PacketQuickTransfer(-1));
                        return;
                    }
                }
            }
        } catch (Exception ignored) {}
    }

    public static Text getKeyBindCharacter() {
        return (OPEN_BAG_KEY == null || OPEN_BAG_KEY.isUnbound())
            ? null : OPEN_BAG_KEY.getBoundKeyLocalizedText();
    }
    private static void toggleMagnet(MinecraftClient client) {
        ArcaneBackpacks.CHANNEL.sendToServer(
            new com.abytzu.arcanebackpacks.packets.PacketToggleMagnet());
        // Show feedback message
        if (client.player != null) {
            // Server will send back the new state; just show a brief HUD message
            client.player.sendMessage(
                net.minecraft.text.Text.literal("Magnet: toggling..."), true);
        }
    }

}