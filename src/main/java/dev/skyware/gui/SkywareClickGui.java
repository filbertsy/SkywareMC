package dev.skyware.gui;

import dev.skyware.modules.ModuleRegistry;
import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

public final class SkywareClickGui extends Screen {
    private static final int BACKDROP = 0xB8050911;
    private static final int PANEL = 0xFF15171C;
    private static final int PANEL_TOP = 0xFF191C22;
    private static final int ROW = 0xFF1B1E24;
    private static final int ROW_HOVER = 0xFF252A32;
    private static final int BORDER = 0xFF0D0F13;
    private static final int ACCENT = 0xFF55D8E8;
    private static final int WHITE = 0xFFE7E9ED;
    private static final int MUTED = 0xFF9299A5;
    private static final int GREEN = 0xFF55D6A2;

    private static final int NAV_W = 150;
    private static final int MODULE_W = 184;
    private static final int PANEL_H = 350;
    private static final int ROW_H = 24;
    private static final int ROW_GAP = 3;

    private String selectedCategory = "Combat";
    private String popupModuleId = null;
    private int scrollOffset;
    private int navX, navY, moduleX, moduleY, moduleBottom;
    private int listTop, listBottom, maxScroll;
    private int popupX, popupY, popupW, popupH;
    private int popupSettingStartY;
    private int popupVisibleSettings;
    private long openedAt = -1L;
    private long closingAt = -1L;

    public SkywareClickGui() {
        super(Text.literal("Skyware"));
        List<String> categories = ModuleRegistry.categories();
        if (!categories.isEmpty() && !categories.contains(selectedCategory)) selectedCategory = categories.get(0);
        loadStates();
    }

    public boolean isClosing() { return closingAt >= 0L; }
    public void requestClose() { if (closingAt < 0L) closingAt = System.currentTimeMillis(); }

    private static Path statePath() {
        return MinecraftClient.getInstance().runDirectory.toPath().resolve("config").resolve("skyware.properties");
    }

    private void loadStates() {
        Path path = statePath();
        if (!Files.isRegularFile(path)) return;
        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(path)) { properties.load(in); }
        catch (IOException e) { System.err.println("[Skyware] load: " + e.getMessage()); return; }
        for (SkywareModule module : ModuleRegistry.all()) {
            String enabled = properties.getProperty("module." + module.id + ".enabled");
            if (enabled != null) module.setEnabled(enabled.equalsIgnoreCase("true"));
            for (Setting setting : module.settings) {
                String value = properties.getProperty("module." + module.id + "." + setting.key);
                if (value == null) continue;
                try {
                    switch (setting.type) {
                        case BOOL -> setting.setBool(value.equalsIgnoreCase("true"));
                        case FLOAT -> setting.setFloat(Float.parseFloat(value));
                        case INT -> setting.setInt(Integer.parseInt(value));
                    }
                } catch (NumberFormatException ignored) {}
            }
        }
    }

    private void saveStates() {
        Properties properties = new Properties();
        for (SkywareModule module : ModuleRegistry.all()) {
            properties.setProperty("module." + module.id + ".enabled", Boolean.toString(module.isEnabled()));
            for (Setting setting : module.settings) {
                String key = "module." + module.id + "." + setting.key;
                switch (setting.type) {
                    case BOOL -> properties.setProperty(key, Boolean.toString(setting.getBool()));
                    case FLOAT -> properties.setProperty(key, Float.toString(setting.getFloat()));
                    case INT -> properties.setProperty(key, Integer.toString(setting.getInt()));
                }
            }
        }
        Path path = statePath();
        try {
            Files.createDirectories(path.getParent());
            try (OutputStream out = Files.newOutputStream(path)) { properties.store(out, "Skyware module states"); }
        } catch (IOException e) { System.err.println("[Skyware] save: " + e.getMessage()); }
    }

    private void toggleModule(SkywareModule module) {
        module.toggle();
        saveStates();
        SkywareNotifications.show(module.name + (module.isEnabled() ? " enabled" : " disabled"));
    }

    private SkywareModule popupModule() {
        if (popupModuleId == null) return null;
        for (SkywareModule module : ModuleRegistry.byCategory(selectedCategory)) {
            if (module.id.equals(popupModuleId)) return module;
        }
        return null;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        if (openedAt < 0L) openedAt = System.currentTimeMillis();
        context.fill(0, 0, width, height, BACKDROP);

        int totalW = NAV_W + 8 + MODULE_W;
        int panelH = Math.min(PANEL_H, height - 36);
        int startX = Math.max(8, (width - totalW) / 2);
        int startY = Math.max(8, (height - panelH) / 2);
        navX = startX;
        navY = startY;
        moduleX = startX + NAV_W + 8;
        moduleY = startY;
        moduleBottom = startY + panelH;

        drawPanel(context, navX, navY, NAV_W, panelH);
        drawPanel(context, moduleX, moduleY, MODULE_W, panelH);

        context.drawText(textRenderer, "SKYWARE", navX + 13, navY + 12, WHITE, false);
        context.drawText(textRenderer, Text.literal("CLIENT  /  0.1.0"), navX + 13, navY + 25, MUTED, false);
        context.fill(navX + 10, navY + 42, navX + NAV_W - 10, navY + 43, BORDER);

        int categoryY = navY + 54;
        for (String category : ModuleRegistry.categories()) {
            boolean selected = category.equals(selectedCategory);
            boolean hovered = mouseX >= navX + 7 && mouseX <= navX + NAV_W - 7
                    && mouseY >= categoryY - 3 && mouseY <= categoryY + 20;
            if (selected || hovered) {
                context.fill(navX + 7, categoryY - 3, navX + NAV_W - 7, categoryY + 20,
                        selected ? 0xFF252B34 : ROW_HOVER);
            }
            if (selected) context.fill(navX + 7, categoryY - 3, navX + 9, categoryY + 20, ACCENT);
            context.drawText(textRenderer, category, navX + 16, categoryY + 4,
                    selected ? ACCENT : (hovered ? WHITE : MUTED), false);
            categoryY += 27;
        }

        context.fill(navX + 10, moduleBottom - 35, navX + NAV_W - 10, moduleBottom - 34, BORDER);
        context.drawText(textRenderer, "RIGHT SHIFT", navX + 13, moduleBottom - 26, MUTED, false);
        context.drawText(textRenderer, "TOGGLE UI", navX + 13, moduleBottom - 14, MUTED, false);

        context.drawText(textRenderer, selectedCategory, moduleX + 12, moduleY + 12, WHITE, false);
        context.drawText(textRenderer, "•••", moduleX + MODULE_W - 25, moduleY + 11, MUTED, false);
        context.fill(moduleX + 10, moduleY + 34, moduleX + MODULE_W - 10, moduleY + 35, BORDER);

        listTop = moduleY + 43;
        listBottom = moduleBottom - 10;
        List<SkywareModule> modules = ModuleRegistry.byCategory(selectedCategory);
        int contentHeight = modules.size() * (ROW_H + ROW_GAP);
        maxScroll = Math.max(0, contentHeight - ROW_GAP - (listBottom - listTop));
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));

        context.enableScissor(moduleX + 7, listTop, moduleX + MODULE_W - 7, listBottom);
        int y = listTop - scrollOffset;
        for (SkywareModule module : modules) {
            boolean hovered = mouseX >= moduleX + 7 && mouseX <= moduleX + MODULE_W - 7
                    && mouseY >= y && mouseY <= y + ROW_H && mouseY >= listTop && mouseY <= listBottom;
            context.fill(moduleX + 7, y, moduleX + MODULE_W - 7, y + ROW_H, hovered ? ROW_HOVER : ROW);
            if (module.isEnabled()) context.fill(moduleX + 7, y, moduleX + 9, y + ROW_H, ACCENT);
            context.drawText(textRenderer, module.name, moduleX + 14, y + 8,
                    module.isEnabled() ? WHITE : MUTED, false);
            int dotsX = moduleX + MODULE_W - 22;
            context.fill(dotsX, y + 7, dotsX + 2, y + 9, MUTED);
            context.fill(dotsX, y + 11, dotsX + 2, y + 13, MUTED);
            context.fill(dotsX, y + 15, dotsX + 2, y + 17, MUTED);
            y += ROW_H + ROW_GAP;
        }
        context.disableScissor();

        if (maxScroll > 0) {
            int trackX = moduleX + MODULE_W - 4;
            int visible = listBottom - listTop;
            int thumbH = Math.max(18, visible * visible / Math.max(visible, contentHeight));
            int thumbY = listTop + (int) ((scrollOffset / (double) maxScroll) * (visible - thumbH));
            context.fill(trackX, listTop, trackX + 2, listBottom, BORDER);
            context.fill(trackX, thumbY, trackX + 2, thumbY + thumbH, ACCENT);
        }

        drawSettingsPopup(context, mouseX, mouseY);
        if (closingAt >= 0L && System.currentTimeMillis() - closingAt >= 190L) {
            MinecraftClient.getInstance().setScreen(null);
        }
    }

    private void drawPanel(DrawContext context, int x, int y, int w, int h) {
        context.fill(x, y, x + w, y + h, BORDER);
        context.fill(x + 1, y + 1, x + w - 1, y + h - 1, PANEL);
        context.fill(x + 1, y + 1, x + w - 1, y + 32, PANEL_TOP);
    }

    private void drawSettingsPopup(DrawContext context, int mouseX, int mouseY) {
        SkywareModule module = popupModule();
        if (module == null) return;
        popupW = 190;
        popupH = Math.min(Math.max(66, 42 + module.settings.size() * 25), height - 20);
        popupX = moduleX + MODULE_W + 8;
        if (popupX + popupW > width - 8) popupX = Math.max(8, moduleX - popupW - 8);
        popupY = Math.max(8, Math.min(moduleY + 42, height - popupH - 8));

        context.fill(popupX, popupY, popupX + popupW, popupY + popupH, 0xFF090B0F);
        context.fill(popupX + 1, popupY + 1, popupX + popupW - 1, popupY + popupH - 1, PANEL);
        context.fill(popupX + 1, popupY + 1, popupX + popupW - 1, popupY + 30, PANEL_TOP);
        context.drawText(textRenderer, module.name, popupX + 10, popupY + 11, WHITE, false);
        context.drawText(textRenderer, "×", popupX + popupW - 15, popupY + 10, MUTED, false);
        popupSettingStartY = popupY + 37;
        popupVisibleSettings = Math.max(0, (popupH - 43) / 25);
        context.enableScissor(popupX + 5, popupSettingStartY, popupX + popupW - 5, popupY + popupH - 5);
        if (module.settings.isEmpty()) {
            context.drawText(textRenderer, "No settings", popupX + 10, popupSettingStartY + 5, MUTED, false);
        } else {
            for (int i = 0; i < module.settings.size(); i++) {
                Setting setting = module.settings.get(i);
                int sy = popupSettingStartY + i * 25;
                context.drawText(textRenderer, setting.label, popupX + 10, sy + 5, MUTED, false);
                String value = setting.displayValue();
                int valueW = textRenderer.getWidth(value);
                context.drawText(textRenderer, value, popupX + popupW - valueW - 10, sy + 5, WHITE, false);
                if (setting.type != Setting.Type.BOOL) {
                    int bx = popupX + popupW - valueW - 39;
                    context.fill(bx, sy + 2, bx + 12, sy + 17, ROW_HOVER);
                    context.fill(bx + 15, sy + 2, bx + 27, sy + 17, ROW_HOVER);
                    context.drawText(textRenderer, "-", bx + 4, sy + 5, WHITE, false);
                    context.drawText(textRenderer, "+", bx + 18, sy + 5, WHITE, false);
                }
            }
        }
        context.disableScissor();
        context.fill(popupX, popupY, popupX + popupW, popupY + 1, ACCENT);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (mouseX < moduleX || mouseX > moduleX + MODULE_W || mouseY < listTop || mouseY > listBottom) return false;
        if (maxScroll <= 0) return false;
        scrollOffset = (int) Math.max(0, Math.min(maxScroll, scrollOffset + vertical * 22));
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (closingAt >= 0L) return true;
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        SkywareModule popup = popupModule();
        if (popup != null && mouseX >= popupX && mouseX <= popupX + popupW
                && mouseY >= popupY && mouseY <= popupY + popupH) {
            if (mouseY <= popupY + 30 && mouseX >= popupX + popupW - 24) {
                popupModuleId = null;
                return true;
            }
            int index = (int) ((mouseY - popupSettingStartY) / 25);
            if (index >= 0 && index < popup.settings.size()) {
                Setting setting = popup.settings.get(index);
                if (setting.type == Setting.Type.BOOL) {
                    setting.setBool(!setting.getBool());
                    saveStates();
                    return true;
                }
                String value = setting.displayValue();
                int valueW = textRenderer.getWidth(value);
                int bx = popupX + popupW - valueW - 39;
                if (hit(mouseX, mouseY, bx, popupSettingStartY + index * 25 + 2, 12, 15)) {
                    setting.adjustDown();
                    saveStates();
                    return true;
                }
                if (hit(mouseX, mouseY, bx + 15, popupSettingStartY + index * 25 + 2, 12, 15)) {
                    setting.adjust(1f);
                    saveStates();
                    return true;
                }
            }
            return true;
        }

        if (mouseX >= navX && mouseX <= navX + NAV_W && mouseY >= navY + 50 && mouseY < moduleBottom - 40) {
            int index = (int) ((mouseY - (navY + 51)) / 27);
            List<String> categories = ModuleRegistry.categories();
            if (index >= 0 && index < categories.size()) {
                selectedCategory = categories.get(index);
                scrollOffset = 0;
                popupModuleId = null;
                return true;
            }
        }

        if (mouseX >= moduleX + 7 && mouseX <= moduleX + MODULE_W - 7
                && mouseY >= listTop && mouseY <= listBottom) {
            int index = (int) ((mouseY - listTop + scrollOffset) / (ROW_H + ROW_GAP));
            List<SkywareModule> modules = ModuleRegistry.byCategory(selectedCategory);
            if (index >= 0 && index < modules.size()) {
                SkywareModule module = modules.get(index);
                int rowY = listTop + index * (ROW_H + ROW_GAP) - scrollOffset;
                if (mouseX >= moduleX + MODULE_W - 30) {
                    popupModuleId = module.id;
                    return true;
                }
                toggleModule(module);
                return true;
            }
        }

        if (popupModuleId != null) popupModuleId = null;
        if (mouseX < navX || mouseX > moduleX + MODULE_W || mouseY < navY || mouseY > moduleBottom) {
            requestClose();
            return true;
        }
        return true;
    }

    private static boolean hit(double x, double y, int bx, int by, int bw, int bh) {
        return x >= bx && x <= bx + bw && y >= by && y <= by + bh;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            if (popupModuleId != null && keyCode == GLFW.GLFW_KEY_ESCAPE) {
                popupModuleId = null;
                return true;
            }
            requestClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {}
    @Override protected void applyBlur() {}
    @Override public boolean shouldCloseOnEsc() { return false; }
    @Override public boolean shouldPause() { return false; }
}

