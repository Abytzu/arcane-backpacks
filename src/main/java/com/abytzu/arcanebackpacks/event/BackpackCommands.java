package com.abytzu.arcanebackpacks.event;

import com.abytzu.arcanebackpacks.component.BackpackIconComponent;
import com.abytzu.arcanebackpacks.item.BackpackItem;
import com.abytzu.arcanebackpacks.registry.ModRegistries;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.argument.IdentifierArgumentType;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.CommandManager;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * /backpack rename <name> — sets custom name on held backpack
 * /backpack icon <item_id> — sets custom icon on held backpack
 * /backpack clear — clears custom name and icon
 */
public class BackpackCommands {

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(
                CommandManager.literal("backpack")
                    .then(CommandManager.literal("rename")
                        .then(CommandManager.argument("name", StringArgumentType.greedyString())
                            .executes(ctx -> {
                                String name = StringArgumentType.getString(ctx, "name");
                                ItemStack stack = ctx.getSource().getPlayer().getMainHandStack();
                                if (stack.getItem() instanceof BackpackItem) {
                                    BackpackIconComponent existing = stack.getOrDefault(
                                        ModRegistries.BACKPACK_ICON, BackpackIconComponent.EMPTY);
                                    stack.set(ModRegistries.BACKPACK_ICON, existing.withName(name));
                                    ctx.getSource().sendFeedback(
                                        () -> Text.literal("§aBackpack renamed to: §f" + name), false);
                                } else {
                                    ctx.getSource().sendError(Text.literal("Hold a backpack first."));
                                }
                                return 1;
                            })
                        )
                    )
                    .then(CommandManager.literal("icon")
                        .then(CommandManager.argument("item_id", IdentifierArgumentType.identifier())
                            .executes(ctx -> {
                                Identifier icon = IdentifierArgumentType.getIdentifier(ctx, "item_id");
                                ItemStack stack = ctx.getSource().getPlayer().getMainHandStack();
                                if (stack.getItem() instanceof BackpackItem) {
                                    BackpackIconComponent existing = stack.getOrDefault(
                                        ModRegistries.BACKPACK_ICON, BackpackIconComponent.EMPTY);
                                    stack.set(ModRegistries.BACKPACK_ICON, existing.withIcon(icon));
                                    ctx.getSource().sendFeedback(
                                        () -> Text.literal("§aIcon set to: §f" + icon), false);
                                } else {
                                    ctx.getSource().sendError(Text.literal("Hold a backpack first."));
                                }
                                return 1;
                            })
                        )
                    )
                    .then(CommandManager.literal("clear")
                        .executes(ctx -> {
                            ItemStack stack = ctx.getSource().getPlayer().getMainHandStack();
                            if (stack.getItem() instanceof BackpackItem) {
                                stack.remove(ModRegistries.BACKPACK_ICON);
                                ctx.getSource().sendFeedback(
                                    () -> Text.literal("§aBackpack customization cleared."), false);
                            } else {
                                ctx.getSource().sendError(Text.literal("Hold a backpack first."));
                            }
                            return 1;
                        })
                    )
            );
        });
    }
}
