package com.applestats.client;

import com.applestats.config.AppleStatsConfig;
import com.applestats.network.StatsSyncPayload;
import com.applestats.stats.PlayerPvpStats;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;

public final class AppleStatsClient implements ClientModInitializer {
    public static AppleStatsConfig CONFIG;

    private static final Map<UUID, PlayerPvpStats> CLIENT_STATS = new ConcurrentHashMap<>();
    private static volatile boolean serverSynced = false;
    private static KeyBinding openSettingsKey;

    @Override
    public void onInitializeClient() {
        CONFIG = AppleStatsConfig.load();

        // Приём синхронизации с сервера (если AppleStats установлен и на сервере)
        ClientPlayNetworking.registerGlobalReceiver(StatsSyncPayload.ID, (payload, context) ->
                context.client().execute(() -> {
                    serverSynced = true;
                    CLIENT_STATS.put(payload.playerUuid(), payload.stats());
                })
        );

        // Очистка кэша при выходе с сервера
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            CLIENT_STATS.clear();
            ClientFallbackTracker.clear();
            serverSynced = false;
        });

        // Горячая клавиша Right Shift для открытия меню настроек
        openSettingsKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.applestats.open_settings",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "key.categories.applestats"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openSettingsKey.wasPressed()) {
                client.setScreen(new AppleStatsScreen(client.currentScreen));
            }
            ClientFallbackTracker.tick(client);
        });

        // Рендер счётчиков над/под никами игроков
        WorldRenderEvents.AFTER_ENTITIES.register(StatsBillboardRenderer::render);

        // Клиентские команды: /applestats и /applestats clear
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("applestats")
                        .executes(ctx -> {
                            ctx.getSource().getClient().send(() ->
                                    ctx.getSource().getClient().setScreen(new AppleStatsScreen(null)));
                            return 1;
                        })
                        .then(ClientCommandManager.literal("clear")
                                .executes(ctx -> {
                                    CLIENT_STATS.clear();
                                    ClientFallbackTracker.clear();
                                    ctx.getSource().sendFeedback(Text.literal("§a[AppleStats] Локальная статистика очищена."));
                                    return 1;
                                })
                        )
                )
        );
    }

    public static PlayerPvpStats getStats(UUID uuid) {
        return CLIENT_STATS.getOrDefault(uuid, PlayerPvpStats.EMPTY);
    }

    public static void incrementClientStat(UUID uuid, UnaryOperator<PlayerPvpStats> updater) {
        CLIENT_STATS.compute(uuid, (id, current) -> updater.apply(current == null ? PlayerPvpStats.EMPTY : current));
    }

    public static void resetClientStat(UUID uuid) {
        CLIENT_STATS.put(uuid, PlayerPvpStats.EMPTY);
    }

    public static boolean isServerSynced() {
        return serverSynced;
    }
}
