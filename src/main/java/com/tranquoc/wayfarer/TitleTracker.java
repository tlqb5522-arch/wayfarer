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
import net.minecraft.world.level.biome.Biome;

/**
 * Theo dõi vùng sinh thái / chiều không gian dưới chân người chơi và quyết định khi nào hiện tiêu đề.
 * Chống làm phiền: phải ở yên trong vùng mới một lúc (vùng hẹp như sông, bờ biển thì lâu hơn),
 * hai tiêu đề cách nhau tối thiểu, vùng vừa hiện thì lâu sau mới hiện lại, dưới lòng đất chỉ hiện vùng hang.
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
    private static Identifier settled;        // vùng đã "định cư" (đứng đủ lâu), hiện hay không cũng tính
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
        int stay = cfg.minorBiomes.contains(id.toString()) ? cfg.minorStayTicks : cfg.stayTicks;
        if (ticks - candidateSince < stay) {
            return;
        }
        // Đã ở đủ lâu: từ giờ đây là vùng hiện tại, dù có hiện tên hay không.
        settled = id;
        if (cfg.ignoredBiomes.contains(id.toString())) {
            return;
        }
        if (cfg.undergroundOnlyCaveBiomes && !canSeeSky(level, pos) && !isCaveBiome(cfg, id)) {
            return;
        }
        Long last = history.get(id);
        if (last != null && ticks - last < cfg.repeatCooldownTicks) {
            return;
        }
        if (ticks - lastTitle < cfg.minGapTicks) {
            return;
        }
        history.put(id, ticks);
        lastTitle = ticks;
        TitleRenderer.show(Names.biome(id), cfg.showClimate ? Names.climate(biome.value(), level, pos) : null, false);
        play(cfg.biomeSound, 1.1F);
    }

    private static boolean canSeeSky(Level level, BlockPos pos) {
        return level.canSeeSky(pos.above());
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
