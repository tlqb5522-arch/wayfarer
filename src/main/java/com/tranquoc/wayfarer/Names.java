package com.tranquoc.wayfarer;

import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/**
 * Tên hiển thị. Ưu tiên khóa riêng của mod (để đổi tên chỉ cho tiêu đề), rồi khóa chuẩn của game,
 * cuối cùng viết hoa id ("dark_forest" → "Dark Forest").
 *   Vùng sinh thái: wayfarer.biome.&lt;ns&gt;.&lt;tên&gt; → biome.&lt;ns&gt;.&lt;tên&gt;
 *   Chiều không gian: wayfarer.dimension.&lt;ns&gt;.&lt;tên&gt;
 */
public final class Names {
    private Names() {}

    public static Component biome(Identifier id) {
        return pick("wayfarer.biome." + id.getNamespace() + "." + id.getPath(),
                "biome." + id.getNamespace() + "." + id.getPath(), id);
    }

    public static Component dimension(Identifier id) {
        return pick("wayfarer.dimension." + id.getNamespace() + "." + id.getPath(),
                "dimension." + id.getNamespace() + "." + id.getPath(), id);
    }

    /** Khí hậu: nhiệt độ của vùng + mưa / tuyết / khô. */
    public static Component climate(Biome biome, Level level, BlockPos pos) {
        float t = biome.getBaseTemperature();
        String temp = t < 0.15F ? "freezing" : t < 0.5F ? "cold" : t < 0.95F ? "mild" : t < 1.5F ? "warm" : "hot";
        String rain = switch (biome.getPrecipitationAt(pos, level.getSeaLevel())) {
            case SNOW -> "snow";
            case RAIN -> "rain";
            case NONE -> "dry";
        };
        return Component.translatable("wayfarer.climate", Component.translatable("wayfarer.temperature." + temp),
                Component.translatable("wayfarer.precipitation." + rain));
    }

    private static Component pick(String own, String standard, Identifier id) {
        Language lang = Language.getInstance();
        if (lang.has(own)) return Component.translatable(own);
        if (lang.has(standard)) return Component.translatable(standard);
        return Component.literal(pretty(id.getPath()));
    }

    private static String pretty(String path) {
        String last = path.substring(path.lastIndexOf('/') + 1);
        StringBuilder out = new StringBuilder();
        for (String word : last.split("_")) {
            if (word.isEmpty()) continue;
            if (!out.isEmpty()) out.append(' ');
            out.append(word.substring(0, 1).toUpperCase(Locale.ROOT)).append(word.substring(1));
        }
        return out.toString();
    }
}
