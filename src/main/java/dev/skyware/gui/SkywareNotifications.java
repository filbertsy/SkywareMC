package dev.skyware.gui;

import net.fabricmc.fabric.api.client.rendering.v1.HudLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.IdentifiedLayer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class SkywareNotifications {

    private static final long DURATION_MS = 2000L;
    private static final long ENTER_MS    = 230L;
    private static final long EXIT_MS     = 260L;

    private static final int BACKGROUND = 0xF20B111D;
    private static final int BORDER     = 0xFF56D9F5;
    private static final int TEXT       = 0xFFE8F0FA;
    private static final int MUTED      = 0xFF71849B;

    private static final int MAX_VISIBLE = 4;
    private static final Identifier LAYER_ID = Identifier.of("skyware", "notifications");

    private static final List<Notification> ACTIVE = new ArrayList<>();

    private SkywareNotifications() {}

    public static void initialize() {
        HudLayerRegistrationCallback.EVENT.register(layeredDrawer ->
                layeredDrawer.attachLayerAfter(
                        IdentifiedLayer.CHAT,
                        LAYER_ID,
                        (context, tickCounter) -> render(context)
                )
        );
    }

    public static void show(String message) {
        if (message == null || message.isEmpty()) return;
        ACTIVE.add(new Notification(message));
        while (ACTIVE.size() > MAX_VISIBLE) {
            ACTIVE.remove(0);
        }
    }

    private static float easeOut(float v) {
        float t = clamp01(v);
        return 1.0f - (float) Math.pow(1.0f - t, 3.0);
    }

    private static float easeIn(float v) {
        float t = clamp01(v);
        return t * t * t;
    }

    private static float clamp01(float v) {
        return v < 0.0f ? 0.0f : (v > 1.0f ? 1.0f : v);
    }

    private static Text mono(String s) {
        return Text.literal(s).setStyle(Style.EMPTY.withFont(Identifier.of("minecraft", "uniform")));
    }

    private static void render(DrawContext c) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) return;
        TextRenderer renderer = client.textRenderer;
        long now = System.currentTimeMillis();

        // expire
        Iterator<Notification> it = ACTIVE.iterator();
        while (it.hasNext()) {
            Notification n = it.next();
            if (n.firstRenderedAt >= 0L && now - n.firstRenderedAt >= DURATION_MS + EXIT_MS) {
                it.remove();
            }
        }

        int sw = c.getScaledWindowWidth();
        int sh = c.getScaledWindowHeight();
        int y = sh - 12;

        for (Notification n : ACTIVE) {
            if (n.firstRenderedAt < 0L) n.firstRenderedAt = now;
            long elapsed = now - n.firstRenderedAt;

            int w = Math.max(132, Math.min(218, renderer.getWidth(n.message) + 38));
            int h = 31;
            y -= h;

            int target = sw - w - 12;
            float enter = easeOut(elapsed / (float) ENTER_MS);
            float exit = elapsed <= DURATION_MS
                    ? 0.0f
                    : easeIn((elapsed - DURATION_MS) / (float) EXIT_MS);

            int x = target + (int) (24.0f * (1.0f - enter) + (w + 30.0f) * exit);

            c.fill(x, y, x + w, y + h, BACKGROUND);
            c.fill(x, y, x + 2, y + h, BORDER);
            c.fill(x + 2, y, x + w, y + 1, 0xFF26374A);

            c.drawText(renderer, mono("SKYWARE"), x + 8, y + 5, BORDER, false);

            String visibleMessage = renderer.trimToWidth(n.message, w - 16);
            c.drawText(renderer, visibleMessage, x + 8, y + 17, TEXT, false);

            int progressW = Math.max(0, (int) ((w - 4) * (1.0 - Math.min(1.0, elapsed / (double) DURATION_MS))));
            c.fill(x + 2, y + h - 2, x + 2 + progressW, y + h - 1, MUTED);

            y -= 7;
        }
    }

    private static final class Notification {
        private final String message;
        private long firstRenderedAt = -1L;

        private Notification(String message) {
            this.message = message;
        }
    }
}
