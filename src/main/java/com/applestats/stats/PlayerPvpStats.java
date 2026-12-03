package com.applestats.stats;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;

public record PlayerPvpStats(
        int goldenApples,
        int enchantedApples,
        int cobwebs,
        int waterBuckets,
        int lavaBuckets,
        int potions,
        int totems
) {
    public static final PlayerPvpStats EMPTY = new PlayerPvpStats(0, 0, 0, 0, 0, 0, 0);

    public static final PacketCodec<RegistryByteBuf, PlayerPvpStats> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, PlayerPvpStats::goldenApples,
            PacketCodecs.VAR_INT, PlayerPvpStats::enchantedApples,
            PacketCodecs.VAR_INT, PlayerPvpStats::cobwebs,
            PacketCodecs.VAR_INT, PlayerPvpStats::waterBuckets,
            PacketCodecs.VAR_INT, PlayerPvpStats::lavaBuckets,
            PacketCodecs.VAR_INT, PlayerPvpStats::potions,
            PacketCodecs.VAR_INT, PlayerPvpStats::totems,
            PlayerPvpStats::new
    );

    public PlayerPvpStats incGoldenApple() {
        return new PlayerPvpStats(goldenApples + 1, enchantedApples, cobwebs, waterBuckets, lavaBuckets, potions, totems);
    }

    public PlayerPvpStats incEnchantedApple() {
        return new PlayerPvpStats(goldenApples, enchantedApples + 1, cobwebs, waterBuckets, lavaBuckets, potions, totems);
    }

    public PlayerPvpStats incCobweb() {
        return new PlayerPvpStats(goldenApples, enchantedApples, cobwebs + 1, waterBuckets, lavaBuckets, potions, totems);
    }

    public PlayerPvpStats incWater() {
        return new PlayerPvpStats(goldenApples, enchantedApples, cobwebs, waterBuckets + 1, lavaBuckets, potions, totems);
    }

    public PlayerPvpStats incLava() {
        return new PlayerPvpStats(goldenApples, enchantedApples, cobwebs, waterBuckets, lavaBuckets + 1, potions, totems);
    }

    public PlayerPvpStats incPotion() {
        return new PlayerPvpStats(goldenApples, enchantedApples, cobwebs, waterBuckets, lavaBuckets, potions + 1, totems);
    }

    public PlayerPvpStats incTotem() {
        return new PlayerPvpStats(goldenApples, enchantedApples, cobwebs, waterBuckets, lavaBuckets, potions, totems + 1);
    }

    public boolean isEmpty() {
        return goldenApples == 0 && enchantedApples == 0 && cobwebs == 0
                && waterBuckets == 0 && lavaBuckets == 0 && potions == 0 && totems == 0;
    }
}
