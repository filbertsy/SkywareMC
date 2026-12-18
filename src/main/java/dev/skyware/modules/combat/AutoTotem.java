package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

public final class AutoTotem extends SkywareModule {

    private final Setting health = slider("health", "Health Threshold", 10f, 1f, 20f, 1f);

    public AutoTotem() { super("autototem", "AutoTotem", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null || client.interactionManager == null) return;

        boolean offhandHasTotem = client.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING);
        if (offhandHasTotem) return;

        int totemSlot = findTotemSlot(client);
        if (totemSlot < 0) return;

        // Swap hotbar slot N with offhand slot 40. Slot numbering:
        // 0-8 = hotbar, 9-35 = main inventory, 36-39 = armor, 40 = offhand.
        client.interactionManager.clickSlot(
                client.player.currentScreenHandler.syncId,
                totemSlot,
                40,            // offhand slot index in the player screen handler
                SlotActionType.SWAP,
                client.player);
    }

    private static int findTotemSlot(MinecraftClient client) {
        for (int i = 0; i < 9; i++) {
            if (client.player.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) return i;
        }
        return -1;
    }
}
