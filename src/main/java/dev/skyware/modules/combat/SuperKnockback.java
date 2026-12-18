package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;

/**
 * SuperKnockback buffers sprint attacks to maximise knockback.
 * Skeleton exposes the config surface.
 */
public final class SuperKnockback extends SkywareModule {

    private final Setting damage = slider("damage", "Damage Boost", 1.0f, 0.5f, 2.0f, 0.1f);

    public SuperKnockback() { super("superknockback", "SuperKnockback", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        // Knockback is server-side; skeleton only.
    }
}
