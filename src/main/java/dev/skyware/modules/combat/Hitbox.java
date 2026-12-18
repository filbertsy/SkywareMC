package dev.skyware.modules.combat;

import dev.skyware.mixin.HitboxState;
import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;

public final class Hitbox extends SkywareModule {

    private final Setting size = slider("size", "Hitbox Size", 1.0f, 0.5f, 2.0f, 0.1f);

    public Hitbox() { super("hitbox", "Hitbox", "Combat"); }

    @Override
    protected void onDisable() { HitboxState.scale = 1.0f; }

    @Override
    public void tick(MinecraftClient client) {
        HitboxState.scale = size.getFloat();
    }
}
