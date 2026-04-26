package com.abytzu.arcanebackpacks;

import com.abytzu.arcanebackpacks.block.BackpackBlock;
import net.minecraft.component.ComponentType;
import net.minecraft.util.math.BlockPos;
import com.abytzu.arcanebackpacks.block.BackpackBlockEntity;
import com.abytzu.arcanebackpacks.packets.PacketChannel;
import com.abytzu.arcanebackpacks.packets.PacketTankInteract;
import com.abytzu.arcanebackpacks.packets.PacketTankSync;
import com.abytzu.arcanebackpacks.packets.PacketUpgrade;
import com.abytzu.arcanebackpacks.upgrade.BackpackUpgrades;
import com.abytzu.arcanebackpacks.upgrade.UpgradeRegistry;
import com.abytzu.arcanebackpacks.upgrade.UpgradeType;
import com.abytzu.arcanebackpacks.upgrade.UpgradeTickHandler;
import com.abytzu.arcanebackpacks.packets.PacketOpenBag;
import com.abytzu.arcanebackpacks.packets.PacketRename;
import com.abytzu.arcanebackpacks.packets.PacketSetIcon;
import com.abytzu.arcanebackpacks.screen.BackpackContainer;
import com.abytzu.arcanebackpacks.tank.BackpackTank;
import com.abytzu.arcanebackpacks.storage.BackpackStorageManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.item.ItemStack;
import net.minecraft.block.AbstractBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.block.MapColor;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.item.ItemStack;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemGroups;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.registry.Registries;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.text.Text;
import net.minecraft.text.TextCodecs;
import net.minecraft.util.Identifier;

import java.util.HashSet;
import java.util.Set;

/**
 * @author Abytzu
 */
public class ArcaneBackpacks implements ModInitializer {

    public static final String MOD_ID = "arcanebackpacks";
    public static final PacketChannel CHANNEL = PacketChannel.create(MOD_ID);
    public static ScreenHandlerType<BackpackContainer> CONTAINER_TYPE;
    public static ComponentType<BackpackTank> TANK_COMPONENT;

    /** One block instance per backpack tier, for per-tier textures when placed. */
    public static final Map<BackpackType, BackpackBlock> BACKPACK_BLOCKS = new EnumMap<>(BackpackType.class);

    public static BackpackItem basicbackpack;
    public static BackpackItem ironbackpack;
    public static BackpackItem copperbackpack;
    public static BackpackItem silverbackpack;
    public static BackpackItem goldbackpack;
    public static BackpackItem diamondbackpack;
    public static BackpackItem obsidianbackpack;


    public static final PacketCodec<RegistryByteBuf, BackpackScreenData> BACKPACK_SCREEN_DATA_CODEC = PacketCodec.of(
        (data, buf) -> {
            buf.writeInt(data.type().ordinal());
            buf.writeInt(data.bagSlot());
            TextCodecs.PACKET_CODEC.encode(buf, data.bagName());
            buf.writeInt(data.inventoryIndex());
            buf.writeInt(data.bagsInThisBag().size());
            data.bagsInThisBag().forEach(buf::writeInt);
            buf.writeInt(data.bagsThisBagIsIn().size());
            data.bagsThisBagIsIn().forEach(buf::writeInt);
            buf.writeInt(data.layer());
            if (data.blockPos() != null) {
                buf.writeBoolean(true);
                buf.writeLong(data.blockPos().asLong());
            } else {
                buf.writeBoolean(false);
            }
            buf.writeVarInt(data.upgradeSlotCount());
            ItemStack.PACKET_CODEC.encode(buf, data.sourceStack() != null ? data.sourceStack() : ItemStack.EMPTY);
        },
        buf -> {
            int typeIndex = buf.readInt();
            BackpackType[] types = BackpackType.values();
            BackpackType type = typeIndex >= 0 && typeIndex < types.length ? types[typeIndex] : BackpackType.BASIC;
            int bagSlot = buf.readInt();
            Text bagName = TextCodecs.PACKET_CODEC.decode(buf);
            int inventoryIndex = buf.readInt();
            int size = buf.readInt();
            Set<Integer> bagsInThisBag = new HashSet<>();
            for (int i = 0; i < size; i++)
                bagsInThisBag.add(buf.readInt());
            size = buf.readInt();
            Set<Integer> bagsThisBagIsIn = new HashSet<>();
            for (int i = 0; i < size; i++)
                bagsThisBagIsIn.add(buf.readInt());
            int layer = buf.readInt();
            BlockPos blockPos = buf.readBoolean() ? BlockPos.fromLong(buf.readLong()) : null;
            int upgradeSlotCount = buf.readVarInt();
            net.minecraft.item.ItemStack sourceStack = ItemStack.PACKET_CODEC.decode(buf);
            return new BackpackScreenData(type, bagSlot, bagName, inventoryIndex,
                bagsInThisBag, bagsThisBagIsIn, layer, blockPos, upgradeSlotCount, sourceStack);
        }
    );

    public record BackpackScreenData(
        BackpackType type,
        int bagSlot,
        Text bagName,
        int inventoryIndex,
        Set<Integer> bagsInThisBag,
        Set<Integer> bagsThisBagIsIn,
        int layer,
        BlockPos blockPos,
        int upgradeSlotCount,
        net.minecraft.item.ItemStack sourceStack
    ) {}
    @Override
    public void onInitialize() {
        ArcaneBackpacksConfig.load();

        Registry.register(Registries.DATA_COMPONENT_TYPE,
            Identifier.of(MOD_ID, "inventory_id"), BackpackItem.INVENTORY_ID);
        Registry.register(Registries.DATA_COMPONENT_TYPE,
            Identifier.of(MOD_ID, "preview_items"), BackpackItem.PREVIEW_ITEMS);
        Registry.register(Registries.DATA_COMPONENT_TYPE,
            Identifier.of(MOD_ID, "icon"), BackpackItem.ICON_ITEM);
        Registry.register(Registries.DATA_COMPONENT_TYPE,
            Identifier.of(MOD_ID, "void_settings"), BackpackItem.VOID_SETTINGS);
        Registry.register(Registries.DATA_COMPONENT_TYPE,
            Identifier.of(MOD_ID, "filter_settings"), BackpackItem.FILTER_SETTINGS);

        TANK_COMPONENT = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of(MOD_ID, "tank"),
            ComponentType.<BackpackTank>builder()
                .codec(BackpackTank.CODEC)
                .packetCodec(BackpackTank.PACKET_CODEC)
                .build()
        );

        UpgradeRegistry.register();

        // Register one BackpackBlock per tier (for per-type textures when placed)
        for (BackpackType btype : BackpackType.values()) {
            String tierName = btype.name().toLowerCase() + "_backpack_block";
            Identifier bid = Identifier.of(MOD_ID, tierName);
            BackpackBlock block = Registry.register(Registries.BLOCK, bid,
                new BackpackBlock(AbstractBlock.Settings.create()
                    .registryKey(RegistryKey.of(RegistryKeys.BLOCK, bid))
                    .mapColor(MapColor.BROWN).strength(1.0f).nonOpaque()));
            BACKPACK_BLOCKS.put(btype, block);
        }
        // All tiers share one BlockEntity type
        BackpackBlock[] allBlocks = BACKPACK_BLOCKS.values().toArray(new BackpackBlock[0]);
        BackpackBlock.BLOCK_ENTITY_TYPE = Registry.register(
            Registries.BLOCK_ENTITY_TYPE,
            Identifier.of(MOD_ID, "backpack"),
            FabricBlockEntityTypeBuilder.create(BackpackBlockEntity::new, allBlocks).build());

        for (BackpackType type : BackpackType.values())
            type.registerItem();

        basicbackpack    = BackpackType.BASIC.getItem();
        ironbackpack     = BackpackType.IRON.getItem();
        copperbackpack   = BackpackType.COPPER.getItem();
        silverbackpack   = BackpackType.SILVER.getItem();
        goldbackpack     = BackpackType.GOLD.getItem();
        diamondbackpack  = BackpackType.DIAMOND.getItem();
        obsidianbackpack = BackpackType.OBSIDIAN.getItem();

        CONTAINER_TYPE = Registry.register(
            Registries.SCREEN_HANDLER,
            Identifier.of(MOD_ID, "container"),
            new ExtendedScreenHandlerType<>(
                (syncId, inventory, data) -> new BackpackContainer(syncId, inventory.player,
                    data.bagSlot(), data.bagName(), data.inventoryIndex(), data.type(),
                    data.bagsInThisBag(), data.bagsThisBagIsIn(), data.layer(), data.sourceStack(), data.blockPos(), data.upgradeSlotCount()),
                BACKPACK_SCREEN_DATA_CODEC
            )
        );

        Registry.register(Registries.RECIPE_SERIALIZER,
            Identifier.of(MOD_ID, "upgrade_backpack"),
            BackpackUpgradeRecipe.SERIALIZER);

        net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions.register(
            BackpackRecipeCondition.TYPE);

        CHANNEL.registerMessage(PacketRename.class, PacketRename::new, true);
        CHANNEL.registerMessage(PacketOpenBag.class, PacketOpenBag::new, true);
        CHANNEL.registerMessage(PacketSetIcon.class, PacketSetIcon::new, true);
        CHANNEL.registerMessage(PacketUpgrade.class, PacketUpgrade::new, true);
        CHANNEL.registerMessage(PacketTankInteract.class, PacketTankInteract::new, true);
        CHANNEL.registerMessage(PacketTankSync.class, PacketTankSync::new, true);
        CHANNEL.registerMessage(com.abytzu.arcanebackpacks.packets.PacketQuickTransfer.class,
            com.abytzu.arcanebackpacks.packets.PacketQuickTransfer::new, true);
        CHANNEL.registerMessage(com.abytzu.arcanebackpacks.packets.PacketInventorySync.class,
            com.abytzu.arcanebackpacks.packets.PacketInventorySync::new, true);
        CHANNEL.registerMessage(com.abytzu.arcanebackpacks.packets.PacketFilterSettings.class,
            com.abytzu.arcanebackpacks.packets.PacketFilterSettings::new, true);
        CHANNEL.registerMessage(com.abytzu.arcanebackpacks.packets.PacketVoidSettings.class,
            com.abytzu.arcanebackpacks.packets.PacketVoidSettings::new, false);
        CHANNEL.registerMessage(com.abytzu.arcanebackpacks.packets.PacketToggleMagnet.class,
            com.abytzu.arcanebackpacks.packets.PacketToggleMagnet::new, false);

        BackpackStorageManager.registerEventListeners();
        // Register Fabric FluidStorage API on placed backpack block entities
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlockEntities(
            (be, side) -> {
                if (!(be instanceof com.abytzu.arcanebackpacks.block.BackpackBlockEntity bpe)) return null;
                if (bpe.backpackStack.isEmpty()) return null;
                BackpackUpgrades upgrades = com.abytzu.arcanebackpacks.upgrade.UpgradeRegistry.getUpgrades(bpe.backpackStack);
                if (!upgrades.has(com.abytzu.arcanebackpacks.upgrade.UpgradeType.TANK_UPGRADE)
                    && !upgrades.has(com.abytzu.arcanebackpacks.upgrade.UpgradeType.TANK_UPGRADE_2)
                    && !upgrades.has(com.abytzu.arcanebackpacks.upgrade.UpgradeType.TANK_UPGRADE_3)) return null;
                com.abytzu.arcanebackpacks.tank.TankFluidStorage storage = new com.abytzu.arcanebackpacks.tank.TankFluidStorage(bpe.backpackStack);
                storage.loadFromStack();
                return storage;
            },
            com.abytzu.arcanebackpacks.block.BackpackBlock.BLOCK_ENTITY_TYPE
        );

        UpgradeTickHandler.register();
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPING.register(
            s -> com.abytzu.arcanebackpacks.upgrade.MagnetState.clear());

        // Register Trinkets drop callback for keep-on-death support
        if (FabricLoader.getInstance().isModLoaded("trinkets")) {
            com.abytzu.arcanebackpacks.compat.ArcaneBackpacksTrinketsIntegration.registerDropCallback();
        }

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> {
            for (BackpackType type : BackpackType.values())
                if (type.isEnabled()) entries.add(type.getItem().getDefaultStack());
            entries.add(UpgradeRegistry.STACK_STARTER.getDefaultStack());
            entries.add(UpgradeRegistry.STACK_TIER_1.getDefaultStack());
            entries.add(UpgradeRegistry.STACK_TIER_2.getDefaultStack());
            entries.add(UpgradeRegistry.STACK_TIER_3.getDefaultStack());
            entries.add(UpgradeRegistry.STACK_TIER_4.getDefaultStack());
            entries.add(UpgradeRegistry.STACK_OMEGA.getDefaultStack());
            entries.add(UpgradeRegistry.REFILL_UPGRADE.getDefaultStack());
                entries.add(UpgradeRegistry.MAGNET_UPGRADE.getDefaultStack());
                entries.add(UpgradeRegistry.VOID_UPGRADE.getDefaultStack());
                entries.add(UpgradeRegistry.VOID_UPGRADE_ADVANCED.getDefaultStack());
                entries.add(UpgradeRegistry.FILTER_UPGRADE.getDefaultStack());
                entries.add(UpgradeRegistry.FILTER_UPGRADE_ADVANCED.getDefaultStack());
            entries.add(UpgradeRegistry.TANK_UPGRADE.getDefaultStack());
            entries.add(UpgradeRegistry.TANK_UPGRADE_2.getDefaultStack());
            entries.add(UpgradeRegistry.TANK_UPGRADE_3.getDefaultStack());
        });
    }
}

