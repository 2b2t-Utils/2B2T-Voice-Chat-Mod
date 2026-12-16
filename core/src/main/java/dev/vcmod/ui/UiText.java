package dev.vcmod.ui;

import dev.vcmod.VcConfig;
import dev.vcmod.VcLog;

import java.awt.Font;
import java.io.File;

public final class UiText {
    private static Font arial;
    private static boolean arialLookedUp;

    private final VcConfig config;
    private GlyphAtlas atlas;
    private int atlasScale;
    private boolean atlasFailed;

    public UiText(VcConfig config) {
        this.config = config;
    }

    public void begin(Canvas c) {
        if (config.font != VcConfig.FontChoice.ARIAL || atlasFailed) {
            return;
        }
        Font base = systemArial();
        if (base == null) {
            return;
        }
        int scale = c.guiScale();
        if (atlas == null || atlasScale != scale) {
            try {
                atlas = GlyphAtlas.build(base, VcTheme.FONT_EM * scale);
                atlasScale = scale;
            } catch (RuntimeException | LinkageError e) {
                VcLog.LOG.warn("Could not rasterize Arial, using the vanilla font", e);
                atlasFailed = true;
                atlas = null;
                return;
            }
        }
        if (!c.prepareAtlas(atlas)) {
            atlasFailed = true;
            atlas = null;
        }
    }

    private boolean useAtlas() {
        return atlas != null && config.font == VcConfig.FontChoice.ARIAL;
    }

    public int width(Canvas c, String text) {
        return useAtlas() ? atlas.width(text) : c.vanillaWidth(text);
    }

    public int lineHeight(Canvas c) {
        return useAtlas() ? atlas.lineHeight : c.vanillaLineHeight();
    }

    public void draw(Canvas c, String text, int x, int y, int argb) {
        if (!useAtlas()) {
            c.vanillaText(text, x, y, argb, true);
            return;
        }
        int offset = Math.max(1, Math.round(0.7f * c.guiScale()));
        int shadow = (argb & 0xFF000000) | ((argb >> 2) & 0x3F3F3F);
        run(c, text, x + offset, y + offset, shadow);
        run(c, text, x, y, argb);
    }

    private void run(Canvas c, String text, int x, int y, int argb) {
        float cursor = x;
        for (int i = 0; i < text.length(); i++) {
            GlyphAtlas.Glyph g = atlas.glyph(text.charAt(i));
            if (g == null) {
                continue;
            }
            if (g.w() > 0) {
                c.blitAtlas(atlas, Math.round(cursor) + g.xOff(), y + g.yOff(), g.u(), g.v(), g.w(), g.h(), argb);
            }
            cursor += g.advance();
        }
    }

    static synchronized Font systemArial() {
        if (arialLookedUp) {
            return arial;
        }
        arialLookedUp = true;
        try {
            String windir = System.getenv("WINDIR");
            File file = new File(windir != null ? windir : "C:\\Windows", "Fonts" + File.separator + "arial.ttf");
            if (file.isFile()) {
                arial = Font.createFont(Font.TRUETYPE_FONT, file);
            } else {
                Font byName = new Font("Arial", Font.PLAIN, 12);
                if ("Arial".equalsIgnoreCase(byName.getFamily())) {
                    arial = byName;
                }
            }
        } catch (Exception | LinkageError e) {
            VcLog.LOG.info("Arial not available, using the vanilla font ({})", e.toString());
        }
        if (arial == null) {
            VcLog.LOG.info("Arial not installed, using the vanilla font");
        }
        return arial;
    }
}
