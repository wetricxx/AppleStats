package com.applestats.mixin;

import com.applestats.client.AppleStatsClient;
import com.applestats.stats.PlayerPvpStats;
import net.minecraft.entity.EntityStatuses;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class ClientLivingEntityMixin {

    @Inject(method = "handleStatus", at = @At("HEAD"))
    private void applestats$onHandleStatus(byte status, CallbackInfo ci) {
        if (status == EntityStatuses.USE_TOTEM_OF_UNDYING && (Object) this instanceof PlayerEntity player) {
            if (AppleStatsClient.CONFIG.clientFallback && !AppleStatsClient.isServerSynced()) {
                AppleStatsClient.incrementClientStat(player.getUuid(), PlayerPvpStats::incTotem);
            }
        }
    }
}
