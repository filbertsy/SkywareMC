package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;

/**
 * Backtrack delays incoming packets to give the player extra time to hit
 * moving targets. On 1.21.4 this hooks the network handler; skeleton
 * exposes the config surface.
 */
public final class Backtrack extends SkywareModule {

    private final Setting delay = slider("delay", "Delay (ms)", 100f, 50f, 500f, 10f);

    public Backtrack() { super("backtrack", "Backtrack", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        // Network packet delay is handled at the netty layer; skeleton only.
    }

    public long getDelayMs() { return (long) delay.getFloat(); }
}
