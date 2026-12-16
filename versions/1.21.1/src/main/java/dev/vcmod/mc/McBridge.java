package dev.vcmod.mc;

import dev.vcmod.GameBridge;
import dev.vcmod.audio.ListenerPose;
import dev.vcmod.ui.VcTheme;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.phys.Vec3;
import vcrelay.codec.ControlPayload;
import vcrelay.shim.SafeText;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

final class McBridge implements GameBridge {
    private final Minecraft mc = Minecraft.getInstance();

    @Override
    public String currentServerHost() {
        ServerData server = mc.getCurrentServer();
        return server == null ? null : server.ip;
    }

    @Override
    public void joinServer(String serverId) throws Exception {
        User user = mc.getUser();
        mc.getMinecraftSessionService().joinServer(user.getProfileId(), user.getAccessToken(), serverId);
    }

    @Override
    public String username() {
        return mc.getUser().getName();
    }

    @Override
    public List<ControlPayload.Seen> visiblePlayers(int cap) {
        LocalPlayer self = mc.player;
        ClientLevel level = mc.level;
        if (self == null || level == null) {
            return null;
        }
        List<ControlPayload.Seen> seen = new ArrayList<>();
        for (AbstractClientPlayer other : level.players()) {
            if (other == self) {
                continue;
            }
            float distance = self.distanceTo(other);
            if (Float.isFinite(distance)) {
                seen.add(new ControlPayload.Seen(other.getUUID(), distance));
            }
        }
        seen.sort(Comparator.comparingDouble(ControlPayload.Seen::distance));
        return seen.size() > cap ? List.copyOf(seen.subList(0, cap)) : seen;
    }

    @Override
    public ListenerPose listenerPose() {
        ClientLevel level = mc.level;
        Camera camera = mc.gameRenderer.getMainCamera();
        if (level == null || camera == null || !camera.isInitialized()) {
            return null;
        }
        Map<UUID, double[]> heads = new HashMap<>();
        for (AbstractClientPlayer p : level.players()) {
            heads.put(p.getUUID(), new double[]{p.getX(), p.getEyeY(), p.getZ()});
        }
        Vec3 pos = camera.getPosition();
        return new ListenerPose(pos.x, pos.y, pos.z, camera.getYRot(), heads);
    }

    @Override
    public String playerName(UUID id) {
        ClientPacketListener connection = mc.getConnection();
        PlayerInfo info = connection == null ? null : connection.getPlayerInfo(id);
        return info == null ? null : info.getProfile().getName();
    }

    @Override
    public void chat(String text, boolean error) {
        mc.execute(() -> {
            if (mc.player != null) {
                mc.player.displayClientMessage(line(text, error), false);
            }
        });
    }

    @Override
    public void actionBar(String text) {
        mc.execute(() -> {
            if (mc.player != null) {
                mc.player.displayClientMessage(line(text, false), true);
            }
        });
    }

    static MutableComponent line(String text, boolean error) {
        return Component.empty()
                .append(Component.literal("[").withColor(VcTheme.RGB_WHITE))
                .append(Component.literal("VC").withColor(VcTheme.RGB_ACCENT))
                .append(Component.literal("] ").withColor(VcTheme.RGB_WHITE))
                .append(Component.literal(SafeText.forChat(text)).withColor(error ? VcTheme.RGB_ERROR : VcTheme.RGB_TEXT));
    }
}
