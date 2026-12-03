package com.applestats.network;

import com.applestats.AppleStats;
import com.applestats.stats.PlayerPvpStats;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.Uuids;

import java.util.UUID;

public record StatsSyncPayload(UUID playerUuid, PlayerPvpStats stats) implements CustomPayload {
    public static final CustomPayload.Id<StatsSyncPayload> ID =
            new CustomPayload.Id<>(Identifier.of(AppleStats.MOD_ID, "stats_sync"));

    public static final PacketCodec<RegistryByteBuf, StatsSyncPayload> CODEC = PacketCodec.tuple(
            Uuids.PACKET_CODEC, StatsSyncPayload::playerUuid,
            PlayerPvpStats.CODEC, StatsSyncPayload::stats,
            StatsSyncPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
