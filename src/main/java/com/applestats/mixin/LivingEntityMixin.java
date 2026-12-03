package com.applestats.mixin;

import com.applestats.AppleStats;
import com.applestats.stats.PlayerPvpStats;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    @Shadow
    protected ItemStack activeItemStack;

    @Inject(method = "consumeItem", at = @At("HEAD"))
    private void applestats$onConsumeItem(CallbackInfo ci) {
        if (!((Object) this instanceof ServerPlayerEntity player)) {
            return;
        }
        Item item = this.activeItemStack.getItem();
        if (item == Items.GOLDEN_APPLE) {
            AppleStats.updateStats(player, PlayerPvpStats::incGoldenApple);
        } else if (item == Items.ENCHANTED_GOLDEN_APPLE) {
            AppleStats.updateStats(player, PlayerPvpStats::incEnchantedApple);
        } else if (item == Items.POTION) {
            AppleStats.updateStats(player, PlayerPvpStats::incPotion);
        }
    }
}
