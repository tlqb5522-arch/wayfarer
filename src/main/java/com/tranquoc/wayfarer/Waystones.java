package com.tranquoc.wayfarer;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Nameable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

/**
 * Tên trạm dịch chuyển khi người chơi tới gần (trong 4 khối): khối có chữ "waystone" trong id (Waystones của
 * BlayTheNinth, Wraith Waystones, Lodeways...). Không cần mod nào lúc build: tên đọc qua tên tùy chỉnh của
 * khối (Nameable) hoặc hàm getWaystone().getName() / getName() bằng reflection; không đọc được tên thì không hiện gì.
 */
final class Waystones {
    private static final int RADIUS = 4;
    private static final Map<BlockPos, Long> shown = new HashMap<>();
    private static @Nullable BlockPos near;

    private Waystones() {}

    static void reset() {
        shown.clear();
        near = null;
    }

    /** Trả về tên trạm vừa tới gần cần hiện (null nếu không có). */
    static @Nullable Component check(Minecraft mc, long ticks) {
        LocalPlayer player = mc.player;
        Level level = mc.level;
        if (player == null || level == null) {
            return null;
        }
        BlockPos found = null;
        BlockPos center = player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RADIUS, -2, -RADIUS), center.offset(RADIUS, 2, RADIUS))) {
            if (BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).getPath().contains("waystone")) {
                found = pos.immutable();
                break;
            }
        }
        if (found == null) {
            near = null;
            return null;
        }
        // Trạm cao 2 khối: tính theo khối dưới cùng để không hiện hai lần.
        while (BuiltInRegistries.BLOCK.getKey(level.getBlockState(found.below()).getBlock()).getPath().contains("waystone")) {
            found = found.below();
        }
        if (found.equals(near)) {
            return null;
        }
        near = found;
        Long last = shown.get(found);
        if (last != null && ticks - last < WayfarerConfig.get().waystoneCooldownTicks) {
            return null;
        }
        Component name = name(level, found);
        if (name == null) {
            name = name(level, found.above());
        }
        if (name == null || name.getString().isBlank()) {
            return null;
        }
        shown.put(found, ticks);
        return name;
    }

    private static @Nullable Component name(Level level, BlockPos pos) {
        BlockEntity entity = level.getBlockEntity(pos);
        if (entity == null) {
            return null;
        }
        if (entity instanceof Nameable nameable && nameable.hasCustomName()) {
            return nameable.getCustomName();
        }
        Object waystone = call(entity, "getWaystone");
        Component name = asName(waystone != null ? call(waystone, "getName") : null);
        if (name == null && waystone != null) {
            name = asName(call(waystone, "getWaystoneName"));
        }
        return name != null ? name : asName(call(entity, "getWaystoneName"));
    }

    private static @Nullable Component asName(@Nullable Object value) {
        if (value instanceof Component component) {
            return component;
        }
        if (value instanceof String text && !text.isBlank()) {
            return Component.literal(text);
        }
        return null;
    }

    private static @Nullable Object call(Object target, String method) {
        try {
            Method m = target.getClass().getMethod(method);
            return m.invoke(target);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return null;
        }
    }
}
