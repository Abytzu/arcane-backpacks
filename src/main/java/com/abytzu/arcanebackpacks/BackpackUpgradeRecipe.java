package com.abytzu.arcanebackpacks;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.*;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.minecraft.recipe.input.CraftingRecipeInput;

/**
 * @author Abytzu
 */
public class BackpackUpgradeRecipe extends ShapedRecipe {

    public static final RecipeSerializer<BackpackUpgradeRecipe> SERIALIZER = new Serializer();

    private final String group;
    private final CraftingRecipeCategory category;
    private final RawShapedRecipe pattern;
    private final ItemStack result;
    private final boolean showNotification;

    public BackpackUpgradeRecipe(String group, CraftingRecipeCategory category,
                                  RawShapedRecipe pattern, ItemStack result,
                                  boolean showNotification) {
        super(group, category, pattern, result, showNotification);
        this.group = group;
        this.category = category;
        this.pattern = pattern;
        this.result = result;
        this.showNotification = showNotification;
    }

    @Override
    public ItemStack craft(CraftingRecipeInput input, RegistryWrapper.WrapperLookup provider) {
        ItemStack base = null;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getStackInSlot(i);
            if (!stack.isEmpty() && stack.getItem() instanceof BackpackItem)
                base = stack;
        }
        ItemStack result = super.craft(input, provider);
        if (base != null && result.getItem() instanceof BackpackItem) {
            if (base.contains(DataComponentTypes.CUSTOM_NAME))
                result.set(DataComponentTypes.CUSTOM_NAME, base.get(DataComponentTypes.CUSTOM_NAME));
            if (base.contains(BackpackItem.ICON_ITEM))
                result.set(BackpackItem.ICON_ITEM, base.get(BackpackItem.ICON_ITEM));
        }
        return result;
    }

    @Override
    public RecipeSerializer<BackpackUpgradeRecipe> getSerializer() { return SERIALIZER; }

    private static class Serializer implements RecipeSerializer<BackpackUpgradeRecipe> {

        private static final MapCodec<BackpackUpgradeRecipe> CODEC =
            RecordCodecBuilder.mapCodec(inst -> inst.group(
                Codec.STRING.optionalFieldOf("group", "").forGetter(r -> r.group),
                CraftingRecipeCategory.CODEC.fieldOf("category")
                    .orElse(CraftingRecipeCategory.MISC).forGetter(r -> r.category),
                RawShapedRecipe.CODEC.forGetter(r -> r.pattern),
                ItemStack.CODEC.fieldOf("result").forGetter(r -> r.result),
                Codec.BOOL.optionalFieldOf("show_notification", true).forGetter(r -> r.showNotification)
            ).apply(inst, BackpackUpgradeRecipe::new));

        // ValueFirstEncoder<B,V> = (V value, B buf) -> void  (value first, then buf)
        private static final PacketCodec<RegistryByteBuf, CraftingRecipeCategory> CAT_CODEC =
            PacketCodec.of(
                (CraftingRecipeCategory cat, RegistryByteBuf buf) -> buf.writeByte(cat.ordinal()),
                (RegistryByteBuf buf) -> CraftingRecipeCategory.values()[buf.readUnsignedByte()]
            );

        private static final PacketCodec<RegistryByteBuf, Boolean> BOOL_CODEC =
            PacketCodec.of(
                (Boolean val, RegistryByteBuf buf) -> buf.writeBoolean(val),
                (RegistryByteBuf buf) -> buf.readBoolean()
            );

        private static final PacketCodec<RegistryByteBuf, BackpackUpgradeRecipe> PACKET_CODEC =
            PacketCodec.tuple(
                PacketCodecs.STRING, r -> r.group,
                CAT_CODEC, r -> r.category,
                RawShapedRecipe.PACKET_CODEC, r -> r.pattern,
                ItemStack.PACKET_CODEC, r -> r.result,
                BOOL_CODEC, r -> r.showNotification,
                BackpackUpgradeRecipe::new
            );

        @Override public MapCodec<BackpackUpgradeRecipe> codec() { return CODEC; }
        @Override public PacketCodec<RegistryByteBuf, BackpackUpgradeRecipe> packetCodec() { return PACKET_CODEC; }
    }
}
