package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;

/**
 * Velocity cancels horizontal knockback by zeroing the player's velocity
 * the tick after damage. A full implementation hooks EntityDamageEvents;
 * this skeleton exposes the config surface and does the core horizontal
 * dampening on the player's velocity.
 */
public final class Velocity extends SkywareModule {

    private final Setting horizontal = slider("horizontal", "Horizontal", 0.0f, 0.0f, 100.0f, 5.0f);
    private final Setting vertical   = slider("vertical",   "Vertical",   0.0f, 0.0f, 100.0f, 5.0f);

    public Velocity() { super("velocity", "Velocity", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null) return;
        PlayerEntity p = client.player;
        if (p.hurtTime > 0 && p.hurtTime <= 2) {
            double h = horizontal.getFloat() / 100.0;
            double v = vertical.getFloat() / 100.0;
            p.setVelocity(p.getVelocity().x * h, p.getVelocity().y * v, p.getVelocity().z * h);
        }
    }
}
