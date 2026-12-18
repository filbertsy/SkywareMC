package dev.skyware.gui;

import dev.skyware.modules.Aimbot;
import dev.skyware.modules.Triggerbot;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

public final class SkywareClickGui extends Screen {

    // ---- palette ----
    private static final int BACKDROP      = 0xFF050A12;
    private static final int WINDOW        = 0xFF0B111D;
    private static final int SIDEBAR       = 0xFF090F19;
    private static final int SURFACE       = 0xFF111B2A;
    private static final int SURFACE_HOVER = 0xFF17263A;
    private static final int BORDER        = 0xFF202E40;
    private static final int CYAN          = 0xFF56D9F5;
    private static final int WHITE         = 0xFFE8F0FA;
    private static final int MUTED         = 0xFF7F91A8;

    // ---- animation ----
    private static final long OPEN_MS  = 240L;
    private static final long CLOSE_MS = 190L;

    private static final int WINDOW_MAX_W = 472;
    private static final int WINDOW_MAX_H = 292;
    private static final int SIDEBAR_W    = 116;
    private static final int PAD          = 19;

    private final List<String> categories = List.of("Combat", "Movement", "Player", "Visuals", "World");
    private final Map<String, List<String>> modules = new LinkedHashMap<>();
    private final Map<String, Boolean> enabled = new LinkedHashMap<>();

    private String selectedCategory = "Combat";

    // first-render timestamp — fixes the "animation already finished" bug
    private long openedAt = -1L;
    private long closingAt = -1L;

    // scroll offset in logical pixels (only used if the module list overflows)
    private int scrollOffset = 0;

    // per-frame layout cache so click hit-testing matches exactly what was drawn
    private int cachedLeft, cachedTop, cachedWindowW, cachedWindowH;
    private int cachedListTop, cachedListBottom, cachedContentHeight;

    public SkywareClickGui() {
        super(Text.literal("Skyware"));
        modules.put("Combat",    List.of("Aimbot", "Triggerbot"));
        modules.put("Movement",  List.of("Movement HUD", "Sprint Status"));
        modules.put("Player",    List.of("Coordinates", "Session Info"));
        modules.put("Visuals",   List.of("Crosshair", "Keystrokes", "FPS Display"));
        modules.put("World",     List.of("World Information", "Time Display"));

        modules.values().forEach(items -> items.forEach(name -> enabled.put(name, false)));
        loadStates();
    }

    // ---- public API ----

    public boolean isClosing() {
        return closingAt >= 0L;
    }

    public void requestClose() {
        if (closingAt < 0L) closingAt = System.currentTimeMillis();
    }

    // ---- animation helpers ----

    private static float easeOut(float v) {
        float t = MathHelperClamp.clamp01(v);
        return 1.0f - (float) Math.pow(1.0f - t, 3.0);
    }

    private float currentScale(long now) {
        if (openedAt < 0L) return 0.965f;
        float open = easeOut((now - openedAt) / (float) OPEN_MS);
        float visibility = closingAt < 0L
                ? open
                : 1.0f - easeOut((now - closingAt) / (float) CLOSE_MS);
        return 0.965f + 0.035f * visibility;
    }

    private double[] logicalMouse(double mx, double my, long now) {
        float scale = currentScale(now);
        double cx = width / 2.0, cy = height / 2.0;
        return new double[]{(mx - cx) / scale + cx, (my - cy) / scale + cy};
    }

    // ---- config ----

    private static Path statePath() {
        return MinecraftClient.getInstance().runDirectory.toPath()
                .resolve("config").resolve("skyware.properties");
    }

    private static boolean parseBool(Properties p, String key, boolean def) {
        String v = p.getProperty(key);
        if (v == null) return def;
        v = v.trim().toLowerCase();
        return v.equals("true") || v.equals("1") || v.equals("yes");
    }

    private static float parseFloat(Properties p, String key, float def) {
        String v = p.getProperty(key);
        if (v == null) return def;
        try {
            return Float.parseFloat(v.trim());
        } catch (NumberFormatException e) {
            System.err.println("[Skyware] bad float for " + key + ": " + v);
            return def;
        }
    }

    private void loadStates() {
        Path path = statePath();
        if (!Files.isRegularFile(path)) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(path)) {
            p.load(in);
        } catch (IOException e) {
            System.err.println("[Skyware] could not load settings: " + e.getMessage());
            return;
        }

        // per-key safe: one bad value does not nuke the rest
        for (String name : enabled.keySet()) {
            enabled.put(name, parseBool(p, name, false));
        }

        Triggerbot.enabled        = enabled.getOrDefault("Triggerbot", false);
        Triggerbot.cps            = parseFloat(p, "Triggerbot.cps", 10.0f);
        Triggerbot.delay          = parseFloat(p, "Triggerbot.delay", 50.0f);
        Triggerbot.targetPlayers  = parseBool(p, "Triggerbot.targetPlayers", true);
        Triggerbot.targetMobs     = parseBool(p, "Triggerbot.targetMobs", true);
        Triggerbot.targetEntities = parseBool(p, "Triggerbot.targetEntities", false);

        Aimbot.enabled        = enabled.getOrDefault("Aimbot", false);
        Aimbot.smoothness     = parseFloat(p, "Aimbot.smoothness", 50.0f);
        Aimbot.fov            = parseFloat(p, "Aimbot.fov", 90.0f);
        Aimbot.targetPlayers  = parseBool(p, "Aimbot.targetPlayers", true);
        Aimbot.targetMobs     = parseBool(p, "Aimbot.targetMobs", true);
        Aimbot.targetEntities = parseBool(p, "Aimbot.targetEntities", false);
    }

    private void saveStates() {
        Path path = statePath();
        Properties p = new Properties();
        enabled.forEach((name, value) -> p.setProperty(name, Boolean.toString(value)));

        p.setProperty("Triggerbot.cps",            Float.toString(Triggerbot.cps));
        p.setProperty("Triggerbot.delay",          Float.toString(Triggerbot.delay));
        p.setProperty("Triggerbot.targetPlayers",  Boolean.toString(Triggerbot.targetPlayers));
        p.setProperty("Triggerbot.targetMobs",     Boolean.toString(Triggerbot.targetMobs));
        p.setProperty("Triggerbot.targetEntities", Boolean.toString(Triggerbot.targetEntities));

        p.setProperty("Aimbot.smoothness",     Float.toString(Aimbot.smoothness));
        p.setProperty("Aimbot.fov",            Float.toString(Aimbot.fov));
        p.setProperty("Aimbot.targetPlayers",  Boolean.toString(Aimbot.targetPlayers));
        p.setProperty("Aimbot.targetMobs",     Boolean.toString(Aimbot.targetMobs));
        p.setProperty("Aimbot.targetEntities", Boolean.toString(Aimbot.targetEntities));

        try {
            Files.createDirectories(path.getParent());
            try (OutputStream out = Files.newOutputStream(path)) {
                p.store(out, "Skyware module states");
            }
        } catch (IOException e) {
            System.err.println("[Skyware] could not save settings: " + e.getMessage());
        }
    }

    // ---- drawing ----

    private static Text mono(String s) {
        return Text.literal(s).setStyle(Style.EMPTY.withFont(Identifier.of("minecraft", "uniform")));
    }

    private void drawButton(DrawContext c, int x, int y, int w, int h, String text, int mx, int my) {
        boolean hover = mx >= x && mx <= x + w && my >= y && my <= y + h;
        c.fill(x, y, x + w, y + h, hover ? SURFACE_HOVER : BORDER);
        c.drawText(textRenderer, text, x + w / 2 - textRenderer.getWidth(text) / 2, y + h / 2 - 4, WHITE, false);
    }

    private void drawToggle(DrawContext c, int x, int y, int w, int h, String text, boolean active, int mx, int my) {
        boolean hover = mx >= x && mx <= x + w && my >= y && my <= y + h;
        int bg = active ? 0xFF16485A : (hover ? SURFACE_HOVER : BORDER);
        int fg = active ? CYAN : WHITE;
        c.fill(x, y, x + w, y + h, bg);
        c.drawText(textRenderer, text, x + w / 2 - textRenderer.getWidth(text) / 2, y + h / 2 - 4, fg, false);
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        super.render(c, mouseX, mouseY, delta);

        long now = System.currentTimeMillis();
        if (openedAt < 0L) openedAt = now;

        double[] m = logicalMouse(mouseX, mouseY, now);
        int ux = (int) m[0], uy = (int) m[1];
        float scale = currentScale(now);

        int pw = Math.max(240, Math.min(WINDOW_MAX_W, width - 32));
        int ph = Math.max(180, Math.min(WINDOW_MAX_H, height - 32));
        int cx = width / 2, cy = height / 2;
        int left = cx - pw / 2, top = cy - ph / 2;
        int right = left + pw, bottom = top + ph;

        cachedLeft = left; cachedTop = top;
        cachedWindowW = pw; cachedWindowH = ph;

        c.getMatrices().push();
        try {
            c.getMatrices().translate(cx, cy, 0);
            c.getMatrices().scale(scale, scale, 1.0f);
            c.getMatrices().translate(-cx, -cy, 0);

            // window chrome
            c.fill(left, top, right, bottom, WINDOW);
            c.fill(left, top, right, top + 1, BORDER);
            c.fill(left, top, left + 1, bottom, BORDER);
            c.fill(right - 1, top, right, bottom, BORDER);
            c.fill(left, bottom - 1, right, bottom, BORDER);

            // sidebar
            int sw = SIDEBAR_W;
            c.fill(left + 1, top + 1, left + sw, bottom - 1, SIDEBAR);
            c.fill(left + sw, top + 1, left + sw + 1, bottom - 1, BORDER);

            c.fill(left + 13, top + 15, left + 16, top + 34, CYAN);
            c.drawText(textRenderer, "skyware", left + 23, top + 14, WHITE, false);
            c.drawText(textRenderer, mono("CLIENT  /  0.1.0"), left + 23, top + 28, MUTED, false);
            c.fill(left + 12, top + 48, left + sw - 12, top + 49, BORDER);

            int ny = top + 62;
            for (String cat : categories) {
                boolean sel = cat.equals(selectedCategory);
                boolean hover = ux >= left + 10 && ux <= left + sw - 10
                        && uy >= ny - 4 && uy <= ny + 20;
                if (sel) {
                    c.fill(left + 10, ny - 4, left + sw - 10, ny + 20, SURFACE_HOVER);
                    c.fill(left + 10, ny - 4, left + 12, ny + 20, CYAN);
                } else if (hover) {
                    c.fill(left + 10, ny - 4, left + sw - 10, ny + 20, SURFACE);
                }
                c.drawText(textRenderer, cat, left + 20, ny + 3,
                        sel ? CYAN : (hover ? WHITE : MUTED), false);
                ny += 29;
            }

            c.fill(left + 12, bottom - 34, left + sw - 12, bottom - 33, BORDER);
            c.drawText(textRenderer, mono("RIGHT SHIFT"), left + 15, bottom - 24, MUTED, false);
            c.drawText(textRenderer, mono("TOGGLE UI"), left + 15, bottom - 13, MUTED, false);

            // main pane
            int x = left + sw + PAD;
            int rr = right - 15;
            c.drawText(textRenderer, selectedCategory.toUpperCase(), x, top + 16, CYAN, false);
            c.drawText(textRenderer, mono("MODULES  /  " + modules.get(selectedCategory).size()),
                    x, top + 30, MUTED, false);
            c.fill(x, top + 44, rr, top + 45, BORDER);

            int listTop = top + 57;
            int listBottom = bottom - 30;
            cachedListTop = listTop; cachedListBottom = listBottom;

            int y = listTop - scrollOffset;

            // clip module list to the visible pane
            c.enableScissor(x, listTop, rr, listBottom);

            int contentHeight = 0;
            for (String module : modules.get(selectedCategory)) {
                boolean active = enabled.getOrDefault(module, false);
                int h = (module.equals("Triggerbot") || module.equals("Aimbot")) ? 90 : 39;
                boolean hover = ux >= x && ux <= rr && uy >= y && uy <= y + h
                        && uy >= listTop && uy <= listBottom;

                c.fill(x, y, rr, y + h, hover ? SURFACE_HOVER : SURFACE);
                c.fill(x, y, x + 1, y + h, active ? CYAN : BORDER);
                c.drawText(textRenderer, module, x + 10, y + 7, WHITE, false);

                if (module.equals("Triggerbot")) {
                    c.drawText(textRenderer, mono("CPS: " + (int) Triggerbot.cps), x + 10, y + 25, MUTED, false);
                    drawButton(c, x + 80,  y + 22, 20, 12, "-", ux, uy);
                    drawButton(c, x + 105, y + 22, 20, 12, "+", ux, uy);
                    c.drawText(textRenderer, mono("DLY: " + (int) Triggerbot.delay + "ms"), x + 10, y + 45, MUTED, false);
                    drawButton(c, x + 80,  y + 42, 20, 12, "-", ux, uy);
                    drawButton(c, x + 105, y + 42, 20, 12, "+", ux, uy);
                    drawToggle(c, x + 10,  y + 65, 45, 12, "Players",  Triggerbot.targetPlayers,  ux, uy);
                    drawToggle(c, x + 60,  y + 65, 40, 12, "Mobs",     Triggerbot.targetMobs,     ux, uy);
                    drawToggle(c, x + 105, y + 65, 55, 12, "Entities", Triggerbot.targetEntities, ux, uy);
                } else if (module.equals("Aimbot")) {
                    c.drawText(textRenderer, mono("SMTH: " + (int) Aimbot.smoothness + "%"), x + 10, y + 25, MUTED, false);
                    drawButton(c, x + 80,  y + 22, 20, 12, "-", ux, uy);
                    drawButton(c, x + 105, y + 22, 20, 12, "+", ux, uy);
                    c.drawText(textRenderer, mono("FOV: " + (int) Aimbot.fov), x + 10, y + 45, MUTED, false);
                    drawButton(c, x + 80,  y + 42, 20, 12, "-", ux, uy);
                    drawButton(c, x + 105, y + 42, 20, 12, "+", ux, uy);
                    drawToggle(c, x + 10,  y + 65, 45, 12, "Players",  Aimbot.targetPlayers,  ux, uy);
                    drawToggle(c, x + 60,  y + 65, 40, 12, "Mobs",     Aimbot.targetMobs,     ux, uy);
                    drawToggle(c, x + 105, y + 65, 55, 12, "Entities", Aimbot.targetEntities, ux, uy);
                } else {
                    c.drawText(textRenderer, mono("CLIENT DISPLAY"), x + 10, y + 22, MUTED, false);
                }

                int tx = rr - 37, ty = y + 12;
                c.fill(tx, ty, tx + 25, ty + 13, active ? 0xFF16485A : 0xFF263345);
                int kx = active ? tx + 14 : tx + 2;
                c.fill(kx, ty + 2, kx + 9, ty + 11, active ? CYAN : 0xFF8796A8);

                y += h + 8;
                contentHeight = y - listTop;
            }

            c.disableScissor();
            cachedContentHeight = contentHeight;

            // footer
            c.drawText(textRenderer, mono("SKYWARE  /  MODULE SETTINGS"), x, bottom - 17, MUTED, false);
        } finally {
            c.getMatrices().pop();
        }

        if (closingAt >= 0L && now - closingAt >= CLOSE_MS) {
            MinecraftClient.getInstance().setScreen(null);
        }
    }

    @Override
    public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {
        c.fill(0, 0, width, height, BACKDROP);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false; // Escape is handled by keyPressed to run the close animation
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (cachedContentHeight <= 0) return false;
        int visible = Math.max(1, cachedListBottom - cachedListTop);
        int maxScroll = Math.max(0, cachedContentHeight - visible + 8);
        if (maxScroll <= 0) return false;
        scrollOffset = (int) Math.max(0, Math.min(maxScroll, scrollOffset - vertical * 16.0));
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (closingAt >= 0L) return super.mouseClicked(mouseX, mouseY, button);

        long now = System.currentTimeMillis();
        double[] m = logicalMouse(mouseX, mouseY, now);
        double ux = m[0], uy = m[1];

        int pw = cachedWindowW, ph = cachedWindowH;
        int l = cachedLeft, t = cachedTop;
        int sw = SIDEBAR_W;

        // click outside the window closes it
        if (ux < l || ux > l + pw || uy < t || uy > t + ph) {
            requestClose();
            return true;
        }

        // sidebar categories
        int ny = t + 62;
        for (String cat : categories) {
            if (ux >= l + 10 && ux <= l + sw - 10 && uy >= ny - 4 && uy <= ny + 20) {
                selectedCategory = cat;
                scrollOffset = 0;
                return true;
            }
            ny += 29;
        }

        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        int x = l + sw + PAD;
        int rr = l + pw - 15;
        int y = cachedListTop - scrollOffset;

        for (String module : modules.get(selectedCategory)) {
            int h = (module.equals("Triggerbot") || module.equals("Aimbot")) ? 90 : 39;

            if (ux >= x && ux <= rr && uy >= y && uy <= y + h
                    && uy >= cachedListTop && uy <= cachedListBottom) {

                boolean handledSetting = false;

                if (module.equals("Triggerbot")) {
                    if (hit(ux, uy, x + 80,  y + 22, 20, 12))  { Triggerbot.cps = clamp(Triggerbot.cps - 1.0f, 1.0f, 20.0f); handledSetting = true; }
                    else if (hit(ux, uy, x + 105, y + 22, 20, 12)) { Triggerbot.cps = clamp(Triggerbot.cps + 1.0f, 1.0f, 20.0f); handledSetting = true; }
                    else if (hit(ux, uy, x + 80,  y + 42, 20, 12))  { Triggerbot.delay = clamp(Triggerbot.delay - 10.0f, 0.0f, 2000.0f); handledSetting = true; }
                    else if (hit(ux, uy, x + 105, y + 42, 20, 12)) { Triggerbot.delay = clamp(Triggerbot.delay + 10.0f, 0.0f, 2000.0f); handledSetting = true; }
                    else if (hit(ux, uy, x + 10,  y + 65, 45, 12))  { Triggerbot.targetPlayers = !Triggerbot.targetPlayers; handledSetting = true; }
                    else if (hit(ux, uy, x + 60,  y + 65, 40, 12))  { Triggerbot.targetMobs = !Triggerbot.targetMobs; handledSetting = true; }
                    else if (hit(ux, uy, x + 105, y + 65, 55, 12)) { Triggerbot.targetEntities = !Triggerbot.targetEntities; handledSetting = true; }
                } else if (module.equals("Aimbot")) {
                    if (hit(ux, uy, x + 80,  y + 22, 20, 12))  { Aimbot.smoothness = clamp(Aimbot.smoothness - 5.0f, 1.0f, 100.0f); handledSetting = true; }
                    else if (hit(ux, uy, x + 105, y + 22, 20, 12)) { Aimbot.smoothness = clamp(Aimbot.smoothness + 5.0f, 1.0f, 100.0f); handledSetting = true; }
                    else if (hit(ux, uy, x + 80,  y + 42, 20, 12))  { Aimbot.fov = clamp(Aimbot.fov - 5.0f, 10.0f, 180.0f); handledSetting = true; }
                    else if (hit(ux, uy, x + 105, y + 42, 20, 12)) { Aimbot.fov = clamp(Aimbot.fov + 5.0f, 10.0f, 180.0f); handledSetting = true; }
                    else if (hit(ux, uy, x + 10,  y + 65, 45, 12))  { Aimbot.targetPlayers = !Aimbot.targetPlayers; handledSetting = true; }
                    else if (hit(ux, uy, x + 60,  y + 65, 40, 12))  { Aimbot.targetMobs = !Aimbot.targetMobs; handledSetting = true; }
                    else if (hit(ux, uy, x + 105, y + 65, 55, 12)) { Aimbot.targetEntities = !Aimbot.targetEntities; handledSetting = true; }
                }

                if (handledSetting) {
                    saveStates();
                    return true;
                }

                // otherwise, toggle the module itself
                boolean was = enabled.getOrDefault(module, false);
                enabled.put(module, !was);
                if (module.equals("Triggerbot")) Triggerbot.enabled = !was;
                if (module.equals("Aimbot"))     Aimbot.enabled = !was;
                saveStates();
                SkywareNotifications.show(module + (!was ? " enabled" : " disabled"));
                return true;
            }

            y += h + 8;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static boolean hit(double ux, double uy, int x, int y, int w, int h) {
        return ux >= x && ux <= x + w && uy >= y && uy <= y + h;
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            requestClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    protected void applyBlur() {
        // no blur — keeps the UI crisp over the game world
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    // tiny local clamp util so we don't depend on MathHelper here
    private static final class MathHelperClamp {
        private MathHelperClamp() {}
        static float clamp01(float v) {
            return v < 0.0f ? 0.0f : (v > 1.0f ? 1.0f : v);
        }
    }
}
