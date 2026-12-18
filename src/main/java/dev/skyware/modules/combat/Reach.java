package dev.skyware.modules.combat;

import dev.skyware.state.ReachState;
import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;

public final class Reach extends SkywareModule {

    private final Setting range = slider("range", "Reach", 3.5f, 3.0f, 6.0f, 0.1f);

    public Reach() { super("reach", "Reach", "Combat"); }

    @Override
    protected void onDisable() { ReachState.extraRange = 0f; }

    @Override
    public void tick(MinecraftClient client) {
        float extra = Math.max(0f, range.getFloat() - 3.0f);
        ReachState.extraRange = extra;
    }
}
