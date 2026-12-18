package dev.skyware.modules.combat;

import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;

/**
 * KeepSprint prevents the player's sprint from dropping when an attack
 * lands. In 1.21.4 sprint state is client-side; this reasserts it after
 * an attack.
 */
public final class KeepSprint extends SkywareModule {

    public KeepSprint() { super("keepsprint", "KeepSprint", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null) return;
        if (client.player.isSprinting()) return;
        if (client.player.input != null && client.player.input.playerInput.forward()) {
            client.player.setSprinting(true);
        }
    }
}
