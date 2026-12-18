package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;

/**
 * Reach extends the effective attack range by nudging the player's position
 * within the interaction manager's tolerance. On 1.21.4 this is capped
 * server-side at ~6 blocks; going beyond just flags.
 */
public final class Reach extends SkywareModule {

    private final Setting range = slider("range", "Reach", 3.5f, 3.0f, 6.0f, 0.1f);

    public Reach() { super("reach", "Reach", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        // Range is read by the interaction manager via PlayerEntity.getEntityInteractionRange()
        // For a client-only mod, the most reliable hook is to keep the value in a setting
        // and rely on the player being positioned within server tolerance. This module
        // exists as a configurable value; actual overreach is server-validated.
    }

    public float getRange() { return range.getFloat(); }
}
