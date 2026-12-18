package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import dev.skyware.packet.PacketUtil;
import net.minecraft.block.BedBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class BedAura extends SkywareModule {

    private final Setting range = slider("range", "Range", 5.0f, 2.0f, 8.0f, 0.5f);

    public BedAura() { super("bedaura", "BedAura", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        if (client.interactionManager == null) return;

        Entity target = CombatUtil.findTarget(client, 360f, range.getFloat(), true, false, false);
        if (target == null) return;

        BlockPos center = client.player.getBlockPos();
        int r = (int) Math.ceil(range.getFloat());

        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    BlockPos pos = center.add(dx, dy, dz);
                    if (!(client.world.getBlockState(pos).getBlock() instanceof BedBlock)) continue;

                    Vec3d hit = new Vec3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                    PacketUtil.sendInteractBlock(pos, Direction.UP, hit, false);
                    client.player.swingHand(Hand.MAIN_HAND);
                    return;
                }
            }
        }
    }
}
Edit skyware.sh — add the new files

Insert these blocks into the script before the README.md heredoc:

bash
# ---------------------------------------------------------------------------
# Mixins
# ---------------------------------------------------------------------------

cat > src/main/resources/skyware.mixins.json <<'FILE'
{
  "required": true,
  "minVersion": "0.8",
  "package": "dev.skyware.mixin",
  "compatibilityLevel": "JAVA_21",
  "client": [
    "ClientPlayerEntityMixin",
    "ClientConnectionMixin",
    "PlayerEntityMixin",
    "MinecraftClientMixin",
    "EntityMixin"
  ],
  "injectors": { "defaultRequire": 1 }
}
