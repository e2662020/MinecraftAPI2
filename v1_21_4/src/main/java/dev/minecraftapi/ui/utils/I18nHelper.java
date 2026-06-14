package dev.minecraftapi.ui.utils;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.resource.language.I18n;

/** 轻量化 i18n — Minecraft 语言系统桥接 */
public final class I18nHelper {
    private I18nHelper() {}

    public static String translate(String key, Object... args) {
        String value = I18n.translate(key, args);
        if (value == null || value.equals(key)) {
            // Fallback: key 没有翻译时显示 key 本身
            if (key.contains("error")) return "错误: " + key;
            return key.substring(key.lastIndexOf('.') + 1);
        }
        return value;
    }

    public static String t(String key, Object... args) {
        return translate(key, args);
    }
}
