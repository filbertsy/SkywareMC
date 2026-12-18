package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * CrystalAura detects nearby End Crystals and attacks them, then places
 * obsidian + crystal at the target's feet. The placing half is server-
 * validated and complex; this skeleton handles the attack half plus
 * the range/config surface.
 */
public final class CrystalAura extends SkywareModule {

    private final Setting range  = slider("range", "Range", 6.0f, 2.0f, 10.0f, 0.5f);
    private final Setting breakRange = slider("breakRange", "Break Range", 4.5f, 2.0f, 8.0f, 0.5f);
    private final Setting place  = bool("place", "Place Crystals", false);
    private final Setting players = bool("players", "Target Players", true);
    private final Setting mobs    = bool("mobs", "Target Mobs", true);

    public CrystalAura() { super("crystalaura", "CrystalAura", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        if (client.interactionManager == null) return;

        double brSq = breakRange.getFloat() * breakRange.getFloat();
        for (Entity e : client.world.getEntities()) {
            if (!(e instanceof EndCrystalEntity crystal)) continue;
            if (client.player.squaredDistanceTo(crystal) > brSq) continue;
            client.interactionManager.attackEntity(client.player, crystal);
            client.player.swingHand(Hand.MAIN_HAND);
            return; // one per tick
        }
    }
}
