package com.applestats.client;

import com.applestats.config.AppleStatsConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public class AppleStatsScreen extends Screen {
    private final Screen parent;
    private final AppleStatsConfig config;

    public AppleStatsScreen(Screen parent) {
        super(Text.literal("APPLESTATS — Настройки"));
        this.parent = parent;
        this.config = AppleStatsClient.CONFIG;
    }

    @Override
    protected void init() {
        int leftX = this.width / 2 - 205;
        int rightX = this.width / 2 + 5;
        int colWidth = 200;
        int startY = 46;
        int stepY = 24;

        // === ЛЕВАЯ КОЛОНКА: ПРЕДМЕТЫ ДЛЯ ОТСЛЕЖИВАНИЯ ===
        addToggleButton(leftX, startY, colWidth, "🍎 Золотые яблоки",
                () -> config.trackGoldenApples, v -> config.trackGoldenApples = v);

        addToggleButton(leftX, startY + stepY, colWidth, "✨ Зачарованные яблоки",
                () -> config.trackEnchantedApples, v -> config.trackEnchantedApples = v);

        addToggleButton(leftX, startY + stepY * 2, colWidth, "🕸 Паутина",
                () -> config.trackCobweb, v -> config.trackCobweb = v);

        addToggleButton(leftX, startY + stepY * 3, colWidth, "💧 Вода",
                () -> config.trackWater, v -> config.trackWater = v);

        addToggleButton(leftX, startY + stepY * 4, colWidth, "🔥 Лава",
                () -> config.trackLava, v -> config.trackLava = v);

        addToggleButton(leftX, startY + stepY * 5, colWidth, "🧪 Зелья",
                () -> config.trackPotions, v -> config.trackPotions = v);

        addToggleButton(leftX, startY + stepY * 6, colWidth, "☠ Тотемы",
                () -> config.trackTotems, v -> config.trackTotems = v);

        // === ПРАВАЯ КОЛОНКА: ВНЕШНИЙ ВИД ===
        // 1. Цвет текста
        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Цвет текста: " + config.textColor.label),
                btn -> {
                    config.textColor = config.textColor.next();
                    btn.setMessage(Text.literal("Цвет текста: " + config.textColor.label));
                }
        ).dimensions(rightX, startY, colWidth, 20).build());

        // 2. Расположение
        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Расположение: " + config.position.label),
                btn -> {
                    config.position = config.position.next();
                    btn.setMessage(Text.literal("Расположение: " + config.position.label));
                }
        ).dimensions(rightX, startY + stepY, colWidth, 20).build());

        // 3. Дальность (слайдер 8..128 блоков)
        this.addDrawableChild(new SliderWidget(
                rightX, startY + stepY * 2, colWidth, 20,
                Text.literal("Дальность: " + formatDistance(config.renderDistance)),
                (config.renderDistance - 8) / 120.0
        ) {
            @Override
            protected void updateMessage() {
                setMessage(Text.literal("Дальность: " + formatDistance(config.renderDistance)));
            }

            @Override
            protected void applyValue() {
                config.renderDistance = 8 + (int) Math.round(this.value * 120.0);
            }
        });

        // 4. Показывать себя
        addYesNoButton(rightX, startY + stepY * 3, colWidth, "Показывать себя",
                () -> config.showSelf, v -> config.showSelf = v);

        // 5. Показывать у противников
        addYesNoButton(rightX, startY + stepY * 4, colWidth, "У противников",
                () -> config.showEnemies, v -> config.showEnemies = v);

        // 6. Клиентский трекер для серверов без мода
        addOnOffSimpleButton(rightX, startY + stepY * 5, colWidth, "Без сервера",
                () -> config.clientFallback, v -> config.clientFallback = v);

        // Кнопка "Готово" внизу по центру
        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Готово"),
                btn -> this.close()
        ).dimensions(this.width / 2 - 100, this.height - 32, 200, 20).build());
    }

    private void addToggleButton(int x, int y, int width, String label,
                                 BooleanSupplier getter, Consumer<Boolean> setter) {
        this.addDrawableChild(ButtonWidget.builder(
                formatOnOff(label, getter.getAsBoolean()),
                btn -> {
                    boolean next = !getter.getAsBoolean();
                    setter.accept(next);
                    btn.setMessage(formatOnOff(label, next));
                }
        ).dimensions(x, y, width, 20).build());
    }

    private void addOnOffSimpleButton(int x, int y, int width, String label,
                                      BooleanSupplier getter, Consumer<Boolean> setter) {
        addToggleButton(x, y, width, label, getter, setter);
    }

    private void addYesNoButton(int x, int y, int width, String label,
                                BooleanSupplier getter, Consumer<Boolean> setter) {
        this.addDrawableChild(ButtonWidget.builder(
                formatYesNo(label, getter.getAsBoolean()),
                btn -> {
                    boolean next = !getter.getAsBoolean();
                    setter.accept(next);
                    btn.setMessage(formatYesNo(label, next));
                }
        ).dimensions(x, y, width, 20).build());
    }

    private static Text formatOnOff(String label, boolean state) {
        return Text.literal(label + ": " + (state ? "§aВкл." : "§cВыкл."));
    }

    private static Text formatYesNo(String label, boolean state) {
        return Text.literal(label + ": " + (state ? "§aДа" : "§cНет"));
    }

    private static String formatDistance(int blocks) {
        int mod100 = blocks % 100;
        int mod10 = blocks % 10;
        if (mod100 > 10 && mod100 < 20) return blocks + " блоков";
        if (mod10 == 1) return blocks + " блок";
        if (mod10 >= 2 && mod10 <= 4) return blocks + " блока";
        return blocks + " блоков";
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);

        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 14, 0xFFFFFF);
        context.drawTextWithShadow(this.textRenderer, Text.literal("§7ПРЕДМЕТЫ ДЛЯ ОТСЛЕЖИВАНИЯ"),
                this.width / 2 - 205, 32, 0xAAAAAA);
        context.drawTextWithShadow(this.textRenderer, Text.literal("§7ВНЕШНИЙ ВИД"),
                this.width / 2 + 5, 32, 0xAAAAAA);
    }

    @Override
    public void close() {
        config.save();
        if (this.client != null) {
            this.client.setScreen(this.parent);
        }
    }
}
