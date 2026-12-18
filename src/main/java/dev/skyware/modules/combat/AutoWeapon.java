package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/**
 * AutoWeapon swaps to the best sword in the hotbar when a target is near.
 */
public final class AutoWeapon extends SkywareModule {

    private final Setting range = slider("range", "Range", 4.0f, 2.0f, 6.0f, 0.1f);

    public AutoWeapon() { super("autoweapon", "AutoWeapon", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null) return;
        boolean enemyNear = CombatUtil.findTarget(client, 360f, range.getFloat(), true, true, false) != null;
        if (!enemyNear) return;

        int bestSlot = -1;
        float bestScore = 0f;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = client.player.getInventory().getStack(i);
            float score = weaponScore(stack);
            if (score > bestScore) { bestScore = score; bestSlot = i; }
        }
        if (bestSlot >= 0 && client.player.getInventory().selectedSlot != bestSlot) {
            client.player.getInventory().selectedSlot = bestSlot;
        }
    }

    private static float weaponScore(ItemStack stack) {
        if (stack.isEmpty()) return 0f;
        if (stack.isOf(Items.NETHERITE_SWORD)) return 10f;
        if (stack.isOf(Items.DIAMOND_SWORD))   return 9f;
        if (stack.isOf(Items.IRON_SWORD))      return 7f;
        if (stack.isOf(Items.STONE_SWORD))     return 5f;
        if (stack.isOf(Items.WOODEN_SWORD))    return 3f;
        if (stack.isOf(Items.NETHERITE_AXE))   return 8f;
        if (stack.isOf(Items.DIAMOND_AXE))     return 7f;
        if (stack.isOf(Items.IRON_AXE))        return 5f;
        return 0f;
    }
}
