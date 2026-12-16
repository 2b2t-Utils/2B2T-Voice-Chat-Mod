package dev.vcmod;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class SimpleConfig {
    private final Path file;
    private final String header;
    private final Properties props = new Properties();
    private boolean dirty;

    public SimpleConfig(Path file, String header) {
        this.file = file;
        this.header = header;
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                props.load(reader);
            } catch (IOException e) {
                VcLog.LOG.warn("Could not read {}, using defaults", file, e);
            }
        }
    }

    public String getString(String key, String def) {
        String value = props.getProperty(key);
        if (value == null) {
            props.setProperty(key, def);
            dirty = true;
            return def;
        }
        return value.trim();
    }

    public int getInt(String key, int def, int min, int max) {
        try {
            return clamp(Integer.parseInt(getString(key, Integer.toString(def))), min, max);
        } catch (NumberFormatException e) {
            set(key, def);
            return def;
        }
    }

    public double getDouble(String key, double def, double min, double max) {
        try {
            double value = Double.parseDouble(getString(key, Double.toString(def)));
            if (!Double.isFinite(value)) {
                throw new NumberFormatException("not a finite number"); // NaN would silently mute, or worse
            }
            return Math.clamp(value, min, max);
        } catch (NumberFormatException e) {
            set(key, def);
            return def;
        }
    }

    public boolean getBoolean(String key, boolean def) {
        return Boolean.parseBoolean(getString(key, Boolean.toString(def)));
    }

    public Properties properties() {
        return props;
    }

    public void set(String key, Object value) {
        props.setProperty(key, String.valueOf(value));
        dirty = true;
    }

    public void saveIfDirty() {
        if (!dirty) {
            return;
        }
        try {
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                props.store(writer, header);
            }
            dirty = false;
        } catch (IOException e) {
            VcLog.LOG.warn("Could not save {}", file, e);
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
