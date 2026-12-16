package dev.vcmod.mc.v26_4;

import com.mojang.blaze3d.platform.NativeImage;
import dev.vcmod.VcLog;
import dev.vcmod.ui.Canvas;
import dev.vcmod.ui.PixelAtlas;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

final class McCanvas implements Canvas {
    private final Minecraft mc = Minecraft.getInstance();
    private final Map<String, Integer> uploadedIds = new HashMap<>();
    private final Map<String, Identifier> textures = new HashMap<>();
    private GuiGraphicsExtractor g;
    private int scale;

    void frame(GuiGraphicsExtractor graphics, Runnable draw) {
        g = graphics;
        scale = Math.max(1, mc.getWindow().getGuiScale());
        graphics.pose().pushMatrix();
        graphics.pose().scale(1f / scale, 1f / scale);
        try {
            draw.run();
        } finally {
            graphics.pose().popMatrix();
            g = null;
        }
    }

    @Override
    public int guiScale() {
        return scale;
    }

    @Override
    public int widthPx() {
        return g.guiWidth() * scale;
    }

    @Override
    public int heightPx() {
        return g.guiHeight() * scale;
    }

    @Override
    public void fill(int x1, int y1, int x2, int y2, int argb) {
        g.fill(x1, y1, x2, y2, argb);
    }

    @Override
    public boolean prepareAtlas(PixelAtlas atlas) {
        Integer uploaded = uploadedIds.get(atlas.kind());
        if (uploaded != null && uploaded == atlas.id()) {
            return true;
        }
        try {
            Identifier id = Identifier.fromNamespaceAndPath("vcmod", "atlas/" + atlas.kind() + "_" + atlas.id());
            int w = atlas.width();
            int h = atlas.height();
            int[] px = atlas.pixels();
            try (NativeImage image = new NativeImage(w, h, false)) {
                for (int yy = 0; yy < h; yy++) {
                    for (int xx = 0; xx < w; xx++) {
                        image.setPixel(xx, yy, px[yy * w + xx]);
                    }
                }
                TextureResources resources = TextureResources.from2dImage(id::toString, image);
                mc.getTextureManager().registerProvider(id, new ExternalTextureProvider(resources));
            }
            Identifier old = textures.put(atlas.kind(), id);
            if (old != null) {
                mc.getTextureManager().release(old);
            }
            uploadedIds.put(atlas.kind(), atlas.id());
            return true;
        } catch (RuntimeException e) {
            VcLog.LOG.warn("Could not upload the {} atlas", atlas.kind(), e);
            return false;
        }
    }

    @Override
    public void blitAtlas(PixelAtlas atlas, int x, int y, int u, int v, int w, int h, int argb) {
        Identifier texture = textures.get(atlas.kind());
        if (texture == null) {
            return;
        }
        g.blit(GuiPipeline.TEXTURED, texture, x, y, u, v, w, h, atlas.width(), atlas.height(), argb);
    }

    @Override
    public void vanillaText(String text, int x, int y, int argb, boolean shadow) {
        g.pose().pushMatrix();
        g.pose().scale(scale, scale);
        g.text(mc.font, text, Math.round((float) x / scale), Math.round((float) y / scale), argb, shadow);
        g.pose().popMatrix();
    }

    @Override
    public int vanillaWidth(String text) {
        return mc.font.width(text) * scale;
    }

    @Override
    public int vanillaLineHeight() {
        return mc.font.lineHeight * scale;
    }
}
