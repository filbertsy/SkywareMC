package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;

public final class TriggerbotModule extends SkywareModule {

    private final Setting range   = slider("range", "Range", 4.5f, 2.0f, 6.0f, 0.1f);
    private final Setting fov     = slider("fov", "FOV", 15f, 1f, 90f, 1f);
    private final Setting cps     = slider("cps", "CPS", 10f, 1f, 20f, 1f);
    private final Setting players = bool("players", "Players", true);
    private final Setting mobs    = bool("mobs", "Mobs", true);
    private final Setting others  = bool("others", "Others", false);

    private long lastAttack = 0L;

    public TriggerbotModule() { super("triggerbot", "Triggerbot", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        Entity target = CombatUtil.findTarget(client, fov.getFloat(), range.getFloat(),
                players.getBool(), mobs.getBool(), others.getBool());
        if (target == null) return;
        long interval = (long) (1000.0 / Math.max(1f, cps.getFloat()));
        long now = System.currentTimeMillis();
        if (now - lastAttack < interval) return;
        if (CombatUtil.attackIfReady(client, target)) lastAttack = now;
    }
}
