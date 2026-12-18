package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;

/**
 * BedAura finds beds and right-clicks them in the Nether/End where
 * they explode. Server-validated placement/interaction.
 */
public final class BedAura extends SkywareModule {

    private final Setting range = slider("range", "Range", 5.0f, 2.0f, 8.0f, 0.5f);

    public BedAura() { super("bedaura", "BedAura", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        // Block scanning + interaction is server-validated; skeleton only.
    }
}
