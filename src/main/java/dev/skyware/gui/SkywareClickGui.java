package dev.skyware.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SkywareClickGui extends Screen {
    private static final int BACKGROUND = 0xF2071B30;
    private static final int PANEL = 0xFF0B2742;
    private static final int PANEL_LIGHT = 0xFF103653;
    private static final int CYAN = 0xFF43DFFF;
    private static final int TEXT = 0xFFEAF7FF;
    private static final int MUTED = 0xFF91AFC2;

    private final List<String> categories = List.of("Combat", "Movement", "Player", "Visuals", "World");
    private final Map<String, List<String>> modules = new LinkedHashMap<>();
    private final Map<String, Boolean> enabled = new LinkedHashMap<>();
    private String selectedCategory = "Combat";
    private final long openedAt = System.currentTimeMillis();

    public SkywareClickGui() {
        super(Text.literal("Skyware"));
        modules.put("Combat", List.of("Targeting Demo", "Aim Lab Overlay", "Click Test"));
        modules.put("Movement", List.of("Movement HUD", "Sprint Status"));
        modules.put("Player", List.of("Coordinates", "Session Info"));
        modules.put("Visuals", List.of("Crosshair", "Keystrokes", "FPS Display"));
        modules.put("World", List.of("World Information", "Time Display"));
        modules.values().forEach(items -> items.forEach(name -> enabled.put(name, false)));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int cx = width / 2, cy = height / 2;
        int left = cx - 190, top = cy - 125, right = cx + 190, bottom = cy + 125;
        context.fill(0, 0, width, height, 0xFF030B14);
        float animation = Math.min(1.0F, (System.currentTimeMillis() - openedAt) / 220.0F);
        float eased = 1.0F - (float) Math.pow(1.0F - animation, 3.0);
        float scale = 0.94F + 0.06F * eased;
        context.getMatrices().push();
        context.getMatrices().translate(cx, cy, 0.0F);
        context.getMatrices().scale(scale, scale, 1.0F);
        context.getMatrices().translate(-cx, -cy, 0.0F);
        context.fill(left, top, right, bottom, BACKGROUND);
        context.fill(left, top, right, top + 3, CYAN);
        context.fill(left, top + 3, left + 112, bottom, PANEL);

        context.drawTextWithShadow(textRenderer, "SKYWARE", left + 15, top + 16, TEXT);
        context.drawTextWithShadow(textRenderer, "CLIENT  /  0.1.0", left + 15, top + 31, MUTED);

        int categoryY = top + 62;
        for (String category : categories) {
            boolean selected = category.equals(selectedCategory);
            int itemTop = categoryY - 5;
            if (selected) {
                context.fill(left + 8, itemTop, left + 104, itemTop + 23, PANEL_LIGHT);
                context.fill(left + 8, itemTop, left + 11, itemTop + 23, CYAN);
            }
            context.drawTextWithShadow(textRenderer, category, left + 18, categoryY + 2, selected ? CYAN : MUTED);
            categoryY += 29;
        }

        int contentX = left + 130;
        context.drawTextWithShadow(textRenderer, selectedCategory.toUpperCase(), contentX, top + 18, CYAN);
        context.drawTextWithShadow(textRenderer, "MODULES", contentX, top + 34, MUTED);

        int cardY = top + 58;
        for (String module : modules.get(selectedCategory)) {
            boolean active = enabled.getOrDefault(module, false);
            int cardRight = right - 16;
            context.fill(contentX, cardY, cardRight, cardY + 35, PANEL);
            context.drawTextWithShadow(textRenderer, module, contentX + 10, cardY + 7, TEXT);
            context.drawTextWithShadow(textRenderer, active ? "ON" : "OFF", cardRight - 31, cardY + 7, active ? CYAN : MUTED);
            context.drawTextWithShadow(textRenderer, "UI prototype", contentX + 10, cardY + 20, MUTED);
            cardY += 43;
        }
        context.drawTextWithShadow(textRenderer, "RIGHT SHIFT  /  ESC TO CLOSE", left + 14, bottom - 17, MUTED);
        context.getMatrices().pop();
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int cx = width / 2, cy = height / 2;
        int left = cx - 190, top = cy - 125, right = cx + 190;
        int categoryY = top + 57;
        for (String category : categories) {
            if (mouseX >= left + 8 && mouseX <= left + 104 && mouseY >= categoryY && mouseY <= categoryY + 23) {
                selectedCategory = category;
                return true;
            }
            categoryY += 29;
        }
        int contentX = left + 130, cardY = top + 58;
        for (String module : modules.get(selectedCategory)) {
            if (mouseX >= contentX && mouseX <= right - 16 && mouseY >= cardY && mouseY <= cardY + 35) {
                boolean wasEnabled = enabled.getOrDefault(module, false);
                enabled.put(module, !wasEnabled);
                SkywareNotifications.show(module + (wasEnabled ? " disabled!" : " enabled!"));
                return true;
            }
            cardY += 43;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void applyBlur() {
        // Skyware uses a crisp, unblurred background.
    }

    @Override
    public boolean shouldPause() { return false; }

}
