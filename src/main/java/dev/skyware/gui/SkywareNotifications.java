package dev.skyware.gui;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.font.TextRenderer;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class SkywareNotifications {
    private static final long DURATION_MS = 5000L;
    private static final long ENTER_MS = 260L;
    private static final long EXIT_MS = 350L;
    private static final int BACKGROUND = 0xF2071B30;
    private static final int BORDER = 0xFF43DFFF;
    private static final int TEXT = 0xFFEAF7FF;
    private static final int MUTED = 0xFF91AFC2;
    private static final List<Notification> ACTIVE = new ArrayList<>();

    private SkywareNotifications() {}

    public static void initialize() {
        HudRenderCallback.EVENT.register((context, tickCounter) -> render(context));
    }

    public static void show(String message) {
        ACTIVE.add(new Notification(message));
        while (ACTIVE.size() > 4) {
            ACTIVE.remove(0);
        }
    }

    private static void render(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        TextRenderer renderer = client.textRenderer;
        long now = System.currentTimeMillis();

        Iterator<Notification> iterator = ACTIVE.iterator();
        while (iterator.hasNext()) {
            Notification notification = iterator.next();
            if (notification.firstRenderedAt != -1L && now - notification.firstRenderedAt >= DURATION_MS + EXIT_MS) {
                iterator.remove();
            }
        }

        int y = 12;
        for (Notification notification : ACTIVE) {
            if (notification.firstRenderedAt == -1L) {
                notification.firstRenderedAt = now;
            }
            int messageWidth = renderer.getWidth(notification.message);
            int panelWidth = Math.max(158, Math.min(280, messageWidth + 24));
            int panelHeight = 39;
            long elapsed = now - notification.firstRenderedAt;
            float enter = Math.min(1.0F, elapsed / (float) ENTER_MS);
            enter = 1.0F - (float) Math.pow(1.0F - enter, 3.0);
            float exit = elapsed > DURATION_MS ? Math.max(0.0F, 1.0F - (elapsed - DURATION_MS) / (float) EXIT_MS) : 1.0F;
            int alpha = (int) (255.0F * enter * exit);
            int targetX = context.getScaledWindowWidth() - panelWidth - 12;
            int x = targetX + (int) ((1.0F - enter) * 30.0F);

            context.fill(x, y, x + panelWidth, y + panelHeight, withAlpha(BACKGROUND, alpha));
            context.fill(x, y, x + 2, y + panelHeight, withAlpha(BORDER, alpha));
            context.fill(x + 2, y, x + panelWidth, y + 2, withAlpha(BORDER, alpha));

            context.drawTextWithShadow(renderer, "SKYWARE", x + 10, y + 7, withAlpha(BORDER, alpha));
            context.drawTextWithShadow(renderer, notification.message, x + 10, y + 21, withAlpha(TEXT, alpha));

            int progressWidth = Math.max(0, (int) ((panelWidth - 4) * (1.0 - Math.min(1.0, (double) elapsed / DURATION_MS))));
            context.fill(x + 2, y + panelHeight - 2, x + 2 + progressWidth, y + panelHeight - 1, withAlpha(MUTED, alpha));
            y += panelHeight + 7;
        }
    }

    private static int withAlpha(int color, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0x00FFFFFF);
    }

    private static final class Notification {
        private final String message;
        private long firstRenderedAt = -1L;

        private Notification(String message) {
            this.message = message;
        }
    }
}
