package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;

public final class AimbotModule extends SkywareModule {

    private final Setting range   = slider("range", "Range", 6.0f, 2.0f, 10.0f, 0.5f);
    private final Setting fov     = slider("fov", "FOV", 90f, 10f, 360f, 5f);
    private final Setting speed   = slider("speed", "Aim Speed", 0.5f, 0.05f, 1.0f, 0.05f);
    private final Setting players = bool("players", "Players", true);
    private final Setting mobs    = bool("mobs", "Mobs", true);
    private final Setting others  = bool("others", "Others", false);

    public AimbotModule() { super("aimbot", "Aimbot", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        Entity target = CombatUtil.findTarget(client, fov.getFloat(), range.getFloat(),
                players.getBool(), mobs.getBool(), others.getBool());
        if (target != null) CombatUtil.aimAt(client, target, speed.getFloat());
    }
}
