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
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/**
 * @author Abytzu
 */
@Environment(EnvType.CLIENT)
public class ArcaneBackpacksClient implements ClientModInitializer {

    public static KeyBinding OPEN_BAG_KEY;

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
                KeyBinding.Category.create(Identifier.of("arcanebackpacks", "keys"))
            )
        );

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (OPEN_BAG_KEY.wasPressed()) onKey();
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

    public static Text getKeyBindCharacter() {
        return (OPEN_BAG_KEY == null || OPEN_BAG_KEY.isUnbound())
            ? null : OPEN_BAG_KEY.getBoundKeyLocalizedText();
    }
}
