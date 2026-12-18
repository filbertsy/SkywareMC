package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import dev.skyware.packet.PacketUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class AutoWeb extends SkywareModule {

    private final Setting range = slider("range", "Range", 5.0f, 2.0f, 8.0f, 0.5f);

    public AutoWeb() { super("autoweb", "AutoWeb", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        if (client.interactionManager == null) return;

        Entity target = CombatUtil.findTarget(client, 360f, range.getFloat(), true, false, false);
        if (target == null) return;

        int webSlot = findSlot(client, Items.COBWEB);
        if (webSlot < 0) return;
        if (client.player.getInventory().selectedSlot != webSlot) {
            client.player.getInventory().selectedSlot = webSlot;
            return;
        }

        BlockPos feet = target.getBlockPos();
        if (!client.world.getBlockState(feet).isAir()) return;
        BlockPos below = feet.down();
        if (!client.world.getBlockState(below).isSolidBlock(client.world, below)) return;

        Vec3d hit = new Vec3d(feet.getX() + 0.5, feet.getY() + 1.0, feet.getZ() + 0.5);
        PacketUtil.sendInteractBlock(below, Direction.UP, hit, false);
        client.player.swingHand(Hand.MAIN_HAND);
    }

    private static int findSlot(MinecraftClient client, net.minecraft.item.Item item) {
        for (int i = 0; i < 9; i++) {
            if (client.player.getInventory().getStack(i).isOf(item)) return i;
        }
        return -1;
    }
}
