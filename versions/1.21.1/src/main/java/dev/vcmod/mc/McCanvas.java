package dev.vcmod.mc;

import com.mojang.blaze3d.platform.NativeImage;
import dev.vcmod.VcLog;
import dev.vcmod.ui.Canvas;
import dev.vcmod.ui.PixelAtlas;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

final class McCanvas implements Canvas {
    private final Minecraft mc = Minecraft.getInstance();
    private final Map<String, Integer> uploadedIds = new HashMap<>();
    private final Map<String, ResourceLocation> textures = new HashMap<>();
    private GuiGraphics g;
    private int scale;

    void frame(GuiGraphics graphics, Runnable draw) {
        g = graphics;
        scale = Math.max(1, (int) Math.round(mc.getWindow().getGuiScale()));
        graphics.pose().pushPose();
        graphics.pose().scale(1f / scale, 1f / scale, 1f);
        try {
            draw.run();
        } finally {
            graphics.pose().popPose();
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
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath("vcmod", "atlas/" + atlas.kind() + "_" + atlas.id());
            int w = atlas.width();
            int h = atlas.height();
            int[] px = atlas.pixels();
            NativeImage image = new NativeImage(w, h, false);
            for (int yy = 0; yy < h; yy++) {
                for (int xx = 0; xx < w; xx++) {
                    int c = px[yy * w + xx];
                    // 1.21.1 stores ABGR: swap red and blue
                    image.setPixelRGBA(xx, yy, (c & 0xFF00FF00) | ((c >> 16) & 0xFF) | ((c & 0xFF) << 16));
                }
            }
            // the texture owns the image from here on
            mc.getTextureManager().register(id, new DynamicTexture(image));
            ResourceLocation old = textures.put(atlas.kind(), id);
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
        ResourceLocation texture = textures.get(atlas.kind());
        if (texture == null) {
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.setColor(((argb >> 16) & 0xFF) / 255f, ((argb >> 8) & 0xFF) / 255f, (argb & 0xFF) / 255f, ((argb >>> 24) & 0xFF) / 255f);
        g.blit(texture, x, y, u, v, w, h, atlas.width(), atlas.height());
        g.setColor(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
    }

    @Override
    public void vanillaText(String text, int x, int y, int argb, boolean shadow) {
        g.pose().pushPose();
        g.pose().scale(scale, scale, 1f);
        g.drawString(mc.font, text, Math.round((float) x / scale), Math.round((float) y / scale), argb, shadow);
        g.pose().popPose();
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
