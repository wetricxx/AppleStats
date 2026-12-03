package com.applestats;

import com.applestats.network.StatsSyncPayload;
import com.applestats.stats.PlayerPvpStats;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;

public final class AppleStats implements ModInitializer {
    public static final String MOD_ID = "applestats";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static final Map<UUID, PlayerPvpStats> SERVER_STATS = new ConcurrentHashMap<>();

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(StatsSyncPayload.ID, StatsSyncPayload.CODEC);

        registerUsageTrackers();
        registerDeathAndTotemHooks();
        registerNetworkSync();
        registerCommands();

        LOGGER.info("AppleStats initialized.");
    }

    private void registerUsageTrackers() {
        // Паутина, вода, лава (установка по блоку)
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (world.isClient() || !(player instanceof ServerPlayerEntity serverPlayer)) {
                return ActionResult.PASS;
            }
            Item item = player.getStackInHand(hand).getItem();
            if (item == Items.COBWEB) {
                updateStats(serverPlayer, PlayerPvpStats::incCobweb);
            } else if (item == Items.WATER_BUCKET) {
                updateStats(serverPlayer, PlayerPvpStats::incWater);
            } else if (item == Items.LAVA_BUCKET) {
                updateStats(serverPlayer, PlayerPvpStats::incLava);
            }
            return ActionResult.PASS;
        });

        // Взрывные и туманные зелья (бросаются мгновенно; яблоки и питьевые зелья учитываются в LivingEntityMixin после окончания анимации)
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (world.isClient() || !(player instanceof ServerPlayerEntity serverPlayer)) {
                return ActionResult.PASS;
            }
            ItemStack stack = player.getStackInHand(hand);
            Item item = stack.getItem();

            if (item == Items.SPLASH_POTION || item == Items.LINGERING_POTION) {
                updateStats(serverPlayer, PlayerPvpStats::incPotion);
            }
            return ActionResult.PASS;
        });
    }

    private void registerDeathAndTotemHooks() {
        // Отслеживание срабатывания тотема бессмертия (если игрок не умирает окончательно)
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, damageSource, damageAmount) -> {
            if (entity instanceof ServerPlayerEntity player) {
                boolean hasTotem = player.getStackInHand(Hand.MAIN_HAND).isOf(Items.TOTEM_OF_UNDYING)
                        || player.getStackInHand(Hand.OFF_HAND).isOf(Items.TOTEM_OF_UNDYING);
                if (hasTotem) {
                    updateStats(player, PlayerPvpStats::incTotem);
                }
            }
            return true;
        });

        // Сброс счётчиков при реальной смерти
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (entity instanceof ServerPlayerEntity player) {
                resetStats(player);
            }
        });
    }

    private void registerNetworkSync() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity joined = handler.getPlayer();
            SERVER_STATS.forEach((uuid, stats) ->
                    ServerPlayNetworking.send(joined, new StatsSyncPayload(uuid, stats))
            );
        });
    }

    private void registerCommands() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(CommandManager.literal("applestats")
                        .then(CommandManager.literal("reset")
                                .executes(ctx -> {
                                    ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                                    resetStats(player);
                                    ctx.getSource().sendFeedback(() -> Text.literal("§a[AppleStats] Ваша статистика сброшена."), false);
                                    return 1;
                                })
                                .then(CommandManager.argument("target", EntityArgumentType.player())
                                        .requires(src -> src.hasPermissionLevel(2))
                                        .executes(ctx -> {
                                            ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "target");
                                            resetStats(target);
                                            ctx.getSource().sendFeedback(() -> Text.literal("§a[AppleStats] Статистика игрока " + target.getName().getString() + " сброшена."), true);
                                            return 1;
                                        })
                                )
                        )
                )
        );
    }

    public static void updateStats(ServerPlayerEntity player, UnaryOperator<PlayerPvpStats> updater) {
        PlayerPvpStats updated = SERVER_STATS.compute(player.getUuid(),
                (uuid, current) -> updater.apply(current == null ? PlayerPvpStats.EMPTY : current));
        broadcastStats(player.getServer(), player.getUuid(), updated);
    }

    public static void resetStats(ServerPlayerEntity player) {
        SERVER_STATS.put(player.getUuid(), PlayerPvpStats.EMPTY);
        broadcastStats(player.getServer(), player.getUuid(), PlayerPvpStats.EMPTY);
    }

    private static void broadcastStats(MinecraftServer server, UUID targetUuid, PlayerPvpStats stats) {
        if (server == null) return;
        StatsSyncPayload payload = new StatsSyncPayload(targetUuid, stats);
        for (ServerPlayerEntity viewer : PlayerLookup.all(server)) {
            ServerPlayNetworking.send(viewer, payload);
        }
    }
}
