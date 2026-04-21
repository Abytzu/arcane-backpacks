package com.abytzu.arcanebackpacks;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditionType;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryOps;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;

/**
 * Resource condition that only passes when the silver ingot tag has at least one item.
 */
public class SilverTagPopulatedCondition implements ResourceCondition {

    public static final Identifier ID = Identifier.of("arcanebackpacks", "silver_tag_populated");
    private static final TagKey<net.minecraft.item.Item> SILVER_INGOT_TAG =
        TagKey.of(RegistryKeys.ITEM, Identifier.of("c", "ingots/silver"));

    public static final SilverTagPopulatedCondition INSTANCE = new SilverTagPopulatedCondition();
    public static final MapCodec<SilverTagPopulatedCondition> CODEC = MapCodec.unit(INSTANCE);
    public static final ResourceConditionType<SilverTagPopulatedCondition> TYPE = ResourceConditionType.create(ID, CODEC);

    private SilverTagPopulatedCondition() {
    }

    @Override
    public ResourceConditionType<?> getType() {
        return TYPE;
    }

    @Override
    public boolean test(RegistryOps.RegistryInfoGetter registryInfoGetter) {
        return registryInfoGetter.getRegistryInfo(RegistryKeys.ITEM)
            .flatMap(info -> info.entryLookup().getOptional(SILVER_INGOT_TAG))
            .map(list -> list.size() > 0)
            .orElse(false);
    }
}
