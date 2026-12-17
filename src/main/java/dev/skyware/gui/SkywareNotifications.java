package dev.skyware.gui;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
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
    private static final long ENTER_MS = 230L;
    private static final long EXIT_MS = 260L;
    private static final int BACKGROUND = 0xF20B111D;
    private static final int BORDER = 0xFF56D9F5;
    private static final int TEXT = 0xFFE8F0FA;
    private static final int MUTED = 0xFF71849B;
    private static final List<Notification> ACTIVE = new ArrayList<>();

    private SkywareNotifications() {}

    public static void initialize() {
        HudRenderCallback.EVENT.register((context, tickCounter) -> render(context));
    }

    public static void show(String message) {
        ACTIVE.add(new Notification(message));
        while (ACTIVE.size() > 4) ACTIVE.remove(0);
    }

    private static float easeOut(float value) {
        float t = Math.max(0.0F, Math.min(1.0F, value));
        return 1.0F - (float) Math.pow(1.0F - t, 3.0);
    }

    private static float easeIn(float value) {
        float t = Math.max(0.0F, Math.min(1.0F, value));
        return t * t * t;
    }

    private static Text mono(String value) {
        return Text.literal(value).setStyle(Style.EMPTY.withFont(Identifier.of("minecraft", "uniform")));
    }

    private static void render(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        TextRenderer renderer = client.textRenderer;
        long now = System.currentTimeMillis();

        Iterator<Notification> iterator = ACTIVE.iterator();
        while (iterator.hasNext()) {
            Notification notification = iterator.next();
            if (notification.firstRenderedAt >= 0L
                    && now - notification.firstRenderedAt >= DURATION_MS + EXIT_MS) {
                iterator.remove();
            }
        }

        int screenWidth = context.getScaledWindowWidth();
        int screenHeight = context.getScaledWindowHeight();
        int y = screenHeight - 12;

        for (Notification notification : ACTIVE) {
            if (notification.firstRenderedAt < 0L) notification.firstRenderedAt = now;
            long elapsed = now - notification.firstRenderedAt;

            int panelWidth = Math.max(132, Math.min(218, renderer.getWidth(notification.message) + 38));
            int panelHeight = 31;
            y -= panelHeight;
            int targetX = screenWidth - panelWidth - 12;

            float enter = easeOut(elapsed / (float) ENTER_MS);
            float exit = elapsed <= DURATION_MS ? 0.0F : easeIn((elapsed - DURATION_MS) / (float) EXIT_MS);
            int x = targetX + (int) (24.0F * (1.0F - enter) + (panelWidth + 30.0F) * exit);

            // Solid panels swipe in and out; they do not fade.
            context.fill(x, y, x + panelWidth, y + panelHeight, BACKGROUND);
            context.fill(x, y, x + 2, y + panelHeight, BORDER);
            context.fill(x + 2, y, x + panelWidth, y + 1, 0xFF26374A);
            context.drawText(renderer, mono("SKYWARE"), x + 8, y + 5, BORDER, false);
            context.drawText(renderer, notification.message, x + 8, y + 17, TEXT, false);

            int progressWidth = Math.max(0, (int) ((panelWidth - 4) *
                    (1.0 - Math.min(1.0, elapsed / (double) DURATION_MS))));
            context.fill(x + 2, y + panelHeight - 2, x + 2 + progressWidth, y + panelHeight - 1, MUTED);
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
