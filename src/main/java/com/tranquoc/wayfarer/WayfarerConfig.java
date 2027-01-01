package com.tranquoc.wayfarer;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Cấu hình ở config/wayfarer.json (thời gian tính bằng tick, 20 tick = 1 giây).
 * File thiếu khóa nào thì lấy giá trị mặc định rồi ghi lại đủ khóa.
 */
public final class WayfarerConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("wayfarer.json");

    public boolean enabled = true;
    public boolean showBiomes = true;
    public boolean showDimensions = true;
    /** Dòng phụ dưới tên vùng: khí hậu (Lạnh giá · Có tuyết...). */
    public boolean showClimate = true;
    /** Tên trạm dịch chuyển (Waystones...) khi tới gần trạm. */
    public boolean showWaystones = true;
    /** Một trạm đã hiện tên thì trong chừng này tick không hiện lại. */
    public int waystoneCooldownTicks = 6000;

    // ---- chống làm phiền ----
    /** Phải ở trong vùng mới liên tục chừng này tick thì mới hiện tên. */
    public int stayTicks = 60;
    /** Vùng nhỏ / dải hẹp (sông, bờ biển...) phải ở lâu hơn. */
    public int minorStayTicks = 200;
    public List<String> minorBiomes = new ArrayList<>(List.of(
            "minecraft:river", "minecraft:frozen_river", "minecraft:beach", "minecraft:snowy_beach",
            "minecraft:stony_shore", "minecraft:mushroom_fields"));
    /** Khoảng cách tối thiểu giữa hai tiêu đề vùng sinh thái. */
    public int minGapTicks = 400;
    /** Một vùng đã hiện thì trong chừng này tick không hiện lại (mặc định 5 phút). */
    public int repeatCooldownTicks = 6000;
    /** Dưới lòng đất chỉ hiện các vùng hang động. Dưới tán cây, trong nhà vẫn tính là mặt đất. */
    public boolean undergroundOnlyCaveBiomes = true;
    public List<String> caveBiomes = new ArrayList<>(List.of(
            "minecraft:lush_caves", "minecraft:dripstone_caves", "minecraft:deep_dark"));
    /** Không bao giờ hiện các vùng / chiều không gian này. */
    public List<String> ignoredBiomes = new ArrayList<>();
    public List<String> ignoredDimensions = new ArrayList<>();

    // ---- hiển thị ----
    public float biomeScale = 2.0F;
    public float dimensionScale = 3.0F;
    /** Vị trí dòng tiêu đề theo chiều cao màn hình (0 = trên cùng, 1 = dưới cùng). */
    public float heightPercent = 0.26F;
    public int fadeInTicks = 12;
    public int holdTicks = 60;
    public int fadeOutTicks = 30;
    /** Màu chữ RGB dạng "#RRGGBB". */
    public String titleColor = "#F2E6C4";
    public String subtitleColor = "#B9B2A0";
    public String lineColor = "#D8C38A";

    // ---- âm thanh ----
    public String biomeSound = "minecraft:block.amethyst_block.chime";
    public String dimensionSound = "minecraft:block.amethyst_block.resonate";
    public float soundVolume = 0.6F;

    private static WayfarerConfig instance = new WayfarerConfig();

    public static WayfarerConfig get() {
        return instance;
    }

    public static void load() {
        WayfarerConfig loaded = null;
        if (Files.exists(FILE)) {
            try (Reader reader = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
                loaded = GSON.fromJson(reader, WayfarerConfig.class);
            } catch (Exception e) {
                Wayfarer.LOG.warn("[Wayfarer] Không đọc được {}: {} — dùng cấu hình mặc định", FILE, e.toString());
            }
        }
        instance = loaded != null ? loaded : new WayfarerConfig();
        instance.sanitize();
        save();
    }

    public static void save() {
        try (Writer writer = Files.newBufferedWriter(FILE, StandardCharsets.UTF_8)) {
            GSON.toJson(instance, writer);
        } catch (IOException e) {
            Wayfarer.LOG.warn("[Wayfarer] Không ghi được {}: {}", FILE, e.toString());
        }
    }

    private void sanitize() {
        if (minorBiomes == null) minorBiomes = new ArrayList<>();
        if (caveBiomes == null) caveBiomes = new ArrayList<>();
        if (ignoredBiomes == null) ignoredBiomes = new ArrayList<>();
        if (ignoredDimensions == null) ignoredDimensions = new ArrayList<>();
        stayTicks = Math.max(0, stayTicks);
        minorStayTicks = Math.max(stayTicks, minorStayTicks);
        minGapTicks = Math.max(0, minGapTicks);
        repeatCooldownTicks = Math.max(0, repeatCooldownTicks);
        waystoneCooldownTicks = Math.max(0, waystoneCooldownTicks);
        fadeInTicks = Math.max(1, fadeInTicks);
        holdTicks = Math.max(1, holdTicks);
        fadeOutTicks = Math.max(1, fadeOutTicks);
        biomeScale = Math.clamp(biomeScale, 0.5F, 6.0F);
        dimensionScale = Math.clamp(dimensionScale, 0.5F, 8.0F);
        heightPercent = Math.clamp(heightPercent, 0.0F, 1.0F);
        soundVolume = Math.clamp(soundVolume, 0.0F, 1.0F);
    }

    public static int rgb(String hex, int fallback) {
        try {
            return Integer.parseInt(hex.replace("#", "").trim(), 16) & 0xFFFFFF;
        } catch (RuntimeException e) {
            return fallback;
        }
    }
}
