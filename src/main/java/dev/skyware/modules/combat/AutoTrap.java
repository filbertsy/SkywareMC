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

public final class AutoTrap extends SkywareModule {

    private final Setting range = slider("range", "Range", 5.0f, 2.0f, 8.0f, 0.5f);

    private static final Direction[] SIDES = {
            Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST
    };

    public AutoTrap() { super("autotrap", "AutoTrap", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        if (client.interactionManager == null) return;

        Entity target = CombatUtil.findTarget(client, 360f, range.getFloat(), true, false, false);
        if (target == null) return;

        int obsidianSlot = findSlot(client, Items.OBSIDIAN);
        if (obsidianSlot < 0) return;
        if (client.player.getInventory().selectedSlot != obsidianSlot) {
            client.player.getInventory().selectedSlot = obsidianSlot;
            return;
        }

        BlockPos feet = target.getBlockPos();
        BlockPos below = feet.down();

        for (Direction dir : SIDES) {
            BlockPos pos = below.offset(dir);
            if (!client.world.getBlockState(pos).isAir()) continue;
            if (!client.world.getBlockState(pos.down()).isSolidBlock(client.world, pos.down())) continue;

            Vec3d hit = new Vec3d(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
            PacketUtil.sendInteractBlock(pos.down(), Direction.UP, hit, false);
            client.player.swingHand(Hand.MAIN_HAND);
            return;
        }
    }

    private static int findSlot(MinecraftClient client, net.minecraft.item.Item item) {
        for (int i = 0; i < 9; i++) {
            if (client.player.getInventory().getStack(i).isOf(item)) return i;
        }
        return -1;
    }
}
