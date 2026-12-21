package dev.vcmod.ui;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import dev.vcmod.VcConfig;
import dev.vcmod.VoiceClient;
import dev.vcmod.audio.AudioDevices;

import java.security.SecureRandom;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

public final class VcCommands {
    public interface Feedback<S> {
        void send(S source, String text, boolean error);
    }

    static final long CONFIRM_MS = 60_000;
    private static final SecureRandom RANDOM = new SecureRandom();

    record Pending(String code, long expiresAt, String what, Runnable apply) {
    }

    private VcCommands() {
    }

    public static <S> LiteralArgumentBuilder<S> build(VoiceClient voice, Feedback<S> out) {
        VcConfig config = voice.config();
        LiteralArgumentBuilder<S> root = LiteralArgumentBuilder.<S>literal("vc")
                .executes(ctx -> status(voice, line(ctx, out)));
        root.then(LiteralArgumentBuilder.<S>literal("status").executes(ctx -> status(voice, line(ctx, out))));
        AtomicReference<Pending> pending = new AtomicReference<>();

        root.then(LiteralArgumentBuilder.<S>literal("confirm")
                .then(RequiredArgumentBuilder.<S, String>argument("code", StringArgumentType.word()).executes(ctx -> {
                    Pending p = pending.getAndSet(null);
                    String code = StringArgumentType.getString(ctx, "code");
                    if (p == null || System.currentTimeMillis() > p.expiresAt() || !p.code().equals(code)) {
                        return error(ctx, out, "no change waiting for that code (codes are single use and expire after a minute)");
                    }
                    p.apply().run();
                    return ok(ctx, out, p.what());
                })));

        root.then(LiteralArgumentBuilder.<S>literal("mode")
                .then(LiteralArgumentBuilder.<S>literal("ptt").executes(ctx -> {
                    config.setActivation(VcConfig.Activation.PTT);
                    return ok(ctx, out, "push to talk");
                }))
                .then(LiteralArgumentBuilder.<S>literal("voice").executes(ctx -> ask(ctx, out, pending,
                        "voice activation: your mic transmits whenever it hears you (threshold "
                                + Math.round(config.vadThresholdDb) + " dB)",
                        () -> config.setActivation(VcConfig.Activation.VOICE)))));

        root.then(LiteralArgumentBuilder.<S>literal("threshold")
                .then(RequiredArgumentBuilder.<S, Integer>argument("db", IntegerArgumentType.integer(-90, 0)).executes(ctx -> {
                    int db = IntegerArgumentType.getInteger(ctx, "db");
                    if (db < config.vadThresholdDb) {
                        return ask(ctx, out, pending, "voice activation threshold " + db + " dB (the mic opens on quieter sound)",
                                () -> config.setVadThresholdDb(db));
                    }
                    config.setVadThresholdDb(db);
                    return ok(ctx, out, "voice activation threshold " + db + " dB");
                })));

        root.then(LiteralArgumentBuilder.<S>literal("micgain")
                .then(RequiredArgumentBuilder.<S, Integer>argument("percent", IntegerArgumentType.integer(0, 400)).executes(ctx -> {
                    int pct = IntegerArgumentType.getInteger(ctx, "percent");
                    if (pct / 100.0 > config.micGain) {
                        return ask(ctx, out, pending, "mic gain " + pct + "% (picks up quieter sound)",
                                () -> config.setMicGain(pct / 100.0));
                    }
                    config.setMicGain(pct / 100.0);
                    return ok(ctx, out, "mic gain " + pct + "%");
                })));

        root.then(LiteralArgumentBuilder.<S>literal("volume")
                .then(RequiredArgumentBuilder.<S, Integer>argument("percent", IntegerArgumentType.integer(0, 200)).executes(ctx -> {
                    int pct = IntegerArgumentType.getInteger(ctx, "percent");
                    config.setVolume(pct / 100.0);
                    return ok(ctx, out, "voice volume " + pct + "%");
                })));

        root.then(LiteralArgumentBuilder.<S>literal("mics").executes(ctx -> list(ctx, out, "microphones", AudioDevices.microphones(), config.micDevice)));
        root.then(LiteralArgumentBuilder.<S>literal("mic")
                .then(LiteralArgumentBuilder.<S>literal("default").executes(ctx -> {
                    config.setMicDevice("");
                    voice.restartAudio();
                    return ok(ctx, out, "microphone: system default");
                }))
                .then(RequiredArgumentBuilder.<S, Integer>argument("n", IntegerArgumentType.integer(1)).executes(ctx -> {
                    List<String> mics = AudioDevices.microphones();
                    int n = IntegerArgumentType.getInteger(ctx, "n");
                    if (n > mics.size()) {
                        return error(ctx, out, "no microphone #" + n + ", see /vc mics");
                    }
                    String device = mics.get(n - 1);
                    return ask(ctx, out, pending, "microphone: " + device, () -> {
                        config.setMicDevice(device);
                        voice.restartAudio();
                    });
                })));

        root.then(LiteralArgumentBuilder.<S>literal("speakers").executes(ctx -> list(ctx, out, "speakers", AudioDevices.speakers(), config.speakerDevice)));
        root.then(LiteralArgumentBuilder.<S>literal("speaker")
                .then(LiteralArgumentBuilder.<S>literal("default").executes(ctx -> {
                    config.setSpeakerDevice("");
                    voice.restartAudio();
                    return ok(ctx, out, "speaker: system default");
                }))
                .then(RequiredArgumentBuilder.<S, Integer>argument("n", IntegerArgumentType.integer(1)).executes(ctx -> {
                    List<String> speakers = AudioDevices.speakers();
                    int n = IntegerArgumentType.getInteger(ctx, "n");
                    if (n > speakers.size()) {
                        return error(ctx, out, "no speaker #" + n + ", see /vc speakers");
                    }
                    config.setSpeakerDevice(speakers.get(n - 1));
                    voice.restartAudio();
                    return ok(ctx, out, "speaker: " + speakers.get(n - 1));
                })));

        LiteralArgumentBuilder<S> hud = LiteralArgumentBuilder.<S>literal("hud");
        hud.then(LiteralArgumentBuilder.<S>literal("on").executes(ctx -> {
            config.setHud(true);
            return ok(ctx, out, "hud on");
        }));
        hud.then(LiteralArgumentBuilder.<S>literal("off").executes(ctx -> {
            config.setHud(false);
            return ok(ctx, out, "hud off");
        }));
        for (VcConfig.HudCorner corner : VcConfig.HudCorner.values()) {
            String name = corner.name().toLowerCase(Locale.ROOT);
            hud.then(LiteralArgumentBuilder.<S>literal(name).executes(ctx -> {
                config.setHudCorner(corner);
                config.setHud(true);
                return ok(ctx, out, "hud: " + name.replace('_', ' '));
            }));
        }
        root.then(hud);

        root.then(LiteralArgumentBuilder.<S>literal("font")
                .then(LiteralArgumentBuilder.<S>literal("arial").executes(ctx -> {
                    config.setFont(VcConfig.FontChoice.ARIAL);
                    return ok(ctx, out, "font: Arial (from your system fonts)");
                }))
                .then(LiteralArgumentBuilder.<S>literal("vanilla").executes(ctx -> {
                    config.setFont(VcConfig.FontChoice.VANILLA);
                    return ok(ctx, out, "font: vanilla");
                })));

        root.then(LiteralArgumentBuilder.<S>literal("directional")
                .then(LiteralArgumentBuilder.<S>literal("on").executes(ctx -> {
                    config.setDirectional(true);
                    return ok(ctx, out, "directional audio on: voices are panned left/right");
                }))
                .then(LiteralArgumentBuilder.<S>literal("off").executes(ctx -> {
                    config.setDirectional(false);
                    return ok(ctx, out, "mono audio: voices only get quieter with distance");
                })));

        root.then(LiteralArgumentBuilder.<S>literal("mute")
                .then(RequiredArgumentBuilder.<S, String>argument("player", StringArgumentType.word()).executes(ctx ->
                        playerVolume(ctx, out, voice, StringArgumentType.getString(ctx, "player"), 0))));
        root.then(LiteralArgumentBuilder.<S>literal("unmute")
                .then(RequiredArgumentBuilder.<S, String>argument("player", StringArgumentType.word()).executes(ctx ->
                        playerVolume(ctx, out, voice, StringArgumentType.getString(ctx, "player"), 100))));
        root.then(LiteralArgumentBuilder.<S>literal("playervolume")
                .then(RequiredArgumentBuilder.<S, String>argument("player", StringArgumentType.word())
                        .then(RequiredArgumentBuilder.<S, Integer>argument("percent", IntegerArgumentType.integer(0, 200)).executes(ctx ->
                                playerVolume(ctx, out, voice, StringArgumentType.getString(ctx, "player"),
                                        IntegerArgumentType.getInteger(ctx, "percent"))))));

        root.then(LiteralArgumentBuilder.<S>literal("debug").executes(ctx -> {
            voice.debug();
            return 1;
        }));

        root.then(LiteralArgumentBuilder.<S>literal("reconnect").executes(ctx -> {
            voice.reconnect();
            return ok(ctx, out, "reconnecting voice");
        }));
        return root;
    }

    private static <S> int ask(CommandContext<S> ctx, Feedback<S> out, AtomicReference<Pending> pending, String what, Runnable apply) {
        String code = String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
        pending.set(new Pending(code, System.currentTimeMillis() + CONFIRM_MS, what, apply));
        out.send(ctx.getSource(), "this opens your microphone more: " + what, false);
        out.send(ctx.getSource(), "to go ahead, type /vc confirm " + code + " within a minute", false);
        return 1;
    }

    private static <S> int playerVolume(CommandContext<S> ctx, Feedback<S> out, VoiceClient voice, String name, int percent) {
        UUID id = voice.findPlayer(name);
        if (id == null) {
            return error(ctx, out, "no player called " + name + " nearby");
        }
        voice.config().setPlayerVolume(id, percent / 100.0);
        String shown = voice.nameOf(id);
        return ok(ctx, out, percent == 0 ? shown + " muted" : percent == 100 ? shown + " at normal volume"
                : shown + " at " + percent + "%");
    }

    private static <S> Consumer<String> line(CommandContext<S> ctx, Feedback<S> out) {
        return text -> out.send(ctx.getSource(), text, false);
    }

    private static <S> int ok(CommandContext<S> ctx, Feedback<S> out, String text) {
        out.send(ctx.getSource(), text, false);
        return 1;
    }

    private static <S> int error(CommandContext<S> ctx, Feedback<S> out, String text) {
        out.send(ctx.getSource(), text, true);
        return 0;
    }

    private static <S> int list(CommandContext<S> ctx, Feedback<S> out, String what, List<String> names, String current) {
        if (names.isEmpty()) {
            return error(ctx, out, "no " + what + " found");
        }
        out.send(ctx.getSource(), what + " (use the number):", false);
        for (int i = 0; i < names.size(); i++) {
            String mark = names.get(i).equals(current) ? "  <- selected" : "";
            out.send(ctx.getSource(), "  " + (i + 1) + ". " + names.get(i) + mark, false);
        }
        return 1;
    }

    private static int status(VoiceClient voice, Consumer<String> out) {
        VcConfig config = voice.config();
        out.accept("relay " + voice.relayHost() + ": " + voice.status().name().toLowerCase(Locale.ROOT).replace('_', ' ')
                + (voice.status() == VoiceClient.Status.CONNECTED ? " (" + voice.voiceServer() + ")" : ""));
        out.accept("audio " + (config.directional ? "directional" : "mono"));
        out.accept("mode " + (config.activation == VcConfig.Activation.PTT ? "push to talk" : "voice activation, " + Math.round(config.vadThresholdDb) + " dB")
                + (config.muted ? ", muted" : "") + (config.disabled ? ", disabled" : ""));
        if (voice.micRunning()) {
            out.accept("mic level " + Math.round(voice.micLevelDb()) + " dB, gain " + Math.round(config.micGain * 100) + "%, volume "
                    + Math.round(config.volume * 100) + "%");
        }
        int muted = config.mutedPlayers();
        if (muted > 0) {
            out.accept(muted + " player" + (muted == 1 ? "" : "s") + " muted (/vc unmute <player>)");
        }
        out.accept("mic: " + (config.micDevice.isEmpty() ? "default" : config.micDevice)
                + "  speaker: " + (config.speakerDevice.isEmpty() ? "default" : config.speakerDevice));
        String problem = voice.problem();
        if (problem != null) {
            out.accept("problem: " + problem);
        }
        return 1;
    }
}
