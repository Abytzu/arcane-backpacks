package com.abytzu.arcanebackpacks.item;
import com.abytzu.arcanebackpacks.config.BackpackConfig;
import net.minecraft.item.Item;
public class StandardBackpackItem extends BackpackItem {
    public StandardBackpackItem(Item.Settings s) { super(s); }
    @Override public int getRows() { return BackpackConfig.get().getStandardSlots() / 9; }
}
