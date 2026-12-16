package dev.vcmod.ui;

public final class Shapes {
    private Shapes() {
    }

    public static void roundRect(Canvas c, int x1, int y1, int x2, int y2, int radius, int argb) {
        int r = Math.min(radius, Math.min(x2 - x1, y2 - y1) / 2);
        if (r <= 0) {
            c.fill(x1, y1, x2, y2, argb);
            return;
        }
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(r * r - dy * dy));
            c.fill(x1 + inset, y1 + i, x2 - inset, y1 + i + 1, argb);
            c.fill(x1 + inset, y2 - i - 1, x2 - inset, y2 - i, argb);
        }
        c.fill(x1, y1 + r, x2, y2 - r, argb);
    }

    public static void panel(Canvas c, int x1, int y1, int x2, int y2) {
        int r = Math.round(VcTheme.PANEL_RADIUS * c.guiScale());
        roundRect(c, x1, y1, x2, y2, r, VcTheme.PANEL_BORDER);
        roundRect(c, x1 + 1, y1 + 1, x2 - 1, y2 - 1, Math.max(0, r - 1), VcTheme.PANEL_BG);
    }

    public static void hairline(Canvas c, int x1, int x2, int y, int argb) {
        c.fill(x1, y, x2, y + 1, argb);
    }

    public static void dot(Canvas c, int cx, int cy, int radius, int argb) {
        roundRect(c, cx - radius, cy - radius, cx + radius, cy + radius, radius, argb);
    }

    public static void activeRow(Canvas c, int x1, int y1, int x2, int y2, int accent) {
        int gs = c.guiScale();
        roundRect(c, x1 + gs, y1, x2 - gs, y2, Math.round(VcTheme.ROW_RADIUS * gs), VcTheme.withAlpha(accent, VcTheme.ROW_TINT_ALPHA));
        int barTop = (y1 + y2) / 2 - 3 * gs;
        int barLeft = x1 + gs + Math.round(1.5f * gs);
        roundRect(c, barLeft, barTop, barLeft + Math.max(1, gs), barTop + 6 * gs, Math.max(1, gs) / 2, accent | 0xFF000000);
    }
}
