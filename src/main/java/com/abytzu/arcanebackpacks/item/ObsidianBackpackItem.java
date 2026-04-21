package com.abytzu.arcanebackpacks.item;
import com.abytzu.arcanebackpacks.config.BackpackConfig;
import net.minecraft.item.Item;
public class ObsidianBackpackItem extends BackpackItem {
    public ObsidianBackpackItem(Item.Settings s) { super(s); }
    @Override public int getRows() { return BackpackConfig.get().getObsidianSlots() / 9; }
}
