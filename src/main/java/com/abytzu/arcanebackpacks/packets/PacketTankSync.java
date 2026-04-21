package com.abytzu.arcanebackpacks.packets;

import com.abytzu.arcanebackpacks.screen.BackpackContainerScreen;
import com.abytzu.arcanebackpacks.tank.BackpackTank;
import net.minecraft.network.PacketByteBuf;

/**
 * Server → Client: sync updated tank component after a placed-block tank interaction.
 * @author Abytzu
 */
public class PacketTankSync implements BasePacket {

    private BackpackTank tank;

    public PacketTankSync() {}

    public PacketTankSync(BackpackTank tank) {
        this.tank = tank != null ? tank : BackpackTank.EMPTY;
    }

    @Override
    public void write(PacketByteBuf buf) {
        boolean hasData = tank != null && !tank.isEmpty();
        buf.writeBoolean(hasData);
        if (hasData) {
            buf.writeLong(tank.waterDroplets());
            buf.writeLong(tank.lavaDroplets());
            buf.writeVarInt(tank.xpPoints());
        }
    }

    @Override
    public void read(PacketByteBuf buf) {
        if (buf.readBoolean()) {
            long water = buf.readLong();
            long lava  = buf.readLong();
            int  xp    = buf.readVarInt();
            tank = new BackpackTank(water, lava, xp);
        } else {
            tank = BackpackTank.EMPTY;
        }
    }

    @Override
    public void handle(PacketContext ctx) {
        if (!ctx.isClient()) return;
        net.minecraft.client.MinecraftClient mc = net.minecraft.client.MinecraftClient.getInstance();
        if (mc.currentScreen instanceof BackpackContainerScreen bcs) {
            bcs.applyTankSync(tank);
        }
    }
}
