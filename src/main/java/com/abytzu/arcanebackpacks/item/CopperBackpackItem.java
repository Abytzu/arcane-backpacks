package com.abytzu.arcanebackpacks.item;
import com.abytzu.arcanebackpacks.config.BackpackConfig;
import net.minecraft.item.Item;
public class CopperBackpackItem extends BackpackItem {
    public CopperBackpackItem(Item.Settings s) { super(s); }
    @Override public int getRows() { return BackpackConfig.get().getCopperSlots() / 9; }
}
