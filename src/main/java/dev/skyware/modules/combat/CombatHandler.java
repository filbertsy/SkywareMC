package dev.skyware.modules.combat;

import dev.skyware.modules.ModuleRegistry;
import dev.skyware.modules.SkywareModule;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;

import java.util.Comparator;
import java.util.List;

/**
 * Runs combat modules each client tick, in priority order so survival
 * modules (AutoTotem, AutoArmor) fire before offensive ones.
 */
public final class CombatHandler {

    private static final List<String> PRIORITY = List.of(
            "autototem", "autoarmor", "autoblock", "autoshield", "velocity", "criticals",
            "reach", "keepSprint", "superknockback", "autoweapon",
            "crystalaura", "anchoraura", "bedaura", "surround", "autotrap", "autoweb",
            "autoclicker", "killaura", "aimbot", "triggerbot",
            "autorod", "projectileaimbot", "hitbox", "backtrack"
    );

    private CombatHandler() {}

    public static void initialize() {
        ClientTickEvents.END_CLIENT_TICK.register(CombatHandler::tick);
    }

    private static void tick(MinecraftClient client) {
        if (client == null || client.player == null) return;
        for (SkywareModule module : ModuleRegistry.all()) {
            if (!module.isEnabled()) continue;
            if (!"Combat".equals(module.category)) continue;
            try {
                module.tick(client);
            } catch (Throwable t) {
                System.err.println("[Skyware] module " + module.id + " threw: " + t);
            }
        }
    }

    public static List<String> priorityOrder() { return PRIORITY; }
}
