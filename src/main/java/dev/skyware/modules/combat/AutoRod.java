package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.item.FishingRodItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;

/**
 * AutoRod switches to a fishing rod and casts it at a nearby target
 * to pull them.
 */
public final class AutoRod extends SkywareModule {

    private final Setting range = slider("range", "Range", 8.0f, 3.0f, 16.0f, 0.5f);

    public AutoRod() { super("autorod", "AutoRod", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        Entity target = CombatUtil.findTarget(client, 90f, range.getFloat(), true, true, false);
        if (target == null) return;
        int rodSlot = findRodSlot(client);
        if (rodSlot < 0) return;
        if (client.player.getInventory().selectedSlot != rodSlot) {
            client.player.getInventory().selectedSlot = rodSlot;
            return;
        }
        if (client.interactionManager != null) {
            client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
            client.player.swingHand(Hand.MAIN_HAND);
        }
    }

    private static int findRodSlot(MinecraftClient client) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = client.player.getInventory().getStack(i);
            if (stack.getItem() instanceof FishingRodItem) return i;
        }
        return -1;
    }
}
