package com.tranquoc.wayfarer;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Wayfarer: tiêu đề khi vào vùng sinh thái / chiều không gian mới (chỉ chạy ở client). */
public final class Wayfarer implements ClientModInitializer {
    public static final String MOD_ID = "wayfarer";
    public static final Logger LOG = LoggerFactory.getLogger("Wayfarer");

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitializeClient() {
        WayfarerConfig.load();
        ClientTickEvents.END_CLIENT_TICK.register(TitleTracker::tick);
        // Mỗi lần vào thế giới thì đọc lại cấu hình (sửa file xong chỉ cần thoát ra vào lại).
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            WayfarerConfig.load();
            TitleTracker.reset();
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> TitleTracker.reset());
        HudElementRegistry.addLast(id("titles"), (graphics, delta) -> TitleRenderer.extract(graphics));
    }
}
