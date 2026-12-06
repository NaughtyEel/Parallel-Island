package com.novel.assistant.config;

/**
 * 设定配色盘：人文（角色）与世界观共用。
 * 新条目没给颜色时按名称稳定哈希取色，避免全部是同一个默认蓝。
 */
public final class ColorPalette {

    private ColorPalette() {
    }

    public static final String LEGACY_DEFAULT = "#3b82f6";

    private static final String[] PALETTE = {
            "#c65f4a", "#c98a3e", "#b09a3c", "#6f9f5e", "#4f9d8f",
            "#4f86c6", "#7a6fc9", "#b06fa0", "#8a8f9c", "#9a6b4f",
            "#d07a8a", "#5c9ea8"
    };

    public static boolean isLegacy(String color) {
        return color == null || color.isBlank() || LEGACY_DEFAULT.equalsIgnoreCase(color.trim());
    }

    public static String hashColor(String seed) {
        String s = seed == null ? "" : seed;
        int h = 0;
        for (int i = 0; i < s.length(); i++) {
            h = h * 31 + s.charAt(i);
        }
        return PALETTE[Math.floorMod(h, PALETTE.length)];
    }

    public static String normalize(String color, String name, Long id) {
        if (!isLegacy(color)) {
            return color;
        }
        return hashColor((name == null ? "" : name) + "|" + (id == null ? "" : id));
    }
}
