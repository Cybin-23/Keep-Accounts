package com.keep.accounts;

import android.graphics.Color;

/** 配色：支持明暗两套，全部 UI 统一从这里取色 */
public final class Palette {
    public static boolean dark;
    public static int bg, card, text, sub, divider, primary, primaryDark, accent,
            income, expense, chipBg, navBg, navText, navActive;

    public static void init(boolean isDark) {
        dark = isDark;
        if (isDark) {
            bg = 0xFF121212; card = 0xFF1E1E1E; text = 0xFFE8E8E8; sub = 0xFF9E9E9E;
            divider = 0xFF333333; primary = 0xFF26A69A; primaryDark = 0xFF00897B;
            accent = 0xFFFFC107; income = 0xFF66BB6A; expense = 0xFFEF5350;
            chipBg = 0xFF2A2A2A; navBg = 0xFF1E1E1E; navText = 0xFF9E9E9E; navActive = 0xFF26A69A;
        } else {
            bg = 0xFFFAFAFA; card = 0xFFFFFFFF; text = 0xFF212121; sub = 0xFF757575;
            divider = 0xFFE0E0E0; primary = 0xFF009688; primaryDark = 0xFF00695C;
            accent = 0xFFFFB300; income = 0xFF2E9E4F; expense = 0xFFE53935;
            chipBg = 0xFFEEEEEE; navBg = 0xFFFFFFFF; navText = 0xFF757575; navActive = 0xFF009688;
        }
        // 自定义 UI 主色（仅更换 UI 主色，不改界面背景）
        applyCustomColor();
    }

    /** 应用自定义 UI 主色（prefs: ui_color，格式 #RRGGBB 或 R,G,B） */
    public static void applyCustomColor() {
        int c = parseColor(App.getPref("ui_color", ""));
        if (c != 0) {
            primary = c;
            primaryDark = adjust(c, 0.75f);
            navActive = c;
        }
    }

    /** 解析颜色：支持 #RRGGBB / #AARRGGBB / R,G,B */
    public static int parseColor(String s) {
        if (s == null) return 0;
        try {
            s = s.trim();
            if (s.isEmpty()) return 0;
            if (s.startsWith("#")) return Color.parseColor(s);
            String[] p = s.split(",");
            if (p.length == 3) {
                return Color.rgb(Integer.parseInt(p[0].trim()),
                        Integer.parseInt(p[1].trim()), Integer.parseInt(p[2].trim()));
            }
        } catch (Exception ignored) {}
        return 0;
    }

    public static String hex(int color) {
        return String.format("#%06X", 0xFFFFFF & color);
    }

    /** 分类/标签配色板 */
    public static final int[] CAT_COLORS = {
            0xFFE53935, 0xFFD81B60, 0xFF8E24AA, 0xFF5E35B1, 0xFF3949AB, 0xFF1E88E5,
            0xFF00897B, 0xFF43A047, 0xFF7CB342, 0xFFF4511E, 0xFFFB8C00, 0xFF6D4C41
    };

    public static int catColor(long id) {
        return CAT_COLORS[(int) (Math.abs(id) % CAT_COLORS.length)];
    }

    public static int adjust(int color, float factor) {
        int r = (int) Math.min(255, Color.red(color) * factor);
        int g = (int) Math.min(255, Color.green(color) * factor);
        int b = (int) Math.min(255, Color.blue(color) * factor);
        return Color.rgb(r, g, b);
    }

    private Palette() {}
}
