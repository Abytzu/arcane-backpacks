package com.abytzu.arcanebackpacks.tank;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;

/**
 * Data component stored on a backpack ItemStack when a Tank Upgrade is installed.
 * Holds three independent stores: water droplets, lava droplets, and XP points.
 * All three can be non-zero at the same time.
 *
 * Backward-compat note: old saves that stored generic fluid in the "fluid"/"droplets"
 * fields will fail silently (missing fields decode to 0), which is acceptable since
 * the old format only ever stored water or lava anyway — those saves are lost.
 *
 * @author Abytzu
 */
public record BackpackTank(
    long waterDroplets,
    long lavaDroplets,
    int  xpPoints
) {
    public static final BackpackTank EMPTY = new BackpackTank(0, 0, 0);

    public static final Codec<BackpackTank> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.LONG.optionalFieldOf("water", 0L).forGetter(BackpackTank::waterDroplets),
        Codec.LONG.optionalFieldOf("lava",  0L).forGetter(BackpackTank::lavaDroplets),
        Codec.INT .optionalFieldOf("xp",    0 ).forGetter(BackpackTank::xpPoints)
    ).apply(i, BackpackTank::new));

    public static final PacketCodec<RegistryByteBuf, BackpackTank> PACKET_CODEC = PacketCodec.of(
        (tank, buf) -> {
            buf.writeLong(tank.waterDroplets);
            buf.writeLong(tank.lavaDroplets);
            buf.writeVarInt(tank.xpPoints);
        },
        buf -> new BackpackTank(buf.readLong(), buf.readLong(), buf.readVarInt())
    );

    public boolean isEmpty()    { return waterDroplets == 0 && lavaDroplets == 0 && xpPoints == 0; }
    public boolean hasWater()   { return waterDroplets > 0; }
    public boolean hasLava()    { return lavaDroplets  > 0; }
    public boolean hasXp()      { return xpPoints > 0; }

    // ── mutators ─────────────────────────────────────────────────────────────

    public BackpackTank withWater(long d) { return new BackpackTank(d, lavaDroplets, xpPoints); }
    public BackpackTank withLava(long d)  { return new BackpackTank(waterDroplets, d, xpPoints); }
    public BackpackTank withXp(int xp)    { return new BackpackTank(waterDroplets, lavaDroplets, xp); }

    public BackpackTank addWater(long d)  { return withWater(waterDroplets + d); }
    public BackpackTank addLava(long d)   { return withLava(lavaDroplets + d);   }
    public BackpackTank addXp(int x)      { return withXp(xpPoints + x);         }

    public BackpackTank removeWater(long d) { return withWater(Math.max(0, waterDroplets - d)); }
    public BackpackTank removeLava(long d)  { return withLava(Math.max(0, lavaDroplets - d));   }
    public BackpackTank removeXp(int x)     { return withXp(Math.max(0, xpPoints - x));         }

    // ── capacity helpers ─────────────────────────────────────────────────────

    /** Total fluid capacity in droplets per fluid type. */
    public static long getCapacity(int baseBuckets, int stackMultiplier) {
        long base = baseBuckets * FluidConstants.BUCKET;
        if (stackMultiplier == -1) return base * 8;
        return base * Math.max(1, stackMultiplier);
    }

    /** XP capacity. */
    public static int getXpCapacity(int baseBuckets, int stackMultiplier) {
        int base = baseBuckets * 250;
        if (stackMultiplier == -1) return base * 8;
        return base * Math.max(1, stackMultiplier);
    }
}
