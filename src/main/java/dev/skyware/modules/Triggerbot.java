package dev.skyware.modules;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

public final class Triggerbot {

    public static boolean enabled = false;
    public static float cps = 10.0f;       // ceiling attacks per second
    public static float delay = 50.0f;     // minimum ms between attacks
    public static boolean targetPlayers = true;
    public static boolean targetMobs = true;
    public static boolean targetEntities = false;

    private static final double RANGE_BLOCKS = 4.5;
    private static final double RANGE_SQ = RANGE_BLOCKS * RANGE_BLOCKS;
    private static final double MIN_LOOK_DOT = 0.95; // approximately an 18-degree cone

    private static long lastAttackMs = 0L;

    private Triggerbot() {}

    public static void initialize() {
        lastAttackMs = 0L;
        ClientTickEvents.END_CLIENT_TICK.register(Triggerbot::tick);
    }

    private static void tick(MinecraftClient client) {
        if (!enabled || client == null || client.player == null || client.world == null) return;
        if (client.interactionManager == null) return;

        Entity target = findTarget(client);
        if (target == null) return;

        // Do not attack before the vanilla attack cooldown is fully charged.
        if (client.player.getAttackCooldownProgress(0.5f) < 1.0f) return;

        long now = System.currentTimeMillis();
        long cpsInterval = (long) (1000.0 / Math.max(1.0, cps));
        long minInterval = Math.max(cpsInterval, (long) delay);
        if (now - lastAttackMs < minInterval) return;

        client.interactionManager.attackEntity(client.player, target);
        client.player.swingHand(Hand.MAIN_HAND);
        lastAttackMs = now;
    }

    /** Finds the nearest valid living target within the player's look cone and reach. */
    private static Entity findTarget(MinecraftClient client) {
        var player = client.player;
        Vec3d eyePos = player.getEyePos();
        Vec3d lookVec = player.getRotationVec(1.0f);

        Entity closest = null;
        double closestDistSq = RANGE_SQ;

        for (Entity entity : client.world.getEntities()) {
            if (entity == player || !entity.isAlive() || !(entity instanceof LivingEntity)) continue;

            boolean isPlayer = entity instanceof PlayerEntity;
            boolean isMob = entity instanceof Monster;
            boolean isOther = !isPlayer && !isMob;

            if (isPlayer && !targetPlayers) continue;
            if (isMob && !targetMobs) continue;
            if (isOther && !targetEntities) continue;

            Vec3d targetPos = entity.getPos().add(0.0, entity.getHeight() * 0.5, 0.0);
            Vec3d toTarget = targetPos.subtract(eyePos);
            double distSq = toTarget.lengthSquared();
            if (distSq < 1.0E-8 || distSq > closestDistSq) continue;

            if (toTarget.normalize().dotProduct(lookVec) < MIN_LOOK_DOT) continue;

            closestDistSq = distSq;
            closest = entity;
        }

        return closest;
    }
}
