package com.odos.discipulado;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;

/** Preferencias de apariencia (guardadas localmente). */
final class Theme {
    static final String[] FONT_NAMES = {"Clásica", "Serif", "Monoespaciada", "Condensada", "Casual"};
    static final String[] FONT_FAMILY = {"sans-serif", "serif", "monospace", "sans-serif-condensed", "casual"};
    static final String[] SIZE_NAMES = {"Muy pequeña", "Pequeña", "Mediana", "Grande", "Muy grande"};
    static final float[] SIZE_SCALE = {0.85f, 1.0f, 1.15f, 1.3f, 1.5f};
    static final String[] COLOR_NAMES = {"Azul real", "Azul cielo", "Verde", "Naranja", "Morado"};
    static final int[] COLORS = {0xFF3F5BA9, 0xFF4A8FB8, 0xFF4F9B72, 0xFFC98550, 0xFF8466B5};
    static final String[] BG_NAMES = {"Azul claro", "Blanco", "Crema", "Menta", "Oscuro"};
    static final int[] BGS = {0xFFF3F6FB, 0xFFFFFFFF, 0xFFFAF6EC, 0xFFEEF6F1, 0xFF161E33};

    static final String[] PRESET_NAMES = {"Clásico", "Sereno", "Cálido", "Moderno", "Nocturno"};
    static final int[] PRESET_FONT = {0, 1, 1, 3, 0};
    static final int[] PRESET_COLOR = {0, 2, 3, 1, 4};
    static final int[] PRESET_BG = {0, 3, 2, 1, 4};

    static int font = 0, size = 1, color = 0, bg = 0;

    static void load(Context c) {
        font = Store.ui(c).getInt("font", 0);
        size = Store.ui(c).getInt("size", 1);
        color = Store.ui(c).getInt("color", 0);
        bg = Store.ui(c).getInt("bg", 0);
    }

    static void save(Context c) {
        Store.ui(c).edit().putInt("font", font).putInt("size", size).putInt("color", color).putInt("bg", bg).commit();
    }

    static boolean dark() { return bg == 4; }
    static int accent() { return COLORS[color]; }
    static int background() { return BGS[bg]; }
    static int fg() { return dark() ? 0xFFF1F4FB : 0xFF22305E; }
    static int muted() { return dark() ? 0xFFB5BEDB : 0xFF55627F; }
    static int card() { return dark() ? 0xFF1B2850 : 0xFFFFFFFF; }
    static int line() { return dark() ? 0xFF33437A : 0xFFD9E2F2; }
    static float scale() { return SIZE_SCALE[size]; }
    static Typeface typeface(boolean bold) {
        return Typeface.create(FONT_FAMILY[font], bold ? Typeface.BOLD : Typeface.NORMAL);
    }
    static boolean lightColor(int c) {
        double l = (0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)) / 255.0;
        return l > 0.66;
    }
    static int onColor(int c) { return lightColor(c) ? 0xFF22305E : 0xFFFFFFFF; }
    static int tint(int c, float a) { return Color.argb(Math.round(255 * a), Color.red(c), Color.green(c), Color.blue(c)); }
}
