package dev.vcmod;

import dev.vcmod.audio.ListenerPose;
import vcrelay.codec.ControlPayload;
import vcrelay.shim.ProfileKeys;

import java.util.List;
import java.util.UUID;

public interface GameBridge {
    String currentServerHost();

    void joinServer(String serverId) throws Exception;

    String username();

    List<ControlPayload.Seen> visiblePlayers(int cap);

    ListenerPose listenerPose();

    String playerName(UUID id);

    void chat(String text, boolean error);

    void actionBar(String text);

    ProfileKeys profileKeys();
}
