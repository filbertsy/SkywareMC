package dev.skyware.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SkywareClickGui extends Screen {
    private static final int BACKDROP = 0xFF050A12;
    private static final int WINDOW = 0xFF0B111D;
    private static final int SIDEBAR = 0xFF090F19;
    private static final int SURFACE = 0xFF111B2A;
    private static final int SURFACE_HOVER = 0xFF17263A;
    private static final int BORDER = 0xFF202E40;
    private static final int CYAN = 0xFF56D9F5;
    private static final int WHITE = 0xFFE8F0FA;
    private static final int MUTED = 0xFF7F91A8;
    private static final long OPEN_MS = 240L;
    private static final long CLOSE_MS = 190L;

    private final List<String> categories = List.of("Combat", "Movement", "Player", "Visuals", "World");
    private final Map<String, List<String>> modules = new LinkedHashMap<>();
    private final Map<String, Boolean> enabled = new LinkedHashMap<>();
    private String selectedCategory = "Combat";
    private long openedAt = System.currentTimeMillis();
    private long categoryChangedAt = openedAt;
    private long closingAt = -1L;

    public SkywareClickGui() {
        super(Text.literal("Skyware"));
        modules.put("Combat", List.of("Targeting Demo", "Aim Lab Overlay", "Click Test"));
        modules.put("Movement", List.of("Movement HUD", "Sprint Status"));
        modules.put("Player", List.of("Coordinates", "Session Info"));
        modules.put("Visuals", List.of("Crosshair", "Keystrokes", "FPS Display"));
        modules.put("World", List.of("World Information", "Time Display"));
        modules.values().forEach(items -> items.forEach(name -> enabled.put(name, false)));
    }

    private static float easeOut(float value) {
        float t = Math.max(0.0F, Math.min(1.0F, value));
        return 1.0F - (float) Math.pow(1.0F - t, 3.0);
    }

    private static Text mono(String value) {
        return Text.literal(value).setStyle(Style.EMPTY.withFont(Identifier.of("minecraft", "uniform")));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        float openProgress = easeOut((now - openedAt) / (float) OPEN_MS);
        float closeProgress = closingAt < 0L ? 0.0F : Math.min(1.0F, (now - closingAt) / (float) CLOSE_MS);
        float visibility = closingAt < 0L ? openProgress : 1.0F - easeOut(closeProgress);

        int cx = width / 2;
        int cy = height / 2;
        int panelWidth = Math.min(472, width - 32);
        int panelHeight = Math.min(292, height - 32);
        int left = cx - panelWidth / 2;
        int top = cy - panelHeight / 2;
        int right = left + panelWidth;
        int bottom = top + panelHeight;

        // Keep the backdrop fully opaque so the world and any background blur are hidden.
        context.fill(0, 0, width, height, BACKDROP);

        float scale = 0.965F + 0.035F * visibility;
        context.getMatrices().push();
        context.getMatrices().translate(cx, cy, 0.0F);
        context.getMatrices().scale(scale, scale, 1.0F);
        context.getMatrices().translate(-cx, -cy, 0.0F);

        context.fill(left, top, right, bottom, WINDOW);
        context.fill(left, top, right, top + 1, BORDER);
        context.fill(left, top, left + 1, bottom, BORDER);
        context.fill(right - 1, top, right, bottom, BORDER);
        context.fill(left, bottom - 1, right, bottom, BORDER);

        int sideWidth = 116;
        context.fill(left + 1, top + 1, left + sideWidth, bottom - 1, SIDEBAR);
        context.fill(left + sideWidth, top + 1, left + sideWidth + 1, bottom - 1, BORDER);

        // Brand block
        context.fill(left + 13, top + 15, left + 16, top + 34, CYAN);
        context.drawText(textRenderer, "skyware", left + 23, top + 14, WHITE, false);
        context.drawText(textRenderer, mono("CLIENT  /  0.1.0"), left + 23, top + 28, MUTED, false);
        context.fill(left + 12, top + 48, left + sideWidth - 12, top + 49, BORDER);

        // Category navigation
        int navY = top + 62;
        for (String category : categories) {
            boolean selected = category.equals(selectedCategory);
            boolean hovered = mouseX >= left + 10 && mouseX <= left + sideWidth - 10
                    && mouseY >= navY - 4 && mouseY <= navY + 20;
            if (selected) {
                context.fill(left + 10, navY - 4, left + sideWidth - 10, navY + 20, SURFACE_HOVER);
                context.fill(left + 10, navY - 4, left + 12, navY + 20, CYAN);
            } else if (hovered) {
                context.fill(left + 10, navY - 4, left + sideWidth - 10, navY + 20, SURFACE);
            }
            context.drawText(textRenderer, category, left + 20, navY + 3, selected ? CYAN : (hovered ? WHITE : MUTED), false);
            navY += 29;
        }

        context.fill(left + 12, bottom - 34, left + sideWidth - 12, bottom - 33, BORDER);
        context.drawText(textRenderer, mono("RIGHT SHIFT"), left + 15, bottom - 24, MUTED, false);
        context.drawText(textRenderer, mono("TOGGLE UI"), left + 15, bottom - 13, MUTED, false);

        // Main content header
        int contentX = left + sideWidth + 19;
        context.drawText(textRenderer, selectedCategory.toUpperCase(), contentX, top + 16, CYAN, false);
        context.drawText(textRenderer, mono("MODULES  /  " + modules.get(selectedCategory).size()), contentX, top + 30, MUTED, false);
        context.fill(contentX, top + 44, right - 15, top + 45, BORDER);

        float categoryProgress = easeOut((now - categoryChangedAt) / 170.0F);
        int slide = (int) ((1.0F - categoryProgress) * 9.0F);
        int rowY = top + 57 + slide;
        for (String module : modules.get(selectedCategory)) {
            boolean active = enabled.getOrDefault(module, false);
            boolean hovered = mouseX >= contentX && mouseX <= right - 15
                    && mouseY >= rowY - slide && mouseY <= rowY - slide + 39;
            int rowRight = right - 15;
            context.fill(contentX, rowY, rowRight, rowY + 39, hovered ? SURFACE_HOVER : SURFACE);
            context.fill(contentX, rowY, contentX + 1, rowY + 39, active ? CYAN : BORDER);
            context.drawText(textRenderer, module, contentX + 10, rowY + 7, WHITE, false);
            context.drawText(textRenderer, mono("VISUAL MODULE"), contentX + 10, rowY + 22, MUTED, false);

            int toggleX = rowRight - 37;
            int toggleY = rowY + 12;
            context.fill(toggleX, toggleY, toggleX + 25, toggleY + 13, active ? 0xFF16485A : 0xFF263345);
            int knobX = active ? toggleX + 14 : toggleX + 2;
            context.fill(knobX, toggleY + 2, knobX + 9, toggleY + 11, active ? CYAN : 0xFF8796A8);
            rowY += 47;
        }

        context.drawText(textRenderer, mono("SKYWARE  •  LOCAL UI PREVIEW"), contentX, bottom - 17, MUTED, false);
        context.getMatrices().pop();

        if (closingAt >= 0L && now - closingAt >= CLOSE_MS) {
            MinecraftClient.getInstance().setScreen(null);
            return;
        }
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0 || closingAt >= 0L) return super.mouseClicked(mouseX, mouseY, button);

        int panelWidth = Math.min(472, width - 32);
        int panelHeight = Math.min(292, height - 32);
        int left = width / 2 - panelWidth / 2;
        int top = height / 2 - panelHeight / 2;
        int sideWidth = 116;
        int navY = top + 58;

        for (String category : categories) {
            if (mouseX >= left + 10 && mouseX <= left + sideWidth - 10
                    && mouseY >= navY - 4 && mouseY <= navY + 20) {
                selectedCategory = category;
                categoryChangedAt = System.currentTimeMillis();
                return true;
            }
            navY += 29;
        }

        int contentX = left + sideWidth + 19;
        int rowY = top + 57;
        for (String module : modules.get(selectedCategory)) {
            if (mouseX >= contentX && mouseX <= left + panelWidth - 15
                    && mouseY >= rowY && mouseY <= rowY + 39) {
                boolean wasEnabled = enabled.getOrDefault(module, false);
                enabled.put(module, !wasEnabled);
                SkywareNotifications.show(module + (wasEnabled ? " disabled" : " enabled"));
                return true;
            }
            rowY += 47;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            if (closingAt < 0L) closingAt = System.currentTimeMillis();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    protected void applyBlur() {
        // Intentionally empty: Skyware does not use Minecraft's menu blur.
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
