package com.abytzu.arcanebackpacks.item;
import com.abytzu.arcanebackpacks.config.BackpackConfig;
import net.minecraft.item.Item;
public class IronBackpackItem extends BackpackItem {
    public IronBackpackItem(Item.Settings s) { super(s); }
    @Override public int getRows() { return BackpackConfig.get().getIronSlots() / 9; }
}
