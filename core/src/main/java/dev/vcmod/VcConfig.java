package dev.vcmod;

import vcrelay.shim.ShimConfig;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.StringJoiner;
import java.util.UUID;

public final class VcConfig {
    public enum Activation { PTT, VOICE }

    public enum HudCorner { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }

    public enum FontChoice { ARIAL, VANILLA }

    private final SimpleConfig file;
    public final ShimConfig relay;

    public volatile Activation activation;
    public volatile double vadThresholdDb;
    public volatile double micGain;
    public volatile double volume;
    public volatile String micDevice;
    public volatile String speakerDevice;
    public volatile boolean muted;
    public volatile boolean disabled;
    public volatile boolean hud;
    public volatile HudCorner hudCorner;
    public volatile FontChoice font;
    public volatile boolean directional;
    private volatile Map<UUID, Float> playerVolumes;

    static final int MAX_PLAYER_VOLUMES = 1000;

    private VcConfig(Path configDir) {
        file = new SimpleConfig(configDir.resolve("vcmod.properties"),
                "VC Mod. relay_url empty = the community relay (wss://2b2tvc.fun). servers = where voice runs.");
        file.getString("enabled", "true");
        file.getString("relay_url", "");
        file.getString("servers", "2b2t.org, *.2b2t.org");
        file.getString("allow_insecure", "false");
        ShimConfig parsed;
        try {
            parsed = ShimConfig.fromProperties(file.properties());
        } catch (RuntimeException e) {
            parsed = ShimConfig.off("bad relay settings: " + e.getMessage());
        }
        relay = parsed;

        activation = parseEnum(Activation.class, file.getString("activation", "ptt"), Activation.PTT);
        vadThresholdDb = file.getDouble("voice_activation_db", -45.0, -90.0, 0.0);
        micGain = file.getDouble("mic_gain", 1.0, 0.0, 4.0);
        volume = file.getDouble("volume", 1.0, 0.0, 2.0);
        micDevice = file.getString("mic_device", "");
        speakerDevice = file.getString("speaker_device", "");
        muted = file.getBoolean("muted", false);
        disabled = file.getBoolean("disabled", false);
        hud = file.getBoolean("hud", true);
        hudCorner = parseEnum(HudCorner.class, file.getString("hud_corner", "top_left"), HudCorner.TOP_LEFT);
        font = parseEnum(FontChoice.class, file.getString("font", "arial"), FontChoice.ARIAL);
        directional = file.getBoolean("directional_audio", false);
        playerVolumes = parsePlayerVolumes(file.getString("player_volumes", ""));
        file.saveIfDirty();
    }

    public String relayProblem() {
        String problem = relay.problem();
        return problem == null ? null : problem.replace(ShimConfig.FILE_NAME, "vcmod.properties");
    }

    public static VcConfig load(Path configDir) {
        return new VcConfig(configDir);
    }

    public void setActivation(Activation value) {
        activation = value;
        save("activation", value.name().toLowerCase(Locale.ROOT));
    }

    public void setVadThresholdDb(double value) {
        vadThresholdDb = value;
        save("voice_activation_db", value);
    }

    public void setMicGain(double value) {
        micGain = value;
        save("mic_gain", value);
    }

    public void setVolume(double value) {
        volume = value;
        save("volume", value);
    }

    public void setMicDevice(String value) {
        micDevice = value;
        save("mic_device", value);
    }

    public void setSpeakerDevice(String value) {
        speakerDevice = value;
        save("speaker_device", value);
    }

    public void setMuted(boolean value) {
        muted = value;
        save("muted", value);
    }

    public void setDisabled(boolean value) {
        disabled = value;
        save("disabled", value);
    }

    public void setHud(boolean value) {
        hud = value;
        save("hud", value);
    }

    public void setHudCorner(HudCorner value) {
        hudCorner = value;
        save("hud_corner", value.name().toLowerCase(Locale.ROOT));
    }

    public void setDirectional(boolean value) {
        directional = value;
        save("directional_audio", value);
    }

    public float playerVolume(UUID player) {
        Float v = playerVolumes.get(player);
        return v == null ? 1f : v;
    }

    public int mutedPlayers() {
        return (int) playerVolumes.values().stream().filter(v -> v == 0f).count();
    }

    public synchronized void setPlayerVolume(UUID player, double volume) {
        Map<UUID, Float> next = new HashMap<>(playerVolumes);
        float v = (float) Math.max(0, Math.min(2, volume));
        if (v == 1f) {
            next.remove(player);
        } else if (next.size() < MAX_PLAYER_VOLUMES || next.containsKey(player)) {
            next.put(player, v);
        }
        playerVolumes = Map.copyOf(next);
        StringJoiner out = new StringJoiner(",");
        next.forEach((id, vol) -> out.add(id + ":" + Math.round(vol * 100)));
        save("player_volumes", out.toString());
    }

    static Map<UUID, Float> parsePlayerVolumes(String raw) {
        Map<UUID, Float> out = new HashMap<>();
        for (String entry : raw.split(",")) {
            String[] kv = entry.trim().split(":");
            if (kv.length != 2 || out.size() >= MAX_PLAYER_VOLUMES) {
                continue;
            }
            try {
                int percent = Integer.parseInt(kv[1].trim());
                out.put(UUID.fromString(kv[0].trim()), Math.max(0, Math.min(200, percent)) / 100f);
            } catch (IllegalArgumentException ignored) {
                // skip
            }
        }
        return Map.copyOf(out);
    }

    public void setFont(FontChoice value) {
        font = value;
        save("font", value.name().toLowerCase(Locale.ROOT));
    }

    private synchronized void save(String key, Object value) {
        file.set(key, value);
        file.saveIfDirty();
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> type, String raw, E fallback) {
        try {
            return Enum.valueOf(type, raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
