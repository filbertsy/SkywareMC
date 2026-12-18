package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;

/**
 * Hitbox expands target hitboxes client-side to make them easier to hit.
 * Only affects rendering and client-side raycasts; server hit detection
 * is unchanged.
 */
public final class Hitbox extends SkywareModule {

    private final Setting size = slider("size", "Hitbox Size", 1.0f, 0.5f, 2.0f, 0.1f);

    public Hitbox() { super("hitbox", "Hitbox", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        // Client-side hitbox scaling is handled by the renderer / raycast hook.
        // Skeleton exposes the config surface.
    }

    public float getSize() { return size.getFloat(); }
}
