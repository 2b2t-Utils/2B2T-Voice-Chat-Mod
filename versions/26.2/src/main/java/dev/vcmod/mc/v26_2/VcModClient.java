package dev.vcmod.mc.v26_2;

import com.mojang.blaze3d.platform.InputConstants;
import dev.vcmod.VcConfig;
import dev.vcmod.VoiceClient;
import dev.vcmod.ui.VcCommands;
import dev.vcmod.ui.VoiceHud;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public final class VcModClient implements ClientModInitializer {
    private KeyMapping pushToTalk;
    private KeyMapping whisper;
    private KeyMapping mute;
    private KeyMapping disable;

    @Override
    public void onInitializeClient() {
        FabricLoader loader = FabricLoader.getInstance();
        VcConfig config = VcConfig.load(loader.getConfigDir());
        String version = loader.getModContainer("vcmod").map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?");
        VoiceClient voice = new VoiceClient(config, new McBridge(), "vcmod/" + version);

        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("vcmod", "voice"));
        pushToTalk = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.vcmod.push_to_talk", InputConstants.KEY_V, category));
        whisper = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.vcmod.whisper", InputConstants.KEY_B, category));
        mute = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.vcmod.mute", InputConstants.KEY_M, category));
        disable = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.vcmod.disable", InputConstants.KEY_N, category));

        VoiceHud hud = new VoiceHud(voice);
        McCanvas canvas = new McCanvas();
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("vcmod", "voice"),
                (graphics, tickCounter) -> canvas.frame(graphics, () -> hud.render(canvas)));

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(
                VcCommands.build(voice, (source, text, error) -> source.sendFeedback(McBridge.line(text, error)))));

        ClientPlayConnectionEvents.INIT.register((handler, client) -> voice.onSessionStart());
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> voice.onJoin());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> voice.onDisconnect());
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> voice.shutdown());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            voice.setPushToTalk(pushToTalk.isDown());
            voice.setWhisperKey(whisper.isDown());
            while (mute.consumeClick()) {
                voice.toggleMute();
            }
            while (disable.consumeClick()) {
                voice.toggleDisabled();
            }
            voice.onTick();
        });
    }
}
