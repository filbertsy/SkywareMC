package dev.skyware.gui;

import dev.skyware.modules.ModuleRegistry;
import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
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
import java.util.List;
import java.util.Properties;

public final class SkywareClickGui extends Screen {

    private static final int BACKDROP      = 0xFF050A12;
    private static final int WINDOW        = 0xFF0B111D;
    private static final int SIDEBAR       = 0xFF090F19;
    private static final int SURFACE       = 0xFF111B2A;
    private static final int SURFACE_HOVER = 0xFF17263A;
    private static final int BORDER        = 0xFF202E40;
    private static final int CYAN          = 0xFF56D9F5;
    private static final int WHITE         = 0xFFE8F0FA;
    private static final int MUTED         = 0xFF7F91A8;

    private static final long OPEN_MS = 240L, CLOSE_MS = 190L;
    private static final int WINDOW_MAX_W = 472, WINDOW_MAX_H = 420;
    private static final int SIDEBAR_W = 116, PAD = 19;

    private String selectedCategory = "Combat";
    private long openedAt = -1L;
    private long closingAt = -1L;
    private int scrollOffset = 0;

    private int cachedLeft, cachedTop, cachedWindowW, cachedWindowH;
    private int cachedListTop, cachedListBottom, cachedContentHeight;

    public SkywareClickGui() {
        super(Text.literal("Skyware"));
        List<String> cats = ModuleRegistry.categories();
        if (!cats.isEmpty() && !cats.contains(selectedCategory)) selectedCategory = cats.get(0);
        loadStates();
    }

    public boolean isClosing() { return closingAt >= 0L; }
    public void requestClose() { if (closingAt < 0L) closingAt = System.currentTimeMillis(); }

    // ---- animation ----

    private static float clamp01(float v) { return v < 0 ? 0 : (v > 1 ? 1 : v); }
    private static float easeOut(float v) { float t = clamp01(v); return 1f - (float) Math.pow(1 - t, 3); }

    private float currentScale(long now) {
        if (openedAt < 0L) return 0.965f;
        float open = easeOut((now - openedAt) / (float) OPEN_MS);
        float vis = closingAt < 0L ? open : 1f - easeOut((now - closingAt) / (float) CLOSE_MS);
        return 0.965f + 0.035f * vis;
    }

    private double[] logicalMouse(double mx, double my, long now) {
        float s = currentScale(now);
        double cx = width / 2.0, cy = height / 2.0;
        return new double[]{(mx - cx) / s + cx, (my - cy) / s + cy};
    }

    // ---- config ----

    private static Path statePath() {
        return MinecraftClient.getInstance().runDirectory.toPath()
                .resolve("config").resolve("skyware.properties");
    }

    private void loadStates() {
        Path path = statePath();
        if (!Files.isRegularFile(path)) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(path)) { p.load(in); }
        catch (IOException e) { System.err.println("[Skyware] load: " + e.getMessage()); return; }

        for (SkywareModule m : ModuleRegistry.all()) {
            String enabledKey = "module." + m.id + ".enabled";
            String v = p.getProperty(enabledKey);
            if (v != null) m.setEnabled(v.equalsIgnoreCase("true"));
            for (Setting s : m.settings) {
                String key = "module." + m.id + "." + s.key;
                String sv = p.getProperty(key);
                if (sv == null) continue;
                try {
                    switch (s.type) {
                        case BOOL -> s.setBool(sv.equalsIgnoreCase("true"));
                        case FLOAT -> s.setFloat(Float.parseFloat(sv));
                        case INT -> s.setInt(Integer.parseInt(sv));
                    }
                } catch (NumberFormatException ignored) {}
            }
        }
    }

    private void saveStates() {
        Path path = statePath();
        Properties p = new Properties();
        for (SkywareModule m : ModuleRegistry.all()) {
            p.setProperty("module." + m.id + ".enabled", Boolean.toString(m.isEnabled()));
            for (Setting s : m.settings) {
                String key = "module." + m.id + "." + s.key;
                switch (s.type) {
                    case BOOL -> p.setProperty(key, Boolean.toString(s.getBool()));
                    case FLOAT -> p.setProperty(key, Float.toString(s.getFloat()));
                    case INT -> p.setProperty(key, Integer.toString(s.getInt()));
                }
            }
        }
        try {
            Files.createDirectories(path.getParent());
            try (OutputStream out = Files.newOutputStream(path)) { p.store(out, "Skyware module states"); }
        } catch (IOException e) { System.err.println("[Skyware] save: " + e.getMessage()); }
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
        int left = cx - pw / 2, top = cy - ph / 2, right = left + pw, bottom = top + ph;

        cachedLeft = left; cachedTop = top; cachedWindowW = pw; cachedWindowH = ph;

        c.getMatrices().push();
        try {
            c.getMatrices().translate(cx, cy, 0);
            c.getMatrices().scale(scale, scale, 1f);
            c.getMatrices().translate(-cx, -cy, 0);

            c.fill(left, top, right, bottom, WINDOW);
            c.fill(left, top, right, top + 1, BORDER);
            c.fill(left, top, left + 1, bottom, BORDER);
            c.fill(right - 1, top, right, bottom, BORDER);
            c.fill(left, bottom - 1, right, bottom, BORDER);

            int sw = SIDEBAR_W;
            c.fill(left + 1, top + 1, left + sw, bottom - 1, SIDEBAR);
            c.fill(left + sw, top + 1, left + sw + 1, bottom - 1, BORDER);

            c.fill(left + 13, top + 15, left + 16, top + 34, CYAN);
            c.drawText(textRenderer, "skyware", left + 23, top + 14, WHITE, false);
            c.drawText(textRenderer, mono("CLIENT  /  0.1.0"), left + 23, top + 28, MUTED, false);
            c.fill(left + 12, top + 48, left + sw - 12, top + 49, BORDER);

            int ny = top + 62;
            for (String cat : ModuleRegistry.categories()) {
                boolean sel = cat.equals(selectedCategory);
                boolean hover = ux >= left + 10 && ux <= left + sw - 10 && uy >= ny - 4 && uy <= ny + 20;
                if (sel) {
                    c.fill(left + 10, ny - 4, left + sw - 10, ny + 20, SURFACE_HOVER);
                    c.fill(left + 10, ny - 4, left + 12, ny + 20, CYAN);
                } else if (hover) c.fill(left + 10, ny - 4, left + sw - 10, ny + 20, SURFACE);
                c.drawText(textRenderer, cat, left + 20, ny + 3, sel ? CYAN : (hover ? WHITE : MUTED), false);
                ny += 29;
            }

            c.fill(left + 12, bottom - 34, left + sw - 12, bottom - 33, BORDER);
            c.drawText(textRenderer, mono("RIGHT SHIFT"), left + 15, bottom - 24, MUTED, false);
            c.drawText(textRenderer, mono("TOGGLE UI"), left + 15, bottom - 13, MUTED, false);

            int x = left + sw + PAD;
            int rr = right - 15;
            List<SkywareModule> mods = ModuleRegistry.byCategory(selectedCategory);

            c.drawText(textRenderer, selectedCategory.toUpperCase(), x, top + 16, CYAN, false);
            c.drawText(textRenderer, mono("MODULES  /  " + mods.size()), x, top + 30, MUTED, false);
            c.fill(x, top + 44, rr, top + 45, BORDER);

            int listTop = top + 57;
            int listBottom = bottom - 30;
            cachedListTop = listTop; cachedListBottom = listBottom;

            int y = listTop - scrollOffset;
            c.enableScissor(x, listTop, rr, listBottom);

            int contentHeight = 0;
            for (SkywareModule m2 : mods) {
                int h = 24 + m2.settings.size() * 14;
                if (m2.settings.isEmpty()) h = 24;
                boolean active = m2.isEnabled();
                boolean hover = ux >= x && ux <= rr && uy >= y && uy <= y + h
                        && uy >= listTop && uy <= listBottom;

                c.fill(x, y, rr, y + h, hover ? SURFACE_HOVER : SURFACE);
                c.fill(x, y, x + 1, y + h, active ? CYAN : BORDER);
                c.drawText(textRenderer, m2.name, x + 10, y + 7, WHITE, false);

                // enable/disable toggle on the right
                int tx = rr - 32, ty = y + 6;
                c.fill(tx, ty, tx + 24, ty + 12, active ? 0xFF16485A : 0xFF263345);
                int kx = active ? tx + 13 : tx + 2;
                c.fill(kx, ty + 2, kx + 9, ty + 10, active ? CYAN : 0xFF8796A8);

                // settings rows
                int sy = y + 22;
                for (Setting s : m2.settings) {
                    c.drawText(textRenderer, mono(s.label), x + 10, sy, MUTED, false);
                    String value = s.displayValue();
                    int vw = textRenderer.getWidth(value);
                    c.drawText(textRenderer, mono(value), rr - 10 - vw, sy, WHITE, false);

                    if (s.type != Setting.Type.BOOL) {
                        int bx = rr - 10 - vw - 26;
                        drawButton(c, bx, sy - 2, 11, 10, "-", ux, uy);
                        drawButton(c, bx + 13, sy - 2, 11, 10, "+", ux, uy);
                    }
                    sy += 14;
                }

                y += h + 6;
                contentHeight += h + 6;
            }

            c.disableScissor();
            cachedContentHeight = Math.max(0, contentHeight - (mods.isEmpty() ? 0 : 6));

            // Visible scrollbar so the full module list is discoverable.
            int visibleHeight = Math.max(1, listBottom - listTop);
            int maxScroll = Math.max(0, contentHeight - visibleHeight);
            if (maxScroll > 0) {
                int trackX = rr - 2;
                int thumbHeight = Math.max(18, visibleHeight * visibleHeight / Math.max(visibleHeight, contentHeight));
                int thumbTravel = visibleHeight - thumbHeight;
                int thumbY = listTop + (int) ((scrollOffset / (double) maxScroll) * thumbTravel);
                c.fill(trackX, listTop, trackX + 2, listBottom, BORDER);
                c.fill(trackX, thumbY, trackX + 2, thumbY + thumbHeight, CYAN);
            }

            c.drawText(textRenderer, mono("SKYWARE  /  MODULE SETTINGS"), x, bottom - 17, MUTED, false);
        } finally {
            c.getMatrices().pop();
        }

        if (closingAt >= 0L && now - closingAt >= CLOSE_MS) {
            MinecraftClient.getInstance().setScreen(null);
        }
    }

    @Override public void renderBackground(DrawContext c, int mx, int my, float d) { c.fill(0, 0, width, height, BACKDROP); }
    @Override public boolean shouldCloseOnEsc() { return false; }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        if (cachedContentHeight <= 0) return false;
        double[] mouse = logicalMouse(mx, my, System.currentTimeMillis());
        int x = cachedLeft + SIDEBAR_W + PAD;
        int right = cachedLeft + cachedWindowW - 15;
        if (mouse[0] < x || mouse[0] > right
                || mouse[1] < cachedListTop || mouse[1] > cachedListBottom) return false;

        int visible = Math.max(1, cachedListBottom - cachedListTop);
        int maxScroll = Math.max(0, cachedContentHeight - visible);
        if (maxScroll <= 0) return false;
        scrollOffset = (int) Math.max(0, Math.min(maxScroll, scrollOffset + vertical * 16));
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (closingAt >= 0L) return super.mouseClicked(mouseX, mouseY, button);
        long now = System.currentTimeMillis();
        double[] m = logicalMouse(mouseX, mouseY, now);
        double ux = m[0], uy = m[1];

        if (ux < cachedLeft || ux > cachedLeft + cachedWindowW
                || uy < cachedTop || uy > cachedTop + cachedWindowH) {
            requestClose();
            return true;
        }

        int ny = cachedTop + 62;
        for (String cat : ModuleRegistry.categories()) {
            if (ux >= cachedLeft + 10 && ux <= cachedLeft + SIDEBAR_W - 10
                    && uy >= ny - 4 && uy <= ny + 20) {
                selectedCategory = cat;
                scrollOffset = 0;
                return true;
            }
            ny += 29;
        }

        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        int x = cachedLeft + SIDEBAR_W + PAD;
        int rr = cachedLeft + cachedWindowW - 15;
        int y = cachedListTop - scrollOffset;

        for (SkywareModule mod : ModuleRegistry.byCategory(selectedCategory)) {
            int h = 24 + mod.settings.size() * 14;
            if (mod.settings.isEmpty()) h = 24;

            if (ux >= x && ux <= rr && uy >= y && uy <= y + h
                    && uy >= cachedListTop && uy <= cachedListBottom) {

                // settings first
                int sy = y + 22;
                for (Setting s : mod.settings) {
                    String value = s.displayValue();
                    int vw = textRenderer.getWidth(value);

                    if (s.type == Setting.Type.BOOL) {
                        if (hit(ux, uy, rr - 10 - vw - 4, sy - 2, vw + 4, 10)) {
                            s.setBool(!s.getBool());
                            saveStates();
                            return true;
                        }
                    } else {
                        int bx = rr - 10 - vw - 26;
                        if (hit(ux, uy, bx, sy - 2, 11, 10)) {
                            s.adjustDown();
                            saveStates();
                            return true;
                        } else if (hit(ux, uy, bx + 13, sy - 2, 11, 10)) {
                            s.adjust(1f);
                            saveStates();
                            return true;
                        }
                    }
                    sy += 14;
                }

                // module enable toggle on the right
                int tx = rr - 32, ty = y + 6;
                if (hit(ux, uy, tx, ty, 24, 12)) {
                    mod.toggle();
                    saveStates();
                    SkywareNotifications.show(mod.name + (mod.isEnabled() ? " enabled" : " disabled"));
                    return true;
                }

                // clicking the module name row also toggles
                if (hit(ux, uy, x, y, rr - x, 20)) {
                    mod.toggle();
                    saveStates();
                    SkywareNotifications.show(mod.name + (mod.isEnabled() ? " enabled" : " disabled"));
                    return true;
                }
            }
            y += h + 6;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static boolean hit(double ux, double uy, int x, int y, int w, int h) {
        return ux >= x && ux <= x + w && uy >= y && uy <= y + h;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            requestClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override protected void applyBlur() {}
    @Override public boolean shouldPause() { return false; }
}
