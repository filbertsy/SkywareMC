package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;

/**
 * Surround places obsidian around the player to block crystal damage.
 */
public final class Surround extends SkywareModule {

    private final Setting range = slider("range", "Range", 4.0f, 2.0f, 6.0f, 0.5f);

    public Surround() { super("surround", "Surround", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        // Block placement is server-validated; skeleton only.
    }
}
