package com.abytzu.arcanebackpacks;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditionType;
import net.minecraft.registry.RegistryOps;
import net.minecraft.util.Identifier;
import net.minecraft.util.StringIdentifiable;

/**
 * @author Abytzu
 */
public abstract class BackpackRecipeCondition implements ResourceCondition {

    public static final Identifier ID =
        Identifier.of("arcanebackpacks", "is_backpack_enabled");

    public static final MapCodec<BackpackRecipeCondition> CODEC =
        RecordCodecBuilder.mapCodec(inst -> inst.group(
            StringIdentifiable.createCodec(BackpackType::values)
                .fieldOf("backpack")
                .forGetter(c -> c.backpackType)
        ).apply(inst, BackpackRecipeCondition::create));

    public static final ResourceConditionType<BackpackRecipeCondition> TYPE =
        ResourceConditionType.create(ID, CODEC);

    private final BackpackType backpackType;

    protected BackpackRecipeCondition(BackpackType type) { this.backpackType = type; }

    @Override
    public ResourceConditionType<?> getType() { return TYPE; }

    @Override
    public boolean test(RegistryOps.RegistryInfoGetter registryInfoGetter) {
        return this.backpackType.isEnabled();
    }

    /** Factory - creates a concrete subclass that satisfies the ResourceCondition interface. */
    public static BackpackRecipeCondition create(BackpackType type) {
        return new BackpackRecipeCondition(type) {};
    }
}