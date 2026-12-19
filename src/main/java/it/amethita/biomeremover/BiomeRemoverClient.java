package it.amethita.biomeremover;

import it.amethita.biomeremover.network.BiomeTimerPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

public final class BiomeRemoverClient implements ClientModInitializer {
    private static int secondsRemaining;
    private static String biomeName = "";
    private static int noticeSecondsRemaining;
    private static long lastSyncMillis;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(BiomeTimerPayload.TYPE, (payload, context) -> {
            secondsRemaining = Math.max(0, payload.secondsRemaining());
            biomeName = payload.biomeName();
            noticeSecondsRemaining = Math.max(0, payload.noticeSecondsRemaining());
            lastSyncMillis = Util.getMillis();
        });

        HudElementRegistry.attachElementBefore(
            VanillaHudElements.CHAT,
            Identifier.fromNamespaceAndPath(BiomeRemover.MOD_ID, "timer_hud"),
            BiomeRemoverClient::renderHud
        );
    }

    private static void renderHud(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker delta) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.gui.hud.isHidden()) {
            return;
        }

        long elapsed = lastSyncMillis == 0L ? 0L : Math.max(0L, Util.getMillis() - lastSyncMillis);
        int remaining = Math.max(0, secondsRemaining - (int) (elapsed / 1000L));
        int noticeRemaining = Math.max(0, noticeSecondsRemaining - (int) (elapsed / 1000L));

        String timerText = "Prossimo bioma: " + formatTime(remaining);
        int width = client.font.width(timerText);
        int boxWidth = width + 14;
        int boxHeight = 20;
        int margin = 8;
        int x;
        int y;
        String position = BiomeRemoverConfig.hudPosition;

        boolean right = position.endsWith("RIGHT");
        boolean bottom = position.startsWith("BOTTOM");
        x = right ? graphics.guiWidth() - boxWidth - margin : margin;
        y = bottom ? graphics.guiHeight() - boxHeight - margin : margin;

        graphics.fill(x, y, x + boxWidth, y + boxHeight, 0xB9000000);
        graphics.text(client.font, timerText, x + 7, y + 6, 0xFFFFFFFF, true);

        if (noticeRemaining > 0 && !biomeName.isBlank()) {
            String notice = "BIOMA IN ARRIVO: " + biomeName;
            int textWidth = client.font.width(notice);
            int noticeWidth = Math.min(graphics.guiWidth() - 24, textWidth + 32);
            int centerX = graphics.guiWidth() / 2;
            int centerY = graphics.guiHeight() / 2;
            int left = centerX - noticeWidth / 2;
            int top = centerY - 15;

            graphics.fill(left, top, left + noticeWidth, top + 30, 0xD9000000);
            graphics.centeredText(client.font, notice, centerX, centerY - 4, 0xFFFFFF55);
        }
    }

    private static String formatTime(int totalSeconds) {
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }
}
