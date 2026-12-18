package dev.skyware.modules.combat;

import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;

public final class AutoArmor extends SkywareModule {

    public AutoArmor() { super("autoarmor", "AutoArmor", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null || client.interactionManager == null) return;

        for (EquipmentSlot slot : new EquipmentSlot[]{
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (!client.player.getEquippedStack(slot).isEmpty()) continue;
            int bestSlot = findBestArmorFor(client, slot);
            if (bestSlot < 0) continue;
            int armorSlotId = 36 + armorSlotIndex(slot);
            client.interactionManager.clickSlot(
                    client.player.currentScreenHandler.syncId,
                    bestSlot,
                    armorSlotId,
                    SlotActionType.SWAP,
                    client.player);
            return; // one equip per tick
        }
    }

    private static int armorSlotIndex(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> 3;
            case CHEST -> 2;
            case LEGS -> 1;
            case FEET -> 0;
            default -> 0;
        };
    }

    private static int findBestArmorFor(MinecraftClient client, EquipmentSlot slot) {
        int best = -1;
        int bestScore = -1;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = client.player.getInventory().getStack(i);
            if (!(stack.getItem() instanceof ArmorItem armor)) continue;
            if (!armor.getSlotType().equals(slot)) continue;
            int score = armor.getProtection();
            if (score > bestScore) { bestScore = score; best = i; }
        }
        return best;
    }
}
