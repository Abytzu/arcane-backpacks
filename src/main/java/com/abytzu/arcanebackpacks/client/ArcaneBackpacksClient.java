package com.abytzu.arcanebackpacks.client;

import com.abytzu.arcanebackpacks.component.BackpackContentsComponent;
import com.abytzu.arcanebackpacks.component.BackpackIconComponent;
import com.abytzu.arcanebackpacks.item.BackpackItem;
import com.abytzu.arcanebackpacks.network.OpenBackpackPayload;
import com.abytzu.arcanebackpacks.registry.ModRegistries;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import org.lwjgl.glfw.GLFW;

@Environment(EnvType.CLIENT)
public class ArcaneBackpacksClient implements ClientModInitializer {

    public static KeyBinding OPEN_BACKPACK_KEY;

    @Override
    public void onInitializeClient() {
        // Register S2C customize screen packet
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playS2C()
                .register(com.abytzu.arcanebackpacks.network.OpenCustomizePayload.ID,
                        com.abytzu.arcanebackpacks.network.OpenCustomizePayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(
                com.abytzu.arcanebackpacks.network.OpenCustomizePayload.ID,
                (payload, context) -> {
                    net.minecraft.util.Hand hand = payload.hand() == 0
                            ? net.minecraft.util.Hand.MAIN_HAND
                            : net.minecraft.util.Hand.OFF_HAND;
                    context.client().execute(() ->
                            context.client().setScreen(new BackpackCustomizeScreen(hand)));
                });

        // Register C2S customize save packet type on client
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playC2S()
                .register(com.abytzu.arcanebackpacks.network.SaveCustomizationPayload.ID,
                        com.abytzu.arcanebackpacks.network.SaveCustomizationPayload.CODEC);

        // ── Keybinding ─────────────────────────────────────────────────────
        OPEN_BACKPACK_KEY = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.arcanebackpacks.open",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_B,
            KeyBinding.Category.MISC
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!OPEN_BACKPACK_KEY.wasPressed()) return;
            if (client.player == null || client.currentScreen != null) return;

            // 1. Check main hand
            if (client.player.getMainHandStack().getItem() instanceof BackpackItem) {
                client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
                return;
            }

            // 2. Search hotbar slots 0-8
            for (int i = 0; i < 9; i++) {
                ItemStack s = client.player.getInventory().getStack(i);
                if (!s.isEmpty() && s.getItem() instanceof BackpackItem) {
                    client.player.getInventory().setSelectedSlot(i);
                    client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
                    return;
                }
            }

            // 3. Check off-hand
            if (client.player.getOffHandStack().getItem() instanceof BackpackItem) {
                client.interactionManager.interactItem(client.player, Hand.OFF_HAND);
                return;
            }

            // 4. Search full inventory slots 9-35 — send C2S packet so server opens it
            for (int i = 9; i < 36; i++) {
                ItemStack s = client.player.getInventory().getStack(i);
                if (!s.isEmpty() && s.getItem() instanceof BackpackItem) {
                    ClientPlayNetworking.send(new OpenBackpackPayload(i));
                    return;
                }
            }
        });

        // ── Tooltips ────────────────────────────────────────────────────────
        ItemTooltipCallback.EVENT.register((stack, tooltipContext, tooltipType, lines) -> {
            if (!(stack.getItem() instanceof BackpackItem bp)) return;

            BackpackContentsComponent contents = stack.get(ModRegistries.BACKPACK_CONTENTS);
            int used = (contents != null) ? contents.slots().size() : 0;
            lines.add(Text.literal("§7" + used + " / " + bp.getSlotCount() + " slots used"));

            if (bp.isSoulbound()) {
                lines.add(Text.literal("§5✦ Soulbound"));
            }

            BackpackIconComponent icon = stack.get(ModRegistries.BACKPACK_ICON);
            if (icon != null && icon.customName().isPresent()) {
                lines.add(Text.literal("§b✎ Custom name: " + icon.customName().get()));
            }
        });
    }
}
