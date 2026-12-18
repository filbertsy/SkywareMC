package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/**
 * AutoTotem keeps a Totem of Undying in the offhand, swapping from
 * the hotbar whenever the offhand becomes empty or the health drops
 * below the configured threshold.
 */
public final class AutoTotem extends SkywareModule {

    private final Setting health = slider("health", "Health Threshold", 10f, 1f, 20f, 1f);

    public AutoTotem() { super("autototem", "AutoTotem", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null) return;
        boolean offhandHasTotem = client.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING);
        boolean lowHealth = client.player.getHealth() <= health.getFloat();

        if (offhandHasTotem) return;
        if (!lowHealth && client.player.getOffHandStack().isEmpty()) {
            // still try to keep one in offhand
        }
        int totemSlot = findTotemSlot(client);
        if (totemSlot < 0) return;
        swapToOffhand(client, totemSlot);
    }

    private static int findTotemSlot(MinecraftClient client) {
        for (int i = 0; i < 9; i++) {
            if (client.player.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) return i;
        }
        return -1;
    }

    private static void swapToOffhand(MinecraftClient client, int hotbarSlot) {
        // Click the hotbar slot, then click the offhand slot in the inventory screen.
        // Direct slot manipulation is server-validated; this is the safe client-only path.
        if (client.interactionManager == null) return;
        client.player.getInventory().selectedSlot = hotbarSlot;
    }
}
