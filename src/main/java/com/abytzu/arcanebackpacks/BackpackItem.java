package com.abytzu.arcanebackpacks;

import com.abytzu.arcanebackpacks.ArcaneBackpacksConfig;

import com.abytzu.arcanebackpacks.block.BackpackBlock;
import com.abytzu.arcanebackpacks.block.BackpackBlockEntity;
import com.abytzu.arcanebackpacks.upgrade.BackpackUpgrades;
import com.abytzu.arcanebackpacks.upgrade.UpgradeRegistry;
import com.abytzu.arcanebackpacks.upgrade.UpgradeType;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.component.ComponentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.dynamic.Codecs;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;

/**
 * @author Abytzu
 */
public class BackpackItem extends Item {

    public static final ComponentType<Integer> INVENTORY_ID =
        ComponentType.<Integer>builder()
            .codec(Codecs.NON_NEGATIVE_INT)
            .packetCodec(PacketCodecs.VAR_INT)
            .build();

    /** Void filter settings: filter slots + behavior options. */
    public static final net.minecraft.component.ComponentType<com.abytzu.arcanebackpacks.upgrade.FilterSettings> FILTER_SETTINGS =
        net.minecraft.component.ComponentType.<com.abytzu.arcanebackpacks.upgrade.FilterSettings>builder()
            .codec(com.abytzu.arcanebackpacks.upgrade.FilterSettings.CODEC)
            .packetCodec(com.abytzu.arcanebackpacks.upgrade.FilterSettings.PACKET_CODEC)
            .build();

    public static final net.minecraft.component.ComponentType<com.abytzu.arcanebackpacks.upgrade.VoidSettings> VOID_SETTINGS =
        net.minecraft.component.ComponentType.<com.abytzu.arcanebackpacks.upgrade.VoidSettings>builder()
            .codec(com.abytzu.arcanebackpacks.upgrade.VoidSettings.CODEC)
            .packetCodec(com.abytzu.arcanebackpacks.upgrade.VoidSettings.PACKET_CODEC)
            .build();

    /** Snapshot of backpack contents for tooltip preview. Updated on bag close. */
    public static final ComponentType<java.util.List<net.minecraft.item.ItemStack>> PREVIEW_ITEMS =
        ComponentType.<java.util.List<net.minecraft.item.ItemStack>>builder()
            .codec(net.minecraft.item.ItemStack.OPTIONAL_CODEC.listOf())
            .packetCodec(net.minecraft.item.ItemStack.OPTIONAL_PACKET_CODEC.collect(
                net.minecraft.network.codec.PacketCodecs.toList()))
            .build();

    public static final ComponentType<ItemStack> ICON_ITEM =
        ComponentType.<ItemStack>builder()
            .codec(ItemStack.OPTIONAL_CODEC)
            .packetCodec(ItemStack.OPTIONAL_PACKET_CODEC)
            .build();

    public static ItemStack getIcon(ItemStack stack) {
        ItemStack icon = stack.get(ICON_ITEM);
        return icon == null ? ItemStack.EMPTY : icon;
    }

    public static void setIcon(ItemStack stack, ItemStack icon) {
        if (icon.isEmpty()) {
            stack.remove(ICON_ITEM);
        } else {
            ItemStack sanitized = new ItemStack(icon.getItem());
            sanitized.remove(ICON_ITEM);
            stack.set(ICON_ITEM, sanitized);
        }
    }

    public final BackpackType type;

    public BackpackType getType() { return this.type; }

    public BackpackItem(BackpackType type, Item.Settings settings) {
        super(settings.maxCount(1));
        this.type = type;
    }

    /** Normal right-click: open backpack inventory. */
    @Override
    public ActionResult use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (player.isSneaking()) {
            // Handled by useOnBlock — PASS here so useOnBlock fires
            return ActionResult.PASS;
        }
        if (!world.isClient()) {
            int bagSlot = hand == Hand.MAIN_HAND ? player.getInventory().selectedSlot : -1;
            ArcaneBackpacksCommon.openBackpackInventory(stack, player, bagSlot);
        }
        return ActionResult.SUCCESS;
    }

    /**
     * Shift+Right-click on a block surface: place the backpack as a block.
     * The block stores this ItemStack so all data (inventory ID, name, upgrades) is preserved.
     */
    @Override
    public ActionResult useOnBlock(ItemUsageContext ctx) {
        PlayerEntity player = ctx.getPlayer();
        if (player == null || !player.isSneaking()) return ActionResult.PASS;

        World world = ctx.getWorld();
        BlockPos pos = ctx.getBlockPos().offset(ctx.getSide());
        ItemStack stack = ctx.getStack();

        if (!world.getBlockState(pos).isAir()) return ActionResult.PASS;
        BackpackBlock tierBlock = ArcaneBackpacks.BACKPACK_BLOCKS.get(this.type);
        if (tierBlock == null || BackpackBlock.BLOCK_ENTITY_TYPE == null) return ActionResult.PASS;

        if (!world.isClient()) {
            // Place tier-specific block
            BlockState state = tierBlock.getDefaultState();
            world.setBlockState(pos, state);
            BlockEntity be = world.getBlockEntity(pos);
            if (be instanceof BackpackBlockEntity bpe) {
                // Make sure inventory exists
                if (!stack.contains(BackpackItem.INVENTORY_ID)) {
                    int idx = com.abytzu.arcanebackpacks.storage.BackpackStorageManager
                        .createInventoryIndex(type);
                    stack.set(BackpackItem.INVENTORY_ID, idx);
                // Initialize empty preview immediately so tooltip works on first hover
                if (!stack.contains(BackpackItem.PREVIEW_ITEMS)) {
                    stack.set(BackpackItem.PREVIEW_ITEMS, java.util.List.of());
                }
                }
                bpe.backpackStack = stack.copyWithCount(1);
                bpe.markDirty();
            }
            // Consume one from hand
            if (!player.isCreative()) stack.decrement(1);
            // Play place sound
            BlockSoundGroup sounds = state.getSoundGroup();
            world.playSound(null, pos, sounds.getPlaceSound(), SoundCategory.BLOCKS,
                sounds.getVolume(), sounds.getPitch());
        }
        return ActionResult.SUCCESS;
    }

    public void appendTooltip(ItemStack stack, TooltipContext ctx, List<Text> tooltip, TooltipType flag) {
        tooltip.add(Text.translatable("arcanebackpacks.backpacks.info.one",
            Text.literal(Integer.toString(this.type.getSlots())).formatted(Formatting.GOLD))
            .formatted(Formatting.AQUA));

        Text key = ArcaneBackpacksClient.getKeyBindCharacter();
        if (key != null)
            tooltip.add(Text.translatable("arcanebackpacks.backpacks.info.two", key)
                .formatted(Formatting.AQUA));

        tooltip.add(Text.literal("Shift+Right-click to place").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Shift-click in inventory to quick-transfer items").formatted(Formatting.DARK_GRAY));

        // Preview hint — grid is rendered via getTooltipData() below the name,
        // text lines from appendTooltip appear after the grid in 1.21.11
        ArcaneBackpacksConfig previewCfg = ArcaneBackpacksConfig.get();
        if (previewCfg.previewEnabled && stack.contains(PREVIEW_ITEMS)) {
            java.util.List<ItemStack> preview = stack.get(PREVIEW_ITEMS);
            if (preview != null && !preview.isEmpty()) {
                tooltip.add(Text.literal("Contains " + preview.size() + " stack" + (preview.size() == 1 ? "" : "s"))
                    .formatted(Formatting.DARK_AQUA));
            } else if (!previewCfg.previewAlwaysOn) {
                tooltip.add(Text.literal("Hold Shift to preview contents").formatted(Formatting.DARK_GRAY));
            }
        }

        if (UpgradeRegistry.UPGRADES_COMPONENT != null) {
            BackpackUpgrades upgrades = UpgradeRegistry.getUpgrades(stack);
            if (!upgrades.upgrades().isEmpty()) {
                tooltip.add(Text.translatable("arcanebackpacks.backpacks.upgrades")
                    .formatted(Formatting.YELLOW));
                for (UpgradeType ut : upgrades.upgrades()) {
                    String uk = "arcanebackpacks.upgrade." + ut.name().toLowerCase();
                    tooltip.add(Text.literal("  • ").append(
                        Text.translatable(uk)).formatted(Formatting.GRAY));
                }
            }
        }

        if (flag.isAdvanced() && stack.contains(INVENTORY_ID))
            tooltip.add(Text.translatable("arcanebackpacks.backpacks.info.inventory_index",
                stack.get(INVENTORY_ID)));
    }
}
