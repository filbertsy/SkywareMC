package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import dev.skyware.packet.PacketUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class Surround extends SkywareModule {

    private final Setting range = slider("range", "Range", 4.0f, 2.0f, 6.0f, 0.5f);

    private static final Direction[] SIDES = {
            Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST
    };

    public Surround() { super("surround", "Surround", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        if (client.interactionManager == null) return;

        int obsidianSlot = findSlot(client, Items.OBSIDIAN);
        if (obsidianSlot < 0) return;
        if (client.player.getInventory().selectedSlot != obsidianSlot) {
            client.player.getInventory().selectedSlot = obsidianSlot;
            return;
        }

        BlockPos feet = client.player.getBlockPos();
        BlockPos below = feet.down();

        for (Direction dir : SIDES) {
            BlockPos target = below.offset(dir);
            if (!client.world.getBlockState(target).isAir()) continue;
            if (!client.world.getBlockState(target.down()).isSolidBlock(client.world, target.down())) continue;

            Vec3d hit = new Vec3d(target.getX() + 0.5, target.getY() + 1.0, target.getZ() + 0.5);
            PacketUtil.sendInteractBlock(target.down(), Direction.UP, hit, false);
            client.player.swingHand(Hand.MAIN_HAND);
            return; // one block per tick
        }
    }

    private static int findSlot(MinecraftClient client, net.minecraft.item.Item item) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = client.player.getInventory().getStack(i);
            if (stack.isOf(item)) return i;
        }
        return -1;
    }
}
