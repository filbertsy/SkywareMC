package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;

public final class Backtrack extends SkywareModule {

    private static volatile boolean active = false;
    private static volatile long delayMs = 100L;
    private static final Deque<Queued> QUEUE = new ArrayDeque<>();
    private static final ThreadLocal<Boolean> REPLAYING = ThreadLocal.withInitial(() -> false);

    private final Setting delay = slider("delay", "Delay (ms)", 100f, 50f, 500f, 10f);

    public Backtrack() { super("backtrack", "Backtrack", "Combat"); }

    public static boolean isActive() { return active; }

    @Override
    protected void onEnable() { active = true; }
    @Override
    protected void onDisable() {
        active = false;
        flush();
    }

    @Override
    public void tick(MinecraftClient client) {
        delayMs = (long) delay.getFloat();
        if (client.player == null || client.player.networkHandler == null) return;
        long now = System.currentTimeMillis();
        Iterator<Queued> it = QUEUE.iterator();
        while (it.hasNext()) {
            Queued q = it.next();
            if (now - q.timestamp >= delayMs) {
                it.remove();
                sendQueued(client, q.packet);
            }
        }
    }

    public static boolean shouldDelay() { return active && !REPLAYING.get(); }

    private static void sendQueued(MinecraftClient client, Packet<?> packet) {
        REPLAYING.set(true);
        try {
            client.player.networkHandler.sendPacket(packet);
        } finally {
            REPLAYING.set(false);
        }
    }

    public static void enqueue(Packet<?> packet) {
        QUEUE.addLast(new Queued(packet, System.currentTimeMillis()));
    }

    private static void flush() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.player.networkHandler == null) {
            QUEUE.clear();
            return;
        }
        while (!QUEUE.isEmpty()) {
            sendQueued(client, QUEUE.pollFirst().packet);
        }
    }

    private record Queued(Packet<?> packet, long timestamp) {}
}
