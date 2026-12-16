package dev.vcmod.ui;

public final class VcTheme {
    private VcTheme() {
    }

    public static final int PANEL_BG = argb(214, 18, 19, 24);
    public static final int PANEL_BORDER = argb(18, 255, 255, 255);
    public static final int HEADER_LINE = argb(15, 255, 255, 255);
    public static final int CHIP_BG = argb(18, 255, 255, 255);
    public static final int TRACK = argb(31, 255, 255, 255);
    public static final int ROW_TINT_ALPHA = 40;

    public static final int TEXT_HEADER = 0xFFFFFFFF;
    public static final int TEXT_COUNT = 0xFF7E7F8A;
    public static final int TEXT_ON = 0xFFF4F4F7;
    public static final int TEXT_OFF = 0xFFA8A9B4;
    public static final int TEXT_VALUE = 0xFF9A9BA6;

    public static final int GREEN = 0xFF86C286;
    public static final int RED = 0xFFD86467;
    public static final int BLUE = 0xFF7FA6D8;
    public static final int PURPLE = 0xFFB28AE2;
    public static final int ORANGE = 0xFFE39A5B;
    public static final int YELLOW = 0xFFD8C064;
    public static final int GRAY = 0xFFA3ACB9;
    public static final int ICON_PURPLE = 0xFFC92ED2;

    public static final int RGB_WHITE = 0xFFFFFF;
    public static final int RGB_ACCENT = 0x7FA6D8;
    public static final int RGB_TEXT = 0xD8D9E1;
    public static final int RGB_ERROR = 0xFF6B6B;

    public static final int MIN_PANEL_WIDTH = 100;
    public static final int HEADER_HEIGHT = 13;
    public static final int ROW_HEIGHT = 12;
    public static final int BODY_PAD = 2;
    public static final int TEXT_INSET = 6;
    public static final int SCREEN_MARGIN = 2;
    public static final float PANEL_RADIUS = 3f;
    public static final float ROW_RADIUS = 2f;
    public static final float CHIP_RADIUS = 1.5f;
    public static final int ICON_SIZE = 10;
    public static final float FONT_EM = 7.5f;

    public static int argb(int a, int r, int g, int b) {
        return (a & 0xFF) << 24 | (r & 0xFF) << 16 | (g & 0xFF) << 8 | (b & 0xFF);
    }

    public static int withAlpha(int color, int alpha) {
        int a = Math.round(alpha * ((color >>> 24) / 255f));
        return (a & 0xFF) << 24 | (color & 0xFFFFFF);
    }
}
