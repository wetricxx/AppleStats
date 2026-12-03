package com.applestats.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class AppleStatsConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("applestats.json");

    // ПРЕДМЕТЫ ДЛЯ ОТСЛЕЖИВАНИЯ
    public boolean trackGoldenApples = true;
    public boolean trackEnchantedApples = true;
    public boolean trackCobweb = true;
    public boolean trackWater = true;
    public boolean trackLava = true;
    public boolean trackPotions = true;
    public boolean trackTotems = true;

    // ВНЕШНИЙ ВИД
    public TextColorOption textColor = TextColorOption.WHITE;
    public PositionOption position = PositionOption.ABOVE_NICK;
    public int renderDistance = 32; // 8..128 блоков
    public boolean showSelf = true;
    public boolean showEnemies = true;

    // Автоматический клиентский режим, если мод не установлен на сервере
    public boolean clientFallback = true;

    public enum TextColorOption {
        WHITE("Белый", 0xFFFFFF),
        GOLD("Золотой", 0xFFAA00),
        AQUA("Голубой", 0x55FFFF),
        GREEN("Зелёный", 0x55FF55),
        RED("Красный", 0xFF5555),
        YELLOW("Жёлтый", 0xFFFF55);

        public final String label;
        public final int hex;

        TextColorOption(String label, int hex) {
            this.label = label;
            this.hex = hex;
        }

        public TextColorOption next() {
            TextColorOption[] values = values();
            return values[(this.ordinal() + 1) % values.length];
        }
    }

    public enum PositionOption {
        ABOVE_NICK("Над ником", 0.30),
        BELOW_NICK("Под ником", -0.28);

        public final String label;
        public final double yOffset;

        PositionOption(String label, double yOffset) {
            this.label = label;
            this.yOffset = yOffset;
        }

        public PositionOption next() {
            PositionOption[] values = values();
            return values[(this.ordinal() + 1) % values.length];
        }
    }

    public static AppleStatsConfig load() {
        if (Files.exists(CONFIG_PATH)) {
            try {
                String json = Files.readString(CONFIG_PATH);
                AppleStatsConfig loaded = GSON.fromJson(json, AppleStatsConfig.class);
                if (loaded != null) return loaded;
            } catch (IOException ignored) {
            }
        }
        AppleStatsConfig def = new AppleStatsConfig();
        def.save();
        return def;
    }

    public void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(this));
        } catch (IOException ignored) {
        }
    }
}
