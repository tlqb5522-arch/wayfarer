package com.tranquoc.wayfarer;

import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.CommonComponents;
import org.jspecify.annotations.Nullable;

/** Màn hình cấu hình (mở từ Mod Menu): bật / tắt từng loại tiêu đề; các số khác chỉnh trong config/wayfarer.json. */
public final class ConfigScreen extends Screen {
    private final @Nullable Screen parent;

    public ConfigScreen(@Nullable Screen parent) {
        super(Component.translatable("wayfarer.config.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        WayfarerConfig cfg = WayfarerConfig.get();
        int x = this.width / 2 - 100;
        int y = this.height / 6;
        y = toggle(x, y, "enabled", cfg.enabled, v -> cfg.enabled = v);
        y = toggle(x, y, "biomes", cfg.showBiomes, v -> cfg.showBiomes = v);
        y = toggle(x, y, "dimensions", cfg.showDimensions, v -> cfg.showDimensions = v);
        y = toggle(x, y, "climate", cfg.showClimate, v -> cfg.showClimate = v);
        y = toggle(x, y, "waystones", cfg.showWaystones, v -> cfg.showWaystones = v);
        y = toggle(x, y, "underground", cfg.undergroundOnlyCaveBiomes, v -> cfg.undergroundOnlyCaveBiomes = v);
        y = toggle(x, y, "sound", cfg.soundVolume > 0, v -> cfg.soundVolume = v ? 0.6F : 0.0F);
        addRenderableWidget(Button.builder(Component.translatable("wayfarer.config.test"),
                button -> TitleRenderer.show(Component.translatable("wayfarer.config.test_title"), Component.translatable("wayfarer.config.test_sub"), false))
                .bounds(x, y + 8, 200, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).bounds(x, this.height - 28, 200, 20).build());
    }

    private int toggle(int x, int y, String key, boolean value, Consumer<Boolean> set) {
        addRenderableWidget(CycleButton.onOffBuilder(value).create(x, y, 200, 20,
                Component.translatable("wayfarer.config." + key), (button, v) -> set.accept(v)));
        return y + 24;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics){
        final int mouseX = graphics.mouseX();
        final int mouseY = graphics.mouseY();
        final float delta = graphics.partialTicks();
        super.extractRenderState(graphics);
        graphics.centeredText(this.font, this.title, this.width / 2, 15, 0xFFFFFFFF);
        graphics.centeredText(this.font, Component.translatable("wayfarer.config.file"), this.width / 2, this.height - 42, 0xFFA0A0A0);
        TitleRenderer.extract(graphics);
    }

    @Override
    public void onClose() {
        WayfarerConfig.save();
        this.minecraft.gui.setScreen(parent);
    }
}
