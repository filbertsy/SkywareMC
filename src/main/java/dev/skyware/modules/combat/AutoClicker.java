package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;

public final class AutoClicker extends SkywareModule {

    private final Setting cpsLeft  = slider("cpsLeft", "Left CPS", 10f, 1f, 20f, 1f);
    private final Setting cpsRight = slider("cpsRight", "Right CPS", 10f, 1f, 20f, 1f);
    private final Setting onlyCrit = bool("onlyCrit", "Only Critical", false);

    private long lastLeft = 0L;
    private long lastRight = 0L;

    public AutoClicker() { super("autoclicker", "AutoClicker", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null) return;
        if (onlyCrit.getBool() && client.player.isOnGround()) return;
        long now = System.currentTimeMillis();

        long leftInterval  = (long) (1000.0 / Math.max(1f, cpsLeft.getFloat()));
        long rightInterval = (long) (1000.0 / Math.max(1f, cpsRight.getFloat()));

        if (client.options.attackKey.isPressed() && now - lastLeft >= leftInterval) {
            client.options.attackKey.setPressed(true);
            lastLeft = now;
        }
        if (client.options.useKey.isPressed() && now - lastRight >= rightInterval) {
            client.options.useKey.setPressed(true);
            lastRight = now;
        }
    }
}
