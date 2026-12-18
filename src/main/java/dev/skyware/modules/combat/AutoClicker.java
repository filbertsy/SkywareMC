package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import dev.skyware.mixin.MinecraftClientInvoker;

public final class AutoClicker extends SkywareModule {

    private final Setting cpsLeft = slider("cpsLeft", "Left CPS", 10f, 1f, 20f, 1f);
    private final Setting cpsRight = slider("cpsRight", "Right CPS", 10f, 1f, 20f, 1f);
    private final Setting onlyCrit = bool("onlyCrit", "Only Critical", false);

    private long lastLeft = 0L;

    public AutoClicker() { super("autoclicker", "AutoClicker", "Combat"); }

    @Override
    protected void onDisable() {
        lastLeft = 0L;
    }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null || client.currentScreen != null) {
            lastLeft = 0L;
            return;
        }

        if (!client.options.attackKey.isPressed()) {
            lastLeft = 0L;
            return;
        }

        if (onlyCrit.getBool() && client.player.isOnGround()) return;

        long now = System.nanoTime();
        long interval = (long) (1_000_000_000.0 / Math.max(1f, cpsLeft.getFloat()));

        if (lastLeft == 0L || now - lastLeft >= interval) {
            // doAttack() performs the same attack path as a normal left click.
            // Setting the key's pressed flag again does not create another click.
            ((MinecraftClientInvoker) (Object) client).skyware$invokeDoAttack();
            lastLeft = now;
        }
    }
}
