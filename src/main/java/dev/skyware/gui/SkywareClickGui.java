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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

public final class SkywareClickGui extends Screen {
    private static final int BACKDROP = 0xC9080D18;
    private static final int PANEL = 0xFF0D1526;
    private static final int PANEL_ALT = 0xFF121D33;
    private static final int ROW = 0xFF101B2E;
    private static final int HOVER = 0xFF192943;
    private static final int BORDER = 0xFF1E2F4D;
    private static final int CYAN = 0xFF00DDF5;
    private static final int CYAN_SOFT = 0x3300E5FF;
    private static final int WHITE = 0xFFF1F8FF;
    private static final int MUTED = 0xFF8BA3C7;

    private static final int NAV_W = 126, PANEL_W = 282, PANEL_H = 360;
    private static final int ROW_H = 25, ROW_GAP = 3;
    private static final String[] NAV = {"Combat", "Render", "Utility", "World", "Inventory", "Minigames", "Profiles", "Settings"};
    private static final String[] PROFILES = {"Default", "Legit", "Builder"};

    private String selected = "Combat";
    private String search = "";
    private String profile = "Default";
    private String popupId;
    private String captureBindId;
    private boolean framesMode;
    private boolean legitOnly;
    private int scroll;
    private int navX, navY, listX, listY, listBottom, listTop, maxScroll;
    private int popupX, popupY, popupW, popupH;
    private int dragFrame = -1, dragOffsetX, dragOffsetY;
    private int frameX, frameY;
    private boolean frameCollapsed;
    private long closeAt = -1L;

    public SkywareClickGui() {
        super(Text.literal("Skyware"));
        loadProfile();
    }

    private static Path configDir() {
        return MinecraftClient.getInstance().runDirectory.toPath().resolve("config").resolve("skyware");
    }
    private Path profilePath(String name) { return configDir().resolve(name.toLowerCase(Locale.ROOT) + ".properties"); }

    private void loadProfile() {
        Properties p = new Properties();
        Path path = profilePath(profile);
        if (Files.isRegularFile(path)) {
            try (InputStream in = Files.newInputStream(path)) { p.load(in); }
            catch (IOException e) { System.err.println("[Skyware] profile load: " + e.getMessage()); }
        }
        for (SkywareModule m : ModuleRegistry.all()) {
            String enabled = p.getProperty("module." + m.id + ".enabled");
            if (enabled != null) m.setEnabled(Boolean.parseBoolean(enabled));
            for (Setting s : m.settings) {
                String v = p.getProperty("module." + m.id + "." + s.key);
                if (v == null) continue;
                try {
                    switch (s.type) {
                        case BOOL -> s.setBool(Boolean.parseBoolean(v));
                        case FLOAT -> s.setFloat(Float.parseFloat(v));
                        case INT -> s.setInt(Integer.parseInt(v));
                    }
                } catch (NumberFormatException ignored) {}
            }
        }
    }

    private void saveProfile() {
        Properties p = new Properties();
        for (SkywareModule m : ModuleRegistry.all()) {
            p.setProperty("module." + m.id + ".enabled", Boolean.toString(m.isEnabled()));
            for (Setting s : m.settings) {
                String k = "module." + m.id + "." + s.key;
                switch (s.type) {
                    case BOOL -> p.setProperty(k, Boolean.toString(s.getBool()));
                    case FLOAT -> p.setProperty(k, Float.toString(s.getFloat()));
                    case INT -> p.setProperty(k, Integer.toString(s.getInt()));
                }
            }
        }
        try {
            Files.createDirectories(configDir());
            try (OutputStream out = Files.newOutputStream(profilePath(profile))) { p.store(out, "Skyware profile: " + profile); }
        } catch (IOException e) { System.err.println("[Skyware] profile save: " + e.getMessage()); }
    }

    private String backingCategory(String nav) {
        return switch (nav) {
            case "Render" -> "Visuals";
            case "Utility" -> "Movement";
            default -> nav;
        };
    }

    private List<SkywareModule> visibleModules() {
        List<SkywareModule> result = new ArrayList<>();
        for (SkywareModule m : ModuleRegistry.byCategory(backingCategory(selected))) {
            if (!search.isBlank() && !m.name.toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT))) continue;
            if (legitOnly && (m.category.equals("Combat") || m.name.toLowerCase(Locale.ROOT).contains("aura")
                    || m.name.toLowerCase(Locale.ROOT).contains("aim") || m.name.toLowerCase(Locale.ROOT).contains("reach"))) continue;
            result.add(m);
        }
        return result;
    }

    private void toggle(SkywareModule m) {
        m.toggle();
        saveProfile();
        SkywareNotifications.show(m.name + (m.isEnabled() ? " enabled" : " disabled"));
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        super.render(c, mx, my, delta);
        c.fill(0, 0, width, height, BACKDROP);
        int totalW = NAV_W + 8 + PANEL_W;
        int ph = Math.min(PANEL_H, height - 24);
        int sx = Math.max(8, (width - totalW) / 2);
        int sy = Math.max(8, (height - ph) / 2);
        navX = sx; navY = sy; listX = sx + NAV_W + 8; listY = sy;
        listBottom = sy + ph;

        panel(c, navX, navY, NAV_W, ph);
        c.drawText(textRenderer, "✦ SKYWARE", navX + 11, navY + 13, WHITE, false);
        c.drawText(textRenderer, "FABRIC CLIENT", navX + 11, navY + 27, MUTED, false);
        c.fill(navX + 9, navY + 43, navX + NAV_W - 9, navY + 44, BORDER);
        int cy = navY + 53;
        for (String item : NAV) {
            boolean active = selected.equals(item);
            boolean hover = inside(mx, my, navX + 6, cy - 3, NAV_W - 12, 22);
            if (active || hover) c.fill(navX + 6, cy - 3, navX + NAV_W - 6, cy + 19, active ? CYAN_SOFT : HOVER);
            if (active) c.fill(navX + 6, cy - 3, navX + 8, cy + 19, CYAN);
            c.drawText(textRenderer, item, navX + 15, cy + 4, active ? CYAN : (hover ? WHITE : MUTED), false);
            cy += 27;
        }
        c.fill(navX + 9, listBottom - 47, navX + NAV_W - 9, listBottom - 46, BORDER);
        c.drawText(textRenderer, "PROFILE", navX + 11, listBottom - 37, MUTED, false);
        c.drawText(textRenderer, profile, navX + 11, listBottom - 24, WHITE, false);

        panel(c, listX, listY, PANEL_W, ph);
        c.drawText(textRenderer, selected.toUpperCase(Locale.ROOT), listX + 13, listY + 12, WHITE, false);
        c.drawText(textRenderer, ModuleRegistry.byCategory(backingCategory(selected)).size() + " MODULES",
                listX + 13, listY + 25, MUTED, false);
        String mode = framesMode ? "FRAMES" : "CENTRAL";
        button(c, listX + PANEL_W - 83, listY + 9, 70, 20, mode, false);
        c.fill(listX + 10, listY + 37, listX + PANEL_W - 10, listY + 38, BORDER);

        // Search field: click to focus, type to filter, TAB cycles matching rows.
        c.fill(listX + 10, listY + 45, listX + PANEL_W - 10, listY + 68, PANEL_ALT);
        c.drawText(textRenderer, "⌕", listX + 17, listY + 52, CYAN, false);
        c.drawText(textRenderer, search.isEmpty() ? "Search modules..." : search,
                listX + 32, listY + 52, search.isEmpty() ? MUTED : WHITE, false);
        String legitLabel = legitOnly ? "LEGIT: ON" : "LEGIT: OFF";
        button(c, listX + PANEL_W - 82, listY + 74, 70, 19, legitLabel, legitOnly);

        if (selected.equals("Profiles")) {
            drawProfiles(c, mx, my, ph);
        } else if (selected.equals("Settings")) {
            drawSettings(c, ph);
        } else if (framesMode) {
            drawFrames(c, mx, my, ph);
        } else {
            drawCentral(c, mx, my, ph);
        }
        drawPopup(c, mx, my);
        if (closeAt >= 0L && System.currentTimeMillis() - closeAt > 170L) MinecraftClient.getInstance().setScreen(null);
    }

    private void drawCentral(DrawContext c, int mx, int my, int ph) {
        List<SkywareModule> modules = visibleModules();
        listTop = listY + 101;
        listBottom = listY + ph - 10;
        int content = modules.size() * (ROW_H + ROW_GAP);
        maxScroll = Math.max(0, content - ROW_GAP - (listBottom - listTop));
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        c.enableScissor(listX + 8, listTop, listX + PANEL_W - 8, listBottom);
        int y = listTop - scroll;
        for (SkywareModule m : modules) {
            boolean hover = inside(mx, my, listX + 9, y, PANEL_W - 20, ROW_H);
            c.fill(listX + 9, y, listX + PANEL_W - 9, y + ROW_H, hover ? HOVER : ROW);
            if (m.isEnabled()) c.fill(listX + 9, y, listX + 11, y + ROW_H, CYAN);
            c.drawText(textRenderer, m.name, listX + 17, y + 8, m.isEnabled() ? WHITE : MUTED, false);
            c.fill(listX + PANEL_W - 34, y + 7, listX + PANEL_W - 31, y + 10, MUTED);
            c.fill(listX + PANEL_W - 34, y + 12, listX + PANEL_W - 31, y + 15, MUTED);
            c.fill(listX + PANEL_W - 34, y + 17, listX + PANEL_W - 31, y + 20, MUTED);
            if (m.isEnabled()) c.fill(listX + PANEL_W - 61, y + 8, listX + PANEL_W - 43, y + 17, CYAN);
            else c.fill(listX + PANEL_W - 61, y + 8, listX + PANEL_W - 43, y + 17, BORDER);
            y += ROW_H + ROW_GAP;
        }
        c.disableScissor();
        if (maxScroll > 0) {
            int visible = listBottom - listTop;
            int thumb = Math.max(18, visible * visible / Math.max(visible, content));
            int ty = listTop + (int) ((scroll / (double) maxScroll) * (visible - thumb));
            c.fill(listX + PANEL_W - 4, listTop, listX + PANEL_W - 2, listBottom, BORDER);
            c.fill(listX + PANEL_W - 4, ty, listX + PANEL_W - 2, ty + thumb, CYAN);
        }
    }

    private void drawFrames(DrawContext c, int mx, int my, int ph) {
        List<SkywareModule> modules = visibleModules();
        int x = frameX == 0 ? listX + 12 : frameX;
        int y = frameY == 0 ? listY + 103 : frameY;
        int w = PANEL_W - 24;
        int h = frameCollapsed ? 27 : Math.min(ph - 118, Math.max(88, modules.size() * 22 + 32));
        panel(c, x, y, w, h);
        c.fill(x + 1, y + 1, x + w - 1, y + 27, PANEL_ALT);
        c.drawText(textRenderer, selected + "  /  " + modules.size(), x + 9, y + 10, CYAN, false);
        c.drawText(textRenderer, frameCollapsed ? "+" : "−", x + w - 17, y + 9, WHITE, false);
        if (!frameCollapsed) {
            c.enableScissor(x + 3, y + 29, x + w - 3, y + h - 3);
            int ry = y + 33 - scroll;
            for (SkywareModule m : modules) {
                c.fill(x + 5, ry, x + w - 5, ry + 19, ROW);
                c.drawText(textRenderer, m.name, x + 11, ry + 6, m.isEnabled() ? CYAN : WHITE, false);
                c.drawText(textRenderer, m.isEnabled() ? "ON" : "OFF", x + w - 31, ry + 6, MUTED, false);
                ry += 22;
            }
            c.disableScissor();
        }
        frameX = x; frameY = y;
        listTop = y + 29; listBottom = y + h;
        maxScroll = Math.max(0, modules.size() * 22 - Math.max(0, h - 34));
        scroll = Math.max(0, Math.min(scroll, maxScroll));
    }

    private void drawProfiles(DrawContext c, int mx, int my, int ph) {
        int y = listY + 111;
        c.drawText(textRenderer, "CONFIGURATION PROFILES", listX + 13, y, MUTED, false);
        y += 23;
        for (String p : PROFILES) {
            button(c, listX + 12, y, PANEL_W - 24, 27, p + (p.equals(profile) ? "  • ACTIVE" : ""), p.equals(profile));
            y += 34;
        }
        c.drawText(textRenderer, "Click a profile to load it.", listX + 13, y + 8, MUTED, false);
        c.drawText(textRenderer, "Changes save automatically.", listX + 13, y + 21, MUTED, false);
    }

    private void drawSettings(DrawContext c, int ph) {
        int y = listY + 111;
        c.drawText(textRenderer, "INTERFACE", listX + 13, y, CYAN, false);
        c.drawText(textRenderer, "Layout: " + (framesMode ? "Frames" : "Central"), listX + 13, y + 23, WHITE, false);
        c.drawText(textRenderer, "Search supports live filtering.", listX + 13, y + 42, MUTED, false);
        c.drawText(textRenderer, "TAB cycles filtered modules.", listX + 13, y + 57, MUTED, false);
        c.drawText(textRenderer, "ESC closes the menu.", listX + 13, y + 72, MUTED, false);
    }

    private void drawPopup(DrawContext c, int mx, int my) {
        SkywareModule m = ModuleRegistry.byId(popupId == null ? "" : popupId);
        if (m == null) return;
        popupW = 202;
        popupH = Math.min(Math.max(62, 39 + m.settings.size() * 26), height - 16);
        popupX = listX + PANEL_W + 8;
        if (popupX + popupW > width - 8) popupX = Math.max(8, listX - popupW - 8);
        popupY = Math.max(8, Math.min(listY + 48, height - popupH - 8));
        panel(c, popupX, popupY, popupW, popupH);
        c.fill(popupX + 1, popupY + 1, popupX + popupW - 1, popupY + 29, PANEL_ALT);
        c.drawText(textRenderer, m.name, popupX + 10, popupY + 10, WHITE, false);
        c.drawText(textRenderer, "×", popupX + popupW - 16, popupY + 9, CYAN, false);
        if (m.settings.isEmpty()) c.drawText(textRenderer, "No configurable settings", popupX + 10, popupY + 40, MUTED, false);
        int sy = popupY + 34;
        for (Setting s : m.settings) {
            c.drawText(textRenderer, s.label, popupX + 10, sy + 5, MUTED, false);
            String v = s.displayValue();
            int vw = textRenderer.getWidth(v);
            c.drawText(textRenderer, v, popupX + popupW - vw - 9, sy + 5, WHITE, false);
            if (s.type != Setting.Type.BOOL) {
                int bx = popupX + popupW - vw - 38;
                c.fill(bx, sy + 2, bx + 12, sy + 17, HOVER);
                c.fill(bx + 15, sy + 2, bx + 27, sy + 17, HOVER);
                c.drawText(textRenderer, "−", bx + 3, sy + 5, WHITE, false);
                c.drawText(textRenderer, "+", bx + 18, sy + 5, CYAN, false);
                c.fill(popupX + 10, sy + 21, popupX + popupW - 10, sy + 23, BORDER);
            }
            sy += 26;
        }
    }

    private void panel(DrawContext c, int x, int y, int w, int h) {
        c.fill(x, y, x + w, y + h, BORDER);
        c.fill(x + 1, y + 1, x + w - 1, y + h - 1, PANEL);
    }
    private void button(DrawContext c, int x, int y, int w, int h, String label, boolean active) {
        c.fill(x, y, x + w, y + h, active ? CYAN_SOFT : PANEL_ALT);
        c.fill(x, y, x + w, y + 1, active ? CYAN : BORDER);
        c.drawText(textRenderer, label, x + 7, y + (h - 8) / 2, active ? CYAN : MUTED, false);
    }
    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        if (mx < listX || mx > listX + PANEL_W || my < listY || my > listBottom) return false;
        scroll = (int) Math.max(0, Math.min(maxScroll, scroll - vertical * 22));
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        if (popupId != null) {
            SkywareModule m = ModuleRegistry.byId(popupId);
            if (m != null && inside(mx, my, popupX, popupY, popupW, popupH)) {
                if (my < popupY + 29 && mx > popupX + popupW - 25) { popupId = null; return true; }
                int i = (int) ((my - popupY - 34) / 26);
                if (i >= 0 && i < m.settings.size()) {
                    Setting s = m.settings.get(i);
                    if (s.type == Setting.Type.BOOL) s.setBool(!s.getBool());
                    else {
                        String v = s.displayValue(); int vw = textRenderer.getWidth(v);
                        int bx = popupX + popupW - vw - 38;
                        if (inside(mx, my, bx, popupY + 34 + i * 26 + 2, 12, 15)) s.adjustDown();
                        else if (inside(mx, my, bx + 15, popupY + 34 + i * 26 + 2, 12, 15)) s.adjust(1f);
                    }
                    saveProfile(); return true;
                }
                return true;
            }
            popupId = null;
        }
        if (inside(mx, my, navX, navY + 49, NAV_W, 218)) {
            int i = (int) ((my - navY - 50) / 27);
            if (i >= 0 && i < NAV.length) {
                selected = NAV[i]; scroll = 0; search = ""; popupId = null; return true;
            }
        }
        if (inside(mx, my, listX + PANEL_W - 88, listY + 6, 78, 25)) { framesMode = !framesMode; scroll = 0; return true; }
        if (inside(mx, my, listX + 10, listY + 45, PANEL_W - 20, 23)) { search = ""; return true; }
        if (inside(mx, my, listX + PANEL_W - 87, listY + 72, 76, 22)) { legitOnly = !legitOnly; scroll = 0; return true; }
        if (selected.equals("Profiles")) {
            int y = listY + 134;
            for (String p : PROFILES) {
                if (inside(mx, my, listX + 12, y, PANEL_W - 24, 27)) {
                    saveProfile(); profile = p; loadProfile(); return true;
                }
                y += 34;
            }
            return true;
        }
        if (framesMode && inside(mx, my, frameX, frameY, PANEL_W - 24, 27)) {
            if (mx > frameX + PANEL_W - 48) frameCollapsed = !frameCollapsed;
            else { dragFrame = 1; dragOffsetX = (int) mx - frameX; dragOffsetY = (int) my - frameY; }
            return true;
        }
        if (inside(mx, my, listX + 8, listTop, PANEL_W - 16, Math.max(0, listBottom - listTop))) {
            List<SkywareModule> modules = visibleModules();
            int rowH = framesMode ? 22 : ROW_H + ROW_GAP;
            int index = (int) ((my - listTop + scroll) / rowH);
            if (index >= 0 && index < modules.size()) {
                SkywareModule m = modules.get(index);
                if (framesMode) { toggle(m); return true; }
                if (mx > listX + PANEL_W - 42) popupId = m.id;
                else toggle(m);
                return true;
            }
        }
        if (!inside(mx, my, navX, navY, NAV_W, listBottom - navY)
                && !inside(mx, my, listX, listY, PANEL_W, listBottom - listY)) closeAt = System.currentTimeMillis();
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragFrame == 1) { frameX = (int) mx - dragOffsetX; frameY = (int) my - dragOffsetY; return true; }
        return super.mouseDragged(mx, my, button, dx, dy);
    }
    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragFrame = -1;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (Character.isLetterOrDigit(chr) || chr == ' ' || chr == '_' || chr == '-') {
            search += chr; scroll = 0; return true;
        }
        return super.charTyped(chr, modifiers);
    }
    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) { search = search.substring(0, search.length() - 1); scroll = 0; return true; }
        if (key == GLFW.GLFW_KEY_TAB) {
            List<SkywareModule> matches = visibleModules();
            if (!matches.isEmpty()) {
                int current = -1;
                for (int i = 0; i < matches.size(); i++) if (matches.get(i).id.equals(popupId)) current = i;
                popupId = matches.get((current + 1) % matches.size()).id;
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            if (popupId != null && key == GLFW.GLFW_KEY_ESCAPE) { popupId = null; return true; }
            closeAt = System.currentTimeMillis(); return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    /** True while the GUI is completing its short close transition. */
    public boolean isClosing() {
        return closeAt >= 0L;
    }

    /** Requests a graceful close; the render loop completes the transition. */
    public void requestClose() {
        if (closeAt < 0L) closeAt = System.currentTimeMillis();
    }

    @Override public void renderBackground(DrawContext c, int mx, int my, float delta) {}
    @Override protected void applyBlur() {}
    @Override public boolean shouldCloseOnEsc() { return false; }
    @Override public boolean shouldPause() { return false; }
}
