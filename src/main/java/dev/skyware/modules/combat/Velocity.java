package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

public final class Velocity extends SkywareModule {

    private static volatile boolean active = false;
    private static volatile float horizontal = 0f;
    private static volatile float vertical = 0f;

    private final Setting horizontalSlider = slider("horizontal", "Horizontal", 0.0f, 0.0f, 100.0f, 5.0f);
    private final Setting verticalSlider   = slider("vertical",   "Vertical",   0.0f, 0.0f, 100.0f, 5.0f);

    public Velocity() { super("velocity", "Velocity", "Combat"); }

    public static boolean isActive() { return active; }

    @Override
    protected void onEnable() { active = true; }
    @Override
    protected void onDisable() { active = false; }

    @Override
    public void tick(MinecraftClient client) {
        horizontal = horizontalSlider.getFloat() / 100.0f;
        vertical   = verticalSlider.getFloat() / 100.0f;
    }

    public static void applyTo(ClientPlayerEntity player) {
        if (player == null) return;
        if (player.hurtTime <= 0 || player.hurtTime > 2) return;
        player.setVelocity(
                player.getVelocity().x * horizontal,
                player.getVelocity().y * vertical,
                player.getVelocity().z * horizontal);
    }
}
