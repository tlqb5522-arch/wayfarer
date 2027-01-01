package com.tranquoc.wayfarer;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Theo dõi vùng sinh thái / chiều không gian dưới chân người chơi và quyết định khi nào hiện tiêu đề.
 * Chống làm phiền: phải ở yên trong vùng mới một lúc (vùng hẹp như sông, bờ biển thì lâu hơn),
 * hai tiêu đề cách nhau tối thiểu, vùng vừa hiện thì lâu sau mới hiện lại, dưới lòng đất chỉ hiện vùng hang.
 * Chưa tới lượt (đang ở dưới lòng đất, tiêu đề trước vừa hiện xong) thì đợi, không bỏ luôn.
 */
public final class TitleTracker {
    private static final int DIMENSION_DELAY = 30;    // đợi thế giới tải xong mới hiện tên chiều không gian
    private static final int AFTER_DIMENSION = 140;   // hiện tên chiều không gian rồi thì đợi thêm mới hiện vùng

    private static long ticks;
    private static ResourceKey<Level> dimension;
    private static long dimensionSince;
    private static boolean dimensionShown;

    private static Identifier candidate;      // vùng đang đứng
    private static long candidateSince;
    private static Identifier settled;        // vùng đã xét xong: đã hiện tên, hoặc khỏi hiện
    private static long lastTitle = -100000;
    private static final Map<Identifier, Long> history = new HashMap<>();

    private TitleTracker() {}

    public static void reset() {
        dimension = null;
        candidate = null;
        settled = null;
        history.clear();
        Waystones.reset();
        TitleRenderer.clear();
    }

    public static void tick(Minecraft mc) {
        ticks++;
        TitleRenderer.tick();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            return;
        }
        WayfarerConfig cfg = WayfarerConfig.get();
        if (!cfg.enabled) {
            return;
        }
        Level level = mc.level;
        if (level.dimension() != dimension) {
            dimension = level.dimension();
            dimensionSince = ticks;
            dimensionShown = false;
            candidate = null;
            settled = null;
        }
        if (!dimensionShown && ticks - dimensionSince >= DIMENSION_DELAY) {
            dimensionShown = true;
            Identifier dim = dimension.identifier();
            if (cfg.showDimensions && !cfg.ignoredDimensions.contains(dim.toString())) {
                TitleRenderer.show(Names.dimension(dim), null, true);
                play(cfg.dimensionSound, 1.0F);
                lastTitle = ticks;
            }
        }
        if (cfg.showWaystones && ticks % 10 == 0 && ticks - dimensionSince > DIMENSION_DELAY) {
            net.minecraft.network.chat.Component name = Waystones.check(mc, ticks);
            if (name != null) {
                TitleRenderer.show(name, net.minecraft.network.chat.Component.translatable("wayfarer.waystone"), false);
                play(cfg.biomeSound, 0.9F);
                lastTitle = ticks;
                return;
            }
        }
        if (!cfg.showBiomes || ticks % 5 != 0 || ticks - dimensionSince < DIMENSION_DELAY + AFTER_DIMENSION) {
            return;
        }
        BlockPos pos = player.blockPosition();
        Holder<Biome> biome = level.getBiome(pos);
        Identifier id = biome.unwrapKey().map(ResourceKey::identifier).orElse(null);
        if (id == null) {
            return;
        }
        if (!id.equals(candidate)) {
            candidate = id;
            candidateSince = ticks;
        }
        if (id.equals(settled)) {
            return;
        }
        if (cfg.undergroundOnlyCaveBiomes && !isCaveBiome(cfg, id) && underground(level, pos)) {
            candidateSince = ticks; // lên tới mặt đất rồi mới bắt đầu tính giờ
            return;
        }
        int stay = cfg.minorBiomes.contains(id.toString()) ? cfg.minorStayTicks : cfg.stayTicks;
        if (ticks - candidateSince < stay) {
            return;
        }
        Long last = history.get(id);
        if (cfg.ignoredBiomes.contains(id.toString()) || last != null && ticks - last < cfg.repeatCooldownTicks) {
            settled = id; // vùng này khỏi hiện trong lần ghé này
            return;
        }
        if (ticks - lastTitle < cfg.minGapTicks) {
            return;
        }
        settled = id;
        history.put(id, ticks);
        lastTitle = ticks;
        TitleRenderer.show(Names.biome(id), cfg.showClimate ? Names.climate(biome.value(), level, pos) : null, false);
        play(cfg.biomeSound, 1.1F);
    }

    // Dưới lòng đất: không có ánh sáng trời, và mặt đất quanh đó đều cao hơn hẳn. Dưới tán cây, trong nhà thì không tính.
    private static boolean underground(Level level, BlockPos pos) {
        if (!level.dimensionType().hasSkyLight() || level.dimensionType().hasCeiling() || level.getBrightness(LightLayer.SKY, pos.above()) > 0) {
            return false;
        }
        int covered = 0;
        for (int i = 0; i < 9; i++) {
            int x = pos.getX() + (i % 3 - 1) * 12;
            int z = pos.getZ() + (i / 3 - 1) * 12;
            if (level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) > pos.getY() + 8) {
                covered++;
            }
        }
        return covered >= 7;
    }

    private static boolean isCaveBiome(WayfarerConfig cfg, Identifier id) {
        String path = id.getPath();
        return cfg.caveBiomes.contains(id.toString()) || path.contains("cave") || path.contains("cavern") || path.contains("deep_dark");
    }

    private static void play(String sound, float pitch) {
        WayfarerConfig cfg = WayfarerConfig.get();
        if (sound == null || sound.isBlank() || cfg.soundVolume <= 0) {
            return;
        }
        Identifier id = Identifier.tryParse(sound);
        if (id == null) {
            return;
        }
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(net.minecraft.core.Holder.direct(SoundEvent.createVariableRangeEvent(id)), pitch, cfg.soundVolume));
    }
}
