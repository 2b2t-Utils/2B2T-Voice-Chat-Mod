package dev.vcmod.ui;

public interface Canvas {
    int guiScale();

    int widthPx();

    int heightPx();

    void fill(int x1, int y1, int x2, int y2, int argb);

    boolean prepareAtlas(PixelAtlas atlas);

    void blitAtlas(PixelAtlas atlas, int x, int y, int u, int v, int w, int h, int argb);

    void vanillaText(String text, int x, int y, int argb, boolean shadow);

    int vanillaWidth(String text);

    int vanillaLineHeight();
}
