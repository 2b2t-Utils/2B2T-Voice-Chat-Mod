package dev.vcmod.ui;

import dev.vcmod.VcConfig;
import dev.vcmod.VcLog;
import dev.vcmod.VoiceClient;
import dev.vcmod.audio.Playback;

import java.util.ArrayList;
import java.util.List;

public final class VoiceHud {
    private static final int MAX_ROWS = 8;

    private record Row(String icon, String name, String detail, int accent, boolean active) {
    }

    private final HudModel voice;
    private final VcConfig config;
    private final UiText text;
    private IconAtlas icons;
    private int iconScale;
    private boolean iconsFailed;

    public VoiceHud(HudModel voice) {
        this.voice = voice;
        this.config = voice.config();
        this.text = new UiText(config);
    }

    public void render(Canvas c) {
        if (!config.hud) {
            return;
        }
        VoiceClient.Status status = voice.status();
        if (status == VoiceClient.Status.OFF) {
            return;
        }
        text.begin(c);
        prepareIcons(c);
        int gs = c.guiScale();

        String chip;
        int chipColor;
        String headerIcon = null;
        String problem = voice.problem();
        switch (status) {
            case CONNECTING -> {
                chip = "connecting";
                chipColor = VcTheme.TEXT_COUNT;
                headerIcon = "disconnected";
            }
            case JOINING_VOICE -> {
                chip = "joining";
                chipColor = VcTheme.YELLOW;
                headerIcon = "disconnected";
            }
            case OFFLINE -> {
                chip = "offline";
                chipColor = VcTheme.RED;
                headerIcon = "disconnected";
            }
            default -> {
                if (config.disabled) {
                    chip = "off";
                    chipColor = VcTheme.ORANGE;
                    headerIcon = "disabled";
                } else if (config.muted) {
                    chip = "muted";
                    chipColor = VcTheme.RED;
                    headerIcon = "muted";
                } else if (problem != null && problem.startsWith("no microphone")) {
                    chip = "no mic";
                    chipColor = VcTheme.RED;
                    headerIcon = "muted";
                } else {
                    chip = config.activation == VcConfig.Activation.PTT ? "ptt" : "voice";
                    chipColor = VcTheme.GREEN;
                }
            }
        }

        List<Row> rows = new ArrayList<>();
        if (voice.transmitting()) {
            boolean whisper = voice.whispering();
            rows.add(new Row(whisper ? "whispering" : "talking", "You", whisper ? "whisper" : null,
                    whisper ? VcTheme.PURPLE : VcTheme.ICON_PURPLE, true));
        }
        List<Playback.Talker> talking = voice.talking();
        for (Playback.Talker talker : talking) {
            if (rows.size() >= MAX_ROWS) {
                rows.add(new Row(null, "+" + (talking.size() - MAX_ROWS + 1) + " more", null, VcTheme.GRAY, false));
                break;
            }
            rows.add(new Row(talker.whisper() ? "speaker_whisper" : "speaker", voice.nameOf(talker.id()),
                    talker.whisper() ? "whisper" : null, talker.whisper() ? VcTheme.PURPLE : VcTheme.BLUE, false));
        }

        int inset = VcTheme.TEXT_INSET * gs;
        int iconSize = VcTheme.ICON_SIZE * gs;
        int lineH = text.lineHeight(c);
        int chipPad = 3 * gs;
        int chipW = text.width(c, chip) + chipPad * 2;
        int titleX = 3 * gs + iconSize + 3 * gs;
        int width = titleX + text.width(c, "Voice") + 8 * gs + chipW + 3 * gs;
        for (Row row : rows) {
            int detail = row.detail == null ? 0 : text.width(c, row.detail) + 6 * gs;
            width = Math.max(width, inset + iconSize + 4 * gs + text.width(c, row.name) + detail + inset);
        }
        width = Math.max(width, VcTheme.MIN_PANEL_WIDTH * gs);
        int headerH = Math.max(VcTheme.HEADER_HEIGHT * gs, iconSize + 3 * gs);
        int rowH = Math.max(VcTheme.ROW_HEIGHT * gs, iconSize + 2 * gs);
        int height = headerH + (rows.isEmpty() ? 0 : VcTheme.BODY_PAD * gs + rows.size() * rowH + VcTheme.BODY_PAD * gs);

        int margin = VcTheme.SCREEN_MARGIN * gs;
        int x = switch (config.hudCorner) {
            case TOP_LEFT, BOTTOM_LEFT -> margin;
            case TOP_RIGHT, BOTTOM_RIGHT -> c.widthPx() - margin - width;
        };
        int y = switch (config.hudCorner) {
            case TOP_LEFT, TOP_RIGHT -> margin;
            case BOTTOM_LEFT, BOTTOM_RIGHT -> c.heightPx() - margin - height;
        };

        Shapes.panel(c, x, y, x + width, y + height);

        int midHeader = y + headerH / 2;
        int iconX = x + 3 * gs;
        boolean drewIcon = headerIcon != null && drawIcon(c, headerIcon, iconX, midHeader - iconSize / 2);
        if (!drewIcon) {
            Shapes.dot(c, iconX + iconSize / 2, midHeader, Math.max(2, Math.round(1.5f * gs)), chipColor);
        }
        text.draw(c, "Voice", x + titleX, midHeader - lineH / 2, VcTheme.TEXT_HEADER);

        int chipRight = x + width - 3 * gs;
        int chipLeft = chipRight - chipW;
        int chipH = Math.max(9 * gs, lineH + gs);
        Shapes.roundRect(c, chipLeft, midHeader - chipH / 2, chipRight, midHeader + chipH / 2,
                Math.round(VcTheme.CHIP_RADIUS * gs), VcTheme.CHIP_BG);
        text.draw(c, chip, chipLeft + chipPad, midHeader - lineH / 2, chipColor);

        if (rows.isEmpty()) {
            return;
        }
        Shapes.hairline(c, x + 1, x + width - 1, y + headerH - 1, VcTheme.HEADER_LINE);

        int rowY = y + headerH + VcTheme.BODY_PAD * gs;
        for (Row row : rows) {
            int mid = rowY + rowH / 2;
            if (row.active) {
                Shapes.activeRow(c, x, rowY, x + width, rowY + rowH, row.accent);
            }
            int ix = x + inset;
            if (row.icon == null || !drawIcon(c, row.icon, ix, mid - iconSize / 2)) {
                Shapes.dot(c, ix + iconSize / 2, mid, Math.max(2, gs * 3 / 2), row.accent);
            }
            text.draw(c, row.name, ix + iconSize + 4 * gs, mid - lineH / 2, row.icon == null ? VcTheme.TEXT_OFF : VcTheme.TEXT_ON);
            if (row.detail != null) {
                int dw = text.width(c, row.detail);
                text.draw(c, row.detail, x + width - inset - dw, mid - lineH / 2, VcTheme.TEXT_VALUE);
            }
            rowY += rowH;
        }
    }

    private void prepareIcons(Canvas c) {
        if (iconsFailed) {
            return;
        }
        int scale = c.guiScale();
        if (icons == null || iconScale != scale) {
            try {
                icons = IconAtlas.build(VcTheme.ICON_SIZE * scale);
                iconScale = scale;
            } catch (RuntimeException | LinkageError e) {
                VcLog.LOG.warn("Could not build the HUD icons, using dots", e);
                iconsFailed = true;
                icons = null;
                return;
            }
        }
        if (!c.prepareAtlas(icons)) {
            iconsFailed = true;
            icons = null;
        }
    }

    private boolean drawIcon(Canvas c, String name, int x, int y) {
        IconAtlas.Icon icon = icons == null ? null : icons.icon(name);
        if (icon == null) {
            return false;
        }
        c.blitAtlas(icons, x, y, icon.u(), icon.v(), icon.size(), icon.size(), 0xFFFFFFFF);
        return true;
    }
}
