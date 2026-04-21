package com.abytzu.arcanebackpacks.upgrade;

import com.mojang.serialization.Codec;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;

import java.util.*;

/**
 * Data component stored on a backpack ItemStack listing its installed upgrades.
 * Stored as a list (not a set) to allow multiple copies of the same stack upgrade.
 * @author Abytzu
 */
public record BackpackUpgrades(List<UpgradeType> upgrades) {

    public static final BackpackUpgrades EMPTY = new BackpackUpgrades(List.of());

    public static final Codec<BackpackUpgrades> CODEC = Codec.INT.listOf()
        .xmap(
            list -> {
                UpgradeType[] vals = UpgradeType.values();
                List<UpgradeType> result = new ArrayList<>();
                for (int ord : list)
                    if (ord >= 0 && ord < vals.length) result.add(vals[ord]);
                return new BackpackUpgrades(Collections.unmodifiableList(result));
            },
            bu -> bu.upgrades.stream().map(UpgradeType::ordinal).toList()
        );

    public static final PacketCodec<PacketByteBuf, BackpackUpgrades> PACKET_CODEC =
        PacketCodec.of(
            (value, buf) -> {
                buf.writeVarInt(value.upgrades.size());
                for (UpgradeType t : value.upgrades) buf.writeVarInt(t.ordinal());
            },
            buf -> {
                int size = buf.readVarInt();
                UpgradeType[] vals = UpgradeType.values();
                List<UpgradeType> list = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    int ord = buf.readVarInt();
                    if (ord >= 0 && ord < vals.length) list.add(vals[ord]);
                }
                return new BackpackUpgrades(Collections.unmodifiableList(list));
            }
        );

    /** True if at least one of this type is installed. */
    public boolean has(UpgradeType type) { return upgrades.contains(type); }

    /** Number of copies of this type installed. */
    public int count(UpgradeType type) {
        int n = 0;
        for (UpgradeType t : upgrades) if (t == type) n++;
        return n;
    }

    public BackpackUpgrades with(UpgradeType type) {
        List<UpgradeType> copy = new ArrayList<>(upgrades);
        copy.add(type);
        return new BackpackUpgrades(Collections.unmodifiableList(copy));
    }

    public BackpackUpgrades without(UpgradeType type) {
        List<UpgradeType> copy = new ArrayList<>(upgrades);
        copy.remove(type); // removes first occurrence only
        return new BackpackUpgrades(Collections.unmodifiableList(copy));
    }

    /** Returns the capacity multiplier for tank upgrades: 0 if none installed. */
    public int tankTierMultiplier() {
        if (has(UpgradeType.TANK_UPGRADE_3)) return 4;
        if (has(UpgradeType.TANK_UPGRADE_2)) return 2;
        if (has(UpgradeType.TANK_UPGRADE))   return 1;
        return 0;
    }

    /**
     * Returns the combined stack multiplier from all installed stack upgrades.
     * Multiple copies of the same tier stack multiplicatively.
     * Returns -1 for Omega (unlimited).
     */
    public int stackMultiplier() {
        if (has(UpgradeType.STACK_OMEGA)) return -1;
        double mult = 1.0;
        for (UpgradeType t : upgrades) {
            mult *= switch (t) {
                case STACK_STARTER -> 1.5;
                case STACK_TIER_1  -> 2.0;
                case STACK_TIER_2  -> 4.0;
                case STACK_TIER_3  -> 8.0;
                case STACK_TIER_4  -> 16.0;
                default -> 1.0;
            };
        }
        if (mult == 1.0) return 1;
        return (int) Math.min(mult, Integer.MAX_VALUE);
    }
}
