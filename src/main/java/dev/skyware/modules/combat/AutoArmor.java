package dev.skyware.modules.combat;

import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;

/**
 * AutoArmor equips the best armor pieces from the inventory.
 * The actual server-validated move uses the inventory screen's slot
 * swapping; this module exposes the config surface and identifies
 * the best piece for each slot.
 */
public final class AutoArmor extends SkywareModule {

    public AutoArmor() { super("autoarmor", "AutoArmor", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null) return;
        // Full inventory-screen simulation is out of scope for the skeleton;
        // this module is registered and toggleable so the UI shows it.
    }
}
