package dev.skyware.modules.combat;

import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

public final class KeepSprint extends SkywareModule {

    private static volatile boolean active = false;

    public KeepSprint() { super("keepsprint", "KeepSprint", "Combat"); }

    public static boolean isActive() { return active; }

    @Override
    protected void onEnable() { active = true; }
    @Override
    protected void onDisable() { active = false; }

    @Override
    public void tick(MinecraftClient client) { /* handled by mixin */ }

    public static void enforce(ClientPlayerEntity player) {
        if (player == null) return;
        if (player.isSprinting()) return;
        if (player.input != null && player.input.playerInput.forward()) {
            player.setSprinting(true);
        }
    }
}
