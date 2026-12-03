package com.applestats.client;

import com.applestats.stats.PlayerPvpStats;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientFallbackTracker {

    private static final class TrackState {
        Item lastUsingItem = Items.AIR;
        int lastUseTicksLeft = 0;
        int lastSwingCooldown = 0;
        boolean wasAlive = true;
    }

    private static final Map<UUID, TrackState> STATES = new ConcurrentHashMap<>();

    public static void tick(MinecraftClient client) {
        if (client.world == null || client.player == null) return;
        if (!AppleStatsClient.CONFIG.clientFallback || AppleStatsClient.isServerSynced()) return;

        for (PlayerEntity player : client.world.getPlayers()) {
            UUID id = player.getUuid();
            TrackState st = STATES.computeIfAbsent(id, k -> new TrackState());

            // Сброс при смерти игрока
            boolean alive = player.isAlive();
            if (st.wasAlive && !alive) {
                AppleStatsClient.resetClientStat(id);
            }
            st.wasAlive = alive;
            if (!alive) continue;

            // Отслеживание завершения еды/питья (Золотое яблоко, Чарка, Зелье)
            if (player.isUsingItem()) {
                ItemStack active = player.getActiveItem();
                st.lastUsingItem = active.getItem();
                st.lastUseTicksLeft = player.getItemUseTimeLeft();
            } else if (st.lastUsingItem != Items.AIR) {
                if (st.lastUseTicksLeft <= 2) {
                    if (st.lastUsingItem == Items.GOLDEN_APPLE) {
                        AppleStatsClient.incrementClientStat(id, PlayerPvpStats::incGoldenApple);
                    } else if (st.lastUsingItem == Items.ENCHANTED_GOLDEN_APPLE) {
                        AppleStatsClient.incrementClientStat(id, PlayerPvpStats::incEnchantedApple);
                    } else if (st.lastUsingItem == Items.POTION) {
                        AppleStatsClient.incrementClientStat(id, PlayerPvpStats::incPotion);
                    }
                }
                st.lastUsingItem = Items.AIR;
                st.lastUseTicksLeft = 0;
            }

            // Отслеживание взмаха руки с паутиной, водой, лавой или взрывным зельем
            if (st.lastSwingCooldown > 0) {
                st.lastSwingCooldown--;
            } else if (player.handSwinging && player.handSwingTicks == 1) {
                Item main = player.getStackInHand(Hand.MAIN_HAND).getItem();
                Item off = player.getStackInHand(Hand.OFF_HAND).getItem();
                Item used = isTrackedInstantItem(main) ? main : (isTrackedInstantItem(off) ? off : Items.AIR);

                if (used == Items.COBWEB) {
                    AppleStatsClient.incrementClientStat(id, PlayerPvpStats::incCobweb);
                    st.lastSwingCooldown = 4;
                } else if (used == Items.WATER_BUCKET) {
                    AppleStatsClient.incrementClientStat(id, PlayerPvpStats::incWater);
                    st.lastSwingCooldown = 6;
                } else if (used == Items.LAVA_BUCKET) {
                    AppleStatsClient.incrementClientStat(id, PlayerPvpStats::incLava);
                    st.lastSwingCooldown = 6;
                } else if (used == Items.SPLASH_POTION || used == Items.LINGERING_POTION) {
                    AppleStatsClient.incrementClientStat(id, PlayerPvpStats::incPotion);
                    st.lastSwingCooldown = 4;
                }
            }
        }
    }

    private static boolean isTrackedInstantItem(Item item) {
        return item == Items.COBWEB
                || item == Items.WATER_BUCKET
                || item == Items.LAVA_BUCKET
                || item == Items.SPLASH_POTION
                || item == Items.LINGERING_POTION;
    }

    public static void clear() {
        STATES.clear();
    }
}
