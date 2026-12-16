package dev.vcmod.ui;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.image.BufferedImage;
import java.util.concurrent.atomic.AtomicInteger;

public final class GlyphAtlas implements PixelAtlas {
    private static final AtomicInteger IDS = new AtomicInteger();
    private static final char FIRST = 32;
    private static final char LAST = 255;
    private static final int PAD = 1;

    public record Glyph(int u, int v, int w, int h, int xOff, int yOff, float advance) {
    }

    public final int id = IDS.incrementAndGet();
    public final int width;
    public final int height;
    public final int[] pixels;
    public final int ascent;
    public final int lineHeight;
    private final Glyph[] glyphs = new Glyph[LAST - FIRST + 1];

    private GlyphAtlas(Font base, float pixelSize) {
        Font font = base.deriveFont(Font.PLAIN, pixelSize);
        FontRenderContext frc = new FontRenderContext(null, true, true);

        BufferedImage scratch = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D sg = scratch.createGraphics();
        sg.setFont(font);
        ascent = sg.getFontMetrics().getAscent();
        lineHeight = ascent + sg.getFontMetrics().getDescent();
        sg.dispose();

        // measure + pack into rows
        int maxWidth = pixelSize > 40 ? 1024 : 512;
        int x = 0;
        int y = 0;
        int rowHeight = 0;
        Rectangle[] bounds = new Rectangle[glyphs.length];
        int[] us = new int[glyphs.length];
        int[] vs = new int[glyphs.length];
        for (char c = FIRST; c <= LAST; c++) {
            int i = c - FIRST;
            if (c >= 127 && c < 160 || !font.canDisplay(c)) {
                continue;
            }
            GlyphVector gv = font.createGlyphVector(frc, String.valueOf(c));
            float advance = (float) gv.getGlyphMetrics(0).getAdvance();
            Rectangle b = gv.getPixelBounds(frc, 0, 0);
            if (b.width <= 0 || b.height <= 0) {
                glyphs[i] = new Glyph(0, 0, 0, 0, 0, 0, advance);
                continue;
            }
            int w = b.width + PAD * 2;
            int h = b.height + PAD * 2;
            if (x + w > maxWidth) {
                x = 0;
                y += rowHeight;
                rowHeight = 0;
            }
            bounds[i] = b;
            us[i] = x;
            vs[i] = y;
            glyphs[i] = new Glyph(x, y, w, h, b.x - PAD, ascent + b.y - PAD, advance);
            x += w;
            rowHeight = Math.max(rowHeight, h);
        }
        width = maxWidth;
        height = Math.max(1, Integer.highestOneBit(Math.max(1, y + rowHeight) - 1) << 1);

        // draw
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setFont(font);
        g.setColor(java.awt.Color.WHITE);
        for (char c = FIRST; c <= LAST; c++) {
            int i = c - FIRST;
            Rectangle b = bounds[i];
            if (b != null) {
                g.drawString(String.valueOf(c), us[i] + PAD - b.x, vs[i] + PAD - b.y);
            }
        }
        g.dispose();
        pixels = image.getRGB(0, 0, width, height, null, 0, width);
    }

    @Override
    public int id() {
        return id;
    }

    @Override
    public String kind() {
        return "font";
    }

    @Override
    public int width() {
        return width;
    }

    @Override
    public int height() {
        return height;
    }

    @Override
    public int[] pixels() {
        return pixels;
    }

    public static GlyphAtlas build(Font base, float pixelSize) {
        return new GlyphAtlas(base, pixelSize);
    }

    public Glyph glyph(char c) {
        Glyph g = c >= FIRST && c <= LAST ? glyphs[c - FIRST] : null;
        return g != null ? g : glyphs['?' - FIRST];
    }

    public int width(String text) {
        float w = 0;
        for (int i = 0; i < text.length(); i++) {
            Glyph g = glyph(text.charAt(i));
            if (g != null) {
                w += g.advance();
            }
        }
        return Math.round(w);
    }
}
