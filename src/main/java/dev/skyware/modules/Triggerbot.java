package dev.skyware.modules;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;

public final class Triggerbot {

    public static boolean enabled = false;
    public static float cps = 10.0f;       // ceiling attacks per second
    public static float delay = 50.0f;     // minimum ms between attacks
    public static boolean targetPlayers = true;
    public static boolean targetMobs = true;
    public static boolean targetEntities = false;

    private static final double RANGE_BLOCKS = 6.0;
    private static final double RANGE_SQ = RANGE_BLOCKS * RANGE_BLOCKS;

    private static long lastAttackMs = 0L;

    private Triggerbot() {}

    public static void initialize() {
        lastAttackMs = 0L;
        ClientTickEvents.END_CLIENT_TICK.register(Triggerbot::tick);
    }

    private static void tick(MinecraftClient client) {
        if (!enabled) return;
        if (client == null || client.player == null || client.world == null) return;
        if (client.interactionManager == null) return;
        if (!(client.crosshairTarget instanceof EntityHitResult hit)) return;

        Entity target = hit.getEntity();
        if (target == null || !target.isAlive() || !(target instanceof LivingEntity)) return;
        if (client.player.squaredDistanceTo(target) > RANGE_SQ) return;

        boolean isPlayer = target instanceof PlayerEntity;
        boolean isMob = target instanceof Monster;
        boolean isOther = !isPlayer && !isMob;

        if (isPlayer && !targetPlayers) return;
        if (isMob && !targetMobs) return;
        if (isOther && !targetEntities) return;

        long now = System.currentTimeMillis();
        long cpsInterval = (long) (1000.0 / Math.max(1.0, cps));
        long minInterval = Math.max(cpsInterval, (long) delay);
        if (now - lastAttackMs < minInterval) return;

        client.interactionManager.attackEntity(client.player, target);
        client.player.swingHand(Hand.MAIN_HAND);
        lastAttackMs = now;
    }
}
