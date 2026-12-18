package dev.skyware.modules.combat;

import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;

/**
 * Criticals forces a critical hit by making a tiny jump right before
 * an attack lands. Full vanilla criticals require the player to be
 * falling; this module triggers a short hop when an attack is about
 * to connect.
 */
public final class Criticals extends SkywareModule {

    public Criticals() { super("criticals", "Criticals", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null) return;
        if (!client.player.isOnGround()) return;
        // Small upward impulse to begin a falling motion. The actual
        // attack still has to be issued by the player or KillAura.
        if (client.options.attackKey.isPressed()) {
            client.player.setVelocity(client.player.getVelocity().x, 0.2, client.player.getVelocity().z);
        }
    }
}
