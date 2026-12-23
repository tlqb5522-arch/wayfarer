package com.terraformersmc.modmenu.api;

// Khung rỗng để biên dịch (không đóng gói): mod thật là Mod Menu của TerraformersMC.
public interface ModMenuApi {
    default ConfigScreenFactory<?> getModConfigScreenFactory() {
        return screen -> null;
    }
}
