package dev.skyware.modules;

import dev.skyware.modules.combat.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Registers every module in the client. */
public final class ModuleRegistry {

    private static final List<SkywareModule> ALL = new ArrayList<>();
    private static final Map<String, List<SkywareModule>> BY_CATEGORY = new LinkedHashMap<>();

    private ModuleRegistry() {}

    public static void registerAll() {
        if (!ALL.isEmpty()) return;

        // ---- Combat ----
        add(new KillAura());
        add(new AutoClicker());
        add(new AimbotModule());
        add(new TriggerbotModule());
        add(new Reach());
        add(new Velocity());
        add(new Criticals());
        add(new AutoBlock());
        add(new AutoWeapon());
        add(new AutoTotem());
        add(new AutoArmor());
        add(new CrystalAura());
        add(new AnchorAura());
        add(new BedAura());
        add(new AutoTrap());
        add(new AutoWeb());
        add(new Surround());
        add(new Hitbox());
        add(new Backtrack());
        add(new KeepSprint());
        add(new SuperKnockback());
        add(new AutoRod());
        add(new ProjectileAimbot());
        add(new AutoShield());

        // ---- movement / player / visuals / world ----
        add(new Placeholder("movement_hud", "Movement HUD", "Movement"));
        add(new Placeholder("sprint_status", "Sprint Status", "Movement"));
        add(new Placeholder("coordinates", "Coordinates", "Player"));
        add(new Placeholder("session_info", "Session Info", "Player"));
        add(new Placeholder("crosshair", "Crosshair", "Visuals"));
        add(new Placeholder("keystrokes", "Keystrokes", "Visuals"));
        add(new Placeholder("fps_display", "FPS Display", "Visuals"));
        add(new Placeholder("world_info", "World Information", "World"));
        add(new Placeholder("time_display", "Time Display", "World"));
    }

    private static void add(SkywareModule m) {
        ALL.add(m);
        BY_CATEGORY.computeIfAbsent(m.category, k -> new ArrayList<>()).add(m);
    }

    public static List<SkywareModule> all() { return ALL; }
    public static List<SkywareModule> byCategory(String category) {
        return BY_CATEGORY.getOrDefault(category, List.of());
    }
    public static List<String> categories() { return new ArrayList<>(BY_CATEGORY.keySet()); }
    public static SkywareModule byId(String id) {
        for (SkywareModule m : ALL) if (m.id.equals(id)) return m;
        return null;
    }

    public static final class Placeholder extends SkywareModule {
        public Placeholder(String id, String name, String category) { super(id, name, category); }
        @Override public void tick(net.minecraft.client.MinecraftClient client) {}
    }
}
