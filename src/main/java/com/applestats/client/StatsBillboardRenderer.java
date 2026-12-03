package com.applestats.client;

import com.applestats.config.AppleStatsConfig;
import com.applestats.stats.PlayerPvpStats;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

public final class StatsBillboardRenderer {

    public static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null) return;

        AppleStatsConfig cfg = AppleStatsClient.CONFIG;
        double maxDistSq = (double) cfg.renderDistance * cfg.renderDistance;
        Vec3d cameraPos = context.camera().getPos();
        MatrixStack matrices = context.matrixStack();
        VertexConsumerProvider consumers = context.consumers();
        if (matrices == null || consumers == null) return;

        for (PlayerEntity target : client.world.getPlayers()) {
            if (target.isSpectator() || !target.isAlive()) continue;

            boolean isSelf = target == client.player;
            if (isSelf && !cfg.showSelf) continue;
            if (!isSelf && !cfg.showEnemies) continue;

            if (target.squaredDistanceTo(client.player) > maxDistSq) continue;

            PlayerPvpStats stats = AppleStatsClient.getStats(target.getUuid());
            String formatted = buildStatsLine(stats, cfg);
            if (formatted.isEmpty()) continue;

            double tickDelta = context.tickCounter().getTickDelta(true);
            double x = target.prevX + (target.getX() - target.prevX) * tickDelta - cameraPos.x;
            double y = target.prevY + (target.getY() - target.prevY) * tickDelta - cameraPos.y
                    + target.getHeight() + 0.55 + cfg.position.yOffset;
            double z = target.prevZ + (target.getZ() - target.prevZ) * tickDelta - cameraPos.z;

            matrices.push();
            matrices.translate(x, y, z);
            matrices.multiply(context.camera().getRotation());
            matrices.scale(0.025f, -0.025f, 0.025f);

            Matrix4f matrix = matrices.peek().getPositionMatrix();
            TextRenderer textRenderer = client.textRenderer;
            Text text = Text.literal(formatted);
            float textWidth = textRenderer.getWidth(text);

            int bgColor = (int) (client.options.getTextBackgroundOpacity(0.25f) * 255.0f) << 24;
            int textColor = 0xFF000000 | cfg.textColor.hex;

            textRenderer.draw(
                    text,
                    -textWidth / 2.0f,
                    0,
                    textColor,
                    false,
                    matrix,
                    consumers,
                    TextRenderer.TextLayerType.NORMAL,
                    bgColor,
                    15728880
            );

            matrices.pop();
        }
    }

    private static String buildStatsLine(PlayerPvpStats s, AppleStatsConfig cfg) {
        List<String> parts = new ArrayList<>(7);
        if (cfg.trackGoldenApples && s.goldenApples() > 0) parts.add("🍎" + s.goldenApples());
        if (cfg.trackEnchantedApples && s.enchantedApples() > 0) parts.add("✨" + s.enchantedApples());
        if (cfg.trackCobweb && s.cobwebs() > 0) parts.add("🕸" + s.cobwebs());
        if (cfg.trackWater && s.waterBuckets() > 0) parts.add("💧" + s.waterBuckets());
        if (cfg.trackLava && s.lavaBuckets() > 0) parts.add("🔥" + s.lavaBuckets());
        if (cfg.trackPotions && s.potions() > 0) parts.add("🧪" + s.potions());
        if (cfg.trackTotems && s.totems() > 0) parts.add("☠" + s.totems());
        return String.join(" ", parts);
    }
}
