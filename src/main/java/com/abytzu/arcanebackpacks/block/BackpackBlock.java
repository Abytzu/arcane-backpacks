package com.abytzu.arcanebackpacks.block;

import com.abytzu.arcanebackpacks.ArcaneBackpacksCommon;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Placed backpack block. Right-click opens inventory. Drops backpack item on break.
 * @author Abytzu
 */
public class BackpackBlock extends Block implements BlockEntityProvider {

    public static BlockEntityType<BackpackBlockEntity> BLOCK_ENTITY_TYPE;

    public BackpackBlock(Settings settings) {
        super(settings);
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new BackpackBlockEntity(pos, state);
    }

    @Override
    public BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos,
                              PlayerEntity player, BlockHitResult hit) {
        if (world.isClient()) return ActionResult.SUCCESS;
        if (!(world.getBlockEntity(pos) instanceof BackpackBlockEntity bpe)) return ActionResult.PASS;
        if (bpe.backpackStack.isEmpty()) return ActionResult.PASS;
        ArcaneBackpacksCommon.openBackpackInventory(bpe.backpackStack, player, -2, pos);
        return ActionResult.SUCCESS;
    }

    /**
     * Drop the backpack item before block removal.
     * We store the drop, clear the BE, then let super handle standard block break logic.
     * No loot table is defined for this block so no extra drops occur.
     */
    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient()) {
            if (world.getBlockEntity(pos) instanceof BackpackBlockEntity bpe
                    && !bpe.backpackStack.isEmpty()) {
                ItemStack drop = bpe.backpackStack.copy();
                bpe.backpackStack = ItemStack.EMPTY;
                bpe.markDirty();
                dropStack(world, pos, drop);
            }
        }
        return super.onBreak(world, pos, state, player);
    }
}
