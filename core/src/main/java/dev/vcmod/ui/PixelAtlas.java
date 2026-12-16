package dev.vcmod.ui;

public interface PixelAtlas {
    int id();

    String kind();

    int width();

    int height();

    int[] pixels();
}
