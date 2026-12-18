package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;

/**
 * AutoBlock holds right-click when a sword or shield is in the offhand,
 * blocking incoming damage. Toggle-able; fires only when an enemy is
 * within melee range.
 */
public final class AutoBlock extends SkywareModule {

    private final Setting range = slider("range", "Range", 4.0f, 2.0f, 6.0f, 0.1f);

    public AutoBlock() { super("autoblock", "AutoBlock", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        boolean holdingShield = client.player.getOffHandStack().isOf(Items.SHIELD)
                || client.player.getMainHandStack().isOf(Items.SHIELD);
        if (!holdingShield) return;
        boolean enemyNear = CombatUtil.findTarget(client, 360f, range.getFloat(), true, true, false) != null;
        client.options.useKey.setPressed(enemyNear);
    }
}
