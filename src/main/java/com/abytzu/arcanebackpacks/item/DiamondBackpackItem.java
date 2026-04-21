package com.abytzu.arcanebackpacks.item;
import com.abytzu.arcanebackpacks.config.BackpackConfig;
import net.minecraft.item.Item;
public class DiamondBackpackItem extends BackpackItem {
    public DiamondBackpackItem(Item.Settings s) { super(s); }
    @Override public int getRows() { return BackpackConfig.get().getDiamondSlots() / 9; }
}
