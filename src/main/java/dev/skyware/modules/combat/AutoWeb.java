package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;

/**
 * AutoWeb places cobwebs on a nearby target to slow them.
 */
public final class AutoWeb extends SkywareModule {

    private final Setting range = slider("range", "Range", 5.0f, 2.0f, 8.0f, 0.5f);

    public AutoWeb() { super("autoweb", "AutoWeb", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        // Block placement is server-validated; skeleton only.
    }
}
