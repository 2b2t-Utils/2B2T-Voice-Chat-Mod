package dev.vcmod.ui;

import dev.vcmod.VcLog;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public final class IconAtlas implements PixelAtlas {
    public static final String[] NAMES = {"talking", "whispering", "muted", "disabled", "disconnected", "speaker", "speaker_whisper"};

    private static final AtomicInteger IDS = new AtomicInteger();

    public record Icon(int u, int v, int size) {
    }

    private final int id = IDS.incrementAndGet();
    private final int width;
    private final int height;
    private final int[] pixels;
    private final Map<String, Icon> icons = new HashMap<>();

    private IconAtlas(int size) {
        int pad = 1;
        int cell = size + pad;
        width = Math.max(1, cell * NAMES.length);
        height = Math.max(1, size);
        BufferedImage atlas = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = atlas.createGraphics();
        int x = 0;
        for (String name : NAMES) {
            BufferedImage source = load(name);
            if (source != null) {
                g.drawImage(downscale(source, size), x, 0, null);
                icons.put(name, new Icon(x, 0, size));
            }
            x += cell;
        }
        g.dispose();
        pixels = atlas.getRGB(0, 0, width, height, null, 0, width);
    }

    public static IconAtlas build(int sizePx) {
        return new IconAtlas(Math.max(4, sizePx));
    }

    public Icon icon(String name) {
        return icons.get(name);
    }

    @Override
    public int id() {
        return id;
    }

    @Override
    public String kind() {
        return "icons";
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

    private static BufferedImage load(String name) {
        try (InputStream in = IconAtlas.class.getResourceAsStream("/assets/vcmod/icons/" + name + ".png")) {
            return in == null ? null : ImageIO.read(in);
        } catch (IOException e) {
            VcLog.LOG.warn("Could not read icon {}", name, e);
            return null;
        }
    }

    private static BufferedImage downscale(BufferedImage source, int size) {
        BufferedImage img = toPremultiplied(source);
        int w = img.getWidth();
        while (w / 2 >= size) {
            w /= 2;
            img = resize(img, w, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        }
        if (w != size) {
            img = resize(img, size, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        }
        return img;
    }

    private static BufferedImage toPremultiplied(BufferedImage source) {
        BufferedImage out = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = out.createGraphics();
        g.drawImage(source, 0, 0, null);
        g.dispose();
        return out;
    }

    private static BufferedImage resize(BufferedImage img, int size, Object interpolation) {
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, interpolation);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.drawImage(img, 0, 0, size, size, null);
        g.dispose();
        return out;
    }
}
