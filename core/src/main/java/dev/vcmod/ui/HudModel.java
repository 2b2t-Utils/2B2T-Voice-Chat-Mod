package dev.vcmod.ui;

import dev.vcmod.VcConfig;
import dev.vcmod.VoiceClient;
import dev.vcmod.audio.Playback;

import java.util.List;
import java.util.UUID;

public interface HudModel {
    VcConfig config();

    VoiceClient.Status status();

    boolean transmitting();

    boolean whispering();

    String problem();

    List<Playback.Talker> talking();

    String nameOf(UUID id);
}
