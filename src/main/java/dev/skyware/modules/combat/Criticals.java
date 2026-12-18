package dev.skyware.modules.combat;

import dev.skyware.state.CriticalsState;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;

public final class Criticals extends SkywareModule {

    public Criticals() { super("criticals", "Criticals", "Combat"); }

    @Override
    protected void onDisable() { CriticalsState.forceCriticalNextAttack = false; }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null) return;
        if (client.options.attackKey.isPressed() && client.player.isOnGround()) {
            CriticalsState.forceCriticalNextAttack = true;
        }
    }
}
