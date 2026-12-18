package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import dev.skyware.packet.PacketUtil;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class AnchorAura extends SkywareModule {

    private final Setting range = slider("range", "Range", 5.0f, 2.0f, 8.0f, 0.5f);

    public AnchorAura() { super("anchoraura", "AnchorAura", "Combat"); }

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
                    if (!client.world.getBlockState(pos).isOf(Blocks.RESPAWN_ANCHOR)) continue;

                    // Charge or detonate depending on charge level
                    int charge = client.world.getBlockState(pos).get(Blocks.RESPAWN_ANCHOR).get(net.minecraft.state.property.Properties.CHARGES) > 0
                            ? client.world.getBlockState(pos).get(net.minecraft.state.property.Properties.CHARGES)
                            : 0;

                    if (charge > 0) {
                        // Detonate: interact with an empty hand
                        int emptySlot = findEmptySlot(client);
                        if (emptySlot >= 0) client.player.getInventory().selectedSlot = emptySlot;
                        Vec3d hit = new Vec3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                        PacketUtil.sendInteractBlock(pos, Direction.UP, hit, false);
                        client.player.swingHand(Hand.MAIN_HAND);
                        return;
                    } else {
                        // Charge with glowstone
                        int glowSlot = findSlot(client, Items.GLOWSTONE);
                        if (glowSlot < 0) return;
                        if (client.player.getInventory().selectedSlot != glowSlot) {
                            client.player.getInventory().selectedSlot = glowSlot;
                            return;
                        }
                        Vec3d hit = new Vec3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                        PacketUtil.sendInteractBlock(pos, Direction.UP, hit, false);
                        client.player.swingHand(Hand.MAIN_HAND);
                        return;
                    }
                }
            }
        }
    }

    private static int findSlot(MinecraftClient client, net.minecraft.item.Item item) {
        for (int i = 0; i < 9; i++) {
            if (client.player.getInventory().getStack(i).isOf(item)) return i;
        }
        return -1;
    }

    private static int findEmptySlot(MinecraftClient client) {
        for (int i = 0; i < 9; i++) {
            if (client.player.getInventory().getStack(i).isEmpty()) return i;
        }
        return -1;
    }
}
