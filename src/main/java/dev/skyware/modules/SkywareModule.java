package dev.skyware.modules;

import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.List;

/** Base class for every Skyware module. */
public abstract class SkywareModule {

    public final String id;
    public final String name;
    public final String category;
    public final List<Setting> settings = new ArrayList<>();

    private boolean enabled;

    protected SkywareModule(String id, String name, String category) {
        this.id = id;
        this.name = name;
        this.category = category;
    }

    public boolean isEnabled() { return enabled; }

    public void setEnabled(boolean value) {
        if (this.enabled == value) return;
        this.enabled = value;
        if (value) onEnable();
        else onDisable();
    }

    public void toggle() { setEnabled(!enabled); }

    protected void onEnable() {}
    protected void onDisable() {}

    /** Called every client tick while enabled. */
    public abstract void tick(MinecraftClient client);

    protected Setting bool(String key, String label, boolean def) {
        Setting s = Setting.bool(key, label, def);
        settings.add(s);
        return s;
    }

    protected Setting slider(String key, String label, float def, float min, float max, float step) {
        Setting s = Setting.floatSlider(key, label, def, min, max, step);
        settings.add(s);
        return s;
    }

    protected Setting intSlider(String key, String label, int def, int min, int max) {
        Setting s = Setting.intSlider(key, label, def, min, max);
        settings.add(s);
        return s;
    }
}
