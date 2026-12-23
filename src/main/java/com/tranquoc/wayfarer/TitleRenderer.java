package com.tranquoc.wayfarer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import org.jspecify.annotations.Nullable;

/**
 * Vẽ tiêu đề giữa màn hình: tên lớn, đường kẻ trang trí kéo dài ra hai bên, dòng phụ nhỏ bên dưới.
 * Mờ dần vào, giữ, rồi mờ dần ra; tiêu đề mới thay ngay tiêu đề cũ.
 */
public final class TitleRenderer {
    private static @Nullable Component title;
    private static @Nullable Component subtitle;
    private static boolean big;
    private static int age;
    private static int total;

    private TitleRenderer() {}

    public static void show(Component newTitle, @Nullable Component newSubtitle, boolean dimension) {
        WayfarerConfig cfg = WayfarerConfig.get();
        title = newTitle;
        subtitle = newSubtitle;
        big = dimension;
        age = 0;
        total = cfg.fadeInTicks + cfg.holdTicks + cfg.fadeOutTicks;
    }

    public static void clear() {
        title = null;
    }

    static void tick() {
        if (title != null && ++age > total) {
            title = null;
        }
    }

    private static float alpha(float t) {
        WayfarerConfig cfg = WayfarerConfig.get();
        if (t < cfg.fadeInTicks) {
            return smooth(t / cfg.fadeInTicks);
        }
        float out = total - t;
        if (out < cfg.fadeOutTicks) {
            return smooth(Math.max(0, out) / cfg.fadeOutTicks);
        }
        return 1.0F;
    }

    private static float smooth(float x) {
        x = Math.clamp(x, 0.0F, 1.0F);
        return x * x * (3 - 2 * x);
    }

    static void extract(GuiGraphicsExtractor graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (title == null) { // Ẩn giao diện (F1) thì HUD không vẽ phần này
            return;
        }
        WayfarerConfig cfg = WayfarerConfig.get();
        float t = age + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float a = alpha(t);
        int alpha = (int) (a * 255);
        if (alpha < 8) {
            return; // chữ alpha quá thấp bị vẽ đậm, bỏ qua
        }
        Font font = mc.font;
        float scale = big ? cfg.dimensionScale : cfg.biomeScale;
        int cx = graphics.guiWidth() / 2;
        int y = (int) (graphics.guiHeight() * cfg.heightPercent);

        int titleColor = ARGB.color(alpha, WayfarerConfig.rgb(cfg.titleColor, 0xF2E6C4));
        int width = font.width(title);
        graphics.pose().pushMatrix();
        graphics.pose().translate(cx, y);
        graphics.pose().scale(scale, scale);
        graphics.text(font, title, -width / 2, 0, titleColor, true);
        graphics.pose().popMatrix();

        // Đường kẻ: kéo dài từ giữa ra trong lúc hiện, hai đầu có chấm.
        float grow = smooth(Math.min(1.0F, t / (cfg.fadeInTicks * 2.0F)));
        int half = (int) ((width * scale / 2 + 12) * grow);
        int lineY = y + (int) (font.lineHeight * scale) + 3;
        int lineColor = ARGB.color((int) (alpha * 0.85F), WayfarerConfig.rgb(cfg.lineColor, 0xD8C38A));
        if (half > 2) {
            graphics.fill(cx - half, lineY, cx + half, lineY + 1, lineColor);
            graphics.fill(cx - half - 3, lineY - 1, cx - half - 1, lineY + 2, lineColor);
            graphics.fill(cx + half + 1, lineY - 1, cx + half + 3, lineY + 2, lineColor);
        }

        if (subtitle != null) {
            int subColor = ARGB.color(alpha, WayfarerConfig.rgb(cfg.subtitleColor, 0xB9B2A0));
            graphics.centeredText(font, subtitle, cx, lineY + 5, subColor);
        }
    }
}
